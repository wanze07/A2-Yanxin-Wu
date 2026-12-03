import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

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
public class AssignmentTwo {

    /** How long a run without a console waits for the first typed choice before it gives up. */
    private static final int WAIT_FOR_A_CHOICE_SECONDS = 5;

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
     * own. Every answer returns to the menu, so choosing 1 and then 2 in the same session is
     * normal.</p>
     *
     * <p>When the input has already ended — the output is being piped, or the run was
     * started without a keyboard — there is nobody to answer, so the eight demonstrations
     * run straight away and the session ends. {@code all} asks for that transcript
     * explicitly, which is how {@code sample-output.txt} is produced.</p>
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
        if (aChoiceIsComing(input)) {
            startMenu(input);
        } else {
            runAllParts();
        }
    }

    /**
     * Reports whether a choice can actually be typed, so the menu is offered when somebody is
     * there to answer and skipped when the run has no keyboard behind it.
     *
     * <p>A real terminal is recognised at once by {@code System.console()}. Started from a
     * task or with the output redirected, there is no console, so the program waits a few
     * seconds for the first line; if none arrives it prints the eight demonstrations instead
     * of sitting on a prompt nobody can reach.</p>
     *
     * @param input the reader the menu would use
     * @return true when the menu should be shown
     */
    private static boolean aChoiceIsComing(Scanner input) {
        if (System.console() != null) {
            return true;
        }
        System.out.println("[The menu opens when a choice is typed within "
                + WAIT_FOR_A_CHOICE_SECONDS + " seconds, otherwise the eight demonstrations run.]");
        ExecutorService probe = Executors.newSingleThreadExecutor(runnable -> {
            Thread worker = new Thread(runnable, "menu-probe");
            worker.setDaemon(true);
            return worker;
        });
        Future<Boolean> waiting = probe.submit(input::hasNextLine);
        try {
            return waiting.get(WAIT_FOR_A_CHOICE_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException noKeyboard) {
            return false;
        } finally {
            probe.shutdownNow();
        }
    }

    /**
     * Offers the three ways of running the program and keeps offering them until the user
     * quits, so the automatic demonstration and the typing front desk can both be shown in
     * one session.
     *
     * @param input the reader the menu and the front desk share
     */
    private static void startMenu(Scanner input) {
        boolean open = true;
        boolean nothingToReadYet = true;
        while (open) {
            System.out.println();
            Output.banner("PROG2004 ASSESSMENT 2 - THEME PARK SYSTEM");
            System.out.println("  Yanxin Wu - 25259450");
            System.out.println("  1  Run the eight demonstrations automatically");
            System.out.println("  2  Open the staff front desk (type visitors, staff, rides)");
            System.out.println("  3  Run one part of the brief (1-8)");
            System.out.println("  0  Quit");
            if (!input.hasNextLine()) {
                // No keyboard: the automated transcript is what the caller expects.
                if (nothingToReadYet) {
                    runAllParts();
                }
                return;
            }
            nothingToReadYet = false;
            String choice = readAnswer(input, "choice [1]: ", "1");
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
            if (!input.hasNextLine()) {
                open = false;
            }
        }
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
