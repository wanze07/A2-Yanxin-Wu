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

The scripted run needs nobody at the keyboard, which is what makes the output reproducible.
The same classes are also drivable by hand: `FrontDesk` is a typing session where the
visitors, the staff, the rides, the shows and the toilets are entered one answer at a time,
and every class is also shipped as a single self-contained file in standalone\ (see section 7).

`main` is split into eight sections, one heading comment per part of the brief:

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
AssignmentTwo      the eight demonstrations, and the launcher for them
FrontDesk          the typing front desk: the same objects driven by hand
standalone\        the same fifteen classes, one file per class, each complete alone
single-file\       ThemePark.java: all of the above nested in one source file, runnable alone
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

### The automatic save

Nothing has to be remembered while typing: the front desk writes the park to
`park-autosave.txt` after **every** change that was typed in — a new visitor, staff member,
ride, show or toilet, a registration, an operator, a queued visitor, a run of cycles, an
inspection — and once more when the desk closes. The file is created by the first change and
simply overwritten after that, in the same format as `park-data.txt`, so `19` (load) reads
it back, including the operator, the visit history and the cycles already run.

A record is written for everything that was typed in, not only for the objects that are
already in use: a staff member is saved before being assigned to a ride, a visitor before
joining a line, and a ride before choice `6` registers it. The save therefore mirrors the
session rather than only the registered part of the park.

```
  [main] AUTOSAVE | 1 attraction(s) and 1 served visitor(s) written to park-autosave.txt
```

What the file looks like after typing staff `101`, ride `R101` and visitor `2001`:

```
STAFF|101|Alice|30|Ride Operator
VISITOR|2001|Eve|20|Day Pass
ATTRACTION|Ride|R101|RollerCoaster|4|0|
```

Choice `21` switches the automatic save off and on again; the menu shows its state on the
last line, and the welcome text names the file, so a demonstration that should leave no
files behind can turn it off first. A file that cannot be written is reported and the
session continues.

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

The same program is shipped in three shapes, and each one is complete on its own:

| Shape | What it is | When to use it |
|---|---|---|
| `src\*.java` | the marked design, fifteen classes that refer to each other | marking the design |
| `single-file\ThemePark.java` | all fifteen classes nested in one file | one file, nothing else |
| `standalone\<Class>\<Class>.java` | one class per file, every class it needs copied inside | running or demonstrating a single class |

From the project folder:

```
javac --release 17 -encoding UTF-8 -Xlint:all -d bin "src\*.java"
java -cp bin AssignmentTwo
```

`--release 17` matters on this machine: the installed JDK 27 would otherwise emit class
files that the VS Code Java extension's runtime cannot load
(`UnsupportedClassVersionError`, class file 69 versus 71).

### Start it, then choose

Run in a terminal and the program asks what to do before anything happens:

```
java -cp bin AssignmentTwo

  1  Run the eight demonstrations automatically
  2  Open the staff front desk (type visitors, staff, rides)
  3  Run one part of the brief (1-8)
  0  Quit
choice [1]:
```

`2` is the mode a member of staff uses: every visitor, staff member, ride, show and toilet is
typed in, and the session keeps those objects so they can be queued, run, inspected, saved
and loaded. Closing the front desk returns to this menu, so the automatic demonstration and
the typing session can both be shown in the same sitting — type `1`, watch the eight parts,
then type `2` on the menu that comes back.

The menu comes back after every choice, and only `0` ends the program. It is an ordinary
prompt: it waits for the keyboard. If the input has already ended before anything is typed —
the output is piped with no data — it prints the eight demonstrations instead, so an
unattended run still leaves a transcript. The same choice can also be given on the command
line:

```
java -cp bin AssignmentTwo            the menu, or all eight parts when the input has ended
java -cp bin AssignmentTwo all        all eight parts, no menu  (this makes sample-output.txt)
java -cp bin AssignmentTwo 3          just part 3
java -cp bin AssignmentTwo interactive   the staff front desk, no menu
java -cp bin AssignmentTwo menu       the menu even when the output is redirected
java -cp bin FrontDesk                the staff front desk on its own
```

If a window cannot pass your keys to the program — some editor task terminals cannot — the
menu says so after twenty seconds of silence; stop it with `Ctrl+C` and run the command above
in the terminal itself.

### One file, no build folder: `single-file\ThemePark.java`

`single-file\ThemePark.java` is the whole assignment in a single source file. Every class of
the multi-file project is nested inside it, unchanged, so it needs no other file and no class
path. It lives in its own folder so the editor's Java project (which compiles `src`) never
sees a second copy of the same classes:

```
cd single-file
javac ThemePark.java
java ThemePark                 the menu, or all eight parts when nothing can be typed
java ThemePark all             all eight parts, no menu
java ThemePark 3               just part 3
java ThemePark interactive     the staff front desk, no menu
```

It is generated from `src` so the two versions always behave the same: the full run prints
the same 401 lines. Use `src` when the design itself is being marked, and
`single-file\ThemePark.java` when a single file is what has to be run or pasted in.

### Every class file on its own: `standalone\`

The marked design is the set of fifteen classes in `src`, and those classes refer to each
other — that is what inheritance and composition mean. To make each class demonstrable
without the other fourteen, `standalone\` holds one folder per class, and inside each folder
there is exactly one `.java` file that already contains every class it needs:

```
standalone\
├── Ride\Ride.java
├── Show\Show.java
├── Staff\Staff.java
├── Visitor\Visitor.java
├── Toilet\Toilet.java
├── Person\Person.java
├── Inspectable\Inspectable.java
├── Attraction\Attraction.java
├── ParkManager\ParkManager.java
├── ParkStorage\ParkStorage.java
├── AttractionRunner\AttractionRunner.java
├── VisitorCounter\VisitorCounter.java
├── Output\Output.java
├── FrontDesk\FrontDesk.java
└── AssignmentTwo\AssignmentTwo.java
```

Each of those files is a finished program: delete the other fourteen folders, keep only
`Ride\Ride.java`, and it still compiles and still reads typing from the keyboard.

```
cd standalone\Ride
javac --release 17 -encoding UTF-8 Ride.java
java Ride
```

The file works the same way for every class:

- the class being demonstrated is the public class, and its `main` is at the bottom;
- the classes it needs are copied in below it as package-private classes, with their real
  names, fields, methods, inheritance and interfaces, so the design shown is the design in
  `src`;
- one small helper, `Ask`, reads each answer as a whole line so a name may contain a space,
  an empty line accepts the default in the square brackets, and the end of the input simply
  finishes the session instead of throwing;
- `java X` on its own runs a scripted demonstration *and* accepts typed commands where the
  class has a menu, so the same file can be shown passively or driven by hand.

Because two copies of a class cannot share one folder, keep each file in its own folder —
compiling two of them together in the same directory is the only thing this layout asks you
not to do.

`AssignmentTwo` accepts a part number too, which is useful when a single `main` is
configured:

```
java -cp bin AssignmentTwo 5          just part 5
java -cp bin AssignmentTwo            all eight parts, in order
java -cp bin AssignmentTwo interactive   the typing front desk
```

### Drive the park by hand: the front desk

`FrontDesk` (or `AssignmentTwo interactive`) is the interactive session. It keeps the
visitors, the staff, the attractions and the toilets that have been typed in, and lets each
one be used by identifier:

```
java -cp bin FrontDesk
```

Every answer is read as a whole line, so a name may contain a space. Pressing Enter on an
empty line accepts the default in the square brackets, Ctrl+Z then Enter ends the session,
and `0` quits. Everything that changes the park is written to `park-autosave.txt` as it is
typed, so the file appears on its own and `19` can read it back.

| Choice | What it asks for | Example |
|---|---|---|
| 1 | a visitor: id, name, age, ticket | `3001`, `Nina Fox`, `22`, `Annual Pass` |
| 2 | a staff member: id, name, age, role | `101`, `Alice Chen`, `41`, `Ride Operator` |
| 3 | a ride: id, name, seats per cycle | `R101`, `Thunder Loop`, `4` |
| 4 | a show: id, name, seats per cycle | `W201`, `Aqua Circus`, `6` |
| 5 | a toilet: id, name | `T1`, `Toilet near the main gate` |
| 6 | register a typed ride or show with the park | `R101` |
| 7 | assign an operator (creates the staff member if new) | `R101`, `101` |
| 8 | remove the operator | `R101` |
| 9 | put a visitor in a line (creates the visitor if new) | `R101`, `2001`, `Eve Tan`, `27`, `Day Pass` |
| 10 | run cycles on one attraction | `R101`, `2` |
| 11 | begin an inspection of a ride or a toilet | `R101`, `101` |
| 12 | record the result and reopen | `R101`, `Brake pads replaced` |
| 13 | show a waiting line | `R101` |
| 14 | show a visit history in all three orders | `R101` |
| 15 | show every registered attraction | - |
| 16 | show seats served per attraction | - |
| 17 | show the distinct visitors of the park | - |
| 18 | save the park to a file | `park-data.txt` |
| 19 | load a park from a file | `park-data.txt` |
| 20 | list everything typed in so far | - |
| 21 | turn the automatic save off or on | - |

Every rejection is reported and the session continues: an identifier that is not digits, an
age outside 1 to 120, a ride with no operator, a ride whose queue is empty, a ride closed
for inspection, or an attraction that has not been registered yet.

### In an editor

In VS Code, the task **Build all sources** compiles with the same flags. Pressing `F5` uses
**Assignment two (menu: type 1, 2 or 3)**, which opens the choosing menu; the second
configuration, **Assignment two demo (automatic, no menu)**, runs `AssignmentTwo all` for the
transcript instead. The tasks **Run assignment menu (type 1, 2 or 3, then again)** and **Run
front desk (typing)** do the same from the task list. To run one class on its own, open the
file in `standalone\` and use **Run single class on its own (asks for the class)**. In
IntelliJ IDEA, run `AssignmentTwo` directly; the project SDK must be 17 or newer.

A task terminal does not always pass the keyboard to the program it starts, so the menu is
easiest to use from the terminal itself: click the terminal, `cd` to the project folder and
type `java -cp bin AssignmentTwo`. There the menu answers `1`, `2`, `3` and comes back each
time until `0`.

`.vscode\settings.json` declares `src` as the only source folder of the Java project. That is
deliberate: every file in `standalone\` carries its own copies of the classes it needs,
`copy-backup\` holds old copies, and `single-file\` holds the nested version of the same
fifteen classes, so an editor that compiled the whole folder would report each type as
"already defined" a dozen times over. The standalone files and the single file are compiled
and run by `javac` from their own folder, which is how they are meant to be used.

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
| Each class runnable on its own | `standalone\<Class>\<Class>.java`, one complete file per class |
| Values entered by hand instead of hard coded | `FrontDesk`, a typing session with a numbered menu |
| Short Javadoc on each class and method, comments only where the reason is not obvious | the whole `src` folder |
| Code kept short on purpose: no comment on every field, no getter/setter where a field would do | the whole `src` folder |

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
