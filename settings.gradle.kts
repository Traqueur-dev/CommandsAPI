rootProject.name = "CommandsAPI"

pluginManagement {
    repositories {
        // The publishing plugin is on Maven Central too: try it first.
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    // Downloads a JDK a toolchain asks for when none is installed (the Bukkit tests run on Java 25).
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// The Gradle project name is the published artifactId: dev.traqueur.commands:<name>.
fun module(name: String, dir: String) {
    include(name)
    project(":$name").projectDir = file(dir)
}

module("core", "core")

module("platform-bukkit", "platforms/bukkit")
module("platform-velocity", "platforms/velocity")
module("platform-jda", "platforms/jda")
module("platform-tck", "platforms/tck")
// Transitional: the Paper code moves into platform-bukkit (paper source set) and addon-brigadier.
module("platform-paper", "platforms/paper")

module("addon-brigadier", "addons/brigadier")
module("addon-annotations", "addons/annotations")
module("addon-adventure", "addons/adventure")

module("bom", "bom")

// Not published: example plugins and bot, compiled by every build.
module("example-bukkit-plugin", "examples/bukkit-plugin")
module("example-paper-plugin", "examples/paper-plugin")
module("example-velocity-plugin", "examples/velocity-plugin")
module("example-jda-bot", "examples/jda-bot")
