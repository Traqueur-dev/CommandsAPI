// Transitional module, not published: its code moves into platform-bukkit (paper source set)
// and addon-brigadier.
evaluationDependsOn(":core")

dependencies {
    api(project(":core"))
    api(project(":platform-bukkit"))
    api(project(":addon-adventure"))
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    testImplementation("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    // The test helpers of core (fake platform and sender)
    testImplementation(rootProject.project(":core").the<SourceSetContainer>()["test"].output)
}

// The Spigot API platform-bukkit compiles against must not shadow Paper's on the test classpath.
configurations.named("testRuntimeClasspath") { exclude(group = "org.spigotmc", module = "spigot-api") }
configurations.named("testCompileClasspath") { exclude(group = "org.spigotmc", module = "spigot-api") }
