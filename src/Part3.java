/**
 * Runs Part 3 of the brief on its own: The waiting line.
 *
 * <p>Arrival order, join, look and serve the visitor at the front. This class exists so each part can be demonstrated without the other
 * seven: run it with {@code java -cp bin Part3}, or run the whole assignment with
 * {@code java -cp bin AssignmentTwo}.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class Part3 {

    /**
     * Utility class: this part only needs {@code main}.
     */
    private Part3() {
        // no instances required
    }

    /**
     * Runs this part of the demonstration.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        AssignmentTwo.runPart(3);
        System.out.println();
        System.out.println("End of part 3.");
    }
}