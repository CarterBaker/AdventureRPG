# Crafting

The crafting framework: what exists, the data it reads and what is still the owner's to decide. `.claude/CLAUDE.md`
still applies in full.

---

## What exists

- **Recipes are data** (`assets/recipes/<path>.arpg`, the `Recipes` schema, listed in the Hierarchy): a
  `display_name`, the `station` it belongs to (the name of an item that is a station, such as
  `furniture/Furniture/draftingTable`), the `section` it is listed under, the station options it `unlocks`, and the
  `requirements` that unlock it, written exactly as a profession's (groups whose `all` list must hold at once: level,
  morality, trade, skill, deed count, profession, grant, discoveries under a path).
- **`CraftingPipeline`** (`craftingpipeline/`) creates `RecipeManager` (palette, loaded in `awake()`, recipes indexed
  by station and by every option they unlock) and `CraftingManager`, the one place an unlock is answered:
  `isUnlocked(entity, recipe)` (through `ProgressionManager.meetsRequirements`, the same reading a profession's
  requirements take), `isLocked(entity, unlockName)` and `describeLock(unlockName)` (the requirements in words,
  through `ProgressionManager.describeRequirements`, the one wording the character page also uses).
- **An option no recipe names is open to all**, so the game plays whole before any recipe is written; nothing is
  locked for no being (the editor's tables). A station may name a discovery to fall back on instead
  (`isLocked(entity, unlockName, discoveryName)`, `describeLock(unlockName, discoveryName)`): the option then opens
  once the being has found anything at or under that path, while recipes, where any name the option, always decide.
  It is the rule for structures: a construct's option opens when the construct is discovered (walked into), and a
  recipe can ask for more, as a great castle asks for many of its rooms (`discovered`, `name: layout/Castle`,
  `count: 6`) or a talk with an architect (any path such a talk records). See `.claude/docs/ProgressionPipeline.md`
  for how discoveries are recorded. The builder's bench offers a construct by its own unlock,
  `structure/build/<construct>` behind `construct/<construct>` (a castle's or a dungeon's pieces each discovered as the
  player walks them), and always offers the player's own kept structures.
- **The drafting table is locked through it.** Every option of the table is named
  `shipwright/<tool>/<option>` (`ShipwrightManager.getOptionUnlockName`): the tool's lower-case name (`deck`, `walls`,
  `openings`, `stairs`, `furniture`, `styles`, `masts`), then the option's enum name, the helm, capstan or console, a
  drive, a furnishing table's name, a style's name or `mast`. In the game a locked option is refused where it would be
  set down, the ghost says why ("Locked: needs ..."), and a locked style is refused when picked.
- **Blueprints unlock designs.** A blueprint paper (an item with `"blueprint"`) read by the player copies its design
  into their library, where the table it belongs to opens it. Papers are bought at a draughtsman's or found
  (`Shop.md`).
- **Every drafting table shares one core** (`craftingpipeline/drafting`): `DraftBlueprintStruct` (what a table draws:
  a whole `copy`, `set`, the shown name) and `DraftSessionInstance` (the crafter, blueprint, saved name, history,
  stroke, cursor, placement problem, status, name typed and sheet pixels), which each table's session extends with its
  own tools (`ShipwrightSessionInstance`, `ConstructDraftSessionInstance`); both keep their files through
  `DraftStorage` and name them through `DraftNameUtility`. The operations they share are
  `CraftingManager`'s (`DraftingBranch`: `undoDraft`, `redoDraft`, `renameDraft`); each table then builds what
  changed its own way, and each table's screen leaves through `DraftLeave` and, in the editor, writes the game's
  assets through a `DraftAssetWriter` its tab sets. Never give a table history, a cursor or naming of its own.
- **Examples:** `recipes/shipwright/Motors` (console, inboard and outboard motors at Seafaring 10) and
  `recipes/shipwright/AirShips` (fan and envelope at Seafaring 30). Edit or delete them freely.

## Not decided yet (the owner's design)

How recipes are crafted: whether they take ingredients and make items, any crafting menu or station other than the
drafting table and the painter's easel (which the owner asked for; see `.claude/docs/Vehicle.md`, Designs), time,
practice and deeds. Build none of it until the owner says how crafting plays.
