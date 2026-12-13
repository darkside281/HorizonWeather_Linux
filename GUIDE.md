# Horizon Weather (Linux) — User Guide

Welcome to **Horizon Weather for Linux**! This guide walks through every screen, weather card, taskbar popup, KDE desktop widget, and setting in plain English so you know what every title and option means.

---

## 1. Live Alpine Landscape, Weather Brief & Hourly Forecast

<p align="center">
  <img src="screenshots/day-overview.png" alt="Daytime Landscape, Weather Brief, Hourly Forecast and 10-Day Forecast" width="820" />
</p>

<p align="center">
  <img src="screenshots/main-overview.png" alt="Nighttime Illustrated Landscape with Seasonal Lights" width="820" />
</p>

### Top Toolbar Buttons (Right Side)
- **🔍 Search:** Search for any town, city, postcode, or exact `latitude, longitude` and save it to your city list. You can also click directly on the city name (e.g. `Erith`) to open Search.
- **⚙ Settings:** Opens the tabbed Settings dialog (**General**, **Scene**, **Widget** on KDE Plasma, **System**, and **About**).
- **🎯 Location (GPS / Network):** Detects your current location automatically via IP geolocation + OpenStreetMap reverse geocoding.
- **↻ Refresh:** Fetches the latest live forecast from Open-Meteo and immediately syncs the taskbar popup and KDE desktop widget.

### Switching Saved Cities
- Drag horizontally on the top weather area (or click the small dots below the *Feels like* line) to switch between saved locations.

### Interactive Landscape Touches
The animated alpine scene reacts live to all **15 weather conditions** (*Clear Sky, Partly Cloudy, Mostly Cloudy, Overcast, Golden Hour, Drizzle, Light Rain, Rain, Sleet & Freezing Rain, Thunderstorms, Hailstorm, Snow Flurries, Heavy Snow / Blizzard, Foggy, Clear Night*), time of day, wind speed (bending trees & blowing chimney smoke), frost, and seasonal holidays — and responds to clicks:
- **Click the sky (daytime):** Releases a flock of flapping alpine birds.
- **Click the sky (nighttime):** Launches a shooting star behind the mountains — or fireworks on celebration nights (*New Year's Eve, Bonfire Night, Diwali, Lunar New Year*).
- **Click the river:** Sends ripples across the water.
- **Click the cabin:** Toggles the warm indoor cabin window glow.

### Weather Brief
- Gives a one-line plain-English summary of what the next several hours feel like (starts collapsed so the dashboard stays clean).
- **Click the card** to expand the full bullet-point breakdown (current feel, high/low range, rain outlook, frost watch, and air quality) — click again to collapse.

### Hourly Forecast & 48-Hour / 7-Day Hourly Breakdown
- Shows upcoming hours at a glance with rain chances (highlighted in blue when rain is likely), a smooth temperature curve, and a golden **Sunset** marker.
- Scroll horizontally using **mouse-drag**, the **scrollbar**, or the **`<` / `>`** buttons.
- Click **`48-hour forecast >`** (bottom right) to open the **7-Day Expandable Hourly Forecast**, switch day tabs (`TODAY`, `TOMORROW`, etc.), and click any hour for full details (Feels Like, Humidity, UV, Wind & Gusts, Visibility, Cloud Cover, Dew Point, and Pressure).

---

## 2. Outdoor Comfort, Wind & 10-Day Forecast

### Today's Temperature & On This Day Last Year
- **Today's Temperature** compares today's warmth directly against yesterday (e.g. *Warmer than yesterday — 6° ↑*), alongside an **On This Day Last Year** historical comparison.

### Outdoor & Comfort Card
Plain-English activity scores so you can plan your day without decoding raw weather numbers:
- **Umbrella:** Tells you whether to leave it at home, pack one just in case, or bring a waterproof coat when strong gusts would flip an umbrella.
- **Stargazing:** Rates tonight's sky visibility using cloud cover and moonlight.
- **Running / Walking:** Rates outdoor comfort from temperature, wind, and rain.
- **Laundry:** Tells you how well washing will dry outdoors based on humidity, breeze, and rain risk.
- **Driving:** Rates road visibility and weather safety.

### Wind: Next Hour
- **From / Speed / Max gusts:** Shows wind direction, steady speed, and peak gusts.
- **Live Compass:** Arrow points in the wind direction with current speed in the center.
- **Strength Bar (`Calm` → `Hurricane force`):** Shows how strong the wind feels on the Beaufort scale.

### 10-Day Forecast
- Each row shows the day, weather icon, remaining rain chance (for **Today**, calculated from the *remaining* hours of today so already-passed overnight rain doesn't skew the forecast), wind speed/direction, and a color-coded low-to-high temperature bar.
- **Click any day** to open a detailed daily summary popup, and click **`View hourly breakdown ›`** to jump straight to that day's hour-by-hour forecast.

---

## 3. Precipitation, Live Radar & Air Quality

<p align="center">
  <img src="screenshots/radar-and-details.png" alt="Precipitation, Air Quality, Live Radar, Sun and Moon, and Metrics" width="820" />
</p>

### Next-Hour Rain & Precipitation Chart
- When rain is approaching within the next hour, a **Next-Hour Rain** 15-minute timeline appears automatically near the top of the dashboard.
- The **Precipitation** bar chart displays expected rainfall (`mm/hr`) hour by hour so you can tell light drizzle from heavier downpours.

### Live Weather Radar
- Loads automatically on Linux desktop using keyless **Esri Dark Gray** map tiles + live **RainViewer** radar & cloud overlays.
- Switch layers along the top (**Radar**, **Rain**, **Clouds**), use **`-` / `+`** to zoom, click **`Expand`** for a full-screen interactive map, or click **`Open Windy`** to open the exact coordinates on Windy.com in your browser.

### Air Quality & Pollen
- **Air Quality** displays the European AQI rating bar (`Good`, `Fair`, `Moderate`, `Poor`) plus three plain-English indicators: **Fine dust & smoke** (PM2.5), **Coarse dust & grit** (PM10), and **Traffic & exhaust fumes** (NO₂).
- **Pollen** breaks down **Tree**, **Grass**, and **Weed** levels with easy color bars. Click **`Hourly & advice >`** for a 3-day hourly pollen outlook and hay-fever tips.

---

## 4. Sun, Moon & Visual Weather Tiles

### Sun & Daylight Card
- Shows **Daylight duration** & **Daylight remaining** during the day, or **Night duration** & **Night remaining** after sunset.
- The glowing golden dot tracks live progress along the arc between **Sunrise** and **Sunset**.

### Moon & Lunar Calendar Card
- Displays the live **Moon phase** illustration, phase name (e.g. *Waxing Crescent*), **Age** in days, and **Illumination %**.
- When the Moon is above the horizon, its marker glides along the dashed arc from **Moonrise** to **Moonset**. When below the horizon, the marker parks at the matching edge and displays **`Rises at ...`** or **`Set at ...`**.
- Click the Moon card (or **`Lunar calendar ›`**) to open the **28-Day Lunar Calendar** showing upcoming New Moon, First Quarter, Full Moon, and Last Quarter dates.

### 6 Visual Weather Tiles
- **UV Index:** Rainbow bar with current UV level and clear sunscreen advice (*Safe — no SPF needed*, *Wear SPF 30+*, etc.).
- **Humidity:** Current moisture % and plain-English comfort feel (*Dry air*, *Feels comfortable*, *Slightly damp*, *Very damp & sticky*).
- **Wind:** Compact live compass with steady speed and gusts.
- **Dew Point:** Plain-English feel of how crisp or muggy the air feels outside.
- **Pressure:** Radial dial showing barometric pressure (`hPa`) and trend (*Steady*, *Rising*, *Falling*).
- **Visibility:** Clear viewing distance (`km` or `mi`) plus current cloud cover %.

---

## 5. Taskbar System Tray & Quick Forecast Popup

<p align="center">
  <img src="screenshots/tray-quick-forecast.png" alt="Taskbar Quick Forecast Popup" width="440" />
</p>

Horizon Weather includes a pure-JVM **D-Bus `StatusNotifierItem`** taskbar tray icon styled to match monochrome dark panels:
- **Left-click the tray icon:** Immediately opens/closes the **Horizon Quick Forecast** popup right above your taskbar.
  - **7 Days tab:** Shows Today + next 6 days with weather icons, rain percentages (including `0%`), and high/low temps.
  - **Details tab:** 2×3 quick grid for Feels Like & Dew Point, Wind & Gusts, Humidity & Cloud Cover, Pressure & Trend, UV & AQI, and Sun & Moon.
  - **Header buttons:** Refresh (`↻`), Open Full App (`⤢`), Settings (`⚙`), and Close (`×`).
  - **City switcher:** Use `<` / `>` arrows around the city name if you have multiple saved cities.
- **Right-click the tray icon:** Opens a compact Horizon menu (**Open / Hide Horizon Weather**, **Refresh Weather**, **Quit**).
- **Middle-click the tray icon:** Triggers an instant background weather refresh.

---

## 6. Built-in KDE Plasma 6 Desktop Widget

<p align="center">
  <img src="screenshots/settings-widget.png" alt="Settings Widget Tab for KDE Plasma 6" width="640" />
</p>

On **KDE Plasma 6**, Horizon Weather includes a native desktop & panel Plasmoid (`io.horizon.weather.widget`) synced live with the app:

1. Open **Settings → Widget** and click **Install KDE Widget** (or **Update KDE Widget** after an app update).
2. Right-click your KDE desktop → **Add or Manage Widgets...** → search **Horizon Weather** and drag it onto your desktop (or panel).
3. If the widget icon or an update doesn't appear immediately due to Plasma's cache, click **Reload KDE Plasma Shell (Fix / Apply Update)** right inside **Settings → Widget**.

### 5 Built-in Widget Styles
Switch styles live anytime in **Settings → Widget**:
1. **Horizon Classic Glass:** Balanced frosted card with current weather, extra metrics, and multi-day strip.
2. **Horizon Living Alpine:** Miniature illustrated Horizon mountains, glowing sun/moon, cozy cabin, and bottom forecast bar.
3. **Transparent Clock & Forecast:** Wallpaper-blending hero clock + sunrise/sunset + full-width multi-day strip.
4. **Minimal Corner Pill:** Ultra-compact rounded badge for a desktop corner.
5. **Hourly Sparkline & AQI:** Next-12h smooth temperature curve + live Air Quality badge.

---

## 7. Settings Guide (All Tabs)

<p align="center">
  <img src="screenshots/settings.png" alt="Settings General Tab" width="640" />
</p>

Click **⚙** in the top bar (or in the Quick Forecast tray popup) to open Settings:

### General Tab
- **Location Mode:** Choose **Automatic Location** (IP geolocation) or **Manual Location Input** (stay locked to a chosen city or coordinates).
- **Temperature / Wind & Distance:** Toggle `°C` / `°F` and `km/h & km` / `mph & miles`.
- **Major Weather Warnings:** High-urgency desktop popups (`notify-send`) for severe storms, high winds, heavy rain, heavy snow, hail, and sleet/ice.
- **Everyday Rain & Frost Alerts:** Normal desktop popups for rain starting soon (≥60% & ≥0.3 mm/hr), frost & ice watch, and freezing fog.
- **Test Desktop Popup (`Send Test`):** Appears whenever either alert toggle is enabled so you can test desktop notifications immediately.
- **Auto-Refresh Interval:** Background refresh frequency (`15m`, `30m`, `1h`, or `Off`).
- **Start on Login (Hidden):** Automatically creates `~/.config/autostart/horizon-weather.desktop` launching Horizon Weather silently to the tray with `--hidden`.
- **Minimize to Taskbar Tray:** Closing the main window hides it to the tray so alerts and the KDE widget keep updating in the background.
- **Saved Locations:** Click any saved city to switch to it, or remove it with `×`.

### Scene Tab
- **Seasonal & Holiday Scenes:** Automatically decorates the alpine landscape for **15 global holidays & seasonal moments** (Christmas, Easter, Diwali, Holi, Eid, Hanukkah, Vesak, Lunar New Year, New Year's Eve, Spring Blossoms, Midsummer, Valentine's Day, St. Patrick's Day, Halloween, and Bonfire Night).
- **Holidays & Traditions to Show:** Toggle individual categories on or off.
- **Animation Preview Bar:** Shows a developer bar on the main screen to preview any of the 15 weather conditions, Day/Night, **`❄ Frost`**, Wind speeds, and all 15 Holiday scenes on demand.

### Widget Tab *(KDE Plasma Only)*

- **Install / Update / Remove KDE Widget** + **Reload KDE Plasma Shell** fix button.
- **Widget Design Style:** Switch live between all 5 styles.
- **Accent Color & Background Color:** 6 curated accent swatches and 6 background swatches (*Midnight Navy, Pure Obsidian, Deep Slate, Nordic Pine, Cosmic Plum, Frosted Light*).
- **Layout & Display:** Toggle **Show Clock**, **24-Hour Clock**, **Show Extra Metrics**, **Forecast Days** (`3`–`7`), **Background Opacity** (`0%`–`95%`), and **Text Size** (`Small`, `Normal`, `Large`).

### System Tab

<p align="center">
  <img src="screenshots/settings-system.png" alt="Settings System Diagnostics Tab" width="640" />
</p>

- Automatically detects your **Operating System**, **Desktop / WM** (KDE Plasma, GNOME, Hyprland, Sway, XFCE, etc.), **Display Session** (Wayland / X11), and **Package Format** (AppImage / Flatpak).
- Shows a live checklist of **Installed**, **Optional**, and **Missing** extras (`StatusNotifierItem`, `xdg-open`, `notify-send`, autostart, FUSE, GNOME AppIndicator, Hyprland/Sway float rules) with one-click **Copy** install commands tailored to your distro (`pacman`, `apt`, `dnf`, `zypper`).

### About Tab
- Displays your installed version and a **`Check for Updates`** button.
- When running as an **AppImage**, new GitHub releases can be downloaded right inside the app with a live progress bar and applied with **`Restart to Apply`** (Gear Lever `.zsync` updates are also supported).

---

## 8. Hyprland + Noctalia Setup Guide (CachyOS Lua)

Horizon Weather's system tray icon and Quick Forecast popup work cleanly on **Hyprland** (including CachyOS setups with **Noctalia** and Lua configs). Follow these two quick steps if the tray icon is hidden or the popup tiles instead of floating:

### 1. Enable the System Tray Widget in Noctalia
By default on some Noctalia setups, `[widget.tray]` is defined but not added to the bar, so `StatusNotifierItem` icons (including Horizon Weather) are active on D-Bus but hidden.

1. Ensure `[widget.tray]` exists in `~/.config/noctalia/config.toml` (set `show_tooltip = true` if you want weather hover tooltips):
   ```toml
   [widget.tray]
   capsule = false
   show_tooltip = true
   type = "tray"
   ```
2. Add `"tray"` to `[bar.default]`'s `end` (or `start`/`center`) array in `~/.config/noctalia/config.toml`:
   ```toml
   [bar.default]
   # Add "tray" where you want tray icons to appear:
   end = [ "tray", "localsend", "home", "volume", "network", "weather", "battery", "clock", "session" ]
   ```
   > **Important Noctalia gotcha (`settings.toml` override):** If you have ever edited bar settings through Noctalia's Settings GUI, Noctalia saves runtime overrides in `~/.local/state/noctalia/settings.toml`, which takes precedence over `~/.config/noctalia/config.toml`. Check if `[bar.default]` → `end = [...]` exists in `~/.local/state/noctalia/settings.toml` and add `"tray"` there too (or add the Tray widget directly through Noctalia's Settings UI).
3. Validate and reload Noctalia:
   ```bash
   noctalia config validate ~/.config/noctalia/config.toml
   noctalia msg config-reload
   ```
   *(You can confirm `"tray"` is active in the merged config with `noctalia config export`.)*

### 2. Float & Anchor the Horizon Tray Popups in Hyprland
- **CachyOS Lua config (`~/.config/hypr/hyprland.lua`):** Add this rule to `~/.config/hypr/config/windowrules.lua`:
  ```lua
  hl.window_rule({ match = { title = "^(Horizon Quick Forecast|Horizon Menu)$" }, float = true })
  ```
  **Recommended for top-bar setups (Noctalia / Waybar) with focus-follows-mouse:** Anchor the popup right under the cursor at the top bar so moving your mouse down from the tray icon doesn't cross a background window and steal focus:
  ```lua
  hl.window_rule({
      match           = { title = "^(Horizon Quick Forecast|Horizon Menu)$" },
      float           = true,
      persistent_size = false,
      no_anim         = true,
      move            = { "max(8, min(cursor_x - (window_w*0.50), monitor_w - window_w - 8))", "26" },
  })
  ```
- **Standard `.conf` config (`~/.config/hypr/hyprland.conf`):**
  ```ini
  windowrule = float, title:^(Horizon Quick Forecast|Horizon Menu)$
  ```
- Then reload Hyprland:
  ```bash
  hyprctl reload
  ```

