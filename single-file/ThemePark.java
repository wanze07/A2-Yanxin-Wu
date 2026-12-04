/*
 * PROG2004 Assessment 2 - the whole theme park in one file.
 *
 * <p>Every class of the multi-file project is nested here, so this single source
 * file compiles and runs on its own: {@code javac ThemePark.java} then
 * {@code java ThemePark}. The classes are unchanged; only their nesting differs.
 * </p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

public class ThemePark {

    /**
     * Runs the demonstration: all eight parts, one part, or the typing front desk.
     *
     * @param args optionally a part number from 1 to 8, or {@code interactive}
     */
    public static void main(String[] args) {
        AssignmentTwo.main(args);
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
    public static final class Output {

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
    public static class VisitorCounter {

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
    public abstract static class Person {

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
    public static class Visitor extends Person implements Comparable<Visitor> {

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
    public static class Staff extends Person {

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
    public abstract static class Attraction {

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
    public static class Ride extends Attraction implements Inspectable {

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
    public static class Show extends Attraction {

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
    public static class Toilet implements Inspectable {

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

    /**
     * The whole park: the collection of attractions management works with at once.
     *
     * <p>Three different collections are used here, each for a different job:</p>
     * <ul>
     *   <li>A {@code HashMap} maps an attraction identifier to its attraction. Looking one
     *       up by id is a single step rather than a walk through every attraction.</li>
     *   <li>An {@code ArrayList} keeps the attractions in the order they were registered, so
     *       reports can be printed in a stable, readable order.</li>
     *   <li>A {@code HashSet} unites the visitors of every history without duplicates, which
     *       is exactly what "distinct visitors the park has admitted" means.</li>
     * </ul>
     *
     * @author Yanxin Wu
     * @version 1.0
     */
    public static class ParkManager {

        /** Attractions indexed by their identifier, so a lookup needs no search. */
        private final Map<String, Attraction> attractionsById = new HashMap<>();

        /** The same attractions in registration order, used for readable reports. */
        private final List<Attraction> registrationOrder = new ArrayList<>();

        /** Staff admitted to the park, keyed by identifier, in the order they were typed in. */
        private final Map<String, Staff> staffById = new LinkedHashMap<>();

        /** Visitors admitted to the park, keyed by identifier, in the order they were typed in. */
        private final Map<String, Visitor> visitorById = new LinkedHashMap<>();

        /**
         * Registers a member of staff with the park, so staff typed in are saved and listed
         * even before they are given an attraction to run.
         *
         * @param staff the staff member to add
         * @return true when the staff member was added, false when that identifier is taken
         * @throws IllegalArgumentException if the staff member is null
         */
        public boolean registerStaff(Staff staff) {
            if (staff == null) {
                throw new IllegalArgumentException("A staff member is required to register.");
            }
            if (staffById.containsKey(staff.getId())) {
                Output.log("PARK | staff " + staff.getId() + " is already registered, registration refused");
                return false;
            }
            staffById.put(staff.getId(), staff);
            return true;
        }

        /**
         * Registers a visitor with the park, so a visitor typed in is saved and listed before
         * they have joined a line.
         *
         * @param visitor the visitor to add
         * @return true when the visitor was added, false when that identifier is taken
         * @throws IllegalArgumentException if the visitor is null
         */
        public boolean registerVisitor(Visitor visitor) {
            if (visitor == null) {
                throw new IllegalArgumentException("A visitor is required to register.");
            }
            if (visitorById.containsKey(visitor.getId())) {
                Output.log("PARK | visitor " + visitor.getId() + " is already registered, registration refused");
                return false;
            }
            visitorById.put(visitor.getId(), visitor);
            return true;
        }

        /**
         * Reports the staff registered with the park, in the order they were registered.
         *
         * @return an unmodifiable view of the registered staff
         */
        public Collection<Staff> getAllStaff() {
            return Collections.unmodifiableCollection(staffById.values());
        }

        /**
         * Reports the visitors registered with the park, in the order they were registered.
         *
         * @return an unmodifiable view of the registered visitors
         */
        public Collection<Visitor> getAllVisitors() {
            return Collections.unmodifiableCollection(visitorById.values());
        }

        /**
         * Registers an attraction with the park.
         *
         * @param attraction the attraction to add
         * @return true when the attraction was added
         * @throws IllegalArgumentException if the attraction is null
         */
        public boolean registerAttraction(Attraction attraction) {
            if (attraction == null) {
                throw new IllegalArgumentException("An attraction is required to register.");
            }
            String id = attraction.getAttractionId();
            if (attractionsById.containsKey(id)) {
                Output.log("PARK | " + id + " is already registered, registration refused");
                return false;
            }
            attractionsById.put(id, attraction);
            registrationOrder.add(attraction);
            Output.log("PARK | registered " + attraction.getKind() + " " + id + " (" + attraction.getName() + ")");
            return true;
        }

        /**
         * Finds an attraction by its identifier in a single step.
         *
         * @param attractionId the identifier to look for
         * @return the attraction, or null when no attraction uses that identifier
         */
        public Attraction findAttraction(String attractionId) {
            if (attractionId == null || attractionId.isBlank()) {
                Output.log("PARK | a blank attraction id cannot be looked up");
                return null;
            }
            Attraction found = attractionsById.get(attractionId.trim());
            if (found == null) {
                Output.log("PARK | no attraction is registered under id " + attractionId.trim());
            } else {
                Output.log("PARK | id " + attractionId.trim() + " resolved to " + found.getKind()
                        + " " + found.getName());
            }
            return found;
        }

        /**
         * Reports all attractions in registration order.
         *
         * @return an unmodifiable view of the attractions, in registration order
         */
        public List<Attraction> getAllAttractions() {
            return Collections.unmodifiableList(registrationOrder);
        }

        /**
         * Reports how many attractions are registered.
         *
         * @return the number of attractions
         */
        public int getAttractionCount() {
            return registrationOrder.size();
        }

        /**
         * Displays every registered attraction with its current state.
         */
        public void displayAllAttractions() {
            Output.log("PARK | " + getAttractionCount() + " attraction(s) registered, in registration order:");
            if (registrationOrder.isEmpty()) {
                System.out.println("    (no attractions registered)");
                return;
            }
            for (Attraction attraction : registrationOrder) {
                System.out.println("    " + attraction);
            }
        }

        /**
         * Reports how many seats one attraction has served during the day.
         *
         * <p>A seat is one admission, so a visitor who came three times counts three times
         * here: the size of the visit history is exactly that number.</p>
         *
         * @param attractionId the identifier of the attraction
         * @return the number of seats served, or zero when the attraction is unknown
         */
        public int getSeatCountFor(String attractionId) {
            Attraction attraction = attractionsById.get(keyOf(attractionId));
            if (attraction == null) {
                Output.log("PARK | seats cannot be reported, id " + attractionId + " is not registered");
                return 0;
            }
            return attraction.getVisitHistorySize();
        }

        /**
         * Turns a given identifier into the key the map uses, so a missing identifier looks
         * itself up as the empty string instead of failing.
         *
         * @param attractionId the identifier as it arrived, possibly null
         * @return the identifier trimmed, never null
         */
        private static String keyOf(String attractionId) {
            return attractionId == null ? "" : attractionId.trim();
        }

        /**
         * Displays the number of seats each attraction has served.
         */
        public void displaySeatsPerAttraction() {
            Output.log("PARK | seats served by each attraction:");
            if (registrationOrder.isEmpty()) {
                System.out.println("    (no attractions registered)");
                return;
            }
            int total = 0;
            for (Attraction attraction : registrationOrder) {
                int seats = attraction.getVisitHistorySize();
                total += seats;
                System.out.println("    " + attraction.getAttractionId() + " (" + attraction.getName()
                        + "): " + seats + " seat(s)");
            }
            System.out.println("    total seats across the park: " + total);
        }

        /**
         * Collects the visitors the park has admitted, counting each person once.
         *
         * <p>A {@code HashSet} decides "already held" with {@link Visitor#equals(Object)} and
         * {@link Visitor#hashCode()}, which compare the visitor identifier. The same person
         * served at three attractions therefore enters the set once.</p>
         *
         * @return the distinct visitors admitted across all attractions
         */
        public Set<Visitor> collectDistinctVisitors() {
            Set<Visitor> distinct = new HashSet<>();
            for (Attraction attraction : registrationOrder) {
                distinct.addAll(attraction.getVisitHistorySnapshot());
            }
            return distinct;
        }

        /**
         * Reports how many different visitors the park has admitted during the day.
         *
         * @return the number of distinct visitors
         */
        public int getDistinctVisitorCount() {
            int count = collectDistinctVisitors().size();
            Output.log("PARK | " + count + " distinct visitor(s) admitted across all attractions");
            return count;
        }

        /**
         * Reports every visitor the park has admitted, ordered by visitor id so the result is
         * stable and easy to read.
         *
         * @return the distinct visitors in id order
         */
        public List<Visitor> getDistinctVisitorsInIdOrder() {
            List<Visitor> ordered = new ArrayList<>(collectDistinctVisitors());
            ordered.sort((first, second) -> first.getId().compareTo(second.getId()));
            return ordered;
        }

        /**
         * Reports the visitors of one attraction's history, for comparison after a restore.
         *
         * @param attractionId the identifier of the attraction
         * @return the served visitors, or an empty list when the attraction is unknown
         */
        public Collection<Visitor> getHistoryOf(String attractionId) {
            Attraction attraction = attractionsById.get(keyOf(attractionId));
            if (attraction == null) {
                return Collections.emptyList();
            }
            return attraction.getVisitHistorySnapshot();
        }

        /**
         * Reports the waiting visitors of one attraction, for comparison after a restore.
         *
         * @param attractionId the identifier of the attraction
         * @return the waiting visitors, or an empty list when the attraction is unknown
         */
        public Collection<Visitor> getQueueOf(String attractionId) {
            Attraction attraction = attractionsById.get(keyOf(attractionId));
            if (attraction == null) {
                return Collections.emptyList();
            }
            return attraction.getWaitingLineSnapshot();
        }
    }

    /**
     * Backs the park up to a text file and restores it afterwards.
     *
     * <p>One file holds the whole park, one record per line, with the values separated by a
     * vertical bar. Records appear in groups: people first, then attractions, then the
     * references that say who is waiting and who has been served.</p>
     *
     * <p>The three rules the brief asks for are all enforced here:</p>
     * <ul>
     *   <li>Every read and write happens inside try-with-resources, so the file is closed
     *       whether the work succeeds or throws.</li>
     *   <li>A missing or unreadable file is reported and the restore returns no park instead
     *       of crashing the program.</li>
     *   <li>A malformed line is reported with its line number and skipped, so one bad record
     *       never costs the rest of the park's data.</li>
     * </ul>
     *
     * <p>Inspection state is not saved: it describes an inspection happening right now, not
     * durable park data. Everything the brief names — attractions, their operators, the
     * visitors waiting in each line and the visitors in each history — is saved.</p>
     *
     * @author Yanxin Wu
     * @version 1.0
     */
    public static final class ParkStorage {

        /** The file name used when the caller does not choose one. */
        public static final String DEFAULT_FILE_NAME = "park-data.txt";

        /** The character that separates the values of one record. */
        private static final String SEPARATOR = "|";

        /** The record type for a member of staff. */
        private static final String TYPE_STAFF = "STAFF";

        /** The record type for a visitor. */
        private static final String TYPE_VISITOR = "VISITOR";

        /** The record type for an attraction. */
        private static final String TYPE_ATTRACTION = "ATTRACTION";

        /** The record type for a visitor waiting in a line. */
        private static final String TYPE_QUEUE = "QUEUE";

        /** The record type for a visitor in a history. */
        private static final String TYPE_HISTORY = "HISTORY";

        /**
         * Utility class: it only holds static helpers and must never be instantiated.
         */
        private ParkStorage() {
            // no instances required
        }

        /**
         * Saves every attraction of the park, its operator, its waiting line and its history.
         *
         * @param park     the park to save
         * @param fileName the file to write, created or replaced
         * @return true when the whole park was written
         * @throws IllegalArgumentException if the park is null or the file name is blank
         */
        public static boolean save(ParkManager park, String fileName) {
            if (park == null) {
                throw new IllegalArgumentException("A park is required to save.");
            }
            if (fileName == null || fileName.isBlank()) {
                throw new IllegalArgumentException("A file name is required to save.");
            }

            Map<String, Staff> staffById = new LinkedHashMap<>();
            Map<String, Visitor> visitorById = new LinkedHashMap<>();
            for (Staff staff : park.getAllStaff()) {
                staffById.putIfAbsent(staff.getId(), staff);
            }
            for (Visitor visitor : park.getAllVisitors()) {
                visitorById.putIfAbsent(visitor.getId(), visitor);
            }
            for (Attraction attraction : park.getAllAttractions()) {
                if (attraction.getOperator() != null) {
                    staffById.putIfAbsent(attraction.getOperator().getId(), attraction.getOperator());
                }
                for (Visitor visitor : attraction.getWaitingLineSnapshot()) {
                    visitorById.putIfAbsent(visitor.getId(), visitor);
                }
                for (Visitor visitor : attraction.getVisitHistorySnapshot()) {
                    visitorById.putIfAbsent(visitor.getId(), visitor);
                }
            }

            Path path = Paths.get(fileName);
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                for (Staff staff : staffById.values()) {
                    writer.write(join(TYPE_STAFF, staff.getId(), staff.getName(),
                            String.valueOf(staff.getAge()), staff.getRole()));
                    writer.newLine();
                }
                for (Visitor visitor : visitorById.values()) {
                    writer.write(join(TYPE_VISITOR, visitor.getId(), visitor.getName(),
                            String.valueOf(visitor.getAge()), visitor.getTicketType()));
                    writer.newLine();
                }
                for (Attraction attraction : park.getAllAttractions()) {
                    String operatorId = attraction.getOperator() == null
                            ? "" : attraction.getOperator().getId();
                    writer.write(join(TYPE_ATTRACTION, attraction.getKind(),
                            attraction.getAttractionId(), attraction.getName(),
                            String.valueOf(attraction.getVisitorsPerCycle()),
                            String.valueOf(attraction.getCyclesCompleted()), operatorId));
                    writer.newLine();
                }
                for (Attraction attraction : park.getAllAttractions()) {
                    for (Visitor visitor : attraction.getWaitingLineSnapshot()) {
                        writer.write(join(TYPE_QUEUE, attraction.getAttractionId(), visitor.getId()));
                        writer.newLine();
                    }
                }
                for (Attraction attraction : park.getAllAttractions()) {
                    for (Visitor visitor : attraction.getVisitHistorySnapshot()) {
                        writer.write(join(TYPE_HISTORY, attraction.getAttractionId(), visitor.getId()));
                        writer.newLine();
                    }
                }
            } catch (IOException failure) {
                Output.log("BACKUP | failed to write " + fileName + ": " + failure.getMessage());
                return false;
            }

            int records = staffById.size() + visitorById.size() + park.getAttractionCount();
            Output.log("BACKUP | saved " + park.getAttractionCount() + " attraction(s), "
                    + staffById.size() + " staff member(s) and " + visitorById.size()
                    + " visitor(s) to " + fileName);
            Output.log("BACKUP | " + fileName + " holds " + records
                    + " definition record(s) plus the queue and history references");
            return true;
        }

        /**
         * Loads a park back from the file written by {@link #save(ParkManager, String)}.
         *
         * @param fileName the file to read
         * @return the restored park, or null when the file is missing or cannot be read
         * @throws IllegalArgumentException if the file name is blank
         */
        public static ParkManager load(String fileName) {
            if (fileName == null || fileName.isBlank()) {
                throw new IllegalArgumentException("A file name is required to load.");
            }
            Path path = Paths.get(fileName);
            if (!Files.exists(path)) {
                Output.log("RESTORE | the file " + fileName + " does not exist, nothing was restored");
                return null;
            }

            Map<String, Staff> staffById = new HashMap<>();
            Map<String, Visitor> visitorById = new HashMap<>();
            Map<String, Attraction> attractionsById = new LinkedHashMap<>();
            List<String[]> queueReferences = new ArrayList<>();
            List<String[]> historyReferences = new ArrayList<>();
            int lineNumber = 0;
            int skippedLines = 0;

            try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    if (line.isBlank()) {
                        continue;
                    }
                    try {
                        readLine(line, staffById, visitorById, attractionsById,
                                queueReferences, historyReferences);
                    } catch (RuntimeException malformed) {
                        skippedLines++;
                        Output.log("RESTORE | line " + lineNumber + " skipped: " + malformed.getMessage());
                    }
                }
            } catch (IOException failure) {
                Output.log("RESTORE | could not read " + fileName + ": " + failure.getMessage());
                return null;
            }

            ParkManager park = new ParkManager();
            for (Attraction attraction : attractionsById.values()) {
                if (!park.registerAttraction(attraction)) {
                    skippedLines++;
                    Output.log("RESTORE | duplicate attraction id " + attraction.getAttractionId() + " skipped");
                }
            }
            skippedLines += attachReferences(queueReferences, "waiting line",
                    attractionsById, visitorById);
            skippedLines += attachReferences(historyReferences, "history",
                    attractionsById, visitorById);
            for (Staff staff : staffById.values()) {
                park.registerStaff(staff);
            }
            for (Visitor visitor : visitorById.values()) {
                park.registerVisitor(visitor);
            }

            Output.log("RESTORE | restored " + park.getAttractionCount() + " attraction(s), "
                    + staffById.size() + " staff member(s) and " + visitorById.size()
                    + " visitor(s) from " + fileName);
            Output.log("RESTORE | " + skippedLines + " line(s) could not be used and were skipped");
            return park;
        }

        /**
         * Reads one line and stores the record it carries.
         *
         * @param line            the line to read
         * @param staffById       the staff found so far, keyed by id
         * @param visitorById     the visitors found so far, keyed by id
         * @param attractionsById the attractions found so far, keyed by id
         * @param queueReferences the queue references found so far
         * @param historyReferences the history references found so far
         * @throws RuntimeException when the line is not in the expected format
         */
        private static void readLine(String line,
                                     Map<String, Staff> staffById,
                                     Map<String, Visitor> visitorById,
                                     Map<String, Attraction> attractionsById,
                                     List<String[]> queueReferences,
                                     List<String[]> historyReferences) {
            String[] values = line.split(Pattern.quote(SEPARATOR), -1);
            String type = values[0].trim().toUpperCase();
            switch (type) {
                case TYPE_STAFF -> {
                    requireValues(values, 5, TYPE_STAFF);
                    Staff staff = new Staff(values[1], values[2],
                            Integer.parseInt(values[3].trim()), values[4]);
                    staffById.put(staff.getId(), staff);
                }
                case TYPE_VISITOR -> {
                    requireValues(values, 5, TYPE_VISITOR);
                    Visitor visitor = new Visitor(values[1], values[2],
                            Integer.parseInt(values[3].trim()), values[4]);
                    visitorById.put(visitor.getId(), visitor);
                }
                case TYPE_ATTRACTION -> {
                    requireValues(values, 7, TYPE_ATTRACTION);
                    String kind = values[1].trim();
                    String attractionId = values[2];
                    String name = values[3];
                    int perCycle = Integer.parseInt(values[4].trim());
                    int cycles = Integer.parseInt(values[5].trim());
                    String operatorId = values[6].trim();
                    Attraction attraction;
                    if ("Ride".equalsIgnoreCase(kind)) {
                        attraction = new Ride(attractionId, name, perCycle);
                    } else if ("Show".equalsIgnoreCase(kind)) {
                        attraction = new Show(attractionId, name, perCycle);
                    } else {
                        throw new IllegalArgumentException("unknown attraction kind '" + kind + "'");
                    }
                    attraction.restoreCycleCount(cycles);
                    if (!operatorId.isEmpty()) {
                        Staff operator = staffById.get(operatorId);
                        if (operator == null) {
                            throw new IllegalArgumentException(
                                    "the operator " + operatorId + " of " + attractionId + " was not found");
                        }
                        attraction.assignOperator(operator);
                    }
                    if (attractionsById.containsKey(attractionId)) {
                        throw new IllegalArgumentException("duplicate attraction id '" + attractionId + "'");
                    }
                    attractionsById.put(attractionId, attraction);
                }
                case TYPE_QUEUE, TYPE_HISTORY -> {
                    requireValues(values, 3, type);
                    String[] reference = {values[1].trim(), values[2].trim()};
                    if (TYPE_QUEUE.equals(type)) {
                        queueReferences.add(reference);
                    } else {
                        historyReferences.add(reference);
                    }
                }
                default -> throw new IllegalArgumentException("unknown record type '" + values[0] + "'");
            }
        }

        /**
         * Checks that a record carries the number of values its type requires.
         *
         * @param values   the values read from the line
         * @param expected the number of values the type requires
         * @param type     the record type, used in the error message
         * @throws IllegalArgumentException when the line is short or long
         */
        private static void requireValues(String[] values, int expected, String type) {
            if (values.length != expected) {
                throw new IllegalArgumentException(
                        "a " + type + " record needs " + (expected - 1) + " value(s) after its type, got "
                                + (values.length - 1));
            }
        }

        /**
         * Attaches the queue and history references to the attractions they belong to.
         *
         * @param references      the references to attach, each holding an attraction id and a visitor id
         * @param description     what the references describe, used in the messages
         * @param attractionsById the attractions keyed by id
         * @param visitorById     the visitors keyed by id
         * @return the number of references that could not be used
         */
        private static int attachReferences(List<String[]> references,
                                            String description,
                                            Map<String, Attraction> attractionsById,
                                            Map<String, Visitor> visitorById) {
            int problems = 0;
            for (String[] reference : references) {
                Attraction attraction = attractionsById.get(reference[0]);
                Visitor visitor = visitorById.get(reference[1]);
                if (attraction == null || visitor == null) {
                    problems++;
                    Output.log("RESTORE | " + description + " reference " + reference[0] + " -> "
                            + reference[1] + " points at something that is not in the file");
                    continue;
                }
                if ("waiting line".equals(description)) {
                    attraction.addVisitorToLine(visitor);
                } else {
                    attraction.recordVisitorInHistory(visitor);
                }
            }
            return problems;
        }

        /**
         * Joins the values of one record with the separator.
         *
         * @param values the values of the record, the record type first
         * @return the record as a single line
         */
        private static String join(String... values) {
            return String.join(SEPARATOR, values);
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
    public static class AttractionRunner implements Runnable {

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
    }

    /**
     * A typing front desk for the theme park: the operator of the program types in the
     * visitors, the staff, the attractions and what happens to them.
     *
     * <p>This is the interactive counterpart of {@link AssignmentTwo}. The demonstration
     * class runs a fixed script so the marker can compare the console output with
     * {@code sample-output.txt}; this class lets the same objects be driven by hand, one
     * choice at a time, exactly like the front desk of the first assignment.</p>
     *
     * <p>Every value is read line by line rather than token by token, so names such as
     * "Alice Chen" may contain a space. Pressing Enter on an empty line accepts the default
     * shown in the square brackets. Reaching the end of the input (the user presses
     * Ctrl+Z then Enter, or the input is piped from a file) ends the session cleanly.</p>
     *
     * @author Yanxin Wu
     * @version 1.0
     */
    public static class FrontDesk {

        /** Every visitor typed in so far, keyed by identifier so a line can name one. */
        private final Map<String, Visitor> visitors = new LinkedHashMap<>();

        /** Every staff member typed in so far, keyed by identifier. */
        private final Map<String, Staff> staffMembers = new LinkedHashMap<>();

        /** Every attraction typed in so far, keyed by identifier. */
        private final Map<String, Attraction> attractions = new LinkedHashMap<>();

        /** Toilets are facilities rather than attractions, so they are kept separately. */
        private final Map<String, Toilet> toilets = new LinkedHashMap<>();

        /** Inspections that have been started but not yet finished, keyed by facility id. */
        private final Map<String, Staff> openInspections = new LinkedHashMap<>();

        /** The identifiers registered with the park, so a lookup is only attempted when it can work. */
        private final Set<String> registered = new LinkedHashSet<>();

        /** The park the typed attractions are registered in. */
        private ParkManager park = new ParkManager();

        /** The park-wide total of visitors served, shared with the demonstration class. */
        private final VisitorCounter counter = new VisitorCounter();

        /** Reads the typed input one whole line at a time. */
        private final Scanner input;

        /** The file every typed change is written to without being asked, created on the first change. */
        public static final String AUTO_SAVE_FILE = "park-autosave.txt";

        /** The file the automatic save writes to, or {@code null} when the user switched it off. */
        private String autoSaveFile = AUTO_SAVE_FILE;

        /** The choices that change the park, so the automatic save only runs when there is news. */
        private static final Set<String> TYPING_CHOICES = Set.of(
                "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12");

        /** Set to false when the input ends or the user asks to quit. */
        private boolean running = true;

        /**
         * Builds a front desk that reads from the supplied source of input.
         *
         * @param input where the typed answers come from, never null
         */
        private FrontDesk(Scanner input) {
            this.input = input;
        }

        /**
         * Starts the front desk with its own reader on the keyboard.
         *
         * @param args not used
         */
        public static void main(String[] args) {
            run(new Scanner(System.in));
        }

        /**
         * Runs one front desk session on a reader the caller already owns.
         *
         * <p>The reader is shared rather than recreated so the caller can offer a menu of its
         * own before and after the session without losing typed characters.</p>
         *
         * @param input the reader the session takes its answers from
         */
        public static void run(Scanner input) {
            new FrontDesk(input).serve();
        }

        // ------------------------------------------------------------------------------------
        // The session
        // ------------------------------------------------------------------------------------

        /**
         * Prints the welcome text, then reads one menu choice after another.
         */
        private void serve() {
            printWelcome();
            while (running) {
                String choice = ask("choice (h for the menu, 0 to quit): ");
                if (choice == null) {
                    break;
                }
                if (choice.isEmpty()) {
                    continue;
                }
                if (choice.equalsIgnoreCase("h") || choice.equalsIgnoreCase("menu")
                        || choice.equalsIgnoreCase("help")) {
                    printMenu();
                    continue;
                }
                handle(choice);
            }
            System.out.println();
            System.out.println("Front desk closed. " + visitors.size() + " visitor(s), "
                    + staffMembers.size() + " staff member(s), "
                    + park.getAttractionCount() + " attraction(s) registered, "
                    + counter.getTotalServed() + " visitor(s) served in total.");
            if (autoSaveFile != null) {
                autoSave();
                System.out.println("The park typed in this session is in " + autoSaveFile
                        + " and can be loaded again with 19.");
            }
        }

        /**
         * Runs the menu option the user typed.
         *
         * @param choice the text the user typed at the menu prompt
         */
        private void handle(String choice) {
            try {
                switch (choice.toLowerCase()) {
                    case "1" -> addVisitor();
                    case "2" -> addStaffMember();
                    case "3" -> addRide();
                    case "4" -> addShow();
                    case "5" -> addToilet();
                    case "6" -> registerAttraction();
                    case "7" -> assignOperator();
                    case "8" -> removeOperator();
                    case "9" -> putVisitorInLine();
                    case "10" -> runCycles();
                    case "11" -> beginInspection();
                    case "12" -> finishInspection();
                    case "13" -> showWaitingLine();
                    case "14" -> showVisitHistory();
                    case "15" -> park.displayAllAttractions();
                    case "16" -> park.displaySeatsPerAttraction();
                    case "17" -> showDistinctVisitors();
                    case "18" -> savePark();
                    case "19" -> loadPark();
                    case "20" -> listEverything();
                    case "21" -> toggleAutoSave();
                    case "0", "q", "quit", "exit" -> running = false;
                    default -> System.out.println("  '" + choice + "' is not one of the choices.");
                }
                if (TYPING_CHOICES.contains(choice.toLowerCase()) && running) {
                    autoSave();
                }
            } catch (RuntimeException problem) {
                // A rejected value must not end the session: report it and return to the menu.
                System.out.println("  Rejected: " + problem.getMessage());
            }
        }

        /**
         * Writes the registered park to the automatic file after every change that was typed in.
         *
         * <p>The file is created by the first change, so nothing has to be remembered or
         * asked for, and it is rewritten in place afterwards. A failure is reported once per
         * change and never ends the session.</p>
         */
        private void autoSave() {
            if (autoSaveFile == null) {
                return;
            }
            ParkManager snapshot = parkToSave();
            if (ParkStorage.save(snapshot, autoSaveFile)) {
                System.out.println("  [main] AUTOSAVE | " + snapshot.getAttractionCount()
                        + " attraction(s) and " + snapshot.collectDistinctVisitors().size()
                        + " served visitor(s) written to " + autoSaveFile);
            } else {
                System.out.println("  [main] AUTOSAVE | " + autoSaveFile
                        + " could not be written, the session continues");
            }
        }

        /**
         * Switches the automatic save on or off and reports the new state.
         *
         * <p>Switching it off is useful when a demonstration should leave no files behind;
         * switching it on writes the park straight away, so the file exists from then on.</p>
         */
        private void toggleAutoSave() {
            if (autoSaveFile == null) {
                autoSaveFile = AUTO_SAVE_FILE;
                System.out.println("  automatic save is on, the park is written to " + autoSaveFile);
                autoSave();
                return;
            }
            autoSaveFile = null;
            System.out.println("  automatic save is off, nothing is written until 21 is typed again");
        }

        /**
         * Prints the menu of choices.
         */
        private void printMenu() {
            System.out.println();
            System.out.println("---- FRONT DESK ----------------------------------------------");
            System.out.println("  1  Add a visitor                11  Begin an inspection");
            System.out.println("  2  Add a staff member           12  Finish an inspection");
            System.out.println("  3  Add a ride                   13  Show a waiting line");
            System.out.println("  4  Add a show                   14  Show a visit history");
            System.out.println("  5  Add a toilet                 15  Show every attraction");
            System.out.println("  6  Register an attraction       16  Show seats per attraction");
            System.out.println("  7  Assign an operator           17  Show the distinct visitors");
            System.out.println("  8  Remove the operator          18  Save the park to a file");
            System.out.println("  9  Put a visitor in a line      19  Load the park from a file");
            System.out.println(" 10  Run cycles                   20  List what has been typed in");
            System.out.println(" 21  Turn the automatic save on or off");
            System.out.println("  0  Quit");
            System.out.println("--------------------------------------------------------------");
            System.out.println("  automatic save: "
                    + (autoSaveFile == null ? "off" : "on, every change goes to " + autoSaveFile));
        }

        // ------------------------------------------------------------------------------------
        // Creating people and attractions
        // ------------------------------------------------------------------------------------

        /**
         * Types in a visitor and stores it so a line can refer to it by identifier.
         */
        private void addVisitor() {
            String id = ask("  visitor identifier (digits only): ");
            if (id == null) {
                return;
            }
            String name = ask("  name: ");
            if (name == null) {
                return;
            }
            Integer age = askInt("  age", 25);
            if (age == null) {
                return;
            }
            String ticket = ask("  ticket type [Day Pass]: ", Visitor.DEFAULT_TICKET_TYPE);
            if (ticket == null) {
                return;
            }
            Visitor visitor = new Visitor(id, name, age, ticket);
            visitors.put(visitor.getId(), visitor);
            park.registerVisitor(visitor);
            System.out.println("  Added " + visitor);
        }

        /**
         * Types in a staff member and stores it so an attraction can be operated by it.
         */
        private void addStaffMember() {
            String id = ask("  staff identifier (digits only): ");
            if (id == null) {
                return;
            }
            String name = ask("  name: ");
            if (name == null) {
                return;
            }
            Integer age = askInt("  age", 30);
            if (age == null) {
                return;
            }
            String role = ask("  role [" + Staff.DEFAULT_ROLE + "]: ", Staff.DEFAULT_ROLE);
            if (role == null) {
                return;
            }
            Staff member = new Staff(id, name, age, role);
            staffMembers.put(member.getId(), member);
            park.registerStaff(member);
            System.out.println("  Added " + member);
        }

        /**
         * Types in a ride with the number of seats it serves per cycle.
         */
        private void addRide() {
            String id = ask("  ride identifier (for example R101): ");
            if (id == null) {
                return;
            }
            String name = ask("  name: ");
            if (name == null) {
                return;
            }
            Integer seats = askInt("  seats per cycle", Ride.DEFAULT_SEATS_PER_CYCLE);
            if (seats == null) {
                return;
            }
            Ride ride = new Ride(id, name, seats);
            attractions.put(ride.getAttractionId(), ride);
            System.out.println("  Added " + ride);
        }

        /**
         * Types in a show with the number of seats it admits per performance.
         */
        private void addShow() {
            String id = ask("  show identifier (for example W201): ");
            if (id == null) {
                return;
            }
            String name = ask("  name: ");
            if (name == null) {
                return;
            }
            Integer seats = askInt("  seats per cycle", Show.DEFAULT_SEATS_PER_CYCLE);
            if (seats == null) {
                return;
            }
            Show show = new Show(id, name, seats);
            attractions.put(show.getAttractionId(), show);
            System.out.println("  Added " + show);
        }

        /**
         * Types in a toilet, which is a facility that can be inspected but is not an attraction.
         */
        private void addToilet() {
            String id = ask("  facility identifier (for example T1): ");
            if (id == null) {
                return;
            }
            String name = ask("  name: ");
            if (name == null) {
                return;
            }
            Toilet toilet = new Toilet(id, name);
            toilets.put(toilet.getInspectableId(), toilet);
            System.out.println("  Added " + toilet);
        }

        /**
         * Registers one of the typed attractions with the park.
         */
        private void registerAttraction() {
            String id = ask("  attraction identifier: ");
            if (id == null) {
                return;
            }
            Attraction attraction = attractions.get(id);
            if (attraction == null) {
                System.out.println("  no ride or show has been typed in under id " + id
                        + " (use 3 or 4 to add one).");
                return;
            }
            // ParkManager and Attraction report the outcome themselves, so nothing is echoed here.
            if (park.registerAttraction(attraction)) {
                registered.add(attraction.getAttractionId());
            }
        }

        // ------------------------------------------------------------------------------------
        // Operating an attraction
        // ------------------------------------------------------------------------------------

        /**
         * Assigns a staff member to an attraction, creating the staff member if the
         * identifier has not been typed in yet.
         */
        private void assignOperator() {
            Attraction attraction = pickAttraction();
            if (attraction == null) {
                return;
            }
            Staff member = pickStaffMember();
            if (member == null) {
                return;
            }
            // Attraction logs whether the operator was replaced, so nothing is echoed here.
            attraction.assignOperator(member);
        }

        /**
         * Removes the operator from an attraction.
         */
        private void removeOperator() {
            Attraction attraction = pickAttraction();
            if (attraction == null) {
                return;
            }
            // Attraction reports either the removal or the missing operator itself.
            attraction.removeOperator();
        }

        /**
         * Puts a visitor into the waiting line of an attraction, creating the visitor if the
         * identifier has not been typed in yet.
         */
        private void putVisitorInLine() {
            Attraction attraction = pickAttraction();
            if (attraction == null) {
                return;
            }
            Visitor visitor = pickVisitor();
            if (visitor == null) {
                return;
            }
            attraction.addVisitorToLine(visitor);
        }

        /**
         * Runs a number of cycles on one attraction and reports what they served.
         */
        private void runCycles() {
            Attraction attraction = pickAttraction();
            if (attraction == null) {
                return;
            }
            Integer cycles = askInt("  how many cycles", 1);
            if (cycles == null) {
                return;
            }
            int served = 0;
            for (int cycle = 0; cycle < cycles; cycle++) {
                served += attraction.runCycle();
            }
            counter.addVisitorsServed(served);
            System.out.println("  " + attraction.getAttractionId() + " | " + cycles
                    + " cycle(s) asked for, " + served + " visitor(s) served, "
                    + attraction.getCyclesCompleted() + " cycle(s) completed so far");
            System.out.println("  park-wide total served: " + counter.getTotalServed());
        }

        // ------------------------------------------------------------------------------------
        // Inspections
        // ------------------------------------------------------------------------------------

        /**
         * Closes a ride or a toilet for an inspection and remembers who is inspecting it.
         */
        private void beginInspection() {
            Inspectable target = pickInspectable();
            if (target == null) {
                return;
            }
            Staff member = pickStaffMember();
            if (member == null) {
                return;
            }
            member.startInspection(target);
            openInspections.put(target.getInspectableId(), member);
        }

        /**
         * Records the result of a running inspection and reopens the facility.
         */
        private void finishInspection() {
            String id = ask("  facility identifier under inspection: ");
            if (id == null) {
                return;
            }
            Staff member = openInspections.remove(id);
            if (member == null) {
                System.out.println("  no inspection of " + id + " is running.");
                return;
            }
            Inspectable target = toilets.get(id);
            if (target == null && registered.contains(id)) {
                Attraction registeredAttraction = park.findAttraction(id);
                if (registeredAttraction instanceof Inspectable inspectable) {
                    target = inspectable;
                }
            }
            if (target == null) {
                System.out.println("  " + id + " could not be found any more.");
                return;
            }
            String result = ask("  inspection result: ", "Checked and in order");
            if (result == null) {
                return;
            }
            member.completeInspection(target, result);
        }

        // ------------------------------------------------------------------------------------
        // Reports
        // ------------------------------------------------------------------------------------

        /**
         * Prints the waiting line of one attraction in arrival order.
         */
        private void showWaitingLine() {
            Attraction attraction = pickAttraction();
            if (attraction != null) {
                attraction.displayWaitingLine();
            }
        }

        /**
         * Prints one visit history in all three orders the brief asks for.
         */
        private void showVisitHistory() {
            Attraction attraction = pickAttraction();
            if (attraction == null) {
                return;
            }
            attraction.displayVisitHistory();
            attraction.displayVisitHistoryByAge();
            attraction.displayVisitHistoryByNameThenId();
        }

        /**
         * Prints the distinct visitors of the whole park, in identifier order.
         */
        private void showDistinctVisitors() {
            List<Visitor> distinct = park.getDistinctVisitorsInIdOrder();
            System.out.println("  " + distinct.size()
                    + " distinct visitor(s) across the park, while the attractions admitted "
                    + allSeatsServed() + " seat(s) in total");
            for (Visitor visitor : distinct) {
                System.out.println("    " + visitor.getLabel());
            }
        }

        /**
         * Lists everything that has been typed in so far, so the user can see the identifiers.
         */
        private void listEverything() {
            System.out.println("  visitors typed in (" + visitors.size() + "):");
            for (Visitor visitor : visitors.values()) {
                System.out.println("    " + visitor);
            }
            System.out.println("  staff typed in (" + staffMembers.size() + "):");
            for (Staff member : staffMembers.values()) {
                System.out.println("    " + member);
            }
            System.out.println("  rides and shows typed in (" + attractions.size() + "):");
            for (Attraction attraction : attractions.values()) {
                System.out.println("    " + attraction);
            }
            System.out.println("  toilets typed in (" + toilets.size() + "):");
            for (Toilet toilet : toilets.values()) {
                System.out.println("    " + toilet);
            }
        }

        /**
         * Adds up the visitors served by every registered attraction.
         *
         * @return the number of seats the park served in total
         */
        private int allSeatsServed() {
            int total = 0;
            for (Attraction attraction : park.getAllAttractions()) {
                total += attraction.getVisitHistorySize();
            }
            return total;
        }

        /**
         * Collects everything typed in this session into one park, so a save records the whole
         * session rather than only the attractions that were registered.
         *
         * <p>The attractions, staff and visitors are the same objects the session works with,
         * so operators, waiting lines and visit histories come along unchanged. Registration
         * only decides what may be operated; it does not decide what is worth saving.</p>
         *
         * @return a park that holds every typed object
         */
        private ParkManager parkToSave() {
            ParkManager snapshot = new ParkManager();
            for (Attraction attraction : attractions.values()) {
                snapshot.registerAttraction(attraction);
            }
            for (Staff staff : staffMembers.values()) {
                snapshot.registerStaff(staff);
            }
            for (Visitor visitor : visitors.values()) {
                snapshot.registerVisitor(visitor);
            }
            return snapshot;
        }

        // ------------------------------------------------------------------------------------
        // Files
        // ------------------------------------------------------------------------------------

        /**
         * Saves the registered park to a text file.
         */
        private void savePark() {
            String fileName = ask("  file name [" + ParkStorage.DEFAULT_FILE_NAME + "]: ",
                    ParkStorage.DEFAULT_FILE_NAME);
            if (fileName == null) {
                return;
            }
            ParkManager snapshot = parkToSave();
            if (ParkStorage.save(snapshot, fileName)) {
                System.out.println("  saved " + snapshot.getAttractionCount()
                        + " attraction(s) to " + fileName);
            } else {
                System.out.println("  " + fileName + " could not be written.");
            }
        }

        /**
         * Loads a park from a text file and continues with the loaded attractions.
         */
        private void loadPark() {
            String fileName = ask("  file name [" + ParkStorage.DEFAULT_FILE_NAME + "]: ",
                    ParkStorage.DEFAULT_FILE_NAME);
            if (fileName == null) {
                return;
            }
            ParkManager restored = ParkStorage.load(fileName);
            if (restored == null) {
                System.out.println("  nothing was loaded, the typed park is unchanged.");
                return;
            }
            park = restored;
            attractions.clear();
            visitors.clear();
            staffMembers.clear();
            registered.clear();
            for (Attraction attraction : park.getAllAttractions()) {
                attractions.put(attraction.getAttractionId(), attraction);
                registered.add(attraction.getAttractionId());
            }
            for (Staff staff : park.getAllStaff()) {
                staffMembers.put(staff.getId(), staff);
            }
            for (Visitor visitor : park.getAllVisitors()) {
                visitors.put(visitor.getId(), visitor);
            }
            System.out.println("  loaded " + park.getAttractionCount()
                    + " attraction(s) from " + fileName);
        }

        // ------------------------------------------------------------------------------------
        // Picking an object the user already typed in
        // ------------------------------------------------------------------------------------

        /**
         * Asks for the identifier of a registered attraction.
         *
         * @return the attraction, or {@code null} when the identifier is unknown
         */
        private Attraction pickAttraction() {
            String id = ask("  attraction identifier: ");
            if (id == null) {
                return null;
            }
            Attraction attraction = registered.contains(id) ? park.findAttraction(id) : null;
            if (attraction == null) {
                System.out.println("  no attraction is registered under id " + id
                        + " (use 6 to register one, 15 to list them).");
            }
            return attraction;
        }

        /**
         * Asks for a visitor identifier, creating the visitor if it is new.
         *
         * @return the visitor, or {@code null} when the input ends
         */
        private Visitor pickVisitor() {
            String id = ask("  visitor identifier: ");
            if (id == null) {
                return null;
            }
            Visitor known = visitors.get(id);
            if (known != null) {
                return known;
            }
            System.out.println("  visitor " + id + " has not been typed in yet, please add them:");
            String name = ask("  name: ");
            if (name == null) {
                return null;
            }
            Integer age = askInt("  age", 25);
            if (age == null) {
                return null;
            }
            String ticket = ask("  ticket type [Day Pass]: ", Visitor.DEFAULT_TICKET_TYPE);
            if (ticket == null) {
                return null;
            }
            Visitor visitor = new Visitor(id, name, age, ticket);
            visitors.put(visitor.getId(), visitor);
            return visitor;
        }

        /**
         * Asks for a staff identifier, creating the staff member if it is new.
         *
         * @return the staff member, or {@code null} when the input ends
         */
        private Staff pickStaffMember() {
            String id = ask("  staff identifier: ");
            if (id == null) {
                return null;
            }
            Staff known = staffMembers.get(id);
            if (known != null) {
                return known;
            }
            System.out.println("  staff member " + id + " has not been typed in yet, please add them:");
            String name = ask("  name: ");
            if (name == null) {
                return null;
            }
            Integer age = askInt("  age", 30);
            if (age == null) {
                return null;
            }
            String role = ask("  role [" + Staff.DEFAULT_ROLE + "]: ", Staff.DEFAULT_ROLE);
            if (role == null) {
                return null;
            }
            Staff member = new Staff(id, name, age, role);
            staffMembers.put(member.getId(), member);
            return member;
        }

        /**
         * Asks for something that can be inspected: a registered ride, or a toilet.
         *
         * @return the inspectable, or {@code null} when the identifier is unknown
         */
        private Inspectable pickInspectable() {
            String id = ask("  facility identifier (a ride or a toilet): ");
            if (id == null) {
                return null;
            }
            Attraction attraction = registered.contains(id) ? park.findAttraction(id) : null;
            if (attraction instanceof Inspectable inspectable) {
                return inspectable;
            }
            Toilet toilet = toilets.get(id);
            if (toilet != null) {
                return toilet;
            }
            System.out.println("  " + id + " is not something that can be inspected"
                    + " (a show cannot be inspected, and an unregistered ride is not in the park).");
            return null;
        }

        // ------------------------------------------------------------------------------------
        // Reading the typed input
        // ------------------------------------------------------------------------------------

        /**
         * Prints one prompt and reads one whole line.
         *
         * @param prompt the text shown to the user
         * @return the trimmed line, or {@code null} when the input has ended
         */
        private String ask(String prompt) {
            System.out.print(prompt);
            System.out.flush();
            if (!input.hasNextLine()) {
                running = false;
                return null;
            }
            return input.nextLine().trim();
        }

        /**
         * Reads one line, falling back to a default when the line is empty.
         *
         * @param prompt   the text shown to the user
         * @param fallback the value used when the user just presses Enter
         * @return the trimmed line or the default, or {@code null} when the input has ended
         */
        private String ask(String prompt, String fallback) {
            String value = ask(prompt);
            if (value == null) {
                return null;
            }
            return value.isEmpty() ? fallback : value;
        }

        /**
         * Reads a whole number, falling back to a default when the line is empty or not a number.
         *
         * @param label    what the number means, used in the prompt
         * @param fallback the value used when the user presses Enter or types something invalid
         * @return the number, or {@code null} when the input has ended
         */
        private Integer askInt(String label, int fallback) {
            String value = ask("  " + label + " [" + fallback + "]: ");
            if (value == null) {
                return null;
            }
            if (value.isEmpty()) {
                return fallback;
            }
            try {
                return Integer.valueOf(value);
            } catch (NumberFormatException notANumber) {
                System.out.println("  '" + value + "' is not a whole number, using " + fallback + ".");
                return fallback;
            }
        }

        /**
         * Prints the welcome text at the start of a session.
         */
        private void printWelcome() {
            System.out.println("==================================================================");
            System.out.println("PROG2004 Assessment 2 - THEME PARK FRONT DESK");
            System.out.println("Yanxin Wu - 25259450");
            System.out.println("==================================================================");
            System.out.println("Type the number of a choice and press Enter. Empty answers accept the");
            System.out.println("default shown in the square brackets. Type 0 to close the front desk.");
            System.out.println("Everything typed in is written to " + AUTO_SAVE_FILE
                    + " as you go (21 switches that off).");
            System.out.println("A short session to try first:");
            System.out.println("  2, 101, Alice Chen, 41, Ride Operator   (add a staff member)");
            System.out.println("  3, R101, Thunder Loop, 4                (add a ride)");
            System.out.println("  6, R101                                 (register it)");
            System.out.println("  7, R101, 101                            (assign the operator)");
            System.out.println("  9, R101, 2001, Eve Tan, 27, Day Pass    (queue a visitor)");
            System.out.println("  10, R101, 2                             (run two cycles)");
            System.out.println("  14, R101                                (see the history)");
            printMenu();
        }
    }

    /**
     * The entry point that demonstrates every part of the theme park system.
     *
     * <p>The {@code main} method is split into eight logical sections, one per part of the
     * assessment brief. Each section builds the objects it needs and exercises them, so the
     * console output alone shows that the design works. Objects are created locally in each
     * section so a failure in one demonstration cannot hide another.</p>
     *
     * @author Yanxin Wu
     * @version 1.0
     */
    public static class AssignmentTwo {

        /** Seconds of silence before the menu says how to get the transcript without typing. */
        private static final int HINT_AFTER_SECONDS = 20;

        /** Set as soon as one choice has been typed, so the silence hint is never printed late. */
        private static volatile boolean aChoiceWasTyped;

        /**
         * Utility class: the demonstration only needs {@code main}.
         */
        private AssignmentTwo() {
            // no instances required
        }

        /**
         * Runs the program.
         *
         * <p>Started with no argument the program offers a menu and keeps offering it: the eight
         * demonstrations, the staff front desk where everything is typed in, or one part on its
         * own. Every answer returns to the menu, so typing 1 and then 2 in the same session
         * works: the menu waits for the next key instead of ending.</p>
         *
         * <p>The menu only runs the eight demonstrations by itself when the input has already
         * ended before anything is typed — the output is piped with no data, or the run was
         * started without a keyboard. {@code all} asks for that transcript explicitly, which is
         * how {@code sample-output.txt} is produced.</p>
         *
         * @param args optionally one part number from 1 to 8, {@code all}, {@code interactive},
         *             or {@code menu}
         */
        public static void main(String[] args) {
            if (args.length > 0) {
                String requested = args[0].trim().toLowerCase();
                if (requested.equals("interactive") || requested.equals("i")
                        || requested.equals("desk")) {
                    FrontDesk.run(new Scanner(System.in));
                    return;
                }
                if (requested.equals("menu") || requested.equals("m")) {
                    startMenu(new Scanner(System.in));
                    return;
                }
                if (requested.equals("all") || requested.equals("demo") || requested.equals("0")) {
                    runAllParts();
                    return;
                }
                int part = toPartNumber(requested);
                if (part >= 1 && part <= 8) {
                    runPart(part);
                    return;
                }
                System.out.println("Usage: java -cp bin AssignmentTwo [1-8 | all | interactive | menu]");
                System.out.println("Nothing was run, because '" + args[0] + "' is not a choice.");
                return;
            }
            Scanner input = new Scanner(System.in);
            startMenu(input);
        }

        /**
         * Offers the four choices and keeps offering them until the user quits, so the automatic
         * demonstration, the typing front desk and a single part can all be shown in one session.
         *
         * <p>The menu blocks on the keyboard like any command line program, and every answer comes
         * back here: typing 1 runs the eight demonstrations and then waits for 2 or 3. Only when
         * the input has already ended before a single choice arrives — a piped run with no data —
         * does it print the eight demonstrations instead, so an unattended run still has output.</p>
         *
         * @param input the reader the menu and the front desk share
         */
        private static void startMenu(Scanner input) {
            warnIfTheTerminalIsSilent();
            boolean open = true;
            while (open) {
                showMenu();
                if (!input.hasNextLine()) {
                    if (aChoiceWasTyped) {
                        System.out.println();
                        System.out.println("Input ended, the program stops.");
                    } else {
                        runAllParts();
                    }
                    return;
                }
                String choice = readAnswer(input, "choice [1]: ", "1");
                aChoiceWasTyped = true;
                switch (choice) {
                    case "1" -> runAllParts();
                    case "2" -> FrontDesk.run(input);
                    case "3" -> {
                        int part = toPartNumber(readAnswer(input, "which part (1-8) [1]: ", "1"));
                        if (part >= 1 && part <= 8) {
                            runPart(part);
                        } else {
                            Output.log("no such part: " + part);
                        }
                    }
                    case "0" -> {
                        open = false;
                        System.out.println();
                        System.out.println("Program closed.");
                    }
                    default -> Output.log("no such choice: " + choice);
                }
            }
        }

        /**
         * Prints the four choices of the menu.
         */
        private static void showMenu() {
            System.out.println();
            Output.banner("PROG2004 ASSESSMENT 2 - THEME PARK SYSTEM");
            System.out.println("  Yanxin Wu - 25259450");
            System.out.println("  1  Run the eight demonstrations automatically");
            System.out.println("  2  Open the staff front desk (type visitors, staff, rides)");
            System.out.println("  3  Run one part of the brief (1-8)");
            System.out.println("  0  Quit");
        }

        /**
         * Explains, once and only when nothing has been typed for a while, how to get the
         * transcript from a window that cannot pass the keyboard to the program.
         */
        private static void warnIfTheTerminalIsSilent() {
            Thread watcher = new Thread(() -> {
                try {
                    Thread.sleep(TimeUnit.SECONDS.toMillis(HINT_AFTER_SECONDS));
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                    return;
                }
                if (!aChoiceWasTyped) {
                    System.out.println();
                    System.out.println("[Nothing was typed for " + HINT_AFTER_SECONDS
                            + " seconds. If this window cannot pass your keys to the program,"
                            + " stop it with Ctrl+C and type: java -cp bin AssignmentTwo all]");
                }
            }, "menu-hint");
            watcher.setDaemon(true);
            watcher.start();
        }

        /**
         * Reads one answer and falls back on a default when the line is empty or the input ends.
         *
         * @param input    where the answer comes from
         * @param prompt   the question shown before reading
         * @param fallback the answer used when nothing usable was typed
         * @return the trimmed answer, or the default, never null
         */
        private static String readAnswer(Scanner input, String prompt, String fallback) {
            System.out.print(prompt);
            if (!input.hasNextLine()) {
                System.out.println();
                return fallback;
            }
            String answer = input.nextLine().trim();
            return answer.isEmpty() ? fallback : answer;
        }

        /**
         * Runs the eight demonstrations in the order of the brief.
         */
        public static void runAllParts() {
            for (int part = 1; part <= 8; part++) {
                runPart(part);
            }
            System.out.println();
            System.out.println("End of the demonstration.");
        }

        /**
         * Runs one part of the brief on its own.
         *
         * @param part the part number, from 1 to 8
         */
        public static void runPart(int part) {
            switch (part) {
                case 1 -> demonstratePeople();
                case 2 -> demonstrateAttractions();
                case 3 -> demonstrateWaitingLine();
                case 4 -> demonstrateVisitHistory();
                case 5 -> demonstrateOperatingAnAttraction();
                case 6 -> demonstrateParkManagement();
                case 7 -> demonstrateBackupAndRestore();
                case 8 -> demonstrateConcurrentRunning();
                default -> throw new IllegalArgumentException("No such part: " + part);
            }
        }

        /**
         * Turns the text typed on the command line into a part number.
         *
         * @param text what the user typed
         * @return the number, or 0 when the text is not a number
         */
        private static int toPartNumber(String text) {
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException notANumber) {
                return 0;
            }
        }

        // ------------------------------------------------------------------------------------
        // PART 1 - Modelling the park's people
        // ------------------------------------------------------------------------------------

        /**
         * Creates staff and visitors, prints them, checks that an invalid object is refused,
         * and shows visitors ordered by age.
         */
        public static void demonstratePeople() {
            Output.banner("PART 1 - MODELLING THE PARK'S PEOPLE");

            Staff rideOperator = new Staff("101", "Dr Alice Smith", 41, "Ride Operator");
            Staff showHost = new Staff("102", "Mr Ben Carter", 35);
            Output.log("Staff created, printed with their full details:");
            System.out.println("    " + rideOperator);
            System.out.println("    " + showHost);

            // A visitor with an explicit ticket type, and visitors who take the default.
            Visitor visitorA = new Visitor("1001", "Alice Chen", 24, "Annual Pass");
            Visitor visitorB = new Visitor("1002", "Bob Li", 31);
            Visitor visitorC = new Visitor("1003", "Chloe Ng", 24);
            Output.log("Visitors created, printed with their full details:");
            System.out.println("    " + visitorA);
            System.out.println("    " + visitorB);
            System.out.println("    " + visitorC);

            // A visitor whose values are not valid must be refused at construction time,
            // so an object can never exist in an invalid state.
            try {
                Visitor refused = new Visitor("10A1", "Typo Person", 24);
                Output.log("VALIDATION | a visitor with a non-numeric id was accepted, which is wrong: "
                        + refused);
            } catch (IllegalArgumentException expected) {
                Output.log("VALIDATION | the constructor refused an invalid visitor: "
                        + expected.getMessage());
            }

            // The identifier decides who the person is, not the object reference.
            Visitor samePersonDifferentObject =
                    new Visitor("1001", "Alice Chen", 24, "Day Pass");
            Output.log("IDENTITY | a second object for visitor 1001 equals the first: "
                    + visitorA.equals(samePersonDifferentObject)
                    + " (hashCodes " + visitorA.hashCode() + " and "
                    + samePersonDifferentObject.hashCode() + ")");

            // Ordering by age comes straight from Comparable on the visitor class.
            List<Visitor> inArrivalOrder = new ArrayList<>(List.of(visitorB, visitorC, visitorA));
            Output.log("ORDER | visitors before sorting: " + labels(inArrivalOrder));
            Collections.sort(inArrivalOrder);
            Output.log("ORDER | visitors ordered by age (name breaks ties): " + labels(inArrivalOrder));
        }

        // ------------------------------------------------------------------------------------
        // PART 2 - Modelling the park's attractions
        // ------------------------------------------------------------------------------------

        /**
         * Creates a ride, a show and a toilet, assigns and removes an operator, and has a
         * staff member inspect a ride and a toilet while showing the object is closed.
         */
        public static void demonstrateAttractions() {
            Output.banner("PART 2 - MODELLING THE PARK'S ATTRACTIONS");

            Staff rideOperator = new Staff("101", "Dr Alice Smith", 41, "Ride Operator");
            Staff showHost = new Staff("102", "Mr Ben Carter", 35);

            Ride thunderLoop = new Ride("R101", "Thunder Loop", 4);
            Show aquaCircus = new Show("W201", "Aqua Circus", 6);
            Toilet gateToilet = new Toilet("T1", "Toilet near the main gate");

            Output.log("Attractions and facility created:");
            System.out.println("    " + thunderLoop);
            System.out.println("    " + aquaCircus);
            System.out.println("    " + gateToilet);

            // An attraction cannot run without an operator, so assignment matters.
            thunderLoop.assignOperator(rideOperator);
            aquaCircus.assignOperator(showHost);
            thunderLoop.removeOperator();
            Output.log("OPERATOR | after the removal, Thunder Loop has an operator: "
                    + thunderLoop.hasOperator());
            thunderLoop.assignOperator(rideOperator);

            // One contract, two unrelated kinds of object: a ride and a toilet.
            Output.log("INSPECT | the toilet is not an attraction, yet staff can inspect it:");
            rideOperator.performInspection(gateToilet, "Clean and fully stocked");

            Output.log("INSPECT | the ride is closed while its inspection is underway:");
            rideOperator.startInspection(thunderLoop);
            Output.log("INSPECT | closed state visible to the rest of the park: "
                    + thunderLoop.isClosed());
            rideOperator.completeInspection(thunderLoop, "Brake pads replaced, clearance 12 cm");
            Output.log("INSPECT | Thunder Loop reports: " + thunderLoop.getInspectionStatus());
            Output.log("INSPECT | the show is not inspectable: it is an attraction without "
                    + "Inspectable, exactly as the brief requires");
        }

        // ------------------------------------------------------------------------------------
        // PART 3 - The waiting line
        // ------------------------------------------------------------------------------------

        /**
         * Adds visitors to a line, displays the line, serves the visitor at the front, and
         * displays the line again.
         */
        public static void demonstrateWaitingLine() {
            Output.banner("PART 3 - THE WAITING LINE");

            Staff rideOperator = new Staff("101", "Dr Alice Smith", 41, "Ride Operator");
            Ride thunderLoop = new Ride("R101", "Thunder Loop", 4);
            thunderLoop.assignOperator(rideOperator);

            Visitor visitorA = new Visitor("1001", "Alice Chen", 24, "Annual Pass");
            Visitor visitorB = new Visitor("1002", "Bob Li", 31);
            Visitor visitorC = new Visitor("1003", "Chloe Ng", 24);

            Output.log("QUEUE | three visitors join the line in arrival order");
            thunderLoop.addVisitorToLine(visitorB);
            thunderLoop.addVisitorToLine(visitorA);
            thunderLoop.addVisitorToLine(visitorC);
            thunderLoop.displayWaitingLine();

            Output.log("QUEUE | the visitor who arrived first is served next");
            Visitor served = thunderLoop.removeNextVisitorFromLine();
            Output.log("QUEUE | the park took " + (served == null ? "nobody" : served.getLabel())
                    + " from the front");
            thunderLoop.displayWaitingLine();

            Output.log("QUEUE | removed visitors leave the line: " + thunderLoop.getWaitingCount()
                    + " still waiting");
        }

        // ------------------------------------------------------------------------------------
        // PART 4 - The visit history
        // ------------------------------------------------------------------------------------

        /**
         * Records visitors in a history, looks one up, reports the count, and displays the
         * history in service order, by age, and by name then id.
         */
        public static void demonstrateVisitHistory() {
            Output.banner("PART 4 - THE VISIT HISTORY");

            Show aquaCircus = new Show("W201", "Aqua Circus", 6);
            Visitor visitorA = new Visitor("1001", "Alice Chen", 24, "Annual Pass");
            Visitor visitorB = new Visitor("1002", "Bob Li", 31);
            Visitor visitorC = new Visitor("1003", "Chloe Ng", 24);
            Visitor visitorD = new Visitor("1004", "Dana Wu", 19, "Family Pass");

            Output.log("HISTORY | four admissions are recorded, Alice attends twice");
            aquaCircus.recordVisitorInHistory(visitorB);
            aquaCircus.recordVisitorInHistory(visitorC);
            aquaCircus.recordVisitorInHistory(visitorA);
            aquaCircus.recordVisitorInHistory(visitorA);

            aquaCircus.isInVisitHistory(visitorD);
            aquaCircus.isInVisitHistory(visitorA);
            Output.log("HISTORY | the history holds " + aquaCircus.getVisitHistorySize()
                    + " admission(s)");

            aquaCircus.displayVisitHistory();
            aquaCircus.displayVisitHistoryByAge();
            aquaCircus.displayVisitHistoryByNameThenId();
        }

        // ------------------------------------------------------------------------------------
        // PART 5 - Operating an attraction
        // ------------------------------------------------------------------------------------

        /**
         * Runs cycles on a ride and a show, including the ride refusing to run with an empty
         * queue and while closed for inspection, and the show performing to an empty house.
         */
        public static void demonstrateOperatingAnAttraction() {
            Output.banner("PART 5 - OPERATING AN ATTRACTION");

            Staff rideOperator = new Staff("103", "Ms Cara Doyle", 29, "Ride Operator");
            Staff showHost = new Staff("104", "Mr Dan Ellis", 33, "Show Host");

            Ride skyWheel = new Ride("R102", "Sky Wheel", 3);
            Show lanternShow = new Show("W202", "Lantern Parade", 5);

            // A ride starts unstaffed, so the first attempt is correctly refused.
            Output.log("RUN | Sky Wheel is unstaffed, so it must refuse to run");
            skyWheel.runCycle();

            skyWheel.assignOperator(rideOperator);
            skyWheel.addVisitorToLine(new Visitor("1005", "Eve Tan", 27));
            skyWheel.addVisitorToLine(new Visitor("1006", "Finn Ng", 30));
            skyWheel.addVisitorToLine(new Visitor("1007", "Gina Park", 24));
            skyWheel.addVisitorToLine(new Visitor("1008", "Hugo Lin", 35, "Family Pass"));
            skyWheel.addVisitorToLine(new Visitor("1009", "Ivy Zhao", 22));
            skyWheel.displayWaitingLine();

            Output.log("RUN | Sky Wheel runs while visitors are queued");
            int firstCycle = skyWheel.runCycle();
            Output.log("RUN | cycle served " + Output.visitors(firstCycle)
                    + ", " + skyWheel.getCyclesCompleted() + " cycle(s) so far");
            skyWheel.displayWaitingLine();
            skyWheel.displayVisitHistory();

            Output.log("RUN | a second cycle runs and drains the rest of the line");
            skyWheel.runCycle();
            Output.log("RUN | queue now holds " + Output.visitors(skyWheel.getWaitingCount())
                    + ", history holds " + Output.visitors(skyWheel.getVisitHistorySize())
                    + ", cycles run: " + skyWheel.getCyclesCompleted());

            Output.log("RUN | the queue is empty, so the ride must refuse to run");
            skyWheel.runCycle();

            Output.log("RUN | the ride is closed for inspection, so it must also refuse to run");
            rideOperator.startInspection(skyWheel);
            skyWheel.runCycle();
            rideOperator.completeInspection(skyWheel, "Safety bars checked");
            Output.log("RUN | after the inspection the ride is open again: "
                    + "isClosed = " + skyWheel.isClosed());

            Output.log("RUN | the show needs only an operator, so it runs to an empty house");
            lanternShow.assignOperator(showHost);
            int emptyPerformance = lanternShow.runCycle();
            Output.log("RUN | the empty performance admitted " + Output.visitors(emptyPerformance)
                    + " and still counted, cycles run: " + lanternShow.getCyclesCompleted());

            lanternShow.addVisitorToLine(new Visitor("1010", "Jade Moore", 27, "Day Pass"));
            lanternShow.addVisitorToLine(new Visitor("1011", "Kai Brown", 22, "Day Pass"));
            int fullPerformance = lanternShow.runCycle();
            Output.log("RUN | the next performance admitted " + Output.visitors(fullPerformance)
                    + ", history holds " + Output.visitors(lanternShow.getVisitHistorySize()));

            Output.log("RUN | a show without an operator must refuse to run");
            lanternShow.removeOperator();
            lanternShow.runCycle();
            lanternShow.assignOperator(showHost);
        }

        // ------------------------------------------------------------------------------------
        // PART 6 - Managing the park
        // ------------------------------------------------------------------------------------

        /**
         * Registers several attractions, looks one up by identifier, reports seats per
         * attraction and counts the distinct visitors across the park.
         */
        public static void demonstrateParkManagement() {
            Output.banner("PART 6 - MANAGING THE PARK");

            Staff rideOperator = new Staff("101", "Dr Alice Smith", 41, "Ride Operator");
            Staff showHost = new Staff("102", "Mr Ben Carter", 35, "Show Host");

            ParkManager park = new ParkManager();

            Ride thunderLoop = new Ride("R101", "Thunder Loop", 4);
            Show aquaCircus = new Show("W201", "Aqua Circus", 6);
            Ride skyWheel = new Ride("R103", "Sky Wheel", 2);

            thunderLoop.assignOperator(rideOperator);
            aquaCircus.assignOperator(showHost);
            skyWheel.assignOperator(rideOperator);

            park.registerAttraction(thunderLoop);
            park.registerAttraction(aquaCircus);
            park.registerAttraction(skyWheel);

            Visitor visitorA = new Visitor("1001", "Alice Chen", 24, "Annual Pass");
            Visitor visitorB = new Visitor("1002", "Bob Li", 31);
            Visitor visitorC = new Visitor("1003", "Chloe Ng", 24);

            // Alice attends two attractions, so she is one distinct visitor but two seats.
            thunderLoop.addVisitorToLine(visitorA);
            thunderLoop.addVisitorToLine(visitorB);
            thunderLoop.runCycle();
            aquaCircus.addVisitorToLine(visitorA);
            aquaCircus.addVisitorToLine(visitorC);
            aquaCircus.runCycle();
            skyWheel.addVisitorToLine(visitorB);
            skyWheel.runCycle();

            Attraction found = park.findAttraction("W201");
            Output.log("PARK | lookup by identifier returned: "
                    + (found == null ? "nothing" : found.getKind() + " " + found.getName()));
            park.findAttraction("R999");

            park.displayAllAttractions();
            park.displaySeatsPerAttraction();

            Set<Visitor> distinct = park.collectDistinctVisitors();
            Output.log("PARK | distinct visitors are held in a HashSet, which removed the duplicates:");
            for (Visitor visitor : park.getDistinctVisitorsInIdOrder()) {
                System.out.println("    " + visitor.getLabel());
            }
            Output.log("PARK | " + distinct.size() + " distinct visitor(s) across the park, while "
                    + "the attractions admitted "
                    + (park.getSeatCountFor("R101") + park.getSeatCountFor("W201")
                            + park.getSeatCountFor("R103")) + " seat(s) in total");
        }

        // ------------------------------------------------------------------------------------
        // PART 7 - Backing up and restoring the park
        // ------------------------------------------------------------------------------------

        /**
         * Builds a park, saves it, restores it into a fresh park and compares the results, then
         * shows the program surviving a missing file and a corrupted file.
         */
        public static void demonstrateBackupAndRestore() {
            Output.banner("PART 7 - BACKING UP AND RESTORING THE PARK");

            Staff rideOperator = new Staff("105", "Ms Lila Grant", 38, "Ride Operator");
            Staff showHost = new Staff("106", "Mr Owen Hart", 44, "Show Host");

            ParkManager original = new ParkManager();
            Ride ferrisWheel = new Ride("R301", "Ferris Wheel", 3);
            Show puppetShow = new Show("W301", "Puppet Theatre", 4);
            ferrisWheel.assignOperator(rideOperator);
            puppetShow.assignOperator(showHost);
            original.registerAttraction(ferrisWheel);
            original.registerAttraction(puppetShow);

            Visitor visitorP = new Visitor("2001", "Priya Nair", 26, "Day Pass");
            Visitor visitorQ = new Visitor("2002", "Quinn Reed", 34, "Annual Pass");
            Visitor visitorR = new Visitor("2003", "Rosa Silva", 19, "Family Pass");
            Visitor visitorS = new Visitor("2004", "Sol Tanaka", 41, "Day Pass");

            ferrisWheel.addVisitorToLine(visitorP);
            ferrisWheel.addVisitorToLine(visitorQ);
            ferrisWheel.addVisitorToLine(visitorR);
            ferrisWheel.addVisitorToLine(visitorS);
            ferrisWheel.runCycle();
            puppetShow.addVisitorToLine(visitorQ);
            puppetShow.addVisitorToLine(visitorP);
            puppetShow.runCycle();
            puppetShow.runCycle();

            Output.log("BACKUP | park before saving: " + original.getAttractionCount()
                    + " attraction(s), seats served "
                    + (original.getSeatCountFor("R301") + original.getSeatCountFor("W301")));

            boolean saved = ParkStorage.save(original, ParkStorage.DEFAULT_FILE_NAME);
            Output.log("BACKUP | save returned " + saved);

            ParkManager restored = ParkStorage.load(ParkStorage.DEFAULT_FILE_NAME);
            if (restored == null) {
                Output.log("RESTORE | nothing could be restored");
                return;
            }

            Output.log("RESTORE | comparing the saved park with the restored park");
            compareParks(original, restored);
            Output.log("RESTORE | the restored park still runs: the Ferris Wheel "
                    + "serves its restored queue");
            restored.findAttraction("R301").runCycle();
            Output.log("RESTORE | seats after one more restored cycle: "
                    + restored.getSeatCountFor("R301"));

            Output.log("RESTORE | a missing file must not stop the program");
            ParkManager missing = ParkStorage.load("park-data-that-does-not-exist.txt");
            Output.log("RESTORE | load of a missing file returned "
                    + (missing == null ? "null, and the program continues" : "a park"));

            Output.log("RESTORE | a corrupted file must cost only the bad lines");
            String corruptedFileName = "park-data-corrupted.txt";
            writeCorruptedFile(corruptedFileName);
            ParkManager recovered = ParkStorage.load(corruptedFileName);
            if (recovered != null) {
                Output.log("RESTORE | the recovered park holds "
                        + recovered.getAttractionCount() + " attraction(s) and "
                        + recovered.getSeatCountFor("R401") + " seat(s) at R401");
            }
        }

        /**
         * Writes a file that mixes valid records with deliberately malformed ones.
         *
         * @param fileName the file to write
         */
        private static void writeCorruptedFile(String fileName) {
            Path path = Paths.get(fileName);
            List<String> lines = List.of(
                    "STAFF|107|Ms Mia Stone|33|Ride Operator",
                    "ATTRACTION|Ride|R401|Rolling Hills|2|1|107",
                    "QUEUE|R401|3001",
                    "QUEUE|R401",
                    "HISTORY|R401|3001",
                    "VISITOR|3002|Nina Fox|thirty|Day Pass",
                    "UNKNOWN|4|5|6",
                    "HISTORY|R401|3001",
                    "VISITOR|3001|Nina Fox|23|Day Pass");
            try {
                Files.write(path, lines, StandardCharsets.UTF_8);
                Output.log("RESTORE | a deliberately corrupted file was written to " + fileName);
            } catch (IOException failure) {
                Output.log("RESTORE | the corrupted test file could not be written: "
                        + failure.getMessage());
            }
        }

        /**
         * Compares two parks attraction by attraction and reports whether they match.
         *
         * @param original the park that was saved
         * @param restored the park that was loaded back
         */
        private static void compareParks(ParkManager original, ParkManager restored) {
            if (original.getAttractionCount() != restored.getAttractionCount()) {
                Output.log("RESTORE | attraction count differs: " + original.getAttractionCount()
                        + " saved, " + restored.getAttractionCount() + " restored");
            }
            for (Attraction saved : original.getAllAttractions()) {
                Attraction loaded = restored.findAttraction(saved.getAttractionId());
                if (loaded == null) {
                    Output.log("RESTORE | mismatch, " + saved.getAttractionId() + " was not restored");
                    continue;
                }
                boolean operatorMatches = saved.getOperator() == null
                        ? loaded.getOperator() == null
                        : loaded.getOperator() != null
                                && saved.getOperator().getId().equals(loaded.getOperator().getId());
                boolean queueMatches = saved.getWaitingCount() == loaded.getWaitingCount();
                boolean historyMatches = saved.getVisitHistorySize() == loaded.getVisitHistorySize();
                boolean cyclesMatch = saved.getCyclesCompleted() == loaded.getCyclesCompleted();
                Output.log("RESTORE | " + saved.getAttractionId() + " comparison -> operator "
                        + (operatorMatches ? "match" : "MISMATCH") + ", waiting "
                        + (queueMatches ? "match" : "MISMATCH") + ", history "
                        + (historyMatches ? "match" : "MISMATCH") + ", cycles "
                        + (cyclesMatch ? "match" : "MISMATCH"));
                Output.log("RESTORE | " + saved.getAttractionId() + " waiting line after restore: "
                        + labels(loaded.getWaitingLineSnapshot()));
                Output.log("RESTORE | " + saved.getAttractionId() + " history after restore: "
                        + labels(loaded.getVisitHistorySnapshot()));
            }
        }

        // ------------------------------------------------------------------------------------
        // PART 8 - Running the park
        // ------------------------------------------------------------------------------------

        /**
         * Runs several attractions at the same time on a thread pool, waits for them all to
         * finish, and reports the park-wide total.
         */
        public static void demonstrateConcurrentRunning() {
            Output.banner("PART 8 - RUNNING THE PARK CONCURRENTLY");

            Staff rideOperator = new Staff("108", "Ms Nia Patel", 31, "Ride Operator");
            Staff showHost = new Staff("109", "Mr Otto Reyes", 40, "Show Host");

            Ride coaster = new Ride("R501", "Comet Coaster", 3);
            Show parade = new Show("W501", "Night Parade", 4);
            Ride carousel = new Ride("R502", "Carousel", 2);
            coaster.assignOperator(rideOperator);
            parade.assignOperator(showHost);
            carousel.assignOperator(rideOperator);

            int[] identifiers = {4001, 4002, 4003, 4004, 4005, 4006, 4007, 4008, 4009,
                4010, 4011, 4012, 4013, 4014, 4015, 4016, 4017, 4018, 4019, 4020};
            String[] names = {"Ana Bell", "Bo Chen", "Cid Diaz", "Dee Evans", "Eli Frost",
                "Fay Gray", "Gus Hall", "Hana Ito", "Ian Jones", "Joy Kim", "Ken Lowe",
                "Lia Moss", "Max Nunez", "Ned Owens", "Ola Price", "Pia Quinn", "Ray Ross",
                "Sam Tray", "Tia Ueda", "Uma Vale"};

            for (int index = 0; index < 10; index++) {
                coaster.addVisitorToLine(new Visitor(String.valueOf(identifiers[index]),
                        names[index], 18 + index));
                parade.addVisitorToLine(new Visitor(String.valueOf(identifiers[index + 5]),
                        names[index + 5], 20 + index));
            }
            for (int index = 15; index < 20; index++) {
                carousel.addVisitorToLine(new Visitor(String.valueOf(identifiers[index]),
                        names[index], 22 + index));
            }

            VisitorCounter counter = new VisitorCounter();
            List<Attraction> attractionsToRun = List.of(coaster, parade, carousel);
            List<AttractionRunner> jobs = new ArrayList<>();
            for (Attraction attraction : attractionsToRun) {
                jobs.add(new AttractionRunner(attraction, 4, counter));
            }

            ExecutorService pool = Executors.newFixedThreadPool(attractionsToRun.size());
            List<Future<?>> futures = new ArrayList<>();
            try {
                for (AttractionRunner job : jobs) {
                    futures.add(pool.submit(job));
                }
            } finally {
                pool.shutdown();
            }

            Output.log("MAIN | all jobs were handed to a pool of " + attractionsToRun.size()
                    + " worker thread(s), waiting for them to finish");
            boolean finished;
            try {
                finished = pool.awaitTermination(30, TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                Output.log("MAIN | the wait for the workers was interrupted");
                finished = false;
            }

            if (!finished) {
                Output.log("MAIN | the workers did not finish in time, cancelling them");
                pool.shutdownNow();
                return;
            }

            for (Future<?> future : futures) {
                try {
                    future.get();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    Output.log("MAIN | collecting a worker result was interrupted");
                } catch (ExecutionException failure) {
                    Throwable cause = failure.getCause();
                    Output.log("MAIN | a worker failed: "
                            + (cause == null ? failure.toString() : cause.toString()));
                }
            }

            int seatsInHistories = coaster.getVisitHistorySize()
                    + parade.getVisitHistorySize() + carousel.getVisitHistorySize();
            Output.log("MAIN | every worker has finished");
            Output.result("park-wide total reported by the shared counter", counter.getTotalServed());
            Output.result("seats recorded in the three histories", seatsInHistories);
            Output.log("MAIN | the two numbers agree: " + (counter.getTotalServed() == seatsInHistories));
            Output.result("cycles completed by Comet Coaster", coaster.getCyclesCompleted());
            Output.result("cycles completed by Night Parade", parade.getCyclesCompleted());
            Output.result("cycles completed by Carousel", carousel.getCyclesCompleted());
        }

        /**
         * Formats a list of visitors as a short, readable sequence of labels.
         *
         * @param visitors the visitors to format
         * @return the visitor labels in a bracketed, comma separated list
         */
        private static String labels(List<Visitor> visitors) {
            if (visitors.isEmpty()) {
                return "(nobody)";
            }
            StringBuilder builder = new StringBuilder("[");
            for (int index = 0; index < visitors.size(); index++) {
                if (index > 0) {
                    builder.append(", ");
                }
                builder.append(visitors.get(index).getLabel());
            }
            return builder.append("]").toString();
        }
    }
}
