#!/usr/bin/env bash
set -euo pipefail

# Builds a fully self-contained Horizon-Weather-x86_64.AppImage
# bundling a trimmed JRE + Compose Multiplatform Desktop + Skiko Linux libs.

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
BUILD_DIR="$ROOT_DIR/build"
DIST_DIR="$BUILD_DIR/compose/binaries/main/app/HorizonWeather"
APPDIR="$BUILD_DIR/HorizonWeather.AppDir"
OUT="$ROOT_DIR/Horizon-Weather-x86_64.AppImage"

# Reuse cached appimagetool if available, otherwise download it
TOOL="$BUILD_DIR/appimagetool-x86_64.AppImage"
CACHED_TOOL="/home/david/.gemini/antigravity/scratch/logiforge/build/appimagetool-x86_64.AppImage"

mkdir -p "$BUILD_DIR"

echo "1. Building self-contained Compose Desktop distributable..."
"$ROOT_DIR/gradlew" -p "$ROOT_DIR" createDistributable

if [[ ! -d "$DIST_DIR" ]]; then
  echo "ERROR: Expected distributable at $DIST_DIR" >&2
  exit 1
fi

echo "2. Assembling AppDir..."
rm -rf "$APPDIR"
mkdir -p "$APPDIR/usr/lib" "$APPDIR/usr/bin"
cp -a "$DIST_DIR" "$APPDIR/usr/lib/horizon-weather"

cat > "$APPDIR/usr/bin/horizon-weather" <<'EOF'
#!/usr/bin/env bash
set -euo pipefail
HERE="$(dirname "$(readlink -f "$0")")"
exec "$HERE/../lib/horizon-weather/bin/HorizonWeather" "$@"
EOF
chmod +x "$APPDIR/usr/bin/horizon-weather"

cat > "$APPDIR/AppRun" <<'EOF'
#!/usr/bin/env bash
set -euo pipefail
HERE="$(dirname "$(readlink -f "$0")")"
export _JAVA_AWT_WM_NONREPARENTING=1
exec "$HERE/usr/bin/horizon-weather" "$@"
EOF
chmod +x "$APPDIR/AppRun"

cp "$ROOT_DIR/packaging/horizon-weather.desktop" "$APPDIR/horizon-weather.desktop"
cp "$ROOT_DIR/packaging/horizon-weather.png" "$APPDIR/horizon-weather.png"
cp "$ROOT_DIR/packaging/horizon-weather.png" "$APPDIR/.DirIcon"

if [[ ! -x "$TOOL" ]]; then
  if [[ -x "$CACHED_TOOL" ]]; then
    cp "$CACHED_TOOL" "$TOOL"
  else
    echo "Downloading appimagetool..."
    curl -fsSL -o "$TOOL" \
      "https://github.com/AppImage/appimagetool/releases/download/continuous/appimagetool-x86_64.AppImage"
    chmod +x "$TOOL"
  fi
fi

echo "3. Packing $OUT with embedded GitHub Releases zsync update info..."
STAGE_DIR="$BUILD_DIR/out"
STAGE_OUT="$STAGE_DIR/$(basename "$OUT")"
UPDATE_INFO="gh-releases-zsync|darkside281|HorizonWeather_Linux|latest|Horizon-Weather-x86_64.AppImage.zsync"
rm -rf "$STAGE_DIR"
mkdir -p "$STAGE_DIR"
(
  cd "$STAGE_DIR"
  ARCH=x86_64 APPIMAGE_EXTRACT_AND_RUN=1 "$TOOL" -u "$UPDATE_INFO" "$APPDIR" "$STAGE_OUT"
)
chmod +x "$STAGE_OUT"
mv -f "$STAGE_OUT" "$OUT"
if [[ -f "$STAGE_OUT.zsync" ]]; then
  mv -f "$STAGE_OUT.zsync" "$OUT.zsync"
  echo "Generated zsync file: $OUT.zsync"
fi
echo "Done! Standalone AppImage size: $(du -h "$OUT" | cut -f1)"
echo "Launch with: $OUT"
