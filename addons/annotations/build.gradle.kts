dependencies {
    api(project(":core"))
}

// The tests name the arguments by their Java names
tasks.named<JavaCompile>("compileTestJava") { options.compilerArgs.add("-parameters") }

// The published Javadoc covers the API only, and fails on any warning.
tasks.named<Javadoc>("javadoc") {
    exclude("fr/traqueur/commands/annotations/internal/**")
    (options as StandardJavadocDocletOptions).apply {
        addStringOption("Xdoclint:all", "-quiet")
        addBooleanOption("Werror", true)
    }
}
