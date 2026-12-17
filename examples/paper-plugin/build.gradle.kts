plugins {
    id("com.gradleup.shadow") version "9.2.2"
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.277-stable")
    implementation(project(":platform-bukkit"))
    implementation(project(":addon-brigadier"))
    implementation(project(":addon-adventure"))
}

// Paper 26.3 runs on Java 25
val java25 = JavaLanguageVersion.of(25)
tasks.withType<JavaCompile>().configureEach {
    javaCompiler = javaToolchains.compilerFor { languageVersion = java25 }
    options.release = java25.asInt()
}
configurations.named("compileClasspath") {
    attributes { attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, java25.asInt()) }
}

tasks.processResources {
    val props = mapOf("version" to version)
    inputs.properties(props)
    filesMatching("plugin.yml") { expand(props) }
}

tasks.shadowJar {
    relocate("fr.traqueur.commands", "fr.traqueur.papertest.api.commands")
}

// ./gradlew :example-paper-plugin:runServer starts a server with the plugin
tasks.runServer {
    minecraftVersion("26.3")
}
