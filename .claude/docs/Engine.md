# Engine Rules

The class roles, layout, lifecycle, settings, registry and conventions every Java change follows. Read it before
writing or changing any Java code. `.claude/CLAUDE.md` still applies in full.

---

- **Class roles are encoded in the name.** Use the correct base class and suffix:
  `*Pipeline` (PipelinePackage), `*Manager` (ManagerPackage), `*Branch` (BranchPackage), `*System`
  (SystemPackage), `*Context` (ContextPackage), `*Loader` (LoaderPackage), `*Builder` (BuilderPackage),
  `*Handle` (HandlePackage), `*Instance` (InstancePackage), `*Data` (DataPackage), `*Struct` (StructPackage),
  `*Utility` (EngineUtility, all static), `*Assembly` (AssemblyPackage), `*Setting` (plain constants class).
- **Naming follows standard Java conventions** for code and assets alike: folders and packages all lowercase,
  files PascalCase (`SeasonManager.java`, `Spring.arpg`, `FBOs.arpg`; acronyms stay upper case; a texture's
  variant follows one underscore, `Skin_A.png`). A file's name is its resource name, so references in data must
  match its case exactly. Rename a file's case with `git mv` or through a temporary name, never a direct
  case-only rename on Windows, which git does not record.
- **Folder layout mirrors the pipeline.** `xpipeline/XPipeline.java`, `xpipeline/xmanager/` (manager, loader,
  builder, branches, systems), `xpipeline/x/` (handle, data, instance, structs).
- **Sources are split by language.** Java lives under `core/src/java/` and `lwjgl3/src/java/`, each package path
  below its root unchanged.
- **C exists only as kernels behind `KernelPipeline`.** Stateless functions under `core/src/c/`, mirroring the Java
  folder that calls them and called only through `KernelManager.invoke` (see `.claude/docs/Kernel.md`).
- **Lifecycle is enforced.** Register systems in `create()`, resolve dependencies in `get()`. Never construct
  systems, handles, or instances with `new`; use `create(Class)`. Data and Struct objects may use constructors.
- **Handles wrap Data.** A Handle takes its Data through `constructor(...)` and delegates accessors to it.
- **All constants live in a settings file.** No magic numbers, hard-coded strings, or hard-coded paths in logic.
  - `EngineSetting` holds every constant the engine itself needs or shares across contexts.
  - A context may own its own `<Name>Setting` class, placed beside the context (e.g. `RuntimeSetting` next to
    `RuntimeContext`), for constants only that context uses and the engine does not need to define.
  - Editor-only constants go in `EditorSetting`.
  - Setting classes are plain `public static final` holders with a short class comment and `//` group labels.
  - Put each constant in exactly one settings file. If more than one context needs it, it belongs in
    `EngineSetting`.
- **Data-driven content** lives in `.arpg` files and goes through the Loader/Builder pattern, with every read,
  write and validation routed through `ArpgUtility` (see `.claude/docs/ARPG.md`). There is no Gson and no JSON
  library; never add one.
- **Registry IDs are assigned, never hashed.** A manager owns a `name2ID` map (`RegistryUtility.createNameIndex()`)
  and an `ID2Handle` `ObjectArrayList` palette (`RegistryUtility.createPalette()`, slot 0 reserved as the sentinel).
  IDs come only from `RegistryUtility.registerID` / `registerHandle`, in registration order, at load time (bootstrap
  batch or on-demand request; never at scan, never eagerly). Builders get their ID from the manager's
  `registerXName(name)`; lookups go through `RegistryUtility.getHandle`. Resolve a name once, cache the int ID, and
  index by ID afterwards. Names are the only uniqueness requirement; a duplicate name is an error. IDs differ between
  runs, so never persist an ID (saves store names) and never seed anything with one: world generation salts its
  noise with `RegistryUtility.toNameSeed(name)`. Items keep their index in the upper 16 bits (`ItemRegistryUtility`).
- **One world, many players.** The game has one world to a computer (perhaps a second for multiplayer, kept apart);
  a save is a player within that world. What belongs to the world (cells changed after generation, structures players
  stood) is kept once per world under `Saves/Worlds/<World>/`, shared by every character, never in a character's save.
- **Every save goes through the save pipeline.** `SaveManager` (`application.bootstrap.savepipeline`) owns what is
  written to and read from `Saves/`, a branch to each kind (`PlayerSaveBranch`, `ChunkEditBranch`,
  `PlacementSaveBranch`, `LibrarySaveBranch`); other systems call it, never a file of their own under `Saves/`. The
  libraries a player keeps (`SaveLibrary`: ships, structures, designs) are listed, read, written and deleted through
  `SaveManager.listLibrary` and its `*LibraryEntry` methods; files of other kinds a library keeps beside its entries
  (a design's picture and bake) go into the folder `resolveLibraryDirectory` names. Cells changed after
  generation are recorded through `SaveManager.recordCell` by `BlockPlacementSystem`, kept by name in canonical chunk
  axes in region files of `CHUNK_EDIT_REGION_CHUNKS` square, laid back over every chunk generated
  (`SaveManager.applyEdits`, `GenerationBranch`) and written whenever a character is saved. What generation stood in
  each changed cell is kept as it is overwritten, so `BlockPlacementSystem.restoreCell` gives a cell back as it was
  built and the saves forget it; villagers mend their own village's buildings that way (`NpcRepairBranch`, the
  `REPAIR` mind), never a structure a player stood or the world's own placements.
- **No raw `Thread` usage.** Async work goes through the thread pipeline.
- **Errors use `throwException(...)`** with a clear, specific message. Logging uses the `UtilityPackage` helpers.
- **Collections** use fastutil (`Object2ObjectOpenHashMap`, `ObjectArrayList`, `Int2ObjectOpenHashMap`, etc.),
  matching surrounding code. Name maps `key2Value` (e.g. `calendarName2CalendarHandle`).
- **Editor viewports share one camera.** Every 3D editor viewport creates `ViewCameraSystem`
  (`editor.runtime.viewcamera`), and its context implements `ViewCameraProvider`, naming the `ViewCameraSubject` it
  frames (shown, centre, bounding radius). Left drag orbits, right drag pans, the wheel zooms. A tool takes a click
  only when it acts on something and claims it (`EditorInputSystem.claim` / `takeClick`); the camera reads input in
  `lateUpdate` and drags only on unclaimed presses. The one exception is a globe world's globe in the World Editor and the
  World Map, an anchored subject (`ViewCameraSubject.isAnchored`): it stays in the middle of the view and the right drag
  turns it as the left does, so the left button stays the tools', the two tabs sharing one view. **Stacked tabs that look at the same kind of thing share one view,
  always.** `ViewCameraProvider` makes every viewport name its kind (`getViewCameraShare`,
  `EditorSetting.VIEW_CAMERA_SHARE_*`: Character for the modelling, Item, Pose Editor and Blend Preview views, World for
  the World Editor and World Map, Voxel for the voxel planners, and one kind each for the Ship, Tree and Material
  viewers) and hand over its `ViewCameraStateStruct` (`getViewCameraState`), so the compiler refuses a viewport that
  does not; `VIEW_CAMERA_SHARE_NONE` only where nothing else looks alike (the look tabs). The tab shown hands its view
  to the others behind it (`ViewCameraSystem.shareStack`, the stack from `TabManager.getStackOf`); tabs in separate
  docks look independently. A flat view (a torus world's World Editor image and World Map) shares through the same
  struct's plane, its middle and zoom in blocks (`setPlane`, `isPlaneMovedFrom`): each flat view takes a plane handed
  to it and hands on every move of its own, converting to its own units. A new kind of view adds a kind; never a
  viewport camera of its own and never a share of a view's own. Every such viewport also creates `ViewGizmoSystem`
  after its menu system: the axis gizmo in its corner (`menus/editor/ViewGizmo.arpg`), as Blender's navigation gizmo,
  whose bubbles snap the view along an axis (again for its opposite) and whose middle centres it; never a gizmo of a
  tool's own.
- **Selections carry the transform gizmo.** While Move, Rotate or Scale is the tool, red, green and blue handles stand
  on the selection (arrows, rings or cube-ended shafts, the tool choosing which, a fixed size on screen), and a press
  on one drags the selection held to its axis through the tool's own transform. Every character viewport creates
  `CharacterGizmoSystem` (`editor.runtime.characterview.gizmo`) before the systems that drag, each of which implements
  `CharacterGizmoSource` and adds itself as it wakes: the Mesh tab's vertices, the Rig tab's bone and the Animation
  Editor's posed bone so far. It is drawn through `CharacterViewRenderSystem.addGizmoSegment` / `addGizmoCube`
  (`EditorSetting.TRANSFORM_GIZMO_*`); a tool that moves a selection uses the same handles and settings. A canvas
  whose Tools tab lists the Gizmo switch (`ToolOption.GIZMO`, the Mesh tab's so far) hides the handles while it is
  off, a press on the selection then dragging it freely, X, Y and Z still holding it to an axis.
- **Editor tools live in the Tools panel.** A tool is an `EditorTool` on the window's `ToolCanvas`; a one-off
  operation is a `ToolActionStruct` in the canvas's action groups, run by its context through `ToolActionProvider`
  with the same key its shortcut uses. Never add a tool or tool action as a panel button.
- **Editor file actions live in the File and Edit menus.** A tool that makes, saves, reverts, deletes or undoes
  names the methods in a `FileMenuTableStruct` (see `.claude/docs/Editor.md`); never add those as toolbar buttons.
- **Visibility is deliberate.** Keep package-private whatever only the pipeline needs (e.g. loaders, builders,
  `addXHandle`). Public only for what other systems consume.
