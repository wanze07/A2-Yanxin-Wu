/*
 * PROG2004 Assessment 2 - AttractionRunner.java, a program on its own.
 *
 * Everything this file needs is in this file: the classes below are the ones
 * the project keeps in separate files. Delete every other source file and this
 * one still compiles and runs:
 *
 *     javac AttractionRunner.java
 *     java AttractionRunner
 *
 * @author Yanxin Wu
 * @version 1.0
 */

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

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
 * The shared machinery of every attraction in the park.
 *
 * <p>Every attraction — ride or show — has an identifier, a name, a waiting line,
 * a record of who has been served, an operator and the number of visitors it serves
 * in one cycle. That state and behaviour live here, once, so each specific kind of
 * attraction inherits it instead of repeating it.</p>
 *
 * <p>The class is abstract, so nobody can create a "generic attraction" that is none
 * of the specific kinds: a subclass must exist before an object can be built.</p>
 *
 * <p>What the subclasses cannot share is the rule for running a cycle. That rule is
 * the abstract method {@link #runCycle()}, so the shared machinery stays in one place
 * while each kind supplies its own decision about whether and how a cycle runs.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
abstract class Attraction {

    /** The smallest batch an attraction may serve in one cycle. */
    private static final int MIN_VISITORS_PER_CYCLE = 1;

    /** The largest batch an attraction may serve in one cycle. */
    private static final int MAX_VISITORS_PER_CYCLE = 200;

    /** The longest acceptable attraction identifier, in characters. */
    private static final int MAX_ID_LENGTH = 20;

    /** The longest acceptable attraction name, in characters. */
    private static final int MAX_NAME_LENGTH = 40;

    /** The identifier the park uses to look this attraction up. */
    private final String attractionId;

    /** The name visitors see on the sign. */
    private final String name;

    /** How many visitors this attraction serves in one cycle. */
    private final int visitorsPerCycle;

    /**
     * The waiting line: visitors are served strictly in arrival order, so the queue is
     * the natural fit. It has no fixed capacity, matching visitors who queue freely.
     */
    private final Deque<Visitor> waitingLine = new ArrayDeque<>();

    /**
     * The visit history: visitors already served. It grows without a fixed size and the
     * same visitor may legitimately appear more than once, so it is an ordered list
     * rather than a set.
     */
    private final List<Visitor> visitHistory = new ArrayList<>();

    /** The member of staff running this attraction, or null when unstaffed. */
    private Staff operator;

    /** How many cycles this attraction has completed during the day. */
    private int cyclesCompleted;

    /** How many visitors the most recent cycle served. */
    private int lastCycleServed;

    /**
     * Builds an attraction after validating the values supplied by the caller.
     *
     * @param attractionId      the identifier used for lookups, letters and digits only
     * @param name              the name of the attraction
     * @param visitorsPerCycle  how many visitors one cycle serves
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    protected Attraction(String attractionId, String name, int visitorsPerCycle) {
        this.attractionId = validateId(attractionId);
        this.name = validateName(name);
        this.visitorsPerCycle = validateVisitorsPerCycle(visitorsPerCycle);
    }

    /**
     * Checks that an attraction identifier is present, short enough, and built from
     * letters, digits, hyphens and underscores so it survives the backup file format.
     *
     * @param attractionId the identifier supplied by the caller
     * @return the trimmed identifier
     * @throws IllegalArgumentException if the identifier is blank or contains other characters
     */
    private static String validateId(String attractionId) {
        if (attractionId == null || attractionId.isBlank()) {
            throw new IllegalArgumentException("An attraction id is required and cannot be blank.");
        }
        String trimmed = attractionId.trim();
        if (trimmed.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException(
                    "An attraction id must be at most " + MAX_ID_LENGTH + " characters, got: " + trimmed);
        }
        if (!trimmed.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException(
                    "An attraction id may use letters, digits, hyphen and underscore only, got: " + trimmed);
        }
        return trimmed;
    }

    /**
     * Checks that an attraction name is present and short enough.
     *
     * @param name the name supplied by the caller
     * @return the trimmed name
     * @throws IllegalArgumentException if the name is blank or too long
     */
    private static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("An attraction name is required and cannot be blank.");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "An attraction name must be at most " + MAX_NAME_LENGTH + " characters, got: " + trimmed);
        }
        return trimmed;
    }

    /**
     * Checks that the batch size is inside the range the park allows.
     *
     * @param visitorsPerCycle the batch size supplied by the caller
     * @return the validated batch size
     * @throws IllegalArgumentException if the batch size is out of range
     */
    private static int validateVisitorsPerCycle(int visitorsPerCycle) {
        if (visitorsPerCycle < MIN_VISITORS_PER_CYCLE || visitorsPerCycle > MAX_VISITORS_PER_CYCLE) {
            throw new IllegalArgumentException("Visitors per cycle must be between "
                    + MIN_VISITORS_PER_CYCLE + " and " + MAX_VISITORS_PER_CYCLE
                    + ", got: " + visitorsPerCycle);
        }
        return visitorsPerCycle;
    }

    /**
     * Reports the kind of attraction this is, for display and for the backup file.
     *
     * @return "Ride" or "Show"
     */
    public abstract String getKind();

    /**
     * Runs one cycle in the way that suits this kind of attraction.
     *
     * <p>A ride runs only when it has an operator, at least one visitor waiting and it
     * is not closed for inspection. A show runs whenever it has an operator, even to an
     * empty house. Each subclass supplies its own rule here.</p>
     *
     * @return the number of visitors served by this cycle, which is zero when the
     *         attraction refused to run or nobody was waiting
     */
    public abstract int runCycle();

    /**
     * Reports the identifier of this attraction.
     *
     * @return the identifier used for lookups
     */
    public String getAttractionId() {
        return attractionId;
    }

    /**
     * Reports the name of this attraction.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Reports how many visitors one cycle serves.
     *
     * @return the batch size
     */
    public int getVisitorsPerCycle() {
        return visitorsPerCycle;
    }

    /**
     * Reports how many cycles this attraction has completed.
     *
     * @return the number of completed cycles
     */
    public int getCyclesCompleted() {
        return cyclesCompleted;
    }

    /**
     * Reports how many visitors the most recent cycle served.
     *
     * @return the size of the last batch, or zero when the last attempt was refused
     */
    public int getLastCycleServedCount() {
        return lastCycleServed;
    }

    /**
     * Reports the member of staff running this attraction.
     *
     * @return the operator, or null when the attraction is unstaffed
     */
    public Staff getOperator() {
        return operator;
    }

    /**
     * Reports whether an operator is currently assigned.
     *
     * @return true when somebody is running this attraction
     */
    public boolean hasOperator() {
        return operator != null;
    }

    /**
     * Reports how many visitors are waiting.
     *
     * @return the size of the waiting line
     */
    public synchronized int getWaitingCount() {
        return waitingLine.size();
    }

    /**
     * Reports whether anybody is waiting.
     *
     * @return true when at least one visitor is in the line
     */
    public synchronized boolean hasVisitorsWaiting() {
        return !waitingLine.isEmpty();
    }

    /**
     * Reports how many visitors this attraction has served.
     *
     * @return the size of the visit history
     */
    public synchronized int getVisitHistorySize() {
        return visitHistory.size();
    }

    /**
     * Assigns the member of staff who will run this attraction.
     *
     * @param staff the member of staff taking over, or null to clear the assignment
     * @return true when the assignment changed
     */
    public synchronized boolean assignOperator(Staff staff) {
        if (staff == null) {
            Output.log("OPERATOR | " + attractionId + " | no staff member was supplied");
            return false;
        }
        if (operator != null) {
            Output.log("OPERATOR | " + attractionId + " | " + operator.getLabel()
                    + " is replaced by " + staff.getLabel());
        } else {
            Output.log("OPERATOR | " + attractionId + " | " + staff.getLabel()
                    + " is now running " + name);
        }
        operator = staff;
        return true;
    }

    /**
     * Removes the current operator, leaving the attraction unstaffed and unable to run.
     *
     * @return true when an operator was removed
     */
    public synchronized boolean removeOperator() {
        if (operator == null) {
            Output.log("OPERATOR | " + attractionId + " | there is no operator to remove");
            return false;
        }
        Output.log("OPERATOR | " + attractionId + " | " + operator.getLabel()
                + " has stopped running " + name);
        operator = null;
        return true;
    }

    /**
     * Adds a visitor to the end of the waiting line.
     *
     * @param visitor the visitor joining the line
     * @throws IllegalArgumentException if the visitor is null
     */
    public synchronized void addVisitorToLine(Visitor visitor) {
        if (visitor == null) {
            throw new IllegalArgumentException("A visitor is required to join the line.");
        }
        waitingLine.addLast(visitor);
        Output.log("QUEUE | " + attractionId + " | " + visitor.getLabel()
                + " joined the line, position " + waitingLine.size());
    }

    /**
     * Removes and returns the visitor who has waited longest.
     *
     * @return the visitor at the front of the line, or null when the line is empty
     */
    public synchronized Visitor removeNextVisitorFromLine() {
        Visitor next = waitingLine.pollFirst();
        if (next == null) {
            Output.log("QUEUE | " + attractionId + " | the line is empty, nobody can be served");
            return null;
        }
        Output.log("QUEUE | " + attractionId + " | " + next.getLabel()
                + " was taken from the front of the line, " + Output.visitors(waitingLine.size())
                + " still waiting");
        return next;
    }

    /**
     * Displays everybody waiting, in the order they joined the line.
     */
    public synchronized void displayWaitingLine() {
        Output.log("QUEUE | " + attractionId + " | waiting line, in arrival order ("
                + Output.visitors(waitingLine.size()) + "):");
        if (waitingLine.isEmpty()) {
            System.out.println("    (nobody is waiting)");
            return;
        }
        int position = 1;
        for (Visitor visitor : waitingLine) {
            System.out.println("    " + position + ". " + visitor);
            position++;
        }
    }

    /**
     * Records that this attraction served a visitor.
     *
     * @param visitor the visitor who was served
     * @throws IllegalArgumentException if the visitor is null
     */
    public synchronized void recordVisitorInHistory(Visitor visitor) {
        if (visitor == null) {
            throw new IllegalArgumentException("A visitor is required to enter the history.");
        }
        visitHistory.add(visitor);
        Output.log("HISTORY | " + attractionId + " | recorded " + visitor.getLabel()
                + ", " + Output.visitors(visitHistory.size()) + " in the history");
    }

    /**
     * Checks whether a visitor already appears in the visit history.
     *
     * <p>{@code List.contains} uses {@link Visitor#equals(Object)}, which compares the
     * visitor identifier, so the same person is recognised even when a different object
     * describes them.</p>
     *
     * @param visitor the visitor to look for
     * @return true when that visitor has been served at least once
     */
    public synchronized boolean isInVisitHistory(Visitor visitor) {
        boolean found = visitor != null && visitHistory.contains(visitor);
        Output.log("HISTORY | " + attractionId + " | " + (visitor == null ? "no visitor given" : visitor.getLabel())
                + (found ? " is in the history" : " is not in the history"));
        return found;
    }

    /**
     * Displays the visit history in the order visitors were served.
     */
    public synchronized void displayVisitHistory() {
        Output.log("HISTORY | " + attractionId + " | visit history, in service order ("
                + Output.visitors(visitHistory.size()) + "):");
        if (visitHistory.isEmpty()) {
            System.out.println("    (nobody has been served yet)");
            return;
        }
        int position = 1;
        for (Visitor visitor : visitHistory) {
            System.out.println("    " + position + ". " + visitor);
            position++;
        }
    }

    /**
     * Displays the visit history ordered by the visitor's age.
     *
     * <p>The ordering comes from {@link Visitor#compareTo(Visitor)}, so no comparator is
     * needed here: {@code Collections.sort} uses the visitors' natural order. The
     * history itself keeps service order; only the copy is sorted.</p>
     */
    public synchronized void displayVisitHistoryByAge() {
        List<Visitor> ordered = new ArrayList<>(visitHistory);
        Collections.sort(ordered);
        Output.log("HISTORY | " + attractionId + " | visit history, ordered by age (youngest first):");
        if (ordered.isEmpty()) {
            System.out.println("    (nobody has been served yet)");
            return;
        }
        int position = 1;
        for (Visitor visitor : ordered) {
            System.out.println("    " + position + ". age " + visitor.getAge() + " - " + visitor);
            position++;
        }
    }

    /**
     * Displays the visit history ordered by name, then by visitor id for visitors who
     * share a name.
     *
     * <p>This order is independent of age and comes from a {@link Comparator} built on
     * the fly, which is the mechanism used when the natural order is not the one you
     * want.</p>
     */
    public synchronized void displayVisitHistoryByNameThenId() {
        List<Visitor> ordered = new ArrayList<>(visitHistory);
        Comparator<Visitor> byNameThenId =
                Comparator.comparing(Visitor::getName).thenComparing(Visitor::getId);
        ordered.sort(byNameThenId);
        Output.log("HISTORY | " + attractionId
                + " | visit history, ordered by name then by visitor id (age not used):");
        if (ordered.isEmpty()) {
            System.out.println("    (nobody has been served yet)");
            return;
        }
        int position = 1;
        for (Visitor visitor : ordered) {
            System.out.println("    " + position + ". " + visitor.getName()
                    + " [id " + visitor.getId() + "]");
            position++;
        }
    }

    /**
     * Takes up to the requested number of visitors from the front of the line and
     * records them in the history.
     *
     * <p>This is the shared half of running a cycle: both kinds of attraction do exactly
     * this once their own rule says a cycle may run.</p>
     *
     * @param requested the greatest number of visitors to serve
     * @return the number taken and recorded; a partial batch when the line runs short
     */
    protected synchronized int serveVisitorsFromLine(int requested) {
        int taken = 0;
        while (taken < requested && !waitingLine.isEmpty()) {
            Visitor next = waitingLine.pollFirst();
            visitHistory.add(next);
            taken++;
            Output.log("SERVE | " + attractionId + " | " + next.getLabel()
                    + " moves from the line into the visit history");
        }
        return taken;
    }

    /**
     * Marks one cycle as completed and remembers how big the batch was.
     *
     * @param servedVisitors the number of visitors the cycle served
     */
    protected synchronized void completeCycle(int servedVisitors) {
        cyclesCompleted++;
        lastCycleServed = servedVisitors;
        Output.log("CYCLE | " + attractionId + " | cycle " + cyclesCompleted + " completed, serving "
                + Output.visitors(servedVisitors));
    }

    /**
     * Restores the number of cycles this attraction had completed when it was saved.
     *
     * <p>Only the backup code calls this, when rebuilding an attraction from a file; a
     * restored park must report the same cycle count as the park that was saved.</p>
     *
     * @param cycles the number of cycles to restore; must not be negative
     * @throws IllegalArgumentException if the count is negative
     */
    public synchronized void restoreCycleCount(int cycles) {
        if (cycles < 0) {
            throw new IllegalArgumentException("A cycle count cannot be negative: " + cycles);
        }
        this.cyclesCompleted = cycles;
    }

    /**
     * Reports who is waiting, as a copy the caller may keep while the park keeps working.
     *
     * @return a new list holding the waiting visitors in arrival order
     */
    public synchronized List<Visitor> getWaitingLineSnapshot() {
        return new ArrayList<>(waitingLine);
    }

    /**
     * Reports who has been served, as a copy the caller may keep.
     *
     * @return a new list holding the served visitors in service order
     */
    public synchronized List<Visitor> getVisitHistorySnapshot() {
        return new ArrayList<>(visitHistory);
    }

    /**
     * Reports all details of this attraction in a readable form.
     *
     * @return the kind, id, name, operator, batch size, queue and history counts
     */
    @Override
    public String toString() {
        String operatorText = operator == null ? "unstaffed" : operator.getLabel();
        return getKind() + " { id " + attractionId + " | " + name + " | operator " + operatorText
                + " | " + visitorsPerCycle + " per cycle | " + getCyclesCompleted() + " cycle(s) run"
                + " | " + Output.visitors(getWaitingCount()) + " waiting"
                + " | " + Output.visitors(getVisitHistorySize()) + " served }";
    }
}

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
class Ride extends Attraction implements Inspectable {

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
class Show extends Attraction {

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


/**
 * The park-wide tally of visitors served, shared by every attraction running at the
 * same time (Part 8).
 *
 * <p>A plain {@code int} field would be unsafe here. Two worker threads can read the
 * same old value, each add its own amount and write the result back, so one of the two
 * increments is silently lost. {@link AtomicInteger} performs the read-modify-write
 * as a single atomic operation, so the total is always correct however the threads
 * interleave.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
class VisitorCounter {

    /** The park-wide total of visitors served, updated safely from many threads. */
    private final AtomicInteger totalServed = new AtomicInteger(0);

    /**
     * Adds the number of visitors served by one cycle to the park-wide total.
     *
     * @param servedVisitors the number served by the cycle just finished; must not be negative
     * @throws IllegalArgumentException if the count is negative
     */
    public void addVisitorsServed(int servedVisitors) {
        if (servedVisitors < 0) {
            throw new IllegalArgumentException("Served count cannot be negative: " + servedVisitors);
        }
        totalServed.addAndGet(servedVisitors);
    }

    /**
     * Reports the park-wide total accumulated so far.
     *
     * @return the total number of visitors served across all attractions
     */
    public int getTotalServed() {
        return totalServed.get();
    }

    /**
     * Clears the tally, ready for a new demonstration run.
     */
    public void reset() {
        totalServed.set(0);
    }
}

/**
 * Runs one attraction's cycles on a worker thread (Part 8).
 *
 * <p>Each instance is handed to a thread pool as an independent job: the job runs the
 * requested number of cycles and adds every batch it served to the park-wide
 * {@link VisitorCounter}. Because each attraction keeps its own line and history, the
 * jobs do not share those structures — the only shared state is the counter, which is
 * safe to update from many threads at once.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class AttractionRunner implements Runnable {

    /** The attraction whose cycles this job runs. */
    private final Attraction attraction;

    /** How many cycles this job asks the attraction to run. */
    private final int cyclesToRun;

    /** The park-wide tally every finished cycle contributes to. */
    private final VisitorCounter counter;

    /**
     * Builds a job for one attraction.
     *
     * @param attraction the attraction to run
     * @param cyclesToRun how many cycles to run; must not be negative
     * @param counter the park-wide tally to update
     * @throws IllegalArgumentException if an argument is null or the cycle count is negative
     */
    public AttractionRunner(Attraction attraction, int cyclesToRun, VisitorCounter counter) {
        if (attraction == null) {
            throw new IllegalArgumentException("An attraction is required to run.");
        }
        if (counter == null) {
            throw new IllegalArgumentException("A counter is required to record the work.");
        }
        if (cyclesToRun < 0) {
            throw new IllegalArgumentException("A runner needs a cycle count of zero or more.");
        }
        this.attraction = attraction;
        this.cyclesToRun = cyclesToRun;
        this.counter = counter;
    }

    /**
     * Runs the cycles and reports each batch to the park-wide tally.
     *
     * <p>A cycle that the attraction refuses serves nobody, so it contributes zero and
     * the tally stays correct.</p>
     */
    @Override
    public void run() {
        String worker = Thread.currentThread().getName();
        Output.log("WORKER | " + worker + " starts " + cyclesToRun + " cycle(s) for "
                + attraction.getAttractionId());
        int servedByThisWorker = 0;
        for (int cycle = 1; cycle <= cyclesToRun; cycle++) {
            int served = attraction.runCycle();
            counter.addVisitorsServed(served);
            servedByThisWorker += served;
        }
        Output.log("WORKER | " + worker + " finished " + attraction.getAttractionId()
                + " after serving " + Output.visitors(servedByThisWorker));
    }

    /**
     * Runs one attraction's cycles on a worker thread and prints the shared total.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Output.banner("ATTRACTION RUNNER - this class on its own");
        Ride ride = new Ride(Ask.text("ride id", "R501"), Ask.text("ride name", "Comet Coaster"),
                Ask.number("seats per cycle", 3));
        ride.assignOperator(new Staff("108", "Ms Nia Patel", 31));
        int howMany = Ask.number("Visitors to queue", 9);
        for (int number = 1; number <= howMany; number++) {
            ride.addVisitorToLine(new Visitor(String.valueOf(4000 + number), "Visitor " + number, 20 + number));
        }
        int cycles = Ask.number("Cycles for the worker to run", 3);
        VisitorCounter counter = new VisitorCounter();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Future<?> job = pool.submit(new AttractionRunner(ride, cycles, counter));
        pool.shutdown();
        try {
            pool.awaitTermination(30, TimeUnit.SECONDS);
            job.get();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException failed) {
            Output.log("the worker failed: " + failed.getMessage());
        }
        Output.result("visitors served", counter.getTotalServed());
        Output.result("cycles completed", ride.getCyclesCompleted());
        Output.result("seats recorded in the history", ride.getVisitHistorySize());
    }
}
