plugins {
    java
    application
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}

dependencies {
    implementation(libs.gson)
    implementation(libs.asm)
    implementation(libs.asm.tree)
    implementation(libs.tiny.remapper)
    runtimeOnly(libs.vineflower)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

application {
    mainClass = "de.bluecolored.bluemap.tools.vanilla.VanillaRenderExtractor"
}

tasks.test {
    useJUnitPlatform()
}

tasks.register<JavaExec>("generateCatalog") {
    group = "generation"
    description = "Downloads verified Mojang client inputs and generates vanilla render source catalogs; ranges use oldest..newest."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = application.mainClass
    val versions = providers.gradleProperty("minecraftVersions").orElse("1.21.1")
    val offline = providers.gradleProperty("vanillaExtractorOffline").orElse("false")
    args("--versions", versions.get(), "--output", layout.buildDirectory.dir("catalogs").get().asFile.absolutePath)
    if (offline.get().toBoolean()) args("--offline")
}
