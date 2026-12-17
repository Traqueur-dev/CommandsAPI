plugins {
    id("com.gradleup.shadow") version "9.2.2"
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    implementation(project(":platform-paper"))
}

tasks.processResources {
    val props = mapOf("version" to version)
    inputs.properties(props)
    filesMatching("plugin.yml") { expand(props) }
}

tasks.shadowJar {
    // Paper provides the Spigot API platform-bukkit compiles against
    dependencies { exclude(dependency("org.spigotmc:spigot-api")) }
    relocate("fr.traqueur.commands", "fr.traqueur.papertest.api.commands")
}

// ./gradlew :example-paper-plugin:runServer starts a server with the plugin
tasks.runServer {
    minecraftVersion("1.21.4")
}
