plugins {
    id("net.neoforged.moddev")
    kotlin("jvm")
    kotlin("plugin.serialization")
    id("io.sentry.jvm.gradle")
}

val archivesBaseName = property("archives_base_name") as String
val neoforgeVersion = property("neoforge_version") as String
val kotlinforforgeVersion = property("kotlinforforge_version") as String
val zstdJniVersion = property("zstd_jni_version") as String
val tomlktVersion = property("tomlkt_version") as String
val kotlinxCoroutinesVersion = property("kotlinx_coroutines_version") as String
val sentryVersion = property("sentry_version") as String
val zstdJniJarJarMax = property("zstd_jni_jarjar_max") as String
val tomlktJarJarMax = property("tomlkt_jarjar_max") as String
val sentryJarJarMax = property("sentry_jarjar_max") as String

base.archivesName.set("$archivesBaseName-neoforge")

repositories {
    mavenCentral()
    maven("https://thedarkcolour.github.io/KotlinForForge/") { name = "KotlinForForge" }
}

// Shared backup logic. Its classes are packed into this jar (see tasks.jar).
evaluationDependsOn(":common")
val commonMain: SourceSet = project(":common").extensions.getByType<SourceSetContainer>()["main"]

// Minecraft-facing code shared with the Fabric module. It is one source tree
// compiled into each loader, because it must link against each Minecraft
// version separately.
val sharedMc = rootDir.resolve("shared-mc/src/main")

sourceSets.main {
    kotlin.srcDir(sharedMc.resolve("kotlin"))
    resources.srcDir(sharedMc.resolve("resources"))
}

neoForge {
    version = neoforgeVersion

    runs {
        register("server") {
            server()
            gameDirectory = file("run")
        }
    }

    mods {
        register("dbhvault") {
            sourceSet(sourceSets["main"])
            sourceSet(commonMain)
        }
    }
}

/**
 * A plain (non-mod) library the jar must carry. Three declarations per library:
 * compile against it, nest it in the jar (jarJar is non-transitive, like Loom's
 * include), and put it on the dev-run classpath (needed for non-mod libraries
 * on Minecraft 1.21.8 and older). [range] is what FML may substitute if another
 * mod nests the same library.
 *
 * additionalRuntimeClasspath loads a library into the lowest class-loading
 * layer, below Kotlin for Forge. Pass [devClasspath] = false for a library
 * that needs classes KFF provides, and give it a dev-run copy another way.
 */
fun DependencyHandlerScope.bundled(module: String, version: String, range: String, devClasspath: Boolean = true) {
    implementation("$module:$version")
    jarJar(module) {
        version {
            strictly(range)
            prefer(version)
        }
    }
    if (devClasspath) {
        "additionalRuntimeClasspath"("$module:$version") { isTransitive = false }
    }
}

// Dev runs only. tomlkt needs kotlinx-serialization, which Kotlin for Forge
// loads in a layer above additionalRuntimeClasspath, so tomlkt placed there
// fails with NoClassDefFoundError. Re-stamping the jar as a GAMELIBRARY makes
// FML load it from the ordinary classpath into the game layer, next to the
// mod. The shipped jar is unaffected: there tomlkt is nested by jarJar, and
// FML places nested libraries where they can see KFF's.
val tomlktDev: Configuration by configurations.creating { isTransitive = false }
val tomlktGameLibrary by tasks.registering(Jar::class) {
    archiveFileName = "tomlkt-gamelibrary.jar"
    destinationDirectory = layout.buildDirectory.dir("devlibs")
    from(tomlktDev.elements.map { files -> files.map { zipTree(it) } }) {
        exclude("META-INF/MANIFEST.MF")
    }
    manifest {
        attributes("FMLModType" to "GAMELIBRARY", "Automatic-Module-Name" to "tomlkt")
    }
}

dependencies {
    // Same reasoning as the Fabric module: depend on common's compiled output
    // so it loads as part of this mod, not as a separate library jar.
    implementation(commonMain.output)

    // Provides the Kotlin stdlib, kotlinx-coroutines and kotlinx-serialization
    // at runtime, so none of those are bundled here.
    implementation("thedarkcolour:kotlinforforge-neoforge:$kotlinforforgeVersion")
    compileOnly("org.jetbrains.kotlinx:kotlinx-coroutines-core:$kotlinxCoroutinesVersion")

    // zstd-jni must be nested, never shaded flat: a flat copy collides with any
    // other mod that ships it. Range upper bounds live in gradle.properties.
    bundled("com.github.luben:zstd-jni", zstdJniVersion, "[$zstdJniVersion,$zstdJniJarJarMax)")
    bundled("net.peanuuutz.tomlkt:tomlkt-jvm", tomlktVersion, "[$tomlktVersion,$tomlktJarJarMax)", devClasspath = false)
    tomlktDev("net.peanuuutz.tomlkt:tomlkt-jvm:$tomlktVersion")
    runtimeOnly(files(tomlktGameLibrary))
    bundled("io.sentry:sentry", sentryVersion, "[$sentryVersion,$sentryJarJarMax)")
    bundled("io.sentry:sentry-log4j2", sentryVersion, "[$sentryVersion,$sentryJarJarMax)")
}

tasks.processResources {
    val templateProps = mapOf("version" to project.version)
    inputs.properties(templateProps)
    filteringCharset = "UTF-8"

    filesMatching("META-INF/neoforge.mods.toml") {
        expand(templateProps)
    }
}

kotlin {
    jvmToolchain(21)
}

tasks.jar {
    from(commonMain.output)

    val projectName = rootProject.name
    inputs.property("projectName", projectName)
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$projectName" }
    }
}

val sentryAuthToken: String = System.getenv("SENTRY_AUTH_TOKEN").orEmpty()

sentry {
    // See the Fabric module: source upload only happens on release builds.
    includeSourceContext = sentryAuthToken.isNotBlank()
    org = "hskrasek"
    projectName = "dbhvault"
    authToken = sentryAuthToken
    additionalSourceDirsForSourceContext = setOf(
        "../common/src/main/kotlin",
        "../shared-mc/src/main/kotlin",
    )
    // The SDK is declared and nested explicitly above; the plugin's own copy
    // would be on the compile classpath only and not in the jar.
    autoInstallation {
        enabled = false
    }
}

// Gradle gives JavaExec an empty stdin by default; forward the terminal so the
// dev server console accepts commands (Loom's runServer already does this).
tasks.named<JavaExec>("runServer") {
    standardInput = System.`in`
}
