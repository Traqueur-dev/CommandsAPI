package fr.traqueur.testplugin;

import fr.traqueur.commands.annotations.Alias;
import fr.traqueur.commands.annotations.Command;
import fr.traqueur.commands.annotations.Default;
import fr.traqueur.commands.annotations.Description;
import fr.traqueur.commands.annotations.Execute;
import fr.traqueur.commands.annotations.Permission;
import fr.traqueur.commands.annotations.Range;
import fr.traqueur.commands.annotations.Subcommand;
import fr.traqueur.commands.annotations.Suggest;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code /warp}: lists the warps; {@code /warp go <name>}, {@code /warp set <name>} for players;
 * {@code /warp admin clear} for the staff. The first parameter of each method is the sender.
 */
@Command("warp")
@Description("Lists the warps")
@Alias("warps")
final class WarpCommand {

    private final Map<String, Location> warps = new ConcurrentHashMap<>();

    @Execute
    void list(CommandSender sender) {
        sender.sendMessage("Warps: " + String.join(", ", warps.keySet()));
    }

    @Subcommand("go")
    void go(Player sender, @Suggest("names") String name) {
        Location warp = warps.get(name);
        if (warp == null) {
            sender.sendMessage("No warp named " + name);
            return;
        }
        sender.teleport(warp);
    }

    @Subcommand("set")
    @Permission("example.warp.set")
    void set(Player sender, String name, @Range(min = 0, max = 10) @Default("0") int cost) {
        warps.put(name, sender.getLocation());
        sender.sendMessage("Warp " + name + " set, cost " + cost);
    }

    @Subcommand("admin clear")
    @Permission("example.warp.admin")
    void clear(CommandSender sender) {
        warps.clear();
        sender.sendMessage("Warps cleared");
    }

    List<String> names(CommandSender sender, String input) {
        return List.copyOf(warps.keySet());
    }
}
