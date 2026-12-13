package com.horizon.weather

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.horizon.weather.data.DesktopPlatform
import com.horizon.weather.data.DesktopWidgetConfig
import com.horizon.weather.data.KdePlasmoidManager
import com.horizon.weather.data.LinuxSniTray
import com.horizon.weather.data.SingleInstanceGuard
import com.horizon.weather.model.formatTemp
import com.horizon.weather.ui.theme.HorizonWeatherTheme
import com.horizon.weather.ui.weather.TrayContextMenuContent
import com.horizon.weather.ui.weather.TrayWeatherPopupContent
import com.horizon.weather.ui.weather.WeatherScreen
import com.horizon.weather.ui.weather.WeatherViewModel
import java.awt.BasicStroke
import java.awt.Color
import java.awt.GradientPaint
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import javax.swing.SwingUtilities

fun main(args: Array<String>) {
    val startHidden = args.any { it == "--hidden" || it == "--minimized" || it == "-h" }
    if (!SingleInstanceGuard.tryAcquireOrNotifyExisting(startHidden)) {
        return
    }

    application {
    val viewModel = remember { WeatherViewModel() }
    val state by viewModel.uiState.collectAsState()
    val appIcon = remember { BitmapPainter(createHorizonIconBitmap(128).toComposeImageBitmap()) }

    var isWindowVisible by remember { mutableStateOf(!startHidden) }
    var awtWindow by remember { mutableStateOf<ComposeWindow?>(null) }

    var isPopupVisible by remember { mutableStateOf(false) }
    var lastPopupOpenedMs by remember { mutableLongStateOf(0L) }

    var isContextMenuVisible by remember { mutableStateOf(false) }
    var lastMenuOpenedMs by remember { mutableLongStateOf(0L) }

    val windowState = rememberWindowState(
        size = DpSize(1040.dp, 780.dp),
        position = WindowPosition(Alignment.Center),
    )

    val popupWidth = 460
    val popupHeight = 456
    val menuWidth = 210
    val menuHeight = 132

    fun computeBottomRightPosition(w: Int, h: Int, clickX: Int = 0): WindowPosition {
        val bounds = runCatching {
            GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        }.getOrNull()
        return if (bounds != null) {
            val targetX = if (clickX > 0) {
                (clickX - w / 2).coerceIn(bounds.x + 8, (bounds.x + bounds.width - w - 12).coerceAtLeast(bounds.x))
            } else {
                (bounds.x + bounds.width - w - 12).coerceAtLeast(bounds.x)
            }
            val targetY = (bounds.y + bounds.height - h - 12).coerceAtLeast(bounds.y)
            WindowPosition(targetX.dp, targetY.dp)
        } else {
            WindowPosition(Alignment.BottomEnd)
        }
    }

    var popupPos by remember { mutableStateOf(computeBottomRightPosition(popupWidth, popupHeight)) }
    var menuPos by remember { mutableStateOf(computeBottomRightPosition(menuWidth, menuHeight)) }

    fun showMainWindow() {
        SwingUtilities.invokeLater {
            isPopupVisible = false
            isContextMenuVisible = false
            isWindowVisible = true
            windowState.isMinimized = false
            awtWindow?.let { win ->
                win.isVisible = true
                win.extendedState = win.extendedState and java.awt.Frame.ICONIFIED.inv()
                win.toFront()
                win.requestFocus()
            }
        }
    }

    fun toggleMainWindow() {
        isContextMenuVisible = false
        if (isWindowVisible && !windowState.isMinimized) {
            isWindowVisible = false
        } else {
            showMainWindow()
        }
    }

    fun toggleTrayPopup(clickX: Int, clickY: Int) {
        SwingUtilities.invokeLater {
            isContextMenuVisible = false
            if (isPopupVisible) {
                isPopupVisible = false
            } else {
                lastPopupOpenedMs = System.currentTimeMillis()
                popupPos = computeBottomRightPosition(popupWidth, popupHeight, clickX)
                isPopupVisible = true
            }
        }
    }

    fun toggleContextMenu(clickX: Int, clickY: Int) {
        SwingUtilities.invokeLater {
            isPopupVisible = false
            if (isContextMenuVisible) {
                isContextMenuVisible = false
            } else {
                lastMenuOpenedMs = System.currentTimeMillis()
                menuPos = computeBottomRightPosition(menuWidth, menuHeight, clickX)
                isContextMenuVisible = true
            }
        }
    }

    // Native KDE StatusNotifierItem tray (ItemIsMenu = false -> left-click opens Quick Forecast directly!)
    val sniTray = remember {
        LinuxSniTray(
            onLeftClick = { x, y -> toggleTrayPopup(x, y) },
            onRightClick = { x, y -> toggleContextMenu(x, y) },
            onMiddleClick = { _, _ -> viewModel.refreshLiveWeather() },
        )
    }

    DisposableEffect(Unit) {
        SingleInstanceGuard.setOnActivate { showMainWindow() }
        sniTray.start()
        if (DesktopPlatform.isKdeDesktop() || KdePlasmoidManager.isInstalled()) {
            KdePlasmoidManager.startLocalWidgetServer()
        }
        onDispose {
            KdePlasmoidManager.stopLocalWidgetServer()
            sniTray.stop()
            SingleInstanceGuard.release()
        }
    }

    val snap = state.snapshot
    val widgetConfig = remember(
        state.widgetStyle,
        state.widgetAccentHex,
        state.widgetBgHex,
        state.widgetBgAlpha,
        state.widgetShowClock,
        state.widgetUse24HourClock,
        state.widgetForecastDays,
        state.widgetTextScale,
        state.widgetShowExtraMetrics,
    ) {
        DesktopWidgetConfig(
            style = state.widgetStyle,
            accentHex = state.widgetAccentHex,
            bgHex = state.widgetBgHex,
            bgAlpha = state.widgetBgAlpha,
            showClock = state.widgetShowClock,
            use24HourClock = state.widgetUse24HourClock,
            forecastDays = state.widgetForecastDays,
            textScale = state.widgetTextScale,
            showExtraMetrics = state.widgetShowExtraMetrics,
        )
    }
    LaunchedEffect(snap, state.unit, state.windUnit, widgetConfig) {
        sniTray.updateTooltip(
            title = "Horizon Weather — ${snap.locationName}",
            body = "${snap.tempC.formatTemp(state.unit)}${state.unit.symbol} • ${snap.condition.label}",
        )
        KdePlasmoidManager.writeLiveState(snap, state.unit, state.windUnit, widgetConfig)
    }

    // Horizon Quick Forecast Popup (opaque undecorated window so Wayland/XWayland renders crisply, never black)
    if (isPopupVisible) {
        val popupWindowState = rememberWindowState(
            size = DpSize(popupWidth.dp, popupHeight.dp),
            position = popupPos,
        )
        Window(
            onCloseRequest = { isPopupVisible = false },
            state = popupWindowState,
            title = "Horizon Quick Forecast",
            icon = appIcon,
            undecorated = true,
            transparent = false,
            resizable = false,
            alwaysOnTop = true,
            onPreviewKeyEvent = { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    isPopupVisible = false
                    true
                } else {
                    false
                }
            },
        ) {
            DisposableEffect(window) {
                val focusListener = object : WindowFocusListener {
                    override fun windowGainedFocus(e: WindowEvent?) = Unit
                    override fun windowLostFocus(e: WindowEvent?) {
                        val elapsed = System.currentTimeMillis() - lastPopupOpenedMs
                        if (elapsed > 350L) {
                            isPopupVisible = false
                        }
                    }
                }
                window.addWindowFocusListener(focusListener)
                onDispose { window.removeWindowFocusListener(focusListener) }
            }

            LaunchedEffect(window) {
                window.toFront()
                window.requestFocus()
            }

            HorizonWeatherTheme(darkTheme = true) {
                TrayWeatherPopupContent(
                    state = state,
                    onOpenSettings = {
                        viewModel.openOptions()
                        showMainWindow()
                    },
                    onOpenFullApp = { showMainWindow() },
                    onRefresh = { viewModel.refreshLiveWeather() },
                    onSwipeLocation = { delta -> viewModel.selectAdjacentLocation(delta) },
                    onClose = { isPopupVisible = false },
                )
            }
        }
    }

    // Horizon Right-Click Context Menu
    if (isContextMenuVisible) {
        val menuWindowState = rememberWindowState(
            size = DpSize(menuWidth.dp, menuHeight.dp),
            position = menuPos,
        )
        Window(
            onCloseRequest = { isContextMenuVisible = false },
            state = menuWindowState,
            title = "Horizon Menu",
            icon = appIcon,
            undecorated = true,
            transparent = false,
            resizable = false,
            alwaysOnTop = true,
            onPreviewKeyEvent = { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    isContextMenuVisible = false
                    true
                } else {
                    false
                }
            },
        ) {
            DisposableEffect(window) {
                val focusListener = object : WindowFocusListener {
                    override fun windowGainedFocus(e: WindowEvent?) = Unit
                    override fun windowLostFocus(e: WindowEvent?) {
                        val elapsed = System.currentTimeMillis() - lastMenuOpenedMs
                        if (elapsed > 250L) {
                            isContextMenuVisible = false
                        }
                    }
                }
                window.addWindowFocusListener(focusListener)
                onDispose { window.removeWindowFocusListener(focusListener) }
            }

            LaunchedEffect(window) {
                window.toFront()
                window.requestFocus()
            }

            HorizonWeatherTheme(darkTheme = true) {
                TrayContextMenuContent(
                    isMainWindowVisible = isWindowVisible,
                    onToggleMainWindow = { toggleMainWindow() },
                    onRefresh = {
                        isContextMenuVisible = false
                        viewModel.refreshLiveWeather()
                    },
                    onQuit = {
                        isContextMenuVisible = false
                        sniTray.stop()
                        exitApplication()
                    },
                )
            }
        }
    }

    // Main Horizon Weather Window
    Window(
        onCloseRequest = {
            if (state.minimizeToTray) {
                isWindowVisible = false
            } else {
                sniTray.stop()
                exitApplication()
            }
        },
        visible = isWindowVisible,
        state = windowState,
        title = "Horizon Weather",
        icon = appIcon,
    ) {
        LaunchedEffect(window) {
            awtWindow = window
        }
        LaunchedEffect(isWindowVisible) {
            if (isWindowVisible) {
                window.toFront()
                window.requestFocus()
            }
        }

        HorizonWeatherTheme(darkTheme = true) {
            WeatherScreen(viewModel = viewModel)
        }
    }
    }
}

private fun createHorizonIconBitmap(size: Int): BufferedImage {
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    val s = size / 108f

    g.clip = RoundRectangle2D.Float(0f, 0f, size.toFloat(), size.toFloat(), 24f * s, 24f * s)

    // Twilight indigo-slate-teal sky
    g.paint = GradientPaint(0f, 0f, Color(0x1E, 0x1B, 0x4B), size.toFloat(), size.toFloat(), Color(0x04, 0x2F, 0x2E))
    g.fillRect(0, 0, size, size)

    // Sun glow & core
    g.color = Color(0xFD, 0xE0, 0x47, 90)
    g.fill(Ellipse2D.Float(59f * s, 16f * s, 30f * s, 30f * s))
    g.paint = GradientPaint(68f * s, 24f * s, Color(0xFE, 0xF0, 0x8A), 80f * s, 38f * s, Color(0xF5, 0x9E, 0x0B))
    g.fill(Ellipse2D.Float(66.5f * s, 23.5f * s, 15f * s, 15f * s))

    // Aurora ribbon
    val ribbon = Path2D.Float().apply {
        moveTo(14f * s, 66f * s)
        quadTo(38f * s, 24f * s, 58f * s, 46f * s)
        quadTo(76f * s, 62f * s, 94f * s, 35f * s)
    }
    g.paint = GradientPaint(14f * s, 66f * s, Color(0x2D, 0xD4, 0xBF), 94f * s, 35f * s, Color(0xE8, 0x79, 0xF9))
    g.stroke = BasicStroke(6.2f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.draw(ribbon)

    // Foreground hills
    val hills = Path2D.Float().apply {
        moveTo(0f, 84f * s)
        quadTo(28f * s, 68f * s, 54f * s, 78f * s)
        quadTo(82f * s, 88f * s, 108f * s, 72f * s)
        lineTo(108f * s, 108f * s)
        lineTo(0f, 108f * s)
        closePath()
    }
    g.color = Color(0x07, 0x13, 0x24, 235)
    g.fill(hills)

    g.dispose()
    return img
}
