#!/usr/bin/env bash
set -uo pipefail

TEST_STATUS=0
./gradlew --no-daemon --stacktrace :app:connectedDebugAndroidTest || TEST_STATUS=$?

OUTPUT_DIR="app/build/outputs/connected_android_test_additional_output"
SCREENSHOT_DIR="app/build/reports/ui-acceptance"
mkdir -p "$OUTPUT_DIR" "$SCREENSHOT_DIR" || {
  echo "Could not create Android diagnostic output directories."
  exit 1
}

SCREENSHOT_STATUS=0
# Read the screenshot from the debuggable app's private files directory.
# Derive the package id from Gradle so the collector cannot drift from the APK.
APP_ID="$(sed -nE 's/^[[:space:]]*applicationId = "([^"]+)".*/\1/p' app/build.gradle.kts | head -n 1)"
SCREENSHOT_RELATIVE_PATH="files/ui-acceptance/welcome-api36.png"
if [[ -z "$APP_ID" ]]; then
  printf '%s\n' "Could not resolve applicationId from app/build.gradle.kts." \
    > "$SCREENSHOT_DIR/screenshot-pull-error.txt"
  SCREENSHOT_STATUS=1
else
  adb exec-out run-as "$APP_ID" cat "$SCREENSHOT_RELATIVE_PATH" \
    > "$SCREENSHOT_DIR/welcome-api36.png" \
    2> "$SCREENSHOT_DIR/screenshot-pull-error.txt" || SCREENSHOT_STATUS=$?
fi

if [[ "$SCREENSHOT_STATUS" -ne 0 || ! -s "$SCREENSHOT_DIR/welcome-api36.png" ]]; then
  echo "The instrumented test did not produce a readable Welcome screenshot artifact."
  if [[ "$TEST_STATUS" -eq 0 ]]; then TEST_STATUS=1; fi
else
  python3 -c 'from pathlib import Path; import sys; p=Path(sys.argv[1]); b=p.read_bytes(); sys.exit(0 if len(b) >= 1024 and b.startswith(bytes.fromhex("89504e470d0a1a0a")) else 1)' \
    "$SCREENSHOT_DIR/welcome-api36.png" || {
      echo "The Welcome screenshot artifact is not a valid PNG."
      if [[ "$TEST_STATUS" -eq 0 ]]; then TEST_STATUS=1; fi
    }
fi

adb logcat -d -v threadtime > "$OUTPUT_DIR/logcat.txt" 2>&1 || {
  echo "Could not collect emulator logcat."
  if [[ "$TEST_STATUS" -eq 0 ]]; then TEST_STATUS=1; fi
}
adb devices -l > "$OUTPUT_DIR/adb-devices.txt" 2>&1 || true
adb shell dumpsys activity activities > "$OUTPUT_DIR/activity.txt" 2>&1 || true

exit "$TEST_STATUS"
