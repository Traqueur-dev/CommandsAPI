package fr.traqueur.commands.annotations.internal;

import fr.traqueur.commands.annotations.Alias;
import fr.traqueur.commands.annotations.Async;
import fr.traqueur.commands.annotations.Description;
import fr.traqueur.commands.annotations.ParameterInjector;
import fr.traqueur.commands.annotations.Permission;
import fr.traqueur.commands.annotations.Requires;
import fr.traqueur.commands.annotations.TakeOver;
import fr.traqueur.commands.annotations.Usage;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.CommandBuilder;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.requirement.Requirement;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the command of a scanned class with the builder of the core: one annotation is one call of the builder.
 *
 * @param <S> the type of the sender
 */
public final class NodeAssembler<S> {

    private final ParameterBinder<S> binder;
    private final Map<Class<?>, Requirement<S>> requirements;

    /**
     * Creates the assembler.
     *
     * @param senderType   the sender type of the platform
     * @param types        the argument types of the manager
     * @param requirements the requirement instances the plugin gave, by class
     * @param injectors    the injectors the plugin gave, by type
     */
    public NodeAssembler(Class<S> senderType, ArgumentTypeRegistry<S> types, Map<Class<?>, Requirement<S>> requirements,
                         Map<Class<?>, ParameterInjector<S, ?>> injectors) {
        this.binder = new ParameterBinder<>(senderType, types, injectors);
        this.requirements = requirements;
    }

    /**
     * Builds a root command.
     *
     * @param command the scanned command
     * @return the command
     */
    public CommandNode<S> assemble(ScannedCommand command) {
        CommandBuilder<S> root = Command.named(command.name());
        configure(root, command.declaration(), command.name());
        if (command.declaration().isAnnotationPresent(TakeOver.class)) {
            root.takeOverLabel();
        }
        Group group = new Group();
        command.subcommands().forEach((path, method) -> group.add(path, method));
        if (command.execute() != null) {
            if (command.execute() != command.declaration() && command.execute().isAnnotationPresent(Async.class)) {
                root.async();
            }
            execute(root, command.execute(), command.instance(), command.name(), !group.children.isEmpty());
        }
        group.children.forEach((name, child) -> root.subcommand(build(name, child, command.instance(), command.name())));
        return root.build();
    }

    private CommandBuilder<S> build(String name, Group group, Object instance, String parentPath) {
        String path = parentPath + " " + name;
        CommandBuilder<S> builder = Command.named(name);
        if (group.method != null) {
            configure(builder, group.method, path);
            execute(builder, group.method, instance, path, !group.children.isEmpty());
        }
        group.children.forEach((childName, child) -> builder.subcommand(build(childName, child, instance, path)));
        return builder;
    }

    private void execute(CommandBuilder<S> builder, Method method, Object instance, String path, boolean hasSubcommands) {
        Binding<S> binding = binder.bind(method, instance, path);
        if (binding.senderType() != null) {
            if (hasSubcommands) {
                throw AnnotationError.of(path, method, "the sender " + binding.senderType().getSimpleName()
                        + " would also restrict the subcommands: take the sender type of the platform, or move this"
                        + " method to a subcommand");
            }
            builder.senderType(binding.senderType());
        }
        binding.parameters().forEach(builder::argument);
        binding.suggestions().forEach(builder::suggests);
        MethodInvoker invoker = MethodInvoker.of(method, instance, path);
        builder.executes(context -> invoker.invoke(binding.arguments(context)));
    }

    private void configure(CommandBuilder<S> builder, AnnotatedElement element, String path) {
        Description description = element.getAnnotation(Description.class);
        if (description != null) {
            builder.description(description.value());
        }
        Permission permission = element.getAnnotation(Permission.class);
        if (permission != null) {
            builder.permission(permission.value());
        }
        Alias alias = element.getAnnotation(Alias.class);
        if (alias != null) {
            builder.aliases(alias.value());
        }
        Usage usage = element.getAnnotation(Usage.class);
        if (usage != null) {
            builder.usage(usage.value());
        }
        Requires requires = element.getAnnotation(Requires.class);
        if (requires != null) {
            for (Class<?> type : requires.value()) {
                builder.requires(requirement(type, element, path));
            }
        }
        if (element.isAnnotationPresent(Async.class)) {
            builder.async();
        }
    }

    @SuppressWarnings("unchecked")
    private Requirement<S> requirement(Class<?> type, AnnotatedElement element, String path) {
        Requirement<S> given = requirements.get(type);
        if (given != null) {
            return given;
        }
        try {
            Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            return (Requirement<S>) constructor.newInstance();
        } catch (ReflectiveOperationException | RuntimeException e) {
            String problem = "@Requires(" + type.getSimpleName() + ".class) cannot be created: give an instance with"
                    + " Annotations#requirement, or a constructor without arguments";
            throw element instanceof Method method ? AnnotationError.of(path, method, problem)
                    : AnnotationError.of(path, (Class<?>) element, problem);
        }
    }

    /** The subcommands by path, as a tree: a path no method runs is a group of subcommands. */
    private static final class Group {
        private Method method;
        private final Map<String, Group> children = new LinkedHashMap<>();

        void add(List<String> path, Method method) {
            Group group = this;
            for (String name : path) {
                group = group.children.computeIfAbsent(name, ignored -> new Group());
            }
            group.method = method;
        }
    }
}
