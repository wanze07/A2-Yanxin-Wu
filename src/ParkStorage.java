import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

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
}
