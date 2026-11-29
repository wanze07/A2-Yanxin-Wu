/**
 * A member of staff who operates an attraction and inspects anything that needs it.
 *
 * <p>Besides the shared person details, staff carry the role they play in the park.
 * The inspection methods are the reason the {@link Inspectable} contract exists:
 * one method works on a ride, a toilet, and anything added later without the staff
 * class knowing what those objects are.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class Staff extends Person {

    /** The role used when the caller does not supply one. */
    public static final String DEFAULT_ROLE = "Attraction Operator";

    /** The shortest acceptable role, in characters. */
    private static final int MIN_ROLE_LENGTH = 2;

    /** The longest acceptable role, in characters. */
    private static final int MAX_ROLE_LENGTH = 40;

    /** The job this member of staff performs in the park. */
    private final String role;

    /**
     * Builds a member of staff with an explicit role.
     *
     * @param id   the identifier, digits only
     * @param name the full name
     * @param age  the age in whole years
     * @param role the job this member of staff performs
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    public Staff(String id, String name, int age, String role) {
        super(id, name, age);
        this.role = validateRole(role);
    }

    /**
     * Builds a member of staff with the standard operator role.
     *
     * @param id   the identifier, digits only
     * @param name the full name
     * @param age  the age in whole years
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    public Staff(String id, String name, int age) {
        this(id, name, age, DEFAULT_ROLE);
    }

    /**
     * Checks that a role is present and of a sensible length.
     *
     * @param role the role supplied by the caller
     * @return the trimmed role
     * @throws IllegalArgumentException if the role is blank or the wrong length
     */
    private static String validateRole(String role) {
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("A role is required and cannot be blank.");
        }
        String trimmed = role.trim();
        if (trimmed.length() < MIN_ROLE_LENGTH || trimmed.length() > MAX_ROLE_LENGTH) {
            throw new IllegalArgumentException(
                    "A role must be between " + MIN_ROLE_LENGTH + " and " + MAX_ROLE_LENGTH
                            + " characters, got: " + trimmed);
        }
        return trimmed;
    }

    /**
     * Reports the job this member of staff performs.
     *
     * @return the role
     */
    public String getRole() {
        return role;
    }

    /**
     * Carries out a complete inspection in one call: close the object, record the
     * outcome, then reopen it.
     *
     * <p>This is the convenience method the brief describes as
     * {@code staff.performInspection(somethingThatCanBeInspected)}. It works on any
     * {@link Inspectable}, whatever the object is.</p>
     *
     * @param target the thing to inspect
     * @param result a short description of the outcome
     */
    public void performInspection(Inspectable target, String result) {
        if (target == null) {
            Output.log("INSPECT | " + getLabel() + " | nothing was supplied to inspect");
            return;
        }
        startInspection(target);
        if (!target.isClosed()) {
            Output.log("INSPECT | " + getLabel() + " | inspection of "
                    + target.getInspectableName() + " could not start");
            return;
        }
        completeInspection(target, result);
    }

    /**
     * Starts an inspection by closing the target, which keeps it unusable until the
     * inspection finishes.
     *
     * <p>Starting and completing are separate so the closed state can be observed and
     * demonstrated: a ride that is closed for inspection must refuse to run.</p>
     *
     * @param target the thing to inspect
     */
    public void startInspection(Inspectable target) {
        if (target == null) {
            Output.log("INSPECT | " + getLabel() + " | nothing was supplied to inspect");
            return;
        }
        Output.log("INSPECT | " + getLabel() + " begins the inspection of "
                + target.getInspectableName() + " [" + target.getInspectableId() + "]");
        target.closeForInspection(getName());
        Output.log("INSPECT | " + target.getInspectableName() + " is closed while the inspection runs"
                + " (isClosed = " + target.isClosed() + ")");
    }

    /**
     * Records the outcome and reopens the target, finishing the inspection.
     *
     * @param target the thing being inspected
     * @param result a short description of the outcome
     */
    public void completeInspection(Inspectable target, String result) {
        if (target == null) {
            Output.log("INSPECT | " + getLabel() + " | nothing was supplied to inspect");
            return;
        }
        if (!target.isClosed()) {
            Output.log("INSPECT | " + getLabel() + " | cannot finish the inspection of "
                    + target.getInspectableName() + " because no inspection is underway");
            return;
        }
        target.recordInspectionResult(getName(), result);
        target.reopenAfterInspection();
        Output.log("INSPECT | " + target.getInspectableName() + " is reopened"
                + " (isClosed = " + target.isClosed() + ")");
        Output.log("INSPECT | status of " + target.getInspectableName() + ": "
                + target.getInspectionStatus());
    }

    /**
     * Reports all details of this member of staff in a readable form.
     *
     * @return the staff id, name, age and role
     */
    @Override
    public String toString() {
        return "Staff { " + describeCore() + " | role " + role + " }";
    }
}
