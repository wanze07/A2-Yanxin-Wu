import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The whole park: the collection of attractions management works with at once.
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

    public Collection<Staff> getAllStaff() {
        return Collections.unmodifiableCollection(staffById.values());
    }

    public Collection<Visitor> getAllVisitors() {
        return Collections.unmodifiableCollection(visitorById.values());
    }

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

    public List<Attraction> getAllAttractions() {
        return Collections.unmodifiableList(registrationOrder);
    }

    public int getAttractionCount() {
        return registrationOrder.size();
    }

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

    public int getSeatCountFor(String attractionId) {
        Attraction attraction = attractionsById.get(keyOf(attractionId));
        if (attraction == null) {
            Output.log("PARK | seats cannot be reported, id " + attractionId + " is not registered");
            return 0;
        }
        return attraction.getVisitHistorySize();
    }

    private static String keyOf(String attractionId) {
        return attractionId == null ? "" : attractionId.trim();
    }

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

    public Set<Visitor> collectDistinctVisitors() {
        Set<Visitor> distinct = new HashSet<>();
        for (Attraction attraction : registrationOrder) {
            distinct.addAll(attraction.getVisitHistorySnapshot());
        }
        return distinct;
    }

    public int getDistinctVisitorCount() {
        int count = collectDistinctVisitors().size();
        Output.log("PARK | " + count + " distinct visitor(s) admitted across all attractions");
        return count;
    }

    public List<Visitor> getDistinctVisitorsInIdOrder() {
        List<Visitor> ordered = new ArrayList<>(collectDistinctVisitors());
        ordered.sort((first, second) -> first.getId().compareTo(second.getId()));
        return ordered;
    }

    public Collection<Visitor> getHistoryOf(String attractionId) {
        Attraction attraction = attractionsById.get(keyOf(attractionId));
        if (attraction == null) {
            return Collections.emptyList();
        }
        return attraction.getVisitHistorySnapshot();
    }

    public Collection<Visitor> getQueueOf(String attractionId) {
        Attraction attraction = attractionsById.get(keyOf(attractionId));
        if (attraction == null) {
            return Collections.emptyList();
        }
        return attraction.getWaitingLineSnapshot();
    }
}
