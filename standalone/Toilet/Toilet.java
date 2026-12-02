/*
 * PROG2004 Assessment 2 - Toilet.java, a program on its own.
 *
 * Everything this file needs is in this file: the classes below are the ones
 * the project keeps in separate files. Delete every other source file and this
 * one still compiles and runs:
 *
 *     javac Toilet.java
 *     java Toilet
 *
 * @author Yanxin Wu
 * @version 1.0
 */

import java.util.Objects;

/**
 * Reads one whole line at a time for the demonstration in this file.
 *
 * <p>It is nested here so that this single source file needs nothing else: every
 * answer may contain spaces, an empty answer accepts the default, and when the
 * input ends the default is used so the program still finishes.</p>
 */
final class Ask {

    /** The one reader for the whole program. */
    private static final java.util.Scanner READER = new java.util.Scanner(System.in);

    private Ask() {
        // utility class
    }

    /**
     * Hands out the shared reader, so a class that reads for itself does not open a second
     * reader and swallow characters the first one has already buffered.
     *
     * @return the one reader on the keyboard
     */
    static java.util.Scanner scanner() {
        return READER;
    }

    /**
     * Prints a prompt and reads one line.
     *
     * @param prompt the text shown to the user
     * @return the trimmed line, or null when the input has ended
     */
    static String line(String prompt) {
        System.out.print(prompt + " ");
        System.out.flush();
        if (!READER.hasNextLine()) {
            return null;
        }
        return READER.nextLine().trim();
    }

    /**
     * Reads one line with a default, returning null only when the input has ended.
     *
     * @param prompt   the text shown to the user
     * @param fallback the value used for an empty answer
     * @return the trimmed line, the default, or null at the end of the input
     */
    static String line(String prompt, String fallback) {
        String value = line(prompt + " [" + fallback + "]:");
        if (value == null) {
            return null;
        }
        return value.isEmpty() ? fallback : value;
    }

    /**
     * Reads one line, using a default when the line is empty or the input has ended.
     *
     * @param prompt   the text shown to the user
     * @param fallback the value used for an empty answer
     * @return the trimmed line or the default, never null
     */
    static String text(String prompt, String fallback) {
        String value = line(prompt, fallback);
        if (value == null) {
            return fallback;
        }
        return value;
    }

    /**
     * Reads a whole number, using a default when the line is empty, invalid or absent.
     *
     * @param prompt   what the number means
     * @param fallback the value used when no usable number is typed
     * @return the number or the default
     */
    static int number(String prompt, int fallback) {
        String value = Ask.text(prompt, String.valueOf(fallback));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException notANumber) {
            System.out.println("  '" + value + "' is not a whole number, using " + fallback + ".");
            return fallback;
        }
    }
}

/**
 * Small helper that puts every console message in a consistent shape.
 *
 * <p>The program has no user interface, so the console output is the only window into
 * the running system. Prefixing each line with the name of the thread that produced it
 * makes the concurrent section (Part 8) readable: lines coming from different worker
 * threads can be told apart at a glance.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
final class Output {

    /**
     * Utility class: it only holds static helpers and must never be instantiated.
     */
    private Output() {
        // no instances required
    }

    /**
     * Prints one log line, tagged with the thread that produced it.
     *
     * @param message the message to print
     */
    public static void log(String message) {
        System.out.println("[" + Thread.currentThread().getName() + "] " + message);
    }

    /**
     * Prints a section title so the eight demonstration parts can be followed easily.
     *
     * @param title the title of the section
     */
    public static void banner(String title) {
        System.out.println();
        System.out.println("==================================================================");
        System.out.println(title);
        System.out.println("==================================================================");
    }

    /**
     * Prints a labelled summary value.
     *
     * @param label the short label printed before the value
     * @param value the value to print
     */
    public static void result(String label, Object value) {
        System.out.println("    " + label + ": " + value);
    }

    /**
     * Formats a visitor count so log messages read naturally.
     *
     * @param count the count to format
     * @return the count followed by the word "visitor" or "visitors"
     */
    public static String visitors(int count) {
        return count + (count == 1 ? " visitor" : " visitors");
    }
}

/**
 * The shared identity of every person the park keeps a record of: staff and visitors.
 *
 * <p>Both kinds of person must be identifiable by a numeric id, must have a name and
 * an age, so that shared state is written once here and inherited by both subclasses.
 * The fields are private and only ever set in the constructor, after each value has
 * been validated, so an object can never be built in an invalid state. Callers can
 * read every attribute through a getter, but there is no setter to corrupt it.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
abstract class Person {

    /** The shortest age a person in the park may be. */
    private static final int MIN_AGE = 1;

    /** The oldest age a person in the park may be. */
    private static final int MAX_AGE = 120;

    /** The shortest acceptable name, in characters. */
    private static final int MIN_NAME_LENGTH = 2;

    /** The longest acceptable name, in characters. */
    private static final int MAX_NAME_LENGTH = 60;

    /** The identifier of this person, digits only. */
    private final String id;

    /** The full name of this person. */
    private final String name;

    /** The age of this person, in whole years. */
    private final int age;

    /**
     * Builds a person after validating every value supplied by the caller.
     *
     * @param id   the identifier, digits only
     * @param name the full name
     * @param age  the age in whole years
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    protected Person(String id, String name, int age) {
        this.id = validateId(id);
        this.name = validateName(name);
        this.age = validateAge(age);
    }

    /**
     * Checks that an identifier is present and made of digits only, as the brief requires.
     *
     * @param id the identifier supplied by the caller
     * @return the trimmed identifier
     * @throws IllegalArgumentException if the identifier is blank or contains non-digits
     */
    private static String validateId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("An id is required and cannot be blank.");
        }
        String trimmed = id.trim();
        if (!trimmed.matches("[0-9]+")) {
            throw new IllegalArgumentException("An id must consist of digits only, got: " + trimmed);
        }
        return trimmed;
    }

    /**
     * Checks that a name is present and of a sensible length.
     *
     * @param name the name supplied by the caller
     * @return the trimmed name
     * @throws IllegalArgumentException if the name is blank or the wrong length
     */
    private static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A name is required and cannot be blank.");
        }
        String trimmed = name.trim();
        if (trimmed.length() < MIN_NAME_LENGTH || trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "A name must be between " + MIN_NAME_LENGTH + " and " + MAX_NAME_LENGTH
                            + " characters, got: " + trimmed);
        }
        return trimmed;
    }

    /**
     * Checks that an age is within the range the park accepts.
     *
     * @param age the age supplied by the caller
     * @return the validated age
     * @throws IllegalArgumentException if the age is outside the accepted range
     */
    private static int validateAge(int age) {
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException(
                    "Age must be between " + MIN_AGE + " and " + MAX_AGE + ", got: " + age);
        }
        return age;
    }

    /**
     * Reports the identifier of this person.
     *
     * @return the identifier, digits only
     */
    public final String getId() {
        return id;
    }

    /**
     * Reports the full name of this person.
     *
     * @return the name
     */
    public final String getName() {
        return name;
    }

    /**
     * Reports the age of this person.
     *
     * @return the age in whole years
     */
    public final int getAge() {
        return age;
    }

    /**
     * Builds a short label that identifies a person inside a log message.
     *
     * @return the name followed by the identifier in brackets
     */
    public final String getLabel() {
        return name + " [" + id + "]";
    }

    /**
     * Builds the part of a description that every person shares.
     *
     * @return the id, name and age formatted as one readable fragment
     */
    protected final String describeCore() {
        return "id " + id + " | " + name + " | age " + age;
    }

    /**
     * Reports the details of this person in a readable form.
     *
     * <p>Each subclass decides which role-specific details to add to the shared ones,
     * so {@code System.out.println(person)} always shows everything that matters.</p>
     *
     * @return a readable description of this person
     */
    @Override
    public abstract String toString();
}


/**
 * A visitor who comes to the park to enjoy its attractions.
 *
 * <p>A visitor is a {@link Person} who also holds a ticket type. Two visitors are
 * considered the same person when their identifiers match, which is expressed through
 * {@link #equals(Object)} and {@link #hashCode()} so that collections which enforce
 * uniqueness (for example {@code HashSet} in Part 6) never count the same person twice.
 * Visitors are ordered by age through {@link Comparable}, so they can be sorted
 * directly with {@code Collections.sort()}.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
class Visitor extends Person implements Comparable<Visitor> {

    /** The ticket type used when the caller does not supply one. */
    public static final String DEFAULT_TICKET_TYPE = "Day Pass";

    /** The shortest acceptable ticket type, in characters. */
    private static final int MIN_TICKET_LENGTH = 2;

    /** The longest acceptable ticket type, in characters. */
    private static final int MAX_TICKET_LENGTH = 30;

    /** The kind of ticket this visitor holds. */
    private final String ticketType;

    /**
     * Builds a visitor with an explicit ticket type.
     *
     * @param id         the identifier, digits only
     * @param name       the full name
     * @param age        the age in whole years
     * @param ticketType the kind of ticket the visitor holds
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    public Visitor(String id, String name, int age, String ticketType) {
        super(id, name, age);
        this.ticketType = validateTicketType(ticketType);
    }

    /**
     * Builds a visitor who holds the standard day pass.
     *
     * <p>Most visitors buy a day pass, so a second constructor with a sensible default
     * saves the caller from repeating that value on every object.</p>
     *
     * @param id   the identifier, digits only
     * @param name the full name
     * @param age  the age in whole years
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    public Visitor(String id, String name, int age) {
        this(id, name, age, DEFAULT_TICKET_TYPE);
    }

    /**
     * Checks that a ticket type is present and of a sensible length.
     *
     * @param ticketType the ticket type supplied by the caller
     * @return the trimmed ticket type
     * @throws IllegalArgumentException if the ticket type is blank or the wrong length
     */
    private static String validateTicketType(String ticketType) {
        if (ticketType == null || ticketType.isBlank()) {
            throw new IllegalArgumentException("A ticket type is required and cannot be blank.");
        }
        String trimmed = ticketType.trim();
        if (trimmed.length() < MIN_TICKET_LENGTH || trimmed.length() > MAX_TICKET_LENGTH) {
            throw new IllegalArgumentException(
                    "A ticket type must be between " + MIN_TICKET_LENGTH + " and "
                            + MAX_TICKET_LENGTH + " characters, got: " + trimmed);
        }
        return trimmed;
    }

    /**
     * Reports the kind of ticket this visitor holds.
     *
     * @return the ticket type
     */
    public String getTicketType() {
        return ticketType;
    }

    /**
     * Orders visitors by age, then by name for visitors of the same age.
     *
     * <p>The age comparison is the one the brief asks for; the name tie-break keeps the
     * order stable and predictable when two visitors share an age.</p>
     *
     * @param other the visitor to compare against
     * @return a negative number, zero or a positive number as this visitor is younger,
     *         the same age, or older than the other visitor
     * @throws IllegalArgumentException if the other visitor is null
     */
    @Override
    public int compareTo(Visitor other) {
        if (other == null) {
            throw new IllegalArgumentException("Cannot compare a visitor with null.");
        }
        int byAge = Integer.compare(getAge(), other.getAge());
        if (byAge != 0) {
            return byAge;
        }
        return getName().compareToIgnoreCase(other.getName());
    }

    /**
     * Decides whether this visitor and the other object refer to the same person.
     *
     * <p>Identity is the identifier, not the object reference: a visitor loaded from a
     * backup file is a different object but the same person as the one saved earlier.</p>
     *
     * @param other the object to compare against
     * @return true when both objects describe the same visitor id
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Visitor)) {
            return false;
        }
        Visitor that = (Visitor) other;
        return getId().equals(that.getId());
    }

    /**
     * Produces a hash consistent with {@link #equals(Object)}, so hash-based
     * collections group the same visitor together.
     *
     * @return a hash value derived from the visitor id
     */
    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    /**
     * Reports all details of this visitor in a readable form.
     *
     * @return the visitor id, name, age and ticket type
     */
    @Override
    public String toString() {
        return "Visitor { " + describeCore() + " | ticket " + ticketType + " }";
    }
}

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
class Staff extends Person {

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
interface Inspectable {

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

    /**
     * Opens and closes one toilet for inspections from the keyboard.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Output.banner("TOILET - this class on its own");
        Toilet toilet = new Toilet(Ask.text("facility id", "T1"),
                Ask.text("facility name", "Toilet near the main gate"));
        Staff cleaner = new Staff(Ask.text("staff id", "101"),
                Ask.text("staff name", "Dr Alice Smith"), 41);
        while (true) {
            String choice = Ask.line("1 begin an inspection, 2 finish it, 3 show the facility, 0 quit", "1");
            if (choice == null || choice.equals("0")) {
                break;
            }
            switch (choice) {
                case "1" -> cleaner.startInspection(toilet);
                case "2" -> cleaner.completeInspection(toilet,
                        Ask.text("inspection result", "Clean and fully stocked"));
                case "3" -> System.out.println("    " + toilet);
                default -> Output.log("no such choice: " + choice);
            }
        }
        Output.result("closed at the end", toilet.isClosed());
    }
}
