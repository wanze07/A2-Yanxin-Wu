/** Runs one attraction's cycles on a worker thread (Part 8).
 * @author Yanxin Wu
 * @version 1.0
 */
public class AttractionRunner implements Runnable {

    private final Attraction attraction;
    private final int cyclesToRun;
    private final VisitorCounter counter;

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
