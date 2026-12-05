<p align="center">
  <img src="packaging/logo.svg" alt="Horizon Weather Logo" width="128" />
</p>

<h1 align="center">Horizon Weather (Linux)</h1>

<p align="center">
  A native Linux desktop port of <strong>Horizon Weather</strong>, built with <strong>Kotlin</strong> and <strong>Compose Multiplatform (JVM Desktop)</strong> and packaged as a standalone <strong>AppImage</strong>.
</p>

> [!NOTE]
> **Compatibility:** Only tested on **CachyOS** (Arch-based, KDE Plasma). It should work on other x86_64 Linux distributions with `libayatana-appindicator3` / `StatusNotifierItem` support, though other distros and desktop environments are currently untested.

## Screenshots

| Illustrated Landscape & Forecast | Live Radar, AQI & Sun/Moon |
| :---: | :---: |
| ![Main Overview](screenshots/main-overview.jpg) | ![Radar and Details](screenshots/radar-and-details.jpg) |

<p align="center">
  <img src="screenshots/settings.png" alt="Settings" width="680" />
</p>

## Features

- **Animated Procedural Alpine Landscape:** Dynamic sky palettes, celestial bodies (sun & live moon phases), weather particles (rain, snow, lightning, clouds, fog), and optional seasonal decorations.
- **Live Open-Meteo Forecasts:** Hourly, 48-hour, and multi-day forecasts with temperature (°C / °F) and wind/distance (km/h & km or mph & miles) toggles — no API key required.
- **Interactive Live Weather Radar:** Keyless dark map with live RainViewer precipitation & infrared satellite cloud layers, zoom controls, fullscreen view, and one-click **Open Windy** in your browser.
- **Air Quality, Pollen & Alerts:** European AQI, PM2.5, tree/grass/weed pollen breakdown, severe weather alerts, and optional desktop notifications (`notify-send`).
- **Location Management:** Automatic IP geolocation + Nominatim reverse geocoding, city/postcode search, manual coordinate entry, and multiple saved locations.
- **Taskbar System Tray & Autostart:**
  - Crisp monochrome system tray icon via native Linux `StatusNotifierItem`.
  - **Start on Login (Hidden)** option in **Settings → General** (manages `~/.config/autostart/horizon-weather.desktop` with `--hidden`).
  - **Minimize to Taskbar Tray** when closing the window.
- **In-App Update Checker:** Check GitHub Releases directly from **Settings → About**.

## Installation & Usage

### AppImage

1. Download `Horizon-Weather-x86_64.AppImage` from the [Releases](https://github.com/darkside281/HorizonWeather_Linux/releases) page.
2. Make it executable and run it:
   ```bash
   chmod +x Horizon-Weather-x86_64.AppImage
   ./Horizon-Weather-x86_64.AppImage
   ```
3. To start hidden in the taskbar tray:
   ```bash
   ./Horizon-Weather-x86_64.AppImage --hidden
   ```
   Or enable **Start on Login (Hidden)** inside **Settings → General** after placing the AppImage in its permanent folder.

### Flatpak

1. Download `Horizon-Weather.flatpak` from the [Releases](https://github.com/darkside281/HorizonWeather_Linux/releases) page.
2. Install and run it:
   ```bash
   flatpak install --user Horizon-Weather.flatpak
   flatpak run io.horizon.Weather
   ```

Preferences are stored locally at `~/.config/horizon-weather/preferences.json`.

## Building from Source

Requirements:
- JDK 17 (with `jlink` / `jpackage`)
- `curl` (for AppImage) or `flatpak-builder` + `org.freedesktop.Sdk//24.08` (for Flatpak)

```bash
# Build AppImage + zsync
./build_appimage.sh

# Build Flatpak bundle
./build_flatpak.sh
```
