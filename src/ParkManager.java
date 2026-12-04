import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
public class ParkManager {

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
