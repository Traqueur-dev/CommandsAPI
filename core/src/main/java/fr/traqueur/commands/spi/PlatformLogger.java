package fr.traqueur.commands.spi;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Where the library writes its logs.
 */
public interface PlatformLogger {

    /**
     * Returns a logger that writes to a {@code java.util.logging} logger, such as a Bukkit plugin's.
     *
     * @param logger the logger
     * @return the platform logger
     */
    static PlatformLogger of(Logger logger) {
        Objects.requireNonNull(logger, "logger");
        return new PlatformLogger() {
            @Override
            public void warn(String message) {
                logger.warning(message);
            }

            @Override
            public void error(String message, Throwable cause) {
                logger.log(Level.SEVERE, message, cause);
            }
        };
    }

    /**
     * Logs something wrong that the library can work around.
     *
     * @param message the message
     */
    void warn(String message);

    /**
     * Logs an error.
     *
     * @param message the message
     * @param cause   the exception
     */
    void error(String message, Throwable cause);
}
