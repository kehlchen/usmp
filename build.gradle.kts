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
