#!/usr/bin/env bash
set -euo pipefail

IMAGE_NAME="streamsphere-android-builder:latest"
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "==> Building Docker Android SDK builder image (cached after first run)..."
docker build -t "${IMAGE_NAME}" -f "${PROJECT_DIR}/docker/Dockerfile.android-builder" "${PROJECT_DIR}/docker"

echo "==> Compiling Android TV APK inside Docker..."
docker run --rm \
  -v "${PROJECT_DIR}:/workspace" \
  -v streamsphere_gradle_cache:/root/.gradle \
  -w /workspace \
  "${IMAGE_NAME}" \
  bash -c "gradle --no-daemon assembleDebug"

mkdir -p "${PROJECT_DIR}/dist"
cp "${PROJECT_DIR}/app/build/outputs/apk/debug/app-debug.apk" "${PROJECT_DIR}/dist/StreamSphereTV-debug.apk"

echo ""
echo "✅ APK built successfully:"
ls -lh "${PROJECT_DIR}/dist/StreamSphereTV-debug.apk"
