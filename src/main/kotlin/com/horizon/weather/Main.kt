package com.horizon.weather

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.horizon.weather.model.formatTemp
import com.horizon.weather.ui.theme.HorizonWeatherTheme
import com.horizon.weather.ui.weather.WeatherScreen
import com.horizon.weather.ui.weather.WeatherViewModel
import dev.nucleusframework.composenativetray.tray.api.Tray
import java.awt.BasicStroke
import java.awt.Color
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import javax.swing.SwingUtilities

fun main(args: Array<String>) = application {
    val startHidden = args.any { it == "--hidden" || it == "--minimized" || it == "-h" }
    val viewModel = remember { WeatherViewModel() }
    val state by viewModel.uiState.collectAsState()
    val appIcon = remember { BitmapPainter(createHorizonIconBitmap(128).toComposeImageBitmap()) }
    val trayVectorIcon = remember { createMonochromeWeatherTrayIcon() }

    var isWindowVisible by remember { mutableStateOf(!startHidden) }
    var awtWindow by remember { mutableStateOf<ComposeWindow?>(null) }

    val windowState = rememberWindowState(
        size = DpSize(1040.dp, 780.dp),
        position = WindowPosition(Alignment.Center),
    )

    fun showMainWindow() {
        isWindowVisible = true
        windowState.isMinimized = false
        SwingUtilities.invokeLater {
            awtWindow?.let { win ->
                win.isVisible = true
                win.extendedState = win.extendedState and java.awt.Frame.ICONIFIED.inv()
                win.toFront()
                win.requestFocus()
            }
        }
    }

    fun toggleMainWindow() {
        if (isWindowVisible && !windowState.isMinimized) {
            isWindowVisible = false
        } else {
            showMainWindow()
        }
    }

    val snap = state.snapshot
    Tray(
        icon = trayVectorIcon,
        tint = ComposeColor(0xFFF0F4F8),
        tooltip = "Horizon Weather — ${snap.locationName}: ${snap.tempC.formatTemp(state.unit)}° (${snap.condition.label})",
        primaryAction = { toggleMainWindow() },
    ) {
        Item(
            label = if (isWindowVisible) "Hide Horizon Weather" else "Show Horizon Weather",
        ) {
            toggleMainWindow()
        }
        Item(label = "Refresh Weather") {
            viewModel.refreshLiveWeather()
        }
        Divider()
        Item(label = "Quit") {
            exitApplication()
        }
    }

    Window(
        onCloseRequest = {
            if (state.minimizeToTray) {
                isWindowVisible = false
            } else {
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

/**
 * Crisp monochrome white weather icon (sun peeking behind a cloud)
 * styled to match KDE Plasma dark-panel monochrome system tray icons.
 */
private fun createMonochromeWeatherTrayIcon(): ImageVector {
    val white = SolidColor(ComposeColor(0xFFF0F4F8))
    return ImageVector.Builder(
        name = "HorizonWeatherTray",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Sun rays (top-right)
        path(
            stroke = white,
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(16f, 2.2f); lineTo(16f, 3.8f)
            moveTo(20.1f, 3.9f); lineTo(19.0f, 5.0f)
            moveTo(21.8f, 8.0f); lineTo(20.2f, 8.0f)
            moveTo(11.9f, 3.9f); lineTo(13.0f, 5.0f)
        }
        // Sun arc peeking out behind the cloud
        path(
            stroke = white,
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(13.3f, 7.6f)
            curveTo(13.5f, 6.2f, 14.7f, 5.2f, 16.1f, 5.3f)
            curveTo(17.6f, 5.4f, 18.7f, 6.7f, 18.6f, 8.2f)
            curveTo(18.5f, 9.2f, 17.9f, 10.0f, 17.1f, 10.4f)
        }
        // Bold clean cloud outline
        path(
            fill = null,
            pathFillType = PathFillType.NonZero,
            stroke = white,
            strokeLineWidth = 2.15f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6.5f, 19.2f)
            lineTo(16.6f, 19.2f)
            curveTo(19.1f, 19.2f, 20.6f, 17.5f, 20.6f, 15.5f)
            curveTo(20.6f, 13.7f, 19.2f, 12.2f, 17.3f, 12.1f)
            curveTo(16.8f, 9.3f, 14.3f, 7.7f, 11.4f, 8.1f)
            curveTo(8.9f, 8.4f, 7.1f, 10.3f, 6.8f, 12.5f)
            curveTo(4.7f, 12.8f, 3.3f, 14.3f, 3.3f, 16.0f)
            curveTo(3.3f, 17.8f, 4.6f, 19.2f, 6.5f, 19.2f)
            close()
        }
    }.build()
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
