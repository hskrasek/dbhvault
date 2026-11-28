// Plugins are declared once here (versions come from settings.gradle.kts) so
// every module shares one copy of each; modules apply the ones they need.
plugins {
    id("net.fabricmc.fabric-loom") apply false
    id("net.neoforged.moddev") apply false
    kotlin("jvm") apply false
    kotlin("plugin.serialization") apply false
    id("io.sentry.jvm.gradle") apply false
}

subprojects {
    group = property("maven_group") as String
    version = property("mod_version") as String
}
