package com.horizon.weather.data

import com.horizon.weather.model.WeatherCondition
import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.Struct
import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.Position
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.messages.DBusSignal
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Arc2D
import java.awt.geom.Area
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure-JVM KDE StatusNotifierItem tray icon over session D-Bus with ItemIsMenu = false.
 *
 * Unlike libayatana/composenativetray (which hardcode ItemIsMenu = true and force a menu on left-click),
 * this delivers:
 *  - Left-click   -> Activate(x, y)          (opens the Horizon Quick Forecast popup directly)
 *  - Right-click  -> ContextMenu(x, y)       (opens the Horizon quick context menu)
 *  - Middle-click -> SecondaryActivate(x, y) (refreshes weather)
 */
class LinuxSniTray(
    private val onLeftClick: (x: Int, y: Int) -> Unit,
    private val onRightClick: (x: Int, y: Int) -> Unit,
    private val onMiddleClick: (x: Int, y: Int) -> Unit = { _, _ -> },
) {
    private var connection: DBusConnection? = null
    private var item: SniItemImpl? = null

    @Volatile
    private var tooltipTitle: String = "Horizon Weather"

    @Volatile
    private var tooltipBody: String = ""

    @Volatile
    private var currentPixmaps: List<IconPixmapStruct> = renderIconSet(null, true, "white")

    @Volatile
    private var lastIconKey: String = "STATIC_white"

    fun start(): Boolean {
        return runCatching {
            val conn = DBusConnectionBuilder.forSessionBus().build()
            val pid = ProcessHandle.current().pid()
            val busName = "org.kde.StatusNotifierItem-$pid-1"
            conn.requestBusName(busName)

            val sni = SniItemImpl(
                getPixmaps = { currentPixmaps },
                getTooltipTitle = { tooltipTitle },
                getTooltipBody = { tooltipBody },
                onActivate = onLeftClick,
                onContextMenu = onRightClick,
                onSecondaryActivate = onMiddleClick,
            )

            conn.exportObject("/StatusNotifierItem", sni)

            val watcher = conn.getRemoteObject(
                "org.kde.StatusNotifierWatcher",
                "/StatusNotifierWatcher",
                StatusNotifierWatcher::class.java,
            )
            watcher.RegisterStatusNotifierItem(busName)

            connection = conn
            item = sni
            LinuxSystemDiagnostics.isTrayRegistered = true
            true
        }.onFailure { err ->
            LinuxSystemDiagnostics.isTrayRegistered = false
            System.err.println("[LinuxSniTray] Failed to register StatusNotifierItem: ${err.message}")
        }.getOrDefault(false)
    }

    fun updateTooltip(title: String, body: String) {
        if (title == tooltipTitle && body == tooltipBody) return
        tooltipTitle = title
        tooltipBody = body
        runCatching {
            connection?.sendMessage(StatusNotifierItem.NewToolTip("/StatusNotifierItem"))
        }
    }

    fun updateWeatherIcon(
        condition: WeatherCondition,
        isDay: Boolean,
        dynamicEnabled: Boolean,
        iconStyle: String = "white",
    ) {
        val style = iconStyle.lowercase().takeIf { it in setOf("white", "black", "color") } ?: "white"
        val key = if (!dynamicEnabled) "STATIC_$style" else "${condition.name}_${if (isDay) "D" else "N"}_$style"
        if (key == lastIconKey) return
        lastIconKey = key
        currentPixmaps = renderIconSet(if (dynamicEnabled) condition else null, isDay, style)
        runCatching {
            connection?.sendMessage(StatusNotifierItem.NewIcon("/StatusNotifierItem"))
        }
    }

    fun stop() {
        LinuxSystemDiagnostics.isTrayRegistered = false
        runCatching {
            connection?.unExportObject("/StatusNotifierItem")
            connection?.close()
        }
        connection = null
        item = null
    }
}

data class IconPixmapStruct(
    @field:Position(0) val width: Int,
    @field:Position(1) val height: Int,
    @field:Position(2) val argbBytes: ByteArray,
) : Struct()

data class ToolTipStruct(
    @field:Position(0) val iconName: String,
    @field:Position(1) val iconPixmap: List<IconPixmapStruct>,
    @field:Position(2) val title: String,
    @field:Position(3) val description: String,
) : Struct()

@DBusInterfaceName("org.kde.StatusNotifierWatcher")
interface StatusNotifierWatcher : DBusInterface {
    fun RegisterStatusNotifierItem(service: String)
}

@DBusInterfaceName("org.kde.StatusNotifierItem")
interface StatusNotifierItem : DBusInterface {
    fun ContextMenu(x: Int, y: Int)
    fun Activate(x: Int, y: Int)
    fun SecondaryActivate(x: Int, y: Int)
    fun Scroll(delta: Int, orientation: String)

    class NewToolTip(path: String) : DBusSignal(path)
    class NewIcon(path: String) : DBusSignal(path)
    class NewTitle(path: String) : DBusSignal(path)
}

private class SniItemImpl(
    private val getPixmaps: () -> List<IconPixmapStruct>,
    private val getTooltipTitle: () -> String,
    private val getTooltipBody: () -> String,
    private val onActivate: (Int, Int) -> Unit,
    private val onContextMenu: (Int, Int) -> Unit,
    private val onSecondaryActivate: (Int, Int) -> Unit,
) : StatusNotifierItem, Properties {

    private val emptyPixmaps = emptyList<IconPixmapStruct>()

    override fun getObjectPath(): String = "/StatusNotifierItem"

    override fun ContextMenu(x: Int, y: Int) {
        onContextMenu(x, y)
    }

    override fun Activate(x: Int, y: Int) {
        onActivate(x, y)
    }

    override fun SecondaryActivate(x: Int, y: Int) {
        onSecondaryActivate(x, y)
    }

    override fun Scroll(delta: Int, orientation: String) = Unit

    @Suppress("UNCHECKED_CAST")
    override fun <A : Any?> Get(interfaceName: String?, propertyName: String?): A {
        val props = buildProperties()
        val v = props[propertyName] ?: return "" as A
        return v.value as A
    }

    override fun <A : Any?> Set(interfaceName: String?, propertyName: String?, value: A) = Unit

    override fun GetAll(interfaceName: String?): MutableMap<String, Variant<*>> {
        return buildProperties()
    }

    private fun buildProperties(): MutableMap<String, Variant<*>> {
        val tooltip = ToolTipStruct(
            iconName = "",
            iconPixmap = emptyPixmaps,
            title = getTooltipTitle(),
            description = getTooltipBody(),
        )
        return linkedMapOf(
            "Category" to Variant("ApplicationStatus"),
            "Id" to Variant("horizon-weather"),
            "Title" to Variant("Horizon Weather"),
            "Status" to Variant("Active"),
            "WindowId" to Variant(UInt32(0)),
            "ItemIsMenu" to Variant(false),
            "IconName" to Variant(""),
            "IconPixmap" to Variant(getPixmaps(), "a(iiay)"),
            "OverlayIconName" to Variant(""),
            "OverlayIconPixmap" to Variant(emptyPixmaps, "a(iiay)"),
            "AttentionIconName" to Variant(""),
            "AttentionIconPixmap" to Variant(emptyPixmaps, "a(iiay)"),
            "AttentionMovieName" to Variant(""),
            "ToolTip" to Variant(tooltip, "(sa(iiay)ss)"),
            "Menu" to Variant(DBusPath("/NO_DBUSMENU")),
        )
    }
}

private fun renderIconSet(
    condition: WeatherCondition?,
    isDay: Boolean,
    iconStyle: String = "white",
): List<IconPixmapStruct> = listOf(
    renderMonochromeWeatherPixmap(24, condition, isDay, iconStyle),
    renderMonochromeWeatherPixmap(32, condition, isDay, iconStyle),
    renderMonochromeWeatherPixmap(48, condition, isDay, iconStyle),
)

private fun buildCloudPath(s: Float, yShift: Float = 0f, scale: Float = 1f): Path2D.Float {
    fun x(v: Float) = (12f + (v - 12f) * scale) * s
    fun y(v: Float) = (v * scale + yShift) * s
    return Path2D.Float().apply {
        moveTo(x(6.5f), y(19.2f))
        lineTo(x(16.6f), y(19.2f))
        curveTo(x(19.1f), y(19.2f), x(20.6f), y(17.5f), x(20.6f), y(15.5f))
        curveTo(x(20.6f), y(13.7f), x(19.2f), y(12.2f), x(17.3f), y(12.1f))
        curveTo(x(16.8f), y(9.3f), x(14.3f), y(7.7f), x(11.4f), y(8.1f))
        curveTo(x(8.9f), y(8.4f), x(7.1f), y(10.3f), x(6.8f), y(12.5f))
        curveTo(x(4.7f), y(12.8f), x(3.3f), y(14.3f), x(3.3f), y(16.0f))
        curveTo(x(3.3f), y(17.8f), x(4.6f), y(19.2f), x(6.5f), y(19.2f))
        closePath()
    }
}

private fun drawCrescentMoon(g: Graphics2D, cx: Float, cy: Float, r: Float) {
    val outer = Area(Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f))
    val cutout = Area(Ellipse2D.Float(cx - r * 0.35f, cy - r * 1.15f, r * 1.85f, r * 1.85f))
    outer.subtract(cutout)
    g.fill(outer)
}

/**
 * Renders crisp monochrome white line-art weather icons as ARGB32 network-byte-order bytes
 * for KDE Plasma / Waybar / Noctalia StatusNotifierItem IconPixmap.
 */
private fun renderMonochromeWeatherPixmap(
    size: Int,
    condition: WeatherCondition? = null,
    isDay: Boolean = true,
    iconStyle: String = "white",
): IconPixmapStruct {
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)

    val s = size / 24f
    val isColor = iconStyle == "color"
    val monoColor = if (iconStyle == "black") Color(0x16, 0x1D, 0x26, 0xFF) else Color(0xF0, 0xF4, 0xF8, 0xFF)

    val sunColor = if (isColor) Color(0xFF, 0xD5, 0x4F, 0xFF) else monoColor
    val moonColor = if (isColor) Color(0xFF, 0xF1, 0xB8, 0xFF) else monoColor
    val cloudColor = if (isColor) Color(0xE2, 0xEE, 0xFA, 0xFF) else monoColor
    val cloudFillColor = Color(0xCF, 0xE2, 0xF5, 0xE6)
    val backCloudColor = if (isColor) Color(0x90, 0xAE, 0xCC, 0xFF) else monoColor
    val rainColor = if (isColor) Color(0x4F, 0xC3, 0xF7, 0xFF) else monoColor
    val boltColor = if (isColor) Color(0xFF, 0xD7, 0x40, 0xFF) else monoColor
    val snowColor = if (isColor) Color(0xB3, 0xE5, 0xFC, 0xFF) else monoColor
    val fogColor = if (isColor) Color(0xB0, 0xC4, 0xD8, 0xFF) else monoColor

    val cloudStroke = BasicStroke(2.05f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    val detailStroke = BasicStroke(1.80f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)

    fun drawStyledCloud(yShift: Float = 0f, scale: Float = 1f, stroke: BasicStroke = cloudStroke) {
        val path = buildCloudPath(s, yShift = yShift, scale = scale)
        if (isColor) {
            g.color = cloudFillColor
            g.fill(path)
        }
        g.color = cloudColor
        g.stroke = stroke
        g.draw(path)
    }

    when {
        condition == null || (condition == WeatherCondition.PARTLY_CLOUDY && isDay) -> {
            // Classic sun peeking behind cloud
            g.color = sunColor
            g.stroke = BasicStroke(1.85f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            g.draw(Line2D.Float(16f * s, 2.2f * s, 16f * s, 3.8f * s))
            g.draw(Line2D.Float(20.1f * s, 3.9f * s, 19.0f * s, 5.0f * s))
            g.draw(Line2D.Float(21.8f * s, 8.0f * s, 20.2f * s, 8.0f * s))
            g.draw(Line2D.Float(11.9f * s, 3.9f * s, 13.0f * s, 5.0f * s))
            if (isColor) {
                g.fill(Ellipse2D.Float(13.3f * s, 5.3f * s, 5.4f * s, 5.4f * s))
            } else {
                g.draw(Arc2D.Float(13.3f * s, 5.3f * s, 5.4f * s, 5.4f * s, -35f, 205f, Arc2D.OPEN))
            }
            drawStyledCloud(stroke = BasicStroke(2.15f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND))
        }
        condition == WeatherCondition.SUNNY || condition == WeatherCondition.GOLDEN_HOUR -> {
            // Crisp sun circle + 8 radial rays
            g.color = if (isColor && condition == WeatherCondition.GOLDEN_HOUR) Color(0xFF, 0xA7, 0x26, 0xFF) else sunColor
            if (isColor) {
                g.fill(Ellipse2D.Float(7.4f * s, 7.4f * s, 9.2f * s, 9.2f * s))
            } else {
                g.stroke = cloudStroke
                g.draw(Ellipse2D.Float(7.5f * s, 7.5f * s, 9.0f * s, 9.0f * s))
            }
            g.stroke = detailStroke
            for (i in 0 until 8) {
                val ang = i * (PI / 4.0)
                val x1 = (12.0 + cos(ang) * 7.2).toFloat() * s
                val y1 = (12.0 + sin(ang) * 7.2).toFloat() * s
                val x2 = (12.0 + cos(ang) * 9.8).toFloat() * s
                val y2 = (12.0 + sin(ang) * 9.8).toFloat() * s
                g.draw(Line2D.Float(x1, y1, x2, y2))
            }
        }
        condition == WeatherCondition.CLEAR_NIGHT -> {
            // Clean crescent moon + 2 crisp stars
            g.color = moonColor
            drawCrescentMoon(g, 11.4f * s, 12.2f * s, 6.8f * s)
            g.color = if (isColor) Color(0xFF, 0xE0, 0x82, 0xFF) else monoColor
            g.fill(Ellipse2D.Float(17.2f * s, 5.0f * s, 2.2f * s, 2.2f * s))
            g.fill(Ellipse2D.Float(19.2f * s, 9.4f * s, 1.7f * s, 1.7f * s))
        }
        condition == WeatherCondition.PARTLY_CLOUDY && !isDay -> {
            // Crescent moon peeking behind cloud
            g.color = moonColor
            drawCrescentMoon(g, 16.8f * s, 7.0f * s, 3.8f * s)
            drawStyledCloud(yShift = 0.6f)
        }
        condition == WeatherCondition.MOSTLY_CLOUDY || condition == WeatherCondition.OVERCAST -> {
            // Layered clouds (subtle back cloud arc + bold main cloud)
            g.color = backCloudColor
            g.stroke = detailStroke
            g.draw(Arc2D.Float(11.6f * s, 5.2f * s, 8.2f * s, 7.2f * s, -20f, 165f, Arc2D.OPEN))
            drawStyledCloud(yShift = 0.4f)
        }
        condition == WeatherCondition.FOGGY -> {
            // Raised cloud + crisp horizontal mist bars
            drawStyledCloud(yShift = -3.8f, scale = 0.92f)
            g.color = fogColor
            g.stroke = detailStroke
            g.draw(Line2D.Float(4.5f * s, 17.2f * s, 19.5f * s, 17.2f * s))
            g.draw(Line2D.Float(6.5f * s, 20.4f * s, 17.5f * s, 20.4f * s))
        }
        condition == WeatherCondition.DRIZZLE || condition == WeatherCondition.LIGHT_RAIN -> {
            // Raised cloud + 2 light rain droplets
            drawStyledCloud(yShift = -3.8f, scale = 0.92f)
            g.color = rainColor
            g.stroke = detailStroke
            g.draw(Line2D.Float(9.2f * s, 17.2f * s, 8.2f * s, 20.2f * s))
            g.draw(Line2D.Float(14.8f * s, 17.2f * s, 13.8f * s, 20.2f * s))
        }
        condition == WeatherCondition.RAINY -> {
            // Raised cloud + 3 bold rain streaks
            drawStyledCloud(yShift = -4.2f, scale = 0.92f)
            g.color = rainColor
            g.stroke = detailStroke
            g.draw(Line2D.Float(7.8f * s, 16.8f * s, 6.4f * s, 21.0f * s))
            g.draw(Line2D.Float(12.2f * s, 16.8f * s, 10.8f * s, 21.0f * s))
            g.draw(Line2D.Float(16.6f * s, 16.8f * s, 15.2f * s, 21.0f * s))
        }
        condition == WeatherCondition.SLEET -> {
            // Raised cloud + rain streaks + sleet ice pellet
            drawStyledCloud(yShift = -4.2f, scale = 0.92f)
            g.color = rainColor
            g.stroke = detailStroke
            g.draw(Line2D.Float(8.2f * s, 16.8f * s, 7.0f * s, 20.6f * s))
            g.draw(Line2D.Float(16.2f * s, 16.8f * s, 15.0f * s, 20.6f * s))
            g.color = snowColor
            g.fill(Ellipse2D.Float(10.8f * s, 18.2f * s, 2.6f * s, 2.6f * s))
        }
        condition == WeatherCondition.HAIL -> {
            // Raised cloud + 3 crisp hailstones
            drawStyledCloud(yShift = -4.2f, scale = 0.92f)
            g.color = snowColor
            g.fill(Ellipse2D.Float(6.6f * s, 17.6f * s, 2.7f * s, 2.7f * s))
            g.fill(Ellipse2D.Float(10.8f * s, 19.0f * s, 2.7f * s, 2.7f * s))
            g.fill(Ellipse2D.Float(15.0f * s, 17.6f * s, 2.7f * s, 2.7f * s))
        }
        condition == WeatherCondition.THUNDERSTORM -> {
            // Raised cloud + sharp lightning bolt
            drawStyledCloud(yShift = -4.2f, scale = 0.92f)
            g.color = boltColor
            val bolt = Path2D.Float().apply {
                moveTo(13.2f * s, 14.4f * s)
                lineTo(10.0f * s, 18.2f * s)
                lineTo(12.6f * s, 18.2f * s)
                lineTo(10.8f * s, 22.0f * s)
                lineTo(14.8f * s, 17.2f * s)
                lineTo(12.2f * s, 17.2f * s)
                closePath()
            }
            g.fill(bolt)
        }
        condition == WeatherCondition.SNOWY || condition == WeatherCondition.HEAVY_SNOW -> {
            // Raised cloud + crisp snowflakes
            drawStyledCloud(yShift = -4.2f, scale = 0.92f)
            val flakes = if (condition == WeatherCondition.HEAVY_SNOW) {
                listOf(6.8f to 17.8f, 11.8f to 19.6f, 16.8f to 17.8f, 9.4f to 21.4f, 14.6f to 21.4f)
            } else {
                listOf(7.8f to 18.2f, 12.0f to 20.2f, 16.2f to 18.2f)
            }
            g.color = snowColor
            g.stroke = BasicStroke(1.35f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            flakes.forEach { (fx, fy) ->
                val cx = fx * s
                val cy = fy * s
                val arm = 1.45f * s
                g.draw(Line2D.Float(cx - arm, cy, cx + arm, cy))
                g.draw(Line2D.Float(cx, cy - arm, cx, cy + arm))
            }
        }
        else -> {
            drawStyledCloud()
        }
    }
    g.dispose()

    // Convert BufferedImage ARGB ints to big-endian network-byte-order bytes (A, R, G, B)
    val pixels = IntArray(size * size)
    img.getRGB(0, 0, size, size, pixels, 0, size)
    val bytes = ByteArray(pixels.size * 4)
    for (i in pixels.indices) {
        val argb = pixels[i]
        val o = i * 4
        bytes[o] = ((argb ushr 24) and 0xFF).toByte()
        bytes[o + 1] = ((argb ushr 16) and 0xFF).toByte()
        bytes[o + 2] = ((argb ushr 8) and 0xFF).toByte()
        bytes[o + 3] = (argb and 0xFF).toByte()
    }
    return IconPixmapStruct(size, size, bytes)
}
