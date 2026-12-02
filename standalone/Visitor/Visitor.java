/*
 * PROG2004 Assessment 2 - Visitor.java, a program on its own.
 *
 * Everything this file needs is in this file: the classes below are the ones
 * the project keeps in separate files. Delete every other source file and this
 * one still compiles and runs:
 *
 *     javac Visitor.java
 *     java Visitor
 *
 * @author Yanxin Wu
 * @version 1.0
 */

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
public class Visitor extends Person implements Comparable<Visitor> {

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

    /**
     * Compares two typed visitors by age and by identity.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Output.banner("VISITOR - this class on its own");
        Visitor first = new Visitor(Ask.text("first visitor id", "1002"),
                Ask.text("first visitor name", "Bob Li"), Ask.number("first visitor age", 31));
        Visitor second = new Visitor(Ask.text("second visitor id", "1003"),
                Ask.text("second visitor name", "Chloe Ng"), Ask.number("second visitor age", 24));
        List<Visitor> typed = new ArrayList<>(List.of(first, second));
        Output.log("in the order they were typed:");
        System.out.println("    " + typed);
        Collections.sort(typed);
        Output.log("ordered by age, with the name breaking a tie:");
        System.out.println("    " + typed);
        Visitor samePerson = new Visitor(first.getId(), "Someone Else", 99);
        Output.result("a second object with the same id equals the first", samePerson.equals(first));
        Output.result("their hash codes match", samePerson.hashCode() == first.hashCode());
    }
}
