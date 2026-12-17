package fr.traqueur.commands.command;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

/** A context with given values, to run executors in tests. */
record TestContext<S>(S sender, CommandNode<S> command, Map<String, Object> values) implements CommandContext<S> {

    @Override
    public String label() {
        return command.name();
    }

    @Override
    public <T> T get(Parameter<T> parameter) {
        return find(parameter).orElseThrow(NoSuchElementException::new);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> Optional<T> find(Parameter<T> parameter) {
        return Optional.ofNullable((T) values.get(parameter.name())).or(parameter::defaultValue);
    }

    @Override
    public <T> T get(String name) {
        return this.<T>find(name).orElseThrow(NoSuchElementException::new);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> Optional<T> find(String name) {
        return Optional.ofNullable((T) values.get(name));
    }

    @Override
    public boolean has(String name) {
        return values.containsKey(name);
    }
}
