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
3. Run `python3 .claude/tools/SyntaxLint.py --fix <the batch's folders>`, then
   `python3 .claude/tools/DeadCode.py --wide <the batch's folders>` and remove everything it lists that is dead (the
   wide list holds methods called through a type the file never names: remove, compile, put back what the compiler
   reports; repeat until nothing new is listed, since each removal can leave more dead). Then work through every
   finding left and every rule the tool cannot check (Struct use, data flow, garbage in helpers, baking, UBOs, streaming, backwards
   compatibility, units, assets to update). Then the performance pass on the batch's folders (Decisions,
   Performance). Compile (`.claude/docs/Build.md`, Direct Compile); keep other testing to what the change needs.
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
| 2 | Rendering | `shaderpipeline`, `renderpipeline`, `lightingpipeline`, `imagepipeline` | 21k | Done (219) |
| 2b | Shaders | every shader under `assets/shaders/` (233 files, 14.8k lines of GLSL at delivery 218) | 15k | Done (219) |
| 3 | Geometry | `geometrypipeline`, `animationpipeline`, and the meshers moved in from other pipelines (Open findings, Mesh) | 19k | Done (220) |
| 4 | World: streaming and blocks | `worldpipeline`: `world*`, `grid*`, `gridslot`, `chunk`, `subchunk`, `macrochunk`, `megachunk`, `*streammanager`, `block*`, `covering*`, `worldtickmanager`, `worldspawn`, `worldrendermanager`, `liquidmanager`; `oceanpipeline`; the `worldpipeline/util` files they use | 24k | Done (223) |
| 5 | World: generation | `worldpipeline`: `worldgenerationmanager`, `biome*`, `cavebiome*`, `river*`, `tree*`; `mappipeline`; their `util` files | 28k | Done (223) |
| 5a | Application layout (owner's order) | `application/benchmark/` and `application/trainer/` move out of `application/`, which holds only `kernel/`, `bootstrap/` and `runtime/`: each part goes to its home (pipelines under `bootstrap/`, contexts under `runtime/`), every caller, launcher entry and doc updated | small | Done (223) |
| 5b | Render follow-ups | The retained draw path in `renderpipeline` with the world's chunk and macro render systems as its first users; the sea-state noise baked for `OceanWaveUtility` and `OceanSurface.glsl` (Open findings) | small | Done (224) |
| 6 | World: settlements and constructs | `worldpipeline`: `architecture*`, `construct*`, `constructdraft*`, `layout*`, `road*`, `settlement*`, `worlditem*`, `awaylife*`; `furnishingpipeline`, `lootpipeline`; the `util` files left | 26k | Done (224) |
| 7 | Entities | `entitypipeline` | 30k | Done (224) |
| 8 | Gameplay | `physicspipeline`, `combatpipeline`, `progressionpipeline`, `craftingpipeline`, `itempipeline`, `contentpipeline`, `brushpipeline`, `calendarpipeline`, `weatherpipeline` | 31k | Done (224) |
| 9 | Vehicles | `vehiclepipeline`, `shipwrightpipeline` | 25k | Done (225) |
| 10 | Sound, dialogue, saves, menus | `soundpipeline`, `musicpipeline`, `dialoguepipeline`, `savepipeline`, `menupipeline` | 32k | Done (225) |
| 10a | Dead code (owner's rule, after batch 10) | Batches 1 to 10 re-audited: every folder they cover, with `DeadCode.py` | small | Done (225) |
| 11 | Editor core | `editor/bootstrap/`: `tab`, `tool`, `shortcut`, `filemenu`, `layers`, `properties`, `info`, `command`, `stamp`, `transition`, `notelibrary`, `soundlibrary`, `sceneassets`, `materials`, `imageeditor`, `treeviewer`, `treeimpostor` pipelines | 25k | Done (225) |
| 11a | Performance pass (owner's order, after batch 11) | Batches 1 to 11 profiled and sped up: garbage, repeated work and growth on every generation, meshing, loading and frame path the benchmark and a game run show | small | Done (225) |
| 12 | Editor tools | `editor/bootstrap/`: `worldeditor`, `settlementplanner`, `layoutplanner`, `constructeditor`, `architecturebuilder`, `biomeplanner`, `cameraplanner`, `stylebuilder`, `shipviewer`, `itemeditor`, `dialoguetrainer`, `animationeditor`, `animationtreeeditor` pipelines; first, the frame-time benchmark and the launcher's startup (Open findings) | 19k | Done (226) |
| 13 | Character editor | `editor/bootstrap/charactereditorpipeline` | 34k | Done (226) |
| 14 | Recorder | `editor/bootstrap/recorderpipeline` | 19k | Done (226) |
| 15 | Game runtime | `application/runtime/` (all, the `benchmark/` and `trainer/` contexts included) | 23k | Done (226) |
| 16 | Editor runtime A | `editor/runtime/` top level (`EditorSetting`, the window contexts), `menueventsmanager`, `dev`, `charactereditor`, `characterview` | 28k | Not started |
| 17 | Editor runtime B | every other folder under `editor/runtime/` | 22k | Not started |

Runtime batches (15 to 17) cut runtime code down to creating, wiring and forwarding: any feature found there moves
into its pipeline.

## Decisions every batch follows

- **No dead code (owner's rule, after batch 10).** Every class, method, field, constant, setting, enum value,
  asset key and file is used or removed, and removing a caller removes what only it used. The one exception is a small
  essential method in a shared utility whose family would be incomplete without it: the math library's matrix element
  getters and setters (`getMNN`, `setMNN`) are kept as complete sets. Batches 1 to 10 were cleaned before this rule
  and were re-audited as batch 10a; every batch from 11 runs `DeadCode.py --wide` as step 3 says.

- **Performance in every batch (owner's order, after batch 11).** Speed is the goal: every batch from 12 does what
  `Performance.md` asks of its folders, by reading and by measuring, and does what is theoretically faster even when
  the benchmark cannot tell, provided it keeps every other rule. By reading: follow each per-frame, per-chunk and
  per-quad method into the helpers it calls (the lint sees only the frame method itself) and remove every
  allocation, iterator, boxing, lambda and string built there; cache what is worked out twice from the same inputs
  (an ID, a lookup, a tangent, a canonical cell); reserve exact capacity once instead of growing; share one scan
  where two checks walk the same data; pack, bake and stream what qualifies. By measuring: the benchmark before and
  after (`Build.md`, Benchmark), with a flight recording where the batch has a hot path; its checksums must not
  change. The delivery states the numbers.

- **Testing (owner's decision, after batch 11a).** Test what the change needs, nothing more, but never nothing:
  every batch compiles, launches the game and the editor once (three startup crashes slipped into the cleanup from
  delivery 223 on that one launch would have caught), and runs the benchmark before and after where it touches a hot path.
- **Bake, but compute terrain (owner's decision, after batch 11a).** Noise that an image holds without losing
  quality is baked and read: shader noise, block coverage, scatter, decoration and other masks that decide what goes
  where. The shape of the terrain is computed, fast and unique, with current world generation techniques: Adventure
  is in the title. A bake may change generated output; that delivery says so and its new checksums become the base.

- **`// Base \\` is now `// Internal \\`**, and `// Constructors \\` is `// Constructor \\`. `SyntaxLint --fix`
  renames them.
- **Each pipeline gets its own Setting class (owner's decision, delivery 222).** A batch moves its pipeline's section
  out of `EngineSetting` into `<Pipeline>Setting` beside `<Pipeline>Pipeline.java`, labels in class order, rewrites
  every reader, and adds the class to `ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`. The OpenGL and OpenAL values, what
  `engine/` reads and values with no owning pipeline stay in `EngineSetting` (`.claude/docs/Engine.md`, Constants).
  Every literal in the batch's code moves into the right file. The explanations the old long labels carried
  went into each pipeline's code guide (Settings); `SettingNotes.md` is gone, every section moved. The editor's
  pipelines do the same out of `EditorSetting` (from batch 11): a constant one editor pipeline reads goes to its
  `<Pipeline>Setting`, one several read stays in `EditorSetting` unless its name gives the owner, and editor Setting
  classes stay out of the shader token list (no shader reads an editor value). Where a runtime context's Setting has
  its pipeline's name (`TreeViewerSetting` and six more), the context's constants join the pipeline's file under their
  own labels, so no two Setting classes share a name. `EditorSetting` itself gets section headers and loses its long
  label notes in batch 16.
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
- **Every job lives in its home pipeline (owner's rule).** Mesh was only the example. Each batch moves code in its
  folders that does another pipeline's job to that pipeline, and brings in code elsewhere doing its own pipelines'
  job, updating every caller. Feature render systems and UBO writers stay with their feature as its bridges
  (`.claude/docs/Engine.md`, Units, menus, scale and homes). Drawing code in runtime and editor contexts moves into a
  pipeline in the runtime batches.
- **Constants are named for their meaning (owner's rule).** Never reuse a constant because its value matches
  (`AXIS_Z` as "two", `RADIUS_SIDES` as a loop step, `Short.SIZE` as a hash shift); add one named for the use.
- **The docs are a map for Claude.** `CLAUDE.md` and the three always-loaded files (`Engine.md`, `Syntax.md`,
  `Performance.md`) hold every rule in short form; everything else is read on demand from the map in `CLAUDE.md`.
  Each batch keeps its guides compact and adds a new file to that map. The owner reads the `.docx` guides only.
- **Assets change with the code.** A batch that changes a format, key or unit updates every asset it affects in the
  same delivery (`.claude/docs/ARPG.md`, Making or changing an asset).

## Open findings

- **Generation pass (owner's decision, after batch 11a; its own batch, after 17 unless the owner moves it).**
  Bake every generation noise that decides placement rather than shape (coverage, scatter, veins, the biome border
  warp where it only blends), and bring terrain shape to current techniques while making it faster.
- **Hot spots left (each batch named).** The batch 11a profile's largest CPU costs after its fixes, all exact and
  untouched because each is already lean or bound by memory: generation's biome border warp and globe warp noise
  (`BiomeFieldUtility`, batch 5 folders, a bake candidate once its output may change), the tree stand check
  (`TreeSiteBranch.stands`, a spatial hash), the sub-cell and vertex colour reads in meshing (`isBlockSimple`,
  `resolveVertColor`, about 8 lookups a vertex; a per-build vertex colour cache would trade them for a lattice).
  Load-time garbage left: ARPG file reads, image decoding, river network arrays, the block storage pool's first fills.

- **Layout planner row tables (owner's call).** `LayoutPlannerNode`, `LayoutPlannerParameter` and
  `LayoutPlannerRole` are enums listing the layout format's editable fields with their labels, steps and bounds. They
  name format fields, not content kinds, so batch 12 kept them (keys now name `WorldSetting`); a schema file read by
  the planner would let a new layout field appear without code.
- **Editor tool windows (batches 16, 17).** The runtime systems of the batch 12 windows (`editor/runtime/worldeditor`,
  `animationtreeeditor` and the rest) still carry their old findings (explanatory comments, `// Base \\`, names);
  batch 12 changed only their imports and constant owners.
- **Flight benchmark start (owner's call).** The flight starts on the first corpus chunk of the starting world
  (`BENCHMARK_FLIGHT_START_*`), which has no settlements yet; once the world has a busy town, point the start there.
  First numbers (cloud container, software rendering, so only allocation and collections compare across machines):
  median 308 ms, 95th 560 ms, 99th 653 ms, longest 765 ms, 21,012 bytes a frame on the main thread, no collections.

- **Dead code outside the batches done (each batch).** `DeadCode.py --wide core/src/java/editor
  core/src/java/application/runtime` listed about 420 candidates at the re-audit (batch 10a); each batch removes its own (batch 11
  removed its 14 methods, 1 field and the 13 `EditorSetting` constants nothing read). Removing
  them can leave more dead in pipelines already cleaned (a manager method only the editor called): each batch reruns the
  tool over `application/bootstrap` too after its removals.
- **Features with no caller (owner's call).** Batch 10a removed public entry points nothing calls, among them the
  progression manager's `awardExperience`, `practiceTrade`, `performDeed` and `grantProfession` (deeds, trade practice
  and professions granted by events have no route in), `SoundManager.setVoicePitch`, the VBO and IBO removal methods,
  the wave, turbulence and exposure samplers, `WorldManager.setActiveWorld`, `ClockManager.switchWorld`, and the 2D and
  4D noise. The branch logic behind the progression ones stays (kills still award experience). A feature that needs one
  back adds it with its first caller.
- **Editor keys read by the Tools tab (batches 12 to 14).** `ToolCanvas` lists every editor's actions, so the action
  keys a window also reads itself (`CHARACTER_EDITOR_KEY_*`, `CHARACTER_RIG_KEY_*`, `UV_KEY_*`,
  `LAYOUT_PLANNER_KEY_*`, `CONNECTIONS_KEY_*`, `ITEM_EDITOR_KEY_PAINT`) stay in `EditorSetting` until their window's
  batch moves them to its pipeline's Setting; `ToolCanvas` then names that class. Batch 14 moved the 38
  `RECORDER_KEY_*` actions from `ToolSetting` to `RecorderSetting`. The labels only the Tools tab reads
  are already `ToolSetting`'s.
- **Recorder runtime (batches 16, 17).** The Dev window's capture, playback, overlay, sound, transition and export
  systems (`editor/runtime/dev/recorder/`, batch 16) sample the world and write video, and the Recorder tabs' panel
  systems (`editor/runtime/recorder/panel/`, batch 17) build the timeline, keys and graph marks: features that move
  into `recorderpipeline` as bridges or branches. Their constants still in `EditorSetting` (`RECORDER_SAMPLE_INTERVAL`,
  `RECORDER_EXPORT_*`, `RECORDER_TRANSITION_*`, the menus and entry points) move with them; the tabs' own constants
  already sit in `RecorderSetting` under one label per runtime system.
- **Unused assets and asset keys (each batch).** `DeadCode.py` checks code, not data: a content file nothing loads, or
  a key a builder never reads, is found by reading. Batch 10a did not check them; each batch checks its own assets.

Found at delivery 217, before any batch, and updated by each batch since. Each goes to the batch named.

- **Settings left in `EngineSetting` (done).** Batch 15 moved the benchmark systems' constants (the world named from
  `STARTING_WORLD` included) into `WorldSetting`; `EngineSetting` keeps only what the launchers read (window size,
  title, exit codes, the identical and different lines) and imports no pipeline Setting.
- **Constants read by later pipelines (done).** The SSAO sizes went home with `SSAOSystem` (batch 15). The
  post-processing uniform names stay `RenderSetting`'s: they name fields of the render pipeline's post-process UBO,
  and `settingspipeline` writes the player's choices into it naming the owner's class.
- **Batch 1 lines over 120 columns.** `engine/assets/atlas/AtlasUtility.java` (7) and
  `engine/root/SyncContainerPackage.java` (1) predate the column rule; the next pass through `engine/` wraps them.
- **Streaming (sounds on request since batch 10).** Only textures stream (`TextureStreamBranch`). Batch 10 stopped
  queueing sounds at bootstrap: every sound loads when a cue first asks for it, the 87 MB of instrument notes when
  their note set plays, and the editor's Sound Library asks for all of them (`SoundPipeline.md`). Distance tiers,
  budgets and eviction for sounds (the `TextureStreamBranch` pattern lifted into a shared path) are not built, and
  batch 14 decided nothing needs them yet: ambience is a fixed set of looped layers at the listener
  (`AmbienceSoundSystem`), not sounds placed in the world, and a recording replays the sounds a take heard through the
  same on-request loads. The first sound placed in the world at a distance brings the tiers in. Batch 5 assessed the tree impostors (16 MB): each species' impostor (about
  0.7 MB) loads with its species on request and is the far stage of every tree of it, needed across the whole macro
  range, so it has no distance tier to drop; it now frees its CPU copy once uploaded instead. Batch 3 measured the authored meshes at 6.7 MB, loaded on request, and the world's generated geometry already
  streams with its chunks, so meshes had nothing to gain from it yet.
- **Static draws onto the retained path (every batch).** Batch 5b added retained draws (`RenderPipeline.md`): a
  static draw is a `RetainedCallInstance` made once with its model and pushed only when visible. The world's chunk,
  mega, tree and macro draws and the distant sea use it. Each batch moves its own static draws onto it: world items
  and settlement pieces (batch 6: none needed, items draw instanced per type and pieces are chunk blocks),
  characters (batch 7: none, every body moves and is pushed per frame through `EntityRenderSystem`), gameplay
  (batch 8: none, its one drawer is `ProjectileRenderSystem` and projectiles move), vehicles (batch 9: none, every
  vehicle afloat floats and sways each fixed step and its cloth and cables are pooled rig meshes), editor previews that hold still (11 to
  14), the runtime systems' fixed passes (15: none, its passes are full-screen and its particles move; 16, 17). Moving things (entities, projectiles, falling trees, menus) stay
  on the per-frame path. `TreeImpostorRenderSystem` draws instanced composite buffers and needs none.
- **Benchmark and trainer features (done).** Batch 15 moved `StreamBenchmarkSystem` and `FlightBenchmarkSystem` into
  `worldpipeline/worldstreammanager/` and `TrainerTalkSystem` into `dialoguepipeline/dialoguemanager/`; the contexts
  stay under `application/runtime/` and only create, wire and forward (the trainer's context hands its system the
  console). `TrainerSetting` merged into `DialogueSetting` (`TRAINER_*`).
- **Editor mesh builders (batches 16 and 17).** The editor's runtime systems build their own preview meshes
  (`UVEditorRenderSystem`, `MaterialViewerRenderSystem`, `ItemEditorRenderSystem`, `CharacterEditorOverlaySystem`,
  `VoxelPreviewSystem`); each moves its mesh building into the geometry pipeline as a branch, keeping only its draw.
- **Rigged mesh normals (done).** Batch 13 resaved the 32 worn meshes without baked `normals`; all 40 now load
  without computing them.
- **Variables not named for their type:** 5,778 at delivery 217 (`EntityInstance player`, `WindowInstance window`,
  `RiggedMeshStruct mesh`, ...). Each batch renames its own.
- **Constants in logic:** 5,624 numbers and 3,418 name, key or path strings at delivery 217. Each batch moves its own.
- **GLSL mirrors of Java enums (done).** Batch 13 made the color, detail, mask mode and overlay indices and counts
  `GeometrySetting.SKINNED_*` settings; the four enums take their index from them (`getIndex()`) and the character
  shaders read them as `ENGINE_SKINNED_*` tokens.
- **Appearance kinds as enums (owner's call).** `SkinnedColor`, `SkinnedDetail`, `SkinnedOverlay` and
  `SkinnedMaskMode` are kinds of things held as enums, against "kinds are data". Making them data means a schema for
  the palette row's layout and shaders that loop over it instead of naming each slot; a design change, not a cleanup.
- **Packers' literals (done).** The GLSL unpacks every packed vertex and UBO through `ENGINE_` tokens, and the Java
  packers write through the same settings: batch 8 did `ItemRotationBufferSystem`, batch 9 found the vehicle and tree
  mesh packers (`VehicleMeshBranch`, `TreeGeometryBranch`, `TreeShapeMeshBranch`) already on them.
- **Unused debug shaders (done).** Batch 15 removed `debug/DebugSurfaceShader`, `debug/DebugSurfaceUVShader` and
  their two materials: nothing loaded them.
- **Parameters (every batch).** `SyntaxLint`'s N02 checks fields and locals only; the rule covers parameters too.
  Batch 2 renamed its own (348), batch 6 its own (424), batch 7 its own (446), batch 8 its own (380), batches 9 and
  10 their own; batch 1's folders still hold about 150 (`WindowInstance window` in 96 places). Each
  batch renames its own parameters by hand; batch 1's are picked up by whichever batch next edits the file.
- **Constants moved home (done).** Batch 2 moved 165 constants out of the rendering headers into
  the pipeline that alone uses them, keeping their labels, appended at the end of its header: Entity 42 (sorted in
  batch 7), Weather 77, Calendar 22 and Item 1 (moved with their sections in batch 8), World 16 (sorted in batch 4),
  Geometry 3, and one each to Vehicle, Menu, Animation and Shipwright (Vehicle and Shipwright sorted in batch 9).
  Each batch sorted them under its header in class order; batch 10 sorted the last (Menu) into `MenuSetting`.
- **Uniform names filed under Entity (done).** About fifty shader uniform and UBO names sat under Entity's
  Character Preview label. Batch 7 sent each to its reader: camera, bone palette and FBO pass names to `RenderSetting`,
  sprite names to `ShaderSetting`, block, grid, macro and world shape names to `WorldSetting`, and the rest to the
  unmoved `EngineSetting` sections as new labels (Calendar `Clock Buffer`, Weather `Weather Map Buffer`, Menu `Font`
  and `Menu Render`, Item `Item Rotation Buffer`, Physics `Facing` and `Flight`, Internal `User Settings` and `Natural
  Noise`). Each batch took its own along when it moved its section out; batch 8 took Calendar, Weather, Item and
  Physics, batch 10 the menu's Font and Menu Render labels.
- **Constants still under rendering headers (batch 16).** Batch 15 left no game runtime reader. Used outside any one pipeline, so left where they
  are (batch 8 moved the brush tips into `BrushSetting`): the post-processing uniforms under Render (15, `settingspipeline`), and the camera limits and a few shared
  values (`CAMERA_NEAR_PLANE`, `CAMERA_FAR_PLANE`, `CAMERA_*_FOV_DEGREES`, `TRIANGLE_INDEX_COUNT`,
  `DEGREES_PER_FULL_ROTATION`, `MESH_VERT_LIMIT`, `UNIFORM_TEXTURE_ANISOTROPY`, `IMAGE_LAYER_BACKGROUND`) used by
  runtime or editor code: the runtime batches move each to the context Setting that alone uses it, or keep it in
  `EngineSetting` when shared. `TEXTURE_SINGLE_SAMPLER_COUNT` is used by nothing but another constant.
- **Shared math (each batch).** `CurveUtility.smoothstep` and `RandomUtility.xorshift` are the engine's one
  smoothstep and one xorshift. A private copy remains in
  `SeamlessAxisNoiseUtility`'s inline blends (batch 1's folder: whichever batch next edits `engine/`); batch 8 routed
  `SkyColorUtility` (its callers in the map, shader bake and runtime included), the brush, ledge, calendar, weather
  and precipitation copies, and `BrushThumbnailBranch`'s xorshift through them. Batch 5 added `CurveUtility.smoothstepClamped`
  and `cubicBSplineWeight`, `RandomUtility.mix64` and `toUnitFloat`, and `PackedColorUtility.parseHexColor`. Batch 7
  added `CurveUtility.hermite` and `TransformUtility.transformPoint`, `transformDirection` and `getTranslation`; other
  code that reads `Matrix4.val` slots by number moves onto them as its batch comes up. Batch 8 added
  `CurveUtility.smoothstepClamped(double)` and moved `ProjectileLandingBranch` onto `transformDirection`. Batch 14
  routed the recorder's smoothstep through `CurveUtility.smoothstepClamped` and added `CurveUtility.toHandleOffset`,
  the four `hermite*Weight` functions and `Quaternion.getYawDegrees`, `getPitchDegrees` and `getRollDegrees`.
- **Structs (batch 2 review).** Rendering's Structs are frame pools, thread hand-offs, bootstrap parse records or the
  uniform family, which the chain cannot hold (`RenderCallStruct`, `RenderBatchStruct`, `TextureLoadStruct`,
  `ShaderSourceStruct`, ...), so they stay. Two hold data a manager hands out and are worth a look when their users
  are cleaned: `FBOStandInStruct` became `FBOStandInInstance` in batch 15 (one per window that a recorder or photo
  mode stands in for, made with `create`).
  `ImageLayerStackStruct` became `ImageLayerStackInstance` in batch 11 (with `CharacterPaintCanvasInstance`, which
  extends it).
- **Sub-block format.** The sub-block masks and octant shifts stay in `GeometrySetting` and `EngineSetting`: the
  format is the mesher's, and the world names the owner's class (decided in batch 4).
- **Ocean detail noise (a later shader pass).** The sea-state noise is baked (batch 5b), but ripples, foam breakup
  and caustics still compute periodic gradient noise per fragment on the same lattice (`OceanSurface.glsl`,
  `WaterShading.glsl`, `WaterLight.glsl`). They are GPU only and high frequency: candidates for tiling detail maps.
- **Lines over 120 columns in GLSL.** `OceanSurface.glsl` had one (wrapped in 5b); batch 2b's column claim should be
  rechecked with `awk 'length > 120'` over `assets/shaders` when a batch next edits shaders.
- **Gameplay enums (owner's call).** Batch 8 kept `ItemCategory`, `EquipmentType`, `EquipmentSide`, `ItemStation`,
  `ItemActionTrigger`, `MaterialSource`, `RequirementKind`, `StatFormat`, `BlowOutcome`, `DraftLeave`, `DraftStorage`,
  `BrushField` and `BrushShape` as enums: each picks a code path (a slot rule, an editor a station opens, a shape's
  metric) rather than naming content. `ItemCategory` (a container's list headers) and `EquipmentType` (body slots)
  are the two that could become content files if the owner wants new categories or slots without code.
- **Field initializers (each batch).** Batch 8 moved its `private final X x = new X()` fields into `create()` or
  `constructor()` (sky colour, weather map buffer, weather pattern, clock and wind instances); batch 10 moved the font
  label's and sound cue handle's. Other folders still hold some; each batch moves its own.

- **Runtime constants in `ShipwrightSetting` (batch 17).** Batch 15 moved the game's shipwright, ship design,
  structure table and bench systems into their pipelines, so their constants are home; the editor's remain. The runtime's shipwright, ship design, structure
  table and bench systems and the editor's shipwright, ship viewer and style builder read the last labels of
  `ShipwrightSetting` (Ship Design Dialog to Shipwright System). When their batch cuts them down, each constant only a
  context reads moves to that context's Setting.
- **Field labels and missing sections (each batch).** `SyntaxLint` checks section order but not that every field run
  has a label or that a class has its sections at all. Batch 10 found 30 classes in its folders with an unlabelled
  field run or no section headers (Handles, enums, older menu systems) and fixed them by hand; earlier batches' folders
  may hold the same, so each batch checks its own by reading.
- **Drafting constants (done).** The shared drafting core's `DRAFTING_*` values sat under Shipwright; batch 9 moved
  them to `CraftingSetting` beside `DraftSessionInstance`, their reader.
- **Menu events by package (batches 16, 17).** Menu files and `EditorSetting`'s `FILE_MENU_*` tables name callback
  branches by their full class name, so moving a branch means re-encoding every menu that names it through the ARPG
  tool (decode, rewrite the class, encode, verify) in the same delivery. Batch 15 moved the game's branches to
  `menupipeline/menueventsmanager/` and re-encoded 14 menus; the editor's `editor/runtime/menueventsmanager` (batch 16)
  follows the same path when its branches move.

## Lint baseline

`SyntaxLint.py` over `core/src/java` and `lwjgl3/src/java` at delivery 217 found 34,101 findings. `--fix` clears the
blank-line and header ones (about 6,900) without changing any code. What is left, by code: C03 11,971 explanatory
comments; N02 5,778 names; K01 5,624 numbers; K02 3,418 strings; H05 247 sections out of order; C04 101 trailing
comments; C01 and C02 36 extra block comments; H04 8 duplicated sections; G01 and G02 6 hot-path allocations. The
heaviest areas: `worldpipeline` 4,176, `charactereditorpipeline` 2,398, `engine/util` 2,285, `entitypipeline` 1,916,
`recorderpipeline` 1,434, `shipwrightpipeline` 1,336.

## Done

Batches 5b to 8 were built as four deliveries and shipped together as one, delivery 224 (the four rows
marked 224 below). Batches 9, 10, 10a, 11 and 11a were built the same way as five deliveries and shipped together as
one, delivery 225 (the five rows marked 225 below). Batches 12, 13, 14 and 15 were built as four deliveries and shipped
together as one, delivery 226 (the four rows marked 226 below); the next delivery is 227.

| Delivery | Batch | Notes |
|---|---|---|
| 218 | Rules and engine core | `CLAUDE.md` lists every owner rule. `Syntax.md` replaces `Style.md` with the measured blank-line rules and the master section order. `Engine.md` is engine rules only, its save and world design moved to `Save.md` and `World.md` and its editor viewport rules to `Editor.md`. `Performance.md` holds the owner's standard. `SyntaxLint.py` checks and fixes the syntax rules. This tracker. Batch 1: its folders at zero lint findings. `BranchPackage` extends `SystemPackage`. `StartupHelper` became `StartupUtility` (the dead Windows block dropped). The old-folder relocation at launch is gone. Every literal in the batch moved to `EngineSetting`, which now has one header to a pipeline. Explanatory comments removed, names brought to their types, sections in the master order. `SyntaxLint` gained S13 and the message rules. Guides: `.claude/docs/EngineCore.md`, `docs/EngineCore.docx`. |
| 219 | Rendering and shaders | Batch 2: its folders at zero lint findings, every line within 120 columns, every parameter named for its type. Literals moved to `EngineSetting` (shader, UBO, material, sprite, pass, FBO and photo filter keys, GLSL tokens and precompiled patterns) under a label for each class that reads them, and constants other pipelines alone use moved to them. FBO files must hold an `fbos` array; the format `DEPTH24` is `DEPTH32F` (what it always made) in `FBOs.arpg` and its schema, and an unknown format fails at load. FBO files are read once. Material uniforms take only `value`; a material's source UBOs are one shared array, not a per-batch copy (three batch caches removed), which also fixed an array uniform built as the wrong element type. Sprite companions are read once. `CurveUtility.smoothstep` and the new `RandomUtility.xorshift` added. Explanatory comments removed, sections in the master order (`FBORenderSystem` regrouped). Guides: `.claude/docs/ShaderPipeline.md`, `RenderPipeline.md`, `LightingPipeline.md`, `ImagePipeline.md`, `docs/Rendering.docx`. Batch 2b: every shader file has one paragraph at its top and no other comments, 4-space indents and 120 columns. Every value has one source: engine constants shared with Java are `ENGINE_<NAME>` tokens injected from `EngineSetting` by `ShaderSettingUtility` (UBO array counts name their setting too), look values are named consts in the file that owns them, and values several shaders use live once in a shared include (`Angles`, `FaceDirection`, `PackedColor`, `OrderedDither`, `Luma`, `RotatedGrid`, `ScreenPass`, `MaterialSpecular`'s reflectance and specular power, the moon tint, the calm-wind heading, the tile alpha cutoff, the cloud sun visibility). Repeated code moved into includes, among them eight new editor includes (`GlobeFace`, `GlobeView`, `BrushTip`, `WorldMapOverlay`, `MarkerShape`, `CanvasBackdrop`, `OverlayLine`, `ViewerLight`, which replaced `TreeViewerLight`), and identical stage files collapsed into shared `util/` stages (13 files deleted). A missing include now fails loudly. The vitality shader's `noise3`, a reserved GLSL name, became the shared value noise. All 148 stages compile clean. 238 files, 12.9k lines. Guides: `.claude/docs/ShaderPipeline.md` (Shaders, Traps), `Engine.md` (shader values), `docs/Rendering.docx` (a shaders chapter). |
| 220 | Geometry | Batch 3: its folders at zero lint findings, every line within 120 columns, every parameter named for its type. Every mesher now lives in the geometry pipeline: painted items (`PaintedMeshBranch`), vehicles (`VehicleMeshBranch`), distant terrain (`MacroMeshBranch`), trees (`TreeShapeMeshBranch` and the tree mesh utilities) and the built-in shapes (`PrimitiveMeshBranch`); `RigMathUtility` became the math library's `TransformUtility`, beside the new `NormalUtility`. The old quad-entry mesh layout, its upgrade path, the item quad import and the ARPG tool's `compact` command are gone (every shipped mesh was already in the current layout). Literals moved to `EngineSetting` (mesh, rig, sub-voxel and variant file keys, the rigged vertex slots, sub-voxel face tables, tree edge and hider layouts, rig IK and bone slider values), the rig and slider values moved home from Entity. Tree meshing and the sub-voxel raycast allocate nothing (scratch on their containers and hit record); a packet merge checks its source before reading it. Structs and async containers moved out of `util/`. Explanatory comments removed, sections in the master order. Guides: `.claude/docs/GeometryPipeline.md`, `AnimationPipeline.md`, `docs/GeometryPipeline.docx`; the Geometry and Animation notes left `SettingNotes.md`. |
| 221 | Docs condensed | The instructions were rewritten as a compact map: `CLAUDE.md`, `Engine.md`, `Syntax.md` and `Performance.md` stay always loaded (about 28,000 words down to 4,500) and every other guide loads on demand. `Editor.md` split into `Editor.md` (shared rules), `EditorWorld.md`, `EditorMedia.md` and `EditorAssets.md`; the construct, layout, drafting table and builder's bench design moved to `World.md`. Batch 3's borrowed constants replaced: the rigged mesh vertex table's size and hash shift and the sub-cell side step now have their own settings. |
| 222 | Settings by pipeline | Geometry, animation, shader, render, image and lighting constants moved out of `EngineSetting` into `GeometrySetting`, `AnimationSetting`, `ShaderSetting`, `RenderSetting`, `ImageSetting` and `LightingSetting` beside their pipelines, and every reader (195 files) now names them there. The OpenGL values from those sections joined `EngineSetting`'s OpenGL group; the camera limits and the curve and slerp tuning stay in `EngineSetting` because `engine/` reads them; the luminance weights and degrees in a turn are shared values there. Shader tokens resolve across every listed Setting class and fail on a name two classes hold. A few mislabelled groups were renamed. Batches 12 and 14, wrongly marked done in 220, are back to not started. |
| 223 | World streaming and blocks | Delivered with batches 5 and 5a in one combined delivery. Batch 4: its folders at zero lint findings, every line within 120 columns, every parameter named for its type. The World and Ocean sections of `EngineSetting` moved into `WorldSetting` and `OceanSetting` (both in the shader token list), sorted under one label per class in creation order by first reader, five unused constants removed; the tree LOD defaults the settings read moved to `EngineSetting`'s User Settings, and shared values joined it (turn and half values, half chunk sizes, the world height in blocks, the sub-block axis shifts). Alias constants on the world utilities removed and every caller names the one source. `QueueInstance` takes its budgets as constructor arguments instead of reading the world's settings. The chunk and mega stage tables link their stages without strings. Block, covering and world files are read through `ArpgUtility` with every key a setting; the block face axis modes reach `TiledSampling.glsl` as tokens. Private smoothstep, clamp and two-pi copies routed to the shared ones (`CurveUtility.smoothstep`, `smootherstep`), `FRUSTUM_TWO_PI` deleted, `LIQUID_FALL_FEET_INITIAL` (a capacity, not feet) renamed `LIQUID_FALL_FOOT_CAPACITY_INITIAL`. Grids cache their half and radius render reach. Structs reviewed, all kept (Guide, Structs kept). Explanatory comments removed, sections in the master order. Guides: `.claude/docs/WorldPipeline.md`, `OceanPipeline.md`, `docs/WorldPipeline.docx`; the batch's World notes left `SettingNotes.md`. |
| 223 | World generation and map | Batch 5: its folders at zero lint findings, every line within 120 columns, every parameter named for its type. Every biome, cave biome, tree and impostor file key (173) is a `WorldSetting` constant; the map's section of `EngineSetting` moved into a new `MapSetting` (in the shader token list), and 86 class constants moved into `WorldSetting` and `MapSetting` with aliases inlined, both re-sorted by first reader. Every remaining number is named: bilinear corners, globe faces, river smoothing shares, quadtree children, box slots (`BOX_MIN_*`, `BOX_MAX_*`), RGBA offsets, and new shared `EngineSetting` values (`RANGE_ENDS`, `POINTS_PER_SEGMENT`, the quarter-turn cosine and sine tables, the bit-set word shift and mask). Shared math joined the engine: `CurveUtility.smoothstepClamped` and `cubicBSplineWeight`, `RandomUtility.mix64` and `toUnitFloat`, `PackedColorUtility.parseHexColor`, replacing private copies; globe turns are table lookups instead of switches; cell keys use `Coordinate2Long.pack`; colour channels use `PackedColorUtility`. The `fail(...)` helpers became plain exceptions. Tree impostors release their CPU atlases after upload (up to 16 MB). Structs reviewed, all kept (Guide, Structs kept). Explanatory comments removed, sections in the master order. Guides: `.claude/docs/WorldPipeline.md` (generation sections), new `MapPipeline.md`, `docs/WorldPipeline.docx`; the generation and map notes left `SettingNotes.md`. Retained draws and the sea noise bake re-filed to batch 5b. |
| 223 | Application layout | Batch 5a: `application/` now holds only `kernel/`, `bootstrap/` and `runtime/`. The benchmark and trainer contexts, each a separate run mode with its own engine and hidden window, moved to `application/runtime/benchmark/` (`BenchmarkContext`, `stream/StreamBenchmarkSystem`) and `application/runtime/trainer/` (`TrainerContext`, `TrainerSetting`, `talk/TrainerTalkSystem`), one folder per context as the editor's contexts are; `BenchmarkEngine`, `TrainerEngine` and the guides follow. No code changed beyond packages and imports; their cleanup is batch 15's. |
| 224 | Render follow-ups | Batch 5b. Retained draws: a static draw is a `RetainedCallInstance` its owner makes once with its model (`RenderManager.createRetainedCall`, `pushRetainedCall`, `removeRetainedCall`); it binds into its queue's `RetainedTargetStruct`, batches kept sorted by depth band and material ID for the queue's lifetime, so a visible frame only appends its pre-snapshotted call (no uniform or UBO snapshot, no batch hashing, no sort). It re-snapshots only when `MaterialInstance.getUBORevision()` moves. Frame and retained bands draw merged by depth. Every world draw moved onto it (chunk, mega and tree entries, macro land, canopy and trees, the distant sea plane); the cloud and sea noise textures are set once per material (`WorldRenderManager.prepareMaterial`). Sea noise baked: `OceanWaveUtility.bakeSeaNoise` makes a 512 x 512 tiling map once (1 MB, 36 ms) that `WaveManager` keeps for the CPU and uploads for the GPU; both fetch and blend four texels identically, replacing two octaves of gradient noise per sample and per vertex; each world's period is a whole number of 64-cell tiles; the multiplier is within 0.8 % of the old one on average. `u_oceanNoiseShape` became `u_oceanNoiseRange` (vec2) in `OceanData.arpg` and its GLSL. Float textures take a channel count (`GL_FLOAT_TEXTURE_*_FORMATS`). Structs: `RetainedTargetStruct` is the queue's internal batch index, kept. Guides: `RenderPipeline.md`, `OceanPipeline.md`, `WorldPipeline.md`, `docs/Rendering.docx`, `docs/WorldPipeline.docx`. |
| 224 | World settlements and constructs | Batch 6: its folders, `furnishingpipeline`, `lootpipeline` and the three settlement utilities at zero lint findings, every line within 120 columns, every parameter named for its type (341 fields and locals, 424 parameters; ARPG trees keep `arpg` names). Every construct, drawing, layout, architecture, away life, hand placement, furnishing and loot file key (189) is a setting named for its reading class; the Loot section of `EngineSetting` moved into a new `LootSetting`, and a new `FurnishingSetting` holds the furnishing keys (both in the shader token list). Every number is named: footprint bounds (`FOOTPRINT_MIN_U` ... `FOOTPRINT_BOUNDS`) and drafting bounds (`DRAFT_BOUND_*`) as two layouts, road curve harmonics and rolls, lot corner bits, the world item instance layout, the item ID mask (`REGISTRY_ITEM_ID_MASK`), and the shared halves, turns, axes and RGBA values. The nine Structs and the `TickQuadrant` enum left in `worldpipeline/util/` moved to `world/`, so `util/` holds utilities only. Class constants (survey states, stamp column count, item attribute sizes, the road spacing and two-pi copies) moved into `WorldSetting`; one unread constant removed. `AwayLifeRecordStruct` became `AwayLifeRecordInstance`, made by `SaveManager`; the other 38 Structs kept (Guide, Structs kept). World items already draw as instanced composite buffers and settlement pieces are chunk blocks, so neither needs retained calls. About 535 explanatory comments removed, sections in the master order. Guides: `.claude/docs/WorldPipeline.md` (settlement sections), new `FurnishingPipeline.md` and `LootPipeline.md` (in the `CLAUDE.md` map), `docs/WorldPipeline.docx`; the World and Loot notes left `SettingNotes.md`. |
| 224 | Entities | Batch 7: `entitypipeline` at zero lint findings, every line within 120 columns, every parameter named for its type (419 fields and locals, 446 parameters). The Entity section of `EngineSetting` moved into a new `EntitySetting` (in the shader token list) under one label per class in creation order, with the values only entity playback reads moved in from `AnimationSetting` (spring stepping, wind gusts, collider push, face animation, playback rate) and the menu camera defaults from `WorldSetting`; about fifty uniform names misfiled under Entity went to their readers (Open findings). Every builder key (236) is a `<CLASS>_KEY_*` setting; every number is named (bone control key and curve layout, race overlay regions, roam waves, the packed tables' growth and empty slots, the parent count, `COLOR_RGB_CHANNEL_COUNT`). The spring solver and item actions carry points through the new `TransformUtility.transformPoint`, `transformDirection` and `getTranslation` instead of matrix slots by number; the bone control curve uses the new `CurveUtility.hermite`; `AnimationStateHandle`'s private smoothstep routed to `CurveUtility.smoothstep`. `PlayerCameraStruct`, `PlayerPhotoStruct` and `MenuViewStruct` became Instances made by `PlayerManager`; the other Structs kept (Guide, Structs kept). Characters move, so no retained draws. About 1,030 explanatory comments removed, sections in the master order. Mis-indented wrapped lines left by earlier batches in `geometrypipeline`, `worldpipeline` and `lootpipeline` (31 statements) fixed, and unused imports removed. Guides: new `.claude/docs/EntityPipeline.md` (in the `CLAUDE.md` map), `AnimationPipeline.md`, `EngineCore.md`, new `docs/EntityPipeline.docx`; the Entity notes left `SettingNotes.md`. |
| 224 | Gameplay | Batch 8: `physicspipeline`, `combatpipeline`, `progressionpipeline`, `craftingpipeline`, `itempipeline`, `contentpipeline`, `brushpipeline`, `calendarpipeline` and `weatherpipeline` at zero lint findings, every line within 120 columns, every parameter named for its type (302 fields and locals, 380 parameters). The Progression, Item, Crafting, Physics, Content, Combat, Calendar and Weather sections of `EngineSetting` (562 constants) moved into eight new `<Pipeline>Setting` files and the brush values out of `ImageSetting` into `BrushSetting`, all nine in the shader token list; the four the engine reads (`FIXED_TIME_STEP`, `MAX_FIXED_STEPS_PER_FRAME`, `MILLIS_PER_SECOND`, `MILLIS_PER_SECOND_FLOAT`) went back to `EngineSetting`. Every loader and builder key (277) is a `<CLASS>_KEY_*` setting, labels per class with loaders before builders; every number is named (174), and private alias fields of settings (`TWO_PI`, `SUNRISE_MIN`, `ContentUtility.NONE`, ...) point at the setting itself. Shared math: the private smoothsteps, quintic fade and xorshift route through `CurveUtility` and `RandomUtility`, `SkyColorUtility.smoothstep` is gone, the projectile tumble uses `TransformUtility.transformDirection`, the item rotation packer writes row by row from the matrix. Garbage: the weather image sampler no longer allocates a lambda per read (`SeamlessAxisNoiseUtility.sample` passes its inputs through), the container ray test uses scratch arrays, static `Vector3`s and inline initializers moved into `create()`/`constructor()`, and `ClockInstance` gets its `constructor()`. About 510 explanatory comments removed, sections in the master order. Guides: new `PhysicsPipeline.md`, `CombatPipeline.md`, `CraftingPipeline.md`, `ItemPipeline.md`, `ContentPipeline.md`, `BrushPipeline.md`, `CalendarPipeline.md`, `WeatherPipeline.md` (all in the `CLAUDE.md` map), `ProgressionPipeline.md`, `EngineCore.md` and the image guides updated, the six sections left `SettingNotes.md`; owner's guide `docs/Gameplay.docx`. |
| 225 | Vehicles | Batch 9: `vehiclepipeline` and `shipwrightpipeline` (88 files) at zero lint findings, every line within 120 columns, every field, local and parameter named for its type (ARPG trees keep `arpg` names). The Vehicle and Shipwright sections of `EngineSetting` (with the ship sound cues and loops from Sound) moved into new `VehicleSetting` (119) and `ShipwrightSetting` (732), both in the shader token list, one label per class in creation order; the vehicle mesher's values went to `GeometrySetting`, the hull probe to `PhysicsSetting`, the drafting core to `CraftingSetting`. Every blueprint and style key (38) is a setting, every number is named, and shared factors (quadratic roots, ellipse and ellipsoid volume, quarter turn, axis sums) are `EngineSetting`'s. `Matrix4.val` slot reads became getters; private clamp helpers became `Math.clamp`. Garbage: the survey's length extent is scratch, riders are pooled. Structs: `VehicleRiderStruct` and `VehicleSoundStruct` became `VehicleRiderInstance` and `VehicleSoundInstance`; the rest kept and listed in the guide. About 1,070 explanatory comments removed, sections in the master order. Guides: `VehiclePipeline.md` gains Settings and Structs kept, the two sections left `SettingNotes.md`; owner's guide `docs/VehiclePipeline.docx`. |
| 225 | Sound, dialogue, saves, menus | Batch 10: `soundpipeline`, `musicpipeline`, `dialoguepipeline`, `savepipeline` and `menupipeline` (210 files) at zero lint findings, every line within 120 columns, 501 names brought to their type (ARPG trees keep `arpg` names, `Arpg`-suffixed for the rest). The Sound, Music, Dialogue, Save and Menu sections of `EngineSetting` (396 constants) moved into five new Setting files, `SoundSetting` (61), `MusicSetting` (191), `DialogueSetting` (243), `SaveSetting` (74) and `MenuSetting` (163), all in the shader token list, one label per class in creation order, every file key a `<CLASS>_KEY_*` setting; what `engine/` reads stayed (`SOUND_VORBIS_FORMAT_*`, `FONT_MIN_SIZE_*`, `MAIN_WINDOW_ID`), cues and values one other pipeline alone reads went to it (Physics, Combat, Progression, World, Render, Geometry, Item), three unread constants removed. `EngineSetting` now holds only Internal and the kernel sections. Every number is named (roll and hash shifts, glyph and callback layouts, octave and decibel bases, listener orientation), class constants went to the Settings, the private chunk size and quarter turn copies route to `EngineSetting`. Sounds load on request: bootstrap only maps names to files, a cue asks for its sounds as it resolves and skips a play until they land, and the Sound Library asks for every sound (about 27 MB no longer decoded at boot; the notes already waited for their note set). Structs: `DialogueExchangeStruct` and `WorldMemoryStruct` became `DialogueExchangeInstance` and `WorldMemoryInstance`; the rest kept (each guide's Structs kept). The 21 Structs and enums in `dialoguepipeline/util/`, `menupipeline/util/` and `musicpipeline/util/` moved to `dialogue/`, `element/` and `song/`, so `util/` holds utilities only. Field initializers moved into constructors; 30 classes given missing field labels and section headers; the menu's non-standard sections renamed (Helpers to Utility, dashes and notes stripped from headers). About 670 explanatory comments removed, sections in the master order. Guides: `Sound.md` became `SoundPipeline.md`, new `SavePipeline.md` and `MenuPipeline.md` (in the `CLAUDE.md` map), `MusicPipeline.md`, `DialoguePipeline.md`, `Music.md`, `Dialogue.md`, `Save.md` and `EngineCore.md` updated; `SettingNotes.md` emptied into the guides and deleted; owner's guide `docs/SoundDialogueSavesMenus.docx`. |
| 225 | Dead code re-audit | Batch 10a, after the owner's no dead code rule: every folder of batches 1 to 10 (`engine/`, `application/kernel/`, `application/bootstrap/`, `launcher/`, `lwjgl3/src/java/`) re-audited with the new `.claude/tools/DeadCode.py`, which counts a name as used anywhere in code, strings, shaders (`ENGINE_` tokens), assets and build files, and with `--wide` also finds methods kept alive only by a same-named method elsewhere, each wide removal proved by compiling. Removed about 430 methods, 34 fields, 11 constants, 6 GL wrapper methods (renderbuffers, cull face, front face, error query) and 2 classes (`SubVoxelPartUtility`, `MouseContextStruct`), 2,502 lines, repeated until nothing new was dead; fields that only held what `create(...)` returned keep the call. Enum values all live (each is iterated or named). Kept by the utility exception: the math library's matrix element getters and setters. The rule is in `CLAUDE.md` (Non-negotiables, Cleanup step 1) and this file (Decisions, step 3); the guides that named removed methods were corrected. |
| 225 | Editor core | Batch 11: the `tab`, `tool`, `shortcut`, `filemenu`, `layers`, `properties`, `info`, `command`, `stamp`, `transition`, `notelibrary`, `soundlibrary`, `sceneassets`, `materials`, `imageeditor`, `treeviewer` and `treeimpostor` pipelines (162 files) at zero lint findings, every line within 120 columns, every field, local and parameter named for its type (about 345, doubled words collapsed: `osWindowInstance`, not `osWindowWindowInstance`). 858 constants moved out of `EditorSetting` into sixteen new `<Pipeline>Setting` files beside the pipelines (Layers has none), one label per class in creation order; every info schema name is `InfoSetting`'s; the seven runtime context Settings with a pipeline's name (Materials, Sound Library, Note Library, Scene Assets, Properties, Image Editor, Tree Viewer) merged into those files and deleted; 13 constants nothing read removed. Every layout, schema, shortcut, command, stamp rig and transition key (98) is a `<CLASS>_KEY_*` setting; every number is named (rect slots and the new `RECT_COMPONENT_COUNT`, RGBA and the new `BGRA_*_OFFSET`, halves and texel centres, quad corners); stamp vectors read `EngineSetting.AXIS_KEYS` instead of the character view's axis names; schema diagnostics go through `describeSchema` and `describeField`. Dead code: 14 methods and 1 field removed, wide removals proved by compiling, and the engine and game pipelines rechecked clean. Structs: `ImageLayerStackStruct`, `CharacterPaintCanvasStruct` and `MaterialDocumentStruct` became Instances (`ImageLayerStackInstance`, `CharacterPaintCanvasInstance`, `MaterialDocumentInstance`); the rest are schema parse records, dock tree nodes, rows and drag records, kept. Field initializers moved into a constructor (`DockNodeStruct`); sections in the master order (nine classes reordered, the dock system's headers renamed). About 620 explanatory comments removed. Guides: new `EditorCorePipeline.md` (in the `CLAUDE.md` map), `ImageEditorPipeline.md`, `ImagePipeline.md`, `CharacterEditorPipeline.md`, `Editor.md`, `MusicPipeline.md` updated; owner's guide `docs/EditorCore.docx`. |
| 225 | Performance pass | Batch 11a, the owner's speed sweep over batches 1 to 11, measured with the benchmark and flight recordings of it and of a game run. Garbage: world generation fell from 83,207 to 251 bytes a chunk; sub-voxel wall lookups no longer build an array per call (871 MB over a benchmark run), settlement gathering keeps its layouts in two sorted lists instead of a tree map (89 MB), vehicle meshing reuses one scratch grid, item models and pockets build without temporary arrays and reserve their exact vertex count, shader tokens resolve from one index built at boot instead of a reflective lookup that threw per miss (260 MB of exceptions at startup), and each shader file is read once instead of once per shader that includes it. Repeated work: the vein lattice point is found once per block instead of once per vein, a globe sample reuses the face tangent of the last row and column, each settlement cell is folded once per gather instead of four times, a tree site's claim and felled checks share one gather, and the Shipwright's cargo check claims cells in the solid grid it already builds instead of a hash set. Output is exact: both benchmark checksums are unchanged. Times are within run-to-run noise (generation 38.5 ms a chunk before, 36.3 to 40.7 after; meshing 13.9 to 18.5 before, 14.0 to 15.9 after). Broken startups fixed: the game (wind used before it was made), the editor (a shader setting removed in delivery 223), worker jobs (the sync lock field the dead code re-audit removed), and the launcher's texture streaming, which now takes its viewer from the player each frame instead of reading the player itself. The shortcut claim feature nothing set any more was removed with its schema field. `DeadCode.py` counts a field named in a string as used (reflection). Performance joined every batch's steps (Decisions, Performance). Guides: `ShaderPipeline.md`, `GeometryPipeline.md`, `WorldPipeline.md`, `EntityPipeline.md`, `VehiclePipeline.md`, `Build.md`, `Shortcut.md`, `EditorCorePipeline.md`; owner's guide `docs/PerformancePass.docx`. |
| 226 | Editor tools | Batch 12: the `worldeditor`, `settlementplanner`, `layoutplanner`, `constructeditor`, `architecturebuilder`, `biomeplanner`, `cameraplanner`, `stylebuilder`, `shipviewer`, `itemeditor`, `dialoguetrainer`, `animationeditor` and `animationtreeeditor` pipelines at zero lint findings, every line within 120 columns, every field, local and parameter named for its type (489). First the two findings it carried: the launcher starts again (the geometry pipeline caches the air block's geometry type when a world binds its blocks, so an engine without a world reads none), and the benchmark gains a fixed camera flight over the starting world, timed per frame (median, 95th, 99th, longest, main-thread bytes a frame, collections; `Build.md`, Benchmark). 586 constants moved out of `EditorSetting` into thirteen new `<Pipeline>Setting` files beside the pipelines, one label per class in creation order; the thirteen runtime context Settings with a pipeline's name merged into them and deleted. Construct, architecture, layout and furnishing file keys name `WorldSetting` and `FurnishingSetting`; every number is named (axes, box slots, halves, range ends, cell centres, quad corners, the IK chain's posed links, a transition's node minimum). Dead code: 10 methods removed, the wide list over `application/bootstrap` proved live by compiling. Structs: `ConstructEditorPartStruct` became `ConstructEditorPartInstance`; the rest are palette rows, history steps, preview pieces and the Dialogue Trainer's list rows, kept. The enums in three `util/` folders moved to `worldeditor/`, `animationeditor/`, `animationtreeeditor/`. Field initializers moved into `create()`; about 615 explanatory comments removed, sections in the master order. Performance: the editor tools are off the game's frame path; status lines rebuild only when their revision moves and reuse one builder each, construct undo no longer copies the popped step twice, and the cell fill loop computes its bounds once. Guides: new `EditorToolsPipeline.md` (in the `CLAUDE.md` map), `Build.md`, `EngineCore.md`, `GeometryPipeline.md`, `DialoguePipeline.md`; owner's guide `docs/EditorTools.docx`. |
| 226 | Character editor | Batch 13: `charactereditorpipeline` at zero lint findings, every line within 120 columns, every field, local and parameter named for its type (about 1,075). 878 constants moved into a new `CharacterEditorSetting` beside the pipeline (the runtime context's `CharacterEditorSetting` merged in and deleted), one label per class in creation order after two shared labels (`Mesh Topology`, `UV Layout`); every glTF key and attribute name is a setting, and every number is named (new `EngineSetting` matrix slots `MATRIX4_TRANSLATION_OFFSET`, `MATRIX4_HOMOGENEOUS_OFFSET`, `MATRIX4_COLUMN_COUNT`, `MATRIX4_COLUMN_STRIDE`). The nine enums and `CharacterRegionStruct` moved from `util/` to `charactereditor/`, the two glTF Structs to `gltf/`. `CharacterGroomStruct` became `CharacterGroomInstance`; the static `CharacterRegionStruct.WHOLE` became a region `CharacterRegionBranch` builds (`CharacterEditorManager.getWholeRegion()`); the other Structs are records, scratch and hand-offs, kept. Shared code: `CharacterMeshUtility.addNewellEdge` replaces six face-normal copies, glTF node transforms use `Matrix4` and `Quaternion`, the private smoothsteps route to `CurveUtility`. Dead code: 14 methods and 7 fields removed. Its two findings: the skinned color, detail, mask mode and overlay indices are `GeometrySetting` settings the enums and the character shaders both read, and the 32 worn meshes were resaved with baked normals. About 1,340 explanatory comments removed, sections in the master order. Performance: the editor is off the game's frame path; the paint preview reads unpainted source images once until Save and reuses its bake lists. Guides: `CharacterEditorPipeline.md` (new Layout section, rewrapped to 120 columns), `GLTF.md`, `GeometryPipeline.md`; owner's guide `docs/CharacterEditorPipeline.docx`. |
| 226 | Recorder | Batch 14: `recorderpipeline` at zero lint findings, every line within 120 columns, every field, local and parameter named for its type (about 630). 531 constants moved out of `EditorSetting` into a new `RecorderSetting` beside the pipeline and the runtime context's `RecorderSetting` (128) merged in and deleted, one label per class in creation order (its tabs' constants under one label per runtime system), every constant after those it names; every recording file key is a `RECORDER_FILE_KEY_*` setting, the channel masks and the curve property lists moved out of the enums into settings, the Tools tab's 38 `RECORDER_KEY_*` actions moved from `ToolSetting` (`ToolCanvas` names `RecorderSetting`), and every number is named (YUV planes and shifts, overlay packing growth, clock text, lanes shown past the highest). Compatibility removed: a recording file must be version 4 with every part present (an unknown movement state, action or key mode fails the read instead of turning into the first), the first version's layers, the upgrade-and-resave on open and every `shiftTimes` that only it used are gone. `RecordingClipStruct` became `RecordingClipInstance`, made only by `RecordingTimelineBranch`; the takes and tracks are packed records, kept. Shared code: the recorder's smoothstep, Bezier handle thirds, Hermite weights and Euler angle formulas route to `CurveUtility` and `Quaternion`. Dead code: 7 methods removed. About 870 explanatory comments removed, sections in the master order, the music render named `renderToFile`. Performance: the recorder is off the game's frame path; its frame update reads the timeline span, the duration and the played channels once each and lays curves from the end of its queue. Its finding: sound streaming tiers decided not needed yet. Guides: new `RecorderPipeline.md` (in the `CLAUDE.md` map), `MusicPipeline.md`; owner's guide `docs/RecorderPipeline.docx`. |
| 226 | Game runtime | Batch 15: `application/runtime/` cut down to its three contexts (`RuntimeContext`, `BenchmarkContext` and `FlightBenchmarkContext`, `TrainerContext`), which only create, wire and forward. Its 105 feature classes moved into their home pipelines: player, input, NPC, speech bubble and placement preview systems into `entitypipeline`; the sky, squint, clouds, precipitation, wind lines and falling leaves into `weatherpipeline`; the grid, water, bubbles, waterfall spray, falling trees, structure table and bench, particles and both benchmark systems into `worldpipeline`; post processing (`postprocessingmanager/`) and screenshots into `renderpipeline`; the menu systems and the whole `menueventsmanager` (the game menus' branches) into `menupipeline`; inventory render into `itempipeline`; instrument and music into `musicpipeline`; ambience and listener into `soundpipeline`; shipwright and ship design into `shipwrightpipeline`; vitality into `progressionpipeline`; projectiles into `combatpipeline`; vehicles into `vehiclepipeline`; the trainer's talk into `dialoguepipeline` (its context forwards it the console). The 14 game menus naming their branches were re-encoded through the ARPG tool and verified. `RuntimeSetting` (939 constants) and `TrainerSetting` (38, now `TRAINER_*`) were split into ten pipeline Setting files, one label per class or feature after each pipeline's own, and deleted; 27 benchmark constants moved from `EngineSetting` to `WorldSetting`, so `EngineSetting` imports no pipeline Setting. A sound cue name both `SoundSetting` and `CombatSetting` held is `SOUND_CUE_DEFEAT_MENU`. Structs: the four menu sessions (`InventorySessionInstance`, `CharacterSessionInstance`, `CreatorSessionInstance`, `SettingsSessionInstance`) and `FBOStandInInstance` became Instances; the views, held items and particle pools are records and scratch, kept. Shared code: `TransformUtility.resolveClipW`, `resolveClipDirectionW` and `transformProjected` replace private projections; every number is named. Dead code: 5 methods, 6 constants and the debug surface shaders with their materials removed; the wide list is menu callbacks, live. About 480 explanatory comments removed, about 1,100 names brought to their types, field initializers moved into `create()`, sections in the master order, every line within 120 columns, zero lint findings. Performance: the frame systems allocate nothing on their frame paths and rebuild labels only on a revision change; benchmark checksums unchanged (`9cf3073ac9d93eb8`, `aec36587a00b2299`), flight median 295.7 ms after against 380.9 ms before (software rendering, the before run shared the machine; no slowdown). Guides: `MenuPipeline.md`, `RenderPipeline.md`, `WeatherPipeline.md`, `WorldPipeline.md`, `EntityPipeline.md`, `ItemPipeline.md`, `CombatPipeline.md`, `VehiclePipeline.md`, `SoundPipeline.md`, `MusicPipeline.md`, `DialoguePipeline.md`, `ProgressionPipeline.md`, `Build.md`, `EngineCore.md`; owner's guide `docs/GameRuntime.docx`. |
