package org.embeddedt.embeddium.impl.util.log;

/**
 * Obsidian Edition: a stand-in for Log4j's Logger (see {@link LogManager}). "{}" is replaced by the arguments in
 * order, and a Throwable given as the last argument is printed with its stack trace, as Log4j does. Debug lines are
 * only printed with -Dobsidian.celeritas.debug=true.
 */
public final class Logger {
    private static final boolean DEBUG = Boolean.getBoolean("obsidian.celeritas.debug");
    private final String name;

    Logger(String name) {
        this.name = name;
    }

    public void debug(String message, Object... args) {
        if (DEBUG) {
            this.log("DEBUG", message, args);
        }
    }

    public void info(String message, Object... args) {
        this.log("INFO", message, args);
    }

    public void warn(String message, Object... args) {
        this.log("WARN", message, args);
    }

    public void error(String message, Object... args) {
        this.log("ERROR", message, args);
    }

    private void log(String level, String message, Object[] args) {
        StringBuilder out = new StringBuilder();
        int used = 0;
        int start = 0;
        int at;
        while ((at = message.indexOf("{}", start)) >= 0 && used < args.length) {
            out.append(message, start, at).append(args[used++]);
            start = at + 2;
        }
        out.append(message.substring(start));
        Throwable error = args.length > used && args[args.length - 1] instanceof Throwable ? (Throwable) args[args.length - 1] : null;
        java.io.PrintStream stream = "ERROR".equals(level) || "WARN".equals(level) ? System.err : System.out;
        stream.println("[" + level + "] [" + this.name + "] " + out);
        if (error != null) {
            error.printStackTrace(stream);
        }
    }
}
