# Cleanup Tracker

The owner's full cleanup of the engine, pipeline by pipeline, to The Owner's Rules in `.claude/CLAUDE.md`. This file is
the pick-up point for every cleanup conversation: read it first, do the next batch, update it, and ship it in that
batch's delivery. `.claude/CLAUDE.md` (Cleanup) says what each batch delivers.

---

## Starting a conversation

The owner opens each new conversation with:

> Read `.claude/docs/Cleanup.md` and do the next cleanup batch.

Then:

1. Check the version as `.claude/CLAUDE.md` (Version) says, and bring the working tree up to `main`.
2. Take the first batch below that is not marked done. Read its pipelines' existing `.claude/docs/` files.
3. Run `python3 .claude/tools/SyntaxLint.py --fix <the batch's folders>`, then work through every finding left and
   every rule the tool cannot check (Struct use, data flow, garbage in helpers, baking, UBOs, streaming, backwards
   compatibility, units, assets to update). Compile (`.claude/docs/Build.md`, Direct Compile); keep other testing to
   what the change needs.
4. Write the pipeline's `.claude/docs/<Name>Pipeline.md` (and `<Name>.md` where it has design rules) and the owner's
   `docs/<Name>Pipeline.docx`.
5. Mark the batch done below with its delivery number, record anything found that belongs to a later batch under Open
   findings, and deliver.
6. If the conversation still has room after delivering, start the next batch in the same conversation and deliver it
   separately. Fewer conversations is the owner's preference.

## Batches

One batch is one conversation, in this order. Earlier batches set things later ones build on (the engine core first,
then rendering and geometry, then the content pipelines, then the editor, then runtime code). Line counts are Java,
from delivery 217.

| # | Batch | Folders (under `core/src/java/` unless noted) | Lines | Status |
|---|---|---|---|---|
| 1 | Engine core | `engine/` (all), `application/kernel/` (all), `application/bootstrap/settingspipeline`, `launcher/`, `lwjgl3/src/java/`, `core/src/c/` | 32k | Done (218) |
| 2 | Rendering | `shaderpipeline`, `renderpipeline`, `lightingpipeline`, `imagepipeline`, and every shader under `assets/shaders/` (15k lines of GLSL) | 21k | Not started |
| 3 | Geometry | `geometrypipeline`, `animationpipeline`, and the meshers moved in from other pipelines (Open findings, Mesh) | 19k | Not started |
| 4 | World: streaming and blocks | `worldpipeline`: `world*`, `grid*`, `gridslot`, `chunk`, `subchunk`, `macrochunk`, `megachunk`, `*streammanager`, `block*`, `covering*`, `worldtickmanager`, `worldspawn`, `worldrendermanager`, `liquidmanager`; `oceanpipeline`; the `worldpipeline/util` files they use | 24k | Not started |
| 5 | World: generation | `worldpipeline`: `worldgenerationmanager`, `biome*`, `cavebiome*`, `river*`, `tree*`; `mappipeline`; their `util` files | 28k | Not started |
| 6 | World: settlements and constructs | `worldpipeline`: `architecture*`, `construct*`, `constructdraft*`, `layout*`, `road*`, `settlement*`, `worlditem*`, `awaylife*`; `furnishingpipeline`, `lootpipeline`; the `util` files left | 26k | Not started |
| 7 | Entities | `entitypipeline` | 30k | Not started |
| 8 | Gameplay | `physicspipeline`, `combatpipeline`, `progressionpipeline`, `craftingpipeline`, `itempipeline`, `contentpipeline`, `brushpipeline`, `calendarpipeline`, `weatherpipeline` | 31k | Not started |
| 9 | Vehicles | `vehiclepipeline`, `shipwrightpipeline` | 25k | Not started |
| 10 | Sound, dialogue, saves, menus | `soundpipeline`, `musicpipeline`, `dialoguepipeline`, `savepipeline`, `menupipeline` | 32k | Not started |
| 11 | Editor core | `editor/bootstrap/`: `tab`, `tool`, `shortcut`, `filemenu`, `layers`, `properties`, `info`, `command`, `stamp`, `transition`, `notelibrary`, `soundlibrary`, `sceneassets`, `materials`, `imageeditor`, `treeviewer`, `treeimpostor` pipelines | 25k | Not started |
| 12 | Editor tools | `editor/bootstrap/`: `worldeditor`, `settlementplanner`, `layoutplanner`, `constructeditor`, `architecturebuilder`, `biomeplanner`, `cameraplanner`, `stylebuilder`, `shipviewer`, `itemeditor`, `dialoguetrainer`, `animationeditor`, `animationtreeeditor` pipelines | 19k | Not started |
| 13 | Character editor | `editor/bootstrap/charactereditorpipeline` | 34k | Not started |
| 14 | Recorder | `editor/bootstrap/recorderpipeline` | 19k | Not started |
| 15 | Game runtime | `application/runtime/` (all), `application/trainer/`, `application/benchmark/` | 23k | Not started |
| 16 | Editor runtime A | `editor/runtime/` top level (`EditorSetting`, the window contexts), `menueventsmanager`, `dev`, `charactereditor`, `characterview` | 28k | Not started |
| 17 | Editor runtime B | every other folder under `editor/runtime/` | 22k | Not started |

Runtime batches (15 to 17) cut runtime code down to creating, wiring and forwarding: any feature found there moves
into its pipeline.

## Decisions every batch follows

- **`// Base \\` is now `// Internal \\`**, and `// Constructors \\` is `// Constructor \\`. `SyntaxLint --fix`
  renames them.
- **Settings are reorganized as each batch reaches them.** Batch 1 laid out `EngineSetting` as one `// Pipeline \\`
  header to a pipeline, in engine order, with short labels. Each batch then sorts its pipeline's constants under its
  header in class order and moves every literal from its code into them. The explanations the old long labels carried
  wait in `.claude/docs/SettingNotes.md` under their pipeline's header: move each into the pipeline's code guide and
  delete it there. `EditorSetting` gets the same layout in batch 11.
- **Structs are reviewed in every batch.** There are 394 Structs against 97 Data classes. Each one that holds data a
  manager owns or hands out becomes Data, a Handle or an Instance. Only those the chain truly cannot hold stay Structs.
- **Comments.** About 12,000 explanatory `//` lines in 1,300 files go. What they say that is worth keeping goes into
  the class paragraph or the pipeline's code guide.
- **Format-defining values are settings too (owner's decision).** Bit shifts and masks of a packed format, colour
  formulas, escape strings, hash seeds and rectangle indices all go into the Setting file. Only the math library
  (`engine/util/mathematics/`) keeps its own defining numbers as named `private static final` values.
- **Names are the role plus the full type (owner's decision).** Two of a type in one scope are
  `millisProfilerSampleStruct` and `nanosProfilerSampleStruct`, never `millisSample`.
- **Names kept (owner's decision).** The math value types keep their mathematical names, and the shader uniforms keep
  `<GlslType>Uniform` as a named Struct family (`.claude/docs/Engine.md`). Third-party code is brought to the rules
  with its licence notice kept (`StartupUtility`).
- **Lint.** S13 forbids a blank line before `else`, `catch` and `finally`. A string is a message (exempt from K02)
  inside an exception, log or `mismatch(...)` call, across every line of that call, and anywhere in a `toString` or
  `describe` method.
- **Assets change with the code.** A batch that changes a format, key or unit updates every asset it affects in the
  same delivery (`.claude/docs/ARPG.md`, Producing or changing an asset).

## Open findings

Found at delivery 217, before any batch, and updated by each batch since. Each goes to the batch named.

- **Streaming (batch 3, then each batch).** Only textures stream (`TextureStreamBranch`). Batch 3 lifts that pattern
  (users registering with where they are, budgeted loads and evictions on the thread pipeline) into a shared path the
  meshes use first, so every asset kind large enough to matter (meshes, sounds, animations, impostors) streams through
  it as its batch reaches it. Batch 1 left it, as nothing in the engine core streams.
- **Backwards compatibility (batch 3).** The ARPG tool's `compact` command rewrites meshes from the old quad-object
  layout; once batch 3 has checked no mesh still needs it, delete the command and its constants, and update
  `.claude/docs/ARPG.md`.
- **Mesh (batch 3).** Mesh is built outside the geometry pipeline by `PaintedMeshBranch` (items),
  `VehicleGeometryBranch` (vehicles), `MacroMeshBranch` (distant terrain), and `TreeMeshBranch` and `TreeMeshUtility`
  (trees); check `liquidmanager` and `oceanpipeline` too. Each moves into the geometry pipeline as a branch.
- **Units (batch 4).** `LIQUID_FALL_FEET_INITIAL` is in feet; convert it to SI and rename it.
- **Variables not named for their type:** 5,778 at delivery 217 (`EntityInstance player`, `WindowInstance window`,
  `RiggedMeshStruct mesh`, ...). Each batch renames its own.
- **Constants in logic:** 5,624 numbers and 3,418 name, key or path strings at delivery 217. Each batch moves its own.

## Lint baseline

`SyntaxLint.py` over `core/src/java` and `lwjgl3/src/java` at delivery 217 found 34,101 findings. `--fix` clears the
blank-line and header ones (about 6,900) without changing any code. What is left, by code: C03 11,971 explanatory
comments; N02 5,778 names; K01 5,624 numbers; K02 3,418 strings; H05 247 sections out of order; C04 101 trailing
comments; C01 and C02 36 extra block comments; H04 8 duplicated sections; G01 and G02 6 hot-path allocations. The
heaviest areas: `worldpipeline` 4,176, `charactereditorpipeline` 2,398, `engine/util` 2,285, `entitypipeline` 1,916,
`recorderpipeline` 1,434, `shipwrightpipeline` 1,336.

## Done

| Delivery | Batch | Notes |
|---|---|---|
| 218 | Rules and engine core | `CLAUDE.md` lists every owner rule. `Syntax.md` replaces `Style.md` with the measured blank-line rules and the master section order. `Engine.md` is engine rules only, its save and world design moved to `Save.md` and `World.md` and its editor viewport rules to `Editor.md`. `Performance.md` holds the owner's standard. `SyntaxLint.py` checks and fixes the syntax rules. This tracker. Batch 1: its folders at zero lint findings. `BranchPackage` extends `SystemPackage`. `StartupHelper` became `StartupUtility` (the dead Windows block dropped). The old-folder relocation at launch is gone. Every literal in the batch moved to `EngineSetting`, which now has one header to a pipeline. Explanatory comments removed, names brought to their types, sections in the master order. `SyntaxLint` gained S13 and the message rules. Guides: `.claude/docs/EngineCore.md`, `docs/EngineCore.docx`. |
