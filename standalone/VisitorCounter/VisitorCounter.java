/*
 * PROG2004 Assessment 2 - VisitorCounter.java, a program on its own.
 *
 * Everything this file needs is in this file: the classes below are the ones
 * the project keeps in separate files. Delete every other source file and this
 * one still compiles and runs:
 *
 *     javac VisitorCounter.java
 *     java VisitorCounter
 *
 * @author Yanxin Wu
 * @version 1.0
 */

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Reads one whole line at a time for the demonstration in this file.
 *
 * <p>It is nested here so that this single source file needs nothing else: every
 * answer may contain spaces, an empty answer accepts the default, and when the
 * input ends the default is used so the program still finishes.</p>
 */
final class Ask {

    /** The one reader for the whole program. */
    private static final java.util.Scanner READER = new java.util.Scanner(System.in);

    private Ask() {
        // utility class
    }

    /**
     * Hands out the shared reader, so a class that reads for itself does not open a second
     * reader and swallow characters the first one has already buffered.
     *
     * @return the one reader on the keyboard
     */
    static java.util.Scanner scanner() {
        return READER;
    }

    /**
     * Prints a prompt and reads one line.
     *
     * @param prompt the text shown to the user
     * @return the trimmed line, or null when the input has ended
     */
    static String line(String prompt) {
        System.out.print(prompt + " ");
        System.out.flush();
        if (!READER.hasNextLine()) {
            return null;
        }
        return READER.nextLine().trim();
    }

    /**
     * Reads one line with a default, returning null only when the input has ended.
     *
     * @param prompt   the text shown to the user
     * @param fallback the value used for an empty answer
     * @return the trimmed line, the default, or null at the end of the input
     */
    static String line(String prompt, String fallback) {
        String value = line(prompt + " [" + fallback + "]:");
        if (value == null) {
            return null;
        }
        return value.isEmpty() ? fallback : value;
    }

    /**
     * Reads one line, using a default when the line is empty or the input has ended.
     *
     * @param prompt   the text shown to the user
     * @param fallback the value used for an empty answer
     * @return the trimmed line or the default, never null
     */
    static String text(String prompt, String fallback) {
        String value = line(prompt, fallback);
        if (value == null) {
            return fallback;
        }
        return value;
    }

    /**
     * Reads a whole number, using a default when the line is empty, invalid or absent.
     *
     * @param prompt   what the number means
     * @param fallback the value used when no usable number is typed
     * @return the number or the default
     */
    static int number(String prompt, int fallback) {
        String value = Ask.text(prompt, String.valueOf(fallback));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException notANumber) {
            System.out.println("  '" + value + "' is not a whole number, using " + fallback + ".");
            return fallback;
        }
    }
}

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
final class Output {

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


/**
 * The park-wide tally of visitors served, shared by every attraction running at the
 * same time (Part 8).
 *
 * <p>A plain {@code int} field would be unsafe here. Two worker threads can read the
 * same old value, each add its own amount and write the result back, so one of the two
 * increments is silently lost. {@link AtomicInteger} performs the read-modify-write
 * as a single atomic operation, so the total is always correct however the threads
 * interleave.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class VisitorCounter {

    /** The park-wide total of visitors served, updated safely from many threads. */
    private final AtomicInteger totalServed = new AtomicInteger(0);

    /**
     * Adds the number of visitors served by one cycle to the park-wide total.
     *
     * @param servedVisitors the number served by the cycle just finished; must not be negative
     * @throws IllegalArgumentException if the count is negative
     */
    public void addVisitorsServed(int servedVisitors) {
        if (servedVisitors < 0) {
            throw new IllegalArgumentException("Served count cannot be negative: " + servedVisitors);
        }
        totalServed.addAndGet(servedVisitors);
    }

    /**
     * Reports the park-wide total accumulated so far.
     *
     * @return the total number of visitors served across all attractions
     */
    public int getTotalServed() {
        return totalServed.get();
    }

    /**
     * Clears the tally, ready for a new demonstration run.
     */
    public void reset() {
        totalServed.set(0);
    }

    /**
     * Adds up visitors from several threads so the total can be checked by eye.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Output.banner("VISITOR COUNTER - this class on its own");
        int threads = Ask.number("How many worker threads", 4);
        int each = Ask.number("Visitors each thread adds one at a time", 250);
        if (threads < 1) {
            threads = 1;
        }
        final int perThread = Math.max(each, 0);
        final VisitorCounter counter = new VisitorCounter();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int worker = 0; worker < threads; worker++) {
            pool.submit(() -> {
                for (int step = 0; step < perThread; step++) {
                    counter.addVisitorsServed(1);
                }
            });
        }
        pool.shutdown();
        try {
            pool.awaitTermination(30, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        Output.result("expected", threads * perThread);
        Output.result("counted", counter.getTotalServed());
        Output.result("the two agree", counter.getTotalServed() == threads * perThread);
    }
}
