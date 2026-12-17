// Brigadier is the host's: Paper and Velocity ship it.
dependencies {
    api(project(":core"))
    compileOnly("com.mojang:brigadier:1.0.18")
    testImplementation("com.mojang:brigadier:1.0.18")
    testImplementation(project(":platform-tck"))
}

// The published Javadoc covers the API only, and fails on any warning.
tasks.named<Javadoc>("javadoc") {
    exclude("fr/traqueur/commands/brigadier/internal/**")
    classpath += sourceSets.main.get().output
    (options as StandardJavadocDocletOptions).apply {
        addStringOption("Xdoclint:all", "-quiet")
        addBooleanOption("Werror", true)
    }
}
