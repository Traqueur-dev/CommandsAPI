// The test suite every platform must pass, published so that a platform written elsewhere can run it too.
dependencies {
    api(project(":core"))
    api("org.junit.jupiter:junit-jupiter-api:5.13.4")
}

// The suite is abstract: it runs here on an in-memory platform (src/test).
tasks.named<Javadoc>("javadoc") {
    (options as StandardJavadocDocletOptions).apply {
        addStringOption("Xdoclint:all", "-quiet")
        addBooleanOption("Werror", true)
    }
}
