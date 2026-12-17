// Adventure is the host's: Paper and Velocity ship it.
dependencies {
    api(project(":core"))
    compileOnly("net.kyori:adventure-api:4.17.0")
    compileOnly("net.kyori:adventure-text-minimessage:4.17.0")
    compileOnly("net.kyori:adventure-text-serializer-plain:4.17.0")
    testImplementation("net.kyori:adventure-api:4.17.0")
    testImplementation("net.kyori:adventure-text-minimessage:4.17.0")
    testImplementation("net.kyori:adventure-text-serializer-plain:4.17.0")
    testImplementation(project(":platform-tck"))
}

// The published Javadoc covers the API only, and fails on any warning.
tasks.named<Javadoc>("javadoc") {
    exclude("fr/traqueur/commands/adventure/internal/**")
    classpath += sourceSets.main.get().output
    (options as StandardJavadocDocletOptions).apply {
        addStringOption("Xdoclint:all", "-quiet")
        addBooleanOption("Werror", true)
    }
}
