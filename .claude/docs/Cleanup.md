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
| 5b | Render follow-ups | The retained draw path in `renderpipeline` with the world's chunk and macro render systems as its first users; the sea-state noise baked for `OceanWaveUtility` and `OceanSurface.glsl` (Open findings) | small | Done (224) |
| 6 | World: settlements and constructs | `worldpipeline`: `architecture*`, `construct*`, `constructdraft*`, `layout*`, `road*`, `settlement*`, `worlditem*`, `awaylife*`; `furnishingpipeline`, `lootpipeline`; the `util` files left | 26k | Done (224) |
| 7 | Entities | `entitypipeline` | 30k | Done (224) |
| 8 | Gameplay | `physicspipeline`, `combatpipeline`, `progressionpipeline`, `craftingpipeline`, `itempipeline`, `contentpipeline`, `brushpipeline`, `calendarpipeline`, `weatherpipeline` | 31k | Done (224) |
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
  pipeline Setting classes into `engine/root`: Vehicle `VEHICLE_QUAD_INT_STRIDE` and Shipwright
  `SHIP_DESIGN_STATUS_LAYER_FULL`, `IMAGE_FILE_EXTENSION` and the breeze and gale winds from Weather's
  `DEFAULT_SEASON_BASE_WIND_SPEED` (batch 9), and World `STARTING_WORLD` under Benchmark (batch 15). The import goes when the last of them moves out.
- **Constants read by later pipelines (each batch named).** Some moved constants are read only outside their new
  home: post-processing uniforms by `settingspipeline`, SSAO sizes by `application/runtime`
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
- **Static draws onto the retained path (every batch).** Batch 5b added retained draws (`RenderPipeline.md`): a
  static draw is a `RetainedCallInstance` made once with its model and pushed only when visible. The world's chunk,
  mega, tree and macro draws and the distant sea use it. Each batch moves its own static draws onto it: world items
  and settlement pieces (batch 6: none needed, items draw instanced per type and pieces are chunk blocks),
  characters (batch 7: none, every body moves and is pushed per frame through `EntityRenderSystem`), gameplay
  (batch 8: none, its one drawer is `ProjectileRenderSystem` and projectiles move), parked
  vehicles and ship hulls (batch 9), editor previews that hold still (11 to
  14), the runtime systems' fixed passes (15 to 17). Moving things (entities, projectiles, falling trees, menus) stay
  on the per-frame path. `TreeImpostorRenderSystem` draws instanced composite buffers and needs none.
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
- **GLSL mirrors of Java enums (batch 13).** `CharacterAppearance.glsl` numbers its colors, details and mask
  modes in the order of the Java enums `SkinnedColor`, `SkinnedDetail` and `SkinnedMaskMode`, and its
  `CHARACTER_OVERLAY_COUNT` (12) counts their overlays. `ENGINE_` tokens read only `EngineSetting` fields, so when
  the character pipeline is cleaned its counts and ordinals become `EngineSetting` ints the enums and the GLSL both
  read. Batch 7 left them: the enums live in `geometrypipeline/skinnedbuffer` and the character editor is their
  heaviest user.
- **Packers' literals (batch 9).** The GLSL now unpacks every packed vertex and UBO through `ENGINE_`
  tokens, but some Java packers still write with their own numbers (the tree and vehicle mesh packers): each batch
  moves its packer onto the same `EngineSetting` fields. Batch 8 did `ItemRotationBufferSystem`.
- **Unused debug shaders (batch 15).** `debug/DebugSurfaceShader` and `debug/DebugSurfaceUVShader` are named only by
  their materials, which nothing loads; the runtime batch decides whether a debug view uses them or they go.
- **Parameters (every batch).** `SyntaxLint`'s N02 checks fields and locals only; the rule covers parameters too.
  Batch 2 renamed its own (348), batch 6 its own (424), batch 7 its own (446), batch 8 its own (380); batch 1's folders still hold about 150 (`WindowInstance window` in 96 places). Each
  batch renames its own parameters by hand; batch 1's are picked up by whichever batch next edits the file.
- **Constants moved home (batches 9, 10).** Batch 2 moved 165 constants out of the rendering headers into
  the pipeline that alone uses them, keeping their labels, appended at the end of its header: Entity 42 (sorted in
  batch 7), Weather 77, Calendar 22 and Item 1 (moved with their sections in batch 8), World 16 (sorted in batch 4),
  Geometry 3, and one each to Vehicle, Menu, Animation and Shipwright. Each batch sorts them under its header in class
  order.
- **Uniform names filed under Entity (batch 10).** About fifty shader uniform and UBO names sat under Entity's
  Character Preview label. Batch 7 sent each to its reader: camera, bone palette and FBO pass names to `RenderSetting`,
  sprite names to `ShaderSetting`, block, grid, macro and world shape names to `WorldSetting`, and the rest to the
  unmoved `EngineSetting` sections as new labels (Calendar `Clock Buffer`, Weather `Weather Map Buffer`, Menu `Font`
  and `Menu Render`, Item `Item Rotation Buffer`, Physics `Facing` and `Flight`, Internal `User Settings` and `Natural
  Noise`). Each batch takes its own along when it moves its section out; batch 8 took Calendar, Weather, Item and
  Physics.
- **Constants still under rendering headers (batches 15, 16).** Used outside any one pipeline, so left where they
  are (batch 8 moved the brush tips into `BrushSetting`): the post-processing uniforms under Render (15, `settingspipeline`), and the camera limits and a few shared
  values (`CAMERA_NEAR_PLANE`, `CAMERA_FAR_PLANE`, `CAMERA_*_FOV_DEGREES`, `TRIANGLE_INDEX_COUNT`,
  `DEGREES_PER_FULL_ROTATION`, `MESH_VERT_LIMIT`, `UNIFORM_TEXTURE_ANISOTROPY`, `IMAGE_LAYER_BACKGROUND`) used by
  runtime or editor code: the runtime batches move each to the context Setting that alone uses it, or keep it in
  `EngineSetting` when shared. `TEXTURE_SINGLE_SAMPLER_COUNT` is used by nothing but another constant.
- **Shared math (each batch).** `CurveUtility.smoothstep` and `RandomUtility.xorshift` are the engine's one
  smoothstep and one xorshift. Private copies remain in `RecordingSampleUtility` (batch 14) and in
  `SeamlessAxisNoiseUtility`'s inline blends (batch 1's folder: whichever batch next edits `engine/`); batch 8 routed
  `SkyColorUtility` (its callers in the map, shader bake and runtime included), the brush, ledge, calendar, weather
  and precipitation copies, and `BrushThumbnailBranch`'s xorshift through them. Batch 5 added `CurveUtility.smoothstepClamped`
  and `cubicBSplineWeight`, `RandomUtility.mix64` and `toUnitFloat`, and `PackedColorUtility.parseHexColor`. Batch 7
  added `CurveUtility.hermite` and `TransformUtility.transformPoint`, `transformDirection` and `getTranslation`; other
  code that reads `Matrix4.val` slots by number moves onto them as its batch comes up. Batch 8 added
  `CurveUtility.smoothstepClamped(double)` and moved `ProjectileLandingBranch` onto `transformDirection`.
- **Structs (batch 2 review).** Rendering's Structs are frame pools, thread hand-offs, bootstrap parse records or the
  uniform family, which the chain cannot hold (`RenderCallStruct`, `RenderBatchStruct`, `TextureLoadStruct`,
  `ShaderSourceStruct`, ...), so they stay. Two hold data a manager hands out and are worth a look when their users
  are cleaned: `FBOStandInStruct` (batch 15, the recorder and photo mode set stand-ins) and `ImageLayerStackStruct`
  (batch 11, the Image Editor), each a candidate Instance.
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
  `constructor()` (sky colour, weather map buffer, weather pattern, clock and wind instances). Other folders still hold
  some; each batch moves its own.

## Lint baseline

`SyntaxLint.py` over `core/src/java` and `lwjgl3/src/java` at delivery 217 found 34,101 findings. `--fix` clears the
blank-line and header ones (about 6,900) without changing any code. What is left, by code: C03 11,971 explanatory
comments; N02 5,778 names; K01 5,624 numbers; K02 3,418 strings; H05 247 sections out of order; C04 101 trailing
comments; C01 and C02 36 extra block comments; H04 8 duplicated sections; G01 and G02 6 hot-path allocations. The
heaviest areas: `worldpipeline` 4,176, `charactereditorpipeline` 2,398, `engine/util` 2,285, `entitypipeline` 1,916,
`recorderpipeline` 1,434, `shipwrightpipeline` 1,336.

## Done

Batches 5b to 8 were built as four deliveries and shipped together as one, delivery 224 (the four rows
marked 224 below); the next delivery is 225.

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
