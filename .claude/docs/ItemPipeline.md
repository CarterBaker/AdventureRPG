# Item Pipeline — Instructions for Claude

Item definitions, tool types, real items, containers, worn models, item models and the item rotation table.
`.claude/CLAUDE.md` still applies in full.

---

## What it is

`ItemPipeline` creates `ToolTypeManager` (first: item definitions name tool types while they build),
`ItemDefinitionManager`, `ItemRotationManager`, `ItemManager` (the one place real items are made) and
`ItemModelManager` (pooled models for one frame's draws).

## Where everything lives

| Folder | Holds |
|---|---|
| `tooltype/`, `tooltypemanager/` | `ToolTypeData`, `ToolTypeHandle`, `MaterialSource`; manager, loader, builder |
| `itemdefinition/` | `ItemDefinitionData`, `ItemDefinitionHandle`, `ItemShapeStruct`, `ContainerSpaceStruct`, `LidClearanceStruct`, `ItemWornModelStruct`, `ItemActionStruct`, and the enums `ItemCategory`, `EquipmentType`, `EquipmentSide`, `ItemStation`, `ItemActionTrigger` |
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

## Settings

`ItemSetting` beside `ItemPipeline`: the tool type loader and builder, item definition builder, worn model branch and
registry keys first, then:

- **Painted Items.** The field naming the painted mesh an item is drawn with, the name its drawn copy goes by, the
  layout of that copy (position, normal, UV, tile) and its stride in floats, and each item material's twin that draws
  it.
- **Worn Items.** The field listing the models an item is worn as, the gender a model fitted to every gender names and
  the gender it stands for, the material a model drawn with the body's names, and how much a model fitted to the
  wearer's own gender, and to the slot's own side, counts toward being the one worn.
- **Equipment**, **Item**, **Item Actions**, **Tools**, **Block Pieces**, **Item Categories**, **Container**,
  **Item Rotation Buffer** (the UBO and uniform names).

## Structs kept

Every Struct here is an immutable part of `ItemDefinitionData` (shape, container space, lid, worn model, action) or
a slot record inside a container; none is handed out on its own. The enums are code paths: equipment slots, stations
that open editors, triggers, material sources and the category headers a container lists under.

## Traps

- Item models are per frame: a model's uniforms are read when the frame draws, so every transformed draw needs its
  own pooled model.
- `ItemShapeStruct` quarter turns use `EngineSetting.HALF_TURN_QUARTERS` / `THREE_QUARTER_TURN_QUARTERS`.
