dependencies {
    api(project(":core"))
    compileOnly("com.velocitypowered:velocity-api:4.4.1")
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
listOf("compileClasspath", "testCompileClasspath", "testRuntimeClasspath").forEach {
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
