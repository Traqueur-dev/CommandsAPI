evaluationDependsOn(":core")

dependencies {
    api(project(":core"))
    // The test helpers of core (fake platform and sender)
    testImplementation(rootProject.project(":core").the<SourceSetContainer>()["test"].output)
}
