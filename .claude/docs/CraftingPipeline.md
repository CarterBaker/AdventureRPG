# Crafting Pipeline: Instructions for Claude

Recipes, the stations things are made at, unlocks and the drafting tables' shared core. The design is in
`.claude/docs/Crafting.md`. `.claude/CLAUDE.md` still applies in full.

---

## What it is

`CraftingPipeline` creates `WorkTypeManager` (the kinds of work, loaded in `awake()`), `RecipeManager` (every recipe,
indexed by station, by unlocked option and by what it makes), `CraftingManager` (the one standard way anything is
unlocked) and `WorkshopManager` (making things at stations, the one way by hand and from the menu).

## Where everything lives

| Folder | Holds |
|---|---|
| `worktype/`, `worktypemanager/` | `WorkTypeData`, `WorkTypeHandle` (sawing, forging, mending); manager, loader, builder of `assets/works/` |
| `recipe/`, `recipemanager/` | `RecipeData`, `RecipeHandle`, `RecipeMaterialStruct`, `RecipeStepStruct`; manager, loader, builder |
| `work/` | `WorkInstance` (one thing being made, held by its station's item and saved with it), `WorkKind` (`MAKE`, `MEND`, `PART`: code paths, not content) |
| `workshop/` | `StationStruct` (a station where it stands), `MaterialSourceStruct` (a thing at hand and where it lies) |
| `workshopmanager/` | `WorkshopManager` and its branches: `StationBranch` (which stations are near), `MaterialBranch` (what is at hand), `ChoiceBranch` (what laid things become), `WorkBranch` (the work itself), `TendBranch` (looking after it), `NoteBranch` (the line under the crosshair) |
| Per window (`RuntimeContext` creates it) | `workshopmanager/StationRenderSystem` (what lies on stations, glowing as hot as it is) |
| `craftingmanager/` | `CraftingManager`, `DraftingBranch` (history and renaming every drafting table shares) |
| `drafting/` | `DraftSessionInstance` (one table in use), `DraftBlueprintStruct`, `DraftAssetWriter`, `DraftLeave`, `DraftStorage` |
| `util/` | `DraftNameUtility` (a typed name to a PascalCase resource name and back) |

The menu is `menupipeline/menueventsmanager/menus/workshop/` (the list, the details, the buttons) inside the inventory's
station session; the tool rubbed over a piece there is `menus/inventory/InventoryWorkBranch`.

## Who owns each operation

- **A stroke:** only `WorkshopManager.strike`. A blow in the world (`StrikeBranch`) and a tool rubbed over the piece in
  the menu both call it, and `TendBranch` works an automatic piece through the same `WorkBranch.stroke`.
- **Beginning, moving on, finishing, giving up:** only `WorkBranch`. It spends the materials, lays the piece, changes its
  shape, moves it to the next station, forges what comes out (`GearBranch.forge`) and hands materials back.
- **Aiming at what lies on a station** is aiming at the station: `PlacementManager.findTargetItem` asks `castLaid`, for a
  station's own cells stop at its top.
- **What is at hand:** only `MaterialBranch.survey`, once, and then every question is read from that look. Call it before
  asking `countBatches`, `isKnown`, `hasTool` or `collectTendable`.
- **Is a recipe unlocked:** only `CraftingManager`, reading requirements through `ProgressionManager` exactly as a
  profession's are. A recipe's paper is a discovery at `recipe/<name>` (`WorkshopManager.learn`).
- **A spot that is no station** (`StationStruct.setSpot`, a place and a reach) is asked the same questions: the shipyard
  looks round itself through `WorkshopManager`'s Spot section (`survey`, `findTool`, `findItemOf`, `take`, `takeItem`,
  `work`), so what is near, whose it is and what is used first are decided once.
- **A station's list:** `RecipeManager`, indexed once after every recipe loads; never searched per call.
- **Blueprints:** `CraftingManager.copyBlueprint` copies the design a paper names (`ItemBlueprintStruct`) into the
  player's library, `hasBlueprint` says it is there already. `PlacementManager.usePaper` is the reading of any paper.
- **A drafting table's history and name:** `DraftingBranch`; each table builds what changed in its own way.

## The formats

- **A kind of work** (`assets/works/Works.arpg`, `Works` schema): `tool` (none for bare hands), `skill`, `strokes`, the
  `seconds` it then goes on by itself, `burns` (needs air), `heats`, `hot` (only while it glows), `cue`, `effect` and the
  `stations` it is done at (none for shipbuilding, done at a yard). A new station is an item with `"station": "workshop"` and an open `container`, named here.
- **A recipe that makes a thing** (`assets/recipes/`, `Recipes` schema): `makes` (`item`, `count`), `materials` (each
  `items` by name or file with a `count` or `kilograms`, or `ore_of` an atom), `steps` (each a `work` and the `shapes` the
  piece goes through), `trade`, `limit`, `section`, `requirements`. One that unlocks a table's options has `station` and
  `unlocks` instead.
- **A recipe's paper:** an item with `"teaches"`, the recipe's name; the recipe asks for `discovered` at that path.

## Settings

`CraftingSetting` beside `CraftingPipeline`, one label to a class: the builders' keys, then:

- **Workshop Manager.** What a clean stroke is: hot enough, or in rhythm.
- **Station Branch.** The reach of a station, 8 m, and the oxygen a fire needs.
- **Work Branch.** The shares mending takes and taking apart gives; how trade and care lift the tier.
- **Tend Branch.** How often stations are looked for and how fast a being works by itself.
- **Requirements** and **Discovery.** Words shared by the character page, crafting and the drafting tables. What a being
  finds is named as a path, so a requirement counts everything found under a name.

## Structs kept

`StationStruct` and `MaterialSourceStruct` are filled in place and reused by every look around. `RecipeMaterialStruct` and
`RecipeStepStruct` are a recipe's parts. `DraftBlueprintStruct` is the abstract sheet every table subclasses and snapshots
for its history. `DraftLeave` and `DraftStorage` are code paths, not content.

## Traps

- **Looking at a station saves nothing.** `StationBranch.findItem` reads; only `resolveItem` makes a generated station's
  own item real and so saved. Call `record` after every change to one.
- **A stroke never takes anything apart.** Taking apart is only ever ordered from the menu, or a few blows too many would
  undo the sword just finished.
- **The piece moves by itself.** After a step whose next work another station does, `TendBranch` moves it within a
  quarter of a second, so never hold a `StationStruct` as the place of a work.
- **Nothing runs while nobody looks.** A furnace or a cooling piece is worked out from the clock when somebody is near.
- **The workbench's room is wider than its top** (64 by 40 by 32), so a great table fits; `placeCentered` lays things in
  the middle and the rest beside it, and the menu's view is framed on the model and moves back for what hangs over.
- **Recipes load in `awake()` after every item**, and a content piece named as a shown material asks for its content
  first.
