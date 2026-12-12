package com.horizon.weather.data

import java.awt.Desktop
import java.io.File
import java.net.URI

object DesktopPlatform {
    const val APP_VERSION = "1.0.10"

    private val autostartFile: File by lazy {
        val xdg = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }
        val baseDir = if (xdg != null) File(xdg) else File(System.getProperty("user.home"), ".config")
        File(File(baseDir, "autostart"), "horizon-weather.desktop")
    }

    fun isAutostartEnabled(): Boolean = autostartFile.exists()

    fun setAutostartEnabled(enabled: Boolean): Boolean {
        return runCatching {
            if (!enabled) {
                if (autostartFile.exists()) autostartFile.delete()
                return@runCatching false
            }
            val execLine = resolveAutostartExec()
            autostartFile.parentFile?.mkdirs()
            val content = """
                [Desktop Entry]
                Type=Application
                Name=Horizon Weather
                Comment=Live Open-Meteo forecasts and weather alerts
                Exec=$execLine
                Icon=io.horizon.Weather
                X-GNOME-Autostart-enabled=true
                Terminal=false
            """.trimIndent() + "\n"
            autostartFile.writeText(content)
            true
        }.getOrDefault(autostartFile.exists())
    }

    private fun resolveAutostartExec(): String {
        if (File("/.flatpak-info").exists()) {
            return "flatpak run io.horizon.Weather --hidden"
        }
        val appImage = System.getenv("APPIMAGE")?.takeIf { it.isNotBlank() }
        if (appImage != null) return "\"$appImage\" --hidden"

        val cmd = ProcessHandle.current().info().command().orElse("")
        if (cmd.isNotBlank()) return "\"$cmd\" --hidden"

        val fallback = File(System.getProperty("user.dir"), "Horizon-Weather-x86_64.AppImage").absolutePath
        return "\"$fallback\" --hidden"
    }

    fun openUrl(url: String) {
        // Clear AppImage-injected library vars so system xdg-open / browser launches cleanly
        val commands = listOf(
            listOf("xdg-open", url),
            listOf("gio", "open", url),
            listOf("kde-open5", url),
            listOf("kde-open", url),
        )
        for (cmd in commands) {
            val started = runCatching {
                val pb = ProcessBuilder(cmd)
                pb.environment().remove("LD_LIBRARY_PATH")
                pb.environment().remove("APPIMAGE")
                pb.environment().remove("APPDIR")
                pb.redirectErrorStream(true)
                pb.start()
                true
            }.getOrDefault(false)
            if (started) return
        }

        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
            }
        }
    }

    fun sendNotification(title: String, body: String) {
        runCatching {
            val pb = ProcessBuilder(
                "notify-send",
                "-a", "Horizon Weather",
                "-i", "weather-few-clouds",
                title,
                body,
            )
            pb.environment().remove("LD_LIBRARY_PATH")
            pb.start()
        }
    }
}
