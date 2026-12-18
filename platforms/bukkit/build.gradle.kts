// The Paper side of addon-brigadier and addon-adventure: compiled against the Paper API and the addons, packed in
// the same jar, and loaded by reflection only on Paper, when a manager installs an addon. None of them is a
// dependency of the jar.
// It sees the Paper API alone, not the Spigot API of the main code.
val paper: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
}

dependencies {
    api(project(":core"))
    compileOnly("org.spigotmc:spigot-api:26.3-R0.1-SNAPSHOT")
    "paperCompileOnly"(project(":core"))
    "paperCompileOnly"("io.papermc.paper:paper-api:26.3.build.277-stable")
    "paperCompileOnly"(project(":addon-brigadier"))
    "paperCompileOnly"(project(":addon-adventure"))
    "paperCompileOnly"("com.mojang:brigadier:1.0.18")
    testImplementation(paper.output)
    testImplementation(project(":addon-brigadier"))
    testImplementation(project(":addon-adventure"))
    testImplementation("com.mojang:brigadier:1.0.18")
    // The tests run on MockBukkit, which runs on the Paper API: compiled against Spigot 26.3, tested on Paper 26.3.
    testImplementation("io.papermc.paper:paper-api:26.3.build.277-stable")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v26.3:4.134.1") {
        exclude(group = "org.junit.jupiter")
    }
    testImplementation(project(":platform-tck"))
}

tasks.jar { from(paper.output) }
tasks.named<Jar>("sourcesJar") { from(paper.allSource) }

// The Paper API is compiled for Java 25: the bridge is compiled by Java 25, for Java 21.
tasks.named<JavaCompile>(paper.compileJavaTaskName) {
    javaCompiler = javaToolchains.compilerFor { languageVersion = JavaLanguageVersion.of(25) }
    options.release = 21
}
configurations.named(paper.compileClasspathConfigurationName) {
    attributes { attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25) }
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

// The published Javadoc covers the API only, and fails on any warning: it leaves out the internal package.
tasks.named<Javadoc>("javadoc") {
    exclude("fr/traqueur/commands/bukkit/internal/**")
    classpath += sourceSets.main.get().output
    (options as StandardJavadocDocletOptions).apply {
        addStringOption("Xdoclint:all", "-quiet")
        addBooleanOption("Werror", true)
    }
}
