# EditorCorePipeline

The code guide for the editor's core pipelines under `core/src/java/editor/bootstrap/`: the shared panels and their
targets (tabs, tools, shortcuts, the File menu, Layers, Properties), the content model (info), the command route, the
asset libraries (stamps, transitions, notes, sounds, scene assets, materials), the Image Editor and the tree tools.
The design these follow is `Editor.md`; the Image Editor has its own guide, `ImageEditorPipeline.md`.

---

## The shape every one follows

- **One shared state, many windows.** Each pipeline registers one manager that every window of its kind reads. A panel
  that serves the window worked in last (Tools, Layers, Properties, the File and Edit menus) resolves its target
  through `ActiveWindowManager`, and a window that takes none (the panel itself included) leaves the target as it was.
- **Providers.** A window opts in by implementing the pipeline's interface: `ToolCanvasProvider` and
  `ToolActionProvider` (tools), `LayersProvider`, `LayerEditProvider`, `LayerViewsProvider`, `LayerDragProvider`
  (Layers), `PropertiesProvider`, `PaletteProvider`, `PaletteRowSource`, `BiomePaletteSource` (Properties and
  Palette), `FileMenuProvider` (File and Edit), `MaterialDropProvider` (a material dropped on a window).
- **Content from files.** Shortcuts, commands, stamps, transitions and info schemas are data: a Loader scans the
  directory, a Builder turns each ARPG tree into Data, the manager registers a Handle by name. Stamps and transitions
  are rebuilt from the Info Panel's live copy while they are edited, replacing the Data in place so every holder of
  the Handle sees the edit.
- **Revisions.** Panels redraw when a revision number moves, never by polling contents. A value that changes without
  changing what is listed moves a second revision so the rows update in place (tools, layers).

## Tabs (`tabpipeline`)

- `TabManager` owns every structural operation on tabs and OS windows, one method each: `openTab`, `closeTab`,
  `dockTab`, `activateTab`, `openSecondaryOsWindow`, `closeOsWindowIfEmpty`. Structural changes made back to back run
  inside a batch, which holds off `pushRects` and the layout-changed notice until the batch ends.
- `DockLayoutSystem` keeps one BSP tree (`DockNodeStruct`) per OS window; a null root is a registered empty window.
  A leaf is a stack of tabs with one shown; the rest wait withdrawn behind it. A split's ratio that is not a number
  (a drag across a collapsed split) falls back to `TabSetting.RATIO_DEFAULT`; a split falls at its ratio held off
  either side so neither panel docks below the least it needs, and halves when the length cannot give both theirs.
- `TabContext` is one tab: chrome window, menu and the content context in its canvas. Its strip is relisted only when
  the stack changes or rows would break elsewhere; otherwise entries resize in place. `dispose()` deregisters the tab
  through its owning `TabHandle`, so `TabManager` needs no teardown order.
- `TabDragManager` owns press and drag: a press released before the threshold is a click; past it the tab leaves the
  tree, floats, and each frame resolves a `DropTargetStruct` (window, leaf, `DropZone`); `TabDragLayoutStruct` is the
  zone rect maths.
- `ActiveWindowManager` is the one owner of the active window, taken the moment `WindowManager` hands focus so the
  press that focused it acts the same frame. Windows are kept most recently active first.
- `LayoutManager` writes the session layout at most once a frame after a change and restores it at start; named
  layouts load inside its own update, never mid-frame. `LayoutRestoreBranch` validates the whole file before closing
  anything (every tab id once, every stacked id once, one main window at most); `LayoutSaveBranch` writes it. The
  layout keys are `TabSetting.LAYOUT_KEY_*`.

## Tools (`toolpipeline`)

- `EditorTool` is the editor's one set of tools; `ToolCanvas` is what a window's tools work on right now: the tools
  it takes (the first is its start tool), the titled action groups it lists (`ToolActionGroupStruct`,
  `ToolActionStruct`, each run by the same key as the window's own button and shortcut), and per option its own
  range (`ToolOptionStruct`). `ToolOption` and `ToolOptionKind` say what an option is and how the panel shows it
  (number slider, switch, choice).
- `ToolManager` keeps per canvas the tool chosen and its own value of every option it honours; the Tools panel, tool
  keys and brush size keys all act on the target canvas. Only a value that moves counts as a change.
  `ToolStateBranch` writes the tools and the brush in use to a user file in the editor's bin directory, once either
  moves; numbers keep the panel's step precision. A missing or broken file starts from defaults.
- The Tools tab's labels and action keys for every editor (`ToolCanvas`) are `ToolSetting`'s; an action key the
  window's own code also reads stays with that window's owner (`EditorSetting` until its batch moves it).

## Shortcuts (`shortcutpipeline`)

Design and file format: `Shortcut.md`. Code: `ShortcutLoader` scans, `ShortcutBuilder` reads one tool's file
(`SHORTCUT_KEY_*`), `ShortcutManager` dispatches. Each frame the active window's tool context is looked up, falling
back to the nearest context it extends that names shortcuts, so a base class's file keys every tab built on it. The
first shortcut pressed with exactly its modifiers runs. A modal gesture keeps every key; a dialog taking text keeps
every key. A rebind replaces the Data in place under the same ID. `ShortcutUtility` is the one way a chord is written out.

## File menu, Layers, Properties

- `FileMenuManager` resolves the File and Edit target among windows implementing `FileMenuProvider`; each tool's
  `FileMenuTableStruct` names the branch class and, per `FileMenuAction`, the method and argument. An action the table
  leaves out is muted. `WorkspaceUtility` owns the workspace folders beside the saves and the system file picker.
- `LayersManager` resolves the Layers tab target; `LayerNodeStruct` is one layer or group; `LayerEdit` lists the
  edits the tab's foot offers.
- `PropertiesManager` resolves the Properties and Palette target. `PaletteRowUtility` is the one way a tool lists
  schema entries as Palette rows; `PlannerFieldUtility` and `PlannerParameter` are the one path every planner's
  numbers and choices are read, stepped, set and shown, straight in the content file.

## Info (`infopipeline`)

- `InfoManager` owns every schema, the files opened under each and the one selection shared by the Hierarchy and the
  Info Panel. Files load on first view and keep edits in memory until saved or reverted.
- Schemas are files under `assets/schemas` (`InfoSchemaLoader`, `InfoSchemaBuilder`, keys `INFO_SCHEMA_KEY_*`); the
  schema names every tool asks for are `InfoSetting.INFO_SCHEMA_*`, the one list of them.
- Branches, one job each: `InfoLibraryBranch` disk, `InfoEditBranch` every change to a tree, `InfoRowBranch` rows,
  `InfoChoiceBranch` the values a field may take, `InfoReferenceBranch` what the game would find by a name,
  `InfoValidationBranch` the one judge of whether the game loads a file, `InfoIntegrityBranch` keeps disk loadable
  (no set of files is written while one holds an error), `InfoDraftBranch` the New and Duplicate draft,
  `InfoDeleteBranch` the delete plan, `InfoHierarchyBranch` a schema's tab.
- Local reference paths are read step by step (`InfoLocalStepStruct`); each step consumes
  `InfoSetting.INFO_LOCAL_STEP_SEGMENTS` segments of the path.
- Trap: a schema's diagnostic context strings are built by `describeSchema` and `describeField` in
  `InfoSchemaBuilder`; never inline them.

## Commands (`commandpipeline`)

`CommandLoader` and `CommandBuilder` (`COMMAND_KEY_*`) load one group per file; `CommandManager` echoes a submitted
line, parses it once into a `CommandStruct`, checks it against its definition and queues it on every Dev window that
has not crashed, or on one when dropped there, or on the character tabs for a command targeting them.
`CommandDragBranch` carries a picked-up command across windows until release. A two-argument command's shape is
`CommandSetting.COMMAND_PAIR_ARGUMENT_COUNT`.

## Libraries

- **Stamps.** `StampManager` owns every stamp (a body part with its own bones and join loops) and the one in use;
  `StampBuilder` reads a stamp, its vectors keyed by `EngineSetting.AXIS_KEYS`; `StampRigUtility` lays the stamp's
  rig (host placeholder `STAMP_HOST_BONE` first); `StampThumbnailBranch` draws emblems; `StampImageBranch` lists the
  Image Editor's picture stamps.
- **Transitions.** `TransitionManager` owns every transition and the one selected; `TransitionBuilder` reads one
  (`TRANSITION_KEY_*`); `TransitionKind`, `TransitionDirection`, `TransitionEasing` are the looks.
- **Notes and sounds.** `NoteLibraryManager` and `SoundLibraryManager` hold the state every Note Library and Sound
  Library tab shows.
- **Scene assets.** `SceneAssetsManager` keeps what the Dev window shows, one `SceneAssetSectionStruct` per
  `SceneAssetKind`; `SceneAssetsRowBranch` turns it into rows.
- **Materials.** `MaterialsManager` owns every texture of every baked pack and the material chosen. A workspace
  material is a `MaterialDocumentInstance` (created with `create(...)`, `constructor(name, baseTexture)`; `copy()`
  makes the history snapshots `MaterialHistoryBranch` keeps). `MaterialSampleBranch` reads maps texel by texel,
  `MaterialThumbnailBranch` averages the albedo into the library thumbnail, `MaterialRowBranch` lists the rows.

## Trees (`treeviewerpipeline`, `treeimpostorpipeline`)

- `TreeViewerManager` owns the species picked (Palette and Hierarchy follow each other), the planner node picked and
  the seed and age; `TreePreviewBranch` builds the preview at every LOD (`TreePreviewLayerStruct` per level).
- `TreeImpostorManager` keeps every species' impostor current: at start the missing or stale ones queue and bake a
  few views a frame; a saved species bakes at once. `TreeImpostorBakeBranch` draws the shared tree from each atlas
  frame's direction into albedo and normal; `TreeImpostorAtlasUtility` is the atlas geometry (the inverse of
  `TreeImpostor.glsl`'s encoding), the BGRA to RGBA copy, dilation and the mip chain.

## Settings

Each pipeline above has `<Pipeline>Setting.java` beside its Pipeline (`TabSetting`, `ToolSetting`, `ShortcutSetting`,
`FileMenuSetting`, `PropertiesSetting`, `InfoSetting`, `CommandSetting`, `StampSetting`, `TransitionSetting`,
`NoteLibrarySetting`, `SoundLibrarySetting`, `SceneAssetsSetting`, `MaterialsSetting`, `ImageEditorSetting`,
`TreeViewerSetting`, `TreeImpostorSetting`), labelled by class in creation order. Layers has no constants.

- A constant only one of these pipelines reads lives in its file; one several pipelines read stays in `EditorSetting`
  unless its name gives the owner (`INFO_SCHEMA_*` are Info's, `TREE_VIEWER_*` the Tree Viewer's).
- Where a runtime context has the same name as its pipeline (Materials, Sound Library, Note Library, Scene Assets,
  Properties, Image Editor, Tree Viewer), the context's constants sit in the pipeline's file under their own labels,
  so no two Setting classes share a name. Other contexts keep their own Setting until batches 16 and 17.
- Editor Setting classes are not in `ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`: the game never reads editor code,
  and no shader uses an editor value.
- Shared layout values the editor reads are `EngineSetting`'s: `RECT_*` with `RECT_COMPONENT_COUNT`, `RGBA_*_OFFSET`,
  `BGRA_*_OFFSET`, `HALF`, `CELL_CENTER_OFFSET`.

## Traps

- Never read a panel's target from anything but its manager; the target only changes when a window that takes the
  panel is worked in.
- A tab's close goes through its content's close guard; a window closed without asking (the OS closing it) skips it.
- Layout restore must validate first: closing tabs before the file is known good loses the user's arrangement.
- `ImageLayerStackInstance` (image pipeline) is the one layered image model: `CharacterPaintCanvasInstance` extends
  it and every `ImageLayeredInstance` (the Image Editor's images, the game's ship designs) holds one, so a change to
  layering changes them all.
