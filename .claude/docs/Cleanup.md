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
| 2 | Rendering | `shaderpipeline`, `renderpipeline`, `lightingpipeline`, `imagepipeline` | 21k | Done (219) |
| 2b | Shaders | every shader under `assets/shaders/` (233 files, 14.8k lines of GLSL at delivery 218) | 15k | Done (219) |
| 3 | Geometry | `geometrypipeline`, `animationpipeline`, and the meshers moved in from other pipelines (Open findings, Mesh) | 19k | Done (220) |
| 4 | World: streaming and blocks | `worldpipeline`: `world*`, `grid*`, `gridslot`, `chunk`, `subchunk`, `macrochunk`, `megachunk`, `*streammanager`, `block*`, `covering*`, `worldtickmanager`, `worldspawn`, `worldrendermanager`, `liquidmanager`; `oceanpipeline`; the `worldpipeline/util` files they use | 24k | Done (223) |
| 5 | World: generation | `worldpipeline`: `worldgenerationmanager`, `biome*`, `cavebiome*`, `river*`, `tree*`; `mappipeline`; their `util` files | 28k | Done (223) |
| 5a | Application layout (owner's order) | `application/benchmark/` and `application/trainer/` move out of `application/`, which holds only `kernel/`, `bootstrap/` and `runtime/`: each part goes to its home (pipelines under `bootstrap/`, contexts under `runtime/`), every caller, launcher entry and doc updated | small | Done (223) |
| 5b | Render follow-ups | The retained draw path in `renderpipeline` with the world's chunk and macro render systems as its first users; the sea-state noise baked for `OceanWaveUtility` and `OceanSurface.glsl` (Open findings) | small | Not started |
| 6 | World: settlements and constructs | `worldpipeline`: `architecture*`, `construct*`, `constructdraft*`, `layout*`, `road*`, `settlement*`, `worlditem*`, `awaylife*`; `furnishingpipeline`, `lootpipeline`; the `util` files left | 26k | Not started |
| 7 | Entities | `entitypipeline` | 30k | Not started |
| 8 | Gameplay | `physicspipeline`, `combatpipeline`, `progressionpipeline`, `craftingpipeline`, `itempipeline`, `contentpipeline`, `brushpipeline`, `calendarpipeline`, `weatherpipeline` | 31k | Not started |
| 9 | Vehicles | `vehiclepipeline`, `shipwrightpipeline` | 25k | Not started |
| 10 | Sound, dialogue, saves, menus | `soundpipeline`, `musicpipeline`, `dialoguepipeline`, `savepipeline`, `menupipeline` | 32k | Not started |
| 11 | Editor core | `editor/bootstrap/`: `tab`, `tool`, `shortcut`, `filemenu`, `layers`, `properties`, `info`, `command`, `stamp`, `transition`, `notelibrary`, `soundlibrary`, `sceneassets`, `materials`, `imageeditor`, `treeviewer`, `treeimpostor` pipelines | 25k | Not started |
| 12 | Editor tools | `editor/bootstrap/`: `worldeditor`, `settlementplanner`, `layoutplanner`, `constructeditor`, `architecturebuilder`, `biomeplanner`, `cameraplanner`, `stylebuilder`, `shipviewer`, `itemeditor`, `dialoguetrainer`, `animationeditor`, `animationtreeeditor` pipelines | 19k | Not started |
| 13 | Character editor | `editor/bootstrap/charactereditorpipeline` | 34k | Not started |
| 14 | Recorder | `editor/bootstrap/recorderpipeline` | 19k | Not started |
| 15 | Game runtime | `application/runtime/` (all, the `benchmark/` and `trainer/` contexts included) | 23k | Not started |
| 16 | Editor runtime A | `editor/runtime/` top level (`EditorSetting`, the window contexts), `menueventsmanager`, `dev`, `charactereditor`, `characterview` | 28k | Not started |
| 17 | Editor runtime B | every other folder under `editor/runtime/` | 22k | Not started |

Runtime batches (15 to 17) cut runtime code down to creating, wiring and forwarding: any feature found there moves
into its pipeline.

## Decisions every batch follows

- **`// Base \\` is now `// Internal \\`**, and `// Constructors \\` is `// Constructor \\`. `SyntaxLint --fix`
  renames them.
- **Each pipeline gets its own Setting class (owner's decision, delivery 222).** A batch moves its pipeline's section
  out of `EngineSetting` into `<Pipeline>Setting` beside `<Pipeline>Pipeline.java`, labels in class order, rewrites
  every reader, and adds the class to `ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`. The OpenGL and OpenAL values, what
  `engine/` reads and values with no owning pipeline stay in `EngineSetting` (`.claude/docs/Engine.md`, Constants).
  Every literal in the batch's code moves into the right file. The explanations the old long labels carried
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

Found at delivery 217, before any batch, and updated by each batch since. Each goes to the batch named.

- **Settings left in `EngineSetting` (each batch named).** Unmoved sections still name moved constants and so import
  pipeline Setting classes into `engine/root`: Physics `STEP_UP_HEIGHT_BLOCKS` (batch 8), Vehicle
  `VEHICLE_QUAD_INT_STRIDE` and Shipwright `SHIP_DESIGN_STATUS_LAYER_FULL`, `IMAGE_FILE_EXTENSION` (batch 9), Entity
  `ENCODED_ORIENTATION_COUNT` (batch 7) and World `STARTING_WORLD` under Benchmark (batch 15). The import goes when the last of them moves out.
- **Constants read by later pipelines (each batch named).** Some moved constants are read only outside their new
  home: rig springs, colliders, face animation and blend values by `entitypipeline` (batch 7), brush values by
  `brushpipeline` (batch 8), post-processing uniforms by `settingspipeline`, SSAO sizes by `application/runtime`
  (batch 15). Each batch decides whether its code moves home or the
  constant moves to it.
- **Batch 1 lines over 120 columns.** `engine/assets/atlas/AtlasUtility.java` (7) and
  `engine/root/SyncContainerPackage.java` (1) predate the column rule; the next pass through `engine/` wraps them.
- **Streaming (batch 10).** Only textures stream (`TextureStreamBranch`). Sounds (114 MB, batch 10) are the first
  assets large enough to lift that pattern (users registering with where they are, budgeted loads and evictions on the
  thread pipeline) into a shared path. Batch 5 assessed the tree impostors (16 MB): each species' impostor (about
  0.7 MB) loads with its species on request and is the far stage of every tree of it, needed across the whole macro
  range, so it has no distance tier to drop; it now frees its CPU copy once uploaded instead. Batch 3 measured the authored meshes at 6.7 MB, loaded on request, and the world's generated geometry already
  streams with its chunks, so meshes had nothing to gain from it yet.
- **Retained draws (batch 5b).** Not reached in batches 4 or 5: it is render pipeline work whose first users are batch 4's
  world render systems, so it has its own batch. Every draw is pushed into the render queue and sorted again every frame, chunks that
  have not changed included. The render pipeline gains a retained path, as Unreal caches its static mesh draw commands:
  a static draw registers once into a list kept sorted by target, depth band and material, and only what moves pushes
  per frame. The world's chunk and macro render systems use it first; every later batch moves its static draws onto
  it. The feature render systems stay their pipelines' bridges (owner's decision, delivery 220: class location costs
  nothing at run time, and skipping the queue would lose its batching).
- **Benchmark and trainer features (batch 15).** Batch 5a moved the two contexts under `application/runtime/` as they
  were. Their systems are features, not wiring: `StreamBenchmarkSystem` (times generation and meshing over a fixed
  corpus) and `TrainerTalkSystem` (console practice talks, beside the editor's dialogue trainer pipeline) move into
  pipelines when batch 15 cuts the runtime down, the talk logic into `dialoguepipeline`.
- **Editor mesh builders (batches 16 and 17).** The editor's runtime systems build their own preview meshes
  (`UVEditorRenderSystem`, `MaterialViewerRenderSystem`, `ItemEditorRenderSystem`, `CharacterEditorOverlaySystem`,
  `VoxelPreviewSystem`); each moves its mesh building into the geometry pipeline as a branch, keeping only its draw.
- **Rigged mesh normals (batch 13).** 32 of the 40 rigged meshes carry no baked `normals` and compute them at load;
  the character editor batch resaves them so every one loads without the work.
- **Variables not named for their type:** 5,778 at delivery 217 (`EntityInstance player`, `WindowInstance window`,
  `RiggedMeshStruct mesh`, ...). Each batch renames its own.
- **Constants in logic:** 5,624 numbers and 3,418 name, key or path strings at delivery 217. Each batch moves its own.
- **GLSL mirrors of Java enums (batches 7 and 13).** `CharacterAppearance.glsl` numbers its colors, details and mask
  modes in the order of the Java enums `SkinnedColor`, `SkinnedDetail` and `SkinnedMaskMode`, and its
  `CHARACTER_OVERLAY_COUNT` (12) counts their overlays. `ENGINE_` tokens read only `EngineSetting` fields, so when
  the character pipeline is cleaned its counts and ordinals become `EngineSetting` ints the enums and the GLSL both
  read.
- **Packers' literals (batches 8, 9).** The GLSL now unpacks every packed vertex and UBO through `ENGINE_`
  tokens, but some Java packers still write with their own numbers (`ItemRotationBufferSystem`,
  the tree and vehicle mesh packers): each batch moves its packer onto the same `EngineSetting` fields.
- **Unused debug shaders (batch 15).** `debug/DebugSurfaceShader` and `debug/DebugSurfaceUVShader` are named only by
  their materials, which nothing loads; the runtime batch decides whether a debug view uses them or they go.
- **Parameters (every batch).** `SyntaxLint`'s N02 checks fields and locals only; the rule covers parameters too.
  Batch 2 renamed its own (348); batch 1's folders still hold about 150 (`WindowInstance window` in 96 places). Each
  batch renames its own parameters by hand; batch 1's are picked up by whichever batch next edits the file.
- **Constants moved home (batches 7, 8, 9, 10).** Batch 2 moved 165 constants out of the rendering headers into
  the pipeline that alone uses them, keeping their labels, appended at the end of its header: Entity 42 (camera shake,
  camera zoom, character preview, placement preview), Weather 77 (sky), Calendar 22 (celestial), World 16 (sorted in
  batch 4), Geometry 3, and one each to Item, Vehicle, Menu, Animation and Shipwright. Each batch sorts them under
  its header in class order.
- **Constants still under rendering headers (batches 8, 15, 16).** Used outside any one pipeline, so left where they
  are: the brush tips under Image's Images And Brushes (23, `brushpipeline`, batch 8: move them under a `// Brush \`
  header), the post-processing uniforms under Render (15, `settingspipeline`), and the camera limits and a few shared
  values (`CAMERA_NEAR_PLANE`, `CAMERA_FAR_PLANE`, `CAMERA_*_FOV_DEGREES`, `TRIANGLE_INDEX_COUNT`,
  `DEGREES_PER_FULL_ROTATION`, `MESH_VERT_LIMIT`, `UNIFORM_TEXTURE_ANISOTROPY`, `IMAGE_LAYER_BACKGROUND`) used by
  runtime or editor code: the runtime batches move each to the context Setting that alone uses it, or keep it in
  `EngineSetting` when shared. `TEXTURE_SINGLE_SAMPLER_COUNT` is used by nothing but another constant.
- **Shared math (each batch).** `CurveUtility.smoothstep` and `RandomUtility.xorshift` are the engine's one
  smoothstep and one xorshift. Private copies remain in `RecordingSampleUtility`,
  `AnimationStateHandle` (batch 7), `SkyColorUtility` (the two-edge form, also read by the map's shading) and
  `BrushThumbnailBranch` (xorshift): each batch routes its own through them. Batch 5 added `CurveUtility.smoothstepClamped`
  and `cubicBSplineWeight`, `RandomUtility.mix64` and `toUnitFloat`, and `PackedColorUtility.parseHexColor`.
- **Structs (batch 2 review).** Rendering's Structs are frame pools, thread hand-offs, bootstrap parse records or the
  uniform family, which the chain cannot hold (`RenderCallStruct`, `RenderBatchStruct`, `TextureLoadStruct`,
  `ShaderSourceStruct`, ...), so they stay. Two hold data a manager hands out and are worth a look when their users
  are cleaned: `FBOStandInStruct` (batch 15, the recorder and photo mode set stand-ins) and `ImageLayerStackStruct`
  (batch 11, the Image Editor), each a candidate Instance.
- **World labels for batch 6.** `WorldSetting` is sorted by first reader across the whole world pipeline, so the
  settlement and construct constants already sit under their classes' labels; batch 6 reviews them, removes what its
  cleanup leaves unread and moves its notes out of `SettingNotes.md` (batch 5 did the same for generation). Batch 6
  also takes `ConstructPlacementUtility`, `RoadPathUtility` and `WorldPlacementArpgUtility` from `worldpipeline/util`.
- **Sub-block format.** The sub-block masks and octant shifts stay in `GeometrySetting` and `EngineSetting`: the
  format is the mesher's, and the world names the owner's class (decided in batch 4).
- **Sea noise (batch 5b).** The ocean's sea-state noise is computed on both the CPU (`OceanWaveUtility`) and the GPU
  (`OceanSurface.glsl`) with the same integer noise; a baked periodic noise map read by both would save the work, and
  must change both sides at once.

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
| 219 | Rendering and shaders | Batch 2: its folders at zero lint findings, every line within 120 columns, every parameter named for its type. Literals moved to `EngineSetting` (shader, UBO, material, sprite, pass, FBO and photo filter keys, GLSL tokens and precompiled patterns) under a label for each class that reads them, and constants other pipelines alone use moved to them. FBO files must hold an `fbos` array; the format `DEPTH24` is `DEPTH32F` (what it always made) in `FBOs.arpg` and its schema, and an unknown format fails at load. FBO files are read once. Material uniforms take only `value`; a material's source UBOs are one shared array, not a per-batch copy (three batch caches removed), which also fixed an array uniform built as the wrong element type. Sprite companions are read once. `CurveUtility.smoothstep` and the new `RandomUtility.xorshift` added. Explanatory comments removed, sections in the master order (`FBORenderSystem` regrouped). Guides: `.claude/docs/ShaderPipeline.md`, `RenderPipeline.md`, `LightingPipeline.md`, `ImagePipeline.md`, `docs/Rendering.docx`. Batch 2b: every shader file has one paragraph at its top and no other comments, 4-space indents and 120 columns. Every value has one source: engine constants shared with Java are `ENGINE_<NAME>` tokens injected from `EngineSetting` by `ShaderSettingUtility` (UBO array counts name their setting too), look values are named consts in the file that owns them, and values several shaders use live once in a shared include (`Angles`, `FaceDirection`, `PackedColor`, `OrderedDither`, `Luma`, `RotatedGrid`, `ScreenPass`, `MaterialSpecular`'s reflectance and specular power, the moon tint, the calm-wind heading, the tile alpha cutoff, the cloud sun visibility). Repeated code moved into includes, among them eight new editor includes (`GlobeFace`, `GlobeView`, `BrushTip`, `WorldMapOverlay`, `MarkerShape`, `CanvasBackdrop`, `OverlayLine`, `ViewerLight`, which replaced `TreeViewerLight`), and identical stage files collapsed into shared `util/` stages (13 files deleted). A missing include now fails loudly. The vitality shader's `noise3`, a reserved GLSL name, became the shared value noise. All 148 stages compile clean. 238 files, 12.9k lines. Guides: `.claude/docs/ShaderPipeline.md` (Shaders, Traps), `Engine.md` (shader values), `docs/Rendering.docx` (a shaders chapter). |
| 220 | Geometry | Batch 3: its folders at zero lint findings, every line within 120 columns, every parameter named for its type. Every mesher now lives in the geometry pipeline: painted items (`PaintedMeshBranch`), vehicles (`VehicleMeshBranch`), distant terrain (`MacroMeshBranch`), trees (`TreeShapeMeshBranch` and the tree mesh utilities) and the built-in shapes (`PrimitiveMeshBranch`); `RigMathUtility` became the math library's `TransformUtility`, beside the new `NormalUtility`. The old quad-entry mesh layout, its upgrade path, the item quad import and the ARPG tool's `compact` command are gone (every shipped mesh was already in the current layout). Literals moved to `EngineSetting` (mesh, rig, sub-voxel and variant file keys, the rigged vertex slots, sub-voxel face tables, tree edge and hider layouts, rig IK and bone slider values), the rig and slider values moved home from Entity. Tree meshing and the sub-voxel raycast allocate nothing (scratch on their containers and hit record); a packet merge checks its source before reading it. Structs and async containers moved out of `util/`. Explanatory comments removed, sections in the master order. Guides: `.claude/docs/GeometryPipeline.md`, `AnimationPipeline.md`, `docs/GeometryPipeline.docx`; the Geometry and Animation notes left `SettingNotes.md`. |
| 221 | Docs condensed | The instructions were rewritten as a compact map: `CLAUDE.md`, `Engine.md`, `Syntax.md` and `Performance.md` stay always loaded (about 28,000 words down to 4,500) and every other guide loads on demand. `Editor.md` split into `Editor.md` (shared rules), `EditorWorld.md`, `EditorMedia.md` and `EditorAssets.md`; the construct, layout, drafting table and builder's bench design moved to `World.md`. Batch 3's borrowed constants replaced: the rigged mesh vertex table's size and hash shift and the sub-cell side step now have their own settings. |
| 222 | Settings by pipeline | Geometry, animation, shader, render, image and lighting constants moved out of `EngineSetting` into `GeometrySetting`, `AnimationSetting`, `ShaderSetting`, `RenderSetting`, `ImageSetting` and `LightingSetting` beside their pipelines, and every reader (195 files) now names them there. The OpenGL values from those sections joined `EngineSetting`'s OpenGL group; the camera limits and the curve and slerp tuning stay in `EngineSetting` because `engine/` reads them; the luminance weights and degrees in a turn are shared values there. Shader tokens resolve across every listed Setting class and fail on a name two classes hold. A few mislabelled groups were renamed. Batches 12 and 14, wrongly marked done in 220, are back to not started. |
| 223 | World streaming and blocks | Delivered with batches 5 and 5a in one combined delivery. Batch 4: its folders at zero lint findings, every line within 120 columns, every parameter named for its type. The World and Ocean sections of `EngineSetting` moved into `WorldSetting` and `OceanSetting` (both in the shader token list), sorted under one label per class in creation order by first reader, five unused constants removed; the tree LOD defaults the settings read moved to `EngineSetting`'s User Settings, and shared values joined it (turn and half values, half chunk sizes, the world height in blocks, the sub-block axis shifts). Alias constants on the world utilities removed and every caller names the one source. `QueueInstance` takes its budgets as constructor arguments instead of reading the world's settings. The chunk and mega stage tables link their stages without strings. Block, covering and world files are read through `ArpgUtility` with every key a setting; the block face axis modes reach `TiledSampling.glsl` as tokens. Private smoothstep, clamp and two-pi copies routed to the shared ones (`CurveUtility.smoothstep`, `smootherstep`), `FRUSTUM_TWO_PI` deleted, `LIQUID_FALL_FEET_INITIAL` (a capacity, not feet) renamed `LIQUID_FALL_FOOT_CAPACITY_INITIAL`. Grids cache their half and radius render reach. Structs reviewed, all kept (Guide, Structs kept). Explanatory comments removed, sections in the master order. Guides: `.claude/docs/WorldPipeline.md`, `OceanPipeline.md`, `docs/WorldPipeline.docx`; the batch's World notes left `SettingNotes.md`. |
| 223 | World generation and map | Batch 5: its folders at zero lint findings, every line within 120 columns, every parameter named for its type. Every biome, cave biome, tree and impostor file key (173) is a `WorldSetting` constant; the map's section of `EngineSetting` moved into a new `MapSetting` (in the shader token list), and 86 class constants moved into `WorldSetting` and `MapSetting` with aliases inlined, both re-sorted by first reader. Every remaining number is named: bilinear corners, globe faces, river smoothing shares, quadtree children, box slots (`BOX_MIN_*`, `BOX_MAX_*`), RGBA offsets, and new shared `EngineSetting` values (`RANGE_ENDS`, `POINTS_PER_SEGMENT`, the quarter-turn cosine and sine tables, the bit-set word shift and mask). Shared math joined the engine: `CurveUtility.smoothstepClamped` and `cubicBSplineWeight`, `RandomUtility.mix64` and `toUnitFloat`, `PackedColorUtility.parseHexColor`, replacing private copies; globe turns are table lookups instead of switches; cell keys use `Coordinate2Long.pack`; colour channels use `PackedColorUtility`. The `fail(...)` helpers became plain exceptions. Tree impostors release their CPU atlases after upload (up to 16 MB). Structs reviewed, all kept (Guide, Structs kept). Explanatory comments removed, sections in the master order. Guides: `.claude/docs/WorldPipeline.md` (generation sections), new `MapPipeline.md`, `docs/WorldPipeline.docx`; the generation and map notes left `SettingNotes.md`. Retained draws and the sea noise bake re-filed to batch 5b. |
| 223 | Application layout | Batch 5a: `application/` now holds only `kernel/`, `bootstrap/` and `runtime/`. The benchmark and trainer contexts, each a separate run mode with its own engine and hidden window, moved to `application/runtime/benchmark/` (`BenchmarkContext`, `stream/StreamBenchmarkSystem`) and `application/runtime/trainer/` (`TrainerContext`, `TrainerSetting`, `talk/TrainerTalkSystem`), one folder per context as the editor's contexts are; `BenchmarkEngine`, `TrainerEngine` and the guides follow. No code changed beyond packages and imports; their cleanup is batch 15's. |
