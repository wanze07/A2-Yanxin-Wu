/**
 * A toilet in the park: a facility, not an attraction.
 *
 * <p>A toilet has nothing in common with a ride except one thing — staff must be able to
 * inspect it. It therefore implements the {@link Inspectable} contract but does not
 * extend {@link Attraction}: no waiting line, no history, no operator, no cycles. This is
 * the case that shows why the inspection contract has to be an interface rather than a
 * shared superclass.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class Toilet implements Inspectable {

    /** The longest acceptable facility identifier, in characters. */
    private static final int MAX_ID_LENGTH = 20;

    /** The longest acceptable facility name, in characters. */
    private static final int MAX_NAME_LENGTH = 40;

    /** The identifier of this facility. */
    private final String facilityId;

    /** The name or location of this facility, for example "Toilet near the gate". */
    private final String name;

    /** True while an inspection is underway and the toilet must not be used. */
    private boolean closedForInspection;

    /** The name of the staff member inspecting the toilet, or null when nobody is. */
    private String currentInspector;

    /** The outcome recorded by the most recent inspection. */
    private String lastInspectionResult = "no inspection recorded";

    /** The name of the staff member who recorded the most recent outcome. */
    private String lastInspector = "nobody";

    /**
     * Builds a toilet after validating the values supplied by the caller.
     *
     * @param facilityId the identifier of the facility
     * @param name       the name or location of the facility
     * @throws IllegalArgumentException if any value is missing or too long
     */
    public Toilet(String facilityId, String name) {
        this.facilityId = validateText(facilityId, MAX_ID_LENGTH, "facility id");
        this.name = validateText(name, MAX_NAME_LENGTH, "facility name");
    }

    /**
     * Checks that a text value is present and not too long.
     *
     * @param value    the value supplied by the caller
     * @param maxLength the greatest acceptable length
     * @param label    the name of the value, used in the error message
     * @return the trimmed value
     * @throws IllegalArgumentException if the value is blank or too long
     */
    private static String validateText(String value, int maxLength, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A " + label + " is required and cannot be blank.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(
                    "A " + label + " must be at most " + maxLength + " characters, got: " + trimmed);
        }
        return trimmed;
    }

    /**
     * Reports the identifier used for inspections.
     *
     * @return the facility identifier
     */
    @Override
    public String getInspectableId() {
        return facilityId;
    }

    /**
     * Reports the name used for inspections.
     *
     * @return the facility name
     */
    @Override
    public String getInspectableName() {
        return name;
    }

    /**
     * Closes the toilet because an inspection is starting.
     *
     * @param inspectorName the name of the staff member carrying out the inspection
     */
    @Override
    public synchronized void closeForInspection(String inspectorName) {
        if (inspectorName == null || inspectorName.isBlank()) {
            throw new IllegalArgumentException("An inspector name is required.");
        }
        if (closedForInspection) {
            Output.log("INSPECT | " + facilityId + " | already closed for inspection by "
                    + currentInspector);
            return;
        }
        closedForInspection = true;
        currentInspector = inspectorName.trim();
        Output.log("INSPECT | " + facilityId + " | toilet closed for inspection by " + currentInspector);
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
                    "An inspection result can only be recorded while the toilet is closed for inspection.");
        }
        if (result == null || result.isBlank()) {
            throw new IllegalArgumentException("An inspection result is required and cannot be blank.");
        }
        lastInspector = inspectorName == null ? currentInspector : inspectorName.trim();
        lastInspectionResult = result.trim();
        Output.log("INSPECT | " + facilityId + " | result recorded: " + lastInspectionResult);
    }

    /**
     * Reopens the toilet once the inspection has finished.
     */
    @Override
    public synchronized void reopenAfterInspection() {
        if (!closedForInspection) {
            Output.log("INSPECT | " + facilityId + " | the toilet is already open");
            return;
        }
        closedForInspection = false;
        currentInspector = null;
        Output.log("INSPECT | " + facilityId + " | toilet reopened after inspection");
    }

    /**
     * Reports whether the toilet is closed for inspection.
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

    /**
     * Reports all details of this facility in a readable form.
     *
     * @return the id, name and inspection status
     */
    @Override
    public String toString() {
        return "Toilet { id " + facilityId + " | " + name + " | " + getInspectionStatus() + " }";
    }
}
