plugins {
    java
    idea
}

group = "dev.kehlchen"
version = "0.1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/") {
        name = "papermc"
    }
}

val paperApiVersion = providers.gradleProperty("paperApiVersion").get()
val minecraftVersion = providers.gradleProperty("minecraftVersion").get()
val javaVersion = providers.gradleProperty("javaVersion").get().toInt()
val paperJavadocs by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")
    add(paperJavadocs.name, "io.papermc.paper:paper-api:$paperApiVersion:javadoc")

    testImplementation(platform("org.junit:junit-bom:${providers.gradleProperty("junitVersion").get()}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.mockito:mockito-core:${providers.gradleProperty("mockitoVersion").get()}")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
    withSourcesJar()
}

tasks.processResources {
    inputs.property("projectVersion", project.version)
    inputs.property("minecraftVersion", minecraftVersion)
    filesMatching("plugin.yml") {
        expand("version" to project.version, "apiVersion" to minecraftVersion)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
}

tasks.test {
    systemProperty("projectVersion", project.version.toString())
    systemProperty("minecraftVersion", minecraftVersion)
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

// Paper integration harness: its own source set, so unit tests stay fast and independent.
val integrationTest: SourceSet by sourceSets.creating

dependencies {
    "integrationTestImplementation"(platform("org.junit:junit-bom:${providers.gradleProperty("junitVersion").get()}"))
    "integrationTestImplementation"("org.junit.jupiter:junit-jupiter")
    "integrationTestRuntimeOnly"("org.junit.platform:junit-platform-launcher")
}

fun Test.useHarness(tag: String) {
    group = "verification"
    testClassesDirs = integrationTest.output.classesDirs
    classpath = integrationTest.runtimeClasspath
    useJUnitPlatform { includeTags(tag) }
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }

    // Every -PpaperIt.<name> (or gradle.properties entry) becomes a system property.
    providers.gradlePropertiesPrefixedBy("paperIt.").get().forEach { (name, value) -> systemProperty(name, value) }
    systemProperty("paperIt.minecraftVersion", minecraftVersion)

    // Always test the packaged JAR, exactly as it would be installed.
    val pluginJar = tasks.jar.flatMap { it.archiveFile }
    dependsOn(tasks.jar)
    inputs.file(pluginJar)
    val cacheDir = layout.projectDirectory.dir(".gradle/paper-it-cache").asFile.absolutePath
    val outputDir = layout.buildDirectory.dir("paper-it")
    doFirst {
        fun default(name: String, value: String) {
            if (name !in systemProperties) systemProperty(name, value)
        }
        default("paperIt.pluginJar", pluginJar.get().asFile.absolutePath)
        default("paperIt.cacheDir", cacheDir)
        default("paperIt.workDir", outputDir.get().dir("work").asFile.absolutePath)
        default("paperIt.diagnosticsDir", outputDir.get().dir("diagnostics").asFile.absolutePath)
    }
}

val harnessTest = tasks.register<Test>("harnessTest") {
    description = "Tests the integration harness itself (no Paper server, no network, no EULA)."
    useHarness("harness")
}

tasks.register<Test>("paperIntegrationTest") {
    description = "Starts a real Paper server with the packaged plugin. Needs -PpaperIt.acceptEula=true."
    useHarness("paper")
    shouldRunAfter(harnessTest)
    // A real server run must never be reported from a previous result.
    outputs.upToDateWhen { false }
    outputs.cacheIf { false }

    val eula = providers.gradleProperty("paperIt.acceptEula")
        .orElse(providers.environmentVariable("USMP_ACCEPT_MINECRAFT_EULA"))
        .orElse("false")
    doFirst {
        // Fail instead of skipping: a run that tested nothing must not look successful.
        if (eula.get() != "true") {
            throw GradleException(
                "Paper integration tests require accepting the Minecraft EULA (https://aka.ms/MinecraftEULA). " +
                    "Read it, then pass -PpaperIt.acceptEula=true or set USMP_ACCEPT_MINECRAFT_EULA=true.")
        }
        systemProperty("paperIt.acceptEula", "true")
    }
}

tasks.check {
    dependsOn(harnessTest)
}

idea {
    module {
        isDownloadJavadoc = true
        isDownloadSources = true
    }
}

// Downloads the configured Paper API Javadocs through Gradle dependency resolution.
tasks.register<Copy>("downloadPaperJavadocs") {
    group = "documentation"
    description = "Resolve and extract the configured Paper API Javadocs into docs/reference/paper-javadocs."
    from({ paperJavadocs.map { zipTree(it) } })
    into(layout.projectDirectory.dir("docs/reference/paper-javadocs"))
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
}

tasks.register("printPaperConfiguration") {
    group = "help"
    doLast {
        println("Minecraft target: $minecraftVersion")
        println("Paper API: $paperApiVersion")
        println("Java toolchain: $javaVersion")
    }
}
