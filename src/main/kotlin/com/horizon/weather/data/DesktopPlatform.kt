package com.horizon.weather.data

import java.awt.Desktop
import java.io.File
import java.net.URI

object DesktopPlatform {
    const val APP_VERSION = "1.0.19"

    fun isKdeDesktop(): Boolean {
        val current = System.getenv("XDG_CURRENT_DESKTOP").orEmpty()
        val session = System.getenv("DESKTOP_SESSION").orEmpty()
        val combined = "$current $session".lowercase()
        return "kde" in combined || "plasma" in combined
    }

    fun currentAppImageFile(): File? {
        if (File("/.flatpak-info").exists()) return null
        val path = System.getenv("APPIMAGE")?.takeIf { it.isNotBlank() } ?: return null
        val file = File(path)
        return if (file.exists() && file.parentFile?.canWrite() == true) file else null
    }

    fun restartAppImage(appImageFile: File) {
        runCatching {
            SingleInstanceGuard.release()
            KdePlasmoidManager.stopLocalWidgetServer()
            val pb = ProcessBuilder(appImageFile.absolutePath)
            pb.environment().remove("LD_LIBRARY_PATH")
            pb.environment().remove("APPIMAGE")
            pb.environment().remove("APPDIR")
            pb.environment().remove("ARGV0")
            pb.environment().remove("OWD")
            pb.start()
            kotlin.system.exitProcess(0)
        }
    }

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

    fun copyToClipboard(text: String): Boolean {
        val clipboardTools = listOf(
            listOf("wl-copy"),
            listOf("xclip", "-selection", "clipboard"),
            listOf("xsel", "--clipboard", "--input"),
        )
        for (cmd in clipboardTools) {
            val copied = runCatching {
                val pb = ProcessBuilder(cmd)
                pb.environment().remove("LD_LIBRARY_PATH")
                pb.environment().remove("APPIMAGE")
                pb.environment().remove("APPDIR")
                val proc = pb.start()
                proc.outputStream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                proc.waitFor() == 0
            }.getOrDefault(false)
            if (copied) return true
        }
        return runCatching {
            val selection = java.awt.datatransfer.StringSelection(text)
            java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
            true
        }.getOrDefault(false)
    }

    fun sendNotification(
        title: String,
        body: String,
        urgency: String = "normal",
        iconName: String = "weather-few-clouds",
    ) {
        runCatching {
            val pb = ProcessBuilder(
                "notify-send",
                "-a", "Horizon Weather",
                "-u", urgency,
                "-i", iconName,
                title,
                body,
            )
            pb.environment().remove("LD_LIBRARY_PATH")
            pb.environment().remove("APPIMAGE")
            pb.environment().remove("APPDIR")
            pb.start()
        }
    }
}
