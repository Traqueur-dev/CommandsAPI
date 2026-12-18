/**
 * CommandsAPI core: the command model, argument types, requirements and messages, independent of any platform.
 */
module fr.traqueur.commands {
    // PlatformLogger adapts a java.util.logging.Logger, such as a Bukkit plugin's
    requires transitive java.logging;

    exports fr.traqueur.commands;
    exports fr.traqueur.commands.argument;
    exports fr.traqueur.commands.command;
    exports fr.traqueur.commands.description;
    exports fr.traqueur.commands.failure;
    exports fr.traqueur.commands.message;
    exports fr.traqueur.commands.metadata;
    exports fr.traqueur.commands.requirement;
    exports fr.traqueur.commands.spi;
    exports fr.traqueur.commands.suggestion;
}
