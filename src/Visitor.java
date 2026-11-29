import java.util.Objects;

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
}
