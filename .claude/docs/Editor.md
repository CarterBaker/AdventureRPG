# Editor Workflow

How the owner works in the editor and what every editor window must therefore do. Read it before adding or changing
any editor window, panel, tool, brush or value row. `.claude/CLAUDE.md` still applies in full.

---

## The owner's workflow

These are the owner's rules for every editor window. The sections below spell out how each one is built.

- **Asset flow.** Save writes the file that is open, in place. New work goes into the workspace,
  `Documents/My Games/AdventureRPG/bin/Assets/<kind>/`, and opens from there. Export writes game-ready files into the
  same folder. Import brings a file into the engine through a dialog that is as large as the asset needs and refuses
  to finish until every piece of data the asset needs (and everything that data in turn requires) is set, so nothing
  enters the engine half-made. Working on an existing file is only ever a Save.
- **Every panel has the same tool layout.** The Hand (the cursor, or null tool, that only moves and views) comes
  first. The Brush comes second where the canvas edits, with Ctrl held inverting it (erase, lower, dig). The tools that
  canvas needs follow. Panels that take them choose a colour or a stamp for the Brush.
- **Shared tabs have fixed jobs.** Layers (for most things) holds what a canvas works on. The Palette lists the assets
  a tool picks from, and is how assets are normally chosen. The Hierarchy is for opening assets by hand and is
  otherwise avoided in favour of the Palette. Properties is for setting values by hand.

## One task per tab

- **Many windows, never one crowded one.** Each tab does one task and works with the tabs around it. When a window
  starts doing two jobs, split it into two tabs that share their manager's state, the way Krita splits its dockers.
  Never cram another panel or palette into an existing window to save a tab. The one way a canvas does several jobs
  is layers (below): its tasks are layers picked in the Layers tab, never modes or toolbars of its own.
- **Tabs talk through shared state.** What is chosen in one tab (a biome, a brush, a tree, a ship, a bone) is the
  choice every other tab sees at once. Tabs never keep private copies of a shared choice.
- **Name a tab for what it holds.** A list of brushes is the Brushes tab; a window that paints the world's images is
  the World Editor. Never a generic name that hides what the tab is for.
- **File, Edit and Settings are icons; shared tabs live in the Tools menu.** The toolbar
  (`menus/editor/EditorWindow.arpg`) opens with File, Edit and Settings as square icon buttons (`menus/FileIcon`, a
  floppy disk; `menus/EditIcon`, a pencil; `menus/GearIcon`, a gear opening the Settings dialog), a thin divider, the
  menus, a divider closing them, the search box centred in the room left, a divider, then Layouts. Every divider in the
  bar is the same thin line, so the groups read alike. Every other menu lists a tab under the section for what it works
  on. The tabs whose view changes with the window worked in last, the ones that serve the others, all sit in the Tools
  menu, the first: Data (Hierarchy, Properties, Layers) and Canvas (Tools, Brushes, Stamps, Palette). A new shared tab
  joins the Tools menu, never another menu. The sword (`menus/Sword`, `EditorSetting.WINDOW_ICON`) is every editor
  window's OS icon, set by `EditorFrameSystem` through `WindowPlatform.setWindowIcon`, never drawn in the toolbar. The
  menus between the two dividers lay out as equal cells (`StripLayoutUtility`'s grid helpers, in `EditorToolbarSystem`):
  each at its preferred width while the bar has room, all shrinking together as it narrows, then wrapping onto more
  rows, the bar growing and the dock shrinking beneath it. A dropdown's height is `"fit"`: `MenuBuilder` makes it the
  height of the rows it holds as it loads, so a row added or removed never leaves a dropdown clipped or padded; never
  count a dropdown's height by hand. A dropdown filled as it opens (Layouts, its saved layouts) is sized to the rows it
  was filled with in the same call (`EditorBranch.fitLayoutList`), so it holds every one.
- **The menus, in order** (`EditorSetting.MENU_BAR_MENU_ELEMENTS`), each a few sections of the tabs that work on one
  thing: Tools (above); Assets (Entities: Appearance, Equipment, Hair; Items: Item Editor; Vehicles: Shipwright, Ship
  Viewer, Style Builder; Designs: Designs, the easel, which paints more than ships); Mesh, the general modelling tools
  any rigged model takes (Mesh: Mesh, Topology, Sculpt, Paint, UV, UV Editor; Rigging: Rig, Weights); Animations (Pose
  Editor, Blend Tree, Blend Preview); Materials (Textures: Image Editor; Materials: the Materials tab, the editor's one
  list of materials, and the Material Viewer, see Materials below); World (Map: World Map, World Editor; Planners:
  Settlement, Architecture, Construct, Connections, Structure Table, Layout and Camera; Biomes: Biome Planner, Biome
  Viewer; Trees: Tree Planner, Tree Viewer); Media (Recording: Recorder, Timeline, Keys, Keys Graph; Library: Sound
  Library, Note Library, Transitions, Filters); Dialogue (Training: Dialogue Trainer; the owner gave talk with beings a
  menu of its own, as it grows past one tab); Debug (Play, Output, Performance). A new tab joins the section for what it
  works on, never a menu of its own. A tab's title lives once, in `TabManager`'s title table (`registerTitle`), so a
  renamed tab reads its new name wherever it opens, a saved layout included. A tab or tool shown to the owner says
  Entity, never Character; the code's `Character*` class names stay as they are. The Debug menu's Output section holds
  the ARPG Viewer beside the consoles. Its Preview opens `DevContext`, the game as it runs with the command console's
  systems; there is no other runtime tab. The Command Console is one window whose view follows the window worked in last
  (`CommandManager.resolveViewTarget`): the character tabs' commands while a character tab was, the game's while a Dev
  window was.
- **Each tab's job** is listed under The tabs, below.

## The tabs

- **World Editor.** Paints the biomes and places settlements and cameras on its Biomes layer, and shapes the ground on
  its Heights layer with Brush (raising, lowering while Ctrl is held, `WorldEditor/InvertStroke`), Smooth, Flatten,
  Swirl, Scatter and Erase, each stamping the Brushes tab's tip. On either layer, the Hand only looks: its left drag
  moves the view as the right drag does. The biome it paints is chosen in the Palette tab, which lists the biomes the
  world itself names in its `biomes` field (edited with the world in the Worlds tab) while the Biomes layer is picked,
  the chosen biome selected in the Hierarchy as the palette is shown, so its fields are the Properties tab's. The Biome
  Planner only plans. A globe world (`shape: globe`) is shown on its globe instead (`WorldEditorViewSystem` as the
  shared view camera's subject, framed from its surface so the wheel closes on the ground down to a single pixel), drawn
  by one ray-cast pass (`editor/worldeditor/WorldEditorGlobeShader`); its images are cube map faces side by side
  (`ImageDocumentInstance.setCubeFaces`), so every brush, fill and stroke runs across their seams and over the poles as
  one (`ImageEditBranch`). Its Cube layer, over the others and listed only on a globe, shows the block grid's cube
  inside the globe with its edges and corners traced on the surface: Select picks the world's entry, Rotate turns the
  cube as a trackball, written to `cube_rotation` once let go (`WorldCubeBranch`, its own Undo and Redo), and the
  entry's change turns the world and restreams it, typed in the Properties tab or turned by hand alike. Blocks and image
  positions meet only through `WorldImagePointStruct`.
- **A globe in space.** On a globe the World Editor and the World Map also list Stars, Sun and Moon under the world and
  Atmosphere over it, each only shown or hidden by its eye, all drawn to scale by the one `GlobeSpaceRenderSystem`
  (`editor.runtime.globespace`, `editor/globespace/GlobeSpaceShader`) after the globe with the globe's own rays: the
  game's own stars (`sky/util/StarField.glsl`, shared with the game's sky), the sun at its true direction and apparent
  size, the moon at its distance and radius in world radii (the calendar's moon `distance` and `radius`), tidally
  locked, lit in its phase and eclipsed in the world's shadow, and single-scattered air (Rayleigh and Mie, each as clear
  straight up as Earth's air, the material's defaults, its thickness the world's `atmosphere_scale_height`, the same air
  the game's sky thins by as the camera climbs, `SkyColorSystem`). Every place comes from the game's clock through
  `CelestialUtility.resolveGlobeDirection`, so the sun stands over the place where it is noon. A new body or a view of
  one draws through it, never a renderer of a window's own.
- **World Map.** Shows the active world from above, its tiles generated on the fly (`MapManager`). A globe world is
  shown on its globe, orbited and zoomed by the shared view camera, anchored in the middle as the World Editor's globe
  is (either button turns it, neither slides it), the two sharing one view: the tile pyramid stands on the block cube's
  faces, refined per tile by how large it shows and culled at the horizon (`MapManager.resolveGlobeView`), each tile
  drawn as a ray-cast quad kept to its square of its face (`editor/worldmap/WorldMapGlobeTileShader`). Its layers in the
  Layers tab are Player over Weather over Day And Night, each shown or hidden by its eye (`WorldMapLayerSystem`), never
  a button of the map's own; the overlays lie over the world's image, on a globe a whole number of texels to each face
  (`MapOverlayBranch`). Every globe view, the World Editor's and the map's, casts its rays and projects through one
  `GlobeViewStruct`.
- **Content.** Entities and races, like all content, are picked in the Hierarchy and edited in the Properties tab.
- **Node graphs.** Every graph of nodes is drawn by the one `NodeGraphSystem` (`editor.runtime.nodegraph`,
  `menus/editor/NodeGraph.arpg`), as a node editor draws one: the window implements `NodeGraphSource` (its revision,
  the graph as a `NodeGraphStruct` of nodes, their lines and links, the card clicked handed back by its key, and the
  status line), and the system lays the cards out in columns from the links itself (a node one column past the first
  node linking to it, trailing nodes last), draws every link as a line with an arrowhead, a twin running back beside
  it, and slides the graph under a drag on its empty ground. Cards are made again only when the graph's shape changes,
  so a value dragged in the Properties tab only rewrites text. A new graph is a new source, never a canvas of its own.
- **Blend Tree and Blend Preview.** An animation tree is built in the Blend Tree, the layer picked drawn as a node
  graph the way an animator draws a state machine (`AnimationTreeGraphBranch`): Entry, listing the node each movement
  state, action and the default enters and linked to each; every node, listing the clip or blend space it plays and
  linked to the nodes it cross-fades into; and the layer's Output and Bone Mask last, every node feeding the Output,
  with the Transitions card listing every cross-fade. A card clicked opens its values in the Properties tab (the
  layer's blend, the node's clips, the state map, the mask, the transitions). The Layers tab lists the tree's layers,
  topmost first, each a group holding its nodes, a layer or node picked there opening the same way. While either tab
  is worked in, the Palette tab lists every entity whose race moves by a tree: one picked opens its tree (its race's
  default gender's) and plays it on that entity in the Blend Preview, the 3D view whose Properties rows also simulate
  the character's state, parameters and actions. `AnimationTreeEditorManager` holds what both share.
- **Tree Planner and Tree Viewer.** Trees are built in the Tree Planner, the generator a species grows by drawn as a
  node graph (Tree, then Trunk and Growth, the Trunk's Limbs and Wood, the Limbs' Twigs and the Twigs' Leaves, each
  card listing the species' values for its stage), and seen in the Tree Viewer. While either is worked
  in, the Palette tab lists every tree species, the one picked being the Hierarchy's too; the planner's Properties tab
  holds the fields of the node clicked in its graph (`lod_seed` under Tree), each with a slider and a typed value, and
  the viewer's the species' whole entry. The viewer's LOD levels are its layers in the Layers tab; both tabs share the
  Tools tab's Preview actions (New Seed, Younger, Older) and the File menu's New, Duplicate, Save and Revert
  (`TreeViewerManager` holds what they share).
- **Architecture Builder** (`editor.bootstrap.architecturebuilderpipeline`, under Planners in the World menu). An
  architecture is a style blueprint: its `blocks` fill the block slots constructs name in their palettes (`"slot":
  "siding/wall"`, the block named being the one laid where no architecture fills the slot) and road constructs name
  for their surface, shoulder, base, bridge and tunnel (`street/surface`, `road/bridge_deck`), and its `furniture` fills
  furnishing tables (`beds/Parents`) with one item of its own, so every construct and road a settlement stands up takes
  its look (`ConstructStampBranch`, `RoadStampBranch`, through `ConstructPlacementUtility.resolveBlockID`, the
  architecture carried on `LayoutPlanStruct` and `RoadPathStruct`). Every construct can be built in every
  architecture: an architecture names no constructs, roads or roles of its own. The slots are the tab's layers in the
  Layers tab, Blocks over Furniture, each grouped (Siding, Roof...; Beds, House...); the slot picked shows in the
  viewport, a block as a wall of its pieces and furniture as its piece, a group or kind every slot it holds. The
  Palette tab lists every architecture, then what the slot picked may take (As Built first), a row chosen filling
  it through `InfoManager.editEntry`; the Properties tab holds the whole entry; the File menu makes, saves and reverts
  (`ArchitectureBuilderManager` holds what is shared). Only a whole bare block takes a slot.
- **Constructs.** Everything a world stands up from authored blocks is a construct (`assets/constructs/`, the Constructs
  schema, `ConstructManager`), each of a `type`: `simple` stands whole, scattered by its frequency or set on a layout's
  lot; `partial` is one piece of a larger whole, placed only by a layout, its `connectors` (each named, an `entrance` or
  an `exit`, a `socket`, an `offset` from its origin and a horizontal `facing` out of it) saying what it joins: an exit
  joins an entrance of the same socket, the piece joined turned to face back through it and stood one block past it
  (`ConstructPlacementUtility.resolveJoin`); `road` lays no blocks and holds a `road` (width, weighted surface,
  shoulder, base, clearance, grade, bridge and tunnel) run along a planned centreline. A construct's `tags` are the
  roles a layout draws it for (`house`, `tavern`, `outpost`, `street`, `road`, `path`...), at its `weight` among the
  constructs of its type sharing the tag (`ConstructManager.drawConstruct`); a settlement's roads are the road
  constructs tagged for each kind, one drawn per architecture (`ConstructManager.resolveRoad`, a path falling back to a
  road and a road to a street). There are no construct lists and no road types.
- **Drawn constructs.** A construct drawn at the land drafting table keeps its `drawing` and is built from it as it
  loads (`ConstructDrawingBranch`, through `ConstructBuilder`), like any construct after: storeys of
  `CONSTRUCT_DRAWING_STOREY_OCTANTS` octants, each listing packed octant cells (across in the low 12 bits, along in
  the next 12, a byte of the cell's own above: a stair's turn or a cell's wear) for `floors`, `walls`, `half_walls`,
  `railings`, `windows`, `doorways`, `stairs` and `wear`, its `roofs` (each `flat`, `shed`, `gable` or `hip`, a
  `pitch` in octants risen per octant run, a `turn` and its `cells`, raised from the storey's top, gable ends walled)
  and its `furniture` (a furnishing on a cell of its floor), every octant built in the material its role names in
  `materials` (`wall`, `window`, `beam`, `stair`, `roof`, `floor`: a whole bare block, slotted so any architecture
  dresses it). Nothing in a drawing is required or mirrored, so ruins, wings and towers are drawn as they are; wear
  crumbles a storey from its name seed, the same way every build.
- **The structure drafting table** (`ConstructDraftManager`, `worldpipeline.constructdraftmanager`, on the shared
  drafting core of `.claude/docs/Crafting.md`) is the engine side the game's table and the editor's tab both work
  through: storey by storey, its tools (`ConstructDraftTool`) paint floors, walls, half walls, railings, windows,
  doorways, roofs (kind, pitch and turn in hand) and wear, and set down stairs and furniture; a click lays one cell, a
  drag every cell between, never a line from a click. Nothing is mirrored and nothing but the shared unlocks
  (`structure/<tool>`, `structure/furniture/<furnishing>`) is checked. The sheet always keeps
  `CONSTRUCT_DRAFT_BORDER_CELLS` clear around what is drawn, so drawing in the border grows it, and zooms in toward
  the cursor down to a single room. Structures save as drawn constructs (`display_name` in the drawing) to
  `assets/constructs/drawn/` for the editor (written through `InfoManager.writeDocument`, the tab's
  `DraftAssetWriter`) and the player's `Saves/Structures/` in the game. The runtime only shows the sheet and hands on
  input (`application.runtime.structuretable`: `StructureTableSystem`, its dialogs and its render on the ship table's
  paper, `menus/StructureTable.arpg`), opened in the game by an item whose `station` is `architect` (the Architect's
  Table) and in the editor by the Structure Table tab (under Planners in the World menu). **The player is in charge in
  the game:** nothing the game's table lays is random. An authoring tool (`ConstructDraftTool.isAuthoring`, Wear so
  far) is the editor's alone, its button in the `Authoring` menu only the editor's table opens, and the game's table
  refuses it; furniture always stands. Randomness belongs only to what generation stands up (ruins, castles).
- **The builder's bench** (`ConstructSiteBranch`, through `ConstructDraftManager`'s Site methods and a
  `ConstructSiteInstance`) is where the player places structures, opened by an item whose `station` is `builder` (the
  Builder's Bench; `application.runtime.structurebench`, `menus/StructureBench.arpg`, the map on the ship table's paper
  as an easel's canvas). It surveys the `CONSTRUCT_SITE_BLOCKS` square about the player on the map thread, a texel a
  block, homed on the player's chunk so a globe answers as a torus does: the ground sampled and shaded as the World
  Map's, water, and every block a settlement, a road or a placed construct takes. It lists the player's kept structures
  (registered as constructs under `saved/` as the game starts and on every save, `ConstructManager.addSavedConstruct`)
  and every simple construct or partial piece on land whose `structure/build/<construct>` unlock the player holds (open
  once the construct is discovered, `isLocked` with `construct/<construct>`), sorted by name; the map is tinted green
  wherever the one chosen, at its turn, fits (inside the square, on nothing taken, dry for a land construct, its corners
  and anchor within its slope rule or `CONSTRUCT_SITE_MAX_SLOPE_BLOCKS`) and red elsewhere. Placing adds a player's
  placement (`WorldManager.addStructurePlacement`, kept apart from the world's own and written through `SaveManager` to
  the world's `Saves/Worlds/<World>/Placements.arpg`, never to the world's companion file), which generation stands up
  as it stands hand placements, and streams the world and map about it again. The player's own structures show blue:
  Pick Up (sprint or the right button) takes the one under the cursor down and chooses it at its turn to be placed
  again, which is how a structure is moved, and Take Down only takes it down (`WorldManager.removeStructurePlacement`).
  A settlement's buildings and the world's own placements are never the player's to take. A structure may also be set
  inside one of the player's own (a room, a hall, a tower's floor): its footprint kept within that one's on a storey it
  holds (the level bindings or Storey buttons, `CONSTRUCT_SITE_STOREY_BLOCKS` a storey), standing on that floor, the
  anchor's block kept in the placement (`y`, `WorldPlacementStruct.hasAnchorY`) so generation stands it there rather
  than on the ground; a structure holding another is taken down only once what stands inside it is. A piece found in a
  castle or a dungeon is built as its formula builds it: every open exit of the player's own pieces the piece chosen
  joins by an entrance of the same socket (`ConstructPlacementUtility.resolveJoin`, the first entrance taking each exit)
  is tinted green across the blocks the joined piece would cover, clear of everything taken and of the player's other
  structures; placing there stands it turned and raised as the join puts it, so a modular house or a castle grows piece
  by piece. Nothing is random.
- **Layouts.** The shape of every place a world stands up from constructs is a layout (`assets/layouts/`, the Layouts
  schema, `LayoutManager`), its `kind` naming the formula that plans it: `village` grows round a centre role ringed by a
  round street, its spokes, lanes, lots, overpasses, wall and outposts laid with simple constructs drawn by tag and road
  constructs drawn by kind; `dungeon` (its `dungeon` object) stands a partial construct drawn by its start role at the
  site and joins pieces drawn by its fill role exit to entrance, growing outward at random from open exits up to its
  piece count, a second exit followed at its branch chance, each piece kept out of the others' volumes and within the
  layout's radius, then lays its end role's piece at the deepest exit left and caps every other
  (`SettlementDungeonBranch`); a piece standing below the ground is buried and never drawn from afar. A settlement is a
  village layout stood up in a world (`SettlementManager`, the free site's architecture drawing from the village layouts
  its `layouts` names, every one when it names none); a world's hand placement of kind `settlement` names a layout, a
  dungeon's included, so the Settlement Planner lists every layout. There are no settlement types.
- **Construct Editor** (`editor.bootstrap.constructeditorpipeline`, under Planners in the World menu). Builds a
  construct as a voxel modeller builds a model, drawn through the sub-voxel grid mesher (one part to each tile, partial
  blocks by their octants). Its layers are a stack, as a painting tool's: each (a floor, a roof, any alteration) is a
  part of the construct (`parts`, lowest first, a higher one winning a cell both lay; the palette shared), added,
  deleted, moved up and down and renamed by the Layers tab's icons and keys, its eye hiding all it lays in the editor
  only. Every layer holds five fixed jobs, never deleted: Blocks, Coverage, Contents, Furniture and Entities, each
  worked with Hand, Brush (Size in blocks; Strength gives a covering's level), Place, Fill (every cell of the layer
  joined to the one struck and laid alike) and Pick; Brush, Place and Fill take away while Ctrl is held
  (`ConstructEditor/InvertStroke`), as the Item Editor's Brush digs, and there is no Erase tool. The Brush paints
  freely; Place builds as a player would, by the game's own rules: a click lays one block or octant
  (`SubBlockUtility.resolvePlacedMask`, never into space furniture claims), stands furniture only where its turned shape
  meets no solid octant or other furniture, stands an NPC in an open cell or paints what the block may take, and with
  Ctrl takes away only what a blow breaks (a subdivided cell octant by octant, never an unbreakable block;
  `ConstructRuleBranch`). While Place is the tool the cell, octant or furniture ghost a click works is shown as the game
  shows its placement preview, through the game's own `PlacementPreviewRenderSystem`
  (`VoxelPreviewSystem.getPlacement`): green where the game takes it, red where it refuses, black on what breaks. On
  Blocks the Tools tab's Piece option lays whole blocks or their sub-block octants (`SubBlockUtility`, the ray walked at
  that resolution and the octant struck laid), an octant joining only a cell of the same block and only a block of full
  geometry taking octants. A press becomes a drag only once the pointer has gone `TOOL_CONSTRUCT_DRAG_THRESHOLD_PIXELS`,
  so a click lays one piece, and a drag stays on the plane its first stamp lay on (Coverage and Contents follow the
  ground instead), so it never stacks pieces toward the camera. The Palette tab lists every construct but the roads (the
  Layout Planner's Roads), then for Blocks the architecture it is shown built in (As Authored first), that
  architecture's slots, the construct's own block entries and every block; for Coverage and Contents every covering or
  content after None, painted only where the game takes it (`ConstructPaintBranch`); for Furniture every furnishing
  table, the loot its containers are filled with and its turn (stood against the face struck, drawn as the
  architecture's piece where it fills the table); for Entities every NPC (a marker post in its cell). Cells are keyed
  from the construct's corner and never lie below zero: building past the low edge shifts every layer and the origin up
  together, furniture and NPCs, placed from the origin, holding. Every stroke and layer change is one step of the
  editor's own Undo and Redo and is written through `InfoManager.editEntry` (`ConstructDocumentBranch`, the construct's
  own layers, blocks, furnishings and spawns folded into its parts); the Properties tab holds the whole entry (placement
  rules, terrain, biomes, each furnishing's chance).
- **Connections** (`ConnectionsContext` and `ConnectionsManager`, in the Construct Editor's pipeline and runtime folder,
  under Planners in the World menu). Joins partial constructs by their connectors, as the dungeon formula joins them,
  to see how pieces meet. The Palette tab lists every partial construct, those that join the piece picked either way
  marked; a row clicked joins at the layer picked, and a row carried out and let go over the tab, or over a row of the
  Layers tab (`ConnectionsDropProvider`, `LayersManager.findDropLayer`), joins there: at an exit by an entrance whose
  socket matches, at a piece by its first free exit that takes it; the first piece stands alone at the origin. The
  Layers tab lists the assembly, each piece (with where it stands and its turn) holding its connectors and each exit
  the piece joined at it; Delete there takes a piece away with all beyond it, or a connector off its construct. The
  Tools tab's Add Entrance and Add Exit add a connector to the piece picked's construct and Next Join steps which of
  its entrances it joins by; the piece picked is the Hierarchy's selection, so the Properties tab holds its construct's
  whole entry, its connectors' offsets, facings and sockets among it. Every connector edit is written through
  `InfoManager.editEntry` and rebuilt live, the assembly settling again (a piece whose connectors no longer join taken
  away); Save and Revert act on the piece picked's file. The viewport shows every piece as it stands, its entrances
  green and exits orange, and the pieces that join the one picked blue.
- **Voxel previews.** The Architecture Builder, Construct Editor, Connections tab and Layout Planner each lay what they
  show into their window's `VoxelPreviewSystem` (`editor.runtime.voxelpreview`; blocks by tile and octants, boxes of
  sub-voxels, items at their corner), which meshes it and is the view camera's subject, and draw it through
  `VoxelPreviewRenderSystem`; a block's tile comes from `VoxelPreviewUtility.resolveBlockTile` (`resolveLaidTile`, none
  for air). A tab may also lay blocks into the preview's overlays (`EditorSetting.VOXEL_PREVIEW_OVERLAY_*`: highlight,
  entrance, exit), each meshed alike and drawn see-through in its own material over what is laid. Content listed in a
  Palette goes through `PaletteRowUtility.addEntryRows`. A new voxel tab reuses them, never a viewer of its own. A tab
  that edits what it shows holds the frame while the same content is edited (`VoxelPreviewSystem.setFrameHeld`, the
  Construct Editor's), so the camera never reframes, and seems to zoom, as the content grows.
- **Layout Planner** (`editor.bootstrap.layoutplannerpipeline`, under Planners in the World menu). Designs how a
  layout lays itself out, as the Tree Planner designs trees: the layout's nodes are its layers in the Layers tab, Layout
  the root and, for a village, Ground, Streets, Roads, Lots, Overpasses, Wall and Outposts under it, for a dungeon
  Ground, Roads and Dungeon (its piece count and branch chance, and its Start, Fill, End and Cap roles, each stepped
  round every tag a partial construct carries, End and Cap after None), each labelled with what its fields
  say, the eyes of Streets, Lots and Wall hiding what they lay in the preview. The node picked opens its numbers and
  ranges in the Properties tab (`LayoutPlannerParameter`) and its Center and Fill roles, each stepped round every tag a
  simple construct carries (`LayoutPlannerRole`); the extra roles list stays the Info Panel's. The Roads node holds the
  road constructs instead (`LayoutPlannerNode.editsRoad`): its Road row steps street, road and path, and its numbers
  (width, clearance, grade) are those of the road construct the preview's architecture draws for that kind
  (`ConstructManager.resolveRoad`); a road's blocks, bridge and tunnel stay the Info Panel's. Every road construct
  and partial construct edited, there, in the Connections tab or in the Info Panel, is rebuilt live
  (`ConstructManager.rebuildConstruct`, its revision settling every
  settlement cell again), the active world restreaming; Save and Revert act on the file the node picked edits. There
  is no Road Planner. Every planner's numbers and choices share one path: a field enum implements `PlannerParameter`
  and is read, stepped, set and shown through `PlannerFieldUtility`, in the content's entry, so it is rebuilt live. The
  viewport shows the layout as generation plans it (`SettlementManager.planPlacement`, once the design, its road
  constructs or the world have rested `PLAN_REST_FRAMES`), at a place the world names and a numbered variant (the
  Tools tab's Next Site and Next Variant), in the architecture the Palette tab picks below every layout (As The Ground
  Picks first): every lot's construct built in that architecture and turned as it stands, roads at their width and
  walls at their height, all rasterized into one sub-voxel grid and greedily meshed. Only layouts and architectures the
  game has registered are planned.
- **Style Builder** (`editor.bootstrap.stylebuilderpipeline`, under Vehicles in the Assets menu). Builds ship styles
  as the Architecture Builder builds architectures: the style's slots are its layers in the Layers tab (the Hull holding
  its four bands from the keel up, then Decks, Walls, Rails, Roofs, Spars, Sails, Flag, Rigging, Glass and Iron, each
  labelled with the material painting it), the viewport shows every slot as a cube of its material in the shared voxel
  preview, the slot picked standing taller; a material carried out of the Materials tab and let go over the tab paints
  the slot picked (`MaterialDropProvider`, only a game texture); the Palette tab lists every style, then the slot
  picked's As Built; the Properties tab holds the whole entry and the File menu makes, saves and reverts styles, every
  fill through `InfoManager.editEntry` (`StyleBuilderManager`). Its status line counts the different materials the
  style paints and warns past `SHIP_STYLE_MATERIAL_WARNING`.
- **Tree impostors** (`editor.bootstrap.treeimpostorpipeline`). Every species' impostor is baked by the editor, as
  SpeedTree bakes billboards: its shared tree, grown in full from its `lod_seed`, drawn from 8 by 8 hemi-octahedral
  directions into an albedo and a normal atlas, BC7, written to `assets/bakedimpostors/<Tree>.arpg`
  (`TreeImpostorArpgUtility`). At editor start every species whose impostor is missing or stale (its `source` checksum
  of the bake and the species' file) bakes a view a frame in the background; a species saved through any window bakes
  next (`InfoManager.addSaveListener`). The Tree Viewer's status line says what bakes. Commit the baked files with the
  trees; the game reads them and draws every tree at the impostor stage (from the Shared Tree LOD on, the one last
  stage of the ladder), distant terrain's included, as one GPU instance of its impostor (`TreeImpostorRenderSystem`),
  the three nearest frames blended, crossfading with its mesh through the trees' dither.
- **Character tool tabs.** Making a race's character is split into Appearance, Equipment, Hair, Mesh, Topology,
  Sculpt, Weights, Paint, Rig and UV (see `.claude/docs/CharacterEditorPipeline.md`), all sharing the region, bone and
  vertices selected. The Appearance tab's Properties rows hold every slider and control, and the Rig tab marks which
  bone channels are sliders. The Hair tab grooms strands painted with the material chosen in the Materials tab. Every
  bone the Palette tab lists (Mesh, Weights, Rig) has an eye, as a layer has (`CharacterViewRowKind.EYE_ITEM`,
  `CharacterEditorManager.toggleRowEye`): shut, it hides the bone, every bone under it and the vertices they carry most,
  the bones below keeping their own eyes as a hidden group's layers do.
- **UV Editor.** Lays out the UVs of the faces the UV tab selects.
- **Shared beside them.** The Properties tab (also the Animation Editor's); the Palette tab, the colour wheel holding
  the paint colour every painting window shares over the maps of the image worked (the texture painted, or the Image
  Editor's image), the colour's sliders in the Properties tab while the Palette was worked in last.
- **Image Editor** (under Textures). Paints layered images as Krita does, its layers in the Layers tab and its maps in
  the Palette tab (see `.claude/docs/ImageEditorPipeline.md`).
- **Recorder.** The transport and nothing else: Record, Play, Pause, Stop and the Loop switch (which runs playing round
  the range marked with I and O, or the whole media file), the clock, and the status line saying what they did or why
  they could not. A take records whether or not the game is paused, so the pause menu that frees the cursor never
  stops it; music plays with no Preview tab, through the Recorder or Timeline tab. Back is a Recorder shortcut. Stop,
  as Premiere's, never sends the Preview back: stopping a take or playback holds the Preview at the playhead (the take
  saved), so Play or Record picks up from there and scrubbing shows the timeline there, and the media file can be
  edited, undone and redone while it is held; Stop again (or opening another file) ends the session and the Dev window
  returns to where it stood (`RecorderManager.stop`).
- **Timeline.** The clips, laid on lanes as Premiere lays them: five at first and one more each time the highest takes
  a clip, each strip only its number and the name its ... gives it. Its title names what is open. Once zoomed, its
  view scrolls under the cursor with a left drag on its empty lanes or a right drag anywhere over its lanes or ruler,
  clips included. Its tools are Hand, Select and Cut (`ToolCanvas.RECORDER`): with the Hand every left drag on the
  lanes, the Keys rows or the graph only moves the view, as Premiere's Hand does (`RecorderManager.isHanding`). A
  filter from the Filters tab is dropped on a clip as a transition is dropped on an edge, and the clip's bar names it.
- **Keys and Keys Graph.** The Keys tab is the Dope Sheet and the Keys Graph the Graph Editor, as Blender names them.
  The Keys tab holds the rows of the layer picked in the Layers tab, and for an animation it is a dope sheet as
  Blender's is: a summary row for every bone and morph marking every key it holds, the one picked (in the Layers tab,
  the Animation Editor or by its name here) marked, with a row for each of its values under it; its values (position,
  rotation and scale on each axis) are also listed in the Properties tab at the playhead, each keyed there when
  changed, with the one the graph shows chosen there; the Keys Graph the curve shown, a key clicked twice freeing or
  joining its handles. One selection of keys spans every curve (`RecordingKeySelectionStruct`), whichever tab picked
  them, and the same keys show selected on their rows, their summary rows and the graph: a key clicked on a value's
  row, or every key a bone or morph holds at a moment clicked on its summary row, is selected alone, with Shift added,
  with Ctrl taken out; a left drag on nothing boxes the keys of every row it crosses (or, on the graph, the curve's
  keys within the moments and values), Shift adding and Ctrl taking out; Ctrl+A selects every key the tab lists. The
  keys selected drag together, all along in time and those of the curve shown also in value on the graph; the
  Properties tab moves them all to a typed time, sets the shown key's value and gives them all a mode; Delete deletes
  them; Ctrl+C copies and Ctrl+V pastes them at the playhead onto the same values of the take shown. A right drag over
  the rows or the graph moves the view (on the graph its values too). This holds alike for a media file, a song, an
  entity's animation and an item's, all edited on the same tabs. Each opens its own menu through a shared
  `RecorderRowSystem`, and the pane tab worked in last is the one the recorder's deletes act on.
- **Recording in the shared tabs.** While any Recorder tab is worked in, the Palette tab lists every media file, video
  and music alike, most recently changed first under its folding Media header, the open one marked, a file pressed
  opened and dragged onto the Timeline's lanes laid nested, then every take of the open recording
  (`RecorderManager.buildTakeRows`, `dragPaletteRow`), a take pressed picked for the take actions and dragged onto the
  Timeline's lanes to lay it; File, New, Duplicate and Delete make, copy and delete media files. There is no Recordings
  tab, and no media file is renamed. The Layers tab the selected clip's take's tracks (camera, player, characters,
  items, vehicles, weather, clock, sounds), the one picked what the Keys tab shows. The Recorder tab's own layers are
  the channels, each eye open while the next take records it, and the Preview tab's are the channels drawn or heard on
  their own (`RecorderChannel.HIDEABLE`: Player, Characters, Items, Vehicles, Interface, Sound; the Camera, Weather and
  Time have no eye), each eye showing or hiding what the channel draws or sounds in the Preview, live or played from the
  timeline alike (`DevPreviewLayerSystem` handing each to the window's own system: `PlayerRenderSystem`, `NpcSystem`,
  `ProjectileSystem`, `VehicleSystem`, `SoundListenerSystem.setSilenced`, the interface left out by
  `DevRecorderOverlaySystem`), as an eye does on any layer; a shown channel plays from the timeline during a session
  (`buildChannelLayers`, `getPlayedChannels`); the export renders what the Preview shows. The Tools tab holds every
  take, clip, key, sound, transition, filter and node action. The Properties tab lists the export first, then the clip's
  channels, mute, time ramp and filter (the lane and clip selected, its mix too) while the Recorder or Timeline is
  worked in on a media file (an animation clip has no mix: only its layer's name), the file's tempo, meter and key while
  the Recorder is, and the keys selected first (their time and value, moved together, and their mode) while the Keys or
  Keys Graph is. Delete removes what is selected in the pane worked in last; Edit, Undo and Redo (Ctrl+Z, Ctrl+Y) step
  through every edit of the open recording (`RecordingHistoryBranch`); File, Export exports.
- **Filters** (`FiltersContext`, under Transitions in the Media menu). Every photo filter photo mode offers but the
  plain one, the one picked marked with its contrast, vignette and grain; a filter dragged onto a clip lays it over
  everything the clip shows (`RecorderManager.placeFilter`), or the Tools tab's Apply Filter lays the one picked on the
  clip selected, and the clip's Filter row in the Properties tab changes or removes it. The Preview lays the filter of
  the outermost clip holding one on the way down to what plays, faded in and out with that clip's transitions as its
  sounds are (`PostEffectsSystem.blendPhotoLook`), and the export renders it.
- **Note Library** (under Library in the Media menu, with the Sound Library). Empty until an instrument or a note set
  is picked in the Hierarchy, then the notes it plays, each sounded by its button and dragged onto the Timeline as a
  note clip that is stretched and cut like any clip. A library's drag, like Record, makes a media file when none is
  open.
- **Dialogue Trainer** (`DialogueTrainerContext`, under Training in the Dialogue menu). Trains the dialogue models on
  talks held in the Preview as the game holds them, on the game's own talk board, as the Recorder drives the Preview:
  Play and Stop along its header with the Detect Tags switch, the status line beside them, and below either the words
  of a line said that may be swapped for tags (a button to each tag, then Send and Edit) or, while an answer waits, a
  button to each verdict with its icon, those that accept first. The Palette tab lists the tags, clicked or dragged
  into the Preview to type them, then every talk trained under its topic; the Layers tab the talk picked, a group to
  each turn holding every answer given to it; the Properties tab the answer picked, and for the one waiting its
  `Meant` and `Better Reply` choices; File, Save writes the lessons (`DialogueTrainerManager`, see
  `.claude/docs/Dialogue.md` §8).
- **Scene Assets** (under Preview in the Debug menu, `editor.bootstrap.sceneassetspipeline`). What the Preview tab shows
  as it runs: the block under the crosshair in full (block, biome, face hit and every face's texture with its pack,
  material, shader, position) and every block, biome, texture, material and shader in view, from a grid of rays
  `DevSceneAssetsSystem` casts across the view about once a second while a Scene Assets tab is open. A row naming
  content opens it in the Properties tab.
- **Preview read-out.** While the Preview (`DevContext`) was worked in last, the Properties tab reads out where its
  player stands and what the world does around it (`DevInfoSystem`, `menus/editor/DevInfo.arpg`): world, chunk, place in
  the chunk and whole position, biome, latitude, clock, local solar time and day length, altitude, the air above and the
  horizon's dip, the sun's and moon's places and how much the air flattens the sun, the weather, and the life of the
  resident its player faces (name, age, the days it was born and dies on, its generation and how it came to live there,
  its place in its household, and how many things its household keeps and is short of), refreshed in place
  `DEV_INFO_REFRESH_SECONDS` apart. A new value is a new row there.
- **Animations are edited on the same timeline.** There is no animation timeline of its own: the Pose Editor
  (`AnimationEditorContext`, the one tab that poses a character; the modelling tabs' edit pose is posed on the Mesh and
  Weights tabs) is the viewport, showing the character chosen (the player at first) posed at the Timeline's playhead,
  its race opened in the modelling tabs whenever a clip opens or the character changes
  (`AnimationEditorManager.openCharacterRace`), so the model posed is the model they edit, beside the Recorder,
  Timeline, Keys, Keys Graph and Layers tabs. While animations are worked on (the Animation Editor worked in since any
  Dev window) the Palette tab lists the clips on that character's rig, one folding header to each folder they lie in
  (`AnimationEditorManager.buildPickRows`), the Properties tab the open clip's entity, rig, length and looping; a clip
  clicked there or picked in the Hierarchy opens on the Timeline in the media file's place (saved first), each of its
  layers (its own tracks and morphs, then every part a stamp joined) a clip on a lane of its own, together the one clip;
  the layer pressed is the one whose bones (nested as the rig nests them) and morphs the Layers tab lists, each axis of
  each channel a curve on the Keys and Keys Graph tabs, keyed, moved and bent like any take's; Record turns the
  recording of keys on and off as Blender's record button does, and only while it is lit does posing in the Animation
  Editor key the bones moved at the playhead; the media tools never list animations nor the animation tools media files;
  the Recorder plays it, Undo and Redo step one history for every edit of it, a pose drag one step, and the bone picked
  in the Layers tab is the Animation Editor's and the other way round (see `.claude/docs/CharacterEditorPipeline.md`,
  Animation). Its clip is never moved, cut or recorded into, and it saves, reverts and deletes as content.
- **The one exception** is what the editor shares with the game: the Shipwright (the drafting table), the Structure
  Table (the architect's table) and the Designs tab (the painter's easel, painting the game's own ship designs into the
  `designs` texture pack) keep their own tools and layout, as the game's tables and easel are the very same. The
  Structure Table's storeys are layers in the Layers tab and the Properties tab holds the construct's entry. The shared
  tabs drive the Shipwright as well, without changing the game's table: its decks are layers in the Layers tab (top
  first, the one drawn picked), the options of the catalogue's tab open are the Palette tab's rows under their sections
  (a row picked taken into the hand as its tile is, `ShipwrightPaletteBranch`), and the Properties tab holds the
  vehicle's entry.
- **Layouts are the user's.** Every layout lives in the user's `bin/editorLayout/` folder and is listed in the Layouts
  menu as Photoshop lists its workspaces (`LayoutManager`); the editor ships none. Only when the owner hands over
  layouts of their own to ship are any added to the project.

## Viewports

- **Editor viewports share one camera.** Every 3D editor viewport creates `ViewCameraSystem`
  (`editor.runtime.viewcamera`), and its context implements `ViewCameraProvider`, naming the `ViewCameraSubject` it
  frames (shown, centre, bounding radius). Left drag orbits, right drag pans, the wheel zooms. A tool takes a click only
  when it acts on something and claims it (`EditorInputSystem.claim` / `takeClick`); the camera reads input in
  `lateUpdate` and drags only on unclaimed presses. The one exception is a globe world's globe in the World Editor and
  the World Map, an anchored subject (`ViewCameraSubject.isAnchored`): it stays in the middle of the view and the right
  drag turns it as the left does, so the left button stays the tools', the two tabs sharing one view. **Stacked tabs
  that look at the same kind of thing share one view, always.** `ViewCameraProvider` makes every viewport name its kind
  (`getViewCameraShare`, `EditorSetting.VIEW_CAMERA_SHARE_*`: Character for the modelling, Item, Pose Editor and Blend
  Preview views, World for the World Editor and World Map, Voxel for the voxel planners, and one kind each for the Ship,
  Tree and Material viewers) and hand over its `ViewCameraStateStruct` (`getViewCameraState`), so the compiler refuses a
  viewport that does not; `VIEW_CAMERA_SHARE_NONE` only where nothing else looks alike (the look tabs). The tab shown
  hands its view to the others behind it (`ViewCameraSystem.shareStack`, the stack from `TabManager.getStackOf`); tabs
  in separate docks look independently. A flat view (a torus world's World Editor image and World Map) shares through
  the same struct's plane, its middle and zoom in blocks (`setPlane`, `isPlaneMovedFrom`): each flat view takes a plane
  handed to it and hands on every move of its own, converting to its own units. A new kind of view adds a kind; never a
  viewport camera of its own and never a share of a view's own. Every such viewport also creates `ViewGizmoSystem` after
  its menu system: the axis gizmo in its corner (`menus/editor/ViewGizmo.arpg`), as Blender's navigation gizmo, whose
  bubbles snap the view along an axis (again for its opposite) and whose middle centres it; never a gizmo of a tool's
  own.
- **Selections carry the transform gizmo.** While Move, Rotate or Scale is the tool, red, green and blue handles stand
  on the selection (arrows, rings or cube-ended shafts, the tool choosing which, a fixed size on screen), and a press
  on one drags the selection held to its axis through the tool's own transform. Every character viewport creates
  `CharacterGizmoSystem` (`editor.runtime.characterview.gizmo`) before the systems that drag, each of which implements
  `CharacterGizmoSource` and adds itself as it wakes: the Mesh tab's vertices, the Rig tab's bone and the Animation
  Editor's posed bone so far. It is drawn through `CharacterViewRenderSystem.addGizmoSegment` / `addGizmoCube`
  (`EditorSetting.TRANSFORM_GIZMO_*`); a tool that moves a selection uses the same handles and settings. A canvas
  whose Tools tab lists the Gizmo switch (`ToolOption.GIZMO`, the Mesh tab's so far) hides the handles while it is
  off, a press on the selection then dragging it freely, X, Y and Z still holding it to an axis.

## Layers

- **One canvas, many layers.** A window whose canvas does several jobs lists them as layers in the shared Layers tab
  (`editor.bootstrap.layerspipeline`), as Krita and Photoshop list theirs: the layer picked is the one the window's
  tools work on, groups fold what they hold, and an eye shows or hides a layer that can be hidden. The Layers tab
  lives beside the Hierarchy and Properties tabs (the Tools menu) and, like Properties, shows the window worked in
  last that has layers. This is the standard for putting several tools in one window, and the base the editor's
  image editing is built on.
- **A window that has layers** implements `LayersProvider` (its revision, title, the stack as `LayerNodeStruct`s top
  first, `selectLayer`, `toggleLayerVisible`) and creates a `LayersSourceSystem`; one whose stack the owner edits also
  implements `LayerEditProvider` (`takesLayerEdit`, `editLayers`, per `LayerEdit`). Layer
  keys are stable names (an enum's name, `region/mode`, a layer document's name), never IDs. The window keeps the layer
  picked itself and every system reads it there; a layer picked hands its tool canvas, Properties rows and File and Edit
  table to the shared tabs through the window's own providers, which answer for the layer picked.
- **So far:** the World Editor (Players over Heights over Biomes, and on a globe the Cube and the Atmosphere under
  Players and the Moon, Sun and Stars under the Biomes, each with an eye; Players and the space layers are only shown
  or hidden, never picked), the World Map (Player, Weather and Day And Night, and on a globe the Atmosphere under the
  Player and the Moon, Sun and Stars under the rest, each with an eye), the character Mesh, Topology, Sculpt, Weights,
  Rig and UV tabs (the Body and every region within it, one region picked for all of them; every region but the Body
  has an eye hiding its vertices on the part edited, `CharacterEditorManager.toggleRegionShown`), the character
  Paint tab (the paint layers of the map painted, each above the base with an eye), the Image Editor (every layer of
  the image, each with an eye; its maps are listed in the Palette tab, never here), the Shipwright (its decks), the
  Style Builder (a ship style's slots), the Connections tab (its pieces, each holding its connectors and each exit the
  piece joined at it; no eyes), the Item Editor (every part of the
  item, each one material, the part picked being the one its tools lay; no eyes), the Blend Tree (the tree's layers,
  each holding its nodes; no eyes) and the Tree Viewer (every mesh level
  a tree is drawn at before the Shared Tree LOD setting's impostor stage, as a mesh viewer lists its levels of detail,
  LOD 0 (Full) on, then the impostor, each with an eye; all stand on one root and only the topmost layer whose eye is
  open is drawn; `TreeViewerLayerSystem`), the Recorder panes (the selected clip's take's tracks), the Recorder
  (the channels the next take records), the Preview (the channels it shows) and the Dialogue Trainer (the talk picked,
  each turn holding its answers; no eyes).
- **Up and Down** pick the layer listed above or below the one picked while the Layers tab is worked in
  (`LayersManager.stepLayer`, `assets/shortcuts/Layers.arpg`).
- **New, Move Up, Move Down, Rename and Delete** are the icons at the foot of the Layers tab, as Photoshop's and Krita's
  Layers dockers have them, and never Tools tab actions. Each icon, and its key (Ctrl+Shift+N, Ctrl+], Ctrl+[, F2,
  Delete in `assets/shortcuts/Layers.arpg`, the same keys in a window's own file), runs one `LayerEdit` through
  `LayersManager.editLayers` on the window's `LayerEditProvider`; an icon the stack shown does not take is drawn muted
  (`LayersPanelSystem.muteEdits`). So far the Construct Editor and Image Editor take every edit, the Connections tab
  only Delete, the Paint tab every edit of its paint layers (the base stays the lowest and keeps its name), and the Item
  Editor every edit but moving, its parts having no order.

## Search

- **One way to type a search.** Every search box types and matches through `SearchFieldStruct`
  (`editor.runtime.menueventsmanager.menus.search`): a click focuses it, it takes any character the editor font draws,
  matches ignoring case, shows its placeholder muted while empty and unfocused, Escape clears it and a click elsewhere
  puts it down. While one is focused the shortcuts hold off (`ShortcutManager.isWithheld`), as for every typing dialog.
- **The toolbar's search** (`EditorSearchBranch`) is a search everywhere over the toolbar menus' items, read from each
  menu's own dropdown data the first time it is used (an item is any node with an action and a name; a node whose id
  ends `_header` names the section below it), so a menu item added is found with nothing more to write. Matches list
  under the box, names opening with the query first, then names holding it, then items whose menu or section holds it;
  Up and Down mark one, Enter or a click runs the menu item's own action. Never keep a second list of the menus.
- **The Settings dialog's search** (`EditorSettingsBranch`) filters the rows of every page by name and value, each
  page under a header of its own name, a section kept whole when its name or its page's matches; choosing a page
  clears it.

## The active window

- **Exactly one editor window is active.** `ActiveWindowManager` (`editor.bootstrap.tabpipeline`) owns it: the tab
  content window focused last, through its view or its tab's chrome. Pressing the mouse in a window makes it active
  and performs the press in the same frame; the first click is never swallowed. Every consumer reads that owner (the
  File and Edit menus, the Tools tab, the Properties tab, the shortcuts, the character mode and recorder pane systems)
  and the ones that act only on some windows take the most recent of those through `findRecent`. Never keep a copy.
- **Hover-only input stays hover-only.** The wheel scrolls and zooms whatever the pointer is over, active or not
  (`EditorInputSystem.isPointerOver`); clicks, drags and keys need the active window (`isPointerActive`).
- **The active window is marked.** Its tab header is tinted and its border drawn in the theme's Active Window color,
  and a hovered inactive tab's header takes the fainter Hovered Window tint, both on the Settings dialog's Colors
  page under Window Frame.
- **Everything says what it acts on.** A shared tab or menu that acts on a window other than its own names that window
  after its text in parentheses, the one way, through `ActiveWindowManager.nameContext` (the window's tab title):
  "Properties (Sculpt)", "Palette (World Editor)", the Tools, Layers and Palette tabs' titles, every File and Edit
  item the tool takes ("Save (World Editor)"), the Tools menu's shared tabs as it opens ("Layers (Mesh)",
  `EditorBranch.refreshToolsMenu`) and the head of the hint bar ("(World Editor)"). Never build such a
  label by hand.
- **The hint bar** along the foot of the main window lists the active window's shortcuts for its current canvas and
  tool, read from the `hint`s in its `assets/shortcuts/` file (see `.claude/docs/Shortcut.md`), never hard-coded.
  It is rebuilt only when the active window, its canvas, its tool or a shortcut's keys change.
- **Text is never unreadable.** Text shrinks to fit its element no smaller than the Minimum Text Size on the Settings
  dialog's General page; past that it is cut behind an ellipsis. Docked panels never split smaller than
  `EditorSetting.DOCK_PANEL_MIN_SIZE`.
- **Tab strips shrink, then wrap.** Every tab bar (a dock's strip, the Hierarchy's tabs) lays out through
  `StripLayoutUtility`: each tab is as wide as its whole title (`ElementInstance.resolveTextWidth`) while its row has
  room; as it narrows the widest shrink first, down together to one shared width (`resolveRowCap`), each no narrower
  than its whole title at the Minimum Text Size, so every letter stays visible; and once no tab can shrink further the
  strip wraps onto another row (`resolveRowEnd`), the header growing and the content shrinking beneath it. Never a
  fixed-width strip that hides tabs, and never a second wrapping routine.

## Tools and brushes

- **Every editor tool lives in the Tools tab**, chosen there or by the shared tool keys, for whatever canvas was
  worked in last (see `.claude/docs/Shortcut.md`). A tool is an `EditorTool` on the window's `ToolCanvas`; a one-off
  operation is a `ToolActionStruct` in the canvas's action groups, run by its context through `ToolActionProvider`
  with the same key its shortcut uses. A tool or tool action is never a panel button.
- **Every tool has an emblem.** Each `EditorTool` shows its icon beside its name, the sprite named after it in
  PascalCase under `menus/tools/` (`EditorTool.getIcon`, `EditorSetting.TOOL_ICON_FOLDER`): a new tool adds its 16-pixel
  white emblem there, in the same line style as the rest.
- **Brushes live in the Brushes tab, never in the Tools tab.** The Tools tab shows tools, their actions and their
  options only. Every stroking tool on every canvas stamps with the one brush chosen in the Brushes tab, and so does
  Select wherever the canvas sizes a brush (the character Mesh and Weights tabs' vertices), selecting as much as the tip
  covers so the tools that follow act through its falloff.
- **Brushes work like Krita's presets:** soft or hard, round, square or diamond, turned and squashed, dense or
  speckled, and each listed with a thumbnail of the stroke it makes. Keep plenty of them; a new kind of tip is a new
  `assets/brushes/` file, not code.
- **Stamps live in the Stamps tab**, as brushes live in the Brushes tab: tiles of every body part with its emblem and
  name, the one in use tinted, its details below. A part chosen arms the Sculpt tab's Brush: the Brush places it
  instead of stroking, at the Brush's Scale and Turn, or lays its fur combed by Comb, and puts it down once placed or
  on Escape (see `.claude/docs/CharacterEditorPipeline.md`). There is no Stamp tool and no tab of its own. The game's
  stamps are fixed entries: nothing makes a new one yet. While the Image Editor is the canvas worked last, the tab
  lists pictures instead (every PNG in the workspace's `Stamps` folder), and a picture chosen arms the Image Editor's
  Brush the same way: it presses the picture at the click, at the Brush's Scale and Turn, then puts it down (see
  `.claude/docs/ImageEditorPipeline.md`). The tab lists only the kind the canvas worked last takes.
- **Every viewport takes the Hand**, as Photoshop's and Krita's hand: it only moves the view (`EditorTool.HAND`, key
  `H`). While it is a window's tool, `EditorInputSystem.isClicked` gives no tool a click and every press is the view's
  (`isViewClicked`): a left drag turns a 3D view (`ViewCameraSystem`) and slides a flat one (the UV and Image Editors'
  `UVEditorViewSystem`, the World Editor's view). Move always moves what is selected; it never only looks.
- **Every canvas lists its tools in one order:** the Hand first (the null tool, and so the tool a canvas starts on, as
  `ToolCanvas.getDefaultTool` takes the first), the Brush second where the canvas takes one, then the rest. Ctrl held
  inverts the Brush on every canvas (it erases, lowers or digs) through that canvas's `InvertStroke` shortcut.
- **A tool means one thing everywhere.** Raise builds up and Lower wears down, a soft brush fades its edge and a hard
  one keeps it, on whichever canvas takes them. A canvas whose values cannot blend (biome colors name biomes) simply
  does not take the tools that blend.

## Materials

- **One list of materials.** The Materials tab (`editor.runtime.materials`, under the Materials menu) lists the
  workspace material open, then every texture of every baked pack, pack by pack, as Substance and Blender list a
  material library, as a grid of tiles under each pack's header, each showing what the material looks like (its albedo,
  `MaterialThumbnailBranch`, made a few a frame, `MATERIALS_THUMBNAILS_PER_FRAME`, and kept while the editor runs) over
  its name, as many to a row as the tab's width holds. `MaterialsManager` (`editor.bootstrap.materialspipeline`) keeps
  the material chosen, which every window that lays a material reads: the Hair tab's new strands and Brush lay it (hair,
  `characters/standard`'s strand textures, draws as intended; any other is the owner's choice), the Item Editor gives it
  to a new part, the Paint tab's Brush and Fill lay it in place of the colour and the Material Viewer shows it. A row
  pressed is chosen and picked up; let go over a window that implements `MaterialDropProvider`, the material is dropped
  there once (`MaterialsManager.update` sees the release), and the Item Editor colours the part under the pointer with
  it.
- **The Hierarchy chooses too.** Content selected in the Hierarchy that names a texture (a block, an item, a covering)
  makes that texture the material chosen (`MaterialsManager.followSelection`), so the Material Viewer shows it.
- **A material is a texture set and its parameters**, as Substance and Unreal's material instances hold one: the
  texture it is made from (its base), the texture or the PNG image any of its maps (Albedo, Normal, Height, AO,
  Metallic, Roughness, Tint) is taken from instead (an image wins), and the parameters the surface shaders take (Base
  Color, Tiling, Normal Strength, Roughness Offset, Metallic Offset; `MATERIALS_PARAMETER_*`). The shader is the
  surface's own (character, item, block): a painted material is drawn by whatever draws the surface it lands on, so a
  material names no shader of its own. `MaterialSampleBranch` reads every map's image texel by texel the one way the
  material brush and Export share, and hands the same images to the viewer as editor textures
  (`MaterialsManager.usePreviewTexture`, made again only when an image changes), whose shader applies the parameters
  as the brush does. A map wanting a generated image (a normal or roughness from an albedo) takes the Image Editor's
  exported map: generate it in the Palette tab, Export, then choose the PNG.
- **Paint a material** as Substance Painter does: there is no material tool. The Paint tab's Brush and Fill paint the
  Palette's colour, or, while the Materials tab was worked in after the Palette (`MaterialsManager.isPaintingMaterial`,
  `ActiveWindowManager.findRecent`), the material chosen there in its place: working in either tab switches what they
  lay. The material is laid on every map at once, each texel taking the material's own at its UV repeated by the Tiling,
  through the brush's coverage and Strength (`CharacterPaintBranch.stamp`); a stroke is one undo step across every map
  and texture it reached. Characters, worn clothing and baked items are all painted there.
- **The Material Viewer** (`editor.runtime.materialviewer`, under the Materials menu) shows the material chosen on a
  sphere, cube, cylinder or plane, the Tools tab's Shape option (`ToolCanvas.MATERIAL_VIEWER`, a canvas-wide choice),
  lit by one light its Light tool (key `G`) turns when dragged from the shape; the camera is the shared
  `ViewCameraSystem`. While the Materials tab or the viewer was worked in last, the Properties tab holds the material's
  rows
  (`MaterialRowBranch`): a game texture's name and how to make a material from it, or the workspace material's base,
  each map's texture (From Base or any material) with a Choose Image action under it (the system's file dialog,
  starting in the workspace's Exports), and every parameter as a slider. Edit, Undo and Redo (Ctrl+Z, Ctrl+Y) step
  through every edit of the open material, a slider's drag one step (`MaterialHistoryBranch`), and Ctrl+S saves.
- **Workspace materials.** File, New names a material made from the texture chosen and writes
  `Assets/Materials/<Name>.arpg` at once (`base`, `maps` and `images` keyed by alias, an image kept by its path below
  the workspace or in full outside it, `parameters` by key); Open, Save, Revert and
  Delete work on it; Export writes its seven maps, shaped by its parameters and once across the base's size (Tiling is
  how it is laid, never baked), as `Exports/Materials/<Name>/<Name>_<suffix>.png`; Import takes them into a pack as a
  tile and bakes it through the Image Editor's one import path (`ImageEditorManager.importMaps`). Hair and items take
  only the game's textures, so while a workspace material is chosen they take its base until it is imported.

## Item Editor

- **Sub-voxel items, worked as a voxel modeller's.** Every part is one material and a layer in the Layers tab, added,
  deleted and renamed by the Layers tab's icons and keys. The tools (`ToolCanvas.ITEM`) are Hand, Brush, Wall, Fill and
  Pick; Brush stamps the Brushes tab's tip on the face struck, building, or digging while Ctrl is held
  (`ItemEditor/InvertStroke`), Size in sub-voxels (none is one sub-voxel, the usual way to work), each column of the tip
  as deep as its coverage times Strength of the Depth (one layer unless raised), so a soft tip thins at its feathered
  edge; the stamp is shown as the sub-voxels it would build or dig, merged like the item. A stroke is held to the layer
  it began on (`ItemBrushBranch`); a press becomes a drag only once the pointer has gone `TOOL_ITEM_DRAG_THRESHOLD`
  sub-voxels from it, so a click lays one stamp however the hand shakes, and a drag lays its stamps the Brush's Spacing
  apart (a Tools tab option, in sub-voxels, one by default). The Hand only looks: every press goes to the view camera.
  The mesh is greedily merged by `SubVoxelManager` as it changes.
- **Workspace items.** New, Open, Save, Revert and Delete work on `Assets/Items/<Name>.arpg`, a sub-voxel mesh file;
  Import writes `assets/mesh/items/<Name>.arpg` and makes an item naming it in the file asked for, unless content
  already names that mesh. An item of the game opens when picked in any Hierarchy tab: the item itself, the item an
  entry of a schema that names items names (a furnishing, a loot table), or the item naming the entry (an instrument),
  and saves in place.
- **Export bakes the item for the mesh tools** (`ItemBakeBranch`), as a voxel modeller exports a mesh: the greedy quads
  become a rigged mesh skinned wholly to the root of the shared one-bone `ItemRig`, every quad its own UV island laid in
  the block's texel directions and shelf-packed into one atlas (`ITEM_BAKE_ATLAS_SIZES`, up to
  `ITEM_BAKE_TEXELS_PER_CELL` texels a sub-voxel), every map the parts' materials carry baked into it part by part as a
  material-ID fill, written as `assets/textures/items/baked/<Item>_<suffix>.png`, baked and shown at once
  (`TextureManager.applyTileBake`). The mesh opens in the character tabs as the workspace model `items/<Item>`
  (`CharacterEditorManager.openBakedModel`; an open one takes it as one edit), to paint, unwrap and model as any mesh.
  Baking again lays the maps out afresh from the cubes, painting over the last bake: paint after the shape is done.
  The first modelling tab (Mesh, Topology, Sculpt, Weights, Paint, Rig, UV) made active after the Item Editor was
  worked in shows the item's model at once (`ItemEditorManager.showActiveItemInMeshTabs`): its last export when it has
  one, never baked over, else a first export. The Item Editor shares the modelling tabs' view when stacked with them
  (`VIEW_CAMERA_SHARE_CHARACTER`), its cubes and their baked mesh lying in the same block space.
  The Tools tab's Paint Item action (`ITEM_EDITOR_KEY_PAINT`) does it in one step: it exports, brings the Paint tab
  forward (`TabManager.showCharacterPaint`, a new one only when none is open) and chooses its Brush.
- **Painted items reach the game** through the mesh tabs' File, Import: an item model (`items/<Item>`) is written to
  `assets/mesh/items/painted/<Item>.arpg` and named by the item's `painted` field, which the item it paints offers
  first (the one whose sub-voxels are `items/<Item>`). The item keeps its sub-voxels for its shape, grip and contents;
  `PaintedMeshBranch` builds what it is drawn with in the painted layout (`PaintedItemVAO`: position, normal, UV,
  tile), and `ItemModelManager.resolveMaterial` draws it with the painted twin of whatever item material it is asked
  for (`ITEM_PAINTED_MATERIAL_TWINS`; a viewer of its own registers its twin, as the Ship Viewer does).
- **Rigs.** Every baked item stands on the shared `ItemRig`, so no item needs a rig, and its bones cannot be changed
  (`CharacterRigBranch.refuseShared`). The Rig tab's New Rig For The Model gives any workspace model a rig of its own:
  a copy of its rig named after it, with a rest clip and an animation tree playing it to preview it by, written and
  made known at once, the model then opening again on it; Add Child Bone and Remove Bone (or Place and Erase) then
  shape it.

## The File and Edit menus

- **Every file action lives in the editor's File and Edit menus**, never as a tool's own button: New, Open, Duplicate,
  Save, Save All, Revert, Delete, Import and Export under File, Undo and Redo under Edit. New is the one way to make
  anything: it names what it makes, and a workspace file is written at once (in the Hierarchy, New makes a new file when
  a folder is picked in a schema that keeps its entries in files, a new entry otherwise). Open picks a workspace file in
  the system's own file dialog (`WorkspaceUtility.chooseFile`, LWJGL's tinyfd), listing only the files the window takes
  (`.arpg`, and `.glb` too in the character tabs) and taking a workspace file only from the folder of the window's kind.
  New and Duplicate of a content entry open the Info dialog (`InfoDialogBranch`, `menus/editor/InfoDialog.arpg`), as an
  import dialog lays out all it needs first: the name and every plain field the entry starts with, each with the control
  that fits it, the status line naming what still stands in the way (a name taken, a unique value already used, anything
  the game would refuse; `InfoDraftBranch`), Create refused until nothing does. Delete opens it on every place the entry
  is named, each removed (from a list or a map's keys) or replaced by a name chosen, carried out and saved before the
  delete (`InfoDeleteBranch`); a schema with a replace listener (`InfoManager.addReplaceListener`) holds more than its
  entries say, so its links are only replaced: a world's image repaints a replaced biome's pixels in the replacement's
  color. Generating maps is not a file action: Generate and Clear live under the map's settings in the Palette tab. They
  act on the last window that takes file actions (`editor.bootstrap.filemenupipeline`,
  `FileMenuManager.getTargetWindow`), name it at their head and after every item it takes, and mute what it does not
  take. A shared tab (Properties, Tools, Layers, Palette) takes none, so working in it leaves the menus on the tool
  worked in before; the Properties tab's Ctrl+N, Ctrl+D, Ctrl+S, Ctrl+Shift+S, Ctrl+Z and Ctrl+Y run the File menu's
  items (`FileMenuBranch.run`), so a key there does what the menu says.
- **A tool names its actions as data.** Its context implements `FileMenuProvider`, returns its
  `FileMenuTableStruct` constant from `EditorSetting` (the branch and, per `FileMenuAction`, the method its own keys
  already run) and creates a `FileMenuSourceSystem`. Every item runs through `ElementHitSystem.executeAction` on the
  tool's window, the route its shortcuts take, so a menu item and its key always do the same thing. A new tool adds a
  table; it never adds a Save, New, Revert, Undo or Redo button.
- **The Shipwright, the Structure Table and the Designs tab keep their own buttons** because the game shares its
  tables and its easel; the File and Edit menus reach them all the same through `EditorSetting.FILE_MENU_SHIPWRIGHT`,
  `FILE_MENU_STRUCTURE_TABLE` and `FILE_MENU_SHIP_DESIGNS`.

## The workspace

- **New work lives in the workspace**, `Documents/My Games/AdventureRPG/bin/Assets/` (the game's folder holding only
  `Saves`, `Screenshots` and `bin`), one folder to each kind (`Characters` for models, `Hair` for grooms, `Items` for
  items, `Materials` for materials, `Images`, `Exports` for exported maps and, under `Exports/Hair` and
  `Exports/Materials`, exported hair cards and material maps, `Stamps` for stamp pictures, `Designs` for the layers of
  the game's ship designs, `Models` for `.glb` files, `Media` for songs and media files, video and music), resolved only
  through `WorkspaceUtility.resolveFolder`. A workspace file is not game content: the Hierarchy never lists it, and it
  reaches the game only through Import, as a painting or modelling tool's project file reaches an engine through its
  export.

## Values

- **Every number has a slider and a typed value.** A value row shows its name, a slider across its range, a box
  that opens for typing an exact value (the "manual set"), and step buttons. Dragging the slider updates the value
  and everything showing it live, in place, without rebuilding the panel.
- **Every value takes the control that fits it.** A switch (on or off: Mirror, X-Ray) is a switch flipped by one
  click and filled while on; a choice of named settings (Shape, Comb) is a drop-down naming the one in use, its choices
  listed under its row while open; only a number has a slider. A tool option declares its kind in `ToolCanvas`
  (`ToolOptionKind`: `toggle(...)`, `choice(...)` or a number range) and the Tools tab picks the row template for it
  (`ToolsSetting.TEMPLATE_OPTION_ROWS`), never a slider over named steps.
- **One slider path.** Sliders share `editor.runtime.slider.SliderUtility` (track share, step, knob); typed values go
  through the name dialog and the same setter the slider and step buttons use.
- **Every slider has a range.** A value with a declared range (a tool option, a race's shape slider in the Appearance
  tab's Properties rows) slides across it; a character, face, animation or tree value slides across a fixed count of its
  own steps centred where it stood when its row was listed, through the tool's own step, so the tool's clamps still
  hold. Either way a typed value can go anywhere the setter allows.

## The Palette tab

- **One Palette, where a tool's choices are picked.** The Palette tab (`editor.runtime.palette`) is where the window
  worked in last offers what its tools pick from, as Krita's and Photoshop's palettes and swatches are: Properties is
  for the settings of what is picked, the Hierarchy for picking content by hand, Tools for tools, Brushes for brushes. A
  window that has a palette implements `PaletteProvider`, naming its `PaletteContent` (its mode or layer may name it),
  and is followed through `PropertiesManager.getPalette`; the tab hands it to the `PaletteView` system for that content,
  as the Properties tab does. A window whose palette is a list implements `PaletteRowSource` (`buildPaletteRows`, its
  revision, templates and slider steps), the one path every listed palette takes (`RowPaletteSystem`). The contents:
  `IMAGE`, the colour wheel (`ColorWheelSystem`) over the window's rows (the maps of the image it paints, and the parts
  it picks from), for the Image Editor, the UV Editor and the Paint and UV tabs, the colour's sliders in the Properties
  tab while the Palette was worked in last; `ROWS`, the list a tool picks from (the Equipment tab's gear and anchors,
  the modelling tabs' parts, the Mesh, Weights and Rig tabs' bones, the Pose Editor's animations, the Blend Tree's and
  Blend Preview's entities, every Recorder tab's media files and takes), the Properties tab keeping that window's
  settings while the Palette is worked in; `BIOMES`, for a window that is a `BiomePaletteSource` (the World Editor's
  Biomes layer, its world's biomes; the Biome Planner and Biome Viewer, every biome a map can paint, the choice shared
  with the Road Planner), a grid of swatches with each biome's name under it, as many to a row as the tab's width holds,
  the one chosen highlighted and selected in the Hierarchy so its fields are the Properties tab's; `NONE`, a mode or
  layer with nothing to pick from (Appearance, Heights).
- **The standard every tool follows.** What a tool picks from (parts, bones, gear, nodes, takes, biomes, colours) is
  the Palette's; the settings of what is picked are the Properties tab's; content is picked by hand in the Hierarchy;
  tools are the Tools tab's and brushes the Brushes tab's; a canvas's jobs are layers in the Layers tab. A tool never
  lists what it picks from in the Properties tab or in a panel of its own. A new kind of choice is a new
  `PaletteContent` and a `PaletteView` system, never a new window.

## The Properties tab

- **One shared Properties tab, never a properties or outliner window per tool.** It shows what the window worked in
  last provides (`editor.bootstrap.propertiespipeline`): a window implements `PropertiesProvider`, names its
  `PropertiesContent` and creates a `PropertiesSourceSystem`. `ROWS` are a tool window's settings (the window is also a
  `CharacterViewRowSource`): the values of what is picked (the bone, key, node, part or UVs selected), then the
  settings of the window itself (the preview's gender, pose and side, Appearance's sliders and features, the clip, the
  recording's settings, the keys selected, how bones are drawn), as Substance Painter's Properties and Krita's Tool
  Options are; `INFO` is the content entry selected in the Hierarchy, the editor's Info Panel, which the Hierarchy and
  every content tool show. What a window picks from is never here: it is the Palette tab's (above). A new kind of
  content is a new `PropertiesContent` and a
  `PropertiesView` system in the Properties tab, never a new window. Its status line always works on the Hierarchy's
  selection; it takes no File or Edit actions of its own (see The File and Edit menus).
- **Everything folded starts folded.** Every collapsible in the editor (Hierarchy folders, Layers groups, Info Panel
  groups, the header rows of every tool's rows and the Palette's, the Sound Library's folders, the Scene Assets
  sections, the command console's tree) starts collapsed; only what the owner opens is remembered. Never a group that
  starts open.
- **Headers fold.** Every header row of a tool's rows (`ROWS`, the Palette tab's rows, any `CharacterViewPanelSystem`
  panel) is a button that folds the rows under it shut or opens them again, its marker (`row_fold_label`, + or -) saying
  which; the panel keeps what it was handed, so a fold lays it out again without asking the tool, and the folds of a
  panel hold while it lists other windows' rows. A tool's header template carries the `toggleHeader` action and the
  marker.
- **Info rows are laid out for editing.** Every field reads as words (`animation_tree` is Animation Tree), plain values
  before groups. A number has a slider (across its declared range when it has both ends, otherwise steps about its
  value), step buttons and a typed value; a boolean, an enum, or a string naming other content or a file is a choice
  stepped through every value it may take, `allow`ed values such as none first, and still typed. A group standing in a
  list or a map has a Copy button that duplicates it beside itself. Rows refresh in place while their layout holds, so
  a dragged slider keeps its row. Any schema gains all of this by declaring its types, ranges and references; never
  write a tool window to edit one kind of content's fields.
- **The Info entry follows whatever was last selected, in any window**: a brush, a biome, a tree, a ship, a
  settlement, a character, an animation. A window that selects content routes the choice through
  `InfoManager.selectEntry`, and content picked in the Hierarchy becomes the window's choice through a selection
  listener, so both directions stay in step. Every viewer, list and palette shows the Hierarchy's selection this way,
  never a choice of its own; a window that shows a resource rather than an entry (the Material Viewer, a texture)
  follows the resource the selected entry names, found through `InfoManager.findResourceName`, the one helper for it.
