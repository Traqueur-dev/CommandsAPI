package fr.traqueur.commands.spi;

import java.util.Objects;
import java.util.concurrent.Executor;

/**
 * Where asynchronous commands run. A command that is not asynchronous runs on the thread that called the
 * dispatcher.
 */
@FunctionalInterface
public interface ExecutionScheduler {

    /**
     * Returns a scheduler that runs asynchronous commands on an executor.
     *
     * @param executor the executor
     * @return the scheduler
     */
    static ExecutionScheduler of(Executor executor) {
        Objects.requireNonNull(executor, "executor");
        return executor::execute;
    }

    /**
     * Returns a scheduler that runs asynchronous commands on the calling thread, for tests and hosts without
     * a pool.
     *
     * @return the scheduler
     */
    static ExecutionScheduler callerThread() {
        return Runnable::run;
    }

    /**
     * Runs a task off the calling thread.
     *
     * @param task the task
     */
    void runAsync(Runnable task);
}
