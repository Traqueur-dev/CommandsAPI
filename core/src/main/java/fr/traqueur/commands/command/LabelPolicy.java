package fr.traqueur.commands.command;

/**
 * What happens when the label of a command is already used by another plugin or by the host.
 */
public enum LabelPolicy {

    /**
     * The existing command keeps the label; the platform makes this one reachable another way when it can,
     * such as {@code /plugin:label} on Bukkit.
     */
    KEEP_EXISTING,

    /**
     * This command takes the label. The library gives it back to the previous command when this one is
     * unregistered.
     */
    TAKE_OVER
}
