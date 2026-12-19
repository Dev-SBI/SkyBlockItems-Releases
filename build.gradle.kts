plugins {
    id("net.fabricmc.fabric-loom")
    kotlin("jvm")
}

val minecraft_version: String by project
val fabric_loader_version: String by project
val fabric_api_version: String by project
val fabric_kotlin_version: String by project
val rei_version: String by project
val neurepoparser_version: String by project

kotlin {
    jvmToolchain(25)
}

base {
    archivesName.set(project.property("archives_base_name") as String)
}

repositories {
    mavenCentral()
    maven("https://maven.shedaniel.me")
    maven("https://repo.nea.moe/releases")
    maven("https://maven.architectury.dev/")
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    implementation("net.fabricmc:fabric-loader:$fabric_loader_version")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabric_api_version")
    implementation("net.fabricmc:fabric-language-kotlin:$fabric_kotlin_version")
    implementation("me.shedaniel:RoughlyEnoughItems-fabric:$rei_version")
    implementation("me.shedaniel.cloth:basic-math:0.6.1")
    implementation("dev.architectury:architectury-fabric:21.0.2")
    implementation("moe.nea:neurepoparser:$neurepoparser_version")
    include("moe.nea:neurepoparser:$neurepoparser_version")
}
