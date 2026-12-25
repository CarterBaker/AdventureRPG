# Item Pipeline — Instructions for Claude

Item definitions, tool types, real items, containers, worn models, item models and the item rotation table.
`.claude/CLAUDE.md` still applies in full.

---

## What it is

`ItemPipeline` creates `ToolTypeManager` (first: item definitions name tool types while they build), then
`ItemCategoryManager`, `BodySlotManager` and `FitManager` (item definitions name a category and a fit, and a fit names
body slots), `ItemDefinitionManager`, `ItemRotationManager`, `ItemManager` (the one place real items are made) and
`ItemModelManager` (pooled models for one frame's draws).

## Where everything lives

| Folder | Holds |
|---|---|
| `tooltype/`, `tooltypemanager/` | `ToolTypeData`, `ToolTypeHandle`, `MaterialSource`; manager, loader, builder |
| `itemcategory/`, `itemcategorymanager/` | `ItemCategoryData`, `ItemCategoryHandle`; manager, loader, builder (`assets/itemcategories/`: the headings a container lists items under, in file order) |
| `bodyslot/`, `bodyslotmanager/` | `BodySlotData`, `BodySlotHandle`; manager, loader, builder (`assets/bodyslots/`: numbered slots 1 to 64 with labels, held as one-bit masks) |
| `fit/`, `fitmanager/` | `FitData`, `FitHandle`, `FitOptionStruct`; manager, loader, builder (`assets/fits/`: how a piece is worn) |
| `itemdefinition/` | `ItemDefinitionData`, `ItemDefinitionHandle`, `ItemShapeStruct`, `ContainerSpaceStruct`, `LidClearanceStruct`, `ItemWornModelStruct`, `ItemActionStruct`, and the enums `EquipmentSide`, `ItemStation`, `ItemActionTrigger` |
| `itemdefinitionmanager/` | manager, loader, `ItemDefinitionBuilder`, `WornModelBranch` (the "worn" list), `BlockPieceBranch` (a broken sub-block's piece) |
| `item/`, `itemmanager/` | `ItemInstance`; `ItemManager` |
| `container/` | `ContainerInstance` (a box in sub-voxels, items packed by the cells their shapes fill), `ContainerSlotStruct` |
| `itemmodelmanager/` | `ItemModelManager` |
| `itemrotationmanager/` | `ItemRotationManager`, `ItemRotationBufferSystem` (the 24 face-spin rotations, pushed once) |
| Per window (`RuntimeContext` creates it) | `itemmanager/InventoryRenderSystem` (the inventory scene and its preview); `util/InventoryViewUtility` (the inventory's view rays and screen maths) |
| `util/` | `ItemRegistryUtility` (item names and IDs) |

## Who owns each operation

- **Making an item:** only `ItemManager.createItem` / `createStack`.
- **Item IDs:** the index sits in the upper 16 bits (`EngineSetting.REGISTRY_ITEM_ID_SHIFT`), the lower 16 are
  reserved; only `ItemRegistryUtility` builds them. An item's name is `<file resource>/<local name>`, joined with
  `ItemSetting.ITEM_REGISTRY_PATH_SEPARATOR` (tool types too).
- **Turning an item:** only `ItemRotationBufferSystem`: the matrices, the whole-quarter-turn cell rotations (packed
  row by row, `AXIS_COUNT` to a row), the shape bounds, the flush corner, the placement orientation and an item's
  transform, so world items, cargo and furniture are placed alike.
- **Packing a container:** only `ContainerInstance`; its ray test uses scratch arrays made once in `constructor`.
- **How a piece is worn:** an item names a fit (`"fit"`, none when it is only ever carried). A fit's options are the
  ways it can be worn, one at a time, each the body slots it takes up together and the slots it covers without taking
  (`"hides"`, as a bulky glove covers rings); `FitHandle.findOption` picks the first option that takes up every slot an
  equipment box stands for. `"worn"` fits bend with the body (worn models); the rest are fixed to an anchor. A fit
  that is not `"gear"` (`carried`, a log in both arms) gives no level, tier or condition. Two-handed is a fit
  (`two_hands`, `carried`), not an item flag. The boxes themselves are the body's (`EntityPipeline.md`).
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
- **Worn Items.** The field listing the models an item is worn as, the gender a model fitted to every gender names and
  the gender it stands for, the material a model drawn with the body's names, and how much a model fitted to the
  wearer's own gender, and to the slot's own side, counts toward being the one worn.
- **Item Category Builder**, **Body Slot Builder** (the slot range), **Fit Builder**, **Equipment**, **Item**,
  **Item Actions**, **Tools**, **Block Pieces**, **Item Categories** (the names code asks for), **Container**,
  **Item Rotation Buffer** (the UBO and uniform names).

## Structs kept

Every Struct here is an immutable part of `ItemDefinitionData` (shape, container space, lid, worn model, action) or
a slot record inside a container, and a fit's options; none is handed out on its own. The enums are code paths: the
side a paired piece is fitted to, stations that open editors, triggers and material sources. Categories, body slots
and fits are content.

## Traps

- Item models are per frame: a model's uniforms are read when the frame draws, so every transformed draw needs its
  own pooled model.
- `ItemShapeStruct` quarter turns use `EngineSetting.HALF_TURN_QUARTERS` / `THREE_QUARTER_TURN_QUARTERS`.
