/**
 * A ride, such as a roller coaster or a merry-go-round.
 *
 * <p>A ride is an {@link Attraction} that also honours the {@link Inspectable} contract,
 * because rides must be inspected for technical reasons. A ride only runs when it has an
 * operator, at least one visitor waiting, and it is not closed for inspection.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class Ride extends Attraction implements Inspectable {

    /** The smallest batch a ride may serve in one cycle when none is supplied. */
    public static final int DEFAULT_SEATS_PER_CYCLE = 4;

    /** True while an inspection is underway and the ride must not be used. */
    private boolean closedForInspection;

    /** The name of the staff member inspecting the ride, or null when nobody is. */
    private String currentInspector;

    /** The outcome recorded by the most recent inspection. */
    private String lastInspectionResult = "no inspection recorded";

    /** The name of the staff member who recorded the most recent outcome. */
    private String lastInspector = "nobody";

    /**
     * Builds a ride with the standard batch size.
     *
     * @param attractionId the identifier used for lookups
     * @param name         the name of the ride
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    public Ride(String attractionId, String name) {
        this(attractionId, name, DEFAULT_SEATS_PER_CYCLE);
    }

    /**
     * Builds a ride with an explicit batch size.
     *
     * @param attractionId     the identifier used for lookups
     * @param name             the name of the ride
     * @param visitorsPerCycle how many riders one dispatch serves
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    public Ride(String attractionId, String name, int visitorsPerCycle) {
        super(attractionId, name, visitorsPerCycle);
    }

    /**
     * Reports the kind of attraction this is.
     *
     * @return the text "Ride"
     */
    @Override
    public String getKind() {
        return "Ride";
    }

    /**
     * Runs one dispatch, but only when the ride is allowed to run.
     *
     * <p>The ride refuses — and says why — when it has no operator, when nobody is
     * waiting, or when it is closed for inspection.</p>
     *
     * @return the number of riders served, or zero when the ride refused
     */
    @Override
    public synchronized int runCycle() {
        Output.log("RUN | " + getAttractionId() + " | ride prepares to dispatch");
        if (!hasOperator()) {
            Output.log("RUN | " + getAttractionId() + " | refused: no operator is assigned");
            return 0;
        }
        if (closedForInspection) {
            Output.log("RUN | " + getAttractionId() + " | refused: closed for inspection by "
                    + currentInspector);
            return 0;
        }
        if (!hasVisitorsWaiting()) {
            Output.log("RUN | " + getAttractionId()
                    + " | refused: nobody is waiting, a ride only runs for a queue");
            return 0;
        }
        int served = serveVisitorsFromLine(getVisitorsPerCycle());
        completeCycle(served);
        Output.log("RUN | " + getAttractionId() + " | dispatch finished, "
                + Output.visitors(served) + " on board");
        return served;
    }

    /**
     * Reports the identifier used for inspections.
     *
     * @return the attraction identifier
     */
    @Override
    public String getInspectableId() {
        return getAttractionId();
    }

    /**
     * Reports the name used for inspections.
     *
     * @return the attraction name
     */
    @Override
    public String getInspectableName() {
        return getName();
    }

    /**
     * Closes the ride because an inspection is starting.
     *
     * @param inspectorName the name of the staff member carrying out the inspection
     */
    @Override
    public synchronized void closeForInspection(String inspectorName) {
        if (inspectorName == null || inspectorName.isBlank()) {
            throw new IllegalArgumentException("An inspector name is required.");
        }
        if (closedForInspection) {
            Output.log("INSPECT | " + getAttractionId() + " | already closed for inspection by "
                    + currentInspector);
            return;
        }
        closedForInspection = true;
        currentInspector = inspectorName.trim();
        Output.log("INSPECT | " + getAttractionId() + " | ride closed for inspection by "
                + currentInspector);
    }

    /**
     * Records the outcome of the inspection that is underway.
     *
     * @param inspectorName the name of the staff member carrying out the inspection
     * @param result        a short description of the outcome
     * @throws IllegalStateException    if no inspection is underway
     * @throws IllegalArgumentException if the result is blank
     */
    @Override
    public synchronized void recordInspectionResult(String inspectorName, String result) {
        if (!closedForInspection) {
            throw new IllegalStateException(
                    "An inspection result can only be recorded while the ride is closed for inspection.");
        }
        if (result == null || result.isBlank()) {
            throw new IllegalArgumentException("An inspection result is required and cannot be blank.");
        }
        lastInspector = inspectorName == null ? currentInspector : inspectorName.trim();
        lastInspectionResult = result.trim();
        Output.log("INSPECT | " + getAttractionId() + " | result recorded: " + lastInspectionResult);
    }

    /**
     * Reopens the ride once the inspection has finished.
     */
    @Override
    public synchronized void reopenAfterInspection() {
        if (!closedForInspection) {
            Output.log("INSPECT | " + getAttractionId() + " | the ride is already open");
            return;
        }
        closedForInspection = false;
        currentInspector = null;
        Output.log("INSPECT | " + getAttractionId() + " | ride reopened after inspection");
    }

    /**
     * Reports whether the ride is closed for inspection.
     *
     * @return true while an inspection is underway
     */
    @Override
    public synchronized boolean isClosed() {
        return closedForInspection;
    }

    /**
     * Reports the current inspection status as one readable sentence.
     *
     * @return the open or closed state together with the last outcome
     */
    @Override
    public synchronized String getInspectionStatus() {
        if (closedForInspection) {
            return "CLOSED for inspection by " + currentInspector;
        }
        return "OPEN | last inspection: " + lastInspectionResult + " (by " + lastInspector + ")";
    }
}
