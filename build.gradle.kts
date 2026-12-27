import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose)
}

// Single source of the app version. Release tag must be "v" + this (see scripts/check-version.ps1).
version = "1.0.8"

kotlin { jvmToolchain(25) }

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(libs.jediterm.core)
    implementation(libs.jediterm.ui)
    implementation(libs.pty4j)
    implementation(libs.serialization.json)
    testImplementation(kotlin("test"))
}

tasks.test { useJUnitPlatform() }

compose.desktop {
    application {
        mainClass = "azoth.MainKt"
        jvmArgs += "--enable-native-access=ALL-UNNAMED"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "Azoth"
            vendor = "Azoth"
            packageVersion = project.version.toString() // Windows needs MAJOR.MINOR.BUILD
            windows {
                iconFile.set(project.file("src/main/resources/icons/azoth.ico"))
                menu = true // Start menu entry, so Windows search finds Azoth
                menuGroup = "Azoth"
                shortcut = true // desktop shortcut
                upgradeUuid = "32A97F88-2990-3983-B086-BFF98B6F43B4" // same code as 1.0.0/1.0.1, so 1.0.2 upgrades them in place
            }
        }
    }
}
