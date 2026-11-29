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
public abstract class Person {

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
