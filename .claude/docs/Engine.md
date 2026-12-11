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
  `PlacementSaveBranch`, `LibrarySaveBranch`, `WorldMemoryBranch`, `WorldItemBranch`); other systems call it, never a
  file of their own under `Saves/`. A real item is kept and made again only through `ItemArpgBranch` (by name, its
  stack and what it holds), for a character's equipment and the world's items alike. The libraries a player keeps (`SaveLibrary`: ships, structures, designs) are listed, read, written and deleted through
  `SaveManager.listLibrary` and its `*LibraryEntry` methods; files of other kinds a library keeps beside its entries
  (a design's picture and bake) go into the folder `resolveLibraryDirectory` names. Cells changed after
  generation are recorded through `SaveManager.recordCell` by `BlockPlacementSystem`, kept by name in canonical chunk
  axes in region files of `CHUNK_EDIT_REGION_CHUNKS` square, laid back over every chunk generated
  (`SaveManager.applyEdits`, `GenerationBranch`) and written whenever a character is saved. What generation stood in
  each changed cell is kept as it is overwritten, so `BlockPlacementSystem.restoreCell` gives a cell back as it was
  built and the saves forget it; villagers mend their own village's buildings that way (`NpcRepairBranch`, the
  `REPAIR` mind), never a structure a player stood or the world's own placements. Every edit keeps the day it was made
  (`hours` in the region file), and a cell a player broke in a settlement's building (`SettlementManager.findMender`)
  settles back as its chunk generates once a drawn `SETTLE_MEND_MIN_DAYS` to `SETTLE_MEND_MAX_DAYS` have passed,
  forgotten like a cell its villagers mend. Either way the settlement's tally of the material it used is raised in the
  world's memory by where the block's material comes from (its required tool type's `source`: quarry, wood lot or
  bought), and the derived world shows it (`SettlementWorksBranch`): a quarry pit a drawn bearing past the
  settlement's edge dug a block for every block of stone and earth, a wood lot cleared of trees as wide as the wood
  used; what was bought shows only in the tally, for the economy to come.
- **Storms break settlements' buildings, derived from the weather's own history.** Where the weather image stood on
  any day is closed form (`WeatherFlowUtility`), so the weather over a column on any day is worked out as the sky
  showed it (`WeatherPatternManager.sampleWeatherAt`, its season's pool from `WeatherManager.resolveWeatherInSeason`).
  A weather's `gustMomentum` is a blow's momentum: in a gusting hour each block of a settlement's lot open to the sky
  is struck at `STORM_STRIKE_CHANCE` by a gust of a drawn share of it, and breaks when its work reaches the block's
  durability, as a blow or a cannonball breaks one (`ConstructWeatheringBranch`, through `ConstructStampBranch` for
  settlement lots), its piece lying at its foot as rubble; the settlement mends it from the rubble a drawn
  `STORM_MEND_MIN_DAYS` to `STORM_MEND_MAX_DAYS` later. Nothing of it is saved. Once a game hour every lot near a
  player whose blocks broke or were mended since is streamed again (`ConstructDraftManager.restreamAround`). Every world item a player changes
  is kept in the world's `Saves/Worlds/<World>/Items.arpg` (`WorldItemBranch`, canonical chunk axes, read on the main
  thread as the world's clock is wired and laid back over every chunk generated, `SaveManager.applyItems`): an item
  generation stands that a player took (`recordItemTaken`, from `ItemBranch.pickUp` and a door turned by
  `ItemActionBranch`), what a player left in a real item it opened (`recordItemOpened`, from
  `WorldItemPlacementSystem.resolveItemInstance`, a household's things included through `applyDerivedItem`), and an
  item set down in play (`recordItemPlaced`: set down, a door turned, a player's shot landed, a thing set down while
  away), kept whole until the day someone takes it by formula (never inside a structure of a player's, after
  `WORLD_ITEM_SETTLEMENT_LINGER_DAYS` in a settlement, `WORLD_ITEM_WILD_LINGER_DAYS` elsewhere), the record then
  forgotten; set back where generation stood it, its taking is forgotten. Every world item knows its origin
  (`WorldItemOrigin`: generated, placed, or derived for a household), which decides what is kept.
- **Save only what the players change; derive everything else (owner's rule).** Whatever code can work out from the
  world's seed, the time and formulas (every being's life, family, looks, nature, bonds, where it is and what it does)
  is never saved, however long the world was left. The world's memory (`Saves/Worlds/<World>/Memory.arpg`,
  `WorldMemoryBranch`) keeps only the perturbations: the moment of real time the world's clock counts from
  (`ClockManager` takes it as it wires the world, so time passes while no one plays), each being's regard for the
  characters of the world and the names it calls them by with the day they were kept (what it still remembers worked out
  from the time passed as it comes again, never ticked down while away), the day each being fell that no trace of its
  life held, and each thing a household keeps that a player took, until its household has another (see
  `.claude/docs/Dialogue.md` §4). A new kind of saved state needs a player's doing behind it, and is kept with its day
  so its consequences are worked out from the time passed rather than updated while no one looks. Nothing derived is
  ever walked forward from the world's start: whatever a day holds is worked out from that day (tenures, stays), at the
  same cost on any day.
- **Every NPC is a formula of location, time and seed, like a chunk (owner's design; never redesign it).** Who is
  where, who they are and what they do come from where, when and the world's seed, with player interactions laid over
  as saved offsets; no simulation, regions, range limits or stored population. See `.claude/docs/Population.md`.
- **Time away is lived, not skipped.** A character's save keeps the game day it was last seen and the life it made
  while away (`AwayLifeRecordStruct`). As it is loaded in the main window, `AwayLifeManager.resume` lives out the days
  since: the away life of the land it stands in (`assets/awaylives/`, the AwayLives schema; a biome's `away_life`, or
  its world's) gives a chance per game day of not living through it (the character is defeated as it comes back) and,
  by race, stages of days each standing a construct drawn by the character's identity, in place of the last or beside
  the first (`AwayLifeSiteBranch` finds dry, unclaimed, gentle ground as the builder's bench judges it), each a player's
  structure the bench can take down. The character is found at the structure stood last, or, when it stood within
  `AWAY_LIFE_OWNED_HOME_REACH_BLOCKS` of a structure of its own with a floor that its away life did not stand, at that
  home, building nothing. Away at least the away life's `set_down_days`, it sets down what it carries in the away
  life's `set_down` equipment slots there; they stand on the structure's floor cells once it is in the world
  (`AwayLifeSetDownBranch`), kept in the world's saves as set down until picked back up, anything without room handed
  back. Leaving the game from the pause menu where the land is perilous shows its warning first. Nothing about a
  camp, cabin or homestead is code.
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
