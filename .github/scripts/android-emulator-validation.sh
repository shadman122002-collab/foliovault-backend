#!/usr/bin/env bash
set -uo pipefail

OUTPUT_DIR="app/build/outputs/connected_android_test_additional_output"
SCREENSHOT_DIR="app/build/reports/ui-acceptance"
DEVICE_SCREENSHOT="/sdcard/Download/foliovault-welcome-api36.png"
mkdir -p "$OUTPUT_DIR" "$SCREENSHOT_DIR" || {
  echo "Could not create Android diagnostic output directories."
  exit 1
}

# Clear stale output before launching the test. The instrumentation test exports
# the screenshot while the target package is still installed, then this step
# retrieves the shared-storage copy after Gradle tears down the test packages.
adb shell rm -f "$DEVICE_SCREENSHOT" /sdcard/Download/foliovault-welcome-api36-export.err || true

TEST_STATUS=0
./gradlew --no-daemon --stacktrace :app:connectedDebugAndroidTest || TEST_STATUS=$?

SCREENSHOT_STATUS=0
rm -f "$SCREENSHOT_DIR/welcome-api36.png" "$SCREENSHOT_DIR/screenshot-pull-error.txt"
adb pull "$DEVICE_SCREENSHOT" "$SCREENSHOT_DIR/welcome-api36.png" \
  2> "$SCREENSHOT_DIR/screenshot-pull-error.txt" || SCREENSHOT_STATUS=$?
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
