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
OUTPUT_DIR="app/build/outputs/global-ban-process-death-acceptance"
mkdir -p "$OUTPUT_DIR"

echo "Target package: $APP_ID"
echo "Instrumentation package: $TEST_APP_ID"
adb devices -l | tee "$OUTPUT_DIR/adb-devices.txt"
adb shell getprop ro.build.version.sdk | tee "$OUTPUT_DIR/android-api-level.txt"

# Install/build once and seed the real target application's DataStore and Keystore.
echo "Starting security-only seed instrumentation stage."
./gradlew --no-daemon --stacktrace :app:connectedDebugAndroidTest \
  "-Pandroid.testInstrumentationRunnerArguments.class=${TEST_CLASS}#seedGlobalBanMarkerAndSigningKey" \
  2>&1 | tee "$OUTPUT_DIR/01-seed-gradle.log"
mkdir -p "$OUTPUT_DIR/01-seed-reports"
if [[ -d app/build/outputs/androidTest-results/connected ]]; then
  cp -a app/build/outputs/androidTest-results/connected/. "$OUTPUT_DIR/01-seed-reports/" || true
fi

# Record the durable file before and after process death. This distinguishes a
# package/data reset from a DataStore read or serialization defect.
{
  echo "DataStore file immediately after seed:"
  adb shell run-as "$APP_ID" ls -l "$DATASTORE_FILE"
} | tee "$OUTPUT_DIR/datastore-before-force-stop.txt"

# Force-stop both packages without reinstalling either APK or invoking Gradle's
# connected-test install lifecycle a second time.
adb shell am force-stop "$APP_ID"
adb shell am force-stop "$TEST_APP_ID"
sleep 2
{
  echo "Target package after force-stop:"
  adb shell pidof "$APP_ID" || true
  echo "Instrumentation package after force-stop:"
  adb shell pidof "$TEST_APP_ID" || true
  echo "DataStore file after force-stop:"
  adb shell run-as "$APP_ID" ls -l "$DATASTORE_FILE"
  echo "Package instrumentation registration:"
  adb shell pm list instrumentation
} | tee "$OUTPUT_DIR/process-death-boundary.txt"

INSTRUMENTATION_COMPONENT="$(adb shell pm list instrumentation | tr -d '\r' | sed -n 's/^instrumentation:\([^ ]*\/[^ ]*\).*/\1/p' | grep -F "$TEST_APP_ID/" | head -n 1 || true)"
if [[ -z "$INSTRUMENTATION_COMPONENT" ]]; then
  echo "Could not resolve the installed AndroidX instrumentation component for $TEST_APP_ID." >&2
  exit 1
fi

# Invoke the already-installed runner directly. A second Gradle connected-test
# invocation can re-enter the install lifecycle and confound a persistence test.
echo "Starting fresh instrumentation process: $INSTRUMENTATION_COMPONENT"
adb shell am instrument -w \
  -e class "${TEST_CLASS}#verifyGlobalBanMarkerAndSigningKeyAfterProcessDeath" \
  "$INSTRUMENTATION_COMPONENT" 2>&1 | tee "$OUTPUT_DIR/02-verify-instrumentation.log"

if grep -q "FAILURES!!!" "$OUTPUT_DIR/02-verify-instrumentation.log" || \
   ! grep -Eq 'OK \([0-9]+ tests?\)' "$OUTPUT_DIR/02-verify-instrumentation.log"; then
  echo "Fresh-process instrumentation did not report a passing JUnit summary." >&2
  exit 1
fi

adb logcat -d -s TestRunner:I TestRunner:E AndroidRuntime:E > "$OUTPUT_DIR/verify-logcat.txt" || true
find "$OUTPUT_DIR" -maxdepth 5 -type f -print | sort
