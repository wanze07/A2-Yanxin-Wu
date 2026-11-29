/**
 * A show, such as a live performance.
 *
 * <p>A show is an {@link Attraction} like a ride: it forms a waiting line, admits
 * visitors in batches, keeps a history and needs an operator. What differs is the rule
 * for running a cycle. A show goes ahead whether or not anybody is waiting — a
 * performance to an empty house still happens and still counts as a cycle — so the show
 * never refuses for an empty queue, but it does refuse without an operator.</p>
 *
 * <p>A show is deliberately <em>not</em> {@link Inspectable}: performers on a stage need
 * no technical inspection, which is exactly why the contract is an interface rather than
 * a superclass shared by every attraction.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class Show extends Attraction {

    /** The smallest batch a show may admit in one performance when none is supplied. */
    public static final int DEFAULT_SEATS_PER_CYCLE = 6;

    /**
     * Builds a show with the standard audience size.
     *
     * @param attractionId the identifier used for lookups
     * @param name         the name of the show
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    public Show(String attractionId, String name) {
        this(attractionId, name, DEFAULT_SEATS_PER_CYCLE);
    }

    /**
     * Builds a show with an explicit audience size.
     *
     * @param attractionId     the identifier used for lookups
     * @param name             the name of the show
     * @param visitorsPerCycle how many visitors one performance admits
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    public Show(String attractionId, String name, int visitorsPerCycle) {
        super(attractionId, name, visitorsPerCycle);
    }

    /**
     * Reports the kind of attraction this is.
     *
     * @return the text "Show"
     */
    @Override
    public String getKind() {
        return "Show";
    }

    /**
     * Runs one performance.
     *
     * <p>The show needs an operator and nothing else: the queue may be empty and the
     * performance still goes ahead, admitting as many visitors as are waiting, up to its
     * batch size. An empty performance is still counted as a cycle.</p>
     *
     * @return the number of visitors admitted, which may be zero for an empty house
     */
    @Override
    public synchronized int runCycle() {
        Output.log("RUN | " + getAttractionId() + " | show prepares a performance");
        if (!hasOperator()) {
            Output.log("RUN | " + getAttractionId() + " | refused: no operator is assigned");
            return 0;
        }
        int admitted = serveVisitorsFromLine(getVisitorsPerCycle());
        if (admitted == 0) {
            Output.log("RUN | " + getAttractionId()
                    + " | the house is empty, but the show still goes ahead and counts as a cycle");
        }
        completeCycle(admitted);
        Output.log("RUN | " + getAttractionId() + " | performance finished, "
                + Output.visitors(admitted) + " admitted");
        return admitted;
    }
}
