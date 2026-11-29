/**
 * The reusable contract for anything the park's staff must inspect for safety.
 *
 * <p>This contract is deliberately shared by types that have nothing else in common:
 * a {@link Ride} is an attraction, a {@link Toilet} is a facility and neither is a
 * subtype of the other. Java interfaces are the mechanism for exactly this case —
 * a set of types that must honour the same behaviour without sharing a superclass.
 * A staff member can therefore write one method,
 * {@code performInspection(somethingThatCanBeInspected)}, and use it on a ride, on a
 * toilet, and later on a car park or a first-aid station.</p>
 *
 * <p>Only the inspection lifecycle belongs in the contract: closing the object while
 * the inspection is underway, recording the result, reporting the current status, and
 * reopening the object afterwards. Anything about running an attraction stays out of
 * it, because a toilet must honour the same contract as a ride.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public interface Inspectable {

    /**
     * Reports the identifier of the object being inspected.
     *
     * @return the identifier of this inspectable object
     */
    String getInspectableId();

    /**
     * Reports the name of the object being inspected.
     *
     * @return the name of this inspectable object
     */
    String getInspectableName();

    /**
     * Closes this object because an inspection is starting, so it cannot be used
     * until the inspection has finished.
     *
     * @param inspectorName the name of the staff member carrying out the inspection
     */
    void closeForInspection(String inspectorName);

    /**
     * Records the outcome of the inspection that is currently underway.
     *
     * @param inspectorName the name of the staff member carrying out the inspection
     * @param result        a short description of the outcome
     * @throws IllegalStateException if no inspection is currently underway
     */
    void recordInspectionResult(String inspectorName, String result);

    /**
     * Reopens this object once the inspection has finished, so it can be used again.
     */
    void reopenAfterInspection();

    /**
     * Reports whether this object is currently closed for inspection.
     *
     * @return true while an inspection is underway and the object must not be used
     */
    boolean isClosed();

    /**
     * Reports the current inspection status as one readable sentence.
     *
     * @return the open or closed state together with the last recorded outcome
     */
    String getInspectionStatus();
}
