import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * The shared machinery of every attraction in the park.
 *
 * <p>Every attraction — ride or show — has an identifier, a name, a waiting line,
 * a record of who has been served, an operator and the number of visitors it serves
 * in one cycle. That state and behaviour live here, once, so each specific kind of
 * attraction inherits it instead of repeating it.</p>
 *
 * <p>The class is abstract, so nobody can create a "generic attraction" that is none
 * of the specific kinds: a subclass must exist before an object can be built.</p>
 *
 * <p>What the subclasses cannot share is the rule for running a cycle. That rule is
 * the abstract method {@link #runCycle()}, so the shared machinery stays in one place
 * while each kind supplies its own decision about whether and how a cycle runs.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public abstract class Attraction {

    /** The smallest batch an attraction may serve in one cycle. */
    private static final int MIN_VISITORS_PER_CYCLE = 1;

    /** The largest batch an attraction may serve in one cycle. */
    private static final int MAX_VISITORS_PER_CYCLE = 200;

    /** The longest acceptable attraction identifier, in characters. */
    private static final int MAX_ID_LENGTH = 20;

    /** The longest acceptable attraction name, in characters. */
    private static final int MAX_NAME_LENGTH = 40;

    /** The identifier the park uses to look this attraction up. */
    private final String attractionId;

    /** The name visitors see on the sign. */
    private final String name;

    /** How many visitors this attraction serves in one cycle. */
    private final int visitorsPerCycle;

    /**
     * The waiting line: visitors are served strictly in arrival order, so the queue is
     * the natural fit. It has no fixed capacity, matching visitors who queue freely.
     */
    private final Deque<Visitor> waitingLine = new ArrayDeque<>();

    /**
     * The visit history: visitors already served. It grows without a fixed size and the
     * same visitor may legitimately appear more than once, so it is an ordered list
     * rather than a set.
     */
    private final List<Visitor> visitHistory = new ArrayList<>();

    /** The member of staff running this attraction, or null when unstaffed. */
    private Staff operator;

    /** How many cycles this attraction has completed during the day. */
    private int cyclesCompleted;

    /** How many visitors the most recent cycle served. */
    private int lastCycleServed;

    /**
     * Builds an attraction after validating the values supplied by the caller.
     *
     * @param attractionId      the identifier used for lookups, letters and digits only
     * @param name              the name of the attraction
     * @param visitorsPerCycle  how many visitors one cycle serves
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    protected Attraction(String attractionId, String name, int visitorsPerCycle) {
        this.attractionId = validateId(attractionId);
        this.name = validateName(name);
        this.visitorsPerCycle = validateVisitorsPerCycle(visitorsPerCycle);
    }

    /**
     * Checks that an attraction identifier is present, short enough, and built from
     * letters, digits, hyphens and underscores so it survives the backup file format.
     *
     * @param attractionId the identifier supplied by the caller
     * @return the trimmed identifier
     * @throws IllegalArgumentException if the identifier is blank or contains other characters
     */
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

    /**
     * Checks that an attraction name is present and short enough.
     *
     * @param name the name supplied by the caller
     * @return the trimmed name
     * @throws IllegalArgumentException if the name is blank or too long
     */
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

    /**
     * Checks that the batch size is inside the range the park allows.
     *
     * @param visitorsPerCycle the batch size supplied by the caller
     * @return the validated batch size
     * @throws IllegalArgumentException if the batch size is out of range
     */
    private static int validateVisitorsPerCycle(int visitorsPerCycle) {
        if (visitorsPerCycle < MIN_VISITORS_PER_CYCLE || visitorsPerCycle > MAX_VISITORS_PER_CYCLE) {
            throw new IllegalArgumentException("Visitors per cycle must be between "
                    + MIN_VISITORS_PER_CYCLE + " and " + MAX_VISITORS_PER_CYCLE
                    + ", got: " + visitorsPerCycle);
        }
        return visitorsPerCycle;
    }

    /**
     * Reports the kind of attraction this is, for display and for the backup file.
     *
     * @return "Ride" or "Show"
     */
    public abstract String getKind();

    /**
     * Runs one cycle in the way that suits this kind of attraction.
     *
     * <p>A ride runs only when it has an operator, at least one visitor waiting and it
     * is not closed for inspection. A show runs whenever it has an operator, even to an
     * empty house. Each subclass supplies its own rule here.</p>
     *
     * @return the number of visitors served by this cycle, which is zero when the
     *         attraction refused to run or nobody was waiting
     */
    public abstract int runCycle();

    /**
     * Reports the identifier of this attraction.
     *
     * @return the identifier used for lookups
     */
    public String getAttractionId() {
        return attractionId;
    }

    /**
     * Reports the name of this attraction.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Reports how many visitors one cycle serves.
     *
     * @return the batch size
     */
    public int getVisitorsPerCycle() {
        return visitorsPerCycle;
    }

    /**
     * Reports how many cycles this attraction has completed.
     *
     * @return the number of completed cycles
     */
    public int getCyclesCompleted() {
        return cyclesCompleted;
    }

    /**
     * Reports how many visitors the most recent cycle served.
     *
     * @return the size of the last batch, or zero when the last attempt was refused
     */
    public int getLastCycleServedCount() {
        return lastCycleServed;
    }

    /**
     * Reports the member of staff running this attraction.
     *
     * @return the operator, or null when the attraction is unstaffed
     */
    public Staff getOperator() {
        return operator;
    }

    /**
     * Reports whether an operator is currently assigned.
     *
     * @return true when somebody is running this attraction
     */
    public boolean hasOperator() {
        return operator != null;
    }

    /**
     * Reports how many visitors are waiting.
     *
     * @return the size of the waiting line
     */
    public synchronized int getWaitingCount() {
        return waitingLine.size();
    }

    /**
     * Reports whether anybody is waiting.
     *
     * @return true when at least one visitor is in the line
     */
    public synchronized boolean hasVisitorsWaiting() {
        return !waitingLine.isEmpty();
    }

    /**
     * Reports how many visitors this attraction has served.
     *
     * @return the size of the visit history
     */
    public synchronized int getVisitHistorySize() {
        return visitHistory.size();
    }

    /**
     * Assigns the member of staff who will run this attraction.
     *
     * @param staff the member of staff taking over, or null to clear the assignment
     * @return true when the assignment changed
     */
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

    /**
     * Removes the current operator, leaving the attraction unstaffed and unable to run.
     *
     * @return true when an operator was removed
     */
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

    /**
     * Adds a visitor to the end of the waiting line.
     *
     * @param visitor the visitor joining the line
     * @throws IllegalArgumentException if the visitor is null
     */
    public synchronized void addVisitorToLine(Visitor visitor) {
        if (visitor == null) {
            throw new IllegalArgumentException("A visitor is required to join the line.");
        }
        waitingLine.addLast(visitor);
        Output.log("QUEUE | " + attractionId + " | " + visitor.getLabel()
                + " joined the line, position " + waitingLine.size());
    }

    /**
     * Removes and returns the visitor who has waited longest.
     *
     * @return the visitor at the front of the line, or null when the line is empty
     */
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

    /**
     * Displays everybody waiting, in the order they joined the line.
     */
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

    /**
     * Records that this attraction served a visitor.
     *
     * @param visitor the visitor who was served
     * @throws IllegalArgumentException if the visitor is null
     */
    public synchronized void recordVisitorInHistory(Visitor visitor) {
        if (visitor == null) {
            throw new IllegalArgumentException("A visitor is required to enter the history.");
        }
        visitHistory.add(visitor);
        Output.log("HISTORY | " + attractionId + " | recorded " + visitor.getLabel()
                + ", " + Output.visitors(visitHistory.size()) + " in the history");
    }

    /**
     * Checks whether a visitor already appears in the visit history.
     *
     * <p>{@code List.contains} uses {@link Visitor#equals(Object)}, which compares the
     * visitor identifier, so the same person is recognised even when a different object
     * describes them.</p>
     *
     * @param visitor the visitor to look for
     * @return true when that visitor has been served at least once
     */
    public synchronized boolean isInVisitHistory(Visitor visitor) {
        boolean found = visitor != null && visitHistory.contains(visitor);
        Output.log("HISTORY | " + attractionId + " | " + (visitor == null ? "no visitor given" : visitor.getLabel())
                + (found ? " is in the history" : " is not in the history"));
        return found;
    }

    /**
     * Displays the visit history in the order visitors were served.
     */
    public synchronized void displayVisitHistory() {
        Output.log("HISTORY | " + attractionId + " | visit history, in service order ("
                + Output.visitors(visitHistory.size()) + "):");
        if (visitHistory.isEmpty()) {
            System.out.println("    (nobody has been served yet)");
            return;
        }
        int position = 1;
        for (Visitor visitor : visitHistory) {
            System.out.println("    " + position + ". " + visitor);
            position++;
        }
    }

    /**
     * Displays the visit history ordered by the visitor's age.
     *
     * <p>The ordering comes from {@link Visitor#compareTo(Visitor)}, so no comparator is
     * needed here: {@code Collections.sort} uses the visitors' natural order. The
     * history itself keeps service order; only the copy is sorted.</p>
     */
    public synchronized void displayVisitHistoryByAge() {
        List<Visitor> ordered = new ArrayList<>(visitHistory);
        Collections.sort(ordered);
        Output.log("HISTORY | " + attractionId + " | visit history, ordered by age (youngest first):");
        if (ordered.isEmpty()) {
            System.out.println("    (nobody has been served yet)");
            return;
        }
        int position = 1;
        for (Visitor visitor : ordered) {
            System.out.println("    " + position + ". age " + visitor.getAge() + " - " + visitor);
            position++;
        }
    }

    /**
     * Displays the visit history ordered by name, then by visitor id for visitors who
     * share a name.
     *
     * <p>This order is independent of age and comes from a {@link Comparator} built on
     * the fly, which is the mechanism used when the natural order is not the one you
     * want.</p>
     */
    public synchronized void displayVisitHistoryByNameThenId() {
        List<Visitor> ordered = new ArrayList<>(visitHistory);
        Comparator<Visitor> byNameThenId =
                Comparator.comparing(Visitor::getName).thenComparing(Visitor::getId);
        ordered.sort(byNameThenId);
        Output.log("HISTORY | " + attractionId
                + " | visit history, ordered by name then by visitor id (age not used):");
        if (ordered.isEmpty()) {
            System.out.println("    (nobody has been served yet)");
            return;
        }
        int position = 1;
        for (Visitor visitor : ordered) {
            System.out.println("    " + position + ". " + visitor.getName()
                    + " [id " + visitor.getId() + "]");
            position++;
        }
    }

    /**
     * Takes up to the requested number of visitors from the front of the line and
     * records them in the history.
     *
     * <p>This is the shared half of running a cycle: both kinds of attraction do exactly
     * this once their own rule says a cycle may run.</p>
     *
     * @param requested the greatest number of visitors to serve
     * @return the number taken and recorded; a partial batch when the line runs short
     */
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

    /**
     * Marks one cycle as completed and remembers how big the batch was.
     *
     * @param servedVisitors the number of visitors the cycle served
     */
    protected synchronized void completeCycle(int servedVisitors) {
        cyclesCompleted++;
        lastCycleServed = servedVisitors;
        Output.log("CYCLE | " + attractionId + " | cycle " + cyclesCompleted + " completed, serving "
                + Output.visitors(servedVisitors));
    }

    /**
     * Restores the number of cycles this attraction had completed when it was saved.
     *
     * <p>Only the backup code calls this, when rebuilding an attraction from a file; a
     * restored park must report the same cycle count as the park that was saved.</p>
     *
     * @param cycles the number of cycles to restore; must not be negative
     * @throws IllegalArgumentException if the count is negative
     */
    public synchronized void restoreCycleCount(int cycles) {
        if (cycles < 0) {
            throw new IllegalArgumentException("A cycle count cannot be negative: " + cycles);
        }
        this.cyclesCompleted = cycles;
    }

    /**
     * Reports who is waiting, as a copy the caller may keep while the park keeps working.
     *
     * @return a new list holding the waiting visitors in arrival order
     */
    public synchronized List<Visitor> getWaitingLineSnapshot() {
        return new ArrayList<>(waitingLine);
    }

    /**
     * Reports who has been served, as a copy the caller may keep.
     *
     * @return a new list holding the served visitors in service order
     */
    public synchronized List<Visitor> getVisitHistorySnapshot() {
        return new ArrayList<>(visitHistory);
    }

    /**
     * Reports all details of this attraction in a readable form.
     *
     * @return the kind, id, name, operator, batch size, queue and history counts
     */
    @Override
    public String toString() {
        String operatorText = operator == null ? "unstaffed" : operator.getLabel();
        return getKind() + " { id " + attractionId + " | " + name + " | operator " + operatorText
                + " | " + visitorsPerCycle + " per cycle | " + getCyclesCompleted() + " cycle(s) run"
                + " | " + Output.visitors(getWaitingCount()) + " waiting"
                + " | " + Output.visitors(getVisitHistorySize()) + " served }";
    }
}
