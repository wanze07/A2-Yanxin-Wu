/** A show, such as a live performance.
 * @author Yanxin Wu
 * @version 1.0
 */
public class Show extends Attraction {

    public static final int DEFAULT_SEATS_PER_CYCLE = 6;

    public Show(String attractionId, String name) {
        this(attractionId, name, DEFAULT_SEATS_PER_CYCLE);
    }

    public Show(String attractionId, String name, int visitorsPerCycle) {
        super(attractionId, name, visitorsPerCycle);
    }

    @Override
    public String getKind() {
        return "Show";
    }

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
