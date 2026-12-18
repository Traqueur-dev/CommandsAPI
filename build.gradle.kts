import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavaPlatform
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import com.vanniktech.maven.publish.SourcesJar
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    // check and build on the root project, which runs the architecture check
    base
    id("com.vanniktech.maven.publish") version "0.37.0" apply false
}

// Published modules: Gradle project name (the artifactId) -> description.
val publishedModules = mapOf(
    "core" to "Platform-independent command framework: command tree, typed arguments, requirements, " +
            "suggestions and messages (core)",
    "platform-bukkit" to "CommandsAPI platform for Bukkit, Spigot and Paper servers",
    "platform-velocity" to "CommandsAPI platform for Velocity proxies",
    "platform-jda" to "CommandsAPI platform for Discord slash commands (JDA)",
    "platform-tck" to "The test suite every CommandsAPI platform must pass (JUnit)",
    "addon-brigadier" to "CommandsAPI addon: register the commands as Brigadier nodes",
    "addon-annotations" to "CommandsAPI addon: write commands as annotated methods",
    "addon-adventure" to "CommandsAPI addon: render messages as Adventure components",
    "bom" to "CommandsAPI Bill of Materials: aligns the versions of the CommandsAPI modules",
)

allprojects {
    group = "dev.traqueur.commands"
    version = property("version") as String

    repositories {
        mavenCentral()
        maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/") {
            name = "spigotmc"
            mavenContent { includeGroupAndSubgroups("org.spigotmc"); includeGroup("org.bukkit") }
        }
        maven("https://repo.papermc.io/repository/maven-public/") {
            name = "papermc"
        }
    }
}

configure(subprojects.filter { it.name != "bom" }) {

    apply(plugin = "java-library")

    // Bytecode and API level of Java 21, whatever JDK runs the build (the CI also builds on 25).
    tasks.withType<JavaCompile>().configureEach {
        options.release = 21
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-processing", "-Xlint:-serial"))
    }

    tasks.withType<Javadoc>().configureEach {
        options.encoding = "UTF-8"
        // Every published module documents its whole API: any Javadoc warning fails the build
        (options as StandardJavadocDocletOptions).apply {
            addStringOption("Xdoclint:all", "-quiet")
            addBooleanOption("Werror", true)
        }
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        // Mockito attaches its agent at run time
        jvmArgs("-XX:+EnableDynamicAgentLoading")
        testLogging {
            events("passed", "skipped", "failed")
            exceptionFormat = TestExceptionFormat.FULL
            showExceptions = true
            showCauses = true
            showStackTraces = true
        }
    }

    dependencies {
        "testImplementation"("org.junit.jupiter:junit-jupiter:5.13.4")
        "testImplementation"("org.mockito:mockito-core:5.20.0")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher:1.13.4")
    }
}

// The examples are documentation, not artifacts: compiled by every build, never published.
configure(subprojects.filter { it.name.startsWith("example-") }) {
    tasks.withType<Javadoc>().configureEach { enabled = false }
}

configure(subprojects.filter { it.name in publishedModules }) {
    apply(plugin = "com.vanniktech.maven.publish")

    tasks.withType<Jar>().configureEach {
        manifest {
            attributes("Implementation-Version" to project.version.toString())
        }
    }

    // Maven Central (Central Portal) and the POM, for every published module.
    // Credentials and signing key come from Gradle properties, in the CI from the environment:
    // ORG_GRADLE_PROJECT_mavenCentralUsername, ORG_GRADLE_PROJECT_mavenCentralPassword,
    // ORG_GRADLE_PROJECT_signingInMemoryKey, ORG_GRADLE_PROJECT_signingInMemoryKeyPassword.
    val summary = publishedModules.getValue(project.name)
    configure<MavenPublishBaseExtension> {
        // The bom applies java-platform in its own script, after this block runs
        plugins.withId("java-platform") {
            configure(JavaPlatform())
        }
        plugins.withId("java-library") {
            configure(JavaLibrary(javadocJar = JavadocJar.Javadoc(), sourcesJar = SourcesJar.Sources()))
        }

        coordinates(project.group.toString(), project.name, project.version.toString())
        publishToMavenCentral()
        // Signed when a key is given: always in the release workflow, never needed for a local build
        if (providers.gradleProperty("signingInMemoryKey").isPresent) {
            signAllPublications()
        }

        pom {
            name.set(project.name)
            description.set(summary)
            inceptionYear.set("2024")
            url.set("https://github.com/Traqueur-dev/CommandsAPI")
            licenses {
                license {
                    name.set("MIT License")
                    url.set("https://opensource.org/licenses/MIT")
                    distribution.set("repo")
                }
            }
            developers {
                developer {
                    id.set("traqueur")
                    name.set("Traqueur")
                    url.set("https://github.com/Traqueur-dev")
                }
            }
            scm {
                connection.set("scm:git:git://github.com/Traqueur-dev/CommandsAPI.git")
                developerConnection.set("scm:git:ssh://git@github.com/Traqueur-dev/CommandsAPI.git")
                url.set("https://github.com/Traqueur-dev/CommandsAPI")
            }
            issueManagement {
                system.set("GitHub")
                url.set("https://github.com/Traqueur-dev/CommandsAPI/issues")
            }
        }
    }
}

// Dependency rules between modules, checked by every build:
// - core depends on no other module;
// - an addon depends on core only, never on a platform;
// - a platform depends on core and on addons, never on another platform;
// - nothing depends on an example.
// A class-level check (host APIs, internal packages) comes with the 6.0 core.
/** What a module is, read from its name; the rules above say what each kind may depend on. */
enum class ModuleKind { CORE, BOM, PLATFORM, ADDON, EXAMPLE, UNKNOWN }

/** The kind of the module named [name]: core, bom, platform-*, addon-* or example-*. */
fun moduleKind(name: String) = when {
    name == "core" -> ModuleKind.CORE
    name == "bom" -> ModuleKind.BOM
    name.startsWith("platform-") -> ModuleKind.PLATFORM
    name.startsWith("addon-") -> ModuleKind.ADDON
    name.startsWith("example-") -> ModuleKind.EXAMPLE
    else -> ModuleKind.UNKNOWN
}

/** Whether a module of kind [from] may depend on a module of kind [to]. */
fun mayDependOn(from: ModuleKind, to: ModuleKind) = when (from) {
    ModuleKind.ADDON -> to == ModuleKind.CORE
    ModuleKind.PLATFORM -> to == ModuleKind.CORE || to == ModuleKind.ADDON
    ModuleKind.EXAMPLE -> to != ModuleKind.EXAMPLE
    else -> false
}

/** The modules [project] depends on, in every source set but the tests, such as the paper source set of platform-bukkit. */
fun moduleDependencies(project: Project): List<String> = project.configurations
    .filter { conf ->
        !conf.name.startsWith("test") &&
            listOf("api", "implementation", "compileOnly", "runtimeOnly").any { conf.name.equals(it, ignoreCase = true) || conf.name.endsWith(it.replaceFirstChar(Char::uppercase)) }
    }
    .flatMap { it.dependencies.withType<ProjectDependency>() }
    .map { it.path.removePrefix(":") }
    .distinct()

val architectureViolations = mutableListOf<String>()
gradle.projectsEvaluated {
    subprojects.forEach { from ->
        val fromKind = moduleKind(from.name)
        if (fromKind == ModuleKind.UNKNOWN) {
            architectureViolations += ":${from.name} is neither core, a platform, an addon, an example nor the bom"
        }
        if (fromKind != ModuleKind.BOM) {
            moduleDependencies(from).forEach { to ->
                val toKind = moduleKind(to)
                if (!mayDependOn(fromKind, toKind)) {
                    architectureViolations += ":${from.name} (${fromKind.name.lowercase()}) must not depend on :$to (${toKind.name.lowercase()})"
                }
            }
        }
    }
}

val checkArchitecture = tasks.register("checkArchitecture") {
    description = "Checks the dependency rules between core, platforms, addons and examples."
    group = "verification"
    val violations = architectureViolations
    doLast {
        if (violations.isNotEmpty()) {
            throw GradleException("Module dependency rules broken:\n  " + violations.joinToString("\n  "))
        }
    }
}

tasks.named("check") {
    dependsOn(checkArchitecture)
}
