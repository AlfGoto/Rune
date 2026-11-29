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

tasks {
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
