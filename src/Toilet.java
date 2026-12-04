/** A toilet in the park: a facility, not an attraction.
 * @author Yanxin Wu
 * @version 1.0
 */
public class Toilet implements Inspectable {

    private static final int MAX_ID_LENGTH = 20;
    private static final int MAX_NAME_LENGTH = 40;
    private final String facilityId;
    private final String name;
    private boolean closedForInspection;
    private String currentInspector;
    private String lastInspectionResult = "no inspection recorded";
    private String lastInspector = "nobody";

    public Toilet(String facilityId, String name) {
        this.facilityId = validateText(facilityId, MAX_ID_LENGTH, "facility id");
        this.name = validateText(name, MAX_NAME_LENGTH, "facility name");
    }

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

    @Override
    public String getInspectableId() {
        return facilityId;
    }

    @Override
    public String getInspectableName() {
        return name;
    }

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

    @Override
    public synchronized boolean isClosed() {
        return closedForInspection;
    }

    @Override
    public synchronized String getInspectionStatus() {
        if (closedForInspection) {
            return "CLOSED for inspection by " + currentInspector;
        }
        return "OPEN | last inspection: " + lastInspectionResult + " (by " + lastInspector + ")";
    }

    @Override
    public String toString() {
        return "Toilet { id " + facilityId + " | " + name + " | " + getInspectionStatus() + " }";
    }
}
