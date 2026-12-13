package com.horizon.weather.data

import com.horizon.weather.model.TempUnit
import com.horizon.weather.model.WeatherSnapshot
import com.horizon.weather.model.WindUnit
import com.horizon.weather.model.formatTemp
import com.horizon.weather.model.formatWind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

@Serializable
data class WidgetDailyItem(
    val day: String,
    val conditionKey: String,
    val high: String,
    val low: String,
    val precipChance: Int,
)

@Serializable
data class WidgetHourlyItem(
    val label: String,
    val temp: Int,
    val precipChance: Int,
)

@Serializable
data class DesktopWidgetConfig(
    val style: String = "classic",
    val accentHex: String = "#39C4F0",
    val bgHex: String = "#0A1426",
    val bgAlpha: Float = 0.72f,
    val showClock: Boolean = true,
    val use24HourClock: Boolean = true,
    val forecastDays: Int = 6,
    val textScale: Float = 1.0f,
    val showExtraMetrics: Boolean = true,
)

@Serializable
data class DesktopWidgetState(
    val locationName: String,
    val region: String,
    val temp: String,
    val unitSymbol: String,
    val feelsLike: String,
    val high: String,
    val low: String,
    val conditionLabel: String,
    val conditionKey: String,
    val isDay: Boolean,
    val wind: String,
    val humidity: Int,
    val precipChance: Int,
    val aqi: Int,
    val aqiLabel: String,
    val sunrise: String,
    val sunset: String,
    val updatedLabel: String,
    val daily: List<WidgetDailyItem>,
    val hourly: List<WidgetHourlyItem>,
    val config: DesktopWidgetConfig = DesktopWidgetConfig(),
)

/**
 * Manages the built-in native KDE Plasma 6 Desktop Widget (Plasmoid: io.horizon.weather.widget)
 * supporting 5 Horizon styles (classic, alpine, clock, pill, sparkline) synced live with
 * ~/.config/horizon-weather/widget-state.json.
 */
object KdePlasmoidManager {
    const val PLUGIN_ID = "io.horizon.weather.widget"
    const val WIDGET_VERSION = DesktopPlatform.APP_VERSION
    const val LOCAL_PORT = 47391

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    private val latestJson = AtomicReference<String>("")

    @Volatile
    private var serverSocket: ServerSocket? = null

    fun startLocalWidgetServer() {
        if (serverSocket != null) return
        // Preload last saved state if available so widget shows data immediately on startup
        runCatching {
            if (stateFile.exists()) {
                latestJson.set(stateFile.readText())
            }
        }
        thread(isDaemon = true, name = "HorizonWidgetHttpServer") {
            runCatching {
                val ss = ServerSocket(LOCAL_PORT, 8, InetAddress.getByName("127.0.0.1"))
                serverSocket = ss
                while (!ss.isClosed) {
                    val client = runCatching { ss.accept() }.getOrNull() ?: break
                    runCatching {
                        client.soTimeout = 1500
                        client.use { sock ->
                            // Drain all HTTP request headers until the blank line so Linux never sends TCP RST
                            val reader = sock.getInputStream().bufferedReader()
                            var headerLines = 0
                            while (headerLines < 64) {
                                val line = reader.readLine() ?: break
                                if (line.isEmpty()) break
                                headerLines++
                            }
                            val body = latestJson.get().ifBlank {
                                if (stateFile.exists()) stateFile.readText() else "{}"
                            }.toByteArray(Charsets.UTF_8)
                            val header = (
                                "HTTP/1.1 200 OK\r\n" +
                                    "Content-Type: application/json; charset=utf-8\r\n" +
                                    "Content-Length: ${body.size}\r\n" +
                                    "Cache-Control: no-store, no-cache\r\n" +
                                    "Access-Control-Allow-Origin: *\r\n" +
                                    "Connection: close\r\n\r\n"
                                ).toByteArray(Charsets.UTF_8)
                            val out = sock.getOutputStream()
                            out.write(header)
                            out.write(body)
                            out.flush()
                            runCatching { sock.shutdownOutput() }
                        }
                    }
                }
            }
        }
    }

    fun stopLocalWidgetServer() {
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    val stateFile: File by lazy {
        val xdg = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }
        val base = if (xdg != null) File(xdg) else File(System.getProperty("user.home"), ".config")
        File(File(base, "horizon-weather"), "widget-state.json")
    }

    val plasmoidDir: File by lazy {
        val xdgData = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
        val base = if (xdgData != null) File(xdgData) else File(System.getProperty("user.home"), ".local/share")
        File(File(File(base, "plasma"), "plasmoids"), PLUGIN_ID)
    }

    val iconInstallFile: File by lazy {
        val xdgData = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
        val base = if (xdgData != null) File(xdgData) else File(System.getProperty("user.home"), ".local/share")
        File(File(File(File(base, "icons"), "hicolor"), "scalable"), "apps/$PLUGIN_ID.svg")
    }

    val pngIconInstallFile: File by lazy {
        val xdgData = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
        val base = if (xdgData != null) File(xdgData) else File(System.getProperty("user.home"), ".local/share")
        File(File(File(File(base, "icons"), "hicolor"), "256x256"), "apps/$PLUGIN_ID.png")
    }

    fun isInstalled(): Boolean {
        return File(plasmoidDir, "metadata.json").exists() &&
            File(plasmoidDir, "contents/ui/main.qml").exists()
    }

    suspend fun writeLiveState(
        snapshot: WeatherSnapshot,
        unit: TempUnit,
        windUnit: WindUnit,
        config: DesktopWidgetConfig = DesktopWidgetConfig(),
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val currentPrecip = snapshot.hourly
                .firstOrNull { !it.isSunrise && !it.isSunset }
                ?.precipChance
                ?: snapshot.daily.firstOrNull()?.precipChance
                ?: 0
            val dayCount = config.forecastDays.coerceIn(3, 7)
            val hourlySlice = snapshot.hourly
                .filter { !it.isSunrise && !it.isSunset }
                .take(12)
                .map { h ->
                    WidgetHourlyItem(
                        label = h.timeLabel,
                        temp = h.tempC.formatTemp(unit),
                        precipChance = h.precipChance,
                    )
                }
            val payload = DesktopWidgetState(
                locationName = snapshot.locationName,
                region = snapshot.region,
                temp = "${snapshot.tempC.formatTemp(unit)}°",
                unitSymbol = unit.symbol,
                feelsLike = "${snapshot.feelsLikeC.formatTemp(unit)}°",
                high = "${snapshot.highC.formatTemp(unit)}°",
                low = "${snapshot.lowC.formatTemp(unit)}°",
                conditionLabel = snapshot.condition.label,
                conditionKey = snapshot.condition.name,
                isDay = snapshot.isDay,
                wind = "${snapshot.windKmh.formatWind(windUnit)} ${windUnit.speedLabel} ${snapshot.windCompass}",
                humidity = snapshot.humidity,
                precipChance = currentPrecip,
                aqi = snapshot.aqiEuropean,
                aqiLabel = snapshot.aqiLabel,
                sunrise = snapshot.sunriseLabel,
                sunset = snapshot.sunsetLabel,
                updatedLabel = snapshot.updatedLabel,
                daily = snapshot.daily.take(dayCount).mapIndexed { idx, d ->
                    WidgetDailyItem(
                        day = if (idx == 0) "Today" else d.dayLabel.take(3),
                        conditionKey = d.condition.name,
                        high = "${d.highC.formatTemp(unit)}°",
                        low = "${d.lowC.formatTemp(unit)}°",
                        precipChance = d.precipChance,
                    )
                },
                hourly = hourlySlice,
                config = config,
            )
            val encoded = json.encodeToString(payload)
            latestJson.set(encoded)
            stateFile.parentFile?.mkdirs()
            val tmp = File(stateFile.parentFile, "${stateFile.name}.tmp")
            tmp.writeText(encoded)
            tmp.renameTo(stateFile)
        }
    }

    suspend fun installOrUpdate(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val uiDir = File(plasmoidDir, "contents/ui")
            val iconsDir = File(plasmoidDir, "contents/icons")
            uiDir.mkdirs()
            iconsDir.mkdirs()

            val svgBytes = KdePlasmoidManager::class.java.getResourceAsStream("/horizon-logo.svg")?.readBytes()
            val pngBytes = KdePlasmoidManager::class.java.getResourceAsStream("/horizon-logo.png")?.readBytes()
            var installedIcon = false
            if (svgBytes != null) {
                File(iconsDir, "horizon-weather.svg").writeBytes(svgBytes)
                runCatching {
                    iconInstallFile.parentFile?.mkdirs()
                    iconInstallFile.writeBytes(svgBytes)
                    installedIcon = true
                }
            }
            if (pngBytes != null) {
                File(iconsDir, "horizon-weather.png").writeBytes(pngBytes)
                runCatching {
                    pngIconInstallFile.parentFile?.mkdirs()
                    pngIconInstallFile.writeBytes(pngBytes)
                    installedIcon = true
                }
            }
            // Plasma KPlugin.Icon expects a theme icon name (not an absolute file path)
            val iconRef = if (installedIcon) PLUGIN_ID else "weather-few-clouds"

            File(plasmoidDir, "metadata.json").writeText(buildMetadataJson(iconRef))
            File(uiDir, "main.qml").writeText(buildMainQml(stateFile.absolutePath))

            runCatching {
                val hicolorDir = iconInstallFile.parentFile?.parentFile?.parentFile
                if (hicolorDir != null && hicolorDir.exists()) {
                    val pb = ProcessBuilder("gtk-update-icon-cache", "-f", "-t", hicolorDir.absolutePath)
                    pb.environment().remove("LD_LIBRARY_PATH")
                    pb.environment().remove("APPIMAGE")
                    pb.environment().remove("APPDIR")
                    pb.start().waitFor()
                }
            }
            runCatching {
                val pb = ProcessBuilder("kbuildsycoca6")
                pb.environment().remove("LD_LIBRARY_PATH")
                pb.environment().remove("APPIMAGE")
                pb.environment().remove("APPDIR")
                pb.start().waitFor()
            }

            "Installed Horizon Weather KDE Plasma 6 widget to ${plasmoidDir.absolutePath}"
        }
    }

    suspend fun uninstall(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (plasmoidDir.exists()) {
                plasmoidDir.deleteRecursively()
            }
            if (iconInstallFile.exists()) {
                iconInstallFile.delete()
            }
            if (pngIconInstallFile.exists()) {
                pngIconInstallFile.delete()
            }
            "Removed Horizon Weather KDE Plasma 6 widget"
        }
    }

    suspend fun reloadPlasmaShell(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val pb = ProcessBuilder("sh", "-c", "kquitapp6 plasmashell && kstart plasmashell")
            pb.environment().remove("LD_LIBRARY_PATH")
            pb.environment().remove("APPIMAGE")
            pb.environment().remove("APPDIR")
            pb.environment().remove("ARGV0")
            pb.environment().remove("OWD")
            pb.start()
            "Reloading KDE Plasma Shell..."
        }
    }

    private fun buildMetadataJson(iconRef: String): String {
        val escapedIcon = iconRef.replace("\\", "\\\\").replace("\"", "\\\"")
        return """
        {
            "KPackageStructure": "Plasma/Applet",
            "KPlugin": {
                "Authors": [
                    {
                        "Name": "Horizon Weather"
                    }
                ],
                "Category": "Weather",
                "Description": "Live Horizon Weather desktop widget with 5 Horizon themes synced with Horizon Weather",
                "EnabledByDefault": true,
                "Icon": "$escapedIcon",
                "Id": "$PLUGIN_ID",
                "License": "MIT",
                "Name": "Horizon Weather",
                "Version": "$WIDGET_VERSION"
            },
            "X-Plasma-API-Minimum-Version": "6.0"
        }
        """.trimIndent() + "\n"
    }

    private fun buildMainQml(stateFilePath: String): String {
        val escapedPath = stateFilePath.replace("\\", "\\\\").replace("\"", "\\\"")
        return """
import QtQuick
import QtQuick.Layouts
import org.kde.plasma.plasmoid
import org.kde.plasma.core as PlasmaCore
import org.kde.kirigami as Kirigami

PlasmoidItem {
    id: root

    Plasmoid.backgroundHints: PlasmaCore.Types.NoBackground

    readonly property string stateUrl: "http://127.0.0.1:$LOCAL_PORT/widget-state.json"
    property string clockText: ""
    property string dateText: ""

    property var weather: ({
        locationName: "Horizon Weather",
        region: "",
        temp: "--°",
        unitSymbol: "°C",
        feelsLike: "--°",
        high: "--°",
        low: "--°",
        conditionLabel: "Open Horizon Weather to sync",
        conditionKey: "MOSTLY_CLOUDY",
        isDay: true,
        wind: "--",
        humidity: 0,
        precipChance: 0,
        aqi: 20,
        aqiLabel: "Good",
        sunrise: "--",
        sunset: "--",
        updatedLabel: "",
        daily: [],
        hourly: [],
        config: {
            style: "classic",
            accentHex: "#39C4F0",
            bgHex: "#0A1426",
            bgAlpha: 0.72,
            showClock: true,
            use24HourClock: true,
            forecastDays: 6,
            textScale: 1.0,
            showExtraMetrics: true
        }
    })

    readonly property var cfg: weather.config ? weather.config : ({
        style: "classic",
        accentHex: "#39C4F0",
        bgHex: "#0A1426",
        bgAlpha: 0.72,
        showClock: true,
        use24HourClock: true,
        forecastDays: 6,
        textScale: 1.0,
        showExtraMetrics: true
    })
    readonly property string activeStyle: cfg.style ? cfg.style : "classic"
    readonly property color accentColor: cfg.accentHex ? cfg.accentHex : "#39C4F0"
    readonly property color bgColor: cfg.bgHex ? cfg.bgHex : "#0A1426"
    readonly property real bgAlpha: cfg.bgAlpha !== undefined ? Math.max(0.0, Math.min(0.96, cfg.bgAlpha)) : 0.72
    readonly property bool isLightBg: (bgColor.r * 0.299 + bgColor.g * 0.587 + bgColor.b * 0.114) > 0.65 && bgAlpha > 0.40
    readonly property color fgColor: isLightBg ? "#0B172A" : "#FFFFFF"
    readonly property color subFgColor: isLightBg ? Qt.rgba(0.05, 0.10, 0.18, 0.76) : Qt.rgba(1, 1, 1, 0.80)
    readonly property int textShadowStyle: (!isLightBg && bgAlpha < 0.45) ? Text.Outline : Text.Normal
    readonly property color textShadowColor: Qt.rgba(0, 0, 0, 0.68)
    readonly property real ts: cfg.textScale !== undefined ? Math.max(0.85, Math.min(1.25, cfg.textScale)) : 1.0
    readonly property bool showClock: cfg.showClock !== undefined ? cfg.showClock : true
    readonly property bool use24h: cfg.use24HourClock !== undefined ? cfg.use24HourClock : true
    readonly property bool showExtra: cfg.showExtraMetrics !== undefined ? cfg.showExtraMetrics : true

    function iconForCondition(key, isDay) {
        switch (key) {
            case "SUNNY": return isDay ? "weather-clear" : "weather-clear-night"
            case "PARTLY_CLOUDY": return isDay ? "weather-few-clouds" : "weather-few-clouds-night"
            case "GOLDEN_HOUR": return "weather-clear"
            case "CLEAR_NIGHT": return "weather-clear-night"
            case "MOSTLY_CLOUDY": return isDay ? "weather-many-clouds" : "weather-clouds-night"
            case "OVERCAST": return "weather-overcast"
            case "DRIZZLE":
            case "LIGHT_RAIN": return "weather-showers-scattered"
            case "RAINY": return "weather-showers"
            case "SLEET": return "weather-snow-rain"
            case "THUNDERSTORM": return "weather-storm"
            case "HAIL": return "weather-hail"
            case "SNOWY": return "weather-snow-scattered"
            case "HEAVY_SNOW": return "weather-snow"
            case "FOGGY": return "weather-fog"
            default: return isDay ? "weather-clouds" : "weather-clouds-night"
        }
    }

    function updateClock() {
        var now = new Date()
        var h = now.getHours()
        var m = now.getMinutes()
        var mm = m < 10 ? "0" + m : "" + m
        if (root.use24h) {
            var hh = h < 10 ? "0" + h : "" + h
            root.clockText = hh + ":" + mm
        } else {
            var suffix = h >= 12 ? "pm" : "am"
            var h12 = h % 12
            if (h12 === 0) h12 = 12
            root.clockText = h12 + ":" + mm + " " + suffix
        }
        var days = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"]
        var months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"]
        root.dateText = days[now.getDay()] + ", " + now.getDate() + " " + months[now.getMonth()]
    }

    function loadWeatherState() {
        var xhr = new XMLHttpRequest()
        xhr.onreadystatechange = function() {
            if (xhr.readyState === XMLHttpRequest.DONE) {
                if (xhr.responseText && xhr.responseText.length > 2) {
                    try {
                        root.weather = JSON.parse(xhr.responseText)
                        root.updateClock()
                    } catch (e) {}
                }
            }
        }
        xhr.open("GET", root.stateUrl + "?t=" + Date.now())
        xhr.send()
    }

    Component.onCompleted: {
        updateClock()
        loadWeatherState()
    }

    Timer {
        interval: 1500
        running: true
        repeat: true
        onTriggered: root.loadWeatherState()
    }

    Timer {
        interval: 1000
        running: true
        repeat: true
        onTriggered: root.updateClock()
    }

    // Compact representation when placed on a KDE Panel
    compactRepresentation: MouseArea {
        Layout.minimumWidth: compactRow.implicitWidth + 10
        Layout.preferredWidth: compactRow.implicitWidth + 14
        onClicked: root.expanded = !root.expanded

        RowLayout {
            id: compactRow
            anchors.centerIn: parent
            spacing: 4

            Kirigami.Icon {
                source: root.iconForCondition(root.weather.conditionKey, root.weather.isDay)
                Layout.preferredWidth: 20
                Layout.preferredHeight: 20
            }
            Text {
                text: root.weather.temp
                color: "#F0F4F8"
                font.pixelSize: Math.round(13 * root.ts)
                font.bold: true
            }
        }
    }

    fullRepresentation: Item {
        Layout.minimumWidth: root.activeStyle === "pill" ? 220 : 280
        Layout.minimumHeight: root.activeStyle === "pill" ? Math.round(68 * root.ts) : Math.round(186 * root.ts)
        Layout.preferredWidth: root.activeStyle === "pill" ? 300 : 410
        Layout.preferredHeight: root.activeStyle === "pill" ? Math.round(84 * root.ts) : Math.round(248 * root.ts)

        // ============================================================
        // STYLE 1: CLASSIC GLASS
        // ============================================================
        Rectangle {
            visible: root.activeStyle === "classic"
            anchors.fill: parent
            anchors.margins: 4
            radius: 20
            clip: true
            border.width: root.bgAlpha > 0.05 ? 1 : 0
            border.color: Qt.rgba(root.accentColor.r, root.accentColor.g, root.accentColor.b, 0.30)
            color: Qt.rgba(root.bgColor.r, root.bgColor.g, root.bgColor.b, root.bgAlpha)

            ColumnLayout {
                anchors.fill: parent
                anchors.margins: root.ts > 1.05 ? 12 : 15
                spacing: root.ts > 1.05 ? 6 : 9

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 8

                    ColumnLayout {
                        Layout.fillWidth: true
                        Layout.minimumWidth: 0
                        spacing: 2

                        RowLayout {
                            Layout.fillWidth: true
                            spacing: 6
                            Text {
                                text: "▸ " + root.weather.locationName
                                color: root.fgColor
                                style: root.textShadowStyle
                                styleColor: root.textShadowColor
                                font.pixelSize: Math.round(15 * root.ts)
                                font.bold: true
                                elide: Text.ElideRight
                                Layout.fillWidth: true
                                Layout.minimumWidth: 0
                            }
                            Text {
                                visible: root.showClock
                                text: root.clockText
                                color: root.accentColor
                                style: root.textShadowStyle
                                styleColor: root.textShadowColor
                                font.pixelSize: Math.round(13 * root.ts)
                                font.bold: true
                            }
                        }
                        Text {
                            text: root.weather.conditionLabel + (root.showClock ? "  •  " + root.dateText : "")
                            color: root.subFgColor
                            style: root.textShadowStyle
                            styleColor: root.textShadowColor
                            font.pixelSize: Math.round(11 * root.ts)
                            wrapMode: Text.WordWrap
                            maximumLineCount: 2
                            elide: Text.ElideRight
                            Layout.fillWidth: true
                            Layout.minimumWidth: 0
                        }
                        Text {
                            visible: root.showExtra
                            text: "Wind " + root.weather.wind + " • ☂ " + root.weather.precipChance + "% • " + root.weather.humidity + "%"
                            color: root.accentColor
                            style: root.textShadowStyle
                            styleColor: root.textShadowColor
                            font.pixelSize: Math.round(10 * root.ts)
                            wrapMode: Text.WordWrap
                            maximumLineCount: 2
                            elide: Text.ElideRight
                            Layout.fillWidth: true
                            Layout.minimumWidth: 0
                        }
                    }

                    RowLayout {
                        Layout.alignment: Qt.AlignTop | Qt.AlignRight
                        spacing: 6
                        Kirigami.Icon {
                            source: root.iconForCondition(root.weather.conditionKey, root.weather.isDay)
                            Layout.preferredWidth: 34
                            Layout.preferredHeight: 34
                        }
                        ColumnLayout {
                            spacing: 1
                            Text {
                                text: root.weather.temp
                                color: root.fgColor
                                style: root.textShadowStyle
                                styleColor: root.textShadowColor
                                font.pixelSize: Math.round(28 * root.ts)
                                font.bold: true
                                Layout.alignment: Qt.AlignRight
                            }
                            Text {
                                text: "Feels " + root.weather.feelsLike + " • ↑" + root.weather.high + " ↓" + root.weather.low
                                color: root.subFgColor
                                style: root.textShadowStyle
                                styleColor: root.textShadowColor
                                font.pixelSize: Math.round(9 * root.ts)
                                Layout.alignment: Qt.AlignRight
                            }
                        }
                    }
                }

                Rectangle {
                    Layout.fillWidth: true
                    height: 1
                    color: root.isLightBg ? Qt.rgba(0, 0, 0, 0.12) : Qt.rgba(1, 1, 1, 0.14)
                }

                RowLayout {
                    Layout.fillWidth: true
                    Layout.fillHeight: true
                    spacing: 5

                    Repeater {
                        model: root.weather.daily
                        delegate: Rectangle {
                            Layout.fillWidth: true
                            Layout.fillHeight: true
                            Layout.preferredWidth: 1
                            radius: 12
                            color: index === 0
                                ? Qt.rgba(root.accentColor.r, root.accentColor.g, root.accentColor.b, 0.16)
                                : (root.isLightBg ? Qt.rgba(0, 0, 0, 0.05) : Qt.rgba(1, 1, 1, root.bgAlpha > 0.15 ? 0.05 : 0.02))

                            ColumnLayout {
                                anchors.fill: parent
                                anchors.margins: 4
                                spacing: 1

                                Text {
                                    text: modelData.day
                                    color: index === 0 ? root.accentColor : root.subFgColor
                                    style: root.textShadowStyle
                                    styleColor: root.textShadowColor
                                    font.pixelSize: Math.round(10 * root.ts)
                                    fontSizeMode: Text.Fit
                                    minimumPixelSize: 8
                                    font.bold: index === 0
                                    horizontalAlignment: Text.AlignHCenter
                                    Layout.fillWidth: true
                                }
                                Kirigami.Icon {
                                    source: root.iconForCondition(modelData.conditionKey, true)
                                    Layout.preferredWidth: 20
                                    Layout.preferredHeight: 20
                                    Layout.alignment: Qt.AlignHCenter
                                }
                                Text {
                                    text: modelData.precipChance + "%"
                                    color: modelData.precipChance > 0 ? root.accentColor : root.subFgColor
                                    style: root.textShadowStyle
                                    styleColor: root.textShadowColor
                                    font.pixelSize: Math.round(9 * root.ts)
                                    fontSizeMode: Text.Fit
                                    minimumPixelSize: 8
                                    horizontalAlignment: Text.AlignHCenter
                                    Layout.fillWidth: true
                                }
                                Text {
                                    text: modelData.high
                                    color: "#FF8A65"
                                    style: root.textShadowStyle
                                    styleColor: root.textShadowColor
                                    font.pixelSize: Math.round(11 * root.ts)
                                    fontSizeMode: Text.Fit
                                    minimumPixelSize: 9
                                    font.bold: true
                                    horizontalAlignment: Text.AlignHCenter
                                    Layout.fillWidth: true
                                }
                                Text {
                                    text: modelData.low
                                    color: "#64B5F6"
                                    style: root.textShadowStyle
                                    styleColor: root.textShadowColor
                                    font.pixelSize: Math.round(10 * root.ts)
                                    fontSizeMode: Text.Fit
                                    minimumPixelSize: 8
                                    horizontalAlignment: Text.AlignHCenter
                                    Layout.fillWidth: true
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // STYLE 2: LIVING ALPINE SCENE
        // ============================================================
        Rectangle {
            visible: root.activeStyle === "alpine"
            anchors.fill: parent
            anchors.margins: 4
            radius: 22
            clip: true
            border.width: 1
            border.color: Qt.rgba(root.accentColor.r, root.accentColor.g, root.accentColor.b, 0.34)
            color: Qt.rgba(0.05, 0.11, 0.22, Math.max(0.45, root.bgAlpha))

            Canvas {
                id: alpineCanvas
                anchors.fill: parent
                Connections {
                    target: root
                    function onWeatherChanged() { alpineCanvas.requestPaint() }
                }
                onPaint: {
                    var ctx = getContext("2d")
                    var w = width
                    var h = height
                    ctx.clearRect(0, 0, w, h)

                    var isDay = root.weather.isDay
                    var sky = ctx.createLinearGradient(0, 0, 0, h)
                    if (isDay) {
                        sky.addColorStop(0.0, "#1D4ED8")
                        sky.addColorStop(0.55, "#38BDF8")
                        sky.addColorStop(1.0, "#0F3D5E")
                    } else {
                        sky.addColorStop(0.0, "#09152E")
                        sky.addColorStop(0.58, "#152B54")
                        sky.addColorStop(1.0, "#0A1B30")
                    }
                    ctx.fillStyle = sky
                    ctx.fillRect(0, 0, w, h)

                    // Stars at night / Sun glow during day
                    if (!isDay) {
                        ctx.fillStyle = "rgba(255,255,255,0.65)"
                        var stars = [[0.12,0.14],[0.31,0.10],[0.54,0.17],[0.67,0.11],[0.22,0.25],[0.45,0.08]]
                        for (var i = 0; i < stars.length; i++) {
                            ctx.beginPath()
                            ctx.arc(w * stars[i][0], h * stars[i][1], 1.3, 0, Math.PI * 2)
                            ctx.fill()
                        }
                        // Crescent moon
                        ctx.fillStyle = "rgba(56,189,248,0.18)"
                        ctx.beginPath(); ctx.arc(w * 0.82, h * 0.22, 24, 0, Math.PI * 2); ctx.fill()
                        ctx.fillStyle = "#F8FAFC"
                        ctx.beginPath(); ctx.arc(w * 0.82, h * 0.22, 13, 0, Math.PI * 2); ctx.fill()
                        ctx.fillStyle = "#102344"
                        ctx.beginPath(); ctx.arc(w * 0.82 + 6, h * 0.22 - 2, 11, 0, Math.PI * 2); ctx.fill()
                    } else {
                        ctx.fillStyle = "rgba(253,224,71,0.24)"
                        ctx.beginPath(); ctx.arc(w * 0.80, h * 0.22, 30, 0, Math.PI * 2); ctx.fill()
                        ctx.fillStyle = "#FEF08A"
                        ctx.beginPath(); ctx.arc(w * 0.80, h * 0.22, 15, 0, Math.PI * 2); ctx.fill()
                    }

                    // Far Mountains
                    ctx.fillStyle = isDay ? "rgba(30,78,121,0.65)" : "rgba(27,52,92,0.88)"
                    ctx.beginPath()
                    ctx.moveTo(0, h * 0.72)
                    ctx.lineTo(w * 0.20, h * 0.46)
                    ctx.lineTo(w * 0.38, h * 0.67)
                    ctx.lineTo(w * 0.60, h * 0.43)
                    ctx.lineTo(w * 0.80, h * 0.64)
                    ctx.lineTo(w, h * 0.50)
                    ctx.lineTo(w, h)
                    ctx.lineTo(0, h)
                    ctx.closePath()
                    ctx.fill()

                    // Foreground hill
                    ctx.fillStyle = isDay ? "#14532D" : "#0B1E33"
                    ctx.beginPath()
                    ctx.moveTo(0, h * 0.78)
                    ctx.quadraticCurveTo(w * 0.35, h * 0.65, w * 0.68, h * 0.75)
                    ctx.quadraticCurveTo(w * 0.86, h * 0.80, w, h * 0.72)
                    ctx.lineTo(w, h)
                    ctx.lineTo(0, h)
                    ctx.closePath()
                    ctx.fill()

                    // Cozy cabin silhouette with glowing windows
                    var cx = w * 0.76
                    var cy = h * 0.64
                    ctx.fillStyle = isDay ? "#451A03" : "#1E293B"
                    ctx.beginPath()
                    ctx.moveTo(cx - 4, cy + 12)
                    ctx.lineTo(cx + 14, cy)
                    ctx.lineTo(cx + 32, cy + 12)
                    ctx.closePath()
                    ctx.fill()
                    ctx.fillStyle = isDay ? "#78350F" : "#334155"
                    ctx.fillRect(cx, cy + 12, 28, 18)
                    ctx.fillStyle = "#FDE047"
                    ctx.fillRect(cx + 5, cy + 17, 6, 6)
                    ctx.fillRect(cx + 16, cy + 17, 6, 6)
                }
            }

            ColumnLayout {
                anchors.fill: parent
                anchors.margins: 14
                spacing: 6

                RowLayout {
                    Layout.fillWidth: true
                    ColumnLayout {
                        Layout.fillWidth: true
                        spacing: 1
                        RowLayout {
                            spacing: 6
                            Text {
                                text: "▸ " + root.weather.locationName
                                color: "#FFFFFF"
                                font.pixelSize: Math.round(13 * root.ts)
                                font.bold: true
                            }
                            Text {
                                visible: root.showClock
                                text: root.clockText
                                color: root.accentColor
                                font.pixelSize: Math.round(12 * root.ts)
                                font.bold: true
                            }
                        }
                        Text {
                            text: root.weather.temp
                            color: "#FFFFFF"
                            font.pixelSize: Math.round(42 * root.ts)
                            font.weight: Font.Light
                        }
                        Text {
                            text: root.weather.conditionLabel + "  •  Feels " + root.weather.feelsLike
                            color: Qt.rgba(1, 1, 1, 0.90)
                            font.pixelSize: Math.round(11 * root.ts)
                        }
                    }

                    Rectangle {
                        visible: root.showExtra
                        radius: 12
                        color: Qt.rgba(0, 0, 0, 0.34)
                        border.width: 1
                        border.color: Qt.rgba(1, 1, 1, 0.16)
                        Layout.alignment: Qt.AlignTop
                        implicitWidth: badgeCol.implicitWidth + 16
                        implicitHeight: badgeCol.implicitHeight + 10

                        ColumnLayout {
                            id: badgeCol
                            anchors.centerIn: parent
                            spacing: 2
                            Text {
                                text: "↑" + root.weather.high + "  ↓" + root.weather.low
                                color: "#FFFFFF"
                                font.pixelSize: Math.round(11 * root.ts)
                                font.bold: true
                                Layout.alignment: Qt.AlignRight
                            }
                            Text {
                                text: "☂ " + root.weather.precipChance + "%  •  " + root.weather.wind
                                color: root.accentColor
                                font.pixelSize: Math.round(10 * root.ts)
                                Layout.alignment: Qt.AlignRight
                            }
                        }
                    }
                }

                Item { Layout.fillHeight: true }

                Rectangle {
                    Layout.fillWidth: true
                    implicitHeight: alpineStrip.implicitHeight + 12
                    radius: 14
                    color: Qt.rgba(0.03, 0.06, 0.12, 0.68)
                    border.width: 1
                    border.color: Qt.rgba(1, 1, 1, 0.14)

                    RowLayout {
                        id: alpineStrip
                        anchors.fill: parent
                        anchors.margins: 6
                        spacing: 4

                        Repeater {
                            model: root.weather.daily
                            delegate: Item {
                                Layout.fillWidth: true
                                Layout.preferredWidth: 1
                                implicitHeight: alpineDayCol.implicitHeight
                                ColumnLayout {
                                    id: alpineDayCol
                                    anchors.fill: parent
                                    spacing: 1
                                    Text {
                                        text: modelData.day
                                        color: index === 0 ? root.accentColor : Qt.rgba(1, 1, 1, 0.78)
                                        font.pixelSize: Math.round(10 * root.ts)
                                        fontSizeMode: Text.Fit
                                        minimumPixelSize: 8
                                        font.bold: index === 0
                                        horizontalAlignment: Text.AlignHCenter
                                        Layout.fillWidth: true
                                    }
                                    Text {
                                        text: modelData.high + "/" + modelData.low
                                        color: "#FFFFFF"
                                        font.pixelSize: Math.round(10 * root.ts)
                                        fontSizeMode: Text.Fit
                                        minimumPixelSize: 8
                                        font.bold: true
                                        horizontalAlignment: Text.AlignHCenter
                                        Layout.fillWidth: true
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // STYLE 3: TRANSPARENT CLOCK & FORECAST (ANDROID-INSPIRED)
        // ============================================================
        Rectangle {
            visible: root.activeStyle === "clock"
            anchors.fill: parent
            anchors.margins: 4
            radius: 20
            clip: true
            color: Qt.rgba(root.bgColor.r, root.bgColor.g, root.bgColor.b, root.bgAlpha)
            border.width: root.bgAlpha > 0.06 ? 1 : 0
            border.color: Qt.rgba(root.accentColor.r, root.accentColor.g, root.accentColor.b, Math.min(0.32, root.bgAlpha * 0.45))

            ColumnLayout {
                anchors.fill: parent
                anchors.margins: root.ts > 1.05 ? 12 : 16
                spacing: root.ts > 1.05 ? 5 : 8

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 8
                    ColumnLayout {
                        Layout.fillWidth: true
                        Layout.minimumWidth: 0
                        spacing: 2
                        Text {
                            visible: root.showClock
                            text: root.clockText
                            color: root.fgColor
                            style: root.textShadowStyle
                            styleColor: root.textShadowColor
                            font.pixelSize: Math.round(30 * root.ts)
                            font.weight: Font.Light
                        }
                        Text {
                            text: (root.showClock ? root.dateText + " • " : "") + root.weather.locationName
                            color: root.fgColor
                            style: root.textShadowStyle
                            styleColor: root.textShadowColor
                            font.pixelSize: Math.round(12 * root.ts)
                            font.bold: !root.showClock
                            wrapMode: Text.WordWrap
                            maximumLineCount: 2
                            elide: Text.ElideRight
                            Layout.fillWidth: true
                            Layout.minimumWidth: 0
                        }
                    }

                    ColumnLayout {
                        spacing: 1
                        RowLayout {
                            Layout.alignment: Qt.AlignRight
                            spacing: 6
                            Kirigami.Icon {
                                source: root.iconForCondition(root.weather.conditionKey, root.weather.isDay)
                                Layout.preferredWidth: 30
                                Layout.preferredHeight: 30
                            }
                            Text {
                                text: root.weather.temp
                                color: root.fgColor
                                style: root.textShadowStyle
                                styleColor: root.textShadowColor
                                font.pixelSize: Math.round(32 * root.ts)
                                font.bold: true
                            }
                        }
                        Text {
                            text: root.weather.conditionLabel + "  •  Feels " + root.weather.feelsLike
                            color: root.accentColor
                            style: root.textShadowStyle
                            styleColor: root.textShadowColor
                            font.pixelSize: Math.round(10 * root.ts)
                            Layout.alignment: Qt.AlignRight
                        }
                    }
                }

                RowLayout {
                    visible: root.showExtra
                    Layout.fillWidth: true
                    Text {
                        text: "↑ " + root.weather.sunrise + "   ↓ " + root.weather.sunset
                        color: root.isLightBg ? "#B45309" : "#FDE047"
                        style: root.textShadowStyle
                        styleColor: root.textShadowColor
                        font.pixelSize: Math.round(10 * root.ts)
                    }
                    Item { Layout.fillWidth: true }
                    Text {
                        text: "☂ " + root.weather.precipChance + "%   •   " + root.weather.wind
                        color: root.accentColor
                        style: root.textShadowStyle
                        styleColor: root.textShadowColor
                        font.pixelSize: Math.round(10 * root.ts)
                    }
                }

                Rectangle {
                    Layout.fillWidth: true
                    height: 1
                    color: root.isLightBg ? Qt.rgba(0, 0, 0, 0.12) : Qt.rgba(1, 1, 1, 0.16)
                }

                RowLayout {
                    Layout.fillWidth: true
                    Layout.fillHeight: true
                    spacing: 4

                    Repeater {
                        model: root.weather.daily
                        delegate: Item {
                            Layout.fillWidth: true
                            Layout.fillHeight: true
                            Layout.preferredWidth: 1

                            ColumnLayout {
                                anchors.fill: parent
                                spacing: 1
                                Text {
                                    text: modelData.day.toUpperCase()
                                    color: index === 0 ? root.accentColor : root.subFgColor
                                    style: root.textShadowStyle
                                    styleColor: root.textShadowColor
                                    font.pixelSize: Math.round(10 * root.ts)
                                    fontSizeMode: Text.Fit
                                    minimumPixelSize: 8
                                    font.bold: index === 0
                                    horizontalAlignment: Text.AlignHCenter
                                    Layout.fillWidth: true
                                }
                                Kirigami.Icon {
                                    source: root.iconForCondition(modelData.conditionKey, true)
                                    Layout.preferredWidth: 20
                                    Layout.preferredHeight: 20
                                    Layout.alignment: Qt.AlignHCenter
                                }
                                Text {
                                    text: modelData.high
                                    color: "#FF8A65"
                                    style: root.textShadowStyle
                                    styleColor: root.textShadowColor
                                    font.pixelSize: Math.round(11 * root.ts)
                                    fontSizeMode: Text.Fit
                                    minimumPixelSize: 9
                                    font.bold: true
                                    horizontalAlignment: Text.AlignHCenter
                                    Layout.fillWidth: true
                                }
                                Text {
                                    text: modelData.low
                                    color: "#64B5F6"
                                    style: root.textShadowStyle
                                    styleColor: root.textShadowColor
                                    font.pixelSize: Math.round(10 * root.ts)
                                    fontSizeMode: Text.Fit
                                    minimumPixelSize: 8
                                    horizontalAlignment: Text.AlignHCenter
                                    Layout.fillWidth: true
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // STYLE 4: MINIMAL CORNER PILL
        // ============================================================
        Rectangle {
            visible: root.activeStyle === "pill"
            anchors.centerIn: parent
            width: parent.width - 8
            height: Math.min(parent.height - 8, Math.round(76 * root.ts))
            radius: height / 2
            border.width: root.bgAlpha > 0.05 ? 1 : 0
            border.color: Qt.rgba(root.accentColor.r, root.accentColor.g, root.accentColor.b, 0.34)
            color: Qt.rgba(root.bgColor.r, root.bgColor.g, root.bgColor.b, root.bgAlpha)

            RowLayout {
                anchors.fill: parent
                anchors.leftMargin: 16
                anchors.rightMargin: 18
                spacing: 10

                Kirigami.Icon {
                    source: root.iconForCondition(root.weather.conditionKey, root.weather.isDay)
                    Layout.preferredWidth: 32
                    Layout.preferredHeight: 32
                }
                ColumnLayout {
                    Layout.fillWidth: true
                    spacing: 1
                    Text {
                        text: root.weather.locationName + (root.showClock ? "  •  " + root.clockText : "")
                        color: root.fgColor
                        style: root.textShadowStyle
                        styleColor: root.textShadowColor
                        font.pixelSize: Math.round(13 * root.ts)
                        font.bold: true
                        elide: Text.ElideRight
                        Layout.fillWidth: true
                    }
                    Text {
                        text: "Feels " + root.weather.feelsLike + "  •  ☂ " + root.weather.precipChance + "%"
                        color: root.accentColor
                        style: root.textShadowStyle
                        styleColor: root.textShadowColor
                        font.pixelSize: Math.round(10 * root.ts)
                        elide: Text.ElideRight
                        Layout.fillWidth: true
                    }
                }
                ColumnLayout {
                    spacing: 0
                    Text {
                        text: root.weather.temp
                        color: root.fgColor
                        style: root.textShadowStyle
                        styleColor: root.textShadowColor
                        font.pixelSize: Math.round(25 * root.ts)
                        font.bold: true
                        Layout.alignment: Qt.AlignRight
                    }
                    Text {
                        text: "↑" + root.weather.high + " ↓" + root.weather.low
                        color: root.subFgColor
                        style: root.textShadowStyle
                        styleColor: root.textShadowColor
                        font.pixelSize: Math.round(9 * root.ts)
                        Layout.alignment: Qt.AlignRight
                    }
                }
            }
        }

        // ============================================================
        // STYLE 5: HOURLY SPARKLINE & AQI CARD
        // ============================================================
        Rectangle {
            visible: root.activeStyle === "sparkline"
            anchors.fill: parent
            anchors.margins: 4
            radius: 20
            border.width: root.bgAlpha > 0.05 ? 1 : 0
            border.color: Qt.rgba(root.accentColor.r, root.accentColor.g, root.accentColor.b, 0.30)
            color: Qt.rgba(root.bgColor.r, root.bgColor.g, root.bgColor.b, root.bgAlpha)

            ColumnLayout {
                anchors.fill: parent
                anchors.margins: 15
                spacing: 8

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 10
                    Text {
                        text: root.weather.temp
                        color: "#FFFFFF"
                        font.pixelSize: Math.round(32 * root.ts)
                        font.bold: true
                    }
                    ColumnLayout {
                        Layout.fillWidth: true
                        spacing: 1
                        Text {
                            text: root.weather.locationName + "  •  " + root.weather.conditionLabel
                            color: "#FFFFFF"
                            font.pixelSize: Math.round(12 * root.ts)
                            font.bold: true
                            elide: Text.ElideRight
                            Layout.fillWidth: true
                        }
                        Text {
                            text: (root.showClock ? root.clockText + "  •  " : "") + "Next 12h trend  •  ☂ " + root.weather.precipChance + "%"
                            color: Qt.rgba(1, 1, 1, 0.70)
                            font.pixelSize: Math.round(10 * root.ts)
                            elide: Text.ElideRight
                            Layout.fillWidth: true
                        }
                    }
                    Rectangle {
                        visible: root.showExtra
                        radius: 12
                        color: Qt.rgba(0.41, 0.94, 0.68, 0.18)
                        border.width: 1
                        border.color: Qt.rgba(0.41, 0.94, 0.68, 0.38)
                        implicitWidth: aqiText.implicitWidth + 14
                        implicitHeight: aqiText.implicitHeight + 8
                        Text {
                            id: aqiText
                            anchors.centerIn: parent
                            text: "AQI " + root.weather.aqi + " • " + root.weather.aqiLabel
                            color: "#69F0AE"
                            font.pixelSize: Math.round(10 * root.ts)
                            font.bold: true
                        }
                    }
                }

                Canvas {
                    id: sparkCanvas
                    Layout.fillWidth: true
                    Layout.fillHeight: true
                    Connections {
                        target: root
                        function onWeatherChanged() { sparkCanvas.requestPaint() }
                    }
                    onPaint: {
                        var ctx = getContext("2d")
                        var w = width
                        var h = height
                        ctx.clearRect(0, 0, w, h)
                        var pts = root.weather.hourly
                        if (!pts || pts.length < 2) return

                        var minT = 999, maxT = -999
                        for (var i = 0; i < pts.length; i++) {
                            if (pts[i].temp < minT) minT = pts[i].temp
                            if (pts[i].temp > maxT) maxT = pts[i].temp
                        }
                        var span = Math.max(2, maxT - minT)
                        var padX = 12
                        var padTop = 12
                        var padBot = 14
                        var usableW = w - padX * 2
                        var usableH = h - padTop - padBot

                        var coords = []
                        for (var j = 0; j < pts.length; j++) {
                            var px = padX + (j / (pts.length - 1)) * usableW
                            var py = padTop + (1 - (pts[j].temp - minT) / span) * usableH
                            coords.push({ x: px, y: py })
                        }

                        var grad = ctx.createLinearGradient(0, padTop, 0, h - padBot)
                        grad.addColorStop(0, Qt.rgba(root.accentColor.r, root.accentColor.g, root.accentColor.b, 0.34))
                        grad.addColorStop(1, Qt.rgba(root.accentColor.r, root.accentColor.g, root.accentColor.b, 0.0))

                        ctx.beginPath()
                        ctx.moveTo(coords[0].x, coords[0].y)
                        for (var k = 1; k < coords.length; k++) {
                            var midX = (coords[k - 1].x + coords[k].x) / 2
                            var midY = (coords[k - 1].y + coords[k].y) / 2
                            ctx.quadraticCurveTo(coords[k - 1].x, coords[k - 1].y, midX, midY)
                        }
                        var last = coords[coords.length - 1]
                        ctx.lineTo(last.x, last.y)
                        ctx.lineTo(last.x, h - padBot)
                        ctx.lineTo(coords[0].x, h - padBot)
                        ctx.closePath()
                        ctx.fillStyle = grad
                        ctx.fill()

                        ctx.beginPath()
                        ctx.moveTo(coords[0].x, coords[0].y)
                        for (var m = 1; m < coords.length; m++) {
                            var mx = (coords[m - 1].x + coords[m].x) / 2
                            var my = (coords[m - 1].y + coords[m].y) / 2
                            ctx.quadraticCurveTo(coords[m - 1].x, coords[m - 1].y, mx, my)
                        }
                        ctx.lineTo(last.x, last.y)
                        ctx.strokeStyle = root.accentColor
                        ctx.lineWidth = 2.4
                        ctx.stroke()

                        for (var d = 0; d < coords.length; d += 3) {
                            ctx.fillStyle = d === 0 ? "#FFFFFF" : root.accentColor
                            ctx.beginPath()
                            ctx.arc(coords[d].x, coords[d].y, d === 0 ? 3.5 : 2.8, 0, Math.PI * 2)
                            ctx.fill()
                        }
                    }
                }

                RowLayout {
                    Layout.fillWidth: true
                    Repeater {
                        model: {
                            var pts = root.weather.hourly
                            if (!pts || pts.length === 0) return []
                            var out = []
                            var step = Math.max(1, Math.floor((pts.length - 1) / 4))
                            for (var i = 0; i < pts.length; i += step) {
                                out.push(pts[i])
                                if (out.length === 5) break
                            }
                            return out
                        }
                        delegate: Text {
                            Layout.fillWidth: true
                            horizontalAlignment: index === 0 ? Text.AlignLeft : (index === 4 ? Text.AlignRight : Text.AlignHCenter)
                            text: modelData.label + " " + modelData.temp + "°"
                            color: index === 0 ? "#FFFFFF" : Qt.rgba(1, 1, 1, 0.68)
                            font.pixelSize: Math.round(10 * root.ts)
                        }
                    }
                }
            }
        }
    }
}
        """.trimIndent() + "\n"
    }
}
