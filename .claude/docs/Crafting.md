# Crafting

The crafting framework: what exists, the data it reads and what is still the owner's to decide. `.claude/CLAUDE.md`
still applies in full.

---

## What exists

- **Recipes are data** (`assets/recipes/<path>.arpg`, the `Recipes` schema, listed in the Hierarchy): a
  `display_name`, the `station` it belongs to (the name of an item that is a station, such as
  `furniture/Furniture/draftingTable`), the `section` it is listed under, the station options it `unlocks`, and the
  `requirements` that unlock it, written exactly as a profession's (groups whose `all` list must hold at once: level,
  morality, trade, skill, deed count, profession, grant).
- **`CraftingPipeline`** (`craftingpipeline/`) creates `RecipeManager` (palette, loaded in `awake()`, recipes indexed
  by station and by every option they unlock) and `CraftingManager`, the one place an unlock is answered:
  `isUnlocked(entity, recipe)` (through `ProgressionManager.meetsRequirements`, the same reading a profession's
  requirements take), `isLocked(entity, unlockName)` and `describeLock(unlockName)` (the requirements in words,
  through `ProgressionManager.describeRequirements`, the one wording the character page also uses).
- **An option no recipe names is open to all**, so the game plays whole before any recipe is written; nothing is
  locked for no being (the editor's tables).
- **The drafting table is locked through it.** Every option of the table is named
  `shipwright/<tool>/<option>` (`ShipwrightManager.getOptionUnlockName`): the tool's lower-case name (`deck`, `walls`,
  `openings`, `stairs`, `furniture`, `styles`, `masts`), then the option's enum name, the helm, capstan or console, a
  drive, a furnishing table's name, a style's name or `mast`. In the game a locked option is refused where it would be
  set down, the ghost says why ("Locked: needs ..."), and a locked style is refused when picked.
- **Examples:** `recipes/shipwright/Motors` (console, inboard and outboard motors at Seafaring 10) and
  `recipes/shipwright/AirShips` (fan and envelope at Seafaring 30). Edit or delete them freely.

## Not decided yet (the owner's design)

How recipes are crafted: whether they take ingredients and make items, any crafting menu or station other than the
drafting table and the painter's easel (which the owner asked for; see `.claude/docs/Vehicle.md`, Designs), time,
practice and deeds. Build none of it until the owner says how crafting plays.
