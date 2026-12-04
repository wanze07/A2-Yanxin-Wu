/*
 * PROG2004 Assessment 2 - ParkStorage.java, a program on its own.
 *
 * Everything this file needs is in this file: the classes below are the ones
 * the project keeps in separate files. Delete every other source file and this
 * one still compiles and runs:
 *
 *     javac ParkStorage.java
 *     java ParkStorage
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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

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

/** Small helper that puts every console message in a consistent shape.
 * @author Yanxin Wu
 * @version 1.0
 */
final class Output {

    private Output() {
        // no instances required
    }

    public static void log(String message) {
        System.out.println("[" + Thread.currentThread().getName() + "] " + message);
    }

    public static void banner(String title) {
        System.out.println();
        System.out.println("==================================================================");
        System.out.println(title);
        System.out.println("==================================================================");
    }

    public static void result(String label, Object value) {
        System.out.println("    " + label + ": " + value);
    }

    public static String visitors(int count) {
        return count + (count == 1 ? " visitor" : " visitors");
    }
}

/** The shared identity of every person the park keeps a record of: staff and visitors.
 * @author Yanxin Wu
 * @version 1.0
 */
abstract class Person {

    private static final int MIN_AGE = 1;
    private static final int MAX_AGE = 120;
    private static final int MIN_NAME_LENGTH = 2;
    private static final int MAX_NAME_LENGTH = 60;
    private final String id;
    private final String name;
    private final int age;

    protected Person(String id, String name, int age) {
        this.id = validateId(id);
        this.name = validateName(name);
        this.age = validateAge(age);
    }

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

    private static int validateAge(int age) {
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException(
                    "Age must be between " + MIN_AGE + " and " + MAX_AGE + ", got: " + age);
        }
        return age;
    }

    public final String getId() {
        return id;
    }

    public final String getName() {
        return name;
    }

    public final int getAge() {
        return age;
    }

    public final String getLabel() {
        return name + " [" + id + "]";
    }

    protected final String describeCore() {
        return "id " + id + " | " + name + " | age " + age;
    }

    @Override
    public abstract String toString();
}


/** A visitor who comes to the park to enjoy its attractions.
 * @author Yanxin Wu
 * @version 1.0
 */
class Visitor extends Person implements Comparable<Visitor> {

    public static final String DEFAULT_TICKET_TYPE = "Day Pass";
    private static final int MIN_TICKET_LENGTH = 2;
    private static final int MAX_TICKET_LENGTH = 30;
    private final String ticketType;

    public Visitor(String id, String name, int age, String ticketType) {
        super(id, name, age);
        this.ticketType = validateTicketType(ticketType);
    }

    public Visitor(String id, String name, int age) {
        this(id, name, age, DEFAULT_TICKET_TYPE);
    }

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

    public String getTicketType() {
        return ticketType;
    }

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

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    @Override
    public String toString() {
        return "Visitor { " + describeCore() + " | ticket " + ticketType + " }";
    }
}

/** A member of staff who operates an attraction and inspects anything that needs it.
 * @author Yanxin Wu
 * @version 1.0
 */
class Staff extends Person {

    public static final String DEFAULT_ROLE = "Attraction Operator";
    private static final int MIN_ROLE_LENGTH = 2;
    private static final int MAX_ROLE_LENGTH = 40;
    private final String role;

    public Staff(String id, String name, int age, String role) {
        super(id, name, age);
        this.role = validateRole(role);
    }

    public Staff(String id, String name, int age) {
        this(id, name, age, DEFAULT_ROLE);
    }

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

    public String getRole() {
        return role;
    }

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

    @Override
    public String toString() {
        return "Staff { " + describeCore() + " | role " + role + " }";
    }
}

/** The reusable contract for anything the park's staff must inspect for safety.
 * @author Yanxin Wu
 * @version 1.0
 */
interface Inspectable {

    String getInspectableId();

    String getInspectableName();

    void closeForInspection(String inspectorName);

    void recordInspectionResult(String inspectorName, String result);

    void reopenAfterInspection();

    boolean isClosed();

    String getInspectionStatus();
}


/** The shared machinery of every attraction in the park.
 * @author Yanxin Wu
 * @version 1.0
 */
abstract class Attraction {

    private static final int MIN_VISITORS_PER_CYCLE = 1;
    private static final int MAX_VISITORS_PER_CYCLE = 200;
    private static final int MAX_ID_LENGTH = 20;
    private static final int MAX_NAME_LENGTH = 40;
    private final String attractionId;
    private final String name;
    private final int visitorsPerCycle;
    private final Deque<Visitor> waitingLine = new ArrayDeque<>();
    private final List<Visitor> visitHistory = new ArrayList<>();
    private Staff operator;
    private int cyclesCompleted;
    private int lastCycleServed;

    protected Attraction(String attractionId, String name, int visitorsPerCycle) {
        this.attractionId = validateId(attractionId);
        this.name = validateName(name);
        this.visitorsPerCycle = validateVisitorsPerCycle(visitorsPerCycle);
    }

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

    private static int validateVisitorsPerCycle(int visitorsPerCycle) {
        if (visitorsPerCycle < MIN_VISITORS_PER_CYCLE || visitorsPerCycle > MAX_VISITORS_PER_CYCLE) {
            throw new IllegalArgumentException("Visitors per cycle must be between "
                    + MIN_VISITORS_PER_CYCLE + " and " + MAX_VISITORS_PER_CYCLE
                    + ", got: " + visitorsPerCycle);
        }
        return visitorsPerCycle;
    }

    public abstract String getKind();
    public abstract int runCycle();

    public String getAttractionId() {
        return attractionId;
    }

    public String getName() {
        return name;
    }

    public int getVisitorsPerCycle() {
        return visitorsPerCycle;
    }

    public int getCyclesCompleted() {
        return cyclesCompleted;
    }

    public int getLastCycleServedCount() {
        return lastCycleServed;
    }

    public Staff getOperator() {
        return operator;
    }

    public boolean hasOperator() {
        return operator != null;
    }

    public synchronized int getWaitingCount() {
        return waitingLine.size();
    }

    public synchronized boolean hasVisitorsWaiting() {
        return !waitingLine.isEmpty();
    }

    public synchronized int getVisitHistorySize() {
        return visitHistory.size();
    }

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

    public synchronized void addVisitorToLine(Visitor visitor) {
        if (visitor == null) {
            throw new IllegalArgumentException("A visitor is required to join the line.");
        }
        waitingLine.addLast(visitor);
        Output.log("QUEUE | " + attractionId + " | " + visitor.getLabel()
                + " joined the line, position " + waitingLine.size());
    }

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

    public synchronized void recordVisitorInHistory(Visitor visitor) {
        if (visitor == null) {
            throw new IllegalArgumentException("A visitor is required to enter the history.");
        }
        visitHistory.add(visitor);
        Output.log("HISTORY | " + attractionId + " | recorded " + visitor.getLabel()
                + ", " + Output.visitors(visitHistory.size()) + " in the history");
    }

    public synchronized boolean isInVisitHistory(Visitor visitor) {
        boolean found = visitor != null && visitHistory.contains(visitor);
        Output.log("HISTORY | " + attractionId + " | " + (visitor == null ? "no visitor given" : visitor.getLabel())
                + (found ? " is in the history" : " is not in the history"));
        return found;
    }

    public synchronized void displayVisitHistory() {
        showHistory("visit history, in service order (" + Output.visitors(visitHistory.size()) + ")",
                visitHistory, Visitor::toString);
    }

    public synchronized void displayVisitHistoryByAge() {
        List<Visitor> ordered = new ArrayList<>(visitHistory);
        ordered.sort(null);
        showHistory("visit history, ordered by age (youngest first)", ordered,
                visitor -> "age " + visitor.getAge() + " - " + visitor);
    }

    public synchronized void displayVisitHistoryByNameThenId() {
        List<Visitor> ordered = new ArrayList<>(visitHistory);
        ordered.sort(Comparator.comparing(Visitor::getName).thenComparing(Visitor::getId));
        showHistory("visit history, ordered by name then by visitor id (age not used)", ordered,
                visitor -> visitor.getName() + " [id " + visitor.getId() + "]");
    }

    /** Prints one numbered listing, so the three orders share a single loop. */
    private void showHistory(String title, List<Visitor> ordered,
            java.util.function.Function<Visitor, String> line) {
        Output.log("HISTORY | " + attractionId + " | " + title + ":");
        if (ordered.isEmpty()) {
            System.out.println("    (nobody has been served yet)");
            return;
        }
        for (int position = 1; position <= ordered.size(); position++) {
            System.out.println("    " + position + ". " + line.apply(ordered.get(position - 1)));
        }
    }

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

    protected synchronized void completeCycle(int servedVisitors) {
        cyclesCompleted++;
        lastCycleServed = servedVisitors;
        Output.log("CYCLE | " + attractionId + " | cycle " + cyclesCompleted + " completed, serving "
                + Output.visitors(servedVisitors));
    }

    public synchronized void restoreCycleCount(int cycles) {
        if (cycles < 0) {
            throw new IllegalArgumentException("A cycle count cannot be negative: " + cycles);
        }
        this.cyclesCompleted = cycles;
    }

    public synchronized List<Visitor> getWaitingLineSnapshot() {
        return new ArrayList<>(waitingLine);
    }

    public synchronized List<Visitor> getVisitHistorySnapshot() {
        return new ArrayList<>(visitHistory);
    }

    @Override
    public String toString() {
        String operatorText = operator == null ? "unstaffed" : operator.getLabel();
        return getKind() + " { id " + attractionId + " | " + name + " | operator " + operatorText
                + " | " + visitorsPerCycle + " per cycle | " + getCyclesCompleted() + " cycle(s) run"
                + " | " + Output.visitors(getWaitingCount()) + " waiting"
                + " | " + Output.visitors(getVisitHistorySize()) + " served }";
    }
}

/** A ride, such as a roller coaster or a merry-go-round.
 * @author Yanxin Wu
 * @version 1.0
 */
class Ride extends Attraction implements Inspectable {

    public static final int DEFAULT_SEATS_PER_CYCLE = 4;
    private boolean closedForInspection;
    private String currentInspector;
    private String lastInspectionResult = "no inspection recorded";
    private String lastInspector = "nobody";

    public Ride(String attractionId, String name) {
        this(attractionId, name, DEFAULT_SEATS_PER_CYCLE);
    }

    public Ride(String attractionId, String name, int visitorsPerCycle) {
        super(attractionId, name, visitorsPerCycle);
    }

    @Override
    public String getKind() {
        return "Ride";
    }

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

    @Override
    public String getInspectableId() {
        return getAttractionId();
    }

    @Override
    public String getInspectableName() {
        return getName();
    }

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

    @Override
    public synchronized boolean isClosed() {
        return closedForInspection;
    }

    @Override
    public synchronized String getInspectionStatus() {
        if (closedForInspection) {
            return "CLOSED for inspection by " + currentInspector;
        }
        return "OPEN | last inspection: " + lastInspectionResult + " (by " + lastInspector + ")";
    }
}

/** A show, such as a live performance.
 * @author Yanxin Wu
 * @version 1.0
 */
class Show extends Attraction {

    public static final int DEFAULT_SEATS_PER_CYCLE = 6;

    public Show(String attractionId, String name) {
        this(attractionId, name, DEFAULT_SEATS_PER_CYCLE);
    }

    public Show(String attractionId, String name, int visitorsPerCycle) {
        super(attractionId, name, visitorsPerCycle);
    }

    @Override
    public String getKind() {
        return "Show";
    }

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


/** The whole park: the collection of attractions management works with at once.
 * @author Yanxin Wu
 * @version 1.0
 */
class ParkManager {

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


/** Backs the park up to a text file and restores it afterwards.
 * @author Yanxin Wu
 * @version 1.0
 */
public final class ParkStorage {

    public static final String DEFAULT_FILE_NAME = "park-data.txt";
    private static final String SEPARATOR = "|";
    private static final String TYPE_STAFF = "STAFF";
    private static final String TYPE_VISITOR = "VISITOR";
    private static final String TYPE_ATTRACTION = "ATTRACTION";
    private static final String TYPE_QUEUE = "QUEUE";
    private static final String TYPE_HISTORY = "HISTORY";

    private ParkStorage() {
        // no instances required
    }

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

    private static void requireValues(String[] values, int expected, String type) {
        if (values.length != expected) {
            throw new IllegalArgumentException(
                    "a " + type + " record needs " + (expected - 1) + " value(s) after its type, got "
                            + (values.length - 1));
        }
    }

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

    private static String join(String... values) {
        return String.join(SEPARATOR, values);
    }

    /**
     * Saves a typed park to a file, loads it back and compares the two.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Output.banner("PARK STORAGE - this class on its own");
        ParkManager park = new ParkManager();
        Ride ride = new Ride(Ask.text("ride id", "R301"), Ask.text("ride name", "Ferris Wheel"),
                Ask.number("seats per cycle", 3));
        ride.assignOperator(new Staff("105", "Ms Lila Grant", 38));
        int howMany = Ask.number("Visitors to queue and serve first", 3);
        for (int number = 1; number <= howMany; number++) {
            ride.addVisitorToLine(new Visitor(String.valueOf(2000 + number), "Visitor " + number, 20 + number));
        }
        ride.runCycle();
        park.registerAttraction(ride);
        String fileName = Ask.text("File name", ParkStorage.DEFAULT_FILE_NAME);
        Output.result("saved", ParkStorage.save(park, fileName));
        ParkManager restored = ParkStorage.load(fileName);
        if (restored == null) {
            Output.log("nothing was restored, the program still ends normally");
            return;
        }
        Attraction found = restored.findAttraction(ride.getAttractionId());
        Output.result("attractions restored", restored.getAttractionCount());
        if (found != null) {
            Output.result("history restored", found.getVisitHistorySize());
            Output.result("queue restored", found.getWaitingCount());
            Output.result("cycles restored", found.getCyclesCompleted());
        }
        Output.result("a missing file returns null", ParkStorage.load("park-data-that-does-not-exist.txt") == null);
    }
}
