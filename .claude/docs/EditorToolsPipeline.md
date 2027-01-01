# Editor Tools Pipelines

Code guide for the tool pipelines under `core/src/java/editor/bootstrap/`: the World Editor and its planners
(settlement, layout, camera, biome), the construct tools (Construct Editor, Connections, Architecture Builder, Style
Builder, Ship Viewer), the Item Editor, the Dialogue and Language Trainers, the Lore tab and the two animation editors.
What each tool does for the owner is in `EditorWorld.md`, `EditorMedia.md` and `EditorAssets.md`; the shared editor
rules are in `Editor.md` and the editor core (tabs, tools, Layers, Properties, info content) in
`EditorCorePipeline.md`.

---

## Shape every tool shares

- **One pipeline, one manager.** `<Tool>Pipeline` creates `<Tool>Manager`, which owns the tool's state, its revision
  counters and its status line, and creates its branches (one route each: reading the document, editing, the Properties
  rows, the preview). Its systems (menus, views, renders, tools) live in `<tool>manager/` beside the manager; the
  window's runtime context under `editor/runtime/<tool>/` only creates them, wires them to the manager and forwards
  input.
- **Revisions, not polling.** Every manager bumps `revision` (status and view) and, where it has a list, `rowRevision`
  (palette and Properties rows). Runtime menu systems keep the revision they last showed and rebuild text and rows only
  when it moves, so a still window does no string work. Each manager's status line is built in one scratch
  `StringBuilder` it keeps (`statusStringBuilder`).
- **Documents are Instances.** An open file is an Instance the manager makes with `create(...)`:
  `AnimationDocumentInstance`, `TreeDocumentInstance`, `ItemDocumentInstance`, and each of a construct's layers,
  `ConstructEditorPartInstance`. The live ARPG tree of every document is `InfoManager`'s (Save, Revert, dirty marks,
  change listeners); a tool reads and writes through it and never holds a second copy.
- **Settings.** Each pipeline's constants are in `<Tool>Setting` beside its pipeline file, one label per class in
  creation order, and then its window's under their own labels (Menus, Rows, Layers, Text, ...): no runtime context
  keeps a Setting of its own. What several editor windows read stays in `EditorSetting`; the character view's shared
  row, status and palette text (`CHARACTER_VIEW_*`) is `CharacterEditorSetting`'s. File keys are the owning game
  pipeline's: construct, architecture and layout keys are `WorldSetting.CONSTRUCT_KEY_*`, `ARCHITECTURE_KEY_*` and
  `LAYOUT_KEY_*`, furnishing keys `FurnishingSetting.FURNISHING_KEY_*`.

## World Editor (`worldeditorpipeline`)

| Where | What |
|---|---|
| `worldeditormanager/WorldEditorManager` | The world being edited, its layers and modes, the tool table, history routing, the status line |
| `WorldBiomeBranch` | The biome palette from the world's entry; replacing a deleted biome repaints its colour on the image |
| `WorldHeightBranch`, `WorldTreeBranch` | Height brush values and live tree edits |
| `WorldPlacementBranch`, `WorldSelectionBranch` | Hand placements (settlements, constructs, cameras) on the image; picking, box select, moving |
| `WorldPlacementHistoryBranch`, `worldeditor/WorldPlacementEditStruct` | Undo and redo of hand placements; one placement as it stood before and after |
| `WorldMapMenuSystem` | The World Map's menu and its status line: the biome under the pointer and, on a globe, its town, its place, the stretch around it and its province or ocean |
| `WorldMapRowSystem` | The World Map's own rows in Properties (following the player) |
| `WorldMapViewSystem` | What the World Map shows and follows: the played planet, a picked one, the star system |
| `StarMapSystem` | The star system in view units: when it opens and closes, where every body and the player stand, what the pointer is on |
| `StarMapRenderSystem`, `StarMapLabelSystem` | Its one quad (`editor/starmap/StarMapShader`), and a name menu (`WorldMap/BodyName`) to a body |
| `WorldPlanetBranch` | The planet the world tools work on: picked in the Hierarchy, or the one played on while none is; finds the grid a game is played in |
| `WorldMapPageBranch` | The part of that planet's map in view, kept on the GPU in one fixed atlas of pages at the detail it is seen at |
| `WorldCubeBranch` | A globe's block cube, turned like a trackball and written as `cube_rotation` degrees |
| `worldeditor/WorldEditorLayer`, `WorldEditorMode` | The layers and placing modes, each carrying its flags |
| `worldbiome/WorldBiomeEntryStruct` | One palette row |

- **The tool table.** What each tool strokes onto each layer, and what it strokes inverted (Ctrl), is one table indexed
  by the layer's and the tool's ordinals: the height layer's Brush raises and, inverted, lowers; the biome layer's
  paints the chosen biome; Erase lays the neutral level; Flatten keeps the value where the stroke began. Only the biome
  brush and fill need a biome chosen.
- **Images.** World image pixels are RGBA8888 and always opaque; map colours are `0xRRGGBB` (-1 for a biome the image
  cannot paint). A globe's layers are its cube map faces side by side, each as tall as the image, so an edit runs across
  face seams. Every edit regenerates the map tiles and preview chunks it can reach and drains the world again so rivers
  follow it.
- **Modes.** `WorldEditorManager.show(WorldEditorMode)` is the one place a mode changes: it ends the stroke under way,
  and a selection belongs to the mode it was made in. Placing settlements and constructs is asked for by the Hierarchy
  and the Settlement Planner, placing cameras by the Camera Planner; a placement handed to a planner is edited there.
- **History.** `WorldEditorManager.undo` and `redo` route by what the layer does: the cube layer through its turns
  (three floats a turn), a placing mode through `WorldPlacementHistoryBranch`, every other layer through its image's
  strokes (`ImagePipeline.md`). Every hand placement added, swapped or removed goes through `WorldPlacementBranch`,
  which records it; edits of one frame are one step, and edits of the same placement within
  `WORLD_PLACEMENT_HISTORY_REST_SECONDS` join it.
- **The selection box** is a rectangle on the window: `WorldEditorToolSystem.collectBoxed` projects every placement
  through the view, flat or globe, and `WorldEditorRenderSystem.renderBox` draws it over either. Never a rectangle of
  image pixels.
- **Off the world.** `WorldPlacementBranch.findRefusal` refuses a column `WorldWrapUtility.holdsBlock` says the world
  does not have; without it a typed coordinate reached the map's faces and crashed.

## Planners

- **Settlement Planner** (`settlementplannerpipeline`): designs for the active world only. `SettlementCatalogueBranch`
  gathers entries (village layouts and constructs) from the live palettes in their order, with the biome's own choice
  first and every architecture that builds the entry; a settlement no architecture builds is never planned.
  `SettlementLiveBranch` applies every change to a placement being edited live; `SettlementPreviewBranch` plans the
  preview (lot and path counts for the status line). A placement reloaded away from under the planner is let go.
- **Layout Planner** (`layoutplannerpipeline`): `LayoutPlannerNode` (Layout, Ground, Roads and Step),
  `LayoutPlannerParameter` and `LayoutPlannerRole` are the planner's fixed row tables, each row naming the file group
  and key it edits (`WorldSetting.LAYOUT_KEY_*`, the road rows `CONSTRUCT_KEY_*`); Step rows lie in the `steps` array,
  the element being the step picked (`PlannerFieldUtility`'s element argument), and show only where the step's
  `LayoutPart` reads their key. `LayoutPlannerLayer` maps each part to what the preview can hide. They describe the
  layout format's fields, not kinds of content; a new field in the format is a new row.
- The Settlement and Camera Planners' values are Properties rows (`SettlementPlannerRowBranch`,
  `CameraPlannerRowBranch`, each a `PropertyRowSource`); their tabs keep only the list.
- **Camera Planner** and **Biome Planner**: a design (name, height, yaw, pitch) placed through the World Editor's camera
  mode; the biome planner edits a world's biome list beside the World Editor's palette.

## Construct tools

`constructeditorpipeline`, `architecturebuilderpipeline`, `stylebuilderpipeline`, `shipviewerpipeline`.


- **Construct Editor.** A construct is a stack of layers, each a `ConstructEditorPartInstance`: its name, its cells
  keyed by `Coordinate3Long` from the construct's corner, its furnishings and its spawns, each held as the entry the
  file holds (entries are never changed in place, so history copies share them), and whether it is shown (never
  written). `ConstructDocumentBranch` reads the construct's own `layers`, `blocks`, `furnishings` and `spawns` as its
  first layer, then each of its `parts`. `ConstructPaintBranch` paints cells, `ConstructPlaceBranch` places furnishings
  (corner in sub-voxels of the item's model grid, spin in quarter turns, the loot a container is filled with, the filling the world sets out on it) and spawns
  (an NPC and an offset), `ConstructRuleBranch` holds the game's building rules (octants, solid overlap, the furniture
  claim boxes). Ctrl inverts the Brush as everywhere.
- **History.** `ConstructEditorStepStruct` is one step: a copy of every layer (made by the manager with
  `ConstructEditorPartInstance.copy`), the origin and the selected layer, so undoing a stroke that shifted the construct
  off its corner puts everything back. Undo takes the popped step's layers as they are, without a second copy. History
  is capped at `CONSTRUCT_EDITOR_HISTORY_STEPS`.
- **Connections** (`connectionsmanager`): lays dungeon pieces connector to connector from the origin into a preview;
  `ConnectionsPieceStruct` is one placed piece.
- **Architecture Builder**: an architecture's slots (`ArchitectureSlotKind`) and the block each fills; **Style Builder**
  and **Ship Viewer** preview styles and ships (the Ship Viewer's constants are its context's).

## Item Editor (`itemeditorpipeline`)

- `ItemEditorManager` holds the item list (game items by definition file, workspace items by name in the workspace's
  Items folder) and the open `ItemDocumentInstance` (the model and the selected part); `ItemLibraryBranch` reads the
  game's items, `ItemWorkspaceBranch` the workspace, `ItemEditBranch` and `ItemBrushBranch` edit the sub-voxel model
  (the Brush builds, inverted it digs), `ItemBakeBranch` bakes the painted model into its texture.
- **Bake.** Faces are packed onto shelves, tallest first, each padded by repeating its edge texels so filtering never
  reads a neighbour; corners take their U and V axes from `ITEM_BAKE_FACE_U_AXIS` and `ITEM_BAKE_FACE_V_AXIS`.
- Item and definition names go through the item pipeline's own rule (`ItemRegistryUtility`), never a copy of it.

## Dialogue Trainer (`dialoguetrainerpipeline`)

- `DialogueTrainerManager` lists trained talks for the panel and runs a live session;
  `DialogueTrainerConversationBranch` files the dialogue pipeline's lessons into talks, turns and answers;
  `DialogueTrainerTagBranch` marks the words of a line that may be swapped for tags before it is said.
- Each answer waits for a verdict. A rejecting verdict bars the reply and has the being answer the line again; every
  verdict is kept as a lesson through `DialogueManager.judge`, which teaches it at once, and the lessons are written
  when a talk ends or on Save (`DialoguePipeline.md`). A live session runs on the Preview's talk board through
  `DevDialogueTrainerSystem`.
- Play has `NpcManager.chooseResident` draw who is talked to and `beginSituation` what they are in; the talk ends with
  `endSituation`, which gives the person back their own mood and regard (`EntityPipeline.md`). With nobody near,
  `DevDialogueTrainerSystem.travel` closes the main menu, sends the player to `SettlementManager.findNearestTown` and
  moves the clock to midday there, and `arrive` waits for the first resident (`DIALOGUE_TRAINER_ARRIVAL_NANOS`).
- Play is pressed with the pointer over the trainer, and only the hovered window's player updates, so nothing in this
  may wait on the Preview's player moving: `PlayerManager.standPlayerBefore` places body and camera itself, in first
  person (F5 goes back). A second Play asks for a stop first and is taken on the next frame, when the closed board has
  let go of the input.
- The four Structs are the panel's list rows, gathered again from the lessons whenever their count moves, so they stay
  Structs.

## Language Trainer (`languagetrainerpipeline`)

- `LanguageTrainerManager` trains the language model: it asks `TalkManager` for the training talks, adds the talks held
  in the Dialogue Trainer (`DialogueTrainerManager.getConversations`, each turned into a lesson of the answers that
  stood by `LanguageTrainerLessonBranch`), hands both to `LanguageManager.learn` and follows the course until it ends.
- `TalkManager` (`talkmanager/`) reads `assets/talks/` through `TalkLoader` and `TalkBuilder` on the learning threads
  each time it is asked, into a `TalkCourseStruct`: the talks taught and the talks known. Nothing is kept.
- `LanguageTrainerPanelSystem` shows the status and the talks waiting; its rows are the Dialogue Trainer's templates.

## Lore (`loreeditorpipeline`)

- The entries are content of the schemas `Histories` and `Lores`, owned by `InfoManager`. `LoreEditorManager` keeps only
  which sections are open and which entry is picked, follows the shared selection, and sets it when a row is clicked.
- A change or a deletion in either schema marks the lore stale. Its next `update()` retires every history and lore and
  builds them again from the entries as they stand (`HistoryPipeline.md`, `LorePipeline.md`), all at once, since one
  entry's words may take or free another's. An entry the builder refuses is logged and left out.
- `LoreEditorPanelSystem` fills the list and the details when the lore's or the content's revision moves.
- `LoreEditorBranch` runs the File menu's actions through `InfoPanelBranch`, after making this tab's entry the shared
  selection, so they never act on something picked in another tab.

## Animation Editor and Animation Tree Editor

- **Animation Editor** (`animationeditorpipeline`): `AnimationEditorManager` owns the open clips by name, the character
  posed and the pose being dragged; `AnimationEditBranch` writes keys, loop and tracks into the clip's ARPG,
  `AnimationPreviewBranch` rebuilds the preview clip after each edit, `AnimationPropertyBranch` and `AnimationRowBranch`
  are the Properties rows, `animationeditor/AnimationEditorChannel` the keyable channels with their steps. Keys stay
  with the joined part; spring bones are simulated, never keyed; an IK chain poses `ANIMATION_EDITOR_CHAIN_POSED_LINKS`
  bones (root and middle). Recording is the Recorder's (`EditorMedia.md`). `AnimationEditorPoseSystem` owns every pose
  gesture, by a drag or by a key, and `AnimationEditorGhostSystem` strikes the viewport's own pose at the moments around
  the playhead before the tab poses it, worked out again only when the clip, playhead, bone or character changed. The
  whole-pose actions (key, copy, paste, mirror) are `AnimationPropertyBranch`'s, one history step each.
- **Animation Tree Editor** (`animationtreeeditorpipeline`): `AnimationTreeEditorManager` owns the open trees, the
  selected layer and node and the simulated state and action; `AnimationTreeEditBranch` renames nodes (every state,
  action, default and transition reference follows) and edits layers, masks and blend spaces; `AnimationTreeGraphBranch`
  lays the graph (entry to every node a state, action or the default enters, each cross-fade a link),
  `AnimationTreePropertyBranch` and `AnimationTreeRowBranch` the Properties rows. A layer with no mask touches every
  bone fully, so the first weight set starts every bone at full; a single clip becomes a blend space's first entry; a
  transition needs `ANIMATION_TREE_TRANSITION_MIN_NODES` nodes. The look parameters stay within the angles a body can
  look.

## Structs kept

`WorldBiomeEntryStruct`, `SettlementPlannerEntryStruct`, `SettlementPlannerArchitectureStruct`, `ItemEntryStruct`
(palette rows), `ConstructEditorStepStruct` (a history step), `ConnectionsPieceStruct` (a preview piece), and the
Dialogue Trainer's `DialogueTrainerConversationStruct`, `DialogueTrainerTurnStruct`, `DialogueTrainerAnswerStruct` and
`DialogueTrainerQuestionStruct` (list rows rebuilt from lessons). `ConstructEditorPartStruct` became
`ConstructEditorPartInstance` (batch 12): the manager owns a construct's layers and hands them out.

## Traps

- The tool pipelines run only in the editor: nothing in them is on the game's frame path. Their per-frame work is the
  runtime systems' revision checks; keep string and row building behind a revision.
- A class comment describes a file format in words (`"layers"`, `"spin"`); the code names the key's setting.
- A runtime context holds no feature (batches 16 and 17): a feature found in one moves into its tool pipeline.
