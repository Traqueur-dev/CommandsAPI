// The Velocity bridge of addon-brigadier: compiled against the addon, packed in the same jar, and loaded by
// reflection when a manager installs the addon. The addon is not a dependency of the jar.
val brigadier: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
}
// The same for addon-adventure: the command sources are audiences.
val adventure: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
}

dependencies {
    api(project(":core"))
    compileOnly("com.velocitypowered:velocity-api:4.4.1")
    "brigadierCompileOnly"(project(":addon-brigadier"))
    "adventureCompileOnly"(project(":addon-adventure"))
    // The tests run the addon on the Brigadier of Velocity (its fork), not on Mojang's
    testImplementation(brigadier.output)
    testImplementation(project(":addon-brigadier"))
    testImplementation(adventure.output)
    testImplementation(project(":addon-adventure"))
    testImplementation("com.velocitypowered:velocity-api:4.4.1")
    testImplementation(project(":platform-tck"))
}

// The platform runs on Java 21 proxies (Velocity 3.3 and later), but the Velocity 4.4 API is built for Java 25:
// the module compiles with a Java 25 compiler for Java 21, and its tests compile and run on Java 25.
val java25 = JavaLanguageVersion.of(25)
tasks.withType<JavaCompile>().configureEach {
    javaCompiler = javaToolchains.compilerFor { languageVersion = java25 }
}
tasks.named<JavaCompile>("compileTestJava") {
    options.release = java25.asInt()
}
tasks.named<Test>("test") {
    javaLauncher = javaToolchains.launcherFor { languageVersion = java25 }
}
tasks.named<Javadoc>("javadoc") {
    javadocTool = javaToolchains.javadocToolFor { languageVersion = java25 }
}
tasks.jar { from(brigadier.output, adventure.output) }
tasks.named<Jar>("sourcesJar") { from(brigadier.allSource, adventure.allSource) }

listOf("compileClasspath", brigadier.compileClasspathConfigurationName, adventure.compileClasspathConfigurationName, "testCompileClasspath", "testRuntimeClasspath").forEach {
    configurations.named(it) {
        attributes { attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, java25.asInt()) }
    }
}

// The published Javadoc covers the API only, and fails on any warning.
tasks.named<Javadoc>("javadoc") {
    exclude("fr/traqueur/commands/velocity/internal/**")
    classpath += sourceSets.main.get().output
    (options as StandardJavadocDocletOptions).apply {
        addStringOption("Xdoclint:all", "-quiet")
        addBooleanOption("Werror", true)
    }
}
