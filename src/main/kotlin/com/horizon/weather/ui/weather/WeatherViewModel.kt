package com.horizon.weather.ui.weather

import com.horizon.weather.data.BackupPreview
import com.horizon.weather.data.BackupRestoreScope
import com.horizon.weather.data.DemoWeatherFactory
import com.horizon.weather.data.DesktopPlatform
import com.horizon.weather.data.DeviceLocationProvider
import com.horizon.weather.data.LayoutPreset
import com.horizon.weather.data.LocationMode
import com.horizon.weather.data.OpenMeteoRepository
import com.horizon.weather.data.WeatherPreferences
import com.horizon.weather.model.AlertSeverity
import com.horizon.weather.model.DetailTileId
import com.horizon.weather.model.HolidayCategory
import com.horizon.weather.model.OutdoorTileId
import com.horizon.weather.model.SavedLocation
import com.horizon.weather.model.SeasonalEvent
import com.horizon.weather.model.TempUnit
import com.horizon.weather.model.WeatherCardId
import com.horizon.weather.model.WeatherCondition
import com.horizon.weather.model.WeatherSnapshot
import com.horizon.weather.model.WindUnit
import com.horizon.weather.model.formatTemp
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class WeatherUiState(
    val snapshot: WeatherSnapshot = DemoWeatherFactory.snapshotFor(WeatherCondition.MOSTLY_CLOUDY),
    val widgetSnapshot: WeatherSnapshot = DemoWeatherFactory.snapshotFor(WeatherCondition.MOSTLY_CLOUDY),
    val savedLocations: List<SavedLocation> = emptyList(),
    val selectedLocationIndex: Int = 0,
    val isDemoMode: Boolean = false,
    val demoCondition: WeatherCondition = WeatherCondition.MOSTLY_CLOUDY,
    val devAnimationBarEnabled: Boolean = false,
    val animationOverride: WeatherCondition? = null,
    val isNightOverride: Boolean? = null,
    val seasonalDecorEnabled: Boolean = true,
    val fullScreenWeatherEffects: Boolean = false,
    val cardOrder: List<WeatherCardId> = WeatherCardId.defaultOrder,
    val hiddenCards: Set<WeatherCardId> = emptySet(),
    val tabletLeftCards: List<WeatherCardId> = WeatherPreferences.defaultTabletLeftCards,
    val tabletRightCards: List<WeatherCardId> = WeatherPreferences.defaultTabletRightCards,
    val detailTileOrder: List<DetailTileId> = DetailTileId.defaultOrder,
    val hiddenDetailTiles: Set<DetailTileId> = emptySet(),
    val outdoorTileOrder: List<OutdoorTileId> = OutdoorTileId.defaultOrder,
    val hiddenOutdoorTiles: Set<OutdoorTileId> = emptySet(),
    val isLayoutLocked: Boolean = true,
    val layoutPresets: List<LayoutPreset> = emptyList(),
    val enabledHolidayCategories: Set<HolidayCategory> = HolidayCategory.entries.toSet(),
    val seasonalOverride: SeasonalEvent? = null,
    val windOverrideKmh: Int? = null,
    val frostOverride: Boolean = false,
    val locationMode: LocationMode = LocationMode.AUTOMATIC,
    val widgetLocation: SavedLocation? = null,
    val refreshIntervalMinutes: Int = 30,
    val widgetShowClock: Boolean = true,
    val widgetTextScale: Float = 1.0f,
    val widgetBgAlpha: Float = 0.72f,
    val widgetStyle: String = "classic",
    val widgetAccentHex: String = "#39C4F0",
    val widgetBgHex: String = "#0A1426",
    val widgetForecastDays: Int = 6,
    val widgetUse24HourClock: Boolean = true,
    val widgetShowExtraMetrics: Boolean = true,
    val widgetAlwaysOnTop: Boolean = false,
    val unit: TempUnit = TempUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.KMH,
    val alertNotificationsEnabled: Boolean = false,
    val majorWarningsEnabled: Boolean = false,
    val everydayAlertsEnabled: Boolean = false,
    val morningSummaryEnabled: Boolean = false,
    val morningSummaryHour: Int = 7,
    val morningSummaryMinute: Int = 30,
    val startHiddenOnLogin: Boolean = false,
    val minimizeToTray: Boolean = true,
    val dynamicTrayIcon: Boolean = true,
    val trayIconStyle: String = "white",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isOptionsOpen: Boolean = false,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<SavedLocation> = emptyList(),
    val isSearching: Boolean = false,
)

class WeatherViewModel {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repository = OpenMeteoRepository()
    private val locationProvider = DeviceLocationProvider()
    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var autoRefreshJob: Job? = null
    private var morningSummaryJob: Job? = null

    init {
        val savedLocations = WeatherPreferences.loadLocations()
        val savedSnapshot = WeatherPreferences.loadSnapshotOrNull()
        val savedWidgetSnapshot = WeatherPreferences.loadWidgetSnapshot()
        val savedMode = WeatherPreferences.loadLocationMode()
        val savedUnit = WeatherPreferences.loadTempUnit()
        val savedWindUnit = WeatherPreferences.loadWindUnit()
        val savedWidgetLoc = WeatherPreferences.loadWidgetLocation()
        val savedInterval = WeatherPreferences.loadRefreshIntervalMinutes()
        val savedDevBar = WeatherPreferences.loadDevAnimationBarEnabled()
        val savedSeasonalDecor = WeatherPreferences.loadSeasonalDecorEnabled()
        val savedFullScreenFx = WeatherPreferences.loadFullScreenWeatherEffects()
        val savedCardOrder = WeatherPreferences.loadCardOrder()
        val savedHiddenCards = WeatherPreferences.loadHiddenCards()
        val (savedTabletLeft, savedTabletRight) = WeatherPreferences.loadTabletColumns()
        val savedDetailTileOrder = WeatherPreferences.loadDetailTileOrder()
        val savedHiddenDetailTiles = WeatherPreferences.loadHiddenDetailTiles()
        val savedOutdoorTileOrder = WeatherPreferences.loadOutdoorTileOrder()
        val savedHiddenOutdoorTiles = WeatherPreferences.loadHiddenOutdoorTiles()
        val savedLayoutLocked = WeatherPreferences.loadLayoutLocked()
        val savedLayoutPresets = WeatherPreferences.loadLayoutPresets()
        val savedHolidayCategories = WeatherPreferences.loadEnabledHolidayCategories()
        val savedMajorWarnings = WeatherPreferences.loadMajorWarningsEnabled()
        val savedEverydayAlerts = WeatherPreferences.loadEverydayAlertsEnabled()
        val savedAlertNotifs = savedMajorWarnings || savedEverydayAlerts
        val savedMorningEnabled = WeatherPreferences.loadMorningSummaryEnabled()
        val savedMorningHour = WeatherPreferences.loadMorningSummaryHour()
        val savedMorningMinute = WeatherPreferences.loadMorningSummaryMinute()
        val savedShowClock = WeatherPreferences.loadWidgetShowClock()
        val savedTextScale = WeatherPreferences.loadWidgetTextScale()
        val savedBgAlpha = WeatherPreferences.loadWidgetBgAlpha()
        val savedWidgetStyle = WeatherPreferences.loadWidgetStyle()
        val savedWidgetAccent = WeatherPreferences.loadWidgetAccentHex()
        val savedWidgetBgHex = WeatherPreferences.loadWidgetBgHex()
        val savedWidgetDays = WeatherPreferences.loadWidgetForecastDays()
        val savedWidget24h = WeatherPreferences.loadWidgetUse24HourClock()
        val savedWidgetExtra = WeatherPreferences.loadWidgetShowExtraMetrics()
        val savedAlwaysOnTop = WeatherPreferences.loadWidgetAlwaysOnTop()
        val savedMinimizeToTray = WeatherPreferences.loadMinimizeToTray()
        val savedDynamicTrayIcon = WeatherPreferences.loadDynamicTrayIcon()
        val savedTrayIconStyle = WeatherPreferences.loadTrayIconStyle()
        val savedStartHidden = DesktopPlatform.isAutostartEnabled()

        _uiState.update {
            it.copy(
                snapshot = savedSnapshot ?: it.snapshot,
                widgetSnapshot = savedWidgetSnapshot,
                savedLocations = savedLocations,
                locationMode = savedMode,
                unit = savedUnit,
                windUnit = savedWindUnit,
                widgetLocation = savedWidgetLoc,
                refreshIntervalMinutes = savedInterval,
                devAnimationBarEnabled = savedDevBar,
                seasonalDecorEnabled = savedSeasonalDecor,
                fullScreenWeatherEffects = savedFullScreenFx,
                cardOrder = savedCardOrder,
                hiddenCards = savedHiddenCards,
                tabletLeftCards = savedTabletLeft,
                tabletRightCards = savedTabletRight,
                detailTileOrder = savedDetailTileOrder,
                hiddenDetailTiles = savedHiddenDetailTiles,
                outdoorTileOrder = savedOutdoorTileOrder,
                hiddenOutdoorTiles = savedHiddenOutdoorTiles,
                isLayoutLocked = savedLayoutLocked,
                layoutPresets = savedLayoutPresets,
                enabledHolidayCategories = savedHolidayCategories,
                alertNotificationsEnabled = savedAlertNotifs,
                majorWarningsEnabled = savedMajorWarnings,
                everydayAlertsEnabled = savedEverydayAlerts,
                morningSummaryEnabled = savedMorningEnabled,
                morningSummaryHour = savedMorningHour,
                morningSummaryMinute = savedMorningMinute,
                startHiddenOnLogin = savedStartHidden,
                minimizeToTray = savedMinimizeToTray,
                dynamicTrayIcon = savedDynamicTrayIcon,
                trayIconStyle = savedTrayIconStyle,
                widgetShowClock = savedShowClock,
                widgetTextScale = savedTextScale,
                widgetBgAlpha = savedBgAlpha,
                widgetStyle = savedWidgetStyle,
                widgetAccentHex = savedWidgetAccent,
                widgetBgHex = savedWidgetBgHex,
                widgetForecastDays = savedWidgetDays,
                widgetUse24HourClock = savedWidget24h,
                widgetShowExtraMetrics = savedWidgetExtra,
                widgetAlwaysOnTop = savedAlwaysOnTop,
                isDemoMode = false,
            )
        }

        scheduleAutoRefresh(savedInterval)
        scheduleMorningSummaryWatcher()

        if (savedLocations.isEmpty() || savedMode == LocationMode.AUTOMATIC) {
            locateByNetwork()
        } else {
            refreshLiveWeather()
        }
    }

    private fun scheduleAutoRefresh(minutes: Int) {
        autoRefreshJob?.cancel()
        if (minutes <= 0) return
        autoRefreshJob = scope.launch {
            while (isActive) {
                delay(minutes.toLong() * 60_000L)
                if (!_uiState.value.isDemoMode) {
                    refreshLiveWeather()
                }
            }
        }
    }

    fun openOptions() {
        _uiState.update { it.copy(isOptionsOpen = true) }
    }

    fun closeOptions() {
        _uiState.update { it.copy(isOptionsOpen = false) }
    }

    fun setLocationMode(mode: LocationMode) {
        WeatherPreferences.saveLocationMode(mode)
        _uiState.update { it.copy(locationMode = mode) }
        if (mode == LocationMode.AUTOMATIC) {
            locateByNetwork()
        }
    }

    fun setRefreshInterval(minutes: Int) {
        WeatherPreferences.saveRefreshIntervalMinutes(minutes)
        scheduleAutoRefresh(minutes)
        _uiState.update { it.copy(refreshIntervalMinutes = minutes) }
    }

    fun toggleDevAnimationBar() {
        val next = !_uiState.value.devAnimationBarEnabled
        WeatherPreferences.saveDevAnimationBarEnabled(next)
        _uiState.update {
            it.copy(
                devAnimationBarEnabled = next,
                animationOverride = if (next) it.animationOverride else null,
                isNightOverride = if (next) it.isNightOverride else null,
                seasonalOverride = if (next) it.seasonalOverride else null,
                windOverrideKmh = if (next) it.windOverrideKmh else null,
                frostOverride = if (next) it.frostOverride else false,
            )
        }
    }

    fun toggleSeasonalDecor() {
        val next = !_uiState.value.seasonalDecorEnabled
        WeatherPreferences.saveSeasonalDecorEnabled(next)
        _uiState.update { it.copy(seasonalDecorEnabled = next) }
    }

    fun toggleFullScreenWeatherEffects() {
        val next = !_uiState.value.fullScreenWeatherEffects
        WeatherPreferences.saveFullScreenWeatherEffects(next)
        _uiState.update { it.copy(fullScreenWeatherEffects = next) }
    }

    fun toggleLayoutLocked() {
        val next = !_uiState.value.isLayoutLocked
        WeatherPreferences.saveLayoutLocked(next)
        _uiState.update { it.copy(isLayoutLocked = next) }
    }

    fun toggleCardVisibility(card: WeatherCardId) {
        if (_uiState.value.isLayoutLocked) return
        val current = _uiState.value.hiddenCards
        val next = if (card in current) current - card else current + card
        WeatherPreferences.saveHiddenCards(next)
        _uiState.update { it.copy(hiddenCards = next) }
    }

    fun moveCard(fromIndex: Int, toIndex: Int) {
        if (_uiState.value.isLayoutLocked) return
        val current = _uiState.value.cardOrder.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        WeatherPreferences.saveCardOrder(current)
        _uiState.update { it.copy(cardOrder = current) }
    }

    fun toggleDetailTileVisibility(tile: DetailTileId) {
        if (_uiState.value.isLayoutLocked) return
        val current = _uiState.value.hiddenDetailTiles
        val next = if (tile in current) current - tile else current + tile
        WeatherPreferences.saveHiddenDetailTiles(next)
        _uiState.update { it.copy(hiddenDetailTiles = next) }
    }

    fun moveDetailTile(fromIndex: Int, toIndex: Int) {
        if (_uiState.value.isLayoutLocked) return
        val current = _uiState.value.detailTileOrder.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        WeatherPreferences.saveDetailTileOrder(current)
        _uiState.update { it.copy(detailTileOrder = current) }
    }

    fun moveTabletCard(
        card: WeatherCardId,
        toRightColumn: Boolean,
        targetCard: WeatherCardId?,
        insertAfter: Boolean,
    ) {
        if (_uiState.value.isLayoutLocked) return
        if (card == WeatherCardId.WEATHER_BRIEF) return
        val left = _uiState.value.tabletLeftCards.toMutableList()
        val right = _uiState.value.tabletRightCards.toMutableList()
        left.remove(card)
        right.remove(card)
        val dest = if (toRightColumn) right else left
        if (targetCard == null || targetCard == card) {
            dest.add(card)
        } else {
            val idx = dest.indexOf(targetCard)
            if (idx < 0) {
                dest.add(card)
            } else {
                val insertAt = (if (insertAfter) idx + 1 else idx).coerceIn(0, dest.size)
                dest.add(insertAt, card)
            }
        }
        WeatherPreferences.saveTabletColumns(left, right)
        _uiState.update { it.copy(tabletLeftCards = left, tabletRightCards = right) }
    }

    fun nudgeTabletCard(card: WeatherCardId, moveUp: Boolean) {
        if (_uiState.value.isLayoutLocked) return
        val left = _uiState.value.tabletLeftCards.toMutableList()
        val right = _uiState.value.tabletRightCards.toMutableList()
        val list = if (card in left) left else if (card in right) right else return
        val idx = list.indexOf(card)
        val target = if (moveUp) idx - 1 else idx + 1
        if (target !in list.indices) return
        list.removeAt(idx)
        list.add(target, card)
        WeatherPreferences.saveTabletColumns(left, right)
        _uiState.update { it.copy(tabletLeftCards = left, tabletRightCards = right) }
    }

    fun toggleOutdoorTileVisibility(tile: OutdoorTileId) {
        if (_uiState.value.isLayoutLocked) return
        val current = _uiState.value.hiddenOutdoorTiles
        val next = if (tile in current) current - tile else current + tile
        WeatherPreferences.saveHiddenOutdoorTiles(next)
        _uiState.update { it.copy(hiddenOutdoorTiles = next) }
    }

    fun moveOutdoorTile(fromIndex: Int, toIndex: Int) {
        if (_uiState.value.isLayoutLocked) return
        val current = _uiState.value.outdoorTileOrder.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        WeatherPreferences.saveOutdoorTileOrder(current)
        _uiState.update { it.copy(outdoorTileOrder = current) }
    }

    fun resetCardLayout() {
        if (_uiState.value.isLayoutLocked) return
        WeatherPreferences.resetCardLayout()
        _uiState.update {
            it.copy(
                cardOrder = WeatherCardId.defaultOrder,
                hiddenCards = emptySet(),
                tabletLeftCards = WeatherPreferences.defaultTabletLeftCards,
                tabletRightCards = WeatherPreferences.defaultTabletRightCards,
                detailTileOrder = DetailTileId.defaultOrder,
                hiddenDetailTiles = emptySet(),
                outdoorTileOrder = OutdoorTileId.defaultOrder,
                hiddenOutdoorTiles = emptySet(),
            )
        }
    }

    fun saveLayoutPreset(name: String) {
        val updated = WeatherPreferences.saveCurrentLayoutAsPreset(name)
        _uiState.update { it.copy(layoutPresets = updated) }
    }

    fun applyLayoutPreset(presetId: String) {
        if (WeatherPreferences.applyLayoutPreset(presetId)) {
            val (tLeft, tRight) = WeatherPreferences.loadTabletColumns()
            _uiState.update {
                it.copy(
                    cardOrder = WeatherPreferences.loadCardOrder(),
                    hiddenCards = WeatherPreferences.loadHiddenCards(),
                    tabletLeftCards = tLeft,
                    tabletRightCards = tRight,
                    detailTileOrder = WeatherPreferences.loadDetailTileOrder(),
                    hiddenDetailTiles = WeatherPreferences.loadHiddenDetailTiles(),
                    outdoorTileOrder = WeatherPreferences.loadOutdoorTileOrder(),
                    hiddenOutdoorTiles = WeatherPreferences.loadHiddenOutdoorTiles(),
                )
            }
        }
    }

    fun deleteLayoutPreset(presetId: String) {
        val updated = WeatherPreferences.deleteLayoutPreset(presetId)
        _uiState.update { it.copy(layoutPresets = updated) }
    }

    fun toggleMorningSummary() {
        val next = !_uiState.value.morningSummaryEnabled
        WeatherPreferences.saveMorningSummaryEnabled(next)
        _uiState.update { it.copy(morningSummaryEnabled = next) }
        scheduleMorningSummaryWatcher()
    }

    fun setMorningSummaryTime(hour: Int, minute: Int) {
        WeatherPreferences.saveMorningSummaryTime(hour, minute)
        _uiState.update { it.copy(morningSummaryHour = hour.coerceIn(0, 23), morningSummaryMinute = minute.coerceIn(0, 59)) }
        scheduleMorningSummaryWatcher()
    }

    fun sendTestMorningSummary() {
        sendMorningSummaryNotification(force = true)
    }

    private fun scheduleMorningSummaryWatcher() {
        morningSummaryJob?.cancel()
        if (!_uiState.value.morningSummaryEnabled) return
        morningSummaryJob = scope.launch {
            while (isActive) {
                val st = _uiState.value
                if (st.morningSummaryEnabled) {
                    val now = LocalTime.now()
                    val target = LocalTime.of(st.morningSummaryHour.coerceIn(0, 23), st.morningSummaryMinute.coerceIn(0, 59))
                    val todayKey = LocalDate.now().toString()
                    if (!now.isBefore(target) && WeatherPreferences.loadLastMorningSummaryDay() != todayKey) {
                        sendMorningSummaryNotification(force = false)
                    }
                }
                delay(60_000L)
            }
        }
    }

    private fun sendMorningSummaryNotification(force: Boolean) {
        val st = _uiState.value
        val snapshot = st.snapshot
        val todayKey = LocalDate.now().toString()
        if (!force && WeatherPreferences.loadLastMorningSummaryDay() == todayKey) return

        val today = snapshot.daily.firstOrNull()
        val highC = today?.highC ?: snapshot.highC
        val lowC = today?.lowC ?: snapshot.lowC
        val conditionLabel = today?.condition?.label ?: snapshot.condition.label

        val todayHours = snapshot.hourly.filter { it.dayOffset == 0 && !it.isSunrise && !it.isSunset }
        val firstWetHour = todayHours.firstOrNull { it.precipChance >= 45 || it.precipMm >= 0.3f }
        val maxRainChance = todayHours.maxOfOrNull { it.precipChance } ?: today?.precipChance ?: 0

        val rainLine = when {
            firstWetHour != null -> "Rain likely around ${firstWetHour.timeLabel} (${maxRainChance}% max) — grab an umbrella."
            maxRainChance >= 25 -> "Slight chance of a shower ($maxRainChance%) later today."
            else -> "Looking mostly dry today — no umbrella needed."
        }
        val coatLine = when {
            highC <= 7 -> "Chilly day ahead — wrap up warm."
            highC <= 14 -> "Cool out — a jacket or coat will be handy."
            highC <= 21 -> "Mild and comfortable temperatures."
            else -> "Warm day ahead — dress light."
        }

        val title = "Good morning — ${snapshot.locationName}: ${highC.formatTemp(st.unit)}${st.unit.symbol} / ${lowC.formatTemp(st.unit)}${st.unit.symbol}"
        val body = "$conditionLabel. $rainLine $coatLine"
        DesktopPlatform.sendNotification(
            title = title,
            body = body,
            urgency = "normal",
            iconName = "weather-few-clouds",
        )
        if (!force) {
            WeatherPreferences.saveLastMorningSummaryDay(todayKey)
        }
    }

    fun exportSettingsBackup(): String = WeatherPreferences.exportSettingsBackupJson()

    fun inspectSettingsBackup(rawJson: String): Result<BackupPreview> =
        WeatherPreferences.inspectSettingsBackupJson(rawJson)

    fun importSettingsBackup(
        rawJson: String,
        scope: BackupRestoreScope = BackupRestoreScope.EVERYTHING,
    ): Result<Unit> {
        val result = WeatherPreferences.importSettingsBackupJson(rawJson, scope)
        if (result.isSuccess) {
            syncAllStateFromPreferences()
        }
        return result
    }

    fun resetAllSettings() {
        WeatherPreferences.resetAllSettings()
        syncAllStateFromPreferences()
    }

    private fun syncAllStateFromPreferences() {
        val savedLocations = WeatherPreferences.loadLocations()
        val savedMajor = WeatherPreferences.loadMajorWarningsEnabled()
        val savedEveryday = WeatherPreferences.loadEverydayAlertsEnabled()
        val savedMorningEnabled = WeatherPreferences.loadMorningSummaryEnabled()
        val (tLeft, tRight) = WeatherPreferences.loadTabletColumns()
        val interval = WeatherPreferences.loadRefreshIntervalMinutes()
        _uiState.update {
            it.copy(
                locationMode = WeatherPreferences.loadLocationMode(),
                savedLocations = savedLocations,
                selectedLocationIndex = 0.coerceAtMost((savedLocations.size - 1).coerceAtLeast(0)),
                widgetLocation = WeatherPreferences.loadWidgetLocation(),
                unit = WeatherPreferences.loadTempUnit(),
                windUnit = WeatherPreferences.loadWindUnit(),
                refreshIntervalMinutes = interval,
                widgetShowClock = WeatherPreferences.loadWidgetShowClock(),
                widgetTextScale = WeatherPreferences.loadWidgetTextScale(),
                widgetBgAlpha = WeatherPreferences.loadWidgetBgAlpha(),
                widgetStyle = WeatherPreferences.loadWidgetStyle(),
                widgetAccentHex = WeatherPreferences.loadWidgetAccentHex(),
                widgetBgHex = WeatherPreferences.loadWidgetBgHex(),
                widgetForecastDays = WeatherPreferences.loadWidgetForecastDays(),
                widgetUse24HourClock = WeatherPreferences.loadWidgetUse24HourClock(),
                widgetShowExtraMetrics = WeatherPreferences.loadWidgetShowExtraMetrics(),
                seasonalDecorEnabled = WeatherPreferences.loadSeasonalDecorEnabled(),
                enabledHolidayCategories = WeatherPreferences.loadEnabledHolidayCategories(),
                fullScreenWeatherEffects = WeatherPreferences.loadFullScreenWeatherEffects(),
                majorWarningsEnabled = savedMajor,
                everydayAlertsEnabled = savedEveryday,
                alertNotificationsEnabled = savedMajor || savedEveryday,
                morningSummaryEnabled = savedMorningEnabled,
                morningSummaryHour = WeatherPreferences.loadMorningSummaryHour(),
                morningSummaryMinute = WeatherPreferences.loadMorningSummaryMinute(),
                minimizeToTray = WeatherPreferences.loadMinimizeToTray(),
                dynamicTrayIcon = WeatherPreferences.loadDynamicTrayIcon(),
                trayIconStyle = WeatherPreferences.loadTrayIconStyle(),
                cardOrder = WeatherPreferences.loadCardOrder(),
                hiddenCards = WeatherPreferences.loadHiddenCards(),
                tabletLeftCards = tLeft,
                tabletRightCards = tRight,
                detailTileOrder = WeatherPreferences.loadDetailTileOrder(),
                hiddenDetailTiles = WeatherPreferences.loadHiddenDetailTiles(),
                outdoorTileOrder = WeatherPreferences.loadOutdoorTileOrder(),
                hiddenOutdoorTiles = WeatherPreferences.loadHiddenOutdoorTiles(),
                isLayoutLocked = WeatherPreferences.loadLayoutLocked(),
                layoutPresets = WeatherPreferences.loadLayoutPresets(),
            )
        }
        scheduleAutoRefresh(interval)
        scheduleMorningSummaryWatcher()
    }

    fun toggleHolidayCategory(category: HolidayCategory) {
        val current = _uiState.value.enabledHolidayCategories
        val next = if (category in current) current - category else current + category
        WeatherPreferences.saveEnabledHolidayCategories(next)
        _uiState.update { it.copy(enabledHolidayCategories = next) }
    }

    fun setSeasonalOverride(event: SeasonalEvent?) {
        _uiState.update { it.copy(seasonalOverride = event) }
    }

    fun setWindOverride(kmh: Int?) {
        _uiState.update { it.copy(windOverrideKmh = kmh) }
    }

    fun toggleFrostOverride() {
        _uiState.update { it.copy(frostOverride = !it.frostOverride) }
    }

    fun setAnimationOverride(condition: WeatherCondition?) {
        _uiState.update {
            it.copy(
                animationOverride = condition,
                isNightOverride = if (condition == null) null else it.isNightOverride,
            )
        }
    }

    fun toggleNightOverride() {
        _uiState.update { state ->
            val currentIsNight = state.isNightOverride ?: !state.snapshot.isDay
            state.copy(isNightOverride = !currentIsNight)
        }
    }

    fun toggleWidgetShowClock() {
        val next = !_uiState.value.widgetShowClock
        WeatherPreferences.saveWidgetShowClock(next)
        _uiState.update { it.copy(widgetShowClock = next) }
    }

    fun toggleWidgetAlwaysOnTop() {
        val next = !_uiState.value.widgetAlwaysOnTop
        WeatherPreferences.saveWidgetAlwaysOnTop(next)
        _uiState.update { it.copy(widgetAlwaysOnTop = next) }
    }

    fun setWidgetTextScale(scale: Float) {
        WeatherPreferences.saveWidgetTextScale(scale)
        _uiState.update { it.copy(widgetTextScale = scale) }
    }

    fun setWidgetBgAlpha(alpha: Float) {
        WeatherPreferences.saveWidgetBgAlpha(alpha)
        _uiState.update { it.copy(widgetBgAlpha = alpha) }
    }

    fun setWidgetStyle(style: String) {
        WeatherPreferences.saveWidgetStyle(style)
        _uiState.update { it.copy(widgetStyle = style) }
    }

    fun setWidgetAccentHex(hex: String) {
        WeatherPreferences.saveWidgetAccentHex(hex)
        _uiState.update { it.copy(widgetAccentHex = hex) }
    }

    fun setWidgetBgHex(hex: String) {
        WeatherPreferences.saveWidgetBgHex(hex)
        _uiState.update { it.copy(widgetBgHex = hex) }
    }

    fun setWidgetForecastDays(days: Int) {
        val clamped = days.coerceIn(3, 7)
        WeatherPreferences.saveWidgetForecastDays(clamped)
        _uiState.update { it.copy(widgetForecastDays = clamped) }
    }

    fun toggleWidgetUse24HourClock() {
        val next = !_uiState.value.widgetUse24HourClock
        WeatherPreferences.saveWidgetUse24HourClock(next)
        _uiState.update { it.copy(widgetUse24HourClock = next) }
    }

    fun toggleWidgetShowExtraMetrics() {
        val next = !_uiState.value.widgetShowExtraMetrics
        WeatherPreferences.saveWidgetShowExtraMetrics(next)
        _uiState.update { it.copy(widgetShowExtraMetrics = next) }
    }

    fun setWidgetLocation(location: SavedLocation?) {
        WeatherPreferences.saveWidgetLocation(location)
        _uiState.update { it.copy(widgetLocation = location) }
        scope.launch {
            if (location != null) {
                runCatching { repository.fetchForecast(location) }
                    .onSuccess { snap ->
                        WeatherPreferences.saveWidgetSnapshot(snap)
                        _uiState.update { it.copy(widgetSnapshot = snap) }
                    }
            } else {
                _uiState.update { it.copy(widgetSnapshot = it.snapshot) }
            }
        }
    }

    fun removeSavedLocation(index: Int) {
        val current = _uiState.value.savedLocations
        if (index !in current.indices) return
        val removed = current[index]
        val updated = current.toMutableList().apply { removeAt(index) }
        WeatherPreferences.saveLocations(updated)

        val widgetLoc = _uiState.value.widgetLocation
        if (widgetLoc != null &&
            widgetLoc.name.equals(removed.name, ignoreCase = true) &&
            widgetLoc.region.equals(removed.region, ignoreCase = true)
        ) {
            WeatherPreferences.saveWidgetLocation(null)
        }

        val nextIdx = _uiState.value.selectedLocationIndex.coerceAtMost((updated.size - 1).coerceAtLeast(0))
        _uiState.update {
            it.copy(
                savedLocations = updated,
                selectedLocationIndex = nextIdx,
                widgetLocation = WeatherPreferences.loadWidgetLocation(),
            )
        }
        if (updated.isNotEmpty()) {
            refreshLiveWeather()
        }
    }

    fun selectDemoScene(condition: WeatherCondition) {
        val currentLoc = _uiState.value.savedLocations.getOrNull(_uiState.value.selectedLocationIndex)
        val base = DemoWeatherFactory.snapshotFor(condition)
        val snap = if (currentLoc != null) {
            base.copy(
                locationName = currentLoc.name,
                region = currentLoc.region,
                latitude = currentLoc.latitude,
                longitude = currentLoc.longitude,
            )
        } else {
            base
        }
        WeatherPreferences.saveSnapshot(snap)
        _uiState.update {
            it.copy(
                snapshot = snap,
                widgetSnapshot = if (it.widgetLocation == null) snap else it.widgetSnapshot,
                isDemoMode = true,
                demoCondition = condition,
                isLoading = false,
                errorMessage = null,
            )
        }
    }

    fun selectLiveMode() {
        _uiState.update { it.copy(isDemoMode = false, errorMessage = null) }
        if (_uiState.value.savedLocations.isEmpty()) {
            locateByNetwork()
        } else {
            refreshLiveWeather()
        }
    }

    fun selectSavedLocation(index: Int) {
        val locations = _uiState.value.savedLocations
        if (index !in locations.indices) return
        _uiState.update {
            it.copy(
                selectedLocationIndex = index,
                isDemoMode = false,
                errorMessage = null,
            )
        }
        refreshLiveWeather()
    }

    fun refreshLiveWeather() {
        val state = _uiState.value
        val location = state.savedLocations.getOrNull(state.selectedLocationIndex) ?: return
        val pinnedWidget = state.widgetLocation
        scope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.fetchForecast(location) }
                .onSuccess { snapshot ->
                    WeatherPreferences.saveSnapshot(snapshot)
                    _uiState.update {
                        it.copy(
                            snapshot = snapshot,
                            widgetSnapshot = if (pinnedWidget == null) snapshot else it.widgetSnapshot,
                            isDemoMode = false,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                    maybeSendDesktopAlert(snapshot)

                    if (pinnedWidget != null) {
                        val sameAsApp = pinnedWidget.name.equals(location.name, ignoreCase = true) &&
                            pinnedWidget.region.equals(location.region, ignoreCase = true)
                        if (sameAsApp) {
                            WeatherPreferences.saveWidgetSnapshot(snapshot)
                            _uiState.update { it.copy(widgetSnapshot = snapshot) }
                        } else {
                            runCatching { repository.fetchForecast(pinnedWidget) }
                                .onSuccess { freshWidget ->
                                    WeatherPreferences.saveWidgetSnapshot(freshWidget)
                                    _uiState.update { it.copy(widgetSnapshot = freshWidget) }
                                }
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Could not load live weather (${err.localizedMessage ?: "offline"}).",
                        )
                    }
                }
        }
    }

    private fun maybeSendDesktopAlert(snapshot: WeatherSnapshot) {
        val majorEnabled = _uiState.value.majorWarningsEnabled
        val everydayEnabled = _uiState.value.everydayAlertsEnabled
        if (!majorEnabled && !everydayEnabled) return

        val alert = snapshot.alert
        val isMajorAlert = alert != null && (
            alert.severity == AlertSeverity.AMBER ||
                alert.severity == AlertSeverity.RED ||
                alert.title.contains("Heavy Rain", ignoreCase = true)
            )

        data class DesktopNotifPayload(
            val title: String,
            val body: String,
            val dedupeKey: String,
            val urgency: String,
            val iconName: String,
        )

        val payload: DesktopNotifPayload = when {
            alert != null && isMajorAlert && majorEnabled -> DesktopNotifPayload(
                title = "${alert.title} — ${snapshot.locationName}",
                body = alert.description,
                dedupeKey = "major:${snapshot.locationName}:${alert.title}",
                urgency = "critical",
                iconName = "weather-storm",
            )
            alert != null && !isMajorAlert && everydayEnabled -> DesktopNotifPayload(
                title = "${alert.title} — ${snapshot.locationName}",
                body = alert.description,
                dedupeKey = "everyday:${snapshot.locationName}:${alert.title}",
                urgency = "normal",
                iconName = "weather-fog",
            )
            everydayEnabled -> {
                val nextHour = snapshot.hourly.firstOrNull { !it.isSunrise && !it.isSunset && it.timeLabel != "Now" }
                    ?: snapshot.hourly.getOrNull(1)
                if (nextHour != null && nextHour.precipChance >= 60 && nextHour.precipMm >= 0.3f) {
                    DesktopNotifPayload(
                        title = "Rain starting soon in ${snapshot.locationName}",
                        body = "${nextHour.precipChance}% chance of rain around ${nextHour.timeLabel}.",
                        dedupeKey = "rain:${snapshot.locationName}",
                        urgency = "normal",
                        iconName = "weather-showers",
                    )
                } else {
                    return
                }
            }
            else -> return
        }

        val (lastKey, lastTime) = WeatherPreferences.loadLastNotification()
        val now = System.currentTimeMillis()
        if (payload.dedupeKey == lastKey && (now - lastTime) < 3L * 60L * 60L * 1000L) return
        WeatherPreferences.saveLastNotification(payload.dedupeKey, now)
        DesktopPlatform.sendNotification(
            title = payload.title,
            body = payload.body,
            urgency = payload.urgency,
            iconName = payload.iconName,
        )
    }

    fun toggleUnit() {
        val next = if (_uiState.value.unit == TempUnit.CELSIUS) TempUnit.FAHRENHEIT else TempUnit.CELSIUS
        WeatherPreferences.saveTempUnit(next)
        _uiState.update { it.copy(unit = next) }
    }

    fun setWindUnit(unit: WindUnit) {
        WeatherPreferences.saveWindUnit(unit)
        _uiState.update { it.copy(windUnit = unit) }
    }

    fun setAlertNotificationsEnabled(enabled: Boolean) {
        WeatherPreferences.saveAlertNotificationsEnabled(enabled)
        _uiState.update {
            it.copy(
                alertNotificationsEnabled = enabled,
                majorWarningsEnabled = enabled,
                everydayAlertsEnabled = enabled,
            )
        }
    }

    fun setMajorWarningsEnabled(enabled: Boolean) {
        WeatherPreferences.saveMajorWarningsEnabled(enabled)
        _uiState.update {
            it.copy(
                majorWarningsEnabled = enabled,
                alertNotificationsEnabled = enabled || it.everydayAlertsEnabled,
            )
        }
    }

    fun setEverydayAlertsEnabled(enabled: Boolean) {
        WeatherPreferences.saveEverydayAlertsEnabled(enabled)
        _uiState.update {
            it.copy(
                everydayAlertsEnabled = enabled,
                alertNotificationsEnabled = it.majorWarningsEnabled || enabled,
            )
        }
    }

    fun toggleStartHiddenOnLogin() {
        val desired = !_uiState.value.startHiddenOnLogin
        val actual = DesktopPlatform.setAutostartEnabled(desired)
        _uiState.update { it.copy(startHiddenOnLogin = actual) }
    }

    fun toggleMinimizeToTray() {
        val next = !_uiState.value.minimizeToTray
        WeatherPreferences.saveMinimizeToTray(next)
        _uiState.update { it.copy(minimizeToTray = next) }
    }

    fun toggleDynamicTrayIcon() {
        val next = !_uiState.value.dynamicTrayIcon
        WeatherPreferences.saveDynamicTrayIcon(next)
        _uiState.update { it.copy(dynamicTrayIcon = next) }
    }

    fun setTrayIconStyle(style: String) {
        val clean = style.lowercase().takeIf { it in setOf("white", "black", "color") } ?: "white"
        WeatherPreferences.saveTrayIconStyle(clean)
        _uiState.update { it.copy(trayIconStyle = clean) }
    }

    fun selectAdjacentLocation(delta: Int) {
        val list = _uiState.value.savedLocations
        if (list.size <= 1) return
        val next = (_uiState.value.selectedLocationIndex + delta + list.size) % list.size
        selectSavedLocation(next)
    }

    fun openSearch() {
        _uiState.update { it.copy(isSearchOpen = true, searchQuery = "", searchResults = emptyList()) }
    }

    fun closeSearch() {
        _uiState.update { it.copy(isSearchOpen = false, searchQuery = "", searchResults = emptyList()) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = scope.launch {
            delay(320)
            _uiState.update { it.copy(isSearching = true) }
            val results = runCatching { repository.searchCities(query) }.getOrDefault(emptyList())
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun locateByNetwork() {
        scope.launch {
            _uiState.update { it.copy(isLoading = true, isSearchOpen = false, errorMessage = null) }
            runCatching { locationProvider.getCurrentLocation() }
                .onSuccess { detected ->
                    addAndSelectLocation(detected)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Could not determine location. Click search to add a city.",
                        )
                    }
                }
        }
    }

    fun selectManualCoordinates(lat: Double, lon: Double) {
        scope.launch {
            _uiState.update { it.copy(isLoading = true, isSearchOpen = false, errorMessage = null) }
            val resolved = runCatching { locationProvider.reverseGeocode(lat, lon) }
                .getOrElse {
                    SavedLocation(
                        name = String.format(java.util.Locale.US, "%.2f, %.2f", lat, lon),
                        region = "Manual Coordinates",
                        latitude = lat,
                        longitude = lon,
                    )
                }
            addAndSelectLocation(resolved)
        }
    }

    fun addAndSelectLocation(location: SavedLocation) {
        val current = _uiState.value.savedLocations
        val existingIndex = current.indexOfFirst {
            it.name.equals(location.name, ignoreCase = true) && it.region.equals(location.region, ignoreCase = true)
        }
        val updatedList = if (existingIndex >= 0) current else current + location
        val targetIndex = if (existingIndex >= 0) existingIndex else updatedList.lastIndex
        WeatherPreferences.saveLocations(updatedList)
        _uiState.update {
            it.copy(
                savedLocations = updatedList,
                selectedLocationIndex = targetIndex,
                isSearchOpen = false,
                isDemoMode = false,
            )
        }
        refreshLiveWeather()
    }
}
