plugins {
    application
}

dependencies {
    implementation(project(":platform-jda"))
    implementation(project(":addon-annotations"))
    implementation("net.dv8tion:JDA:6.1.2") { exclude(module = "opus-java") }
}

// DISCORD_BOT_TOKEN=... ./gradlew :example-jda-bot:run (DISCORD_GUILD_ID to register on one guild)
application {
    mainClass = "fr.traqueur.commands.test.TestBot"
}
