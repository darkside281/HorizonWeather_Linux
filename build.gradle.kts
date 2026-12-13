import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.3.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.20"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.3.20"
    id("org.jetbrains.compose") version "1.13.0"
}

group = "com.horizon.weather"
version = "1.0.15"

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    implementation("com.github.hypfvieh:dbus-java-core:5.1.0")
    implementation("com.github.hypfvieh:dbus-java-transport-native-unixsocket:5.1.0")
    implementation("org.slf4j:slf4j-nop:2.0.16")
}

compose.desktop {
    application {
        mainClass = "com.horizon.weather.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.AppImage)
            packageName = "HorizonWeather"
            packageVersion = "1.0.15"
            description = "Horizon Weather — Live Open-Meteo forecasts, illustrated alpine landscape, and desktop widget"
            vendor = "Horizon"

            modules(
                "java.desktop",
                "java.logging",
                "java.naming",
                "java.prefs",
                "java.xml",
                "jdk.crypto.ec",
                "jdk.security.auth",
                "jdk.unsupported",
            )

            linux {
                iconFile.set(project.file("packaging/horizon-weather.png"))
                menuGroup = "Utility"
                appCategory = "Utility"
            }
        }
    }
}
