dependencies {
    api(project(":core"))
    compileOnly("net.dv8tion:JDA:6.1.2") { exclude(module = "opus-java") }
    testImplementation("net.dv8tion:JDA:6.1.2") { exclude(module = "opus-java") }
    // OptionMapping takes the resolved entities in a map of Trove, a runtime dependency of JDA
    testImplementation("net.sf.trove4j:core:3.1.0")
    testImplementation(project(":platform-tck"))
}

// The published Javadoc covers the API only, and fails on any warning.
tasks.named<Javadoc>("javadoc") {
    exclude("fr/traqueur/commands/jda/internal/**")
    classpath += sourceSets.main.get().output
    (options as StandardJavadocDocletOptions).apply {
        addStringOption("Xdoclint:all", "-quiet")
        addBooleanOption("Werror", true)
    }
}
