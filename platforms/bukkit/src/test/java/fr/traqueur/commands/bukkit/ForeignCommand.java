package fr.traqueur.commands.bukkit;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.mockbukkit.mockbukkit.ServerMock;

/** A command of another plugin, registered as {@code /<label>} and {@code /other:<label>}. */
final class ForeignCommand extends Command {

    private ForeignCommand(String label) {
        super(label);
    }

    static Command register(ServerMock server, String label) {
        ForeignCommand command = new ForeignCommand(label);
        server.getCommandMap().register("other", command);
        return command;
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        return true;
    }
}
