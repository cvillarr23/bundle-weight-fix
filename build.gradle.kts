plugins {
    java
    id("com.gradleup.shadow") version "8.3.5"
}

group = "dev.cvillarr23"
version = project.findProperty("pluginVersion") as String? ?: "0.1.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // Matches the Paper version this plugin is built/tested against
    // (apps/minecraft-bedrock in cvillarr23/homelab-deployment runs unpinned
    // "latest" Paper, which resolved to 26.2 as of 2026-08).
    compileOnly("io.papermc.paper:paper-api:26.2.build.112-stable")
}

java {
    // paper-api 26.2 targets JVM 25 (this server's actual runtime -- see the
    // "Java: 25" note on its Spiget/Hangar listings).
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.processResources {
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}

tasks.shadowJar {
    archiveClassifier.set("")
    archiveBaseName.set("bundle-weight-fix")
}

tasks.build {
    dependsOn(tasks.shadowJar)
}
