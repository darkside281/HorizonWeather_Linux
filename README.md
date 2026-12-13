<p align="center">
  <img src="packaging/logo.svg" alt="Horizon Weather Logo" width="128" />
</p>

<h1 align="center">Horizon Weather (Linux)</h1>

<p align="center">
  A native Linux desktop port of <strong>Horizon Weather</strong>, built with <strong>Kotlin</strong> and <strong>Compose Multiplatform (JVM Desktop)</strong> and packaged as a standalone <strong>AppImage</strong> and <strong>Flatpak</strong>.
</p>

<p align="center">
  📖 <strong><a href="GUIDE.md">Read the Full User Guide (GUIDE.md)</a></strong> — walkthrough of every card, icon, tray popup, KDE widget, and setting.
</p>

> [!NOTE]
> **Compatibility:** Only tested on **CachyOS** (Arch-based, KDE Plasma 6). Uses pure-JVM D-Bus `StatusNotifierItem` (no native `libayatana` / GTK tray `.so` dependencies), so it should also work on other x86_64 Linux distros and desktops; check **Settings → System** inside the app for distro-specific extras and copyable install commands.

## Screenshots

| Daytime Landscape, Weather Brief & Forecast | Nighttime Landscape & Seasonal Lights |
| :---: | :---: |
| ![Daytime Overview](screenshots/day-overview.png) | ![Nighttime Overview](screenshots/main-overview.png) |

| Live Radar, AQI & Sun/Moon | Taskbar Quick Forecast Popup |
| :---: | :---: |
| ![Radar and Details](screenshots/radar-and-details.png) | <img src="screenshots/tray-quick-forecast.png" alt="Taskbar Quick Forecast Popup" width="380" /> |

| Settings (General) | Settings (KDE Widget) | Settings (System Diagnostics) |
| :---: | :---: | :---: |
| ![Settings General](screenshots/settings.png) | ![Settings Widget](screenshots/settings-widget.png) | ![Settings System](screenshots/settings-system.png) |

## Features

- **Animated Procedural Alpine Landscape:** 15 weather conditions (*Clear Sky, Partly Cloudy, Mostly Cloudy, Overcast, Golden Hour, Drizzle, Light Rain, Rain, Sleet, Thunderstorms, Hailstorm, Snow Flurries, Heavy Snow / Blizzard, Foggy, Clear Night*), live Sun & Moon arcs, frost overlay, wind-reactive trees/smoke, interactive taps, and 15 optional global holiday & seasonal scenes.
- **Live Open-Meteo Forecasts:** Collapsible **Weather Brief**, hourly + 7-day expandable hourly forecast, remaining-hours Today accuracy, 10-day forecast, Yesterday & Last Year comparisons, Outdoor Comfort scores, Wind compass & Beaufort scale, and 28-day Lunar Calendar — no API key required.
- **Interactive Live Weather Radar:** Auto-loading keyless Esri Dark Gray map with live RainViewer precipitation & cloud layers, zoom controls, fullscreen mode, and one-click **Open Windy**.
- **Air Quality, Pollen & Desktop Alert Popups:** European AQI, PM2.5/PM10/NO₂, tree/grass/weed pollen breakdown, and split desktop notification toggles (**Major Weather Warnings** & **Everyday Rain & Frost Alerts**) with a built-in **Send Test** button.
- **Native D-Bus Taskbar Tray & Quick Forecast Popup:**
  - Pure-JVM `org.kde.StatusNotifierItem` (`ItemIsMenu = false`): **left-click** opens the Horizon Quick Forecast popup (**7 Days** & **Details** tabs), **right-click** opens the compact Horizon menu, and **middle-click** refreshes.
  - **Start on Login (Hidden)** (`--hidden`) and **Minimize to Taskbar Tray** options in **Settings → General**.
- **Built-in KDE Plasma 6 Desktop Widget (`io.horizon.weather.widget`):**
  - One-click **Install / Update / Remove** and **Reload KDE Plasma Shell** inside **Settings → Widget** (shown automatically on KDE Plasma desktops).
  - **5 live-switchable styles** (*Classic Glass*, *Living Alpine*, *Transparent Clock*, *Minimal Corner Pill*, *Hourly Sparkline & AQI*) with live Accent & Background color pickers, Opacity slider, Clock toggle, Forecast Days (`3`–`7`), and Text Size.
- **System Diagnostics Tab:** Auto-detects your OS, desktop/WM, session type, and installed/missing extras with one-click **Copy** install commands.
- **In-App GitHub AppImage Updater & Gear Lever Support:** Download & apply AppImage updates directly inside **Settings → About**, or use **Gear Lever** via the embedded `.zsync` metadata.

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

1. Download `Horizon-Weather-x86_64.flatpak` from the [Releases](https://github.com/darkside281/HorizonWeather_Linux/releases) page.
2. Install and run it:
   ```bash
   flatpak install --user Horizon-Weather-x86_64.flatpak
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
