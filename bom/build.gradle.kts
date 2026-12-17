plugins {
    `java-platform`
}

// Aligns the versions of the CommandsAPI modules only: the versions of Spigot, Paper, Velocity,
// JDA and Adventure stay the application's choice.
dependencies {
    constraints {
        api(project(":core"))
        api(project(":platform-bukkit"))
        api(project(":platform-velocity"))
        api(project(":platform-jda"))
        api(project(":platform-tck"))
        api(project(":addon-brigadier"))
        api(project(":addon-annotations"))
        api(project(":addon-adventure"))
    }
}
