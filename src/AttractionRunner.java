/**
 * Runs one attraction's cycles on a worker thread (Part 8).
 *
 * <p>Each instance is handed to a thread pool as an independent job: the job runs the
 * requested number of cycles and adds every batch it served to the park-wide
 * {@link VisitorCounter}. Because each attraction keeps its own line and history, the
 * jobs do not share those structures — the only shared state is the counter, which is
 * safe to update from many threads at once.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class AttractionRunner implements Runnable {

    /** The attraction whose cycles this job runs. */
    private final Attraction attraction;

    /** How many cycles this job asks the attraction to run. */
    private final int cyclesToRun;

    /** The park-wide tally every finished cycle contributes to. */
    private final VisitorCounter counter;

    /**
     * Builds a job for one attraction.
     *
     * @param attraction the attraction to run
     * @param cyclesToRun how many cycles to run; must not be negative
     * @param counter the park-wide tally to update
     * @throws IllegalArgumentException if an argument is null or the cycle count is negative
     */
    public AttractionRunner(Attraction attraction, int cyclesToRun, VisitorCounter counter) {
        if (attraction == null) {
            throw new IllegalArgumentException("An attraction is required to run.");
        }
        if (counter == null) {
            throw new IllegalArgumentException("A counter is required to record the work.");
        }
        if (cyclesToRun < 0) {
            throw new IllegalArgumentException("A runner needs a cycle count of zero or more.");
        }
        this.attraction = attraction;
        this.cyclesToRun = cyclesToRun;
        this.counter = counter;
    }

    /**
     * Runs the cycles and reports each batch to the park-wide tally.
     *
     * <p>A cycle that the attraction refuses serves nobody, so it contributes zero and
     * the tally stays correct.</p>
     */
    @Override
    public void run() {
        String worker = Thread.currentThread().getName();
        Output.log("WORKER | " + worker + " starts " + cyclesToRun + " cycle(s) for "
                + attraction.getAttractionId());
        int servedByThisWorker = 0;
        for (int cycle = 1; cycle <= cyclesToRun; cycle++) {
            int served = attraction.runCycle();
            counter.addVisitorsServed(served);
            servedByThisWorker += served;
        }
        Output.log("WORKER | " + worker + " finished " + attraction.getAttractionId()
                + " after serving " + Output.visitors(servedByThisWorker));
    }
}
