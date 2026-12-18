plugins {
    application
}

dependencies {
    implementation(project(":platform-jda"))
    implementation(project(":addon-annotations"))
    implementation("net.dv8tion:JDA:6.1.2") { exclude(module = "opus-java") }
}

// The annotated methods name their arguments by their Java names
tasks.withType<JavaCompile>().configureEach { options.compilerArgs.add("-parameters") }

// DISCORD_BOT_TOKEN=... ./gradlew :example-jda-bot:run (DISCORD_GUILD_ID to register on one guild)
application {
    mainClass = "fr.traqueur.commands.test.TestBot"
}
