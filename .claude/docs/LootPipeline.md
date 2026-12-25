# LootPipeline

Code guide to `application.bootstrap.lootpipeline`: loot tables and the one way loot is drawn. `.claude/CLAUDE.md`
still applies in full. Cleaned in batch 6.

---

## What it is

A loot table (`assets/loottables/`, LootTables schema) holds guaranteed entries and weighted entries drawn a number of
rolls, with an empty weight, a level range and a tier bias. NPCs, possessions, world containers and ship fittings name
tables; `LootPipeline` creates `LootTableManager`.

## Where everything lives

| Folder | Holds |
|---|---|
| `loottablemanager/` | `LootTableManager` (palette, draws), `LootTableLoader`, `LootTableBuilder` |
| `loottable/` | `LootTableData`, `LootTableHandle`, `LootEntryStruct` (one entry, a part of its table's Data) |

Constants: `LootSetting` beside the pipeline (moved out of `EngineSetting` in batch 6): `Loot Table` (the table nothing
names, `LOOT_TABLE_NONE`), `Loot Table Builder` (keys and defaults), `Loot Table Manager` (the salts). Listed in
`ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`. The folder path stays `EngineSetting.LOOT_TABLE_PATH`.

## Who owns each operation

- **Tables:** every table resolves in `LootTableManager.awake()`, before any vehicle enters the world or any chunk
  generates.
- **Draws:** `drawLoot(tableID, seed, level, luck, out)` gives every guaranteed entry, then its rolls, as real items
  through `ItemManager`, each salted by the seed and the table's name seed, so the same seed draws the same loot. Gear
  is forged through `ProgressionManager` at the drawn level, its tier tilted by luck and the table's bias, from the same
  seed. An entry's count comes as whole stacks, each as full as the item allows.
- **Outfits:** `getLootTableIDsFromLootTableNames` resolves a list of tables once, at load, for whoever is dressed from
  them (a template's `outfit`, a resident's `gear`); `EntityManager.dressEntity` draws and wears them.
- **Containers:** `fillContainer(container, tableID, seed)` packs one draw at a level from the table's own range,
  topping up stacks already inside first; what finds no room is left out, and a container that holds nothing is left
  alone.

## Setting notes

- **Loot.** The defaults of every optional table field, the table nothing names, and the salts a draw's rolls, its
  guaranteed entries, an entry's count, its level and a found container's contents are drawn with.

## Traps

- Never seed a draw with a registry ID; seeds come from the world, chunk and spot (`WorldItemPlacementSystem`), the
  NPC or the fitting, and the table's name seed.
