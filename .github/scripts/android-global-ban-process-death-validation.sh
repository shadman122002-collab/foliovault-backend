#!/usr/bin/env bash
set -euo pipefail

APP_ID="$(python3 - <<'PY'
from pathlib import Path
import re

source = Path("app/build.gradle.kts").read_text(encoding="utf-8")
match = re.search(r'(?m)^\s*applicationId\s*=\s*"([^"]+)"', source)
if match is None:
    raise SystemExit("Could not determine the FolioVault applicationId.")
print(match.group(1))
PY
)"
TEST_APP_ID="${APP_ID}.test"
TEST_CLASS="com.example.FolioVaultGlobalBanProcessDeathInstrumentedTest"
DATASTORE_FILE="files/datastore/foliovault_encrypted_prefs.preferences_pb"
APP_APK="app/build/outputs/apk/debug/app-debug.apk"
TEST_APK="app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
OUTPUT_DIR="app/build/outputs/global-ban-process-death-acceptance"
mkdir -p "$OUTPUT_DIR"

echo "Target package: $APP_ID"
echo "Instrumentation package: $TEST_APP_ID"
# Explicitly bound emulator transport and boot readiness before touching app data.
adb start-server
timeout 120s adb wait-for-device
adb devices -l | tee "$OUTPUT_DIR/adb-devices.txt"
for attempt in $(seq 1 60); do
  api_level="$(timeout 10s adb shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r' || true)"
  boot_completed="$(timeout 10s adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  if [[ "$api_level" == "36" && "$boot_completed" == "1" ]]; then
    printf '%s\n' "$api_level" | tee "$OUTPUT_DIR/android-api-level.txt"
    break
  fi
  if [[ "$attempt" -eq 60 ]]; then
    echo "Android 16 emulator did not become ready within the bounded boot window." >&2
    exit 1
  fi
  sleep 2
done

# Build only. The connectedDebugAndroidTest task may clean up its installed
# target package when it exits, which would erase app data before the
# process-death boundary can be inspected. Install both APKs explicitly and
# drive the runner directly so the target package and its DataStore stay put.
echo "Building target and instrumentation APKs without the connected-test lifecycle."
./gradlew --no-daemon --stacktrace :app:assembleDebug :app:assembleDebugAndroidTest \
  2>&1 | tee "$OUTPUT_DIR/00-build-apks.log"

[[ -s "$APP_APK" ]] || { echo "Target APK is missing: $APP_APK" >&2; exit 1; }
[[ -s "$TEST_APK" ]] || { echo "Instrumentation APK is missing: $TEST_APK" >&2; exit 1; }

echo "Installing target APK."
adb install -r "$APP_APK" | tee "$OUTPUT_DIR/01-install-target.log"
echo "Installing instrumentation APK."
adb install -r "$TEST_APK" | tee "$OUTPUT_DIR/02-install-instrumentation.log"

# Assert both packages remain installed before touching their private state.
adb shell pm path "$APP_ID" | tee "$OUTPUT_DIR/target-package-path.txt"
adb shell pm path "$TEST_APP_ID" | tee "$OUTPUT_DIR/instrumentation-package-path.txt"

INSTRUMENTATION_COMPONENT="$(adb shell pm list instrumentation | tr -d '\r' | sed -n 's/^instrumentation:\([^ ]*\/[^ ]*\).*/\1/p' | grep -F "$TEST_APP_ID/" | head -n 1 || true)"
if [[ -z "$INSTRUMENTATION_COMPONENT" ]]; then
  echo "Could not resolve the installed AndroidX instrumentation component for $TEST_APP_ID." >&2
  exit 1
fi

# Seed the app-owned DataStore and Android Keystore through the real
# instrumentation target context. The host package remains installed.
echo "Starting security-only seed instrumentation stage: $INSTRUMENTATION_COMPONENT"
timeout 120s adb shell am instrument -w \
  -e class "${TEST_CLASS}#seedGlobalBanMarkerAndSigningKey" \
  "$INSTRUMENTATION_COMPONENT" 2>&1 | tee "$OUTPUT_DIR/03-seed-instrumentation.log"

if grep -q "FAILURES!!!" "$OUTPUT_DIR/03-seed-instrumentation.log" || \
   ! grep -Eq 'OK \([1-9][0-9]* tests?\)' "$OUTPUT_DIR/03-seed-instrumentation.log"; then
  echo "Seed instrumentation did not report a passing JUnit summary." >&2
  exit 1
fi

# Record the durable file before and after process death. This also verifies
# run-as can access the same debuggable target package after instrumentation.
{
  echo "DataStore file immediately after seed:"
  adb shell run-as "$APP_ID" ls -l "$DATASTORE_FILE"
} | tee "$OUTPUT_DIR/datastore-before-force-stop.txt"

# Force-stop both packages without uninstalling either APK or clearing app data.
adb shell am force-stop "$APP_ID"
adb shell am force-stop "$TEST_APP_ID"
sleep 2
{
  echo "Target package after force-stop:"
  adb shell pidof "$APP_ID" || true
  echo "Instrumentation package after force-stop:"
  adb shell pidof "$TEST_APP_ID" || true
  echo "Target package installation after force-stop:"
  adb shell pm path "$APP_ID"
  echo "Instrumentation package installation after force-stop:"
  adb shell pm path "$TEST_APP_ID"
  echo "DataStore file after force-stop:"
  adb shell run-as "$APP_ID" ls -l "$DATASTORE_FILE"
  echo "Package instrumentation registration:"
  adb shell pm list instrumentation
} | tee "$OUTPUT_DIR/process-death-boundary.txt"

# Do not start the fresh-process verification unless both packages are still
# installed. This guards against a false pass/failure caused by test lifecycle
# cleanup removing the target or instrumentation package.
grep -q '^package:' "$OUTPUT_DIR/process-death-boundary.txt" || {
  echo "The target or instrumentation package disappeared across force-stop." >&2
  exit 1
}
test "$(grep -c '^package:' "$OUTPUT_DIR/process-death-boundary.txt")" -ge 2 || {
  echo "Both APK packages must remain installed before fresh-process verification." >&2
  exit 1
}

# The second invocation is a new instrumentation process against the same
# installed target package; no Gradle install/uninstall cycle occurs.
echo "Starting fresh instrumentation verification process."
timeout 120s adb shell am instrument -w \
  -e class "${TEST_CLASS}#verifyGlobalBanMarkerAndSigningKeyAfterProcessDeath" \
  "$INSTRUMENTATION_COMPONENT" 2>&1 | tee "$OUTPUT_DIR/04-verify-instrumentation.log"

if grep -q "FAILURES!!!" "$OUTPUT_DIR/04-verify-instrumentation.log" || \
   ! grep -Eq 'OK \([1-9][0-9]* tests?\)' "$OUTPUT_DIR/04-verify-instrumentation.log"; then
  echo "Fresh-process instrumentation did not report a passing JUnit summary." >&2
  exit 1
fi

adb logcat -d -s TestRunner:I TestRunner:E AndroidRuntime:E > "$OUTPUT_DIR/verify-logcat.txt" || true
# Verify the exact app-scoped pseudonym remains stable after Android Clear Storage.
# The raw SSAID and derived hash stay in shell memory/logcat only; they are never
# written to CI artifacts or echoed to the console.
IDENTITY_TEST_CLASS="com.example.security.AndroidInstallationIdentityInstrumentedTest"
run_identity_probe() {
  local phase="$1"
  adb logcat -c
  timeout 120s adb shell am instrument -w \
    -e class "${IDENTITY_TEST_CLASS}#logsInstallationIdentityHashForClearStorageComparison" \
    "$INSTRUMENTATION_COMPONENT" 2>&1 | tee "$OUTPUT_DIR/${phase}-identity-probe.log" >&2
  local match=""
  for attempt in $(seq 1 10); do
    match="$(adb logcat -d -s FolioVaultInstallationIdentity:I | grep -Eo 'FOLIOVAULT_INSTALL_ID_HASH=[0-9a-f]{64}' | tail -n 1 || true)"
    if [[ -n "$match" ]]; then
      printf '%s' "${match#*=}"
      return 0
    fi
    sleep 1
  done
  echo "Installation identity probe did not emit a SHA-256 pseudonym." >&2
  return 1
}

identity_before_clear="$(run_identity_probe before-clear-storage)"
adb shell am force-stop "$APP_ID"
adb shell pm clear "$APP_ID" | tee "$OUTPUT_DIR/05-clear-storage.log"
identity_after_clear="$(run_identity_probe after-clear-storage)"
if [[ "$identity_before_clear" != "$identity_after_clear" ]]; then
  echo "Android installation pseudonym changed after app data clear; global-ban continuity cannot be claimed." >&2
  exit 1
fi
echo "PASS: Android installation pseudonym remained stable across app data clear; raw identifier was not recorded."


find "$OUTPUT_DIR" -maxdepth 5 -type f -print | sort
