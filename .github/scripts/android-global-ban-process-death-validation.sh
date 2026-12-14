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
OUTPUT_DIR="app/build/outputs/global-ban-process-death-acceptance"
mkdir -p "$OUTPUT_DIR"

echo "Target package: $APP_ID"
echo "Instrumentation package: $TEST_APP_ID"
adb devices -l | tee "$OUTPUT_DIR/adb-devices.txt"
adb shell getprop ro.build.version.sdk | tee "$OUTPUT_DIR/android-api-level.txt"

run_stage() {
  local method="$1"
  local stage="$2"
  echo "Starting security-only instrumentation stage: $stage ($method)"
  ./gradlew --no-daemon --stacktrace :app:connectedDebugAndroidTest \
    "-Pandroid.testInstrumentationRunnerArguments.class=${TEST_CLASS}#${method}" \
    2>&1 | tee "$OUTPUT_DIR/${stage}-gradle.log"
  mkdir -p "$OUTPUT_DIR/${stage}-reports"
  if [[ -d app/build/outputs/androidTest-results/connected ]]; then
    cp -a app/build/outputs/androidTest-results/connected/. "$OUTPUT_DIR/${stage}-reports/" || true
  fi
  if [[ -d app/build/reports/androidTests/connected ]]; then
    cp -a app/build/reports/androidTests/connected "$OUTPUT_DIR/${stage}-reports/html" || true
  fi
}

# Stage one writes a real app DataStore ban marker, encrypted grant tombstone,
# and the default Android Keystore signing-key identity.
run_stage "seedGlobalBanMarkerAndSigningKey" "01-seed"

# Force-stop both package processes. The next stage launches a fresh
# instrumentation process and re-opens the app DataStore and Android Keystore.
adb shell am force-stop "$APP_ID"
adb shell am force-stop "$TEST_APP_ID"
sleep 2
{
  echo "Target package after force-stop:"
  adb shell pidof "$APP_ID" || true
  echo "Instrumentation package after force-stop:"
  adb shell pidof "$TEST_APP_ID" || true
  adb shell dumpsys package "$APP_ID" | grep -E "stopped=|User 0:" | tail -5 || true
} | tee "$OUTPUT_DIR/process-death-boundary.txt"

run_stage "verifyGlobalBanMarkerAndSigningKeyAfterProcessDeath" "02-verify"

find "$OUTPUT_DIR" -maxdepth 4 -type f -print | sort
