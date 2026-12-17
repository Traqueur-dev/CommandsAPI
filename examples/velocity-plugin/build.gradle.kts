plugins {
    id("com.gradleup.shadow") version "9.2.2"
    id("xyz.jpenilla.run-velocity") version "3.0.2"
}

dependencies {
    compileOnly("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")
    annotationProcessor("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")
    implementation(project(":platform-velocity"))
    implementation(project(":addon-annotations"))
}

// BuildConstants.VERSION, filled in before compilation
val generateTemplates = tasks.register<Copy>("generateTemplates") {
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    from(file("src/main/templates"))
    into(layout.buildDirectory.dir("generated/sources/templates"))
    expand(props)
}
sourceSets.main { java.srcDir(generateTemplates.map { it.outputs }) }

tasks.shadowJar {
    relocate("fr.traqueur.commands", "fr.traqueur.velocityTestPlugin.api.commands")
}

// ./gradlew :example-velocity-plugin:runVelocity starts a proxy with the plugin
tasks.runVelocity {
    velocityVersion("3.4.0-SNAPSHOT")
}
