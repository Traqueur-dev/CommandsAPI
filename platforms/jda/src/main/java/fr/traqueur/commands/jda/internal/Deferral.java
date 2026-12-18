package fr.traqueur.commands.jda.internal;

/**
 * Defers the answer of the interaction being dispatched, once its command goes asynchronous.
 *
 * <p>Discord waits three seconds for an answer. The listener dispatches on the thread of the event: when the
 * command passes its checks and goes to the pool, the scheduler defers the answer first, so that the command has
 * fifteen minutes to reply.</p>
 */
public final class Deferral {

    private static final ThreadLocal<Runnable> CURRENT = new ThreadLocal<>();

    private Deferral() {
    }

    /**
     * Runs a dispatch, with the deferral of its interaction.
     *
     * @param defer    defers the answer of the interaction
     * @param dispatch the dispatch
     */
    public static void during(Runnable defer, Runnable dispatch) {
        Runnable previous = CURRENT.get();
        CURRENT.set(defer);
        try {
            dispatch.run();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    /** Defers the answer of the interaction being dispatched on this thread, if there is one and only once. */
    public static void deferCurrent() {
        Runnable defer = CURRENT.get();
        if (defer != null) {
            CURRENT.set(() -> {
            });
            defer.run();
        }
    }
}
