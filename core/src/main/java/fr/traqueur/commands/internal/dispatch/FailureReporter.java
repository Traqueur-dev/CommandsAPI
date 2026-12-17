package fr.traqueur.commands.internal.dispatch;

import fr.traqueur.commands.failure.CommandFailure;
import fr.traqueur.commands.failure.FailureHandler;
import fr.traqueur.commands.internal.message.MessageService;
import fr.traqueur.commands.spi.PlatformLogger;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

/** Logs a failed execution with its cause, and sends the message of every failure. */
public final class FailureReporter<S> {

    private final FailureHandler<S> handler;
    private final MessageService<S> messages;
    private final PlatformLogger logger;

    public FailureReporter(FailureHandler<S> handler, MessageService<S> messages, PlatformLogger logger) {
        this.handler = handler;
        this.messages = messages;
        this.logger = logger;
    }

    public void report(S sender, CommandFailure failure) {
        if (failure instanceof CommandFailure.ExecutionFailed failed) {
            logger.error("The command '" + failed.command().name() + "' threw an exception", failed.cause());
        }
        try {
            handler.handle(sender, failure).ifPresent(message -> messages.send(sender, message));
        } catch (RuntimeException e) {
            logger.error("Could not send the message of " + failure, e);
        }
    }

    /** Returns the exception the command threw, without the exceptions that wrap it. */
    static Throwable unwrap(Throwable thrown) {
        Throwable current = thrown;
        while ((current instanceof InvocationTargetException || current instanceof UndeclaredThrowableException
                || current instanceof CompletionException || current instanceof ExecutionException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }
}
