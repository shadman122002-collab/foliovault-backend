#!/usr/bin/env bash
set -euo pipefail

: "${GITHUB_SHA:?GITHUB_SHA is required}"
: "${GH_TOKEN:?GH_TOKEN is required}"
: "${ANDROID_HOME:?ANDROID_HOME is required}"

APK="app/build/outputs/apk/debug/app-debug.apk"
BUILD_TOOLS="$ANDROID_HOME/build-tools/37.0.0"
DEBUG_SERVER_URL="https://foliovault-staging-test-api.onrender.com"
# Keep published provenance aligned with the Debug BuildConfig target.
grep -Fq "$DEBUG_SERVER_URL" app/build.gradle.kts || {
  echo "Debug server URL in app/build.gradle.kts does not match APK provenance." >&2
  exit 1
}
test -s "$APK"
APK_BYTES="$(stat -c %s "$APK")"
test "$APK_BYTES" -gt 1000000
test "$APK_BYTES" -lt 100000000
test -x "$BUILD_TOOLS/apksigner"
test -x "$BUILD_TOOLS/aapt"

sha256sum "$APK" | tee app-debug.apk.sha256
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs "$APK" | tee app-debug.apk.metadata.txt
"$BUILD_TOOLS/aapt" dump badging "$APK" | tee -a app-debug.apk.metadata.txt
grep -F "name='com.aistudio.foliovault.x7m4k9'" app-debug.apk.metadata.txt
grep -E "Signer.*certificate SHA-256 digest:" app-debug.apk.metadata.txt
{
  printf 'source_sha=%s\n' "$GITHUB_SHA"
  printf 'release_type=debug-only; ephemeral CI signer; not production-signed\n'
  printf 'server=%s\n' "$DEBUG_SERVER_URL"
} > app-debug.apk.provenance.txt

RELEASE_TAG="foliovault-debug-candidate-${GITHUB_SHA:0:12}"
TITLE="FolioVault Debug Candidate (${GITHUB_SHA:0:12})"
NOTES="Debug-only test APK built from exact branch commit $GITHUB_SHA. This package uses the staging API and an ephemeral CI debug signer. It is not production-signed and is not a production release. Check the attached SHA-256, signer/package metadata and source provenance."

if gh release view "$RELEASE_TAG" >/dev/null 2>&1; then
  gh release upload "$RELEASE_TAG" "$APK" app-debug.apk.sha256 app-debug.apk.metadata.txt app-debug.apk.provenance.txt --clobber
  gh release edit "$RELEASE_TAG" --draft --prerelease --title "$TITLE" --notes "$NOTES"
else
  gh release create "$RELEASE_TAG" "$APK" app-debug.apk.sha256 app-debug.apk.metadata.txt app-debug.apk.provenance.txt --draft --prerelease --target "$GITHUB_SHA" --title "$TITLE" --notes "$NOTES"
fi

gh release view "$RELEASE_TAG" --json isDraft,isPrerelease,tagName,assets,url
