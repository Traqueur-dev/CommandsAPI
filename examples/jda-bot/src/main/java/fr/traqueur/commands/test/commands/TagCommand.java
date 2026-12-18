package fr.traqueur.commands.test.commands;

import fr.traqueur.commands.annotations.Arg;
import fr.traqueur.commands.annotations.Command;
import fr.traqueur.commands.annotations.Description;
import fr.traqueur.commands.annotations.Greedy;
import fr.traqueur.commands.annotations.Permission;
import fr.traqueur.commands.annotations.Subcommand;
import fr.traqueur.commands.annotations.Suggest;
import fr.traqueur.commands.jda.GuildSender;
import fr.traqueur.commands.jda.JdaSender;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code /tag show}, {@code /tag create} and {@code /tag delete}: texts saved under a name. On Discord a command
 * with subcommands runs only them, so this one has no {@code @Execute}. The first parameter of each method is the
 * sender; {@code @Suggest} completes the names as they are typed.
 */
@Command("tag")
@Description("Saved texts")
public final class TagCommand {

    private final Map<String, String> tags = new ConcurrentHashMap<>();

    @Subcommand("show")
    @Description("Shows a tag")
    void show(JdaSender sender, @Arg(description = "The name of the tag") @Suggest("names") String name) {
        sender.reply(tags.getOrDefault(name, "No tag named " + name + "."));
    }

    @Subcommand("create")
    @Description("Saves a tag")
    void create(GuildSender sender, @Arg(description = "The name of the tag") String name,
                @Arg(description = "Its text") @Greedy String text) {
        tags.put(name, text);
        sender.reply("Tag " + name + " saved by " + sender.member().getEffectiveName() + ".");
    }

    @Subcommand("delete")
    @Description("Deletes a tag")
    @Permission("MANAGE_MESSAGES")
    void delete(GuildSender sender, @Suggest("names") String name) {
        sender.reply(tags.remove(name) != null ? "Tag " + name + " deleted." : "No tag named " + name + ".");
    }

    List<String> names(JdaSender sender, String input) {
        return tags.keySet().stream().filter(name -> name.startsWith(input)).sorted().toList();
    }
}
