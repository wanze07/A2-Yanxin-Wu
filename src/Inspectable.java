/** The reusable contract for anything the park's staff must inspect for safety.
 * @author Yanxin Wu
 * @version 1.0
 */
public interface Inspectable {

    String getInspectableId();

    String getInspectableName();

    void closeForInspection(String inspectorName);

    void recordInspectionResult(String inspectorName, String result);

    void reopenAfterInspection();

    boolean isClosed();

    String getInspectionStatus();
}
