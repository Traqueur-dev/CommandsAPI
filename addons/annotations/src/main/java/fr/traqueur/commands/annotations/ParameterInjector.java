package fr.traqueur.commands.annotations;

import fr.traqueur.commands.command.CommandContext;

/**
 * Gives the methods a value of the plugin's own: a service, the sender's profile, its locale.
 *
 * @param <S> the type of the sender
 * @param <T> the type of the value
 */
@FunctionalInterface
public interface ParameterInjector<S, T> {

    /**
     * Returns the value for a run of a command.
     *
     * @param context the context of the run
     * @return the value
     * @throws Exception if the value cannot be given: the command fails as when its method throws
     */
    T inject(CommandContext<S> context) throws Exception;
}
