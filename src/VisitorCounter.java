import java.util.concurrent.atomic.AtomicInteger;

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
}
