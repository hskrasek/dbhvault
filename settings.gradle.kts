pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.neoforged.net/releases") { name = "NeoForged" }
        gradlePluginPortal()
    }

    val loomVersion = settings.providers.gradleProperty("loom_version").get()
    val moddevVersion = settings.providers.gradleProperty("moddev_version").get()
    val kotlinVersion = settings.providers.gradleProperty("kotlin_version").get()
    val sentryGradlePluginVersion = settings.providers.gradleProperty("sentry_gradle_plugin_version").get()

    plugins {
        id("net.fabricmc.fabric-loom") version loomVersion
        id("net.neoforged.moddev") version moddevVersion
        kotlin("jvm") version kotlinVersion
        kotlin("plugin.serialization") version kotlinVersion
        id("io.sentry.jvm.gradle") version sentryGradlePluginVersion
    }
}

rootProject.name = "dbhvault"

include("common", "fabric", "neoforge")
