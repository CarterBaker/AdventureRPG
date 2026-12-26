# Crafting Pipeline — Instructions for Claude

Recipes, unlocks and the drafting tables' shared core. The design is in `.claude/docs/Crafting.md`.
`.claude/CLAUDE.md` still applies in full.

---

## What it is

`CraftingPipeline` creates `RecipeManager` (every recipe, loaded in `awake()`, indexed by station and by unlocked
option) and `CraftingManager` (the one standard way a station's options are unlocked).

## Where everything lives

| Folder | Holds |
|---|---|
| `recipe/`, `recipemanager/` | `RecipeData`, `RecipeHandle`; `RecipeManager`, `RecipeLoader`, `RecipeBuilder` |
| `craftingmanager/` | `CraftingManager`, `DraftingBranch` (history and renaming every drafting table shares) |
| `drafting/` | `DraftSessionInstance` (one table in use), `DraftBlueprintStruct`, `DraftAssetWriter`, `DraftLeave`, `DraftStorage` |
| `util/` | `DraftNameUtility` (a typed name to a PascalCase resource name and back) |

## Who owns each operation

- **Is a recipe unlocked:** only `CraftingManager`, reading requirements through `ProgressionManager` exactly as a
  profession's are.
- **A station's list:** `RecipeManager`, indexed once after every recipe loads; never searched per call.
- **Blueprints:** `CraftingManager.copyBlueprint` copies the design a paper names (`ItemBlueprintStruct`) into the
  player's library, `hasBlueprint` says it is there already. `PlacementManager.copyBlueprint` is the reading of it.
- **A drafting table's history and name:** `DraftingBranch`; each table builds what changed in its own way.

## Settings

`CraftingSetting` beside `CraftingPipeline`: the recipe builder keys first, then:

- **Recipes.** The section a recipe is listed under when it names none.
- **Requirements.** A requirement in words, shared by the character page, crafting tables and the drafting table.
- **Discovery.** What a being finds is named as a path, so a requirement counts everything found under a name: a
  construct walked into, a layout and each of its constructs, or anything else the world records.

## Structs kept

`DraftBlueprintStruct` is the abstract sheet every table subclasses and snapshots for its history. `DraftLeave` and
`DraftStorage` are code paths, not content.
