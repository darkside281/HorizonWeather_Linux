package com.horizon.weather.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class ExtraStatus {
    INSTALLED,
    OPTIONAL_MISSING,
    MISSING,
}

data class SystemExtraCheck(
    val name: String,
    val status: ExtraStatus,
    val detail: String,
    val fixHint: String? = null,
    val fixCommand: String? = null,
)

data class SystemDiagnosticsReport(
    val osName: String,
    val osFamily: String,
    val desktopEnv: String,
    val sessionType: String,
    val packageFormat: String,
    val checks: List<SystemExtraCheck>,
    val suggestedInstallCommand: String? = null,
)

object LinuxSystemDiagnostics {
    @Volatile
    var isTrayRegistered: Boolean = false

    suspend fun inspectSystem(): SystemDiagnosticsReport = withContext(Dispatchers.IO) {
        val osRelease = parseOsRelease()
        val osName = osRelease["PRETTY_NAME"]
            ?: osRelease["NAME"]
            ?: System.getProperty("os.name", "Linux")
        val idLower = (osRelease["ID"].orEmpty() + " " + osRelease["ID_LIKE"].orEmpty()).lowercase()
        val osFamily = when {
            "cachyos" in idLower || "arch" in idLower || "manjaro" in idLower || "endeavouros" in idLower -> "arch"
            "ubuntu" in idLower || "debian" in idLower || "pop" in idLower || "mint" in idLower -> "debian"
            "fedora" in idLower || "rhel" in idLower || "nobara" in idLower -> "fedora"
            "suse" in idLower || "opensuse" in idLower -> "suse"
            else -> "linux"
        }

        val desktopEnv = detectDesktopEnvironment()
        val sessionType = detectSessionType()
        val packageFormat = when {
            File("/.flatpak-info").exists() -> "Flatpak"
            !System.getenv("APPIMAGE").isNullOrBlank() -> "AppImage"
            else -> "Standalone / Dev"
        }

        val checks = mutableListOf<SystemExtraCheck>()
        val missingPackages = mutableListOf<String>()

        // 1. System Tray (StatusNotifierItem over D-Bus)
        if (isTrayRegistered) {
            checks += SystemExtraCheck(
                name = "System Tray (StatusNotifierItem)",
                status = ExtraStatus.INSTALLED,
                detail = "Active on session D-Bus — left-click popup & right-click menu ready",
            )
        } else {
            val hint = when (desktopEnv) {
                "GNOME" -> "Install & enable the 'AppIndicator and KStatusNotifierItem Support' GNOME Shell extension."
                "Hyprland", "Sway" -> "Enable the 'tray' module in Waybar (or AGS / Quickshell) so StatusNotifier icons appear."
                "XFCE" -> "Add the Status Tray Plugin (xfce4-statusnotifier-plugin) to your panel."
                else -> "Ensure a StatusNotifierWatcher host is running in your desktop panel."
            }
            checks += SystemExtraCheck(
                name = "System Tray (StatusNotifierItem)",
                status = ExtraStatus.MISSING,
                detail = "Not registered with StatusNotifierWatcher",
                fixHint = hint,
            )
        }

        // 2. Desktop-specific extras
        when (desktopEnv) {
            "GNOME" -> {
                val hasAppIndicator = hasGnomeAppIndicatorExtension()
                val gnomePkg = when (osFamily) {
                    "arch", "debian", "fedora" -> "gnome-shell-extension-appindicator"
                    else -> null
                }
                if (!hasAppIndicator && gnomePkg != null) {
                    missingPackages += gnomePkg
                }
                checks += SystemExtraCheck(
                    name = "GNOME AppIndicator Extension",
                    status = if (hasAppIndicator) ExtraStatus.INSTALLED else ExtraStatus.MISSING,
                    detail = if (hasAppIndicator) {
                        "Extension files found for taskbar tray icons"
                    } else {
                        "Required on GNOME for taskbar tray icons"
                    },
                    fixHint = if (hasAppIndicator) null else "Install 'AppIndicator and KStatusNotifierItem Support', then log out and back in.",
                    fixCommand = if (hasAppIndicator || gnomePkg == null) null else buildInstallCommand(osFamily, listOf(gnomePkg)),
                )
            }
            "Hyprland" -> {
                val hasBar = isTrayRegistered ||
                    isCommandAvailable("waybar") ||
                    isCommandAvailable("ags") ||
                    isCommandAvailable("quickshell") ||
                    isCommandAvailable("qs") ||
                    isCommandAvailable("noctalia") ||
                    isCommandAvailable("hyprpanel") ||
                    isCommandAvailable("ironbar") ||
                    isCommandAvailable("eww")
                checks += SystemExtraCheck(
                    name = "Hyprland Status Bar Tray Host",
                    status = if (hasBar) ExtraStatus.INSTALLED else ExtraStatus.OPTIONAL_MISSING,
                    detail = if (isTrayRegistered) {
                        "Active StatusNotifier tray host detected"
                    } else if (hasBar) {
                        "Status bar tray host detected in PATH"
                    } else {
                        "No Waybar / Quickshell / Noctalia / AGS tray host detected"
                    },
                )

                val hyprDir = resolveHyprConfigDir()
                val hasFloatRule = hasHyprlandFloatRule(hyprDir)
                val usesLuaConfig = File(hyprDir, "hyprland.lua").exists() ||
                    File(hyprDir, "windowrules.lua").exists() ||
                    File(hyprDir, "config/windowrules.lua").exists()
                val ruleSnippet = if (usesLuaConfig) {
                    "hl.window_rule({ match = { title = \"^(Horizon Quick Forecast|Horizon Menu)$\" }, float = true })"
                } else {
                    "windowrule = float, title:^(Horizon Quick Forecast|Horizon Menu)$"
                }
                val targetFileLabel = if (usesLuaConfig) "config/windowrules.lua (or hyprland.lua)" else "hyprland.conf"
                checks += SystemExtraCheck(
                    name = "Hyprland Popup Float Rule",
                    status = if (hasFloatRule) ExtraStatus.INSTALLED else ExtraStatus.OPTIONAL_MISSING,
                    detail = if (hasFloatRule) {
                        "Float rule found in ~/.config/hypr/ — tray popup floats cleanly"
                    } else {
                        "Recommended so the tray popup floats instead of tiling"
                    },
                    fixHint = if (hasFloatRule) null else "Add this rule to $targetFileLabel, then run `hyprctl reload`:",
                    fixCommand = if (hasFloatRule) null else ruleSnippet,
                )
            }
            "Sway" -> {
                val hasBar = isCommandAvailable("waybar") || isCommandAvailable("swaybar")
                checks += SystemExtraCheck(
                    name = "Sway Tray Bar",
                    status = if (hasBar) ExtraStatus.INSTALLED else ExtraStatus.OPTIONAL_MISSING,
                    detail = if (hasBar) "Waybar / Swaybar detected" else "No Waybar or Swaybar found in PATH",
                    fixHint = "Add this rule to your Sway config so the tray popup floats:",
                    fixCommand = "for_window [title=\"Horizon Quick Forecast\"] floating enable",
                )
            }
            "KDE Plasma" -> {
                checks += SystemExtraCheck(
                    name = "KDE Plasma Native Tray",
                    status = ExtraStatus.INSTALLED,
                    detail = "Built-in StatusNotifierItem host supported natively",
                )
            }
        }

        // 3. Browser / URL opener (xdg-open)
        val hasXdgOpen = isCommandAvailable("xdg-open") || isCommandAvailable("gio") || isCommandAvailable("kde-open")
        if (!hasXdgOpen) {
            missingPackages += "xdg-utils"
        }
        checks += SystemExtraCheck(
            name = "Browser Link Launcher (xdg-open)",
            status = if (hasXdgOpen) ExtraStatus.INSTALLED else ExtraStatus.MISSING,
            detail = if (hasXdgOpen) "Installed — Open Windy & GitHub links work" else "Missing xdg-open / xdg-utils",
            fixHint = if (hasXdgOpen) null else "Install xdg-utils so links open in your default browser.",
            fixCommand = if (hasXdgOpen) null else buildInstallCommand(osFamily, listOf("xdg-utils")),
        )

        // 4. Desktop Notifications (notify-send / libnotify)
        val hasNotifySend = isCommandAvailable("notify-send")
        val notifyPkg = when (osFamily) {
            "debian" -> "libnotify-bin"
            "suse" -> "libnotify-tools"
            else -> "libnotify"
        }
        if (!hasNotifySend) {
            missingPackages += notifyPkg
        }
        checks += SystemExtraCheck(
            name = "Weather Alert Notifications (notify-send)",
            status = if (hasNotifySend) ExtraStatus.INSTALLED else ExtraStatus.OPTIONAL_MISSING,
            detail = if (hasNotifySend) "Installed — severe weather alerts supported" else "Not found — desktop alert popups disabled",
            fixHint = if (hasNotifySend) null else "Install $notifyPkg to receive severe weather alert notifications.",
            fixCommand = if (hasNotifySend) null else buildInstallCommand(osFamily, listOf(notifyPkg)),
        )

        // 5. Autostart folder writable
        val xdgConfig = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }
        val autostartDir = File(if (xdgConfig != null) File(xdgConfig) else File(System.getProperty("user.home"), ".config"), "autostart")
        val canAutostart = (autostartDir.exists() && autostartDir.canWrite()) || (autostartDir.parentFile?.canWrite() == true)
        checks += SystemExtraCheck(
            name = "Login Autostart (~/.config/autostart)",
            status = if (canAutostart) ExtraStatus.INSTALLED else ExtraStatus.OPTIONAL_MISSING,
            detail = if (canAutostart) "Writable — Start Hidden on Login supported" else "Cannot write to ~/.config/autostart",
            fixHint = if (canAutostart) null else "Create or fix permissions on ~/.config/autostart.",
            fixCommand = if (canAutostart) null else "mkdir -p ~/.config/autostart",
        )

        // 6. FUSE (relevant when running as AppImage)
        if (packageFormat == "AppImage") {
            val hasFuse = isCommandAvailable("fusermount3") || isCommandAvailable("fusermount") ||
                File("/usr/lib/libfuse.so.2").exists() || File("/usr/lib64/libfuse.so.2").exists()
            val fusePkg = when (osFamily) {
                "arch" -> "fuse2"
                "debian" -> "libfuse2t64"
                "fedora" -> "fuse-libs"
                "suse" -> "libfuse2"
                else -> "fuse"
            }
            if (!hasFuse) missingPackages += fusePkg
            checks += SystemExtraCheck(
                name = "AppImage Runtime (FUSE)",
                status = if (hasFuse) ExtraStatus.INSTALLED else ExtraStatus.OPTIONAL_MISSING,
                detail = if (hasFuse) "FUSE detected for AppImage mounting" else "FUSE not detected (or run with --appimage-extract-and-run)",
                fixCommand = if (hasFuse) null else buildInstallCommand(osFamily, listOf(fusePkg)),
            )
        }

        val installCmd = if (missingPackages.isNotEmpty()) {
            buildInstallCommand(osFamily, missingPackages.distinct())
        } else {
            null
        }

        SystemDiagnosticsReport(
            osName = osName,
            osFamily = osFamily,
            desktopEnv = desktopEnv,
            sessionType = sessionType,
            packageFormat = packageFormat,
            checks = checks,
            suggestedInstallCommand = installCmd,
        )
    }

    private fun buildInstallCommand(osFamily: String, packages: List<String>): String {
        val pkgs = packages.distinct().joinToString(" ")
        return when (osFamily) {
            "arch" -> "sudo pacman -S $pkgs"
            "debian" -> "sudo apt install $pkgs"
            "fedora" -> "sudo dnf install $pkgs"
            "suse" -> "sudo zypper install $pkgs"
            else -> "Install packages: $pkgs"
        }
    }

    private fun parseOsRelease(): Map<String, String> {
        val file = File("/etc/os-release").takeIf { it.exists() } ?: return emptyMap()
        return runCatching {
            file.readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
                .associate { line ->
                    val idx = line.indexOf('=')
                    val k = line.substring(0, idx).trim()
                    val v = line.substring(idx + 1).trim().trim('"')
                    k to v
                }
        }.getOrDefault(emptyMap())
    }

    private fun detectDesktopEnvironment(): String {
        val current = System.getenv("XDG_CURRENT_DESKTOP").orEmpty()
        val session = System.getenv("DESKTOP_SESSION").orEmpty()
        val combined = "$current $session".lowercase()
        return when {
            !System.getenv("HYPRLAND_INSTANCE_SIGNATURE").isNullOrBlank() || "hyprland" in combined -> "Hyprland"
            !System.getenv("SWAYSOCK").isNullOrBlank() || "sway" in combined -> "Sway"
            "kde" in combined || "plasma" in combined -> "KDE Plasma"
            "gnome" in combined || "ubuntu" in combined -> "GNOME"
            "xfce" in combined -> "XFCE"
            "cinnamon" in combined -> "Cinnamon"
            "mate" in combined -> "MATE"
            "lxqt" in combined -> "LXQt"
            "budgie" in combined -> "Budgie"
            current.isNotBlank() -> current
            else -> "Unknown Linux DE"
        }
    }

    private fun detectSessionType(): String {
        val type = System.getenv("XDG_SESSION_TYPE").orEmpty().lowercase()
        return when {
            type == "wayland" || !System.getenv("WAYLAND_DISPLAY").isNullOrBlank() -> "Wayland"
            type == "x11" || !System.getenv("DISPLAY").isNullOrBlank() -> "X11"
            else -> "Unknown"
        }
    }

    private fun isCommandAvailable(cmd: String): Boolean {
        val path = System.getenv("PATH").orEmpty()
        return path.split(File.pathSeparatorChar).any { dir ->
            dir.isNotBlank() && File(dir, cmd).let { it.exists() && it.canExecute() }
        }
    }

    private fun resolveHyprConfigDir(): File {
        val xdg = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }
        val base = if (xdg != null) File(xdg) else File(System.getProperty("user.home"), ".config")
        return File(base, "hypr")
    }

    private fun hasHyprlandFloatRule(hyprDir: File): Boolean {
        if (!hyprDir.exists() || !hyprDir.isDirectory) return false
        return runCatching {
            hyprDir.walkTopDown()
                .maxDepth(3)
                .filter { it.isFile && (it.name.endsWith(".conf") || it.name.endsWith(".lua")) }
                .any { file ->
                    runCatching {
                        val text = file.readText()
                        text.contains("Horizon Quick Forecast", ignoreCase = true)
                    }.getOrDefault(false)
                }
        }.getOrDefault(false)
    }

    private fun hasGnomeAppIndicatorExtension(): Boolean {
        val home = System.getProperty("user.home").orEmpty()
        val candidates = listOf(
            File(home, ".local/share/gnome-shell/extensions/appindicatorsupport@rgcjonas.gmail.com"),
            File(home, ".local/share/gnome-shell/extensions/ubuntu-appindicators@ubuntu.com"),
            File("/usr/share/gnome-shell/extensions/appindicatorsupport@rgcjonas.gmail.com"),
            File("/usr/share/gnome-shell/extensions/ubuntu-appindicators@ubuntu.com"),
        )
        return candidates.any { it.exists() }
    }
}
