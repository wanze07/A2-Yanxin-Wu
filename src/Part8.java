/**
 * Runs Part 8 of the brief on its own: Running the park concurrently.
 *
 * <p>A thread pool running several attractions at once. This class exists so each part can be demonstrated without the other
 * seven: run it with {@code java -cp bin Part8}, or run the whole assignment with
 * {@code java -cp bin AssignmentTwo}.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class Part8 {

    /**
     * Utility class: this part only needs {@code main}.
     */
    private Part8() {
        // no instances required
    }

    /**
     * Runs this part of the demonstration.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        AssignmentTwo.runPart(8);
        System.out.println();
        System.out.println("End of part 8.");
    }
}