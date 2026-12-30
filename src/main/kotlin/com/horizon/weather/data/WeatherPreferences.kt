package com.horizon.weather.data

import com.horizon.weather.model.DetailTileId
import com.horizon.weather.model.HolidayCategory
import com.horizon.weather.model.OutdoorTileId
import com.horizon.weather.model.SavedLocation
import com.horizon.weather.model.TempUnit
import com.horizon.weather.model.WeatherCardId
import com.horizon.weather.model.WeatherCondition
import com.horizon.weather.model.WeatherSnapshot
import com.horizon.weather.model.WindUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import java.util.UUID

enum class LocationMode {
    AUTOMATIC,
    MANUAL,
}

enum class BackupRestoreScope {
    EVERYTHING,
    LAYOUT_ONLY,
    SETTINGS_ONLY,
}

data class BackupPreview(
    val cityCount: Int,
    val cityNames: List<String>,
    val tempUnitLabel: String,
    val windUnitLabel: String,
    val hiddenCardCount: Int,
    val presetCount: Int,
    val morningSummaryEnabled: Boolean,
    val morningSummaryTimeLabel: String,
)

@Serializable
data class LayoutPreset(
    val id: String,
    val name: String,
    val cardOrder: List<String> = emptyList(),
    val hiddenCards: List<String> = emptyList(),
    val tabletLeftCards: List<String> = emptyList(),
    val tabletRightCards: List<String> = emptyList(),
    val detailTileOrder: List<String> = emptyList(),
    val hiddenDetailTiles: List<String> = emptyList(),
    val outdoorTileOrder: List<String> = emptyList(),
    val hiddenOutdoorTiles: List<String> = emptyList(),
)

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
    val cardOrder: List<String> = emptyList(),
    val hiddenCards: Set<String> = emptySet(),
    val tabletLeftCards: List<String> = emptyList(),
    val tabletRightCards: List<String> = emptyList(),
    val detailTileOrder: List<String> = emptyList(),
    val hiddenDetailTiles: Set<String> = emptySet(),
    val outdoorTileOrder: List<String> = emptyList(),
    val hiddenOutdoorTiles: Set<String> = emptySet(),
    val layoutLocked: Boolean = true,
    val layoutPresets: List<LayoutPreset> = emptyList(),
    val morningSummaryEnabled: Boolean = false,
    val morningSummaryHour: Int = 7,
    val morningSummaryMinute: Int = 30,
    val lastMorningSummaryDay: String = "",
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

    val defaultTabletLeftCards: List<WeatherCardId> = listOf(
        WeatherCardId.HOURLY_FORECAST,
        WeatherCardId.TODAYS_TEMP,
        WeatherCardId.HISTORICAL_DAY,
        WeatherCardId.OUTDOOR_COMFORT,
        WeatherCardId.WIND_FORECAST,
        WeatherCardId.PRECIPITATION,
        WeatherCardId.SUN_MOON,
    )

    val defaultTabletRightCards: List<WeatherCardId> = listOf(
        WeatherCardId.DAILY_FORECAST,
        WeatherCardId.WEEKEND_OUTLOOK,
        WeatherCardId.LIVE_RADAR,
        WeatherCardId.AIR_QUALITY,
        WeatherCardId.DETAIL_TILES,
    )

    fun saveCardOrder(order: List<WeatherCardId>) = update {
        it.copy(cardOrder = order.map { c -> c.name })
    }

    fun loadCardOrder(): List<WeatherCardId> {
        val raw = load().cardOrder
        if (raw.isEmpty()) return WeatherCardId.defaultOrder
        val parsed = raw.mapNotNull { token -> runCatching { WeatherCardId.valueOf(token.trim()) }.getOrNull() }.distinct()
        val missing = WeatherCardId.defaultOrder.filter { it !in parsed }
        return parsed + missing
    }

    fun saveHiddenCards(hidden: Set<WeatherCardId>) = update {
        it.copy(hiddenCards = hidden.map { c -> c.name }.toSet())
    }

    fun loadHiddenCards(): Set<WeatherCardId> {
        return load().hiddenCards.mapNotNull { runCatching { WeatherCardId.valueOf(it.trim()) }.getOrNull() }.toSet()
    }

    fun saveTabletColumns(left: List<WeatherCardId>, right: List<WeatherCardId>) = update {
        it.copy(
            tabletLeftCards = left.map { c -> c.name },
            tabletRightCards = right.map { c -> c.name },
        )
    }

    fun loadTabletColumns(): Pair<List<WeatherCardId>, List<WeatherCardId>> {
        val d = load()
        if (d.tabletLeftCards.isEmpty() && d.tabletRightCards.isEmpty()) {
            return defaultTabletLeftCards to defaultTabletRightCards
        }
        val left = d.tabletLeftCards.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }.distinct()
            .filter { it != WeatherCardId.WEATHER_BRIEF }
        val right = d.tabletRightCards.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }.distinct()
            .filter { it != WeatherCardId.WEATHER_BRIEF && it !in left }
        val placed = (left + right).toSet()
        val missingLeft = defaultTabletLeftCards.filter { it !in placed }
        val missingRight = defaultTabletRightCards.filter { it !in placed && it !in missingLeft }
        return (left + missingLeft) to (right + missingRight)
    }

    fun saveDetailTileOrder(order: List<DetailTileId>) = update {
        it.copy(detailTileOrder = order.map { t -> t.name })
    }

    fun loadDetailTileOrder(): List<DetailTileId> {
        val raw = load().detailTileOrder
        if (raw.isEmpty()) return DetailTileId.defaultOrder
        val parsed = raw.mapNotNull { runCatching { DetailTileId.valueOf(it) }.getOrNull() }.distinct()
        return parsed + DetailTileId.defaultOrder.filter { it !in parsed }
    }

    fun saveHiddenDetailTiles(hidden: Set<DetailTileId>) = update {
        it.copy(hiddenDetailTiles = hidden.map { t -> t.name }.toSet())
    }

    fun loadHiddenDetailTiles(): Set<DetailTileId> {
        return load().hiddenDetailTiles.mapNotNull { runCatching { DetailTileId.valueOf(it) }.getOrNull() }.toSet()
    }

    fun saveOutdoorTileOrder(order: List<OutdoorTileId>) = update {
        it.copy(outdoorTileOrder = order.map { t -> t.name })
    }

    fun loadOutdoorTileOrder(): List<OutdoorTileId> {
        val raw = load().outdoorTileOrder
        if (raw.isEmpty()) return OutdoorTileId.defaultOrder
        val parsed = raw.mapNotNull { runCatching { OutdoorTileId.valueOf(it) }.getOrNull() }.distinct()
        return parsed + OutdoorTileId.defaultOrder.filter { it !in parsed }
    }

    fun saveHiddenOutdoorTiles(hidden: Set<OutdoorTileId>) = update {
        it.copy(hiddenOutdoorTiles = hidden.map { t -> t.name }.toSet())
    }

    fun loadHiddenOutdoorTiles(): Set<OutdoorTileId> {
        return load().hiddenOutdoorTiles.mapNotNull { runCatching { OutdoorTileId.valueOf(it) }.getOrNull() }.toSet()
    }

    fun saveLayoutLocked(locked: Boolean) = update { it.copy(layoutLocked = locked) }
    fun loadLayoutLocked(): Boolean = load().layoutLocked

    fun resetCardLayout() = update {
        it.copy(
            cardOrder = emptyList(),
            hiddenCards = emptySet(),
            tabletLeftCards = emptyList(),
            tabletRightCards = emptyList(),
            detailTileOrder = emptyList(),
            hiddenDetailTiles = emptySet(),
            outdoorTileOrder = emptyList(),
            hiddenOutdoorTiles = emptySet(),
        )
    }

    fun loadLayoutPresets(): List<LayoutPreset> = load().layoutPresets

    fun saveLayoutPresets(presets: List<LayoutPreset>) = update { it.copy(layoutPresets = presets) }

    fun saveCurrentLayoutAsPreset(name: String): List<LayoutPreset> {
        val trimmed = name.trim().ifBlank { "Custom Layout" }
        val existing = loadLayoutPresets()
        val (tLeft, tRight) = loadTabletColumns()
        val existingMatch = existing.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        val preset = LayoutPreset(
            id = existingMatch?.id ?: UUID.randomUUID().toString(),
            name = trimmed,
            cardOrder = loadCardOrder().map { it.name },
            hiddenCards = loadHiddenCards().map { it.name },
            tabletLeftCards = tLeft.map { it.name },
            tabletRightCards = tRight.map { it.name },
            detailTileOrder = loadDetailTileOrder().map { it.name },
            hiddenDetailTiles = loadHiddenDetailTiles().map { it.name },
            outdoorTileOrder = loadOutdoorTileOrder().map { it.name },
            hiddenOutdoorTiles = loadHiddenOutdoorTiles().map { it.name },
        )
        val updated = if (existingMatch != null) {
            existing.map { if (it.id == existingMatch.id) preset else it }
        } else {
            existing + preset
        }
        saveLayoutPresets(updated)
        return updated
    }

    fun applyLayoutPreset(presetId: String): Boolean {
        val preset = loadLayoutPresets().firstOrNull { it.id == presetId } ?: return false
        val order = preset.cardOrder.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }
        if (order.isNotEmpty()) saveCardOrder(order)
        saveHiddenCards(preset.hiddenCards.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }.toSet())
        val tLeft = preset.tabletLeftCards.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }
        val tRight = preset.tabletRightCards.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }
        if (tLeft.isNotEmpty() || tRight.isNotEmpty()) saveTabletColumns(tLeft, tRight)
        val dOrder = preset.detailTileOrder.mapNotNull { runCatching { DetailTileId.valueOf(it) }.getOrNull() }
        if (dOrder.isNotEmpty()) saveDetailTileOrder(dOrder)
        saveHiddenDetailTiles(preset.hiddenDetailTiles.mapNotNull { runCatching { DetailTileId.valueOf(it) }.getOrNull() }.toSet())
        val oOrder = preset.outdoorTileOrder.mapNotNull { runCatching { OutdoorTileId.valueOf(it) }.getOrNull() }
        if (oOrder.isNotEmpty()) saveOutdoorTileOrder(oOrder)
        saveHiddenOutdoorTiles(preset.hiddenOutdoorTiles.mapNotNull { runCatching { OutdoorTileId.valueOf(it) }.getOrNull() }.toSet())
        return true
    }

    fun deleteLayoutPreset(presetId: String): List<LayoutPreset> {
        val updated = loadLayoutPresets().filterNot { it.id == presetId }
        saveLayoutPresets(updated)
        return updated
    }

    fun loadMorningSummaryEnabled(): Boolean = load().morningSummaryEnabled
    fun saveMorningSummaryEnabled(enabled: Boolean) = update { it.copy(morningSummaryEnabled = enabled) }

    fun loadMorningSummaryHour(): Int = load().morningSummaryHour.coerceIn(0, 23)
    fun loadMorningSummaryMinute(): Int = load().morningSummaryMinute.coerceIn(0, 59)
    fun saveMorningSummaryTime(hour: Int, minute: Int) = update {
        it.copy(morningSummaryHour = hour.coerceIn(0, 23), morningSummaryMinute = minute.coerceIn(0, 59))
    }

    fun loadLastMorningSummaryDay(): String = load().lastMorningSummaryDay
    fun saveLastMorningSummaryDay(dayKey: String) = update { it.copy(lastMorningSummaryDay = dayKey) }

    fun resetAllSettings() = update { prev ->
        DesktopPrefsData(
            lastSnapshot = prev.lastSnapshot,
            widgetSnapshot = prev.widgetSnapshot,
        )
    }

    private fun formatTime12h(hour: Int, minute: Int): String {
        val h12 = when (val m = hour % 12) {
            0 -> 12
            else -> m
        }
        val amPm = if (hour < 12) "am" else "pm"
        return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
    }

    fun exportSettingsBackupJson(): String {
        val (tabletLeft, tabletRight) = loadTabletColumns()
        val backup = SettingsBackupDto(
            locationMode = loadLocationMode().name,
            savedLocations = loadLocations(),
            widgetLocation = loadWidgetLocation(),
            tempUnit = loadTempUnit().name,
            windUnit = loadWindUnit().name,
            refreshIntervalMinutes = loadRefreshIntervalMinutes(),
            widgetShowClock = loadWidgetShowClock(),
            widgetTextScale = loadWidgetTextScale(),
            widgetBgAlpha = loadWidgetBgAlpha(),
            seasonalDecorEnabled = loadSeasonalDecorEnabled(),
            enabledHolidayCategories = loadEnabledHolidayCategories().map { it.name },
            fullScreenWeatherEffects = loadFullScreenWeatherEffects(),
            majorWarningsEnabled = loadMajorWarningsEnabled(),
            everydayAlertsEnabled = loadEverydayAlertsEnabled(),
            morningSummaryEnabled = loadMorningSummaryEnabled(),
            morningSummaryHour = loadMorningSummaryHour(),
            morningSummaryMinute = loadMorningSummaryMinute(),
            cardOrder = loadCardOrder().map { it.name },
            hiddenCards = loadHiddenCards().map { it.name },
            tabletLeftCards = tabletLeft.map { it.name },
            tabletRightCards = tabletRight.map { it.name },
            detailTileOrder = loadDetailTileOrder().map { it.name },
            hiddenDetailTiles = loadHiddenDetailTiles().map { it.name },
            outdoorTileOrder = loadOutdoorTileOrder().map { it.name },
            hiddenOutdoorTiles = loadHiddenOutdoorTiles().map { it.name },
            layoutLocked = loadLayoutLocked(),
            layoutPresets = loadLayoutPresets(),
        )
        return json.encodeToString(backup)
    }

    fun inspectSettingsBackupJson(rawJson: String): Result<BackupPreview> = runCatching {
        val backup = json.decodeFromString<SettingsBackupDto>(rawJson)
        val tempLabel = if (backup.tempUnit == TempUnit.FAHRENHEIT.name) "°F" else "°C"
        val windLabel = if (backup.windUnit == WindUnit.MPH.name) "mph" else "km/h"
        BackupPreview(
            cityCount = backup.savedLocations.size,
            cityNames = backup.savedLocations.map { it.name },
            tempUnitLabel = tempLabel,
            windUnitLabel = windLabel,
            hiddenCardCount = backup.hiddenCards.size,
            presetCount = backup.layoutPresets.size,
            morningSummaryEnabled = backup.morningSummaryEnabled,
            morningSummaryTimeLabel = formatTime12h(backup.morningSummaryHour, backup.morningSummaryMinute),
        )
    }

    fun importSettingsBackupJson(
        rawJson: String,
        scope: BackupRestoreScope = BackupRestoreScope.EVERYTHING,
    ): Result<Unit> = runCatching {
        val backup = json.decodeFromString<SettingsBackupDto>(rawJson)
        if (scope == BackupRestoreScope.EVERYTHING || scope == BackupRestoreScope.SETTINGS_ONLY) {
            runCatching { LocationMode.valueOf(backup.locationMode) }.getOrNull()?.let { saveLocationMode(it) }
            if (backup.savedLocations.isNotEmpty()) saveLocations(backup.savedLocations)
            saveWidgetLocation(backup.widgetLocation)
            runCatching { TempUnit.valueOf(backup.tempUnit) }.getOrNull()?.let { saveTempUnit(it) }
            runCatching { WindUnit.valueOf(backup.windUnit) }.getOrNull()?.let { saveWindUnit(it) }
            saveRefreshIntervalMinutes(backup.refreshIntervalMinutes)
            saveWidgetShowClock(backup.widgetShowClock)
            saveWidgetTextScale(backup.widgetTextScale)
            saveWidgetBgAlpha(backup.widgetBgAlpha)
            saveSeasonalDecorEnabled(backup.seasonalDecorEnabled)
            val cats = backup.enabledHolidayCategories.mapNotNull { runCatching { HolidayCategory.valueOf(it) }.getOrNull() }.toSet()
            saveEnabledHolidayCategories(cats)
            saveFullScreenWeatherEffects(backup.fullScreenWeatherEffects)
            saveMajorWarningsEnabled(backup.majorWarningsEnabled)
            saveEverydayAlertsEnabled(backup.everydayAlertsEnabled)
            saveMorningSummaryEnabled(backup.morningSummaryEnabled)
            saveMorningSummaryTime(backup.morningSummaryHour, backup.morningSummaryMinute)
        }

        if (scope == BackupRestoreScope.EVERYTHING || scope == BackupRestoreScope.LAYOUT_ONLY) {
            val order = backup.cardOrder.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }
            if (order.isNotEmpty()) saveCardOrder(order)
            saveHiddenCards(backup.hiddenCards.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }.toSet())

            val tLeft = backup.tabletLeftCards.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }
            val tRight = backup.tabletRightCards.mapNotNull { runCatching { WeatherCardId.valueOf(it) }.getOrNull() }
            if (tLeft.isNotEmpty() || tRight.isNotEmpty()) saveTabletColumns(tLeft, tRight)

            val dOrder = backup.detailTileOrder.mapNotNull { runCatching { DetailTileId.valueOf(it) }.getOrNull() }
            if (dOrder.isNotEmpty()) saveDetailTileOrder(dOrder)
            saveHiddenDetailTiles(backup.hiddenDetailTiles.mapNotNull { runCatching { DetailTileId.valueOf(it) }.getOrNull() }.toSet())

            val oOrder = backup.outdoorTileOrder.mapNotNull { runCatching { OutdoorTileId.valueOf(it) }.getOrNull() }
            if (oOrder.isNotEmpty()) saveOutdoorTileOrder(oOrder)
            saveHiddenOutdoorTiles(backup.hiddenOutdoorTiles.mapNotNull { runCatching { OutdoorTileId.valueOf(it) }.getOrNull() }.toSet())

            saveLayoutLocked(backup.layoutLocked)
            if (backup.layoutPresets.isNotEmpty()) saveLayoutPresets(backup.layoutPresets)
        }
    }
}

@Serializable
private data class SettingsBackupDto(
    val formatVersion: Int = 1,
    val locationMode: String = LocationMode.AUTOMATIC.name,
    val savedLocations: List<SavedLocation> = emptyList(),
    val widgetLocation: SavedLocation? = null,
    val tempUnit: String = TempUnit.CELSIUS.name,
    val windUnit: String = WindUnit.KMH.name,
    val refreshIntervalMinutes: Int = 30,
    val widgetShowClock: Boolean = true,
    val widgetTextScale: Float = 1.0f,
    val widgetBgAlpha: Float = 0.0f,
    val seasonalDecorEnabled: Boolean = true,
    val enabledHolidayCategories: List<String> = emptyList(),
    val fullScreenWeatherEffects: Boolean = false,
    val majorWarningsEnabled: Boolean = false,
    val everydayAlertsEnabled: Boolean = false,
    val morningSummaryEnabled: Boolean = false,
    val morningSummaryHour: Int = 7,
    val morningSummaryMinute: Int = 30,
    val cardOrder: List<String> = emptyList(),
    val hiddenCards: List<String> = emptyList(),
    val tabletLeftCards: List<String> = emptyList(),
    val tabletRightCards: List<String> = emptyList(),
    val detailTileOrder: List<String> = emptyList(),
    val hiddenDetailTiles: List<String> = emptyList(),
    val outdoorTileOrder: List<String> = emptyList(),
    val hiddenOutdoorTiles: List<String> = emptyList(),
    val layoutLocked: Boolean = true,
    val layoutPresets: List<LayoutPreset> = emptyList(),
)
