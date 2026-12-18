plugins {
    id("me.champeau.jmh") version "0.7.3"
}

dependencies {
    jmh("org.openjdk.jmh:jmh-core:1.37")
    jmh("org.openjdk.jmh:jmh-generator-annprocess:1.37")
}

// The published Javadoc covers the API only: it leaves out fr.traqueur.commands.internal (not exported),
// and reads its compiled classes for the references the public classes make.
tasks.named<Javadoc>("javadoc") {
    exclude("fr/traqueur/commands/internal/**")
    val classes = sourceSets.main.get().output.classesDirs
    inputs.files(classes)
    val options = options as StandardJavadocDocletOptions
    doFirst {
        options.addStringOption("-patch-module", "fr.traqueur.commands=${classes.asPath}")
    }
}
