# Syntax

The exact layout of every Java class. `tools/SyntaxLint.py` checks it; codes are in brackets.

---

## Files

- 4-space indent, 120 columns, LF, UTF-8.
- One top-level class per file, named for the file. A nested type only when nothing outside the class can use it.
- Imports: `java.*` and `javax.*`, a blank line, then the rest alphabetically. No wildcard or unused imports.

## Class shape

Declaration, blank line, class comment, blank line, fields in labelled groups, methods in sections.

```java
public class ExampleManager extends ManagerPackage {

    /*
     * Owns the example palette for the engine lifetime. ExampleLoader fills it at bootstrap and on request.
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

    // Accessible \\

    public ExampleHandle getExampleHandleFromExampleID(short exampleID) {
        return RegistryUtility.getHandle(exampleID2ExampleHandle, exampleID);
    }
}
```

## Comments

- One `/* */` paragraph under the declaration: plain sentences saying what the class is for and owns, as it is now.
  No history, delivery numbers or who asked. A nested type has its own.
- No other comments: no `//` explanations, trailing comments, Javadoc or commented-out code [C01-C04]. Rename or split
  code that needs explaining; anything worth keeping goes in the class paragraph or the pipeline's guide.
- The only `//` lines are group labels (`// Palette`, Title Case, at most six words) and section headers.

## Fields

- Grouped by purpose under `// Label`, one blank line before each label, none inside a group.
- `// Internal` first (engine references resolved in `get()`, its loader or builder), then groups in the order the
  sections first use them; fields in order of first use.
- Standard labels: `Internal`, `Palette`, `File Registry`, `Identity`, `State`, `Settings`, `Values`, `Scratch`,
  `Branches`, `Menus`, `Status`.
- `create()`, a constructor or `constructor(...)` assigns under the same labels in the same order.
- No `static final` in a class (they are settings), except engine plumbing such as a `ThreadLocal` or an enum's
  cached `VALUES`.

## Sections

`// Name \\` at member indentation, blank line before and after, each name once, in this master order [H04, H05]:

1. `Internal`: lifecycle overrides in phase order (`scan`, `create`, `get`, `awake`, `release`, `start`, `update`,
   `fixedUpdate`, `lateUpdate`, `render`, `draw`, `dispose`).
2. `Constructor`: `constructor(...)`, or a Data or Struct's Java constructor.
3. `Management`: package-private fill methods for loaders, builders, branches (`addXHandle`, `registerXName`).
4. `Load`: a loader's `load(File)`, `onComplete()`.
5. `Build`: a builder's `build(...)` and its parsing.
6. `On-Demand`: `request(...)`.
7. Domain sections, one per thing the class deals with, in the order it runs them. Reuse standard names first:
   `Update`, `Render`, `Draw`, `Push`, `Parse`, `Read`, `Write`, `Save`, `Scan`, `Placement`, `Layers`, `Properties`,
   `Rows`, `Palette`, `History`, `Status`, `File Menu`.
8. `Utility`: private helpers the sections share.
9. `Accessible`: the public API, always last.

Use only the sections needed, never reordered. The root classes (`engine/root/*Package`, `*Engine`) follow the
lifecycle one phase to a section instead.

## Methods

- In the order they run: the entry point, then what it calls, in call order. Overloads together.
- Engine verb forms: `getXFromY`, `addXHandle`, `resolveX`, `buildX`, `applyX`.
- Wrapped signatures: one parameter per line, 8 spaces past the method, `) {` on the last. Wrapped expressions continue
  8 spaces in, breaking before the lowest-precedence operator or after a comma.
- One-line getters and setters stay three lines, no blank lines.

## Naming

- Classes carry their inherited suffix (`Engine.md`).
- **Variables are named after their full type**, correctly cased, suffix included: `CalendarHandle calendarHandle`,
  `SubVoxelQuadListStruct subVoxelQuadListStruct`. Two of a type in one scope take a role prefix:
  `activeCalendarHandle`, `millisProfilerSampleStruct`. This covers fields, locals and parameters [N02].
- Primitives and strings are named for what they hold (`calendarID`, `totalDaysInYear`); loop counters `i`, `j`, `k`.
- Maps `key2Value` (`calendarName2CalendarID`); lists the plural of their element (`calendarHandles`).
- ARPG trees: a loaded root is `arpg`, others `<thing>Arpg`.

## Blank lines

1. Never two blank lines in a row [S01]; never one before a closing brace [S02].
2. One blank line after the declaration, around the class comment, between members and field groups [S03], and
   around every section header [H01, H02].
3. A method body of one statement stays tight, however long [S05]; two or more statements, or a body opening with a
   label, starts with a blank line [S04].
4. Consecutive declarations stay together, and so do consecutive plain statements; a blank line splits a run only
   where its purpose changes.
5. A run of local declarations is set apart from plain statements before and after it [S12].
6. `if`, `for`, `while`, `do`, `switch`, `try`, `synchronized` take a blank line before unless first in their block
   [S08] and after unless last [S09]. `else`, `catch`, `finally` never take one [S13].
7. A method's closing `return` is set apart when the method has other statements [S10]. Inside a nested block,
   `return`, `break`, `continue` and `throw` stay tight [S11].
8. Group labels inside a body take a blank line before [S07] and none after [S06].

```java
public short getCalendarIDFromCalendarName(String calendarName) {

    if (!hasCalendar(calendarName))
        ((CalendarLoader) internalLoader).request(calendarName);

    if (!hasCalendar(calendarName))
        throwException("[CalendarManager] Calendar could not be loaded: \"" + calendarName + "\"");

    return (short) calendarName2CalendarID.getInt(calendarName);
}
```

## The lint

`python3 .claude/tools/SyntaxLint.py [--fix] [--summary] [--only S,H] <paths>` from the project root. `--fix` only
inserts or deletes blank lines and renames headers. Other codes: N01 a class not named for its package; K01 a number
other than 0 or 1 in logic (math library exempt); K02 a name, key, path or extension string in logic (exception, log,
`mismatch`, `toString` and `describe` text is exempt); G01, G02 an allocation or lambda directly in a frame method.
The lint cannot follow calls: garbage in a helper called every frame is found by reading (`Performance.md`). A finding
means the code is wrong; change the tool only when this file changes.
