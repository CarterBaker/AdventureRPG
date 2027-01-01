# Editor: World Tabs

The world area's tabs: world painting and maps, planners, construct and voxel tools, trees, ship styles and the
Preview's read-outs. Shared editor rules are in `Editor.md`; the game design behind constructs, layouts, the drafting
table and the builder's bench is in `World.md`.

---

## World Editor and World Map

- **A planet first.** The World Editor, World Map and planners show nothing until a planet is picked under Planets in
  the Hierarchy or a game is played on one, which opens in both by itself (`WorldPlanetBranch.adoptPlayed`,
  `findPlayingGrid`). The World Editor keeps the planet it has while the player travels. The tab says what it is waiting for: a planet, its map being read, or
  what the planet's file lacks. A new planet with no images gets blank ones, all its first biome. Only the part of a
  map in view is on the GPU, at the detail it is seen at, so a 32768 map paints like a small one.
- **World Editor.** The Biomes layer paints biomes and places settlements and cameras; the Heights layer shapes ground
  with Brush (Ctrl lowers, `WorldEditor/InvertStroke`), Smooth, Flatten, Swirl, Scatter, Erase, each stamping the
  Brushes tab's tip. The Hand only looks. The Palette lists the biomes the world's `biomes` field names (on the Biomes
  layer), the chosen one selected in the Hierarchy so Properties holds its fields. The Biome Planner only plans.
- **Placing by hand.** Place stands the planner's design where it is clicked, Select picks, boxes and drags what stands
  (the box is a rectangle on the window, on flat maps and globes alike), Delete takes away what is selected or, with
  nothing selected, the one being edited. Undo and Redo step placements while the layer places and the image's strokes
  otherwise; a drag or a run of quick turns is one step, and what comes back is edited again. A typed position off the
  world is refused. Keys: `R` turns, `L` takes a random layout, `Ctrl+E` opens the kind, `N` deselects, `,` and `.` step
  through what may be placed.
- **Globe worlds** (`shape: globe`) show on a globe: `WorldEditorViewSystem` is the shared camera's subject, framed
  from its surface so the wheel closes down to one pixel. A drag takes hold of the ground under the pointer and turns
  the globe with it, and the wheel closes on what the pointer is over, at any height. It is drawn by one ray-cast pass
  (`editor/worldeditor/WorldEditorGlobeShader`). Its images are cube faces side by side
  (`ImageDocumentInstance.setCubeFaces`), so brushes and fills run across seams and poles (`ImageEditBranch`). The Cube
  layer (globe only, on top) shows the block grid's cube: Select picks the world's entry, Rotate turns it as a
  trackball, written to `cube_rotation` on release (`WorldCubeBranch`, own Undo and Redo), and the world turns and
  restreams. Blocks and image positions meet only through `WorldImagePointStruct`.
- **A globe in space.** On a globe the World Editor and World Map list Stars, Sun and Moons under the world and
  Atmosphere over it (eyes only), drawn to scale by the one `GlobeSpaceRenderSystem` (`editor.runtime.globespace`,
  `editor/globespace/GlobeSpaceShader`) with the globe's rays: the game's stars from the planet's star system
  (`sky/util/StarField.glsl`, `StarManager`), the sun at
  its true direction and size, every moon at the planet's `distance` and `radius`, tidally locked, phased and eclipsed,
  its rings, and single-scattered air (Rayleigh and Mie, from the planet's own atmosphere). Places come from the game
  clock through `CelestialUtility.resolveGlobeDirection`. A new body draws through it, never a renderer of its own.
- **World Map.** A view out over where the player is. In a game it shows the planet being played on and follows the
  player to any other; dragging it, or picking another planet, lets go of them, and Follow Player in Properties goes
  back. Out of a game it shows the planet picked. Tiles are generated on the fly (`MapManager`). On a globe it shares
  the World Editor's anchored view unless it is following or showing the star system: the tile pyramid stands on the
  cube's faces, refined by size and culled at the horizon (`MapManager.resolveGlobeView`), each tile a ray-cast quad
  (`editor/worldmap/WorldMapGlobeTileShader`). Layers: Player over Weather over Day And Night over Kingdoms (land in the
  color of whoever holds it, on a globe), eyes only (`WorldMapLayerSystem`); the weather and the day and night are the
  shown planet's own, on any planet (`MapPipeline.md`). Every globe view casts and projects through one
  `GlobeViewStruct`.

- **Names.** The World Map's status line says what the pointer is over: the biome, then the town, the place, the land or
  sea around it and the province or the ocean (`Place.md`), so a name can be looked up without going there.
- **The star system** (`StarMapSystem`, `StarMapRenderSystem`, `StarMapLabelSystem`). The wheel zoomed out past the
  farthest globe opens it, zoomed in again closes it, and a followed player out in space is always shown on it, in the
  middle. Distances are true; a planet or star too small to see is held at a few pixels, larger for a larger one. Paths
  are the true ellipses (`SpaceBodyStruct.getPath`), a moon with a ground is held just clear of its planet on the side
  it stands, the planet in the middle has the bright one, crowded names hide, and a click on a planet shows its globe
  and picks it in the Hierarchy. The Stars, Sun and Player eyes work on it.

## Planners

- **Settlement and Camera Planner.** The tab is the list to choose from; the values of what is edited, or of the next
  one to be placed, are rows in Properties (`SettlementPlannerRowBranch`, `CameraPlannerRowBranch`). Its keys (`,` `.`
  entry, `-` `=` architecture, `[` `]` layout, `L` random layout, `R` turn, `N` deselect, `Ctrl+E` open the kind,
  Delete) work in the planner and, where they do not clash with a tool's, in the World Editor.
- **One planner path.** Every planner's numbers and choices are a field enum implementing `PlannerParameter`, read,
  stepped, set and shown through `PlannerFieldUtility` in the content's entry, so edits rebuild live.
- **Node graphs** are all drawn by `NodeGraphSystem` (`editor.runtime.nodegraph`, `menus/editor/NodeGraph.arpg`): the
  window implements `NodeGraphSource` (revision, `NodeGraphStruct`, the clicked card's key, status line); the system
  lays cards in columns from the links, draws arrowed links, slides the graph on a drag of empty ground, and rebuilds
  cards only when the graph's shape changes. A new graph is a new source, never a canvas.
- **Tree Planner and Tree Viewer.** The species' generator is a node graph (Tree, Trunk and Growth, Limbs and Wood,
  Twigs, Leaves); the Palette lists every species (the Hierarchy's too); the planner's Properties hold the clicked
  node's fields (`lod_seed` under Tree), the viewer's the whole entry. The viewer's LOD levels are its layers. Both
  share the Tools tab's Preview actions (New Seed, Younger, Older) and New, Duplicate, Save, Revert
  (`TreeViewerManager`).
- **Tree impostors** (`editor.bootstrap.treeimpostorpipeline`) are baked by the editor as SpeedTree bakes billboards:
  the shared tree grown from `lod_seed`, 8 by 8 hemi-octahedral views into BC7 albedo and normal atlases at
  `assets/bakedimpostors/<Tree>.arpg` (`TreeImpostorArpgUtility`). At start every missing or stale species (its
  `source` checksum) bakes a view a frame; a saved species bakes next (`InfoManager.addSaveListener`); the Tree Viewer's
  status line says what bakes. Commit them with the trees. The game draws every tree from the Shared Tree LOD on as one
  GPU instance of its impostor (`TreeImpostorRenderSystem`), three nearest frames blended, dithered against the mesh.
- **Layout Planner** (`editor.bootstrap.layoutplannerpipeline`). The layout's nodes are layers: Layout, Ground, Roads,
  then one Step node per step in order, labelled with its number and part. A step's eye hides the layer its part lays
  (streets, walls, passages or lots), shared by every step of that layer; a passage shows as
  its floor. The node picked opens its numbers
  (`LayoutPlannerParameter`, a step showing only what its part reads; a Lots step's `From distance` and `To distance` keep it to a band round the centre, and `straight` is a
  switch in the Info Panel; the layout's `Seat` says what it is fit to be the
  seat of, `KingdomPipeline.md`) and a step's Role and Fill
  (`LayoutPlannerRole`, stepped through the tags of the construct type its part draws) in Properties; leading roles,
  terrace and adding or removing steps stay the Info Panel's. The Roads node edits road
  constructs (`LayoutPlannerNode.editsRoad`): Road steps street, road, path, and the numbers are those of the road
  construct the preview's architecture draws (`ConstructManager.resolveRoad`). Every road or partial construct edited
  anywhere rebuilds live (`ConstructManager.rebuildConstruct`), restreaming the world; Save and Revert act on the file
  the node edits. There is no Road Planner. The viewport shows `SettlementManager.planPlacement` once edits rest
  `PLAN_REST_FRAMES`, at a site and variant (Tools: Next Site, Next Variant), in the architecture the Palette picks (As
  The Ground Picks first), rasterized into one sub-voxel grid and greedily meshed. Only registered layouts and
  architectures plan.

## Construct and voxel tabs

- **Voxel previews.** The Architecture Builder, Construct Editor, Connections and Layout Planner lay what they show into
  their window's `VoxelPreviewSystem` (`constructeditorpipeline/constructeditormanager/`), the camera's subject, drawn
  by `VoxelPreviewRenderSystem`; tiles from `VoxelPreviewUtility.resolveBlockTile` (`resolveLaidTile`). Overlays
  (`VOXEL_PREVIEW_OVERLAY_*`: highlight, entrance, exit) draw see-through over it. Palette content rows go through
  `PaletteRowUtility.addEntryRows`. A tab editing what it shows holds the frame (`setFrameHeld`) so the camera never
  reframes. A new voxel tab reuses these.
- **Architecture Builder** (`editor.bootstrap.architecturebuilderpipeline`). An architecture fills block slots
  (`siding/wall`; road slots `street/surface`, `road/bridge_deck`) and furnishing tables (`beds/Parents`) with its own
  pieces, so every construct and road takes its look (`ConstructStampBranch`, `RoadStampBranch`,
  `ConstructPlacementUtility.resolveBlockID`, carried on `LayoutPlanStruct`, `RoadPathStruct`). It names no constructs
  or roles: a construct names the `architectures` it occurs in, and any may be built in any by hand. Slots are layers (Blocks over Furniture, grouped); the slot
  picked shows in the viewport; the Palette lists architectures then what the slot takes (As Built first), filled
  through `InfoManager.editEntry` (`ArchitectureBuilderManager`). Only a whole bare block takes a slot.
- **Construct Editor** (`editor.bootstrap.constructeditorpipeline`). A voxel modeller over the sub-voxel grid mesher.
  Layers are the construct's `parts` (lowest first, higher wins, palette shared), added, moved, renamed and deleted by
  the Layers tab; eyes hide in the editor only. A layer's `chance` in Properties is how often a placement lays
  it. Each layer has five fixed jobs: Blocks, Coverage, Contents, Furniture, Entities, each with Hand, Brush (Size in blocks, Strength a covering's level), Place, Fill, Pick; Ctrl takes away
  (`ConstructEditor/InvertStroke`); no Erase tool.
  - Brush paints freely; Place follows the game's rules (`SubBlockUtility.resolvePlacedMask`, furniture only where its
    turned shape fits, Ctrl takes only what a blow breaks; `ConstructRuleBranch`) and shows the game's placement
    preview (`PlacementPreviewRenderSystem` via `VoxelPreviewSystem.getPlacement`: green, red, black).
  - Blocks' Piece option lays whole blocks or octants (`SubBlockUtility`), octants only within one full-geometry
    block. A press drags only past `TOOL_CONSTRUCT_DRAG_THRESHOLD_PIXELS`; a drag keeps its first plane (Coverage and
    Contents follow the ground).
  - Palette: every construct but roads, then per job: Blocks (architecture, As Authored first; its slots; the
    construct's blocks; every block), Coverage and Contents (after None; `ConstructPaintBranch`), Furniture (tables,
    loot, filling, turn), Entities (NPCs as marker posts).
  - Cells key from the corner and never go below zero: building past the low edge shifts layers and origin together.
    Every edit is one Undo step written through `InfoManager.editEntry` (`ConstructDocumentBranch`); Properties holds
    the whole entry.
- **Connections** (`ConnectionsContext`, `ConnectionsManager`). Joins partial constructs by connectors as the dungeon
  formula does. The Palette lists partial constructs (those joining the picked piece marked); a click or a drop on the
  tab or a Layers row (`ConnectionsDropProvider`, `LayersManager.findDropLayer`) joins at an exit by a matching
  entrance, or at a piece by its first free exit. Layers list each piece with its connectors and joins; Delete removes
  a piece and all beyond, or a connector. Tools: Add Entrance, Add Exit, Next Join. The piece picked is the
  Hierarchy's selection. Edits go through `InfoManager.editEntry` and settle live; entrances draw green, exits orange,
  joining pieces blue.
- **Structure Table.** The game's architect's table in a tab (`World.md`): storeys are layers, Properties holds the
  construct's entry, its own tools stay. The Authoring row holds what only the editor has: Wear, and Fill, which marks
  the piece of furniture clicked with the filling in hand (the arrows step it, taking away unmarks it, a marked piece is blue).

## Ship styles

- **Style Builder** (`editor.bootstrap.stylebuilderpipeline`, under Vehicles). As the Architecture Builder: slots are
  layers (Hull with four bands, Decks, Walls, Rails, Roofs, Spars, Sails, Flag, Rigging, Glass, Iron), each a cube of
  its material in the voxel preview, the picked one taller; a game texture dropped from Materials paints it
  (`MaterialDropProvider`); edits through `InfoManager.editEntry` (`StyleBuilderManager`). The status line warns past
  `SHIP_STYLE_MATERIAL_WARNING` materials.
- **Shipwright.** The game's drafting table, own tools kept; the shared tabs drive it too: decks are layers (top
  first), the catalogue tab's options are Palette rows (`ShipwrightPaletteBranch`), Properties holds the vehicle.

## Preview read-outs

- **Scene Assets** (`editor.bootstrap.sceneassetspipeline`, Debug menu). The block under the crosshair in full and
  every block, biome, texture, material and shader in view, from a grid of rays `DevSceneAssetsSystem` casts about
  once a second while the tab is open. A row naming content opens it in Properties.
- **Preview read-out.** While the Preview was worked in last, Properties reads out (`DevInfoSystem`,
  `menus/editor/DevInfo.arpg`) world, chunk, position, biome, latitude, clock, solar time, day length, altitude, air,
  horizon dip, sun and moon, weather, and the life of the resident faced, refreshed every `DEV_INFO_REFRESH_SECONDS`.
  A new value is a new row.
