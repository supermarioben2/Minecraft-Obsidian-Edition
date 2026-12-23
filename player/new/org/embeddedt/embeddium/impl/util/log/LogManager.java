package org.embeddedt.embeddium.impl.util.log;

/**
 * Obsidian Edition: Minecraft 1.6.4 has no Log4j, so Celeritas's log lines go through this small stand-in, which
 * prints them the way the rest of the game does. Only the calls Celeritas makes are here.
 */
public final class LogManager {
    private LogManager() {
    }

    public static Logger getLogger(String name) {
        return new Logger(name);
    }

    public static Logger getLogger(Class<?> type) {
        return new Logger(type.getSimpleName());
    }
}
