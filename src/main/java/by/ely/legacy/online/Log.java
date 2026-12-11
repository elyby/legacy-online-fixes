package by.ely.legacy.online;

import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;

final class Log {
    private static final String PREFIX = "[legacy-online-fixes] ";
    // taken when the agent starts, before the game or a mod can redirect the standard streams
    private static final PrintStream OUT = System.out;
    private static final PrintStream ERR = System.err;

    static void info(String message) {
        OUT.println(PREFIX + message);
    }

    static void error(String message) {
        ERR.println(PREFIX + message);
    }

    static void error(String message, Throwable e) {
        StringWriter trace = new StringWriter();
        e.printStackTrace(new PrintWriter(trace));
        // Write in a single pass so parallel threads don't break the multiline log
        error(message + System.lineSeparator() + trace.toString().trim());
    }
}
