# Editor

What every editor window must do: the owner's workflow, the shared tabs, tools, values, files and viewports. The tabs
of each area are in `EditorWorld.md`, `EditorMedia.md` and `EditorAssets.md`; keys in `Shortcut.md`.

---

## The owner's workflow

- **Asset flow.** Save writes the open file in place. New work goes into the workspace and opens from there; Export
  writes game-ready files there; Import brings a file into the engine through a dialog as large as the asset needs
  that refuses to finish until everything it needs, and everything that needs, is set.
- **Same tool layout everywhere.** The Hand first (only moves and views), the Brush second where the canvas edits
  (Ctrl held inverts it: erase, lower, dig), then the canvas's own tools. Panels that take them choose a colour or a
  stamp for the Brush.
- **Shared tabs have fixed jobs.** Layers holds what a canvas works on; the Palette lists what a tool picks from (the
  normal way to choose assets); the Hierarchy opens content by hand and is otherwise avoided; Properties sets values.

## Tabs and menus

- **One task per tab.** When a window starts doing two jobs, split it into two tabs sharing their manager's state, as
  Krita splits dockers. A canvas does several jobs only through layers, never modes or toolbars of its own.
- **Tabs share state.** A choice made in one tab (biome, brush, tree, ship, bone) is every tab's at once; no private
  copies.
- **Name a tab for what it holds** (Brushes, World Editor). A tab's title lives once, in `TabManager`'s title table
  (`registerTitle`). Shown to the owner it says Entity, never Character (class names stay).
- **Toolbar** (`menus/editor/EditorWindow.arpg`): File, Edit and Settings as square icons (`menus/FileIcon`,
  `menus/EditIcon`, `menus/GearIcon`), a divider, the menus, a divider, the search box centred, a divider, Layouts.
  Menus are each as wide as their name (`StripLayoutUtility`, `EditorToolbarSystem`), shrinking together then
  wrapping. Dropdown height
  is `"fit"` (`MenuBuilder`); a dropdown filled on opening is sized in the same call (`EditorBranch.fitLayoutList`).
  The sword (`menus/Sword`, `EditorSetting.WINDOW_ICON`) is every window's OS icon, set by `EditorFrameSystem`.
- **Menus, in order** (`EditorSetting.MENU_BAR_MENU_ELEMENTS`): Tools (Data: Hierarchy, Properties, Layers; Canvas:
  Tools, Brushes, Stamps, Palette; every new shared tab joins here); Assets (Entities: Appearance, Equipment, Hair;
  Items: Item Editor; Vehicles: Shipwright, Ship Viewer, Style Builder; Designs); Mesh (Mesh, Topology, Sculpt, Paint,
  UV, UV Editor; Rigging: Rig, Weights); Animations (Pose Editor, Blend Tree, Blend Preview); Materials (Image Editor;
  Materials, Material Viewer); World (World Map, World Editor; Planners: Settlement, Architecture, Construct,
  Connections, Structure Table, Layout, Camera; Biome Planner, Biome Viewer; Tree Planner, Tree Viewer); Media
  (Recorder, Timeline, Keys, Keys Graph; Sound Library, Note Library, Transitions, Filters); Dialogue (Training:
  Dialogue Trainer, Language Trainer; Writing: Lore); Debug (Play, Output with the ARPG Viewer, Performance). A new tab
  joins the section for what it works on.
  Preview opens `DevContext`, the only runtime tab. The Command Console follows the window worked in last
  (`CommandManager.resolveViewTarget`).
- **Layouts are the user's** (`bin/editorLayout/`, `LayoutManager`); the editor ships none.
- **Everything folded starts folded**; only what the owner opens is remembered. Every header row of a tool's rows
  folds (`toggleHeader`, marker `row_fold_label`) and folds hold while a panel lists other windows' rows.
- **Text stays readable:** it shrinks no smaller than the Minimum Text Size setting, then ellipsizes. Docked panels
  never split below `TabSetting.DOCK_PANEL_MIN_SIZE`. A new tab opens beside the tabs of its own `TabGroup` (window,
  panel or strip). Tab strips go through `StripLayoutUtility`: full titles while there is room, widest shrinking first
  (`resolveRowCap`), then wrapping (`resolveRowEnd`); never a second routine.

## The active window

- Exactly one is active, owned by `ActiveWindowManager`: the window focused last. A press activates and acts in the
  same frame. Consumers read it there (and `findRecent` for some windows); never keep a copy.
- Hover-only input (wheel) works on any window (`EditorInputSystem.isPointerOver`); clicks, drags and keys need the
  active one (`isPointerActive`).
- The active window's tab is tinted and bordered (theme: Active Window), a hovered one faintly (Hovered Window).
- A shared tab or menu acting on another window names it after its text in parentheses through
  `ActiveWindowManager.nameContext` ("Properties (Sculpt)", "Save (World Editor)"); never by hand.
- The hint bar lists the active window's shortcuts for its canvas and tool from the `hint`s in its shortcut file,
  rebuilt only when those change. What a tool last did or refused takes the bar whole for a few seconds
  (`EditorMessageManager`): a tool says it there, never only in a narrow status line.

## Viewports

- Every 3D viewport creates `ViewCameraSystem` and its context implements `ViewCameraProvider` (its
  `ViewCameraSubject`, `getViewCameraShare`, `getViewCameraState`). Left drag orbits, right drag pans, wheel zooms. A
  tool takes a click only when it claims it (`EditorInputSystem.claim`/`takeClick`); the camera reads input in
  `lateUpdate`. Anchored subjects (a globe) stay centred and both buttons turn them. A subject with a surface is held
  by the ground: the point pressed stays under the pointer as it drags, and the wheel closes on the point under it
  (`ViewCameraSystem`, Surface). One that aims the view itself (`isAimed`) only zooms.
- **Stacked tabs looking at the same kind of thing share one view** (`VIEW_CAMERA_SHARE_*`: Character for modelling,
  Item, Pose and Blend Preview; World; Voxel; one each for Ship, Tree and Material viewers; `NONE` only where nothing
  looks alike). The tab shown hands its view to those behind it (`ViewCameraSystem.shareStack`). Flat views share
  through the same struct's plane (`setPlane`, `isPlaneMovedFrom`). A new kind of view adds a kind, never a camera. The
  share is read every frame, so a view can keep itself for a while (the World Map while it follows the player).
- Every such viewport also creates `ViewGizmoSystem` (`menus/editor/ViewGizmo.arpg`) after its menu system: the axis
  gizmo snaps and centres the view.
- **The view answers any tool.** The middle button always turns the view, Shift with it slides, Ctrl with it zooms;
  the numpad looks along the axes (1, 3, 7, Ctrl the other side), steps round (4, 6, 8, 2, 9), turns the flat view on
  and off (5) and frames what is picked (Decimal) or all of it (Home), as Blender's does. The keys are `Tools.arpg`'s.
- **Selections carry the transform gizmo** while Move, Rotate or Scale is the tool: red, green and blue handles at a
  fixed screen size, a press on one dragging along its axis. Character viewports create `CharacterGizmoSystem` before
  the systems that drag, each a `CharacterGizmoSource`; drawn through `CharacterViewRenderSystem.addGizmoSegment` and
  `addGizmoCube` (`TRANSFORM_GIZMO_*`). A canvas listing the Gizmo switch (`ToolOption.GIZMO`) hides it when off.

## Layers

- A window whose canvas does several jobs lists them as layers in the shared Layers tab
  (`editor.bootstrap.layerspipeline`): the layer picked is what its tools work on, groups fold, eyes hide.
- It implements `LayersProvider` (revision, title, `LayerNodeStruct` stack top first, `selectLayer`,
  `toggleLayerVisible`) and creates a `LayersSourceSystem`; an editable stack also implements `LayerEditProvider`
  (`takesLayerEdit`, `editLayers`). Keys are stable names, never IDs. The window keeps the layer picked; the layer
  picked answers for the tool canvas, Properties rows and File and Edit table.
- Up and Down step layers (`LayersManager.stepLayer`). New, Move Up, Move Down, Rename and Delete are the tab's foot
  icons with keys Ctrl+Shift+N, Ctrl+], Ctrl+[, F2, Delete, each one `LayerEdit` through `LayersManager.editLayers`;
  icons the stack doesn't take are muted (`LayersPanelSystem.muteEdits`).

## Tools, brushes and stamps

- **Every tool lives in the Tools tab** as an `EditorTool` on the window's `ToolCanvas`; one-off operations are
  `ToolActionStruct`s run through `ToolActionProvider` with the same key as their shortcut. Never a panel button.
- **F pulls the brush's size and Shift+F its strength** in every window that strokes one, and a held Ctrl, Shift or Alt
  means the same on every painting canvas: Ctrl erases or inverts, Shift smooths (sculpt, weights) or lays a straight
  line from the last stroke (paint, images), Alt picks the colour under the pointer.
- Groups of actions in the Tools tab fold under their title. A tool's keys that would clash (`G` Grab in sculpt, Fill
  where a canvas fills) are kept apart by `canvases` in the shortcut file.
- Every tool has a 16-pixel white emblem under `menus/tools/` named after it (`EditorTool.getIcon`).
- Tool order on every canvas: Hand (the default, `ToolCanvas.getDefaultTool`), Brush, the rest. While the Hand is a
  window's tool every press is the view's (`isViewClicked`). Move always moves the selection.
- A tool means one thing everywhere (Raise builds, Lower wears, soft fades, hard keeps). A canvas whose values cannot
  blend skips blending tools.
- **Brushes live in the Brushes tab**, never the Tools tab: every stroking tool, and Select where the canvas sizes a
  brush, stamps the one brush chosen. Brushes are Krita-like presets (round, square, diamond, turned, squashed, soft,
  hard, speckled) with stroke thumbnails; a new tip is a new `assets/brushes/` file, not code.
- **Stamps live in the Stamps tab:** body-part tiles that arm the Mesh and Sculpt tabs to place a part whatever tool is
  in hand (Escape or another tool puts it down), or, for the Image Editor, workspace `Stamps` pictures the Brush
  presses. It lists only what the last canvas takes.

## Values

- Every number has a slider, a typed value (the manual set) and step buttons; dragging updates everything showing it
  live, in place. A switch is one click and filled while on; a choice of named settings is a drop-down. A tool option
  declares its kind in `ToolCanvas` (`ToolOptionKind`), picking its row template (`TEMPLATE_OPTION_ROWS`).
- One slider path: `propertiespipeline/util/SliderUtility`; typed values go through the name dialog and the same setter.
  The dialog opens with the old value selected: typing replaces it, Right or End keeps it, Ctrl+A selects it again.
- Every slider has a range: a declared one, or a fixed count of the tool's own steps centred on the value.

## The Palette tab

- Where a tool's choices are picked (`PaletteContext`, its systems in `propertiespipeline/propertiesmanager/`). A window
  implements `PaletteProvider` naming its `PaletteContent`, followed through `PropertiesManager.getPalette`; a list
  palette implements `PaletteRowSource` (`RowPaletteSystem`).
- Contents: `IMAGE`, the colour wheel (`ColorWheelSystem`) over the window's maps or parts, its sliders in Properties
  while the Palette was worked in last; `ROWS`, the list a tool picks from (gear, parts, bones, animations, entities,
  media and takes); `BIOMES`, a grid of biome swatches for a `BiomePaletteSource`, the chosen one selected in the
  Hierarchy; `NONE`.
- What a tool picks from is the Palette's, the settings of what is picked are Properties', content by hand is the
  Hierarchy's, tools are the Tools tab's, brushes the Brushes tab's, a canvas's jobs are layers. A new kind of choice
  is a new `PaletteContent` and `PaletteView`, never a window.

## The Properties tab

- One shared tab (`editor.bootstrap.propertiespipeline`): a window implements `PropertiesProvider`, names its
  `PropertiesContent` and creates a `PropertiesSourceSystem`. `ROWS` are a tool window's settings (what is picked, then
  the window's own); `INFO` is the Hierarchy's selected entry. A window with plain values and no row
  templates of its own returns a `PropertyRowSource` from `PropertyRowProvider`: its rows use the tab's shared templates
  (`PropertyRows.arpg`) and `PropertyRowBranch` (the World Map, the Camera and Settlement Planners).
  A window's own settings go there, never on buttons inside it. A new kind is a new `PropertiesContent` and
  `PropertiesView`. Its status line works on the Hierarchy's selection; it takes no file actions of its own.
- Info rows read as words, plain values before groups. Numbers slide, step and type; booleans, enums and references
  are choices stepped through every allowed value and still typed. A group in a list or map has a Copy button. Rows
  refresh in place. Any schema gains all this by declaring types, ranges and references; never a window per content.
- The Info entry follows whatever was last selected in any window: windows route through `InfoManager.selectEntry`
  and follow the Hierarchy through a selection listener. A window showing a resource follows the resource the entry
  names (`InfoManager.findResourceName`).

## File and Edit menus

- Every file action is in File (New, Open, Duplicate, Save, Save All, Revert, Delete, Import, Export) or Edit (Undo,
  Redo), never a tool's button. They act on the last window that takes file actions
  (`FileMenuManager.getTargetWindow`), name it, and mute what it doesn't take; shared tabs take none. Properties'
  Ctrl+N, Ctrl+D, Ctrl+S, Ctrl+Shift+S, Ctrl+Z, Ctrl+Y run the menu items (`FileMenuBranch.run`).
- New is the one way to make anything and writes a workspace file at once. Open uses the system dialog
  (`WorkspaceUtility.chooseFile`) listing only the files the window takes from its kind's folder.
- New and Duplicate of a content entry open the Info dialog (`InfoDialogBranch`), whose status line names what stands
  in the way (`InfoDraftBranch`); Create waits until nothing does. Delete lists every place the entry is named, each
  removed or replaced and saved first (`InfoDeleteBranch`); schemas with a replace listener only replace
  (`InfoManager.addReplaceListener`).
- A tool names its actions as data: its context implements `FileMenuProvider`, returns its `FileMenuTableStruct` from
  `EditorSetting` and creates a `FileMenuSourceSystem`; items run through `ElementHitSystem.executeAction`, the route
  its keys take. The Shipwright, Structure Table and Designs tab keep their own buttons (shared with the game) and are
  reached through `FILE_MENU_SHIPWRIGHT`, `FILE_MENU_STRUCTURE_TABLE`, `FILE_MENU_SHIP_DESIGNS`.
- Generate and Clear of maps live in the Palette under the map's settings, not the File menu.

## The workspace

`Documents/My Games/AdventureRPG/bin/Assets/`, one folder per kind (`Characters`, `Hair`, `Items`, `Materials`,
`Images`, `Exports`, `Stamps`, `Designs`, `Models`, `Media`), resolved only through `WorkspaceUtility.resolveFolder`.
Workspace files are not game content: the Hierarchy never lists them and they reach the game only through Import.

## Search

Every search box goes through `SearchFieldStruct` (focus on click, any drawable character, case-insensitive, muted
placeholder, Escape clears, shortcuts withheld while focused). The toolbar's search (`EditorSearchBranch`) reads every
menu item from the menus' own dropdown data (a node with an action and name; `_header` ids name sections), ranks
prefix matches, then contains, then menu or section matches; never a second list. The Settings dialog's search
(`EditorSettingsBranch`) filters rows by name and value.

## Materials

- **One list:** the Materials tab (`editor.runtime.materials`) shows the workspace material open, then every baked
  texture pack's tiles as a grid of thumbnails (`MaterialThumbnailBranch`, `MATERIALS_THUMBNAILS_PER_FRAME`).
  `MaterialsManager` keeps the material chosen for every window: hair strands, new item parts, the Paint tab's Brush
  and Fill, the Material Viewer. A pressed row can be dragged onto a `MaterialDropProvider`. Content selected in the
  Hierarchy that names a texture chooses it (`followSelection`).
- **A material is a texture set and its parameters**: a base texture, any map (Albedo, Normal, Height, AO, Metallic,
  Roughness, Tint) overridden by a texture or PNG, and Base Color, Tiling, Normal Strength, Roughness Offset, Metallic
  Offset (`MATERIALS_PARAMETER_*`). It names no shader: the surface it lands on draws it. `MaterialSampleBranch` reads
  every map for the brush and Export alike.
- **Painting** a material is the Paint tab's Brush and Fill while the Materials tab was worked in after the Palette
  (`isPaintingMaterial`): every map at once, tiled, through the brush's coverage (`CharacterPaintBranch.stamp`), one
  undo step per stroke.
- **The Material Viewer** shows it on a sphere, cube, cylinder or plane (Shape option) lit by a Light tool (key `G`);
  Properties holds its rows (`MaterialRowBranch`), with its own Undo and Redo (`MaterialHistoryBranch`).
- **Workspace materials:** New writes `Assets/Materials/<Name>.arpg` (`base`, `maps`, `images`, `parameters`); Export
  writes seven maps to `Exports/Materials/<Name>/`; Import bakes them into a pack through
  `ImageEditorManager.importMaps`. Hair and items take only game textures (a workspace material's base until imported).
