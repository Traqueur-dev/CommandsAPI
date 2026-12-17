plugins {
    id("me.champeau.jmh") version "0.7.3"
}

dependencies {
    jmh("org.openjdk.jmh:jmh-core:1.37")
    jmh("org.openjdk.jmh:jmh-generator-annprocess:1.37")
}

// The published Javadoc covers the 6.0 API only, and fails on any warning. It leaves out
// fr.traqueur.commands.internal (not exported) and the 5.x packages (api, impl), removed once every
// platform uses the 6.0 model; it reads their compiled classes for the references the public classes make.
tasks.named<Javadoc>("javadoc") {
    exclude("fr/traqueur/commands/internal/**", "fr/traqueur/commands/api/**", "fr/traqueur/commands/impl/**")
    val classes = sourceSets.main.get().output.classesDirs
    inputs.files(classes)
    val options = options as StandardJavadocDocletOptions
    // Replaces the -Xdoclint:none the 5.x modules still use
    options.addStringOption("Xdoclint:all", "-quiet")
    options.addBooleanOption("Werror", true)
    doFirst {
        options.addStringOption("-patch-module", "fr.traqueur.commands=${classes.asPath}")
    }
}
