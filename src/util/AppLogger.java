package util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

// Configures and provides the shared application logger (writes to file instead of console)
public final class AppLogger {
    private static final Logger LOGGER = Logger.getLogger("rescue");
    private static boolean configured = false;

    // Private constructor to prevent creating instances of this utility class
    private AppLogger() { }

    // Returns the logger, initializing it with the default log file if not already set up
    public static synchronized Logger get() {
        if (!configured) init(Paths.get("logs", "app.log"));
        return LOGGER;
    }

    // Sets up the logger to write to a specific file (falls back to console on error)
    public static synchronized void init(Path file) {
        try {
            for (var h : LOGGER.getHandlers()) { h.close(); LOGGER.removeHandler(h); }
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            FileHandler fh = new FileHandler(file.toString(), true);
            fh.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(fh);
            LOGGER.setUseParentHandlers(false);
            LOGGER.setLevel(Level.ALL);
        } catch (IOException e) {
            LOGGER.setUseParentHandlers(true);   // fall back to console
            System.err.println("Could not open log file: " + e.getMessage());
        }
        configured = true;
    }
}
