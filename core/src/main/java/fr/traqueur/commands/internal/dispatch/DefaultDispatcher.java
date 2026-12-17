package fr.traqueur.commands.internal.dispatch;

import fr.traqueur.commands.command.CommandExecutor;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.description.UsageFormatter;
import fr.traqueur.commands.failure.CommandFailure;
import fr.traqueur.commands.internal.registry.CommandRegistry;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.List;
import java.util.Optional;

/** The pipeline: route, check, read the arguments, run; report any failure. */
public final class DefaultDispatcher<S> implements Dispatcher<S> {

    private final Router<S> router;
    private final AccessPolicy<S> access;
    private final ArgumentReader<S> reader;
    private final SuggestionEngine<S> suggestions;
    private final FailureReporter<S> failures;
    private final ExecutionScheduler scheduler;

    public DefaultDispatcher(CommandRegistry<S> registry, SenderAccess<S> senders, ExecutionScheduler scheduler,
                             FailureReporter<S> failures, PlatformLogger logger) {
        this.router = new Router<>(registry);
        this.access = new AccessPolicy<>(senders);
        this.reader = new ArgumentReader<>(logger);
        this.suggestions = new SuggestionEngine<>(router, access, logger);
        this.failures = failures;
        this.scheduler = scheduler;
    }

    @Override
    public Result dispatch(S sender, CommandInput input) {
        Optional<Route<S>> route = switch (input) {
            case CommandInput.Tokens tokens -> router.route(tokens.label(), tokens.arguments());
            case CommandInput.Named named -> router.follow(named.path());
        };
        if (route.isEmpty()) {
            return reject(sender, new CommandFailure.UnknownCommand(input.label()));
        }
        CommandNode<S> node = route.get().target().node();
        try {
            Optional<CommandFailure> denied = access.check(sender, route.get().chain());
            if (denied.isPresent()) {
                return reject(sender, denied.get());
            }
            if (!node.isExecutable()) {
                return reject(sender, new CommandFailure.Usage(node, UsageFormatter.usage(route.get().path(), node)));
            }
            ArgumentReader.Reading reading = switch (input) {
                case CommandInput.Tokens ignored -> reader.read(sender, route.get());
                case CommandInput.Named named -> reader.read(sender, route.get(), named.arguments());
            };
            return switch (reading) {
                case ArgumentReader.Reading.Failed failed -> reject(sender, failed.failure());
                case ArgumentReader.Reading.Values values -> run(sender, node,
                        new DefaultCommandContext<>(sender, node, route.get().path().getLast(), values.values()));
            };
        } catch (VirtualMachineError e) {
            throw e;
        } catch (Throwable e) {
            // a requirement, a sender access or a renderer threw
            return reject(sender, new CommandFailure.ExecutionFailed(node, FailureReporter.unwrap(e)));
        }
    }

    private Result run(S sender, CommandNode<S> node, DefaultCommandContext<S> context) {
        CommandExecutor<S> executor = node.executor().orElseThrow();
        if (node.isAsync()) {
            scheduler.runAsync(() -> {
                Optional<CommandFailure> failure = execute(node, executor, context);
                failure.ifPresent(found -> failures.report(sender, found));
            });
            return new Result.Accepted(node);
        }
        return execute(node, executor, context)
                .<Result>map(failure -> reject(sender, failure))
                .orElseGet(() -> new Result.Accepted(node));
    }

    private static <S> Optional<CommandFailure> execute(CommandNode<S> node, CommandExecutor<S> executor,
                                                        DefaultCommandContext<S> context) {
        try {
            executor.execute(context);
            return Optional.empty();
        } catch (VirtualMachineError e) {
            throw e;
        } catch (Throwable e) {
            return Optional.of(new CommandFailure.ExecutionFailed(node, FailureReporter.unwrap(e)));
        }
    }

    private Result reject(S sender, CommandFailure failure) {
        failures.report(sender, failure);
        return new Result.Rejected(failure);
    }

    @Override
    public List<Suggestion> suggest(S sender, CommandInput.Tokens input) {
        return suggestions.suggest(sender, input.label(), input.arguments());
    }

    @Override
    public List<Suggestion> suggest(S sender, List<String> path, String parameter, String input) {
        return suggestions.suggest(sender, path, parameter, input);
    }

    @Override
    public boolean isVisible(S sender, List<String> path) {
        return router.follow(path).map(route -> access.isVisible(sender, route.chain())).orElse(false);
    }
}
