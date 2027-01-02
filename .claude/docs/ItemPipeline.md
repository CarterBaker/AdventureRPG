# Item Pipeline — Instructions for Claude

Item definitions, tool types, real items, containers, worn models, item models and the item rotation table.
`.claude/CLAUDE.md` still applies in full.

---

## What it is

`ItemPipeline` creates `ToolTypeManager` (first: item definitions name tool types while they build), then
`ItemCategoryManager`, `BodySlotManager`, `FitManager` and `ItemPatternManager` (item definitions name a category, a
fit and a pattern, and a fit names body slots), `ItemDefinitionManager`, `ItemRotationManager`, `ItemManager` (the one
place real items are made) and
`ItemModelManager` (pooled models for one frame's draws).

## Where everything lives

| Folder | Holds |
|---|---|
| `tooltype/`, `tooltypemanager/` | `ToolTypeData`, `ToolTypeHandle`, `MaterialSource`; manager, loader, builder |
| `itemcategory/`, `itemcategorymanager/` | `ItemCategoryData`, `ItemCategoryHandle`; manager, loader, builder (`assets/itemcategories/`: the headings a container lists items under, in file order) |
| `bodyslot/`, `bodyslotmanager/` | `BodySlotData`, `BodySlotHandle`; manager, loader, builder (`assets/bodyslots/`: numbered slots 1 to 64 with labels, held as one-bit masks) |
| `fit/`, `fitmanager/` | `FitData`, `FitHandle`, `FitOptionStruct`; manager, loader, builder (`assets/fits/`: how a piece is worn) |
| `itempattern/`, `itempatternmanager/` | `ItemPatternData`, `ItemPatternHandle`, `ItemPatternChoiceStruct`, `ItemPatternOptionStruct`; manager, loader, builder, `ItemPatternMeshBranch` (`assets/itempatterns/`: the parts and finishes a held item is put together from) |
| `itemdefinition/` | `ItemDefinitionData`, `ItemDefinitionHandle`, `ItemShapeStruct`, `ContainerSpaceStruct`, `LidClearanceStruct`, `ItemServingStruct`, `ItemWornModelStruct`, `ItemFeatureSwapStruct` (what hair becomes under a hat), `ItemActionStruct`, and the enums `EquipmentSide`, `ItemStation`, `ItemActionTrigger` |
| `itemdefinitionmanager/` | manager, loader, `ItemDefinitionBuilder`, `WornModelBranch` (the "worn" list), `BlockPieceBranch` (a broken sub-block's piece) |
| `item/`, `itemmanager/` | `ItemInstance`; `ItemManager` |
| `container/` | `ContainerInstance` (a box in sub-voxels, items packed by the cells their shapes fill), `ContainerSlotStruct` |
| `itemmodelmanager/` | `ItemModelManager` |
| `itemrotationmanager/` | `ItemRotationManager`, `ItemRotationBufferSystem` (the 24 face-spin rotations, pushed once) |
| Per window (`RuntimeContext` creates it) | `itemmanager/InventoryRenderSystem` (the inventory scene and its preview); `util/InventoryViewUtility` (the inventory's view rays and screen maths) |
| `util/` | `ItemRegistryUtility` (item names and IDs) |

## Who owns each operation

- **Making an item:** only `ItemManager.createItem` / `createStack`.
- **Which heading an item is under:** its `"category"`, one of `assets/itemcategories/` (`misc` when it names none). Bags,
  the Command Console, what a shop `buys` and an economy's `prices` all go by it, so a new category is added to the shops
  and economies that deal in it. Books and journals are `book`.
- **Item IDs:** the index sits in the upper 16 bits (`EngineSetting.REGISTRY_ITEM_ID_SHIFT`), the lower 16 are
  reserved; only `ItemRegistryUtility` builds them. An item's name is `<file resource>/<local name>`, joined with
  `ItemSetting.ITEM_REGISTRY_PATH_SEPARATOR` (tool types too).
- **Turning an item:** only `ItemRotationBufferSystem`: the matrices, the whole-quarter-turn cell rotations (packed
  row by row, `AXIS_COUNT` to a row), the shape bounds, the flush corner, the placement orientation and an item's
  transform, so world items, cargo and furniture are placed alike.
- **What an item is made of:** its required `"made_of"`, read by `SubstanceManager.parseMakeup` (`UniversePipeline.md`),
  and held as `getMakeup()`. A block piece and a content piece take the makeup of what they broke from, and weigh by its
  density (`ItemSetting.BLOCK_PIECE_VOLUME_LITERS`, `CONTENT_PIECE_VOLUME_LITERS`: a lump of ore is a fistful). The
  inventory shows it, and its atoms.
- **What an item is worth:** its `"value"` in silver, for one of it; a `"coin"` is money of that name. `"surfaces"` are
  the places of a piece of furniture things stand on, each of a `"kind"` a filling asks for (`FurnishingPipeline.md`)
  and `"goods": true` where a shop sets goods out, `"spine": true` a bound thing that stands on end on a `board`
  surface with its spine (its low x side) out, `"blueprint"` the design a paper holds, `"teaches"` the
  recipe one does, and `"claim_blocks"` makes it the deed to a square of land that wide (`RankPipeline.md`). Whose an
  item is (`getOwnerIdentity`) is its own, none for most: the shop pipeline sets it on goods and clears it on a sale
  (`ShopPipeline.md`), a home's things take theirs as they are picked up, and the law marks one stolen (`isStolen`,
  `LawPipeline.md`).
- **Food and drink:** an item with a `"serving"` (`ItemServingStruct`) is had with Use: its `kind` (one of a kind works
  at a time), the `verb` the note says, the share of `health` it gives back over its `seconds`, the `stats` it lends for
  as long as it `lasts`, and its `cue`. An oxygen tank is one too, its kind `air`. `"leaves"` is the item left once one
  is used up, eaten or worked with; `"scoops"` and `"scooped"` are the block an item is filled at and what it becomes.
  The placement pipeline has it (`EntityPipeline.md`), the progression pipeline makes it work
  (`ProgressionPipeline.md`).
- **A workshop station** is an item with `"station": "workshop"` and an open container; the work begun on it is its own
  (`ItemInstance.getWork`) and saved with it (`CraftingPipeline.md`). `isCrafted` marks gear a being made, until it is
  sold.
- **Packing a container:** only `ContainerInstance`; `placeCentered` lays a thing in the middle or as near as there is
  room; its ray test uses scratch arrays made once in `constructor`.
- **A body as a container:** a body part's space is an item of `assets/items/remains/Remains.arpg` its race names; it is
  never given, sold or laid down, only searched (`Remains.md`).
- **How a piece is worn:** an item names a fit (`"fit"`, none when it is only ever carried). A fit's options are the
  ways it can be worn, one at a time, each the body slots it takes up together and the slots it covers without taking
  (`"hides"`, as a bulky glove covers rings); `FitHandle.findOption` picks the first option that takes up every slot an
  equipment box stands for. `"worn"` fits bend with the body (worn models); the rest are fixed to an anchor. A fit
  that is not `"gear"` (`carried`, a log in both arms) gives no level, tier or condition. Two-handed is a fit
  (`two_hands`, `carried`), not an item flag. The boxes themselves are the body's (`EntityPipeline.md`).
- **What a held item looks like (item patterns).** An item naming a `"pattern"` is put together from parts, the
  modular weapon approach: each of the pattern's `parts` (blade, guard, grip, pommel) is one of several `options`, a
  rigged mesh on `ItemRig` modelled in the item's own space, so parts meet without being placed; each of its
  `finishes` (metal, fittings, leather) swaps one texture the parts were painted with for one of its options. A
  pattern stands beside neither `"painted"` nor `"container"`. The sub-voxel `mesh` stays the item's shape for
  packing, placing and collision.
- **A look** is one `long`, `ITEM_LOOK_CHOICE_BITS` to a choice in the pattern's order (parts, then finishes), so at
  most `ITEM_LOOK_CHOICE_MAX` choices of `ITEM_LOOK_OPTION_MAX` options. Zero is every choice's first option. It is a
  real item's own (`ItemInstance.getLook`): rolled by `GearBranch.forge` from the item's seed among the options its
  tier opens (`tier` to `last_tier`, by `weight`), by the place for a world item generation set down
  (`WorldItemPlacementSystem.resolveLook`), saved by name (`SavePipeline.md`). Only `ItemPatternHandle` reads or
  packs one.
- **A look's meshes** come only from `ItemModelManager.getMeshHandle(definition, look, index)`, one mesh to a part,
  built the first time it is seen (about a millisecond) and kept by the finishes that part really wears
  (`ItemPatternHandle.findMeshHandle`), so two swords that differ in their leather share a blade. Every renderer
  draws an item as `getMeshCount` meshes, whatever kind it is.
- **Showing arms and worn finishes:** a choice may show a part of whoever's coat of arms, and a worn model takes its
  item's finishes as swapped tiles (`KingdomPipeline.md`, Showing arms on an item).
- **How it sits in the hand:** the pattern's `grip` is the point of the item, in metres, that lies in the palm, with
  +Z along the handle, a blade's width along X and a single edge toward −X; `turn` turns the item about its handle in
  degrees (a shield's face looks away from the arm). The hand's anchor is the race's (`EntityPipeline.md`).
- **Hats and hair:** an item's `"feature_swaps"` say which style each hair style is shown as beneath it, parsed by
  `WornModelBranch`, shown by `AppearanceHandle` (`CharacterEditorPipeline.md`, Hair under hats). The hairband has a
  body slot of its own (30) and a helm takes that slot too, so the two are never worn together; a hat that should allow
  a hairband simply leaves slot 30 out of its fit.
- **Shattering:** an item with `"shatters_into"` names the snow it is; thrown, it is gone where it lands in that snow's
  puff (`CombatPipeline.md`).
- **Body slots** mean nothing to a skeleton: two pieces sharing one never sit together. Only
  `BodySlotManager.resolveMask` reads a list of slot numbers.

## Settings

`ItemSetting` beside `ItemPipeline`: the tool type loader and builder, item definition builder, worn model branch and
registry keys first, then:

- **Painted Items.** The field naming the painted mesh an item is drawn with, the name its drawn copy goes by, the
  layout of that copy (position, normal, UV, tile) and its stride in floats, and each item material's twin that draws
  it.
- **Item Pattern Handle**, **Item Pattern Builder**, **Item Pattern Mesh Branch.** The bits of a look, its salt, the
  format's keys, and what joins a part's mesh and textures into the name of the mesh built from them.
- **Worn Items.** The field listing the models an item is worn as, the gender a model fitted to every gender names and
  the gender it stands for, the material a model drawn with the body's names, and how much a model fitted to the
  wearer's own gender, and to the slot's own side, counts toward being the one worn.
- **Item Category Builder**, **Body Slot Builder** (the slot range), **Fit Builder**, **Equipment**, **Item**,
  **Item Actions**, **Tools**, **Block Pieces**, **Item Categories** (the names code asks for), **Container**,
  **Item Rotation Buffer** (the UBO and uniform names).

## Structs kept

Every Struct here is an immutable part of `ItemDefinitionData` (shape, container space, lid, serving, worn model,
feature swap, action), a slot record inside a container, a fit's options, or a pattern's choices and their options; none
is handed out on its own. The enums are code paths: the side a paired piece is fitted to, stations that open editors,
triggers and material sources. Categories, body slots, fits and patterns are content.

## Traps

- A pattern choice that `portrays` a part of somebody wanted picks its option by `feature` (`showPortrait`), as one that
  `shows` arms does by `arms`. `conceals` is the share of a face an item hides; masks go in the Face slot (31).
- **An item with `book` or `journal` is read, not placed**, on the activate key; with Control it is set down
  (`BookPipeline.md`). Both need `cover`, the color of their boards, and nothing else may have it.
- Item models are per frame: a model's uniforms are read when the frame draws, so every transformed draw needs its
  own pooled model.
- A part's look mask is unread (`ITEM_LOOK_MASK_UNREAD`) until its mesh is first built: which finishes it wears is
  known only from its textures.
- A world item is drawn from one composite per material and mesh, so it holds a slot in each
  (`WorldItemInstance`); removing one moves the last item of each composite into its place.
- `ItemShapeStruct` quarter turns use `EngineSetting.HALF_TURN_QUARTERS` / `THREE_QUARTER_TURN_QUARTERS`.
