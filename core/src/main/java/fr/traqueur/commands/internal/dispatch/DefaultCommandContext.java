package fr.traqueur.commands.internal.dispatch;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

/** The context of one run of a command. */
record DefaultCommandContext<S>(S sender, CommandNode<S> command, String label, Map<String, Object> values)
        implements CommandContext<S> {

    DefaultCommandContext {
        values = Map.copyOf(values);
    }

    @Override
    public <T> T get(Parameter<T> parameter) {
        return find(parameter).orElseThrow(() -> leftOut(parameter.name()));
    }

    @Override
    public <T> Optional<T> find(Parameter<T> parameter) {
        return this.find(declared(parameter.name()).name());
    }

    @Override
    public <T> T get(String name) {
        return this.<T>find(name).orElseThrow(() -> leftOut(name));
    }

    @Override
    @SuppressWarnings("unchecked") // the value was parsed with the type declared for this name
    public <T> Optional<T> find(String name) {
        Parameter<?> parameter = declared(name);
        Object value = values.get(name);
        return Optional.ofNullable((T) (value != null ? value : parameter.defaultValue().orElse(null)));
    }

    @Override
    public boolean has(String name) {
        declared(name);
        return values.containsKey(name);
    }

    private Parameter<?> declared(String name) {
        return command.parameter(name).orElseThrow(() -> new IllegalArgumentException(
                "The command '" + command.name() + "' has no parameter named '" + name + "'"));
    }

    private NoSuchElementException leftOut(String name) {
        return new NoSuchElementException("The parameter '" + name + "' was left out and has no default value: "
                + "read it with find");
    }
}
