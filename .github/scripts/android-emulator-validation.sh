#!/usr/bin/env bash
set -uo pipefail

OUTPUT_DIR="app/build/outputs/connected_android_test_additional_output"
SCREENSHOT_DIR="app/build/reports/ui-acceptance"
DEVICE_SCREENSHOT="/sdcard/Download/foliovault-welcome-api36.png"
DEVICE_ROUTE_SCREENSHOTS="/data/local/tmp/foliovault-ui-acceptance"
mkdir -p "$OUTPUT_DIR" "$SCREENSHOT_DIR" || {
  echo "Could not create Android diagnostic output directories."
  exit 1
}

# Avoid the AOSP Quickstep launcher animation/focus-transition backlog seen on
# headless CI. Keep animator_duration_scale untouched so Compose/SceneView motion
# remains testable; only window/task transition animations are disabled.
adb shell settings put global window_animation_scale 0.0 || true
adb shell settings put global transition_animation_scale 0.0 || true

# Clear stale output before launching the test. The instrumentation test exports
# the screenshot while the target package is still installed, then this step
# retrieves the shared-storage copy after Gradle tears down the test packages.
adb shell rm -f "$DEVICE_SCREENSHOT" /sdcard/Download/foliovault-welcome-api36-export.err || true
adb shell rm -rf "$DEVICE_ROUTE_SCREENSHOTS" || true
if ! adb shell mkdir -p "$DEVICE_ROUTE_SCREENSHOTS" ||
   ! adb shell test -d "$DEVICE_ROUTE_SCREENSHOTS"; then
  echo "Could not prepare route-level screenshot directory on the Android 16 emulator."
  exit 1
fi

TEST_STATUS=0
# [RUN-ANDROID-INSTRUMENTED]
# Global-ban persistence is a two-process protocol. Its seed/verify methods
# are executed only by the dedicated security workflow, which force-stops the
# target and instrumentation packages between invocations. Exclude that class
# from the ordinary all-tests AndroidX runner so method ordering cannot invert it.
./gradlew --no-daemon --stacktrace :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.notClass=com.example.FolioVaultGlobalBanProcessDeathInstrumentedTest || TEST_STATUS=$?

# The instrumentation suite exports synthetic-state screenshots for the actual
# Owner, Recipient, activation, preparation, Reader, vault-reveal and landscape
# routes using UiAutomation shell identity. Collect them before reinstalling the
# target APK, and require the complete matrix rather than accepting Welcome alone.
ROUTE_SCREENSHOT_DIR="$SCREENSHOT_DIR/routes"
mkdir -p "$ROUTE_SCREENSHOT_DIR"
adb shell ls -la "$DEVICE_ROUTE_SCREENSHOTS" \
  > "$SCREENSHOT_DIR/route-screenshot-list.txt" 2>&1 || true
if adb shell test -d "$DEVICE_ROUTE_SCREENSHOTS"; then
  adb pull "$DEVICE_ROUTE_SCREENSHOTS/." "$ROUTE_SCREENSHOT_DIR/" \
    > "$SCREENSHOT_DIR/route-screenshot-pull.txt" 2>&1 || {
      echo "Could not retrieve route-level UI acceptance screenshots."
      if [[ "$TEST_STATUS" -eq 0 ]]; then TEST_STATUS=1; fi
    }
else
  echo "The instrumentation run did not export the route-level UI screenshot directory."
  if [[ "$TEST_STATUS" -eq 0 ]]; then TEST_STATUS=1; fi
fi

python3 - "$ROUTE_SCREENSHOT_DIR" <<'PY'
from pathlib import Path
import struct
import sys
import zlib

directory = Path(sys.argv[1])
required = {
    "owner-overview.png",
    "owner-library.png",
    "owner-activity.png",
    "owner-messages.png",
    "owner-security.png",
    "owner-profile.png",
    "recipient-library.png",
    "recipient-notifications.png",
    "recipient-messages.png",
    "recipient-activation.png",
    "recipient-preparation.png",
    "protected-reader.png",
    "welcome-role-selection.png",
    "owner-authorized-vault-reveal.png",
    "owner-overview-landscape.png",
    "owner-library-font-2x.png",
    "owner-keyboard-focus.png",
    "owner-authorized-vault-reduced-motion.png",
    "owner-book-fold.png",
    "owner-tabletop.png",
    "welcome-3d-vault.png",
    "owner-authorized-vault-3d-reveal.png",
}

def validate_png(path: Path) -> None:
    data = path.read_bytes()
    signature = b"\x89PNG\r\n\x1a\n"
    if not data.startswith(signature):
        raise SystemExit(f"{path.name}: invalid PNG signature")
    offset = len(signature)
    seen_header = seen_data = seen_end = False
    while offset < len(data):
        if offset + 12 > len(data):
            raise SystemExit(f"{path.name}: truncated chunk")
        length = struct.unpack(">I", data[offset:offset + 4])[0]
        kind = data[offset + 4:offset + 8]
        end = offset + 12 + length
        if end > len(data):
            raise SystemExit(f"{path.name}: truncated {kind!r} chunk")
        payload = data[offset + 8:offset + 8 + length]
        expected = struct.unpack(">I", data[offset + 8 + length:end])[0]
        if (zlib.crc32(kind + payload) & 0xffffffff) != expected:
            raise SystemExit(f"{path.name}: {kind!r} CRC mismatch")
        if kind == b"IHDR":
            if seen_header or length != 13:
                raise SystemExit(f"{path.name}: invalid IHDR")
            width, height = struct.unpack(">II", payload[:8])
            if not width or not height:
                raise SystemExit(f"{path.name}: zero dimensions")
            seen_header = True
        elif kind == b"IDAT":
            seen_data = True
        elif kind == b"IEND":
            if length != 0:
                raise SystemExit(f"{path.name}: invalid IEND")
            seen_end = True
            offset = end
            break
        offset = end
    if not (seen_header and seen_data and seen_end) or offset != len(data):
        raise SystemExit(f"{path.name}: incomplete PNG")
    if len(data) < 1024:
        raise SystemExit(f"{path.name}: screenshot unexpectedly small")
    print(f"VALID {path.name}: {width}x{height}, {len(data)} bytes")

missing = sorted(name for name in required if not (directory / name).is_file())
if missing:
    raise SystemExit("Missing route acceptance screenshots: " + ", ".join(missing))
for name in sorted(required):
    validate_png(directory / name)
print(f"Validated {len(required)} route-level UI screenshots.")
PY
if [[ "$?" -ne 0 && "$TEST_STATUS" -eq 0 ]]; then TEST_STATUS=1; fi

SCREENSHOT_STATUS=0
rm -f "$SCREENSHOT_DIR/welcome-api36.png" "$SCREENSHOT_DIR/screenshot-pull-error.txt" \
  "$SCREENSHOT_DIR/screenshot-install-error.txt" "$SCREENSHOT_DIR/screenshot-launch-error.txt"

APP_ID=""
if ! APP_ID="$(python3 - <<'PY'
from pathlib import Path
import re

content = Path("app/build.gradle.kts").read_text(encoding="utf-8")
match = re.search(r'(?m)^\s*applicationId\s*=\s*"([^"]+)"', content)
if match is None:
    raise SystemExit("Could not derive applicationId from app/build.gradle.kts.")
print(match.group(1))
PY
)"; then
  echo "Could not determine the debug application ID."
  SCREENSHOT_STATUS=1
fi

DEBUG_APK="app/build/outputs/apk/debug/app-debug.apk"
if [[ -n "$APP_ID" && "$SCREENSHOT_STATUS" -eq 0 ]]; then
  if [[ ! -s "$DEBUG_APK" ]]; then
    echo "The debug APK is missing; cannot relaunch the production Activity for screenshot capture."
    SCREENSHOT_STATUS=1
  else
    # connectedDebugAndroidTest may remove the target APK during runner teardown.
    # Reinstall the same validated debug APK, launch the real Welcome Activity,
    # then let adb (shell identity) capture the rendered display. No app storage
    # permission or app-side shell-command handoff is required.
    adb install -r "$DEBUG_APK" > "$SCREENSHOT_DIR/screenshot-install-error.txt" 2>&1 || SCREENSHOT_STATUS=$?
    if [[ "$SCREENSHOT_STATUS" -eq 0 ]]; then
      adb shell am force-stop "$APP_ID" || SCREENSHOT_STATUS=$?
    fi
    if [[ "$SCREENSHOT_STATUS" -eq 0 ]]; then
      adb shell am start -W -n "$APP_ID/com.example.MainActivity" \
        > "$SCREENSHOT_DIR/screenshot-launch-error.txt" 2>&1 || SCREENSHOT_STATUS=$?
    fi
    if [[ "$SCREENSHOT_STATUS" -eq 0 ]]; then
      # SceneView/Filament needs a few real frames after cold process launch.
      sleep 12
      adb shell dumpsys activity activities > "$OUTPUT_DIR/activity-before-screenshot.txt" 2>&1 || true
      if ! grep -q "$APP_ID/com.example.MainActivity" "$OUTPUT_DIR/activity-before-screenshot.txt"; then
        echo "The FolioVault MainActivity was not the resumed activity at screenshot time."
        SCREENSHOT_STATUS=1
      fi
    fi
    if [[ "$SCREENSHOT_STATUS" -eq 0 ]]; then
      adb shell mkdir -p /sdcard/Download || SCREENSHOT_STATUS=$?
    fi
    if [[ "$SCREENSHOT_STATUS" -eq 0 ]]; then
      adb shell screencap -p "$DEVICE_SCREENSHOT" || SCREENSHOT_STATUS=$?
    fi
    if [[ "$SCREENSHOT_STATUS" -eq 0 ]]; then
      adb pull "$DEVICE_SCREENSHOT" "$SCREENSHOT_DIR/welcome-api36.png" \
        2> "$SCREENSHOT_DIR/screenshot-pull-error.txt" || SCREENSHOT_STATUS=$?
    fi
  fi
fi
if [[ "$SCREENSHOT_STATUS" -ne 0 || ! -s "$SCREENSHOT_DIR/welcome-api36.png" ]]; then
  echo "The instrumented test did not produce a readable Welcome screenshot artifact."
  if [[ "$TEST_STATUS" -eq 0 ]]; then TEST_STATUS=1; fi
else
  python3 - "$SCREENSHOT_DIR/welcome-api36.png" <<'PY'
from pathlib import Path
import struct
import sys
import zlib

path = Path(sys.argv[1])
data = path.read_bytes()
signature = b"\x89PNG\r\n\x1a\n"
if not data.startswith(signature):
    raise SystemExit("PNG signature is missing or invalid.")

offset = len(signature)
seen_ihdr = False
seen_idat = False
seen_iend = False
while offset < len(data):
    if offset + 12 > len(data):
        raise SystemExit("PNG chunk header or CRC is truncated.")
    length = struct.unpack(">I", data[offset:offset + 4])[0]
    kind = data[offset + 4:offset + 8]
    end = offset + 12 + length
    if end > len(data):
        raise SystemExit(f"PNG {kind!r} chunk is truncated.")
    payload = data[offset + 8:offset + 8 + length]
    expected_crc = struct.unpack(">I", data[offset + 8 + length:end])[0]
    actual_crc = zlib.crc32(kind + payload) & 0xffffffff
    if actual_crc != expected_crc:
        raise SystemExit(f"PNG {kind!r} chunk CRC does not match.")
    if not seen_ihdr:
        if kind != b"IHDR" or length != 13:
            raise SystemExit("PNG does not begin with a valid IHDR chunk.")
        width, height = struct.unpack(">II", payload[:8])
        if width == 0 or height == 0:
            raise SystemExit("PNG dimensions must be non-zero.")
        seen_ihdr = True
    elif kind == b"IHDR":
        raise SystemExit("PNG contains more than one IHDR chunk.")
    if kind == b"IDAT":
        seen_idat = True
    if kind == b"IEND":
        if length != 0:
            raise SystemExit("PNG IEND chunk must be empty.")
        seen_iend = True
        offset = end
        break
    offset = end

if not (seen_ihdr and seen_idat and seen_iend):
    raise SystemExit("PNG is missing a required IHDR, IDAT or IEND chunk.")
if offset != len(data):
    raise SystemExit("PNG contains unexpected trailing bytes.")
if len(data) < 1024:
    raise SystemExit(f"PNG is unexpectedly small ({len(data)} bytes).")
print(f"Validated PNG: {width}x{height}, {len(data)} bytes.")
PY
  if [[ "$?" -ne 0 ]]; then
    echo "The Welcome screenshot artifact is not a structurally valid PNG."
    if [[ "$TEST_STATUS" -eq 0 ]]; then TEST_STATUS=1; fi
  fi
fi

adb logcat -d -v threadtime > "$OUTPUT_DIR/logcat.txt" 2>&1 || {
  echo "Could not collect emulator logcat."
  if [[ "$TEST_STATUS" -eq 0 ]]; then TEST_STATUS=1; fi
}
adb devices -l > "$OUTPUT_DIR/adb-devices.txt" 2>&1 || true
adb shell dumpsys activity activities > "$OUTPUT_DIR/activity.txt" 2>&1 || true

exit "$TEST_STATUS"
