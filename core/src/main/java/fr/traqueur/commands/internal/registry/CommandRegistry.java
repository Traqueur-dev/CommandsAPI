package fr.traqueur.commands.internal.registry;

import fr.traqueur.commands.spi.CommandRegistrar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The registered root commands, published as an immutable snapshot: readers never lock, writers replace the
 * whole snapshot under a lock.
 */
public final class CommandRegistry<S> {

    private final AtomicReference<Snapshot<S>> snapshot = new AtomicReference<>(Snapshot.empty());
    private final Object writeLock = new Object();

    public Snapshot<S> snapshot() {
        return snapshot.get();
    }

    /**
     * Adds a root command after checking its labels, then registers it with the host.
     *
     * @throws IllegalStateException if a label is already used by another root command
     */
    public void add(BoundCommand<S> command, java.util.function.Function<BoundCommand<S>, CommandRegistrar.Registration> host) {
        synchronized (writeLock) {
            Snapshot<S> current = snapshot.get();
            for (String label : command.node().labels()) {
                Entry<S> owner = current.byLabel.get(key(label));
                if (owner != null) {
                    throw new IllegalStateException("The label '" + label + "' of the command '" + command.node().name()
                            + "' is already used by the command '" + owner.command().node().name()
                            + "': unregister it first, or replace it");
                }
            }
            CommandRegistrar.Registration registration = host.apply(command);
            snapshot.set(current.with(new Entry<>(command, registration)));
        }
    }

    /** Removes a root command by name, and undoes its registration with the host. */
    public Optional<BoundCommand<S>> remove(String name) {
        synchronized (writeLock) {
            Snapshot<S> current = snapshot.get();
            Optional<Entry<S>> entry = current.entries.stream()
                    .filter(candidate -> candidate.command().node().name().equalsIgnoreCase(name))
                    .findFirst();
            entry.ifPresent(found -> {
                snapshot.set(current.without(found));
                found.registration().unregister();
            });
            return entry.map(Entry::command);
        }
    }

    /** Removes every root command, in the reverse order of registration. */
    public List<BoundCommand<S>> clear() {
        synchronized (writeLock) {
            Snapshot<S> current = snapshot.getAndSet(Snapshot.empty());
            List<Entry<S>> entries = new ArrayList<>(current.entries);
            java.util.Collections.reverse(entries);
            entries.forEach(entry -> entry.registration().unregister());
            return entries.stream().map(Entry::command).toList();
        }
    }

    private static String key(String label) {
        return label.toLowerCase(Locale.ROOT);
    }

    private record Entry<S>(BoundCommand<S> command, CommandRegistrar.Registration registration) {
    }

    /** The root commands at one moment. */
    public static final class Snapshot<S> {

        private final List<Entry<S>> entries;
        private final Map<String, Entry<S>> byLabel;

        private Snapshot(List<Entry<S>> entries) {
            this.entries = List.copyOf(entries);
            Map<String, Entry<S>> labels = new LinkedHashMap<>();
            for (Entry<S> entry : entries) {
                entry.command().node().labels().forEach(label -> labels.put(key(label), entry));
            }
            this.byLabel = Map.copyOf(labels);
        }

        static <S> Snapshot<S> empty() {
            return new Snapshot<>(List.of());
        }

        Snapshot<S> with(Entry<S> entry) {
            List<Entry<S>> copy = new ArrayList<>(entries);
            copy.add(entry);
            return new Snapshot<>(copy);
        }

        Snapshot<S> without(Entry<S> entry) {
            List<Entry<S>> copy = new ArrayList<>(entries);
            copy.remove(entry);
            return new Snapshot<>(copy);
        }

        public Optional<BoundCommand<S>> find(String label) {
            return Optional.ofNullable(byLabel.get(key(label))).map(Entry::command);
        }

        public List<BoundCommand<S>> roots() {
            return entries.stream().map(Entry::command).toList();
        }
    }
}
