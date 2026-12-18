package fr.traqueur.commands.bukkit;

import org.bukkit.command.CommandSender;
import org.mockbukkit.mockbukkit.command.MessageTarget;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The messages each MockBukkit sender received, kept once read. */
final class Inbox {

    private final Map<CommandSender, List<String>> received = new HashMap<>();

    List<String> of(CommandSender sender) {
        List<String> messages = received.computeIfAbsent(sender, ignored -> new ArrayList<>());
        MessageTarget target = (MessageTarget) sender;
        for (String message = target.nextMessage(); message != null; message = target.nextMessage()) {
            messages.add(message);
        }
        return List.copyOf(messages);
    }
}
