dependencies {
    api(project(":core"))
    compileOnly("org.spigotmc:spigot-api:1.20.4-R0.1-SNAPSHOT")
    testImplementation("org.spigotmc:spigot-api:1.20.4-R0.1-SNAPSHOT")
    testImplementation(project(":platform-tck"))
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
