plugins {
    id("com.gradleup.shadow") version "9.2.2"
    id("xyz.jpenilla.run-velocity") version "3.0.2"
}

dependencies {
    compileOnly("com.velocitypowered:velocity-api:4.4.1")
    annotationProcessor("com.velocitypowered:velocity-api:4.4.1")
    implementation(project(":platform-velocity"))
    implementation(project(":addon-brigadier"))
}

// Velocity 4.4 runs on Java 25
val java25 = JavaLanguageVersion.of(25)
tasks.withType<JavaCompile>().configureEach {
    javaCompiler = javaToolchains.compilerFor { languageVersion = java25 }
    options.release = java25.asInt()
}
listOf("compileClasspath", "annotationProcessor").forEach {
    configurations.named(it) {
        attributes { attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, java25.asInt()) }
    }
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
    velocityVersion("4.4.1")
}
