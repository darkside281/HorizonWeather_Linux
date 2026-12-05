#!/usr/bin/env bash
set -euo pipefail

# Builds a single-file installable Horizon-Weather.flatpak bundle.

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
BUILD_DIR="$ROOT_DIR/build"
DIST_DIR="$BUILD_DIR/compose/binaries/main/app/HorizonWeather"
FP_BUILD="$BUILD_DIR/flatpak-build"
FP_REPO="$BUILD_DIR/flatpak-repo"
OUT="$ROOT_DIR/Horizon-Weather.flatpak"

# 1. Ensure flatpak-builder is installed
if ! command -v flatpak-builder >/dev/null 2>&1; then
  echo "flatpak-builder is not installed."
  echo "Install it first with:  sudo pacman -S flatpak-builder"
  exit 1
fi

# 2. Build self-contained Compose Desktop distributable
echo "1. Building self-contained Compose Desktop distributable..."
"$ROOT_DIR/gradlew" -p "$ROOT_DIR" createDistributable

if [[ ! -d "$DIST_DIR" ]]; then
  echo "ERROR: Expected distributable at $DIST_DIR" >&2
  exit 1
fi

# 3. Build Flatpak repo & export single-file .flatpak bundle
echo "2. Building Flatpak bundle..."
rm -rf "$FP_BUILD" "$FP_REPO"
flatpak-builder --user --force-clean --repo="$FP_REPO" "$FP_BUILD" \
  "$ROOT_DIR/packaging/io.horizon.Weather.yml"

flatpak build-bundle "$FP_REPO" "$OUT" io.horizon.Weather
echo ""
echo "Done! Built: $OUT ($(du -h "$OUT" | cut -f1))"
echo "Install with:  flatpak install --user $OUT"
echo "Run with:      flatpak run io.horizon.Weather"
