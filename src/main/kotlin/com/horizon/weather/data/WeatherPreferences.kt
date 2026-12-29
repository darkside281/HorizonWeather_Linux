package com.horizon.weather.data

import com.horizon.weather.model.HolidayCategory
import com.horizon.weather.model.SavedLocation
import com.horizon.weather.model.TempUnit
import com.horizon.weather.model.WeatherCondition
import com.horizon.weather.model.WeatherSnapshot
import com.horizon.weather.model.WindUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

enum class LocationMode {
    AUTOMATIC,
    MANUAL,
}

@Serializable
private data class DesktopPrefsData(
    val lastSnapshot: WeatherSnapshot? = null,
    val widgetSnapshot: WeatherSnapshot? = null,
    val widgetLocation: SavedLocation? = null,
    val savedLocations: List<SavedLocation> = emptyList(),
    val locationMode: LocationMode = LocationMode.AUTOMATIC,
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.KMH,
    val refreshIntervalMinutes: Int = 30,
    val devAnimationBarEnabled: Boolean = false,
    val widgetShowClock: Boolean = true,
    val widgetTextScale: Float = 1.0f,
    val widgetBgAlpha: Float = 0.72f,
    val widgetStyle: String = "classic",
    val widgetAccentHex: String = "#39C4F0",
    val widgetBgHex: String = "#0A1426",
    val widgetForecastDays: Int = 6,
    val widgetUse24HourClock: Boolean = true,
    val widgetShowExtraMetrics: Boolean = true,
    val seasonalDecorEnabled: Boolean = true,
    val fullScreenWeatherEffects: Boolean = false,
    val enabledHolidayCategories: Set<String>? = null,
    val alertNotificationsEnabled: Boolean = false,
    val majorWarningsEnabled: Boolean = false,
    val everydayAlertsEnabled: Boolean = false,
    val lastNotifKey: String = "",
    val lastNotifTimeMs: Long = 0L,
    val widgetAlwaysOnTop: Boolean = false,
    val minimizeToTray: Boolean = true,
    val dynamicTrayIcon: Boolean = true,
    val trayIconStyle: String = "white",
)

object WeatherPreferences {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val configFile: File by lazy {
        val xdg = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }
        val baseDir = if (xdg != null) File(xdg) else File(System.getProperty("user.home"), ".config")
        val appDir = File(baseDir, "horizon-weather")
        if (!appDir.exists()) appDir.mkdirs()
        File(appDir, "preferences.json")
    }

    @Volatile
    private var cache: DesktopPrefsData? = null

    @Synchronized
    private fun load(): DesktopPrefsData {
        cache?.let { return it }
        val loaded = if (configFile.exists()) {
            runCatching { json.decodeFromString<DesktopPrefsData>(configFile.readText()) }
                .getOrDefault(DesktopPrefsData())
        } else {
            DesktopPrefsData()
        }
        cache = loaded
        return loaded
    }

    @Synchronized
    private fun update(transform: (DesktopPrefsData) -> DesktopPrefsData) {
        val next = transform(load())
        cache = next
        runCatching {
            configFile.parentFile?.mkdirs()
            configFile.writeText(json.encodeToString(next))
        }
    }

    fun saveSnapshot(snapshot: WeatherSnapshot) = update { it.copy(lastSnapshot = snapshot) }

    fun loadSnapshotOrNull(): WeatherSnapshot? = load().lastSnapshot

    fun loadSnapshot(): WeatherSnapshot =
        loadSnapshotOrNull() ?: DemoWeatherFactory.snapshotFor(WeatherCondition.MOSTLY_CLOUDY)

    fun saveLocations(locations: List<SavedLocation>) = update { it.copy(savedLocations = locations) }

    fun loadLocations(): List<SavedLocation> = load().savedLocations

    fun saveWidgetLocation(location: SavedLocation?) = update {
        if (location == null) {
            it.copy(widgetLocation = null, widgetSnapshot = null)
        } else {
            it.copy(widgetLocation = location)
        }
    }

    fun loadWidgetLocation(): SavedLocation? = load().widgetLocation

    fun saveWidgetSnapshot(snapshot: WeatherSnapshot) = update { it.copy(widgetSnapshot = snapshot) }

    fun loadWidgetSnapshot(): WeatherSnapshot {
        val data = load()
        if (data.widgetLocation != null && data.widgetSnapshot != null) {
            return data.widgetSnapshot
        }
        return loadSnapshot()
    }

    fun saveLocationMode(mode: LocationMode) = update { it.copy(locationMode = mode) }
    fun loadLocationMode(): LocationMode = load().locationMode

    fun saveTempUnit(unit: TempUnit) = update { it.copy(tempUnit = unit) }
    fun loadTempUnit(): TempUnit = load().tempUnit

    fun saveWindUnit(unit: WindUnit) = update { it.copy(windUnit = unit) }
    fun loadWindUnit(): WindUnit = load().windUnit

    fun saveRefreshIntervalMinutes(minutes: Int) = update { it.copy(refreshIntervalMinutes = minutes) }
    fun loadRefreshIntervalMinutes(): Int = load().refreshIntervalMinutes

    fun saveDevAnimationBarEnabled(enabled: Boolean) = update { it.copy(devAnimationBarEnabled = enabled) }
    fun loadDevAnimationBarEnabled(): Boolean = load().devAnimationBarEnabled

    fun saveWidgetShowClock(show: Boolean) = update { it.copy(widgetShowClock = show) }
    fun loadWidgetShowClock(): Boolean = load().widgetShowClock

    fun saveWidgetTextScale(scale: Float) = update { it.copy(widgetTextScale = scale) }
    fun loadWidgetTextScale(): Float = load().widgetTextScale

    fun saveWidgetBgAlpha(alpha: Float) = update { it.copy(widgetBgAlpha = alpha) }
    fun loadWidgetBgAlpha(): Float = load().widgetBgAlpha

    fun saveWidgetStyle(style: String) = update { it.copy(widgetStyle = style) }
    fun loadWidgetStyle(): String = load().widgetStyle

    fun saveWidgetAccentHex(hex: String) = update { it.copy(widgetAccentHex = hex) }
    fun loadWidgetAccentHex(): String = load().widgetAccentHex

    fun saveWidgetBgHex(hex: String) = update { it.copy(widgetBgHex = hex) }
    fun loadWidgetBgHex(): String = load().widgetBgHex

    fun saveWidgetForecastDays(days: Int) = update { it.copy(widgetForecastDays = days.coerceIn(3, 7)) }
    fun loadWidgetForecastDays(): Int = load().widgetForecastDays.coerceIn(3, 7)

    fun saveWidgetUse24HourClock(use24h: Boolean) = update { it.copy(widgetUse24HourClock = use24h) }
    fun loadWidgetUse24HourClock(): Boolean = load().widgetUse24HourClock

    fun saveWidgetShowExtraMetrics(show: Boolean) = update { it.copy(widgetShowExtraMetrics = show) }
    fun loadWidgetShowExtraMetrics(): Boolean = load().widgetShowExtraMetrics

    fun saveWidgetAlwaysOnTop(alwaysOnTop: Boolean) = update { it.copy(widgetAlwaysOnTop = alwaysOnTop) }
    fun loadWidgetAlwaysOnTop(): Boolean = load().widgetAlwaysOnTop

    fun saveMinimizeToTray(enabled: Boolean) = update { it.copy(minimizeToTray = enabled) }
    fun loadMinimizeToTray(): Boolean = load().minimizeToTray

    fun saveDynamicTrayIcon(enabled: Boolean) = update { it.copy(dynamicTrayIcon = enabled) }
    fun loadDynamicTrayIcon(): Boolean = load().dynamicTrayIcon

    fun saveTrayIconStyle(style: String) = update { it.copy(trayIconStyle = style) }
    fun loadTrayIconStyle(): String = load().trayIconStyle

    fun saveSeasonalDecorEnabled(enabled: Boolean) = update { it.copy(seasonalDecorEnabled = enabled) }
    fun loadSeasonalDecorEnabled(): Boolean = load().seasonalDecorEnabled

    fun saveFullScreenWeatherEffects(enabled: Boolean) = update { it.copy(fullScreenWeatherEffects = enabled) }
    fun loadFullScreenWeatherEffects(): Boolean = load().fullScreenWeatherEffects

    fun saveEnabledHolidayCategories(categories: Set<HolidayCategory>) = update {
        it.copy(enabledHolidayCategories = categories.map { c -> c.name }.toSet())
    }

    fun loadEnabledHolidayCategories(): Set<HolidayCategory> {
        val raw = load().enabledHolidayCategories ?: return HolidayCategory.entries.toSet()
        return raw.mapNotNull { name -> runCatching { HolidayCategory.valueOf(name) }.getOrNull() }.toSet()
    }

    fun saveAlertNotificationsEnabled(enabled: Boolean) = update {
        it.copy(
            alertNotificationsEnabled = enabled,
            majorWarningsEnabled = enabled,
            everydayAlertsEnabled = enabled,
        )
    }
    fun loadAlertNotificationsEnabled(): Boolean = load().let { it.majorWarningsEnabled || it.everydayAlertsEnabled || it.alertNotificationsEnabled }

    fun saveMajorWarningsEnabled(enabled: Boolean) = update {
        it.copy(
            majorWarningsEnabled = enabled,
            alertNotificationsEnabled = enabled || it.everydayAlertsEnabled,
        )
    }
    fun loadMajorWarningsEnabled(): Boolean = load().let { it.majorWarningsEnabled || it.alertNotificationsEnabled }

    fun saveEverydayAlertsEnabled(enabled: Boolean) = update {
        it.copy(
            everydayAlertsEnabled = enabled,
            alertNotificationsEnabled = it.majorWarningsEnabled || enabled,
        )
    }
    fun loadEverydayAlertsEnabled(): Boolean = load().let { it.everydayAlertsEnabled || it.alertNotificationsEnabled }

    fun saveLastNotification(key: String, timestampMs: Long) = update {
        it.copy(lastNotifKey = key, lastNotifTimeMs = timestampMs)
    }

    fun loadLastNotification(): Pair<String, Long> {
        val d = load()
        return d.lastNotifKey to d.lastNotifTimeMs
    }
}
