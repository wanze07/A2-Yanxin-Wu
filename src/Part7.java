/**
 * Runs Part 7 of the brief on its own: Backing up and restoring the park.
 *
 * <p>Saving, restoring, a missing file and a corrupted file. This class exists so each part can be demonstrated without the other
 * seven: run it with {@code java -cp bin Part7}, or run the whole assignment with
 * {@code java -cp bin AssignmentTwo}.</p>
 *
 * @author Yanxin Wu
 * @version 1.0
 */
public class Part7 {

    /**
     * Utility class: this part only needs {@code main}.
     */
    private Part7() {
        // no instances required
    }

    /**
     * Runs this part of the demonstration.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        AssignmentTwo.runPart(7);
        System.out.println();
        System.out.println("End of part 7.");
    }
}