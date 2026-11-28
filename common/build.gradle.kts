import java.util.Properties

// Loader-agnostic backup logic and all tests. No Minecraft on the classpath.
// Compiled once at Java 21 (the NeoForge 1.21.1 runtime) and packed into each
// loader jar as plain classes.
plugins {
    kotlin("jvm")
    kotlin("plugin.serialization")
    `java-library`
}

val zstdJniVersion = property("zstd_jni_version") as String
val tomlktVersion = property("tomlkt_version") as String
val kotlinxCoroutinesVersion = property("kotlinx_coroutines_version") as String
val sentryVersion = property("sentry_version") as String
val log4jVersion = property("log4j_version") as String
val slf4jVersion = property("slf4j_version") as String
val commonsCompressVersion = property("commons_compress_version") as String
val junitVersion = property("junit_version") as String
val mockkVersion = property("mockk_version") as String

repositories {
    mavenCentral()
}

dependencies {
    api("com.github.luben:zstd-jni:$zstdJniVersion")
    api("net.peanuuutz.tomlkt:tomlkt:$tomlktVersion")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:$kotlinxCoroutinesVersion")
    api("io.sentry:sentry-log4j2:$sentryVersion")

    // Supplied by Minecraft at runtime on both loaders.
    val provided = listOf(
        "org.apache.logging.log4j:log4j-api:$log4jVersion",
        "org.apache.logging.log4j:log4j-core:$log4jVersion",
        "org.slf4j:slf4j-api:$slf4jVersion",
    )
    provided.forEach {
        compileOnly(it)
        testImplementation(it)
    }

    testImplementation("org.apache.commons:commons-compress:$commonsCompressVersion")
    testImplementation("org.junit.jupiter:junit-jupiter:$junitVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("io.mockk:mockk:$mockkVersion")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:$kotlinxCoroutinesVersion")
}

kotlin {
    jvmToolchain(21)
}

val sentryDsn: String = rootProject.file("local.properties")
    .takeIf { it.exists() }
    ?.let { file ->
        Properties()
            .apply { file.inputStream().use { load(it) } }
            .getProperty("sentry.dsn", "")
    }
    ?: ""

tasks.processResources {
    val templateProps = mapOf(
        "version" to project.version,
        "sentry_dsn" to sentryDsn,
    )
    inputs.properties(templateProps)
    filteringCharset = "UTF-8"

    filesMatching("dbhvault.build.properties") {
        expand(templateProps)
    }
}

tasks.test {
    useJUnitPlatform()
}
