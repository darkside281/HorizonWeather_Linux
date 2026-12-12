package com.horizon.weather.data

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
import java.awt.RenderingHints
import java.awt.geom.Arc2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.image.BufferedImage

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

    fun start(): Boolean {
        return runCatching {
            val conn = DBusConnectionBuilder.forSessionBus().build()
            val pid = ProcessHandle.current().pid()
            val busName = "org.kde.StatusNotifierItem-$pid-1"
            conn.requestBusName(busName)

            val pixmaps = listOf(
                renderMonochromeWeatherPixmap(24),
                renderMonochromeWeatherPixmap(32),
                renderMonochromeWeatherPixmap(48),
            )

            val sni = SniItemImpl(
                pixmaps = pixmaps,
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
    private val pixmaps: List<IconPixmapStruct>,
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
            "IconPixmap" to Variant(pixmaps, "a(iiay)"),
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

/**
 * Renders the crisp monochrome white sun-and-cloud icon as ARGB32 network-byte-order bytes
 * for KDE Plasma's StatusNotifierItem IconPixmap.
 */
private fun renderMonochromeWeatherPixmap(size: Int): IconPixmapStruct {
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)

    val s = size / 24f
    val fg = Color(0xF0, 0xF4, 0xF8, 0xFF)
    g.color = fg

    // Sun rays (top-right)
    g.stroke = BasicStroke(1.85f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.draw(Line2D.Float(16f * s, 2.2f * s, 16f * s, 3.8f * s))
    g.draw(Line2D.Float(20.1f * s, 3.9f * s, 19.0f * s, 5.0f * s))
    g.draw(Line2D.Float(21.8f * s, 8.0f * s, 20.2f * s, 8.0f * s))
    g.draw(Line2D.Float(11.9f * s, 3.9f * s, 13.0f * s, 5.0f * s))

    // Sun arc peeking out behind cloud
    g.draw(Arc2D.Float(13.3f * s, 5.3f * s, 5.4f * s, 5.4f * s, -35f, 205f, Arc2D.OPEN))

    // Clean bold cloud outline
    val cloud = Path2D.Float().apply {
        moveTo(6.5f * s, 19.2f * s)
        lineTo(16.6f * s, 19.2f * s)
        curveTo(19.1f * s, 19.2f * s, 20.6f * s, 17.5f * s, 20.6f * s, 15.5f * s)
        curveTo(20.6f * s, 13.7f * s, 19.2f * s, 12.2f * s, 17.3f * s, 12.1f * s)
        curveTo(16.8f * s, 9.3f * s, 14.3f * s, 7.7f * s, 11.4f * s, 8.1f * s)
        curveTo(8.9f * s, 8.4f * s, 7.1f * s, 10.3f * s, 6.8f * s, 12.5f * s)
        curveTo(4.7f * s, 12.8f * s, 3.3f * s, 14.3f * s, 3.3f * s, 16.0f * s)
        curveTo(3.3f * s, 17.8f * s, 4.6f * s, 19.2f * s, 6.5f * s, 19.2f * s)
        closePath()
    }
    g.stroke = BasicStroke(2.15f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.draw(cloud)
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
