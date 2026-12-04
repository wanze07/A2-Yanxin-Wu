import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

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
public class FrontDesk {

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
