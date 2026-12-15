# Syntax

The exact layout every Java class follows: file layout, the class comment, field groups, section headers and their
master order, method order, naming, and the blank-line rules. The blank-line rules were measured from the codebase
at delivery 217 and keep what most of it already did. `.claude/tools/SyntaxLint.py` checks all of it. Read this file
before writing or changing any Java code. `.claude/CLAUDE.md` still applies in full.

---

## Files

- 4-space indentation, 120-column limit, LF line endings, UTF-8 (see `.editorconfig` and `.clang-format`).
- One top-level class per file, named for the file. A type nested inside a class is the exception, used only when
  nothing outside the class can use it (`SystemPackage.SystemStruct`).
- Imports: `java.*` and `javax.*` first, a blank line, then every other import in alphabetical order. No wildcard
  imports and no unused imports.

## Class shape

Every class reads top to bottom in this order:

1. The class declaration, then one blank line.
2. The class comment, then one blank line.
3. The fields, in labelled groups.
4. The methods, in sections, in the master order below.

```java
public class ExampleManager extends ManagerPackage {

    /*
     * Owns the example palette for the engine lifetime. ExampleLoader fills it at bootstrap and on request, and
     * other systems read examples by ID through the accessors.
     */

    // Internal
    private OtherManager otherManager;

    // Palette
    private Object2IntOpenHashMap<String> exampleName2ExampleID;
    private ObjectArrayList<ExampleHandle> exampleID2ExampleHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.exampleName2ExampleID = RegistryUtility.createNameIndex();
        this.exampleID2ExampleHandle = RegistryUtility.createPalette();
        create(ExampleLoader.class);
    }

    @Override
    protected void get() {
        this.otherManager = get(OtherManager.class);
    }

    // Management \\

    void addExampleHandle(ExampleHandle exampleHandle) {
        RegistryUtility.registerHandle(
                exampleName2ExampleID, exampleID2ExampleHandle,
                exampleHandle.getExampleName(), exampleHandle,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    // Accessible \\

    public ExampleHandle getExampleHandleFromExampleID(short exampleID) {
        return RegistryUtility.getHandle(exampleID2ExampleHandle, exampleID);
    }
}
```

## Comments

- **One class comment, one paragraph.** A `/* */` block directly under the class declaration, with a blank line
  before and after it. It holds a single paragraph of plain, punctuated sentences that says what the class is for and
  what it owns. It describes the class as it is. It never records history ("now", "no longer", "was moved"), delivery
  numbers, or who asked for what. Because it describes purpose, it rarely changes.
- **No other notes.** No `//` explanations in methods or between members. No trailing comments, no Javadoc, no
  commented-out code, no second block comment. When code needs explaining, rename it or split it until it doesn't;
  anything still worth saying goes into the class paragraph or the pipeline's `.claude/docs/<Name>Pipeline.md`.
- **The only `//` lines are labels and headers:** a field or statement group label (`// Palette`) and a section header
  (`// Internal \\`). A label is a short Title Case name of at most six words, never a sentence.
- A nested type has its own one-paragraph class comment, the same way.

## Fields

- **Grouped by purpose**, each group under a `// Label` line. One blank line before each label (none after it), and no
  blank line inside a group.
- **Group order:** `// Internal` first: the engine references the class resolves in `get()` (managers, systems,
  its loader or builder). Then the other groups in the order the class's sections first use them.
- **Within a group,** fields are in the order the class first uses them.
- **Standard labels**, reused wherever they fit: `Internal`, `Palette` (a registry's name index and handle palette),
  `File Registry` (a loader's scanned files), `Identity`, `State`, `Settings` (a user setting cached locally),
  `Values`, `Scratch` (reused buffers, one per thread when work is async), `Branches`, `Menus`, `Status`.
- **`create()`, a constructor and `constructor(...)` assign fields under the same labels, in the same order** as the
  field groups (see `CalendarData`).
- **No constants in a class.** A `static final` value lives in a Setting file (see `.claude/docs/Engine.md`,
  Constants). The only exception is engine plumbing, such as `SystemPackage`'s `ThreadLocal`.

## Sections

A section header is `// Name \\` at member indentation, with one blank line before and after it. Each name appears
once in a class. Sections follow one **master order**, the same in every class:

| # | Section | Holds |
|---|---|---|
| 1 | `Internal` | The engine lifecycle overrides, in phase order: `scan`, `create`, `get`, `awake`, `release`, `start`, `update`, `fixedUpdate`, `lateUpdate`, `render`, `draw`, `dispose`. Internal is the engine's name for itself. This section was called `Base`, and `SyntaxLint --fix` renames it. |
| 2 | `Constructor` | `constructor(...)` for handles, instances and systems that take setup; the Java constructor of a Data or Struct. This section was sometimes `Constructors`. |
| 3 | `Management` | The package-private methods a loader, builder or branch uses to fill this owner: `addXHandle`, `registerXName`, `removeX`. |
| 4 | `Load` | A loader's `load(File)` and `onComplete()`. |
| 5 | `Build` | A builder's `build(...)` and the parsing it does. |
| 6 | `On-Demand` | `request(...)`: loading one entry when it is first asked for. |
| 7 | Domain sections | The class's own work, one section per thing it deals with, named for that pipeline, class or feature (`Chunk \\`, `Mesh \\`, `Season \\`, `Selection \\`, `Stroke \\`), in the order the class runs them. Reuse names already standard across classes (`Update`, `Render`, `Draw`, `Push`, `Parse`, `Read`, `Write`, `Save`, `Scan`, `Placement`, `Layers`, `Properties`, `Rows`, `Palette`, `History`, `Status`, `File Menu`) before making one up. |
| 8 | `Utility` | Private helpers that the sections above share. |
| 9 | `Accessible` | The public API other systems call: getters, setters and queries. Always last. |

- A class uses only the sections it needs, but never reorders them.
- The root classes (`engine/root/*Package` and `*Engine`) are the engine itself. Their sections follow the lifecycle
  one phase to a section (`Create`, `Get`, `Awake`, ...) and are exempt from the master order.

## Methods

- **In the order they run.** Lifecycle methods go in phase order. Inside a section, the entry point comes first,
  followed by the methods it calls, in the order it calls them. Overloads stay together.
- **Named for what they do**, in the engine's verb forms: `getXFromY`, `addXHandle`, `resolveX`, `buildX`, `applyX`.
- **Wrapped signatures** put one parameter per line, indented 8 spaces past the method, with `) {` closing the last
  parameter's line (see `CalendarData`). Wrapped expressions continue 8 spaces in.
- **One-line getters and setters stay on three lines** (signature, statement, brace), with no blank lines.

## Naming

- **Classes** carry the suffix of what they inherit (see `.claude/docs/Engine.md`, Class roles).
- **Variables are named after their type**, correctly cased: `CalendarHandle calendarHandle`,
  `ChunkInstance chunkInstance`. When a scope holds more than one of a type, a prefix names each one's role:
  `CalendarHandle activeCalendarHandle`, `EntityInstance playerEntityInstance`. ARPG trees follow
  `.claude/docs/ARPG.md` (`arpg`, `blockArpg`).
- **Primitives and strings are named for what they hold**: `calendarID`, `calendarName`, `totalDaysInYear`. Loop
  counters are `i`, `j`, `k`.
- **Maps are `key2Value`**: `calendarName2CalendarID`, `calendarID2CalendarHandle`. Lists are the plural of their
  element: `calendarHandles`.
- **Packages and folders are lowercase; files are PascalCase.**

## Blank lines

Every rule is exact. `SyntaxLint.py` checks each one under the code in brackets, and `--fix` applies them.

1. **Never two blank lines in a row** [S01], and **never a blank line directly before a closing brace** [S02].
2. **One blank line** after the class declaration, around the class comment, between members, between field groups
   [S03], and before and after every section header [H01, H02].
3. **Opening a method body.** A body of one statement stays tight, however long that statement is: a wrapped call, a
   braceless `if`, or a single `for` or `try` block [S05]. A body of two or more statements, or one that opens with
   a group label, starts with one blank line after `{` [S04].
4. **Runs stay together.** Consecutive declarations stay together, and so do consecutive plain statements (calls,
   assignments, increments). A blank line may split a run only where its purpose changes.
5. **Declarations are set apart.** A run of local declarations takes a blank line between it and the plain
   statements before or after it [S12].
6. **Control blocks are set apart.** `if`, `for`, `while`, `do`, `switch`, `try` and `synchronized`, braced or not,
   take a blank line before them unless they come first in their block [S08], and a blank line after them unless they
   come last [S09]. Two control blocks in a row are separated by a blank line. `else`, `catch` and `finally` continue
   their block and never take one [S13].
7. **Returns.** A method's closing `return` is set apart by a blank line when the method has other statements [S10].
   Inside a nested block (the body of an `if`, a loop or a case), `return`, `break`, `continue` and `throw` stay tight
   to the statement before them [S11].
8. **Group labels inside a body** (`// Palette` in `create()`, a constructor or `constructor(...)`) take a blank line
   before [S07] and none after [S06].

```java
public short getCalendarIDFromCalendarName(String calendarName) {

    if (!hasCalendar(calendarName))
        ((CalendarLoader) internalLoader).request(calendarName);

    if (!hasCalendar(calendarName))
        throwException("[CalendarManager] Calendar could not be loaded: \"" + calendarName + "\"");

    return (short) calendarName2CalendarID.getInt(calendarName);
}

void internalUpdate() {

    if (!this.verifyContext(SystemContext.UPDATE))
        return;

    long profileStart = beginProfile();

    this.update();
    endProfile(ProfilerPhase.UPDATE, profileStart);
}
```

## The lint tool

`python3 .claude/tools/SyntaxLint.py [--fix] [--summary] [--only S,H] <file-or-dir>...` from the project root.
`--fix` applies every blank-line and section-header rule and lists what remains. It only inserts or deletes blank
lines and renames headers, so it can never change what the code does. Run it first on a pipeline being cleaned, then
work through the rest by hand:

| Code | Rule |
|---|---|
| S01–S13, H01–H03 | Blank lines and section headers above (fixed by `--fix`) |
| H04 | A section name used twice in one class |
| H05 | A section out of the master order |
| C01–C04 | A Javadoc, a second block comment, an explanatory `//` line, a trailing comment |
| N01 | A class not named for the engine package it extends |
| N02 | A variable not named for its type |
| K01 | A number other than 0 or 1 in logic: it belongs in a Setting file (the math library is exempt) |
| K02 | A name, key, path or extension string in logic (no spaces, so not a message): it belongs in a Setting file |
| G01, G02 | An allocation or a lambda directly in `update`, `fixedUpdate`, `lateUpdate`, `render` or `draw` |

The tool can't follow calls: garbage made in a helper called every frame is found by reading the code, with
`.claude/docs/Performance.md` as the rule. A finding means a broken rule, so fix the code, never the tool, unless the
rule in this file changed.
