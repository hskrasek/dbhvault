plugins {
    id("net.fabricmc.fabric-loom")
    kotlin("jvm")
    kotlin("plugin.serialization")
    id("io.sentry.jvm.gradle")
    `maven-publish`
}

val archivesBaseName = property("archives_base_name") as String

val minecraftVersion = property("minecraft_version") as String
val loaderVersion = property("loader_version") as String
val fabricApiVersion = property("fabric_api_version") as String
val fabricKotlinVersion = property("fabric_kotlin_version") as String
// val fabricPermissionsVersion = property("fabric_permissions_version") as String
val zstdJniVersion = property("zstd_jni_version") as String
val tomlktVersion = property("tomlkt_version") as String
val kotlinxCoroutinesVersion = property("kotlinx_coroutines_version") as String
val sentryVersion = property("sentry_version") as String

base.archivesName.set("$archivesBaseName-fabric")

repositories {
    mavenCentral()
    maven("https://maven.lucko.me/") { name = "Lucko" }
}

// Shared backup logic. Its classes are packed into this jar (see tasks.jar).
evaluationDependsOn(":common")
val commonMain: SourceSet = project(":common").extensions.getByType<SourceSetContainer>()["main"]

// Minecraft-facing code shared with the NeoForge module. It is one source
// tree compiled into each loader, because it must link against each
// Minecraft version separately.
val sharedMc = rootDir.resolve("shared-mc/src/main")

sourceSets.main {
    kotlin.srcDir(sharedMc.resolve("kotlin"))
    resources.srcDir(sharedMc.resolve("resources"))
}

loom {
    mods {
        register("dbhvault") {
            sourceSet(sourceSets["main"])
            sourceSet(commonMain)
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    // Not a project dependency: Loom assumes every project dependency is
    // itself a Loom project. Depending on the compiled output avoids that; the
    // libraries common uses are redeclared below.
    implementation(commonMain.output)
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    // https://github.com/FabricMC/fabric-language-kotlin
    implementation("net.fabricmc:fabric-language-kotlin:$fabricKotlinVersion")

    // fabric-permissions-api was the original plan; no 26.1-compatible release
    // exists yet. Re-add when one ships and wire it into permissions/Permissions.kt.
    // implementation("me.lucko:fabric-permissions-api:$fabricPermissionsVersion")
    implementation("com.github.luben:zstd-jni:$zstdJniVersion")
    include("com.github.luben:zstd-jni:$zstdJniVersion")

    implementation("net.peanuuutz.tomlkt:tomlkt:$tomlktVersion")
    include("net.peanuuutz.tomlkt:tomlkt:$tomlktVersion")

    // Not included on purpose — fabric-language-kotlin ships kotlinx-coroutines-core
    // at runtime, so JIJ'ing it would shadow the FLK-provided copy.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:$kotlinxCoroutinesVersion")

    implementation("io.sentry:sentry-log4j2:$sentryVersion")
    // Loom's include configuration is non-transitive; list sentry-core explicitly.
    // log4j-api/log4j-core are supplied by Minecraft and must not be re-bundled.
    include("io.sentry:sentry-log4j2:$sentryVersion")
    include("io.sentry:sentry:$sentryVersion")
}

tasks.processResources {
    val templateProps = mapOf("version" to project.version)
    inputs.properties(templateProps)
    filteringCharset = "UTF-8"

    filesMatching("fabric.mod.json") {
        expand(templateProps)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
}

kotlin {
    jvmToolchain(25)
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
    from(commonMain.output)

    val projectName = rootProject.name
    inputs.property("projectName", projectName)
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$projectName" }
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
    repositories {
    }
}

val sentryAuthToken: String = System.getenv("SENTRY_AUTH_TOKEN").orEmpty()

sentry {
    // Uploads a JVM source bundle so Sentry stack traces show the actual
    // Kotlin source lines. Only enabled when SENTRY_AUTH_TOKEN is set in the
    // env (release builds); otherwise the source-bundle and upload tasks are
    // skipped entirely and the build is unaffected.
    includeSourceContext = sentryAuthToken.isNotBlank()
    org = "hskrasek"
    projectName = "dbhvault"
    authToken = sentryAuthToken
    // The plugin only bundles this module's own source set by default.
    additionalSourceDirsForSourceContext = setOf(
        "../common/src/main/kotlin",
        "../shared-mc/src/main/kotlin",
    )
}

// Gradle 9 task-dependency validation: the Sentry plugin's generator tasks
// produce files under build/generated/sentry that the sourcesJar input set
// picks up, but the plugin doesn't wire the dependency. Declare it here so
// sourcesJar always runs after the Sentry generators.
tasks.named("sourcesJar") {
    dependsOn(
        "collectExternalDependenciesForSentry",
        "generateSentryBundleIdJava",
        "generateSentryDebugMetaPropertiesjava",
    )
}
