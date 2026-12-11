plugins {
    java
    id("gg.essential.loom") version "0.10.0.5"
    id("com.github.johnrengelman.shadow") version "7.1.2"
}

group = "com.thirdwick.hypixelrejoin"
version = "1.0.0"

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

loom {
    launchConfigs {
        "client" {
            arg("--tweakClass", "cc.polyfrost.oneconfig.loader.stage0.LaunchWrapperTweaker")
        }
    }
    mixin {
        defaultRefmapName.set("mixins.hypixelrejoin.refmap.json")
    }
    forge {
        mixinConfig("mixins.hypixelrejoin.json")
    }
}

repositories {
    mavenCentral()
    maven("https://repo.polyfrost.org/releases")
}

val shadowImpl: Configuration by configurations.creating {
    configurations.implementation.get().extendsFrom(this)
}

dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    forge("net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")

    compileOnly("cc.polyfrost:oneconfig-1.8.9-forge:0.2.2-alpha230")
    compileOnly("org.spongepowered:mixin:0.7.11-SNAPSHOT")
    shadowImpl("cc.polyfrost:oneconfig-wrapper-launchwrapper:1.0.0-beta17")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.withType<Jar> {
    archiveBaseName.set("hypixel-rejoin")
    manifest.attributes(
        "ModSide" to "CLIENT",
        "TweakOrder" to "0",
        "ForceLoadAsMod" to "true",
        "FMLCorePluginContainsFMLMod" to "true",
        "MixinConfigs" to "mixins.hypixelrejoin.json",
        "TweakClass" to "cc.polyfrost.oneconfig.loader.stage0.LaunchWrapperTweaker"
    )
}

tasks.shadowJar {
    archiveClassifier.set("all-dev")
    configurations = listOf(shadowImpl)
}

val remapJar by tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar") {
    archiveClassifier.set("all")
    from(tasks.shadowJar)
    input.set(tasks.shadowJar.get().archiveFile)
}

tasks.assemble.get().dependsOn(remapJar)
