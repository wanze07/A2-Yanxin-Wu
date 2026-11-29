/**
 * Small helper that puts every console message in a consistent shape.
 *
 * <p>The program has no user interface, so the console output is the only window into
 * the running system. Prefixing each line with the name of the thread that produced it
 * makes the concurrent section (Part 8) readable: lines coming from different worker
 * threads can be told apart at a glance.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public final class Output {

    /**
     * Utility class: it only holds static helpers and must never be instantiated.
     */
    private Output() {
        // no instances required
    }

    /**
     * Prints one log line, tagged with the thread that produced it.
     *
     * @param message the message to print
     */
    public static void log(String message) {
        System.out.println("[" + Thread.currentThread().getName() + "] " + message);
    }

    /**
     * Prints a section title so the eight demonstration parts can be followed easily.
     *
     * @param title the title of the section
     */
    public static void banner(String title) {
        System.out.println();
        System.out.println("==================================================================");
        System.out.println(title);
        System.out.println("==================================================================");
    }

    /**
     * Prints a labelled summary value.
     *
     * @param label the short label printed before the value
     * @param value the value to print
     */
    public static void result(String label, Object value) {
        System.out.println("    " + label + ": " + value);
    }

    /**
     * Formats a visitor count so log messages read naturally.
     *
     * @param count the count to format
     * @return the count followed by the word "visitor" or "visitors"
     */
    public static String visitors(int count) {
        return count + (count == 1 ? " visitor" : " visitors");
    }
}
