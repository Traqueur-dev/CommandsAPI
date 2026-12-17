dependencies {
    api(project(":core"))
    compileOnly("org.spigotmc:spigot-api:26.3-R0.1-SNAPSHOT")
    // The tests run on MockBukkit, which runs on the Paper API: compiled against Spigot 26.3, tested on Paper 26.3.
    testImplementation("io.papermc.paper:paper-api:26.3.build.277-stable")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v26.3:4.134.1") {
        exclude(group = "org.junit.jupiter")
    }
    testImplementation(project(":platform-tck"))
}

// The platform runs on Java 21 servers (1.20.5 and later), but Paper 26.3 and MockBukkit need Java 25:
// only the tests compile and run on it.
val testJava = JavaLanguageVersion.of(25)
tasks.named<JavaCompile>("compileTestJava") {
    javaCompiler = javaToolchains.compilerFor { languageVersion = testJava }
    options.release = testJava.asInt()
}
tasks.named<Test>("test") {
    javaLauncher = javaToolchains.launcherFor { languageVersion = testJava }
}
listOf("testCompileClasspath", "testRuntimeClasspath").forEach {
    configurations.named(it) {
        attributes { attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, testJava.asInt()) }
    }
}

// The published Javadoc covers the 6.0 API only, and fails on any warning. It leaves out the internal package
// and the 5.x package (spigot), removed once Paper and the examples use the 6.0 model.
tasks.named<Javadoc>("javadoc") {
    exclude("fr/traqueur/commands/bukkit/internal/**", "fr/traqueur/commands/spigot/**")
    classpath += sourceSets.main.get().output
    (options as StandardJavadocDocletOptions).apply {
        addStringOption("Xdoclint:all", "-quiet")
        addBooleanOption("Werror", true)
    }
}
