# PROG2004 Assessment 2 — Theme Park Attraction and Visitor Management

A Java backbone for a theme park: the people, the attractions, the waiting lines, the
visit history, the park-wide management, the backup file, and the concurrent running of
several attractions at once.

Student: Yanxin Wu · Student ID: 25259450 · MySCU username: ywu81
Project: `A2-Yanxin Wu` · Submission archive: `A2-Yanxin-Wu.zip`

---

## 1. What the program does

The program has no menus and no user interface. `AssignmentTwo.main` is the scripted
simulation: it creates the objects, exercises their behaviour, and prints what happened.
Every method that changes something prints a log line, so the console output alone shows
the state of the whole park.

`main` is split into eight sections with banner comments, one per part of the brief:

| Section | What it demonstrates |
|---|---|
| Part 1 | Staff and Visitor objects, validation, identity, ordering by age |
| Part 2 | Ride, Show and Toilet; operator assignment and removal; inspections |
| Part 3 | The waiting line: join, look at the line, serve the visitor at the front |
| Part 4 | The visit history: record, search, count, display in two orders |
| Part 5 | Running cycles, including every refusal case and the empty-house show |
| Part 6 | The park as a collection: lookup by id, seats per attraction, distinct visitors |
| Part 7 | Saving to a file, restoring into a fresh park, missing and corrupted files |
| Part 8 | Several attractions running at once on a thread pool, one shared total |

---

## 2. Class design

```
Person (abstract)
├── Staff          role + inspection methods that accept any Inspectable
└── Visitor        ticket type, Comparable by age, equals/hashCode by id

Attraction (abstract)
├── Ride           implements Inspectable (rides need inspection)
└── Show           not Inspectable (a stage needs no technical inspection)

Inspectable (interface)
├── Ride
└── Toilet         a facility, not an attraction, no shared ancestor with Ride

ParkManager        the whole park: HashMap of attractions, HashSet of visitors
ParkStorage        save to / load from one text file
AttractionRunner   one attraction's cycles as a job for a thread pool
VisitorCounter     thread-safe park-wide total of visitors served
Output             log line formatting and section banners
AssignmentTwo      the eight demonstrations
```

### Why the classes are shaped this way

- **`Person` holds the shared identity.** Both people kinds need an id, a name and an
   age, so those fields, their validation and their description live in one place. The
   fields are `private final` and set only through the constructor, so an object can never
   exist in an invalid state; every attribute has a getter and none has a setter.
- **`Attraction` holds the shared machinery.** Identifier, name, waiting line, history,
   operator, batch size and cycle count are written once and inherited. The class is
   abstract, so a "generic attraction" that is neither a ride nor a show cannot be built.
- **`runCycle()` is abstract.** The shared half of a cycle (take visitors from the front of
   the line, move them into the history, count the cycle) lives in `Attraction`, while the
   rule for whether a cycle may run at all lives in the subclass. That is the one thing the
   two kinds genuinely disagree about.
- **`Inspectable` is an interface, not a superclass.** A ride and a toilet have no other
   reason to be related, so a shared contract is the only correct mechanism. A staff member
   writes `performInspection(somethingThatCanBeInspected)` once and it works on both, and
   on a car park or first-aid station added later.
- **Two constructors where a default is obvious.** `Visitor(id, name, age)` takes the
   standard day pass and `Staff(id, name, age)` takes the standard operator role, while the
   longer constructors accept an explicit value.
- **`equals`/`hashCode` compare the identifier.** A visitor restored from a file is a
   different object but the same person, so identity is the id, not the reference. This is
   what lets `List.contains` recognise a repeat visitor and what lets `HashSet` count a
   person once.

`toString()` is overridden on every class that a reader needs to inspect, so
`System.out.println(visitorA)` prints the whole object rather than a hash code.

---

## 3. Collections and why each one is there

| Collection | Where | Why it is the right fit |
|---|---|---|
| `ArrayDeque<Visitor>` used as a queue | `Attraction.waitingLine` | First in, first out with no fixed cap. Additions and removals happen at the two ends, which is exactly what a queue does and what an `ArrayList` cannot do cheaply. |
| `ArrayList<Visitor>` | `Attraction.visitHistory` | Ordered, grows without a fixed size, and the same visitor may legitimately appear more than once — a list allows duplicates, a set would not. |
| `HashMap<String, Attraction>` | `ParkManager.attractionsById` | Associates an identifier with its attraction so a lookup by id is one step, not a scan of every attraction. |
| `ArrayList<Attraction>` | `ParkManager.registrationOrder` | Keeps a stable, readable order for reports; order matters and uniqueness is already enforced by the map. |
| `HashSet<Visitor>` | `ParkManager.collectDistinctVisitors()` | Unites the histories without duplicates, which is exactly "distinct visitors admitted". Uniqueness comes from `Visitor.equals`/`hashCode`. |
| `Map<String, Staff>` / `Map<String, Visitor>` | `ParkStorage` | While restoring, references point at ids, so ids must be resolvable by key in one step. |
| `List<Future<?>>` | `AssignmentTwo` Part 8 | Holds one handle per submitted job so the main thread can confirm each finished. |

Order, uniqueness and key lookup, summarised: `ArrayDeque` and `ArrayList` preserve order,
`HashSet` enforces uniqueness, `HashMap` gives lookup by key. Each of the four is used for
the job it does best, and no collection is used for a job another one does better.

Sorting the history two ways uses two different mechanisms on purpose:
`Collections.sort` uses the visitors' natural order (`Comparable` on age, with name as a
tie-break), while `Comparator.comparing(Visitor::getName).thenComparing(Visitor::getId)`
provides a second order built on two different attributes and independent of age.

---

## 4. How cycles behave

| Situation | Ride | Show |
|---|---|---|
| No operator | refuses, says why | refuses, says why |
| Closed for inspection | refuses, says why | not inspectable, so never closed |
| Queue empty | refuses: a ride only runs for a queue | runs anyway; an empty house still counts as a cycle |
| Queue has visitors | serves up to its batch size | serves up to its batch size |

`runCycle()` returns the number of visitors served, which is zero for a refusal. Returning
the count rather than only printing it lets Part 8 add each finished batch to the shared
total without the counter needing to know anything about attractions.

---

## 5. Backup file

One file, `park-data.txt`, one record per line, values separated by `|`:

```
STAFF|101|Dr Alice Smith|41|Ride Operator
VISITOR|1001|Alice Chen|24|Annual Pass
ATTRACTION|Ride|R301|Ferris Wheel|3|1|105
QUEUE|R301|2001
HISTORY|R301|2003
```

Records are written in dependency order — people, then attractions, then the queue and
history references — so an identifier can always be resolved when it is used.

Three rules are enforced:

1. **Everything is closed.** Reads and writes happen inside `try-with-resources`, so the
   reader or writer is closed whether the work succeeds or throws.
2. **A missing or unreadable file does not crash the program.** `ParkStorage.load` reports
   the problem and returns `null`; the demonstration prints that nothing was restored and
   carries on.
3. **A malformed line costs only that line.** Each line is parsed inside its own
   `try/catch`, and a rejected line is reported with its line number and skipped. The test
   file used in Part 7 mixes valid records with a short `QUEUE` record, a non-numeric age,
   an unknown record type and a duplicate `HISTORY` entry; the park still restores, minus
   the three bad lines.

Inspection state is deliberately not saved: it describes an inspection happening right
now, not durable park data. Everything the brief names — attractions, their operators, the
visitors waiting in each line, and the visitors in each history — is saved and compared
after the restore.

---

## 6. Concurrency

Part 8 hands one `AttractionRunner` per attraction to a pool of worker threads, then waits
for all of them with `ExecutorService.awaitTermination`, and finally collects each
`Future` so any worker failure would surface.

The park-wide total is a `VisitorCounter` built on `AtomicInteger`. A plain `int` would
lose increments: two threads can read the same value, each add its own batch, and the
second write wipes out the first. `AtomicInteger.addAndGet` performs the read, the add and
the write as one atomic step, so the total is correct whatever the interleaving. The
demonstration proves it by printing the shared total next to the number of visitors
actually recorded in the three histories and checking that the two agree.

---

## 7. How to run

From the project folder:

```
javac --release 17 -encoding UTF-8 -Xlint:all -d bin "src\*.java"
java -cp bin AssignmentTwo
```

`--release 17` matters on this machine: the installed JDK 27 would otherwise emit class
files that the VS Code Java extension's runtime cannot load
(`UnsupportedClassVersionError`, class file 69 versus 71).

In VS Code, the task **Build all sources** compiles with the same flags, and
**Run assignment demo (automatic)** builds first and then runs `AssignmentTwo` in a
dedicated terminal. In IntelliJ IDEA, run `AssignmentTwo` directly; the project SDK must be
17 or newer.

`sample-output.txt` is the complete console output of the run, captured from the code in
this repository.

---

## 8. Marking checklist

| Requirement | Where it is satisfied |
|---|---|
| Staff and Visitor classes, numeric ids, names, ages, role-specific data | `Person`, `Staff`, `Visitor` |
| Visitors orderable by age | `Visitor.compareTo`, used in `Collections.sort` |
| Shared attraction core, abstract so no generic attraction exists | `Attraction` |
| Ride and Show differ only in the rule for running | `Ride.runCycle`, `Show.runCycle` |
| Operator assigned and removed | `Attraction.assignOperator`, `removeOperator` |
| Ride and Toilet honour one inspection contract | `Inspectable`, `Staff.performInspection` |
| Closed while inspected, reopened afterwards | `Ride`, `Toilet`, `Staff.startInspection` / `completeInspection` |
| Waiting line keeps arrival order, no cap | `ArrayDeque` in `Attraction` |
| Visit history allows repeats, searchable, two orders | `ArrayList` in `Attraction`, `Comparable` and `Comparator` |
| Cycle refusals reported with reasons | `Ride.runCycle`, `Show.runCycle` |
| Lookup by identifier in one step | `HashMap` in `ParkManager` |
| Seats per attraction and distinct visitors park-wide | `ParkManager.getSeatCountFor`, `collectDistinctVisitors` |
| Save and restore with graceful failures | `ParkStorage` |
| Concurrent cycles with a correct shared total | `AttractionRunner`, `ExecutorService`, `VisitorCounter` |
| Javadoc on every class and method, plus inline comments | the whole `src` folder |

---

## 9. GenAI declaration

The brief allows GenAI for research, learning and debugging, but **not** for writing the
solution code, the comments, or the video. Whichever statement applies must appear in the
submission comments:

> I acknowledge that I have used Generative AI tools to complete this assessment in
> accordance with the conditions outlined in the Assessment Brief. I used **[tool name]**
> to **[generate ideas / check my understanding / debug ...]**.

or

> I acknowledge that I have not knowingly used GenAI to complete this assessment.

Be able to explain every line of this project: the brief warns that an interview may be
requested, and being unable to explain your own code is treated as academic misconduct.
