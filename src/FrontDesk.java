import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

/**
 * The staff front desk: a typed menu that works on one park.
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class FrontDesk {

    /** Everything typed in so far, keyed by identifier so a line can name one. */
    private final Map<String, Visitor> visitors = new LinkedHashMap<>();
    private final Map<String, Staff> staffMembers = new LinkedHashMap<>();
    private final Map<String, Attraction> attractions = new LinkedHashMap<>();
    private final Map<String, Toilet> toilets = new LinkedHashMap<>();

    /** Inspections started but not yet finished, keyed by facility id. */
    private final Map<String, Staff> openInspections = new LinkedHashMap<>();

    /** Identifiers registered with the park, so a lookup is only tried when it can work. */
    private final Set<String> registered = new LinkedHashSet<>();
    private final VisitorCounter counter = new VisitorCounter();
    private final Scanner input;
    private ParkManager park = new ParkManager();
    public static final String AUTO_SAVE_FILE = "park-autosave.txt";
    private String autoSaveFile = AUTO_SAVE_FILE;

    /** Choices that change the park, so the automatic save only runs when there is news. */
    private static final Set<String> TYPING_CHOICES = Set.of(
            "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12");

    private boolean running = true;

    /** Ends the running command when the input is over, so no method has to test for it. */
    private static final class Stop extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private FrontDesk(Scanner input) {
        this.input = input;
    }

    public static void main(String[] args) {
        run(new Scanner(System.in));
    }

    public static void run(Scanner input) {
        new FrontDesk(input).serve();
    }

    // ---------------------------------- the session ----------------------------------

    private void serve() {
        welcome();
        try {
            while (running) {
                String choice = ask("choice (h for the menu, 0 to quit): ");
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
        } catch (Stop end) {
            running = false;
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
                case "13" -> pickAttractionIfAny().displayWaitingLine();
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
        } catch (Stop end) {
            throw end;
        } catch (RuntimeException problem) {
            // A rejected value must not end the session: report it and return to the menu.
            System.out.println("  Rejected: " + problem.getMessage());
        }
    }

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

    private void toggleAutoSave() {
        if (autoSaveFile == null) {
            autoSaveFile = AUTO_SAVE_FILE;
            System.out.println("  automatic save is on, the park is written to " + autoSaveFile);
            autoSave();
        } else {
            autoSaveFile = null;
            System.out.println("  automatic save is off, nothing is written until 21 is typed again");
        }
    }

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

    // ------------------------------ typing things in ------------------------------

    private void addVisitor() {
        String id = ask("  visitor identifier (digits only): ");
        String name = ask("  name: ");
        int age = askInt("  age", 25);
        String ticket = ask("  ticket type [Day Pass]: ", Visitor.DEFAULT_TICKET_TYPE);
        Visitor visitor = new Visitor(id, name, age, ticket);
        visitors.put(visitor.getId(), visitor);
        park.registerVisitor(visitor);
        System.out.println("  Added " + visitor);
    }

    private void addStaffMember() {
        String id = ask("  staff identifier (digits only): ");
        String name = ask("  name: ");
        int age = askInt("  age", 30);
        String role = ask("  role [" + Staff.DEFAULT_ROLE + "]: ", Staff.DEFAULT_ROLE);
        Staff member = new Staff(id, name, age, role);
        staffMembers.put(member.getId(), member);
        park.registerStaff(member);
        System.out.println("  Added " + member);
    }

    private void addRide() {
        String id = ask("  ride identifier (for example R101): ");
        String name = ask("  name: ");
        Ride ride = new Ride(id, name, askInt("  seats per cycle", Ride.DEFAULT_SEATS_PER_CYCLE));
        attractions.put(ride.getAttractionId(), ride);
        System.out.println("  Added " + ride);
    }

    private void addShow() {
        String id = ask("  show identifier (for example W201): ");
        String name = ask("  name: ");
        Show show = new Show(id, name, askInt("  seats per cycle", Show.DEFAULT_SEATS_PER_CYCLE));
        attractions.put(show.getAttractionId(), show);
        System.out.println("  Added " + show);
    }

    private void addToilet() {
        String id = ask("  facility identifier (for example T1): ");
        Toilet toilet = new Toilet(id, ask("  name: "));
        toilets.put(toilet.getInspectableId(), toilet);
        System.out.println("  Added " + toilet);
    }

    private void registerAttraction() {
        String id = ask("  attraction identifier: ");
        Attraction attraction = attractions.get(id);
        if (attraction == null) {
            System.out.println("  no ride or show has been typed in under id " + id
                    + " (use 3 or 4 to add one).");
            return;
        }
        // ParkManager reports the outcome itself, so nothing is echoed here.
        if (park.registerAttraction(attraction)) {
            registered.add(attraction.getAttractionId());
        }
    }

    // ---------------------------- operating attractions ----------------------------

    private void assignOperator() {
        pickAttractionIfAny().assignOperator(pickStaffMember());
    }

    private void removeOperator() {
        pickAttractionIfAny().removeOperator();
    }

    private void putVisitorInLine() {
        pickAttractionIfAny().addVisitorToLine(pickVisitor());
    }

    private void runCycles() {
        Attraction attraction = pickAttractionIfAny();
        int cycles = askInt("  how many cycles", 1);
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

    private void beginInspection() {
        Inspectable target = pickInspectable();
        Staff member = pickStaffMember();
        member.startInspection(target);
        openInspections.put(target.getInspectableId(), member);
    }

    private void finishInspection() {
        String id = ask("  facility identifier under inspection: ");
        Staff member = openInspections.remove(id);
        if (member == null) {
            System.out.println("  no inspection of " + id + " is running.");
            return;
        }
        Inspectable target = toilets.get(id);
        if (target == null && registered.contains(id)
                && park.findAttraction(id) instanceof Inspectable inspectable) {
            target = inspectable;
        }
        if (target == null) {
            System.out.println("  " + id + " could not be found any more.");
            return;
        }
        member.completeInspection(target, ask("  inspection result: ", "Checked and in order"));
    }

    // ---------------------------------- reports ----------------------------------

    private void showVisitHistory() {
        Attraction attraction = pickAttractionIfAny();
        attraction.displayVisitHistory();
        attraction.displayVisitHistoryByAge();
        attraction.displayVisitHistoryByNameThenId();
    }

    private void showDistinctVisitors() {
        List<Visitor> distinct = park.getDistinctVisitorsInIdOrder();
        System.out.println("  " + distinct.size()
                + " distinct visitor(s) across the park, while the attractions admitted "
                + allSeatsServed() + " seat(s) in total");
        for (Visitor visitor : distinct) {
            System.out.println("    " + visitor.getLabel());
        }
    }

    private void listEverything() {
        showAll("visitors typed in", visitors);
        showAll("staff typed in", staffMembers);
        showAll("rides and shows typed in", attractions);
        showAll("toilets typed in", toilets);
    }

    private void showAll(String title, Map<String, ?> typed) {
        System.out.println("  " + title + " (" + typed.size() + "):");
        for (Object item : typed.values()) {
            System.out.println("    " + item);
        }
    }

    private int allSeatsServed() {
        int total = 0;
        for (Attraction attraction : park.getAllAttractions()) {
            total += attraction.getVisitHistorySize();
        }
        return total;
    }

    /** Collects everything typed in this session into one park, so a save records all of it. */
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

    // ----------------------------------- files -----------------------------------

    private void savePark() {
        String fileName = ask("  file name [" + ParkStorage.DEFAULT_FILE_NAME + "]: ",
                ParkStorage.DEFAULT_FILE_NAME);
        ParkManager snapshot = parkToSave();
        if (ParkStorage.save(snapshot, fileName)) {
            System.out.println("  saved " + snapshot.getAttractionCount()
                    + " attraction(s) to " + fileName);
        } else {
            System.out.println("  " + fileName + " could not be written.");
        }
    }

    private void loadPark() {
        String fileName = ask("  file name [" + ParkStorage.DEFAULT_FILE_NAME + "]: ",
                ParkStorage.DEFAULT_FILE_NAME);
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

    // ------------------------- picking something already typed -------------------------

    private Attraction pickAttractionIfAny() {
        String id = ask("  attraction identifier: ");
        Attraction attraction = registered.contains(id) ? park.findAttraction(id) : null;
        if (attraction == null) {
            throw new IllegalStateException("no attraction is registered under id " + id
                    + " (use 6 to register one, 15 to list them).");
        }
        return attraction;
    }

    private Visitor pickVisitor() {
        String id = ask("  visitor identifier: ");
        Visitor known = visitors.get(id);
        if (known != null) {
            return known;
        }
        System.out.println("  visitor " + id + " has not been typed in yet, please add them:");
        return addVisitorNamed(id);
    }

    private Staff pickStaffMember() {
        String id = ask("  staff identifier: ");
        Staff known = staffMembers.get(id);
        if (known != null) {
            return known;
        }
        System.out.println("  staff member " + id + " has not been typed in yet, please add them:");
        return addStaffNamed(id);
    }

    private Visitor addVisitorNamed(String id) {
        Visitor visitor = new Visitor(id, ask("  name: "), askInt("  age", 25),
                ask("  ticket type [Day Pass]: ", Visitor.DEFAULT_TICKET_TYPE));
        visitors.put(visitor.getId(), visitor);
        return visitor;
    }

    private Staff addStaffNamed(String id) {
        Staff member = new Staff(id, ask("  name: "), askInt("  age", 30),
                ask("  role [" + Staff.DEFAULT_ROLE + "]: ", Staff.DEFAULT_ROLE));
        staffMembers.put(member.getId(), member);
        return member;
    }

    private Inspectable pickInspectable() {
        String id = ask("  facility identifier (a ride or a toilet): ");
        if (registered.contains(id) && park.findAttraction(id) instanceof Inspectable inspectable) {
            return inspectable;
        }
        Toilet toilet = toilets.get(id);
        if (toilet != null) {
            return toilet;
        }
        throw new IllegalStateException(id + " is not something that can be inspected"
                + " (a show cannot be inspected, and an unregistered ride is not in the park).");
    }

    // ------------------------------- typing answers -------------------------------

    private String ask(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        if (!input.hasNextLine()) {
            running = false;
            throw new Stop();
        }
        return input.nextLine().trim();
    }

    private String ask(String prompt, String fallback) {
        String value = ask(prompt);
        return value.isEmpty() ? fallback : value;
    }

    private int askInt(String label, int fallback) {
        String value = ask("  " + label + " [" + fallback + "]: ");
        if (value.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException notANumber) {
            System.out.println("  '" + value + "' is not a whole number, using " + fallback + ".");
            return fallback;
        }
    }

    private void welcome() {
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
