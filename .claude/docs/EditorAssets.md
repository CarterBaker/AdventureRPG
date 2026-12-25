# Editor: Asset Tabs

The Item Editor and how items reach the mesh tools and the game, plus the character tool tabs at a glance. Shared
editor rules are in `Editor.md`; the character tabs in full in `CharacterEditorPipeline.md`; the Image Editor in
`ImageEditorPipeline.md`; materials in `Editor.md`, Materials.

---

## Item Editor

- **Sub-voxel items, worked as a voxel modeller's.** Every part is one material and one layer. Tools
  (`ToolCanvas.ITEM`): Hand (only looks), Brush, Wall, Fill, Pick. Brush stamps the Brushes tab's tip on the face
  struck, building, or digging with Ctrl (`ItemEditor/InvertStroke`); Size in sub-voxels (none is one); each column as
  deep as coverage times Strength of the Depth, so soft tips thin at the edge; the stamp previews as the sub-voxels it
  changes. A stroke keeps to its layer (`ItemBrushBranch`); a press drags only past `TOOL_ITEM_DRAG_THRESHOLD`
  sub-voxels and stamps the Spacing apart. `SubVoxelManager` greedily merges the mesh as it changes.
- **Workspace items.** New, Open, Save, Revert, Delete work on `Assets/Items/<Name>.arpg`; Import writes
  `assets/mesh/items/<Name>.arpg` and makes an item naming it unless content already does. A game item opens when
  picked in any Hierarchy tab (itself, an item an entry names, or the item naming the entry) and saves in place.
- **Export bakes the item for the mesh tools** (`ItemBakeBranch`): greedy quads become a rigged mesh skinned to the root
  of the shared one-bone `ItemRig`, each quad a UV island in block texel directions, shelf-packed into one atlas
  (`ITEM_BAKE_ATLAS_SIZES`, up to `ITEM_BAKE_TEXELS_PER_CELL`), every map baked part by part to
  `assets/textures/items/baked/<Item>_<suffix>.png` and applied at once (`TextureManager.applyTileBake`). It opens in
  the character tabs as `items/<Item>` (`CharacterEditorManager.openBakedModel`). Baking again lays the maps out afresh,
  so paint after the shape is done. The first modelling tab made active after the Item Editor shows the item's last
  export, else a first one (`ItemEditorManager.showActiveItemInMeshTabs`); the two share the Character view. Paint Item
  (`ITEM_EDITOR_KEY_PAINT`) exports, brings the Paint tab forward (`TabManager.showCharacterPaint`) and picks its Brush.
- **Painted items reach the game** through the mesh tabs' File, Import: the model is written to
  `assets/mesh/items/painted/<Item>.arpg` and named by the item's `painted` field. The item keeps its sub-voxels for
  shape, grip and contents; `PaintedMeshBranch` builds the painted layout (`PaintedItemVAO`: position, normal, UV,
  tile) and `ItemModelManager.resolveMaterial` draws the painted twin of the material asked for
  (`ITEM_PAINTED_MATERIAL_TWINS`; a viewer of its own registers its twin, as the Ship Viewer does).
- **Items built from a pattern** (`ItemPipeline.md`: swords, axes, tools, staffs, shields). Which parts and finishes
  there are, how often each comes up and from which tier is edited in the Hierarchy's Item Patterns tab; New there
  makes another pattern, and an item takes it by its `pattern` field. Picking a pattern opens it in the mesh tabs,
  every part listed in the Palette, each worked on in place and written by Save; the Paint tab paints the textures
  the parts share. An item with a pattern is never baked or imported over: the mesh tabs and Paint Item show its
  pattern instead. A saved part is seen on items at the next start.
- **Rigs.** Baked items stand on the shared `ItemRig`, whose bones cannot change (`CharacterRigBranch.refuseShared`).
  The Rig tab's New Rig For The Model gives a workspace model its own rig (a copy named after it, with a rest clip and
  an animation tree), reopening the model on it; Add Child Bone and Remove Bone (or Place and Erase) shape it.

## Character tool tabs

- A race's character is made across Appearance, Equipment, Hair, Mesh, Topology, Sculpt, Weights, Paint, Rig and UV,
  sharing the region, bone and vertices selected. Appearance's Properties rows hold every slider; the Rig tab marks
  which bone channels are sliders; Hair grooms strands in the Materials tab's material.
- **A body is made of parts, and parts are stamps.** Body Parts in the Tools tab of Mesh and Sculpt selects a whole
  part, saves the parts selected (or all of them) as stamps, and updates the body from its stamps. A stamp picked in the
  Stamps tab swaps the part it is aimed at, fills the gap where it is missing, or joins anywhere it fits, bringing its
  bones, layers, IK, springs, colliders and its share of every clip (`CharacterEditorPipeline.md`, Stamps).
- Every bone the Palette lists (Mesh, Weights, Rig) has an eye (`CharacterViewRowKind.EYE_ITEM`,
  `CharacterEditorManager.toggleRowEye`): shut, it hides the bone, its children and the vertices they carry most, the
  children keeping their own eyes.
- The UV Editor lays out the UVs of the faces the UV tab selects, or of the whole part when it selects none. The
  Palette's colour wheel holds the one paint colour every painting window shares; its sliders are in Properties while
  the Palette was worked in last.
- Content (entities, races) is picked in the Hierarchy and edited in Properties.
- The Designs tab is the game's painter's easel, painting ship designs into the `designs` pack with its own tools.
