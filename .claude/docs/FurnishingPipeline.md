# FurnishingPipeline

Code guide to `application.bootstrap.furnishingpipeline`: the shared tables of furniture a place is furnished from,
and the fillings that set ordinary items out on that furniture in the generated world.
`.claude/CLAUDE.md` still applies in full. Cleaned in batch 6.

---

## What it is

A furnishing table (`assets/furnishings/`, Furnishings schema) lists weighted items. Every owner that comes furnished
(a construct's `furnishings`, a drawing's furniture, an architecture's furniture slots, a ship's fittings) lists its
places alike and draws one item from a table for each place furnished, so a cabin and a hall furnish the same way.
`FurnishingPipeline` creates `FurnishingManager` after the item pipeline, whose definitions every table names, and
ahead of the vehicle and world pipelines that furnish from it.

Every piece of furniture is empty by itself, whoever made, bought or placed it. A **filling** (`assets/fillings/`,
Fillings schema) says what the generated world sets out on a piece: a place marked with `"filling"` is filled as it is
generated, an unmarked one stays empty. What is set out is ordinary world items the player picks up and puts back.

## Where everything lives

| Folder | Holds |
|---|---|
| `furnishingmanager/` | `FurnishingManager` (palette, the one draw), `FurnishingLoader`, `FurnishingBuilder` |
| `furnishing/` | `FurnishingData`, `FurnishingHandle`, `FurnishingSlotStruct` (one furnished place, a part of its owner's Data) |
| `fillingmanager/` | `FillingManager` (palette, `layOut`), `FillingLoader`, `FillingBuilder`, `FillingLayoutBranch` (where every item of a filling stands) |
| `filling/` | `FillingData`, `FillingHandle`, `FillingLineStruct` (one line), `FillingArrangement`, `FillingLayoutStruct` (the scratch one layout is written into) |
| `util/` | `FurnishingArpgUtility` (the one reader of a furnished place, and `createSlot`, the one way one is made) |

Constants: `FurnishingSetting` beside the pipeline (`Furnishing Builder` keys, then `Furnishing Arpg` keys), listed in
`ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`. The folder path stays `EngineSetting.FURNISHING_PATH`.

## Who owns each operation

- **Tables:** every table resolves in `FurnishingManager.awake()`, before any vehicle enters the world or any chunk
  generates, so worker threads only read the palette. `drawItem(furnishingID, roll)` is the one draw, each item as
  likely as its weight; `collectFurnishingNames(folder, out)` lists a folder's tables in registration order.
- **Places:** `FurnishingArpgUtility.parseSlots` reads an owner's places (`furnishing`, `corner` in the owner's
  sub-voxels, `spin` in quarter turns, `chance`, optional `loot` and `filling`) and resolves every table, so an unknown table fails
  at boot. A place drawn at the drafting table goes through `createSlot` and is checked the same way.

- **Fillings:** `FillingManager.layOut` works a filling out for one piece from its item's `surfaces`, its corner and
  turn, a seed and the day, and allocates nothing. Its callers are `ConstructStampBranch` (pieces a construct lays) and
  `NpcPossessionBranch` (pieces a household keeps: with the filling of the marked place one stands in, otherwise the
  `"filling"` its possession names). Same seed, place and day,
  same things: nothing is saved but what a player took.
- **A line** draws `min` to `max` items from a furnishing table onto each surface of its `surface` kind (any when
  empty), at its `chance`, arranged as a `row` (side by side), `spread` (evenly apart), `scatter` (anywhere clear) or
  `stack` (on one another), in `rows`, `gap` sub-voxels apart, `turned` any way. `renews_days` above 0 draws afresh
  every so many days, and a thing taken is back after them (`SavePipeline.md`, gone days).
- **Marking:** the Structure Table's Fill tool (the editor's alone) and the Construct Editor's Palette, "Filled with".
- **A new filling** is an `.arpg` file under `assets/fillings/` and nothing else; new furniture needs `surfaces`.

## Traps

- Structures a player places or builds are never filled, marks or not, nor are ships' fittings.
- A table a filling names must hold items that fit the surface; what does not fit is left out without a word.

- Never save a furnishing ID; tables are named in files and saves.
- A drawn building places furniture by the octant cell of its corner; the generator that writes the village buildings
  checks every piece stands inside its room, clear of walls, doorways and stairs, so new tables must keep their
  pieces' footprints alike (`house/KitchenTable` holds only the dining table, `beds/Small` pieces fit 2 by 2 blocks).
- Buildings' doors are the wide oak door (1.5 by 2.5 blocks); ships' cabins are too low for it and use the cabin door
  (`furnishings/ship/Door`), so a ship's door never takes the building door.
- A place's `loot` names a loot table (`LootPipeline.md`); a container standing there is filled the first time it is
  needed, never at generation.
