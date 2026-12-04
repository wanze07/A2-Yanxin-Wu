import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** The entry point that demonstrates every part of the theme park system.
 * @author Yanxin Wu
 * @version 1.0
 */
public class AssignmentTwo {

    private static final int HINT_AFTER_SECONDS = 20;
    private static volatile boolean aChoiceWasTyped;
    private AssignmentTwo() {
        // no instances required
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            startMenu(new Scanner(System.in));
            return;
        }
        String requested = args[0].trim().toLowerCase();
        switch (requested) {
            case "interactive", "i", "desk" -> FrontDesk.run(new Scanner(System.in));
            case "menu", "m" -> startMenu(new Scanner(System.in));
            case "all", "demo", "0" -> runAllParts();
            default -> {
                int part = toPartNumber(requested);
                if (part >= 1 && part <= 8) {
                    runPart(part);
                } else {
                    System.out.println("Usage: java -cp bin AssignmentTwo [1-8 | all | interactive | menu]");
                    System.out.println("Nothing was run, because '" + args[0] + "' is not a choice.");
                }
            }
        }
    }

    private static void startMenu(Scanner input) {
        warnIfTheTerminalIsSilent();
        while (true) {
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
                    System.out.println();
                    System.out.println("Program closed.");
                    return;
                }
                default -> Output.log("no such choice: " + choice);
            }
        }
    }

    private static void showMenu() {
        System.out.println();
        Output.banner("PROG2004 ASSESSMENT 2 - THEME PARK SYSTEM");
        System.out.println("""
                  Yanxin Wu - 25259450
                  1  Run the eight demonstrations automatically
                  2  Open the staff front desk (type visitors, staff, rides)
                  3  Run one part of the brief (1-8)
                  0  Quit""");
    }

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

    private static String readAnswer(Scanner input, String prompt, String fallback) {
        System.out.print(prompt);
        if (!input.hasNextLine()) {
            System.out.println();
            return fallback;
        }
        String answer = input.nextLine().trim();
        return answer.isEmpty() ? fallback : answer;
    }

    public static void runAllParts() {
        for (int part = 1; part <= 8; part++) {
            runPart(part);
        }
        System.out.println();
        System.out.println("End of the demonstration.");
    }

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

    private static int toPartNumber(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException notANumber) {
            return 0;
        }
    }

    /** Prints one indented line per object, the way the transcript shows them. */
    private static void printAll(Object... items) {
        for (Object item : items) {
            System.out.println("    " + item);
        }
    }

    // PART 1 - Modelling the park's people

    public static void demonstratePeople() {
        Output.banner("PART 1 - MODELLING THE PARK'S PEOPLE");
        Staff rideOperator = new Staff("101", "Dr Alice Smith", 41, "Ride Operator");
        Staff showHost = new Staff("102", "Mr Ben Carter", 35);
        Output.log("Staff created, printed with their full details:");
        printAll(rideOperator, showHost);
        Visitor visitorA = new Visitor("1001", "Alice Chen", 24, "Annual Pass");
        Visitor visitorB = new Visitor("1002", "Bob Li", 31);
        Visitor visitorC = new Visitor("1003", "Chloe Ng", 24);
        Output.log("Visitors created, printed with their full details:");
        printAll(visitorA, visitorB, visitorC);

        // An invalid value is refused in the constructor, so no object can be born invalid.
        try {
            Output.log("VALIDATION | a visitor with a non-numeric id was accepted, which is wrong: "
                    + new Visitor("10A1", "Typo Person", 24));
        } catch (IllegalArgumentException expected) {
            Output.log("VALIDATION | the constructor refused an invalid visitor: " + expected.getMessage());
        }

        // The identifier decides who the person is, not the object reference.
        Visitor samePerson = new Visitor("1001", "Alice Chen", 24, "Day Pass");
        Output.log("IDENTITY | a second object for visitor 1001 equals the first: "
                + visitorA.equals(samePerson) + " (hashCodes " + visitorA.hashCode()
                + " and " + samePerson.hashCode() + ")");
        List<Visitor> inArrivalOrder = new ArrayList<>(List.of(visitorB, visitorC, visitorA));
        Output.log("ORDER | visitors before sorting: " + labels(inArrivalOrder));
        Collections.sort(inArrivalOrder);
        Output.log("ORDER | visitors ordered by age (name breaks ties): " + labels(inArrivalOrder));
    }

    // PART 2 - Modelling the park's attractions

    public static void demonstrateAttractions() {
        Output.banner("PART 2 - MODELLING THE PARK'S ATTRACTIONS");
        Staff rideOperator = new Staff("101", "Dr Alice Smith", 41, "Ride Operator");
        Staff showHost = new Staff("102", "Mr Ben Carter", 35);
        Ride thunderLoop = new Ride("R101", "Thunder Loop", 4);
        Show aquaCircus = new Show("W201", "Aqua Circus", 6);
        Toilet gateToilet = new Toilet("T1", "Toilet near the main gate");
        Output.log("Attractions and facility created:");
        printAll(thunderLoop, aquaCircus, gateToilet);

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
        Output.log("INSPECT | closed state visible to the rest of the park: " + thunderLoop.isClosed());
        rideOperator.completeInspection(thunderLoop, "Brake pads replaced, clearance 12 cm");
        Output.log("INSPECT | Thunder Loop reports: " + thunderLoop.getInspectionStatus());
        Output.log("INSPECT | the show is not inspectable: it is an attraction without "
                + "Inspectable, exactly as the brief requires");
    }

    // PART 3 - The waiting line

    public static void demonstrateWaitingLine() {
        Output.banner("PART 3 - THE WAITING LINE");
        Staff rideOperator = new Staff("101", "Dr Alice Smith", 41, "Ride Operator");
        Ride thunderLoop = new Ride("R101", "Thunder Loop", 4);
        thunderLoop.assignOperator(rideOperator);
        Visitor visitorA = new Visitor("1001", "Alice Chen", 24, "Annual Pass");
        Visitor visitorB = new Visitor("1002", "Bob Li", 31);
        Visitor visitorC = new Visitor("1003", "Chloe Ng", 24);
        Output.log("QUEUE | three visitors join the line in arrival order");
        for (Visitor visitor : List.of(visitorB, visitorA, visitorC)) {
            thunderLoop.addVisitorToLine(visitor);
        }
        thunderLoop.displayWaitingLine();
        Output.log("QUEUE | the visitor who arrived first is served next");
        Visitor served = thunderLoop.removeNextVisitorFromLine();
        Output.log("QUEUE | the park took " + (served == null ? "nobody" : served.getLabel())
                + " from the front");
        thunderLoop.displayWaitingLine();
        Output.log("QUEUE | removed visitors leave the line: " + thunderLoop.getWaitingCount()
                + " still waiting");
    }

    // PART 4 - The visit history

    public static void demonstrateVisitHistory() {
        Output.banner("PART 4 - THE VISIT HISTORY");
        Show aquaCircus = new Show("W201", "Aqua Circus", 6);
        Visitor visitorA = new Visitor("1001", "Alice Chen", 24, "Annual Pass");
        Visitor visitorB = new Visitor("1002", "Bob Li", 31);
        Visitor visitorC = new Visitor("1003", "Chloe Ng", 24);
        Visitor visitorD = new Visitor("1004", "Dana Wu", 19, "Family Pass");
        Output.log("HISTORY | four admissions are recorded, Alice attends twice");
        for (Visitor visitor : List.of(visitorB, visitorC, visitorA, visitorA)) {
            aquaCircus.recordVisitorInHistory(visitor);
        }
        aquaCircus.isInVisitHistory(visitorD);
        aquaCircus.isInVisitHistory(visitorA);
        Output.log("HISTORY | the history holds " + aquaCircus.getVisitHistorySize() + " admission(s)");
        aquaCircus.displayVisitHistory();
        aquaCircus.displayVisitHistoryByAge();
        aquaCircus.displayVisitHistoryByNameThenId();
    }

    // PART 5 - Operating an attraction

    public static void demonstrateOperatingAnAttraction() {
        Output.banner("PART 5 - OPERATING AN ATTRACTION");
        Staff rideOperator = new Staff("103", "Ms Cara Doyle", 29, "Ride Operator");
        Staff showHost = new Staff("104", "Mr Dan Ellis", 33, "Show Host");
        Ride skyWheel = new Ride("R102", "Sky Wheel", 3);
        Show lanternShow = new Show("W202", "Lantern Parade", 5);
        Output.log("RUN | Sky Wheel is unstaffed, so it must refuse to run");
        skyWheel.runCycle();
        skyWheel.assignOperator(rideOperator);
        for (Visitor visitor : List.of(new Visitor("1005", "Eve Tan", 27), new Visitor("1006", "Finn Ng", 30), new Visitor("1007", "Gina Park", 24), new Visitor("1008", "Hugo Lin", 35, "Family Pass"), new Visitor("1009", "Ivy Zhao", 22))) {
            skyWheel.addVisitorToLine(visitor);
        }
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
        int emptyHouse = lanternShow.runCycle();
        Output.log("RUN | the empty performance admitted " + Output.visitors(emptyHouse)
                + " and still counted, cycles run: " + lanternShow.getCyclesCompleted());
        for (Visitor visitor : List.of(new Visitor("1010", "Jade Moore", 27, "Day Pass"), new Visitor("1011", "Kai Brown", 22, "Day Pass"))) {
            lanternShow.addVisitorToLine(visitor);
        }
        int fullHouse = lanternShow.runCycle();
        Output.log("RUN | the next performance admitted " + Output.visitors(fullHouse)
                + ", history holds " + Output.visitors(lanternShow.getVisitHistorySize()));
        Output.log("RUN | a show without an operator must refuse to run");
        lanternShow.removeOperator();
        lanternShow.runCycle();
        lanternShow.assignOperator(showHost);
    }

    // PART 6 - Managing the park

    public static void demonstrateParkManagement() {
        Output.banner("PART 6 - MANAGING THE PARK");
        Staff rideOperator = new Staff("101", "Dr Alice Smith", 41, "Ride Operator");
        Staff showHost = new Staff("102", "Mr Ben Carter", 35, "Show Host");
        ParkManager park = new ParkManager();
        Ride thunderLoop = new Ride("R101", "Thunder Loop", 4);
        Show aquaCircus = new Show("W201", "Aqua Circus", 6);
        Ride skyWheel = new Ride("R103", "Sky Wheel", 2);
        for (Attraction attraction : List.of(thunderLoop, aquaCircus, skyWheel)) {
            attraction.assignOperator(attraction instanceof Show ? showHost : rideOperator);
        }
        for (Attraction attraction : List.of(thunderLoop, aquaCircus, skyWheel)) {
            park.registerAttraction(attraction);
        }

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
        printAll(park.getDistinctVisitorsInIdOrder().toArray());
        Output.log("PARK | " + distinct.size() + " distinct visitor(s) across the park, while "
                + "the attractions admitted " + (park.getSeatCountFor("R101") + park.getSeatCountFor("W201")
                        + park.getSeatCountFor("R103")) + " seat(s) in total");
    }

    // PART 7 - Backing up and restoring the park

    public static void demonstrateBackupAndRestore() {
        Output.banner("PART 7 - BACKING UP AND RESTORING THE PARK");
        Staff rideOperator = new Staff("105", "Ms Lila Grant", 38, "Ride Operator");
        Staff showHost = new Staff("106", "Mr Owen Hart", 44, "Show Host");
        ParkManager original = new ParkManager();
        Ride ferrisWheel = new Ride("R301", "Ferris Wheel", 3);
        Show puppetShow = new Show("W301", "Puppet Theatre", 4);
        for (Attraction attraction : List.of(ferrisWheel, puppetShow)) {
            attraction.assignOperator(attraction instanceof Show ? showHost : rideOperator);
        }
        for (Attraction attraction : List.of(ferrisWheel, puppetShow)) {
            original.registerAttraction(attraction);
        }

        Visitor visitorP = new Visitor("2001", "Priya Nair", 26, "Day Pass");
        Visitor visitorQ = new Visitor("2002", "Quinn Reed", 34, "Annual Pass");
        Visitor visitorR = new Visitor("2003", "Rosa Silva", 19, "Family Pass");
        Visitor visitorS = new Visitor("2004", "Sol Tanaka", 41, "Day Pass");
        for (Visitor visitor : List.of(visitorP, visitorQ, visitorR, visitorS)) {
            ferrisWheel.addVisitorToLine(visitor);
        }
        ferrisWheel.runCycle();
        puppetShow.addVisitorToLine(visitorQ);
        puppetShow.addVisitorToLine(visitorP);
        puppetShow.runCycle();
        puppetShow.runCycle();
        Output.log("BACKUP | park before saving: " + original.getAttractionCount()
                + " attraction(s), seats served "
                + (original.getSeatCountFor("R301") + original.getSeatCountFor("W301")));
        Output.log("BACKUP | save returned " + ParkStorage.save(original, ParkStorage.DEFAULT_FILE_NAME));
        ParkManager restored = ParkStorage.load(ParkStorage.DEFAULT_FILE_NAME);
        if (restored == null) {
            Output.log("RESTORE | nothing could be restored");
            return;
        }

        Output.log("RESTORE | comparing the saved park with the restored park");
        compareParks(original, restored);
        Output.log("RESTORE | the restored park still runs: the Ferris Wheel " + "serves its restored queue");
        restored.findAttraction("R301").runCycle();
        Output.log("RESTORE | seats after one more restored cycle: " + restored.getSeatCountFor("R301"));
        Output.log("RESTORE | a missing file must not stop the program");
        Output.log("RESTORE | load of a missing file returned "
                + (ParkStorage.load("park-data-that-does-not-exist.txt") == null
                        ? "null, and the program continues" : "a park"));
        Output.log("RESTORE | a corrupted file must cost only the bad lines");
        writeCorruptedFile("park-data-corrupted.txt");
        ParkManager recovered = ParkStorage.load("park-data-corrupted.txt");
        if (recovered != null) {
            Output.log("RESTORE | the recovered park holds " + recovered.getAttractionCount()
                    + " attraction(s) and " + recovered.getSeatCountFor("R401") + " seat(s) at R401");
        }
    }

    private static void writeCorruptedFile(String fileName) {
        List<String> lines = List.of("STAFF|107|Ms Mia Stone|33|Ride Operator", "ATTRACTION|Ride|R401|Rolling Hills|2|1|107","QUEUE|R401|3001","QUEUE|R401", "HISTORY|R401|3001","VISITOR|3002|Nina Fox|thirty|Day Pass","UNKNOWN|4|5|6", "HISTORY|R401|3001","VISITOR|3001|Nina Fox|23|Day Pass");
        try {
            Files.write(Paths.get(fileName), lines, StandardCharsets.UTF_8);
            Output.log("RESTORE | a deliberately corrupted file was written to " + fileName);
        } catch (IOException failure) {
            Output.log("RESTORE | the corrupted test file could not be written: " + failure.getMessage());
        }
    }

    /** Prints one comparison line per attraction, so a lost value cannot pass unnoticed. */
    private static void compareParks(ParkManager original, ParkManager restored) {
        if (original.getAttractionCount() != restored.getAttractionCount()) {
            Output.log("RESTORE | attraction count differs: " + original.getAttractionCount()
                    + " saved, " + restored.getAttractionCount() + " restored");
        }
        for (Attraction saved : original.getAllAttractions()) {
            String id = saved.getAttractionId();
            Attraction loaded = restored.findAttraction(id);
            if (loaded == null) {
                Output.log("RESTORE | mismatch, " + id + " was not restored");
                continue;
            }
            Output.log("RESTORE | " + id + " comparison -> operator "
                    + same(saved.getOperator(), loaded.getOperator()) + ", waiting "
                    + same(saved.getWaitingCount(), loaded.getWaitingCount()) + ", history "
                    + same(saved.getVisitHistorySize(), loaded.getVisitHistorySize()) + ", cycles "
                    + same(saved.getCyclesCompleted(), loaded.getCyclesCompleted()));
            Output.log("RESTORE | " + id + " waiting line after restore: "
                    + labels(loaded.getWaitingLineSnapshot()));
            Output.log("RESTORE | " + id + " history after restore: "
                    + labels(loaded.getVisitHistorySnapshot()));
        }
    }

    private static String same(Staff saved, Staff loaded) {
        return same(saved == null ? null : saved.getId(), loaded == null ? null : loaded.getId());
    }

    private static String same(Object saved, Object loaded) {
        return Objects.equals(saved, loaded) ? "match" : "MISMATCH";
    }

    // PART 8 - Running the park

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
        String[] names = {"Ana Bell", "Bo Chen", "Cid Diaz", "Dee Evans", "Eli Frost", "Fay Gray", "Gus Hall", "Hana Ito", "Ian Jones", "Joy Kim", "Ken Lowe", "Lia Moss", "Max Nunez", "Ned Owens", "Ola Price", "Pia Quinn", "Ray Ross", "Sam Tray", "Tia Ueda", "Uma Vale"};
        for (int index = 0; index < 10; index++) {
            coaster.addVisitorToLine(guest(index, names, 18 + index));
            parade.addVisitorToLine(guest(index + 5, names, 20 + index));
        }
        for (int index = 15; index < 20; index++) {
            carousel.addVisitorToLine(guest(index, names, 22 + index));
        }

        VisitorCounter counter = new VisitorCounter();
        List<Attraction> attractionsToRun = List.of(coaster, parade, carousel);
        List<Future<?>> futures = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(attractionsToRun.size());
        try {
            for (Attraction attraction : attractionsToRun) {
                futures.add(pool.submit(new AttractionRunner(attraction, 4, counter)));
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

    /** Builds visitor 4001 + index, so the twenty demonstration visitors stay one line each. */
    private static Visitor guest(int index, String[] names, int age) {
        return new Visitor(String.valueOf(4001 + index), names[index], age);
    }

    private static String labels(List<Visitor> visitors) {
        return visitors.isEmpty() ? "(nobody)" : visitors.stream().map(Visitor::getLabel)
                        .collect(Collectors.joining(", ", "[", "]"));
    }
}
