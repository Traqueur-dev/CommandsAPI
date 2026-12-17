evaluationDependsOn(":core")

dependencies {
    api(project(":core"))
    compileOnly("net.kyori:adventure-api:4.17.0")
    compileOnly("net.kyori:adventure-text-minimessage:4.17.0")
    testImplementation("net.kyori:adventure-api:4.17.0")
    testImplementation("net.kyori:adventure-text-minimessage:4.17.0")
    testImplementation("net.kyori:adventure-text-serializer-plain:4.17.0")
    // The test helpers of core (fake platform and sender)
    testImplementation(rootProject.project(":core").the<SourceSetContainer>()["test"].output)
}
