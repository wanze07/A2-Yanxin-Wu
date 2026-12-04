import java.util.concurrent.atomic.AtomicInteger;

/** The park-wide tally of visitors served, shared by every attraction running at the
 * @author Yanxin Wu
 * @version 1.0
 */
public class VisitorCounter {

    /** The park-wide total of visitors served, updated safely from many threads. */
    private final AtomicInteger totalServed = new AtomicInteger(0);

    public void addVisitorsServed(int servedVisitors) {
        if (servedVisitors < 0) {
            throw new IllegalArgumentException("Served count cannot be negative: " + servedVisitors);
        }
        totalServed.addAndGet(servedVisitors);
    }

    public int getTotalServed() {
        return totalServed.get();
    }

    public void reset() {
        totalServed.set(0);
    }
}
