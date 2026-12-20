#!/usr/bin/env bash
set -euo pipefail

# Packages KhanKeys release distribution assets locally into dist/<tag>/
# Usage: ./scripts/package-release.sh [tag] [apk_path]
# Example: ./scripts/package-release.sh v1.6.3 app/build/outputs/apk/release/app-release.apk

TAG="${1:-v1.6.3}"
case "$TAG" in
  v*) ;;
  *)  TAG="v$TAG" ;;
esac
APK_SRC="${2:-app/build/outputs/apk/release/app-release.apk}"
OUT_DIR="dist/${TAG}"
APK_NAME="KhanKeys-${TAG}.apk"
SRC_ZIP="KhanKeys-${TAG}-Source.zip"
FULL_ZIP="KhanKeys-${TAG}-Full-Package.zip"

WORK_DIR="$(pwd)"
mkdir -p "$OUT_DIR"

echo "Packaging clean source archive: ${OUT_DIR}/${SRC_ZIP}"
if [ -d .git ]; then
  git archive --format=zip --prefix="KhanKeys-${TAG}-Source/" -o "${OUT_DIR}/${SRC_ZIP}" HEAD
else
  rm -f "${OUT_DIR}/${SRC_ZIP}"
  zip -r -9 "${OUT_DIR}/${SRC_ZIP}" . \
    -x ".git/*" \
    -x ".gradle/*" \
    -x ".kotlin/*" \
    -x "build/*" \
    -x "app/build/*" \
    -x ".build-outputs/*" \
    -x ".aistudio/*" \
    -x ".android-preview/*" \
    -x "dist/*" \
    -x "local.properties" \
    -x ".env" \
    -x ".env.*" \
    -x "*.jks" \
    -x "*.keystore" \
    -x "*.p12" \
    -x "*.pepk" \
    -x "*.apk" \
    -x "*.aab" \
    -x "*.zip" \
    -x "debug.keystore.base64" \
    -x ".idea/caches/*" \
    -x ".idea/workspace.xml"
fi

if [ -s "$APK_SRC" ]; then
  cp "$APK_SRC" "${OUT_DIR}/${APK_NAME}"

  if [ -n "${ANDROID_SDK_ROOT:-}" ] && [ -d "${ANDROID_SDK_ROOT}/build-tools" ]; then
    AAPT2="$(find "${ANDROID_SDK_ROOT}/build-tools" -name aapt2 | sort -V | tail -n1 || true)"
    APKSIGNER="$(find "${ANDROID_SDK_ROOT}/build-tools" -name apksigner | sort -V | tail -n1 || true)"
    if [ -n "$AAPT2" ]; then
      echo "=== APK Metadata ==="
      "$AAPT2" dump badging "${OUT_DIR}/${APK_NAME}" | grep -E "^(package:|minSdkVersion:|targetSdkVersion:|application-label:)" || true
    fi
    if [ -n "$APKSIGNER" ]; then
      echo "=== APK Signature ==="
      "$APKSIGNER" verify --print-certs "${OUT_DIR}/${APK_NAME}"
    fi
  fi

  STAGE_DIR="$(mktemp -d)"
  trap 'rm -rf "$STAGE_DIR"' EXIT
  cp "${OUT_DIR}/${APK_NAME}" "$STAGE_DIR/"
  cp "${OUT_DIR}/${SRC_ZIP}" "$STAGE_DIR/"
  [ -f "README.md" ] && cp "README.md" "$STAGE_DIR/"
  [ -f "RELEASE_NOTES.md" ] && cp "RELEASE_NOTES.md" "$STAGE_DIR/"
  (cd "$STAGE_DIR" && sha256sum "$APK_NAME" "$SRC_ZIP" > SHA256SUMS.txt)
  (cd "$STAGE_DIR" && zip -r -9 "${WORK_DIR}/${OUT_DIR}/${FULL_ZIP}" .)
  (cd "$OUT_DIR" && sha256sum "$APK_NAME" "$SRC_ZIP" "$FULL_ZIP" > SHA256SUMS.txt)
  echo "=== Distribution Assets Ready in ${OUT_DIR} ==="
  ls -lh "$OUT_DIR"
else
  echo "NOTE: No APK found at '$APK_SRC'. Created verified source archive only:"
  ls -lh "${OUT_DIR}/${SRC_ZIP}"
fi
