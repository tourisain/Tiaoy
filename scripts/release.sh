#!/usr/bin/env bash
# Build, sign, verify and archive a Tiaoy release.
#
#   ./scripts/release.sh            # bump patch (1.0.0 -> 1.0.1, code +1) and release
#   ./scripts/release.sh minor      # 1.0.0 -> 1.1.0
#   ./scripts/release.sh major      # 1.0.0 -> 2.0.0
#   ./scripts/release.sh none       # build the current version (first release)
#
# The script refuses to publish an APK whose signing certificate does not match
# signing/cert.sha256, and writes the verification log next to the APK.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

# The workspace can lose generated media files between sessions; make sure the
# launcher icons and the background grain exist before resource linking.
if [[ ! -f "$ROOT/app/src/main/res/mipmap-mdpi/ic_launcher_foreground.png" ||
      ! -f "$ROOT/app/src/main/res/mipmap-mdpi/ic_launcher_monochrome.png" ]]; then
  python3 "$ROOT/assets/icon/generate_icon.py" >/dev/null 2>&1 || true
fi
if [[ ! -f "$ROOT/app/src/main/res/drawable-nodpi/paper_grain.png" &&
      -f "$ROOT/assets/icon/paper_grain.png" ]]; then
  cp "$ROOT/assets/icon/paper_grain.png" "$ROOT/app/src/main/res/drawable-nodpi/paper_grain.png"
fi

MODE="${1:-patch}"
if [[ ! "$MODE" =~ ^(none|patch|minor|major)$ ]]; then
  echo "usage: $0 [none|patch|minor|major]" >&2
  exit 2
fi

ANDROID_HOME="${ANDROID_HOME:-/root/android-sdk}"
export ANDROID_HOME
APKSIGNER="${APKSIGNER:-$ANDROID_HOME/build-tools/37.0.0/apksigner}"
GRADLE_BIN="${GRADLE_BIN:-}"
if [[ -z "$GRADLE_BIN" ]]; then
  if [[ -x "$ROOT/gradlew" ]]; then
    GRADLE_BIN="$ROOT/gradlew"
  else
    GRADLE_BIN="/root/gradle-9.9.3/bin/gradle"
  fi
fi

if [[ ! -x "$APKSIGNER" ]]; then
  echo "apksigner not found at $APKSIGNER" >&2
  exit 1
fi
if [[ ! -f "$ROOT/signing/keystore.properties" ]]; then
  echo "missing signing/keystore.properties" >&2
  exit 1
fi
EXPECTED_SHA256="$(tr -d '[:space:]' < "$ROOT/signing/cert.sha256")"
if [[ -z "$EXPECTED_SHA256" ]]; then
  echo "missing signing/cert.sha256" >&2
  exit 1
fi

BACKUP="$(mktemp)"
cp "$ROOT/version.properties" "$BACKUP"
restore_version() {
  cp "$BACKUP" "$ROOT/version.properties"
  rm -f "$BACKUP"
}
trap restore_version ERR

BUMP_OUTPUT="$(python3 "$ROOT/scripts/bump_version.py" "$MODE")"
VERSION_CODE="$(printf '%s\n' "$BUMP_OUTPUT" | sed -n 's/^VERSION_CODE=//p')"
VERSION_NAME="$(printf '%s\n' "$BUMP_OUTPUT" | sed -n 's/^VERSION_NAME=//p')"
if [[ -z "$VERSION_CODE" || -z "$VERSION_NAME" ]]; then
  echo "could not determine version" >&2
  exit 1
fi
echo "==> Tiaoy ${VERSION_NAME} (versionCode ${VERSION_CODE})"

"$GRADLE_BIN" :app:assembleRelease --no-daemon

APK="$ROOT/app/build/outputs/apk/release/app-release.apk"
if [[ ! -f "$APK" ]]; then
  echo "release APK not produced" >&2
  exit 1
fi

mkdir -p "$ROOT/dist"
ARTIFACT="$ROOT/dist/Tiaoy-${VERSION_NAME}-${VERSION_CODE}.apk"
cp "$APK" "$ARTIFACT"
VERIFY_LOG="$ROOT/dist/verification-${VERSION_NAME}-${VERSION_CODE}.txt"

"$APKSIGNER" verify --verbose --print-certs "$ARTIFACT" > "$VERIFY_LOG" 2>&1
ACTUAL_SHA256="$(grep -m1 'Signer: certificate SHA-256 digest:' "$VERIFY_LOG" | sed 's/.*digest: //' | tr -d '[:space:]')"
NORMALIZED_EXPECTED="$(printf '%s' "$EXPECTED_SHA256" | tr -d ':' | tr '[:upper:]' '[:lower:]' | tr -d '[:space:]')"
NORMALIZED_ACTUAL="$(printf '%s' "$ACTUAL_SHA256" | tr -d ':' | tr '[:upper:]' '[:lower:]' | tr -d '[:space:]')"
if [[ "$NORMALIZED_ACTUAL" != "$NORMALIZED_EXPECTED" ]]; then
  echo "signature mismatch" >&2
  echo "expected: $EXPECTED_SHA256" >&2
  echo "actual:   $ACTUAL_SHA256" >&2
  cat "$VERIFY_LOG" >&2
  exit 1
fi
for scheme in \
  "Verified using v2 scheme (APK Signature Scheme v2): true" \
  "Verified using v3 scheme (APK Signature Scheme v3): true"; do
  if ! grep -Fq "$scheme" "$VERIFY_LOG"; then
    echo "missing signature scheme: $scheme" >&2
    cat "$VERIFY_LOG" >&2
    exit 1
  fi
done
if ! grep -Fq "Number of signers: 1" "$VERIFY_LOG"; then
  echo "unexpected number of signers" >&2
  cat "$VERIFY_LOG" >&2
  exit 1
fi

# Check the package metadata recorded by the build.
META="$ROOT/app/build/outputs/apk/release/output-metadata.json"
python3 - "$META" "$VERSION_CODE" "$VERSION_NAME" <<'PY'
import json, sys
meta_path, expected_code, expected_name = sys.argv[1], int(sys.argv[2]), sys.argv[3]
with open(meta_path, encoding="utf-8") as handle:
    meta = json.load(handle)
element = meta["elements"][0]
actual_code = int(element["versionCode"])
actual_name = element["versionName"]
app_id = meta.get("applicationId") or element.get("applicationId")
if actual_code != expected_code or actual_name != expected_name:
    raise SystemExit(f"version metadata mismatch: {actual_name} ({actual_code})")
if app_id != "com.tourisain.tiaoy":
    raise SystemExit(f"unexpected applicationId: {app_id}")
print(f"metadata ok: {app_id} {actual_name} ({actual_code})")
PY

( cd "$ROOT/dist" && sha256sum "$(basename "$ARTIFACT")" > "$(basename "$ARTIFACT").sha256" )

# Copy the signed installer to the user's workspace and the DSH output folder.
for DEST in "${TIAOY_OUTPUT_DIR:-/sdcard/Download/007}" "/sdcard/Download/DSH-Go"; do
  if [[ -d "$DEST" ]]; then
    cp "$ARTIFACT" "$DEST/"
    cp "$ARTIFACT.sha256" "$DEST/"
    echo "==> copied to $DEST/$(basename "$ARTIFACT")"
  fi
done

trap - ERR
rm -f "$BACKUP"

echo "==> signature verified: $ACTUAL_SHA256"