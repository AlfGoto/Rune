plugins {
    java
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

group = "com.alfgoto.rune"
version = "0.1.0-SNAPSHOT"

val minecraftVersion: String by project

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // Pinned to build 252: build 253 changed server data that MockBukkit 4.120.0 cannot load
    // (InternalDataLoadException at MockBukkit.mock()). Unpin when a MockBukkit release supports it.
    compileOnly("io.papermc.paper:paper-api:$minecraftVersion.build.252-stable")

    // Modules register themselves with @AutoService(RuneModule.class) (ADR 0004).
    compileOnly("com.google.auto.service:auto-service-annotations:1.1.1")
    annotationProcessor("com.google.auto.service:auto-service:1.1.1")

    // The wiki exporters (ADR 0005) register themselves the same way, from the test source set.
    testCompileOnly("com.google.auto.service:auto-service-annotations:1.1.1")
    testAnnotationProcessor("com.google.auto.service:auto-service:1.1.1")

    testImplementation("io.papermc.paper:paper-api:$minecraftVersion.build.252-stable")

    // MockBukkit artifact name follows the Minecraft version (v26.3 for 26.3).
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v$minecraftVersion:4.120.0")
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

// config.yml is built from src/main/resources/config/<module>.yml (ADR 0004). The merge tool is also
// compiled with the tests, so a test can check that a duplicate key fails.
sourceSets.test { java.srcDir("tools/config-merge") }

val configFragments = layout.projectDirectory.dir("src/main/resources/config")
val mergedConfigDir = layout.buildDirectory.dir("generated/config")
// pack/files.txt (every asset of the resource pack) is built from the files on disk, never written by hand (ADR 0004).
val packDir = layout.projectDirectory.dir("src/main/resources/pack")
val packIndexDir = layout.buildDirectory.dir("generated/pack-index")
val configLauncher = javaToolchains.launcherFor(java.toolchain)

tasks {
    register<Exec>("mergeConfig") {
        group = "build"
        description = "Merges src/main/resources/config/*.yml into config.yml. A key defined twice fails the build."
        val tool = layout.projectDirectory.file("tools/config-merge/com/alfgoto/rune/build/ConfigMerge.java")
        val outFile = mergedConfigDir.map { it.file("config.yml") }
        inputs.dir(configFragments)
        inputs.file(tool)
        outputs.file(outFile)
        doFirst {
            executable = configLauncher.get().executablePath.asFile.absolutePath
            args(tool.asFile.absolutePath, outFile.get().asFile.absolutePath, configFragments.asFile.absolutePath)
        }
    }
    register("packIndex") {
        group = "build"
        description = "Lists every file of src/main/resources/pack/assets in pack/files.txt."
        val root = packDir.asFile
        val assets = fileTree(packDir) { include("assets/**") }
        val outFile = packIndexDir.map { it.file("pack/files.txt") }
        inputs.files(assets).withPathSensitivity(PathSensitivity.RELATIVE)
        outputs.file(outFile)
        doLast {
            val lines = assets.files.map { it.relativeTo(root).invariantSeparatorsPath }.sorted()
            outFile.get().asFile.writeText(lines.joinToString("\n", postfix = "\n"))
        }
    }
    processResources {
        dependsOn("mergeConfig", "packIndex")
        from(mergedConfigDir)
        from(packIndexDir)
        exclude("config/**")
    }
    test {
        useJUnitPlatform {
            // Tests that enable every module (like the wiki export) leave MockBukkit state behind that breaks
            // the tests after them, so they run in their own JVM, right after this task.
            excludeTags("everything-enabled")
        }
        finalizedBy("testEverythingEnabled")
    }
    register<Test>("testEverythingEnabled") {
        group = "verification"
        description = "Tests that enable every module (e.g. the Rune description coverage test)."
        testClassesDirs = sourceSets.test.get().output.classesDirs
        classpath = sourceSets.test.get().runtimeClasspath
        useJUnitPlatform { includeTags("everything-enabled") }
    }
    processResources {
        val props = mapOf("version" to project.version, "minecraftVersion" to minecraftVersion)
        inputs.properties(props)
        filesMatching("plugin.yml") { expand(props) }
    }
    register<JavaExec>("exportWiki") {
        group = "documentation"
        description = "Loads the plugin in MockBukkit and writes the wiki JSON to wiki/data (ADR 0005)."
        dependsOn("testClasses")
        classpath = sourceSets.test.get().runtimeClasspath
        mainClass = "com.alfgoto.rune.wiki.WikiExport"
        args(layout.projectDirectory.dir("wiki/data").asFile.absolutePath)
        // Always run: the output is the committed JSON.
        outputs.upToDateWhen { false }
    }
    runServer {
        minecraftVersion(minecraftVersion)
    }
}
