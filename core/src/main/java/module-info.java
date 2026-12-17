/**
 * CommandsAPI core: the command model, argument types, requirements and messages, independent of any platform.
 */
module fr.traqueur.commands {
    // The 5.x API exposes java.util.logging.Logger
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

    // 5.x API, used by the platforms until they move to the 6.0 model, then removed
    exports fr.traqueur.commands.api;
    exports fr.traqueur.commands.api.arguments;
    exports fr.traqueur.commands.api.description;
    exports fr.traqueur.commands.api.exceptions;
    exports fr.traqueur.commands.api.logging;
    exports fr.traqueur.commands.api.models;
    exports fr.traqueur.commands.api.models.collections;
    exports fr.traqueur.commands.api.parsing;
    exports fr.traqueur.commands.api.requirements;
    exports fr.traqueur.commands.api.resolver;
    exports fr.traqueur.commands.api.utils;
    exports fr.traqueur.commands.impl.arguments;
    exports fr.traqueur.commands.impl.logging;
    exports fr.traqueur.commands.impl.parsing;
}
