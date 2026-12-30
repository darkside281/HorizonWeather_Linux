package com.horizon.weather.ui.weather

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.horizon.weather.data.BackupPreview
import com.horizon.weather.data.BackupRestoreScope
import com.horizon.weather.data.DesktopPlatform
import com.horizon.weather.data.ExtraStatus
import com.horizon.weather.data.GitHubUpdateChecker
import com.horizon.weather.data.KdePlasmoidManager
import com.horizon.weather.data.LayoutPreset
import com.horizon.weather.data.LinuxSystemDiagnostics
import com.horizon.weather.data.LocationMode
import com.horizon.weather.data.SystemDiagnosticsReport
import com.horizon.weather.data.UpdateCheckResult
import com.horizon.weather.data.WeatherPreferences
import com.horizon.weather.model.DetailTileId
import com.horizon.weather.model.HolidayCategory
import com.horizon.weather.model.OutdoorTileId
import com.horizon.weather.model.SavedLocation
import com.horizon.weather.model.TempUnit
import com.horizon.weather.model.WeatherCardId
import com.horizon.weather.model.WeatherSnapshot
import com.horizon.weather.model.WindUnit
import com.horizon.weather.model.formatTemp
import com.horizon.weather.model.formatWind
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.abs

@Composable
fun TabbedSettingsSheet(
    snapshot: WeatherSnapshot,
    locationMode: LocationMode,
    widgetLocation: SavedLocation?,
    refreshIntervalMinutes: Int,
    seasonalDecorEnabled: Boolean,
    fullScreenWeatherEffects: Boolean = false,
    cardOrder: List<WeatherCardId> = WeatherCardId.defaultOrder,
    hiddenCards: Set<WeatherCardId> = emptySet(),
    detailTileOrder: List<DetailTileId> = DetailTileId.defaultOrder,
    hiddenDetailTiles: Set<DetailTileId> = emptySet(),
    outdoorTileOrder: List<OutdoorTileId> = OutdoorTileId.defaultOrder,
    hiddenOutdoorTiles: Set<OutdoorTileId> = emptySet(),
    isLayoutLocked: Boolean = true,
    layoutPresets: List<LayoutPreset> = emptyList(),
    morningSummaryEnabled: Boolean = false,
    morningSummaryHour: Int = 7,
    morningSummaryMinute: Int = 30,
    enabledHolidayCategories: Set<HolidayCategory> = HolidayCategory.entries.toSet(),
    alertNotificationsEnabled: Boolean,
    majorWarningsEnabled: Boolean = alertNotificationsEnabled,
    everydayAlertsEnabled: Boolean = alertNotificationsEnabled,
    startHiddenOnLogin: Boolean = false,
    minimizeToTray: Boolean = true,
    dynamicTrayIcon: Boolean = true,
    trayIconStyle: String = "white",
    devAnimationBarEnabled: Boolean,
    widgetShowClock: Boolean,
    widgetTextScale: Float,
    widgetBgAlpha: Float,
    widgetStyle: String = "classic",
    widgetAccentHex: String = "#39C4F0",
    widgetBgHex: String = "#0A1426",
    widgetForecastDays: Int = 6,
    widgetUse24HourClock: Boolean = true,
    widgetShowExtraMetrics: Boolean = true,
    unit: TempUnit,
    windUnit: WindUnit,
    savedLocations: List<SavedLocation>,
    selectedIndex: Int,
    onSelectLocationMode: (LocationMode) -> Unit,
    onSelectWidgetLocation: (SavedLocation?) -> Unit,
    onSelectRefreshInterval: (Int) -> Unit,
    onToggleSeasonalDecor: () -> Unit,
    onToggleFullScreenWeatherEffects: () -> Unit = {},
    onToggleLayoutLocked: () -> Unit = {},
    onToggleCardVisibility: (WeatherCardId) -> Unit = {},
    onMoveCard: (Int, Int) -> Unit = { _, _ -> },
    onToggleDetailTileVisibility: (DetailTileId) -> Unit = {},
    onMoveDetailTile: (Int, Int) -> Unit = { _, _ -> },
    onToggleOutdoorTileVisibility: (OutdoorTileId) -> Unit = {},
    onMoveOutdoorTile: (Int, Int) -> Unit = { _, _ -> },
    onResetCardLayout: () -> Unit = {},
    onSaveLayoutPreset: (String) -> Unit = {},
    onApplyLayoutPreset: (String) -> Unit = {},
    onDeleteLayoutPreset: (String) -> Unit = {},
    onToggleMorningSummary: () -> Unit = {},
    onSetMorningSummaryTime: (Int, Int) -> Unit = { _, _ -> },
    onSendTestMorningSummary: () -> Unit = {},
    onExportBackup: () -> String = { "" },
    onInspectBackup: (String) -> Result<BackupPreview> = { Result.failure(IllegalStateException()) },
    onImportBackup: (String, BackupRestoreScope) -> Result<Unit> = { _, _ -> Result.failure(IllegalStateException()) },
    onResetAllSettings: () -> Unit = {},
    onToggleHolidayCategory: (HolidayCategory) -> Unit = {},
    onToggleAlertNotifications: () -> Unit,
    onToggleMajorWarnings: () -> Unit = onToggleAlertNotifications,
    onToggleEverydayAlerts: () -> Unit = onToggleAlertNotifications,
    onToggleStartHiddenOnLogin: () -> Unit = {},
    onToggleMinimizeToTray: () -> Unit = {},
    onToggleDynamicTrayIcon: () -> Unit = {},
    onSetTrayIconStyle: (String) -> Unit = {},
    onToggleDevAnimationBar: () -> Unit,
    onToggleWidgetShowClock: () -> Unit,
    onSetWidgetTextScale: (Float) -> Unit,
    onSetWidgetBgAlpha: (Float) -> Unit,
    onSetWidgetStyle: (String) -> Unit = {},
    onSetWidgetAccentHex: (String) -> Unit = {},
    onSetWidgetBgHex: (String) -> Unit = {},
    onSetWidgetForecastDays: (Int) -> Unit = {},
    onToggleWidgetUse24HourClock: () -> Unit = {},
    onToggleWidgetShowExtraMetrics: () -> Unit = {},
    onOpenManualInput: () -> Unit,
    onToggleUnit: () -> Unit,
    onSelectWindUnit: (WindUnit) -> Unit,
    onPickSavedLocation: (Int) -> Unit,
    onRemoveSavedLocation: (Int) -> Unit,
    onDismiss: () -> Unit,
    initialTab: Int = 0,
    forceShowKdeWidgetTab: Boolean = false,
) {
    val showKdeWidgetTab = remember(forceShowKdeWidgetTab) {
        forceShowKdeWidgetTab || DesktopPlatform.isKdeDesktop() || KdePlasmoidManager.isInstalled()
    }
    var activeTab by remember { mutableIntStateOf(initialTab) }
    val tabs = remember(showKdeWidgetTab) {
        if (showKdeWidgetTab) {
            listOf("General", "Layout", "Scene", "Widget", "System", "About")
        } else {
            listOf("General", "Layout", "Scene", "System", "About")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF101B30),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.78f)
                .heightIn(max = 660.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Settings",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close settings",
                            tint = Color.White,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4-Pill Tab Bar: General | Widgets | Scene | About
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) Color(0xFF39C4F0) else Color.Transparent)
                                .clickable { activeTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color(0xFF07182E) else Color.White.copy(alpha = 0.80f),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Tab Body (fills remaining space so sheet height never jumps between tabs)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    when (tabs.getOrNull(activeTab)) {
                        "General" -> GeneralSettingsTab(
                            locationMode = locationMode,
                            unit = unit,
                            windUnit = windUnit,
                            refreshIntervalMinutes = refreshIntervalMinutes,
                            majorWarningsEnabled = majorWarningsEnabled,
                            everydayAlertsEnabled = everydayAlertsEnabled,
                            morningSummaryEnabled = morningSummaryEnabled,
                            morningSummaryHour = morningSummaryHour,
                            morningSummaryMinute = morningSummaryMinute,
                            startHiddenOnLogin = startHiddenOnLogin,
                            minimizeToTray = minimizeToTray,
                            dynamicTrayIcon = dynamicTrayIcon,
                            trayIconStyle = trayIconStyle,
                            savedLocations = savedLocations,
                            selectedIndex = selectedIndex,
                            onSelectLocationMode = onSelectLocationMode,
                            onSelectRefreshInterval = onSelectRefreshInterval,
                            onOpenManualInput = onOpenManualInput,
                            onToggleUnit = onToggleUnit,
                            onSelectWindUnit = onSelectWindUnit,
                            onToggleMajorWarnings = onToggleMajorWarnings,
                            onToggleEverydayAlerts = onToggleEverydayAlerts,
                            onToggleMorningSummary = onToggleMorningSummary,
                            onSetMorningSummaryTime = onSetMorningSummaryTime,
                            onSendTestMorningSummary = onSendTestMorningSummary,
                            onExportBackup = onExportBackup,
                            onInspectBackup = onInspectBackup,
                            onImportBackup = onImportBackup,
                            onResetAllSettings = onResetAllSettings,
                            onToggleStartHiddenOnLogin = onToggleStartHiddenOnLogin,
                            onToggleMinimizeToTray = onToggleMinimizeToTray,
                            onToggleDynamicTrayIcon = onToggleDynamicTrayIcon,
                            onSetTrayIconStyle = onSetTrayIconStyle,
                            onPickSavedLocation = onPickSavedLocation,
                            onRemoveSavedLocation = onRemoveSavedLocation,
                            onDismiss = onDismiss,
                        )
                        "Layout" -> LayoutSettingsTab(
                            cardOrder = cardOrder,
                            hiddenCards = hiddenCards,
                            detailTileOrder = detailTileOrder,
                            hiddenDetailTiles = hiddenDetailTiles,
                            outdoorTileOrder = outdoorTileOrder,
                            hiddenOutdoorTiles = hiddenOutdoorTiles,
                            isLayoutLocked = isLayoutLocked,
                            layoutPresets = layoutPresets,
                            onToggleLayoutLocked = onToggleLayoutLocked,
                            onToggleCardVisibility = onToggleCardVisibility,
                            onMoveCard = onMoveCard,
                            onToggleDetailTileVisibility = onToggleDetailTileVisibility,
                            onMoveDetailTile = onMoveDetailTile,
                            onToggleOutdoorTileVisibility = onToggleOutdoorTileVisibility,
                            onMoveOutdoorTile = onMoveOutdoorTile,
                            onResetCardLayout = onResetCardLayout,
                            onSaveLayoutPreset = onSaveLayoutPreset,
                            onApplyLayoutPreset = onApplyLayoutPreset,
                            onDeleteLayoutPreset = onDeleteLayoutPreset,
                        )
                        "Scene" -> SceneSettingsTab(
                            seasonalDecorEnabled = seasonalDecorEnabled,
                            fullScreenWeatherEffects = fullScreenWeatherEffects,
                            enabledHolidayCategories = enabledHolidayCategories,
                            devAnimationBarEnabled = devAnimationBarEnabled,
                            onToggleSeasonalDecor = onToggleSeasonalDecor,
                            onToggleFullScreenWeatherEffects = onToggleFullScreenWeatherEffects,
                            onToggleHolidayCategory = onToggleHolidayCategory,
                            onToggleDevAnimationBar = onToggleDevAnimationBar,
                        )
                        "Widget" -> KdeWidgetSettingsTab(
                            widgetStyle = widgetStyle,
                            widgetAccentHex = widgetAccentHex,
                            widgetBgHex = widgetBgHex,
                            widgetBgAlpha = widgetBgAlpha,
                            widgetShowClock = widgetShowClock,
                            widgetUse24HourClock = widgetUse24HourClock,
                            widgetForecastDays = widgetForecastDays,
                            widgetTextScale = widgetTextScale,
                            widgetShowExtraMetrics = widgetShowExtraMetrics,
                            onSetWidgetStyle = onSetWidgetStyle,
                            onSetWidgetAccentHex = onSetWidgetAccentHex,
                            onSetWidgetBgHex = onSetWidgetBgHex,
                            onSetWidgetBgAlpha = onSetWidgetBgAlpha,
                            onToggleWidgetShowClock = onToggleWidgetShowClock,
                            onToggleWidgetUse24HourClock = onToggleWidgetUse24HourClock,
                            onSetWidgetForecastDays = onSetWidgetForecastDays,
                            onSetWidgetTextScale = onSetWidgetTextScale,
                            onToggleWidgetShowExtraMetrics = onToggleWidgetShowExtraMetrics,
                        )
                        "System" -> SystemSettingsTab()
                        "About" -> AboutSettingsTab()
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralSettingsTab(
    locationMode: LocationMode,
    unit: TempUnit,
    windUnit: WindUnit,
    refreshIntervalMinutes: Int,
    majorWarningsEnabled: Boolean,
    everydayAlertsEnabled: Boolean,
    morningSummaryEnabled: Boolean,
    morningSummaryHour: Int,
    morningSummaryMinute: Int,
    startHiddenOnLogin: Boolean,
    minimizeToTray: Boolean,
    dynamicTrayIcon: Boolean,
    trayIconStyle: String,
    savedLocations: List<SavedLocation>,
    selectedIndex: Int,
    onSelectLocationMode: (LocationMode) -> Unit,
    onSelectRefreshInterval: (Int) -> Unit,
    onOpenManualInput: () -> Unit,
    onToggleUnit: () -> Unit,
    onSelectWindUnit: (WindUnit) -> Unit,
    onToggleMajorWarnings: () -> Unit,
    onToggleEverydayAlerts: () -> Unit,
    onToggleMorningSummary: () -> Unit,
    onSetMorningSummaryTime: (Int, Int) -> Unit,
    onSendTestMorningSummary: () -> Unit,
    onExportBackup: () -> String,
    onInspectBackup: (String) -> Result<BackupPreview>,
    onImportBackup: (String, BackupRestoreScope) -> Result<Unit>,
    onResetAllSettings: () -> Unit,
    onToggleStartHiddenOnLogin: () -> Unit,
    onToggleMinimizeToTray: () -> Unit,
    onToggleDynamicTrayIcon: () -> Unit,
    onSetTrayIconStyle: (String) -> Unit,
    onPickSavedLocation: (Int) -> Unit,
    onRemoveSavedLocation: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var backupStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var pendingRestore by remember { mutableStateOf<Pair<String, BackupPreview>?>(null) }
    var showFactoryResetConfirm by remember { mutableStateOf(false) }
    SettingsSectionLabel("Location Source")
    Spacer(modifier = Modifier.height(8.dp))

    SettingsModeCard(
        title = "Automatic Network Location",
        subtitle = "Detect your local town automatically via IP geolocation",
        icon = Icons.Rounded.MyLocation,
        selected = locationMode == LocationMode.AUTOMATIC,
        onClick = {
            onSelectLocationMode(LocationMode.AUTOMATIC)
            onDismiss()
        },
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingsModeCard(
        title = "Manual Search",
        subtitle = "Search by town, postcode, or lat, lon",
        icon = Icons.Rounded.EditLocationAlt,
        selected = locationMode == LocationMode.MANUAL,
        onClick = {
            onSelectLocationMode(LocationMode.MANUAL)
            onOpenManualInput()
        },
    )

    Spacer(modifier = Modifier.height(16.dp))
    SettingsSectionLabel("Units & Notifications")
    Spacer(modifier = Modifier.height(8.dp))

    SettingsPillRow(
        label = "Temperature",
        pillText = if (unit == TempUnit.CELSIUS) "Celsius (°C)" else "Fahrenheit (°F)",
        onClick = onToggleUnit,
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingsPillRow(
        label = "Wind & Distance",
        pillText = if (windUnit == WindUnit.KMH) "km/h & km" else "mph & miles",
        onClick = { onSelectWindUnit(if (windUnit == WindUnit.KMH) WindUnit.MPH else WindUnit.KMH) },
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingsSwitchRow(
        title = "Major Weather Warnings",
        subtitle = "Storms, high winds, heavy rain, snow, hail & ice",
        checked = majorWarningsEnabled,
        onToggle = onToggleMajorWarnings,
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingsSwitchRow(
        title = "Everyday Rain & Frost Alerts",
        subtitle = "Quiet heads-up for rain starting soon, frost & fog",
        checked = everydayAlertsEnabled,
        onToggle = onToggleEverydayAlerts,
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingsSwitchRow(
        title = "Daily Morning Summary",
        subtitle = "Optional morning desktop forecast with high/low, rain timing & coat tip",
        checked = morningSummaryEnabled,
        onToggle = onToggleMorningSummary,
    )
    if (morningSummaryEnabled) {
        Spacer(modifier = Modifier.height(8.dp))
        val formattedTime = remember(morningSummaryHour, morningSummaryMinute) {
            val h12 = if (morningSummaryHour % 12 == 0) 12 else morningSummaryHour % 12
            val amPm = if (morningSummaryHour < 12) "am" else "pm"
            String.format(Locale.US, "%d:%02d %s", h12, morningSummaryMinute, amPm)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Delivery Time", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(formattedTime, color = Color(0xFF7CE8FF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(-15 to "-15m", 15 to "+15m").forEach { (delta, label) ->
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                val total = (morningSummaryHour * 60 + morningSummaryMinute + delta + 1440) % 1440
                                onSetMorningSummaryTime(total / 60, total % 60)
                            },
                    ) {
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF39C4F0),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onSendTestMorningSummary),
                ) {
                    Text(
                        text = "Preview",
                        color = Color(0xFF07182E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
    if (majorWarningsEnabled || everydayAlertsEnabled) {
        Spacer(modifier = Modifier.height(8.dp))
        SettingsPillRow(
            label = "Test Desktop Popup",
            pillText = "Send Test",
            onClick = {
                DesktopPlatform.sendNotification(
                    title = "Horizon Weather Alerts Active",
                    body = "Desktop weather popups are working on this system.",
                    urgency = "normal",
                    iconName = "weather-few-clouds",
                )
            },
        )
    }
    Spacer(modifier = Modifier.height(10.dp))
    SettingsSegmentedCard(
        title = "Auto-Refresh Interval",
        options = listOf(15 to "15m", 30 to "30m", 60 to "1h", 0 to "Off"),
        selectedMatch = { refreshIntervalMinutes == it },
        onSelect = onSelectRefreshInterval,
    )

    Spacer(modifier = Modifier.height(16.dp))
    SettingsSectionLabel("Startup & Taskbar Tray")
    Spacer(modifier = Modifier.height(8.dp))

    SettingsSwitchRow(
        title = "Start on Login (Hidden)",
        subtitle = "Launch silently to the taskbar tray when you log in",
        checked = startHiddenOnLogin,
        onToggle = onToggleStartHiddenOnLogin,
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingsSwitchRow(
        title = "Minimize to Taskbar Tray",
        subtitle = "Keep running in the tray when closing the window",
        checked = minimizeToTray,
        onToggle = onToggleMinimizeToTray,
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingsSwitchRow(
        title = "Dynamic Weather Tray Icon",
        subtitle = "Update the taskbar tray icon to match the current weather (sun, moon, rain, snow, storm, fog)",
        checked = dynamicTrayIcon,
        onToggle = onToggleDynamicTrayIcon,
    )
    Spacer(modifier = Modifier.height(10.dp))
    SettingsSegmentedCard(
        title = "Tray Icon Style",
        options = listOf("white" to "White", "black" to "Black", "color" to "Color"),
        selectedMatch = { trayIconStyle.equals(it, ignoreCase = true) },
        onSelect = onSetTrayIconStyle,
    )

    Spacer(modifier = Modifier.height(16.dp))
    SettingsSectionLabel("Backup & Restore")
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF39C4F0),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    val chooser = JFileChooser().apply {
                        dialogTitle = "Save Horizon Weather Backup"
                        selectedFile = File(System.getProperty("user.home"), "horizon-weather-backup.json")
                        fileFilter = FileNameExtensionFilter("JSON Backup (*.json)", "json")
                    }
                    if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                        val file = chooser.selectedFile
                        val res = runCatching { file.writeText(onExportBackup()) }
                        backupStatus = if (res.isSuccess) {
                            true to "Backup saved to ${file.name}"
                        } else {
                            false to "Failed to save backup: ${res.exceptionOrNull()?.message}"
                        }
                    }
                },
        ) {
            Text(
                text = "Save Backup",
                color = Color(0xFF07182E),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 10.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    val chooser = JFileChooser().apply {
                        dialogTitle = "Restore Horizon Weather Backup"
                        fileFilter = FileNameExtensionFilter("JSON Backup (*.json)", "json")
                    }
                    if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                        val raw = runCatching { chooser.selectedFile.readText() }.getOrNull()
                        if (raw == null) {
                            backupStatus = false to "Couldn't read selected file."
                        } else {
                            val inspected = onInspectBackup(raw)
                            if (inspected.isSuccess) {
                                pendingRestore = raw to inspected.getOrThrow()
                            } else {
                                backupStatus = false to "Invalid backup file."
                            }
                        }
                    }
                },
        ) {
            Text(
                text = "Restore",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 10.dp),
            )
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x1FFF6B6B),
        border = BorderStroke(1.dp, Color(0x55FF6B6B)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { showFactoryResetConfirm = true },
    ) {
        Text(
            text = "Reset All Settings to Factory Defaults",
            color = Color(0xFFFF9E9E),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 9.dp),
        )
    }
    backupStatus?.let { (ok, msg) ->
        Text(
            text = msg,
            color = if (ok) Color(0xFF69F0AE) else Color(0xFFFF8A80),
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
    }

    pendingRestore?.let { (rawJson, preview) ->
        Dialog(onDismissRequest = { pendingRestore = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF101B30),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Restore Backup", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val citySummary = if (preview.cityCount == 0) {
                            "Saved places: None"
                        } else {
                            val names = preview.cityNames.take(3).joinToString(", ")
                            val more = if (preview.cityCount > 3) " +${preview.cityCount - 3} more" else ""
                            "Saved places (${preview.cityCount}): $names$more"
                        }
                        Text(citySummary, color = Color.White.copy(alpha = 0.90f), fontSize = 12.sp)
                        Text("Units: ${preview.tempUnitLabel} · ${preview.windUnitLabel}", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
                        Text("Layout: ${preview.hiddenCardCount} hidden cards · ${preview.presetCount} saved presets", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
                        Text(
                            text = if (preview.morningSummaryEnabled) "Morning Summary: On (${preview.morningSummaryTimeLabel})" else "Morning Summary: Off",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF39C4F0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val r = onImportBackup(rawJson, BackupRestoreScope.EVERYTHING)
                                pendingRestore = null
                                backupStatus = if (r.isSuccess) true to "Everything restored from backup!" else false to "Couldn't restore backup."
                            },
                    ) {
                        Text("Restore Everything", color = Color(0xFF07182E), fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable {
                                val r = onImportBackup(rawJson, BackupRestoreScope.LAYOUT_ONLY)
                                pendingRestore = null
                                backupStatus = if (r.isSuccess) true to "Custom layout & presets restored!" else false to "Couldn't restore layout."
                            },
                        ) {
                            Text("Layout Only", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable {
                                val r = onImportBackup(rawJson, BackupRestoreScope.SETTINGS_ONLY)
                                pendingRestore = null
                                backupStatus = if (r.isSuccess) true to "Settings & saved places restored!" else false to "Couldn't restore settings."
                            },
                        ) {
                            Text("Settings & Cities", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                        }
                    }
                    Text(
                        text = "Cancel",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { pendingRestore = null }.padding(vertical = 6.dp),
                    )
                }
            }
        }
    }

    if (showFactoryResetConfirm) {
        Dialog(onDismissRequest = { showFactoryResetConfirm = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF101B30),
                border = BorderStroke(1.dp, Color(0x66FF6B6B)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Reset All Settings?", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "This resets your layout, saved presets, saved cities, units, alerts, and widget preferences back to factory defaults.",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { showFactoryResetConfirm = false },
                        ) {
                            Text("Cancel", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFE53935),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable {
                                onResetAllSettings()
                                showFactoryResetConfirm = false
                                backupStatus = true to "All settings reset to factory defaults."
                            },
                        ) {
                            Text("Reset Everything", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                        }
                    }
                }
            }
        }
    }

    if (savedLocations.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        SettingsSectionLabel("Saved Locations (${savedLocations.size})")
        Spacer(modifier = Modifier.height(8.dp))

        savedLocations.forEachIndexed { idx, loc ->
            val isSelected = idx == selectedIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) Color(0x2E39C4F0) else Color.White.copy(alpha = 0.06f))
                    .clickable { onPickSavedLocation(idx) }
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) Color(0xFF7CE8FF) else Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loc.name,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (loc.region.isNotBlank()) {
                        Text(
                            text = loc.region,
                            color = Color.White.copy(alpha = 0.60f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = { onRemoveSavedLocation(idx) },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove ${loc.name}",
                        tint = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutSettingsTab(
    cardOrder: List<WeatherCardId>,
    hiddenCards: Set<WeatherCardId>,
    detailTileOrder: List<DetailTileId>,
    hiddenDetailTiles: Set<DetailTileId>,
    outdoorTileOrder: List<OutdoorTileId>,
    hiddenOutdoorTiles: Set<OutdoorTileId>,
    isLayoutLocked: Boolean,
    layoutPresets: List<LayoutPreset>,
    onToggleLayoutLocked: () -> Unit,
    onToggleCardVisibility: (WeatherCardId) -> Unit,
    onMoveCard: (Int, Int) -> Unit,
    onToggleDetailTileVisibility: (DetailTileId) -> Unit,
    onMoveDetailTile: (Int, Int) -> Unit,
    onToggleOutdoorTileVisibility: (OutdoorTileId) -> Unit,
    onMoveOutdoorTile: (Int, Int) -> Unit,
    onResetCardLayout: () -> Unit,
    onSaveLayoutPreset: (String) -> Unit,
    onApplyLayoutPreset: (String) -> Unit,
    onDeleteLayoutPreset: (String) -> Unit,
) {
    var presetNameInput by remember { mutableStateOf("") }
    var presetFeedback by remember { mutableStateOf<String?>(null) }
    val density = LocalDensity.current
    val rowStepPx = remember(density) { with(density) { 56.dp.toPx() } }
    val smallStepPx = remember(density) { with(density) { 44.dp.toPx() } }
    var draggedCard by remember { mutableStateOf<WeatherCardId?>(null) }
    var cardDragY by remember { mutableFloatStateOf(0f) }
    val latestCards by rememberUpdatedState(cardOrder)
    var draggedDetail by remember { mutableStateOf<DetailTileId?>(null) }
    var detailDragY by remember { mutableFloatStateOf(0f) }
    val latestDetails by rememberUpdatedState(detailTileOrder)
    var draggedOutdoor by remember { mutableStateOf<OutdoorTileId?>(null) }
    var outdoorDragY by remember { mutableFloatStateOf(0f) }
    val latestOutdoors by rememberUpdatedState(outdoorTileOrder)

    SettingsSectionLabel("Home Screen Cards")
    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isLayoutLocked) Color.White.copy(alpha = 0.08f) else Color(0x2B39C4F0))
            .clickable(onClick = onToggleLayoutLocked)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isLayoutLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            contentDescription = null,
            tint = if (isLayoutLocked) Color.White.copy(alpha = 0.78f) else Color(0xFF7CE8FF),
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isLayoutLocked) "Layout Locked" else "Layout Unlocked",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (isLayoutLocked) {
                    "Unlock to drag ≡ handles on the main screen, reorder, or hide tiles"
                } else {
                    "Drag ≡ headers on the main screen or use the arrows below"
                },
                color = Color.White.copy(alpha = 0.66f),
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = !isLayoutLocked,
            onCheckedChange = { onToggleLayoutLocked() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF07182E),
                checkedTrackColor = Color(0xFF39C4F0),
                uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.22f),
            ),
        )
    }

    if (!isLayoutLocked) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.10f),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onResetCardLayout),
        ) {
            Row(
                modifier = Modifier.padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Layout to Default", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    SettingsSectionLabel("Saved Layout Presets")
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = presetNameInput,
            onValueChange = { presetNameInput = it },
            placeholder = { Text("Preset name (e.g. Minimal)", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF39C4F0),
                unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                cursorColor = Color(0xFF39C4F0),
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF39C4F0),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    val name = presetNameInput.trim().ifBlank { "Layout ${layoutPresets.size + 1}" }
                    onSaveLayoutPreset(name)
                    presetNameInput = ""
                    presetFeedback = "Saved preset \"$name\""
                },
        ) {
            Text(
                text = "Save",
                color = Color(0xFF07182E),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            )
        }
    }
    presetFeedback?.let { msg ->
        Text(msg, color = Color(0xFF69F0AE), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
    if (layoutPresets.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        layoutPresets.forEach { preset ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(preset.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${preset.hiddenCards.size} hidden cards", color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF39C4F0).copy(alpha = 0.22f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            onApplyLayoutPreset(preset.id)
                            presetFeedback = "Applied \"${preset.name}\""
                        },
                ) {
                    Text("Apply", color = Color(0xFF7CE8FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = { onDeleteLayoutPreset(preset.id) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete preset", tint = Color(0xFFFF8A80), modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    val visibleCount = cardOrder.count { it !in hiddenCards }
    Spacer(modifier = Modifier.height(16.dp))
    SettingsSectionLabel("Tiles ($visibleCount of ${cardOrder.size} visible)")
    Spacer(modifier = Modifier.height(6.dp))
    cardOrder.forEachIndexed { idx, card ->
        val isVisible = card !in hiddenCards
        val isDragging = draggedCard == card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .zIndex(if (isDragging) 2f else 0f)
                .graphicsLayer {
                    if (isDragging) {
                        translationY = cardDragY
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                }
                .clip(RoundedCornerShape(14.dp))
                .background(
                    when {
                        isDragging -> Color(0x4439C4F0)
                        isVisible -> Color.White.copy(alpha = 0.08f)
                        else -> Color.White.copy(alpha = 0.03f)
                    }
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isLayoutLocked) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Drag ${card.label}",
                    tint = if (isDragging) Color(0xFF7CE8FF) else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier
                        .size(20.dp)
                        .pointerInput(card) {
                            detectDragGestures(
                                onDragStart = {
                                    draggedCard = card
                                    cardDragY = 0f
                                },
                                onDragEnd = {
                                    draggedCard = null
                                    cardDragY = 0f
                                },
                                onDragCancel = {
                                    draggedCard = null
                                    cardDragY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    cardDragY += dragAmount.y
                                    val curIdx = latestCards.indexOf(card)
                                    if (curIdx >= 0) {
                                        if (cardDragY > rowStepPx && curIdx < latestCards.lastIndex) {
                                            onMoveCard(curIdx, curIdx + 1)
                                            cardDragY -= rowStepPx
                                        } else if (cardDragY < -rowStepPx && curIdx > 0) {
                                            onMoveCard(curIdx, curIdx - 1)
                                            cardDragY += rowStepPx
                                        }
                                    }
                                },
                            )
                        },
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.label,
                    color = if (isVisible) Color.White else Color.White.copy(alpha = 0.45f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = card.subtitle,
                    color = Color.White.copy(alpha = if (isVisible) 0.60f else 0.35f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!isLayoutLocked) {
                IconButton(onClick = { if (idx > 0) onMoveCard(idx, idx - 1) }, enabled = idx > 0, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", tint = if (idx > 0) Color.White else Color.White.copy(alpha = 0.25f), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { if (idx < cardOrder.lastIndex) onMoveCard(idx, idx + 1) }, enabled = idx < cardOrder.lastIndex, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", tint = if (idx < cardOrder.lastIndex) Color.White else Color.White.copy(alpha = 0.25f), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onToggleCardVisibility(card) }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (isVisible) "Hide" else "Show",
                        tint = if (isVisible) Color(0xFF7CE8FF) else Color(0xFFFFAB91),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }

    val visibleDetailCount = detailTileOrder.count { it !in hiddenDetailTiles }
    Spacer(modifier = Modifier.height(16.dp))
    SettingsSectionLabel("Detail Tiles Grid ($visibleDetailCount of ${detailTileOrder.size} visible)")
    Spacer(modifier = Modifier.height(6.dp))
    detailTileOrder.forEachIndexed { idx, tile ->
        val isVisible = tile !in hiddenDetailTiles
        val isDragging = draggedDetail == tile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .zIndex(if (isDragging) 2f else 0f)
                .graphicsLayer {
                    if (isDragging) {
                        translationY = detailDragY
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                }
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDragging) Color(0x4439C4F0) else if (isVisible) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.03f))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isLayoutLocked) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Drag ${tile.label}",
                    tint = if (isDragging) Color(0xFF7CE8FF) else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier
                        .size(18.dp)
                        .pointerInput(tile) {
                            detectDragGestures(
                                onDragStart = { draggedDetail = tile; detailDragY = 0f },
                                onDragEnd = { draggedDetail = null; detailDragY = 0f },
                                onDragCancel = { draggedDetail = null; detailDragY = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    detailDragY += dragAmount.y
                                    val curIdx = latestDetails.indexOf(tile)
                                    if (curIdx >= 0) {
                                        if (detailDragY > smallStepPx && curIdx < latestDetails.lastIndex) {
                                            onMoveDetailTile(curIdx, curIdx + 1)
                                            detailDragY -= smallStepPx
                                        } else if (detailDragY < -smallStepPx && curIdx > 0) {
                                            onMoveDetailTile(curIdx, curIdx - 1)
                                            detailDragY += smallStepPx
                                        }
                                    }
                                },
                            )
                        },
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = tile.label,
                color = if (isVisible) Color.White else Color.White.copy(alpha = 0.45f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            if (!isLayoutLocked) {
                IconButton(onClick = { if (idx > 0) onMoveDetailTile(idx, idx - 1) }, enabled = idx > 0, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", tint = if (idx > 0) Color.White else Color.White.copy(alpha = 0.25f), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { if (idx < detailTileOrder.lastIndex) onMoveDetailTile(idx, idx + 1) }, enabled = idx < detailTileOrder.lastIndex, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", tint = if (idx < detailTileOrder.lastIndex) Color.White else Color.White.copy(alpha = 0.25f), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onToggleDetailTileVisibility(tile) }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (isVisible) "Hide" else "Show",
                        tint = if (isVisible) Color(0xFF7CE8FF) else Color(0xFFFFAB91),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }

    val visibleOutdoorCount = outdoorTileOrder.count { it !in hiddenOutdoorTiles }
    Spacer(modifier = Modifier.height(16.dp))
    SettingsSectionLabel("Outdoor & Comfort ($visibleOutdoorCount of ${outdoorTileOrder.size} visible)")
    Spacer(modifier = Modifier.height(6.dp))
    outdoorTileOrder.forEachIndexed { idx, tile ->
        val isVisible = tile !in hiddenOutdoorTiles
        val isDragging = draggedOutdoor == tile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .zIndex(if (isDragging) 2f else 0f)
                .graphicsLayer {
                    if (isDragging) {
                        translationY = outdoorDragY
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                }
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDragging) Color(0x4439C4F0) else if (isVisible) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.03f))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isLayoutLocked) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Drag ${tile.label}",
                    tint = if (isDragging) Color(0xFF7CE8FF) else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier
                        .size(18.dp)
                        .pointerInput(tile) {
                            detectDragGestures(
                                onDragStart = { draggedOutdoor = tile; outdoorDragY = 0f },
                                onDragEnd = { draggedOutdoor = null; outdoorDragY = 0f },
                                onDragCancel = { draggedOutdoor = null; outdoorDragY = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    outdoorDragY += dragAmount.y
                                    val curIdx = latestOutdoors.indexOf(tile)
                                    if (curIdx >= 0) {
                                        if (outdoorDragY > smallStepPx && curIdx < latestOutdoors.lastIndex) {
                                            onMoveOutdoorTile(curIdx, curIdx + 1)
                                            outdoorDragY -= smallStepPx
                                        } else if (outdoorDragY < -smallStepPx && curIdx > 0) {
                                            onMoveOutdoorTile(curIdx, curIdx - 1)
                                            outdoorDragY += smallStepPx
                                        }
                                    }
                                },
                            )
                        },
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = tile.label,
                color = if (isVisible) Color.White else Color.White.copy(alpha = 0.45f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            if (!isLayoutLocked) {
                IconButton(onClick = { if (idx > 0) onMoveOutdoorTile(idx, idx - 1) }, enabled = idx > 0, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", tint = if (idx > 0) Color.White else Color.White.copy(alpha = 0.25f), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { if (idx < outdoorTileOrder.lastIndex) onMoveOutdoorTile(idx, idx + 1) }, enabled = idx < outdoorTileOrder.lastIndex, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", tint = if (idx < outdoorTileOrder.lastIndex) Color.White else Color.White.copy(alpha = 0.25f), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onToggleOutdoorTileVisibility(tile) }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (isVisible) "Hide" else "Show",
                        tint = if (isVisible) Color(0xFF7CE8FF) else Color(0xFFFFAB91),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetsSettingsTab(
    snapshot: WeatherSnapshot,
    unit: TempUnit,
    windUnit: WindUnit,
    widgetLocation: SavedLocation?,
    savedLocations: List<SavedLocation>,
    widgetShowClock: Boolean,
    widgetTextScale: Float,
    widgetBgAlpha: Float,
    widgetStyle: String = "classic",
    widgetAccentHex: String = "#39C4F0",
    widgetBgHex: String = "#0A1426",
    widgetForecastDays: Int = 6,
    widgetUse24HourClock: Boolean = true,
    widgetShowExtraMetrics: Boolean = true,
    refreshIntervalMinutes: Int,
    onToggleWidgetShowClock: () -> Unit,
    onSetWidgetTextScale: (Float) -> Unit,
    onSetWidgetBgAlpha: (Float) -> Unit,
    onSetWidgetStyle: (String) -> Unit = {},
    onSetWidgetAccentHex: (String) -> Unit = {},
    onSetWidgetBgHex: (String) -> Unit = {},
    onSetWidgetForecastDays: (Int) -> Unit = {},
    onToggleWidgetUse24HourClock: () -> Unit = {},
    onToggleWidgetShowExtraMetrics: () -> Unit = {},
    onSelectRefreshInterval: (Int) -> Unit,
    onSelectWidgetLocation: (SavedLocation?) -> Unit,
) {
    // Live Interactive Widget Preview Card!
    val previewCity = widgetLocation?.name ?: snapshot.locationName
    val nowTime = remember {
        LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1D3557), Color(0xFF2B4C7E), Color(0xFF12233E))
                )
            )
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0B131C).copy(alpha = widgetBgAlpha))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (widgetShowClock) {
                    Text(
                        text = nowTime,
                        color = Color.White,
                        fontSize = (22f * widgetTextScale).coerceIn(16f, 28f).sp,
                        fontWeight = FontWeight.Light,
                        maxLines = 1,
                    )
                }
                Text(
                    text = "➤ $previewCity",
                    color = Color.White,
                    fontSize = (13f * widgetTextScale).coerceIn(11f, 17f).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${snapshot.condition.label} • ${snapshot.windKmh.formatWind(windUnit)} ${windUnit.speedLabel}",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = (11f * widgetTextScale).coerceIn(9f, 14f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                WeatherGlyph(condition = snapshot.condition, size = 28.dp)
                Text(
                    text = "${snapshot.tempC.formatTemp(unit)}°",
                    color = Color.White,
                    fontSize = (24f * widgetTextScale).coerceIn(18f, 30f).sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    SettingsSwitchRow(
        title = "Show Clock on Widgets",
        subtitle = "Hide clock for pure weather widgets",
        checked = widgetShowClock,
        onToggle = onToggleWidgetShowClock,
    )

    Spacer(modifier = Modifier.height(10.dp))

    SettingsSegmentedCard(
        title = "Widget Font Size",
        options = listOf(0.85f to "Small", 1.0f to "Normal", 1.15f to "Large", 1.30f to "XL"),
        selectedMatch = { abs(widgetTextScale - it) < 0.05f },
        onSelect = onSetWidgetTextScale,
    )

    Spacer(modifier = Modifier.height(10.dp))

    SettingsSegmentedCard(
        title = "Transparent Widget Backdrop",
        options = listOf(0f to "0%", 0.25f to "25%", 0.50f to "50%", 0.75f to "75%"),
        selectedMatch = { abs(widgetBgAlpha - it) < 0.05f },
        onSelect = onSetWidgetBgAlpha,
    )

    Spacer(modifier = Modifier.height(10.dp))

    SettingsSegmentedCard(
        title = "Auto-Refresh Interval",
        options = listOf(15 to "15m", 30 to "30m", 60 to "1h", 0 to "Off"),
        selectedMatch = { refreshIntervalMinutes == it },
        onSelect = onSelectRefreshInterval,
    )

    Spacer(modifier = Modifier.height(14.dp))
    SettingsSectionLabel("Widget Weather Location")
    Spacer(modifier = Modifier.height(8.dp))

    val followApp = widgetLocation == null
    SettingsSelectRow(
        title = "Follow App Location",
        subtitle = "Sync widgets with active city",
        selected = followApp,
        onClick = { onSelectWidgetLocation(null) },
    )
    savedLocations.forEach { loc ->
        val pinned = widgetLocation != null &&
            widgetLocation.name.equals(loc.name, ignoreCase = true) &&
            widgetLocation.region.equals(loc.region, ignoreCase = true)
        SettingsSelectRow(
            title = loc.name,
            subtitle = loc.region.ifBlank { "Pinned city" },
            selected = pinned,
            onClick = { onSelectWidgetLocation(loc) },
        )
    }
}

@Composable
private fun SceneSettingsTab(
    seasonalDecorEnabled: Boolean,
    fullScreenWeatherEffects: Boolean,
    enabledHolidayCategories: Set<HolidayCategory>,
    devAnimationBarEnabled: Boolean,
    onToggleSeasonalDecor: () -> Unit,
    onToggleFullScreenWeatherEffects: () -> Unit,
    onToggleHolidayCategory: (HolidayCategory) -> Unit,
    onToggleDevAnimationBar: () -> Unit,
) {
    SettingsSectionLabel("Living World Scene")
    Spacer(modifier = Modifier.height(8.dp))

    SettingsSwitchRow(
        title = "Full-Screen Weather Effects",
        subtitle = "Let rain, snow, sleet & hail fall across the whole screen (off keeps effects in the sky)",
        checked = fullScreenWeatherEffects,
        onToggle = onToggleFullScreenWeatherEffects,
    )
    Spacer(modifier = Modifier.height(8.dp))

    SettingsSwitchRow(
        title = "Seasonal & Holiday Scenes",
        subtitle = "Automatically celebrate holidays and seasonal moments in the alpine landscape",
        checked = seasonalDecorEnabled,
        onToggle = onToggleSeasonalDecor,
    )

    if (seasonalDecorEnabled) {
        Spacer(modifier = Modifier.height(14.dp))
        SettingsSectionLabel("Holidays & Traditions to Show")
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Choose which religious, cultural, and seasonal celebrations appear automatically.",
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 11.sp,
            lineHeight = 15.sp,
        )
        Spacer(modifier = Modifier.height(8.dp))

        HolidayCategory.entries.forEach { category ->
            val enabled = category in enabledHolidayCategories
            SettingsSelectRow(
                title = category.label,
                subtitle = category.examples,
                selected = enabled,
                onClick = { onToggleHolidayCategory(category) },
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    SettingsSectionLabel("Developer & Preview")
    Spacer(modifier = Modifier.height(8.dp))

    SettingsSwitchRow(
        title = "Animation Preview Bar",
        subtitle = "Show weather, Day/Night, Wind & all 15 Holiday preview chips on the main screen",
        checked = devAnimationBarEnabled,
        onToggle = onToggleDevAnimationBar,
    )
}

@Composable
private fun KdeWidgetSettingsTab(
    widgetStyle: String,
    widgetAccentHex: String,
    widgetBgHex: String,
    widgetBgAlpha: Float,
    widgetShowClock: Boolean,
    widgetUse24HourClock: Boolean,
    widgetForecastDays: Int,
    widgetTextScale: Float,
    widgetShowExtraMetrics: Boolean,
    onSetWidgetStyle: (String) -> Unit,
    onSetWidgetAccentHex: (String) -> Unit,
    onSetWidgetBgHex: (String) -> Unit,
    onSetWidgetBgAlpha: (Float) -> Unit,
    onToggleWidgetShowClock: () -> Unit,
    onToggleWidgetUse24HourClock: () -> Unit,
    onSetWidgetForecastDays: (Int) -> Unit,
    onSetWidgetTextScale: (Float) -> Unit,
    onToggleWidgetShowExtraMetrics: () -> Unit,
) {
    KdeDesktopWidgetCard()

    Spacer(modifier = Modifier.height(16.dp))
    SettingsSectionLabel("Widget Design Style")
    Spacer(modifier = Modifier.height(8.dp))

    val styles = listOf(
        Triple("classic", "Horizon Classic Glass", "Balanced frosted card with current weather & multi-day strip"),
        Triple("alpine", "Horizon Living Alpine", "Illustrated mountains, glowing moon/sun, cozy cabin & forecast bar"),
        Triple("clock", "Transparent Clock & Forecast", "Android-inspired wallpaper-blending hero clock + daily strip"),
        Triple("pill", "Minimal Corner Pill", "Compact rounded pill for a desktop corner or dock"),
        Triple("sparkline", "Hourly Sparkline & AQI", "Next-12h smooth temperature curve + live Air Quality badge"),
    )
    styles.forEach { (key, title, subtitle) ->
        SettingsSelectRow(
            title = title,
            subtitle = subtitle,
            selected = widgetStyle == key,
            onClick = { onSetWidgetStyle(key) },
        )
    }

    Spacer(modifier = Modifier.height(14.dp))
    SettingsSectionLabel("Accent Color")
    Spacer(modifier = Modifier.height(8.dp))

    val accents = listOf(
        "#39C4F0" to Color(0xFF39C4F0),
        "#2DD4BF" to Color(0xFF2DD4BF),
        "#C084FC" to Color(0xFFC084FC),
        "#FF8A65" to Color(0xFFFF8A65),
        "#FDE047" to Color(0xFFFDE047),
        "#F8FAFC" to Color(0xFFF8FAFC),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        accents.forEach { (hex, color) ->
            val selected = widgetAccentHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape,
                    )
                    .clickable { onSetWidgetAccentHex(hex) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected color",
                        tint = Color(0xFF07182E),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    SettingsSectionLabel("Background Color")
    Spacer(modifier = Modifier.height(8.dp))

    val bgSwatches = listOf(
        "#0A1426" to Color(0xFF0A1426),
        "#090A0F" to Color(0xFF090A0F),
        "#18202C" to Color(0xFF18202C),
        "#091E1C" to Color(0xFF091E1C),
        "#1C102B" to Color(0xFF1C102B),
        "#E2E8F0" to Color(0xFFE2E8F0),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        bgSwatches.forEach { (hex, color) ->
            val selected = widgetBgHex.equals(hex, ignoreCase = true)
            val isLight = hex.equals("#E2E8F0", ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) Color(0xFF39C4F0) else Color.White.copy(alpha = 0.30f),
                        shape = CircleShape,
                    )
                    .clickable { onSetWidgetBgHex(hex) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected background color",
                        tint = if (isLight) Color(0xFF07182E) else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    SettingsSectionLabel("Layout & Display")
    Spacer(modifier = Modifier.height(8.dp))

    SettingsSwitchRow(
        title = "Show Clock",
        subtitle = "Display live time and date on the desktop widget",
        checked = widgetShowClock,
        onToggle = onToggleWidgetShowClock,
    )
    if (widgetShowClock) {
        Spacer(modifier = Modifier.height(8.dp))
        SettingsSwitchRow(
            title = "24-Hour Clock",
            subtitle = "Use 24-hour time (23:15) instead of 12-hour (11:15 pm)",
            checked = widgetUse24HourClock,
            onToggle = onToggleWidgetUse24HourClock,
        )
    }

    Spacer(modifier = Modifier.height(8.dp))
    SettingsSwitchRow(
        title = "Show Extra Metrics",
        subtitle = "Display wind, rain %, humidity, sunrise/sunset & AQI badges",
        checked = widgetShowExtraMetrics,
        onToggle = onToggleWidgetShowExtraMetrics,
    )

    Spacer(modifier = Modifier.height(10.dp))
    SettingsSegmentedCard(
        title = "Forecast Days Shown",
        options = listOf(3 to "3", 4 to "4", 5 to "5", 6 to "6", 7 to "7"),
        selectedMatch = { widgetForecastDays == it },
        onSelect = onSetWidgetForecastDays,
    )

    Spacer(modifier = Modifier.height(10.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Background Opacity", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                text = "${(widgetBgAlpha * 100).toInt()}%",
                color = Color(0xFF7CE8FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Slider(
            value = widgetBgAlpha.coerceIn(0f, 0.95f),
            onValueChange = onSetWidgetBgAlpha,
            valueRange = 0f..0.95f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF39C4F0),
                activeTrackColor = Color(0xFF39C4F0),
                inactiveTrackColor = Color.White.copy(alpha = 0.18f),
            ),
        )
    }

    Spacer(modifier = Modifier.height(10.dp))
    SettingsSegmentedCard(
        title = "Text Size",
        options = listOf(0.90f to "Small", 1.0f to "Normal", 1.15f to "Large"),
        selectedMatch = { abs(widgetTextScale - it) < 0.05f },
        onSelect = onSetWidgetTextScale,
    )

    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Changes sync live to your KDE desktop widget automatically within 3 seconds.",
        color = Color.White.copy(alpha = 0.58f),
        fontSize = 11.sp,
    )
}

@Composable
private fun SystemSettingsTab() {
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<SystemDiagnosticsReport?>(null) }
    var isScanning by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isScanning = true
        report = LinuxSystemDiagnostics.inspectSystem()
        isScanning = false
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsSectionLabel("Detected Environment")
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.10f),
            modifier = Modifier
                .clip(CircleShape)
                .clickable(enabled = !isScanning) {
                    scope.launch {
                        isScanning = true
                        report = LinuxSystemDiagnostics.inspectSystem()
                        isScanning = false
                    }
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        color = Color(0xFF7CE8FF),
                        strokeWidth = 1.8.dp,
                        modifier = Modifier.size(12.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Re-check",
                        tint = Color(0xFF7CE8FF),
                        modifier = Modifier.size(13.dp),
                    )
                }
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isScanning) "Scanning..." else "Re-check",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    val current = report
    if (current == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = Color(0xFF39C4F0), strokeWidth = 2.dp)
        }
        return
    }

    // Detected OS / DE / Session / Package card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        SystemInfoRow("Operating System", current.osName)
        SystemInfoRow("Desktop / WM", current.desktopEnv)
        SystemInfoRow("Display Session", current.sessionType)
        SystemInfoRow("Package Format", current.packageFormat)
    }

    Spacer(modifier = Modifier.height(14.dp))
    val installedCount = current.checks.count { it.status == ExtraStatus.INSTALLED }
    SettingsSectionLabel("Extras & Compatibility ($installedCount/${current.checks.size} Ready)")
    Spacer(modifier = Modifier.height(8.dp))

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        current.checks.forEach { check ->
            val (icon, tint, badgeText, badgeBg) = when (check.status) {
                ExtraStatus.INSTALLED -> Quadruple(
                    Icons.Rounded.CheckCircle,
                    Color(0xFF69F0AE),
                    "Installed",
                    Color(0x2669F0AE),
                )
                ExtraStatus.OPTIONAL_MISSING -> Quadruple(
                    Icons.Rounded.Info,
                    Color(0xFFFFD54F),
                    "Optional",
                    Color(0x26FFD54F),
                )
                ExtraStatus.MISSING -> Quadruple(
                    Icons.Rounded.Warning,
                    Color(0xFFFF8A80),
                    "Missing",
                    Color(0x26FF8A80),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = check.name,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = check.detail,
                            color = Color.White.copy(alpha = 0.64f),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = badgeText,
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (!check.fixHint.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = check.fixHint,
                        color = Color(0xFF9BE7FF).copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x1A39C4F0))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                if (!check.fixCommand.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    CopyCommandBox(command = check.fixCommand)
                }
            }
        }
    }

    if (!current.suggestedInstallCommand.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(14.dp))
        SettingsSectionLabel("Install All Missing Extras")
        Spacer(modifier = Modifier.height(6.dp))
        CopyCommandBox(command = current.suggestedInstallCommand)
    }

    if (current.desktopEnv == "KDE Plasma" || KdePlasmoidManager.isInstalled()) {
        Spacer(modifier = Modifier.height(16.dp))
        KdeDesktopWidgetCard()
    }
}

@Composable
private fun KdeDesktopWidgetCard() {
    val scope = rememberCoroutineScope()
    var installed by remember { mutableStateOf(KdePlasmoidManager.isInstalled()) }
    var busy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    SettingsSectionLabel("KDE Plasma 6 Desktop Widget")
    Spacer(modifier = Modifier.height(8.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Horizon Weather Plasmoid",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Native KDE desktop & panel widget synced live with this app",
                    color = Color.White.copy(alpha = 0.66f),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (installed) Color(0x2669F0AE) else Color(0x26FFD54F))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = if (installed) "Installed" else "Not Installed",
                    color = if (installed) Color(0xFF69F0AE) else Color(0xFFFFD54F),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF39C4F0),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !busy) {
                        scope.launch {
                            busy = true
                            val res = KdePlasmoidManager.installOrUpdate()
                            installed = KdePlasmoidManager.isInstalled()
                            statusMsg = res.fold(
                                onSuccess = { "Installed! Right-click your desktop → Add or Manage Widgets → search 'Horizon Weather'." },
                                onFailure = { "Install failed: ${it.localizedMessage}" },
                            )
                            busy = false
                        }
                    },
            ) {
                Text(
                    text = when {
                        busy -> "Working..."
                        installed -> "Update KDE Widget"
                        else -> "Install KDE Widget"
                    },
                    color = Color(0xFF07182E),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 9.dp),
                )
            }

            if (installed) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x26FF8A80),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !busy) {
                            scope.launch {
                                busy = true
                                val res = KdePlasmoidManager.uninstall()
                                installed = KdePlasmoidManager.isInstalled()
                                statusMsg = res.fold(
                                    onSuccess = { "Uninstalled Horizon Weather KDE widget." },
                                    onFailure = { "Uninstall failed: ${it.localizedMessage}" },
                                )
                                busy = false
                            }
                        },
                ) {
                    Text(
                        text = "Remove",
                        color = Color(0xFFFF8A80),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }

        if (installed) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !busy) {
                        scope.launch {
                            busy = true
                            val res = KdePlasmoidManager.reloadPlasmaShell()
                            statusMsg = res.fold(
                                onSuccess = { "Reloading KDE Plasma Shell to apply widget & icon changes..." },
                                onFailure = { "Reload failed: ${it.localizedMessage}" },
                            )
                            delay(1500L)
                            busy = false
                        }
                    },
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reload KDE Plasma Shell",
                        tint = Color(0xFF7CE8FF),
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reload KDE Plasma Shell (Fix / Apply Update)",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        val hint = statusMsg
            ?: "After installing: Right-click desktop → Add or Manage Widgets → search 'Horizon Weather'."
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = hint,
            color = Color(0xFF9BE7FF).copy(alpha = 0.86f),
            fontSize = 11.sp,
            lineHeight = 15.sp,
        )
    }
}

@Composable
private fun CopyCommandBox(command: String) {
    val scope = rememberCoroutineScope()
    var copied by remember(command) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF071222))
            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = command,
            color = Color(0xFF7CE8FF),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 15.sp,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (copied) Color(0x3369F0AE) else Color.White.copy(alpha = 0.10f),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    DesktopPlatform.copyToClipboard(command)
                    copied = true
                    scope.launch {
                        delay(1800L)
                        copied = false
                    }
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = "Copy command",
                    tint = if (copied) Color(0xFF69F0AE) else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (copied) "Copied" else "Copy",
                    color = if (copied) Color(0xFF69F0AE) else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun SystemInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 12.sp,
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AboutSettingsTab() {
    val scope = rememberCoroutineScope()
    val currentVersion = DesktopPlatform.APP_VERSION
    var isChecking by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizonWeatherLogo(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Horizon Weather",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8), Color(0xFFE879F9))
                            )
                        )
                        .padding(horizontal = 9.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "v$currentVersion Linux",
                        color = Color(0xFF0A1224),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Live Open-Meteo forecasts, live moon phases, interactive radar map, pollen breakdown, and an animated procedural alpine landscape.",
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF39C4F0),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = !isChecking) {
                    isChecking = true
                    scope.launch {
                        updateResult = GitHubUpdateChecker.checkLatestRelease(currentVersion)
                        isChecking = false
                    }
                },
        ) {
            Row(
                modifier = Modifier.padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        color = Color(0xFF07182E),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isChecking) "Checking GitHub..." else "Check for Updates",
                    color = Color(0xFF07182E),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        when (val res = updateResult) {
            is UpdateCheckResult.UpToDate -> {
                val ver = res.currentVersion.removePrefix("v").removePrefix("V")
                Text(
                    text = "You're up to date (v$ver).",
                    color = Color(0xFF69F0AE),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            is UpdateCheckResult.NoReleasesYet -> {
                val ver = res.currentVersion.removePrefix("v").removePrefix("V")
                Text(
                    text = "No releases published yet (v$ver).",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            is UpdateCheckResult.UpdateAvailable -> {
                Spacer(modifier = Modifier.height(10.dp))
                InAppUpdateActionCard(update = res)
            }
            is UpdateCheckResult.Error -> {
                Text(
                    text = res.message,
                    color = Color(0xFFFF8A80),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            null -> Unit
        }
    }
}

@Composable
internal fun InAppUpdateActionCard(update: UpdateCheckResult.UpdateAvailable) {
    val scope = rememberCoroutineScope()
    val appImageFile = remember { DesktopPlatform.currentAppImageFile() }
    val canSelfUpdate = appImageFile != null && update.isAppImageAsset
    val ver = update.latestVersion.removePrefix("v").removePrefix("V")

    var isDownloading by remember(update) { mutableStateOf(false) }
    var progress by remember(update) { mutableFloatStateOf(0f) }
    var statusText by remember(update) { mutableStateOf("") }
    var updateInstalled by remember(update) { mutableStateOf(false) }
    var errorMessage by remember(update) { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x2638BDF8),
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Update available: v$ver",
                color = Color(0xFFFFE082),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            if (update.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = update.notes,
                    color = Color.White.copy(alpha = 0.80f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            when {
                isDownloading -> {
                    Text(
                        text = statusText.ifBlank { "Starting download..." },
                        color = Color(0xFF7CE8FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (progress >= 0f) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = Color(0xFF38BDF8),
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        LinearProgressIndicator(
                            color = Color(0xFF38BDF8),
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                        )
                    }
                }
                updateInstalled && appImageFile != null -> {
                    Text(
                        text = "v$ver downloaded and applied!",
                        color = Color(0xFF69F0AE),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF69F0AE),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { DesktopPlatform.restartAppImage(appImageFile) },
                    ) {
                        Text(
                            text = "Restart to Apply v$ver",
                            color = Color(0xFF07182E),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 9.dp),
                        )
                    }
                }
                else -> {
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = Color(0xFFFF8A80),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF38BDF8),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (canSelfUpdate && appImageFile != null) {
                                    isDownloading = true
                                    errorMessage = null
                                    progress = 0f
                                    statusText = "Connecting to GitHub..."
                                    scope.launch {
                                        val result = GitHubUpdateChecker.downloadAndInstallAppImage(
                                            downloadUrl = update.downloadUrl,
                                            targetAppImage = appImageFile,
                                        ) { frac, label ->
                                            progress = frac
                                            statusText = label
                                        }
                                        isDownloading = false
                                        result.onSuccess {
                                            updateInstalled = true
                                        }.onFailure { err ->
                                            errorMessage = err.localizedMessage ?: "Download failed"
                                        }
                                    }
                                } else {
                                    DesktopPlatform.openUrl(update.downloadUrl)
                                }
                            },
                    ) {
                        Text(
                            text = if (canSelfUpdate) "Download & Update to v$ver" else "Open Release v$ver",
                            color = Color(0xFF07182E),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 9.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = Color(0xFF7CE8FF).copy(alpha = 0.85f),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun SettingsModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0x2E39C4F0) else Color.White.copy(alpha = 0.07f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF7CE8FF) else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.62f), fontSize = 11.sp)
        }
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) Color(0xFF7CE8FF) else Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SettingsPillRow(
    label: String,
    pillText: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Surface(
            shape = CircleShape,
            color = Color(0x3339C4F0),
            border = BorderStroke(1.dp, Color(0xFF7CE8FF).copy(alpha = 0.55f)),
        ) {
            Text(
                text = pillText,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.62f), fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF07182E),
                checkedTrackColor = Color(0xFF39C4F0),
            ),
        )
    }
}

@Composable
private fun <T> SettingsSegmentedCard(
    title: String,
    options: List<Pair<T, String>>,
    selectedMatch: (T) -> Boolean,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (value, label) ->
                val selected = selectedMatch(value)
                Surface(
                    shape = CircleShape,
                    color = if (selected) Color(0xFF39C4F0) else Color.White.copy(alpha = 0.10f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { onSelect(value) },
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color(0xFF07182E) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSelectRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0x2E39C4F0) else Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) Color(0xFF7CE8FF) else Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.60f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
