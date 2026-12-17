plugins {
    id("com.gradleup.shadow") version "9.2.2"
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:26.3-R0.1-SNAPSHOT")
    implementation(project(":platform-bukkit"))
}

tasks.processResources {
    val props = mapOf("version" to version)
    inputs.properties(props)
    filesMatching("plugin.yml") { expand(props) }
}

tasks.shadowJar {
    relocate("fr.traqueur.commands", "fr.traqueur.testplugin.api.commands")
}

// ./gradlew :example-bukkit-plugin:runServer starts a server with the plugin
tasks.runServer {
    minecraftVersion("1.21.3")
}
