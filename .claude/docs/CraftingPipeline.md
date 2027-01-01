# Crafting Pipeline: Instructions for Claude

Recipes, the stations things are made at, unlocks and the drafting tables' shared core. The design is in
`.claude/docs/Crafting.md`. `.claude/CLAUDE.md` still applies in full.

---

## What it is

`CraftingPipeline` creates `WorkTypeManager` (the kinds of work, loaded in `awake()`), `RecipeManager` (every recipe,
indexed by station, by unlocked option and by what it makes), `CraftingManager` (the one standard way anything is
unlocked), `WorkshopManager` (making things at stations, the one way by hand and from the menu),
`BuildMaterialManager` (what ships and houses are built of) and `BuildManager` (everything that goes up in stages, a
ship in its yard and a house on its ground alike).

## Where everything lives

| Folder | Holds |
|---|---|
| `worktype/`, `worktypemanager/` | `WorkTypeData`, `WorkTypeHandle` (sawing, forging, mending); manager, loader, builder of `assets/works/` |
| `recipe/`, `recipemanager/` | `RecipeData`, `RecipeHandle`, `RecipeMaterialStruct`, `RecipeStepStruct`; manager, loader, builder |
| `work/` | `WorkInstance` (one thing being made, held by its station's item and saved with it), `WorkKind` (`MAKE`, `MEND`, `PART`: code paths, not content) |
| `workshop/` | `StationStruct` (a station where it stands), `MaterialSourceStruct` (a thing at hand and where it lies) |
| `workshopmanager/` | `WorkshopManager` and its branches: `StationBranch` (which stations are near), `MaterialBranch` (what is at hand), `ChoiceBranch` (what laid things become), `WorkBranch` (the work itself), `TendBranch` (looking after it), `NoteBranch` (the line under the crosshair) |
| `buildmaterial/`, `buildmaterialmanager/` | `BuildMaterialData`, `BuildMaterialHandle`, `BuildSurfaceStruct` (a ship's texture as the material it stands for); manager, loader, builder of `assets/buildmaterials/` |
| `build/` | `BuildInstance` (one thing going up: keeper, plan, store, strokes, worker), `BuildPlanStruct` (its courses: stage, material and kilograms each), `BuildStoreStruct` (all that is saved of it: courses fitted, what was put in, what is ordered), `BuildKeeper` (what a kind of thing being built answers for) |
| `buildmanager/` | `BuildManager`, `BuildWorkBranch` (strokes, stock, taking down, handing back), `BuildOrderBranch` (sending for what is missing) |
| Per window (`RuntimeContext` creates it) | `workshopmanager/StationRenderSystem` (what lies on stations, glowing as hot as it is) |
| `craftingmanager/` | `CraftingManager`, `DraftingBranch` (history and renaming every drafting table shares) |
| `drafting/` | `DraftSessionInstance` (one table in use), `DraftBlueprintStruct`, `DraftAssetWriter`, `DraftLeave`, `DraftStorage` |
| `util/` | `DraftNameUtility` (a typed name to a PascalCase resource name and back) |

The menu is `menupipeline/menueventsmanager/menus/workshop/` (the list, the details, the buttons) inside the inventory's
station session; the tool rubbed over a piece there is `menus/inventory/InventoryWorkBranch`. The panel of anything
going up is `menueventsmanager/menus/buildyard/BuildYardBranch`.

## Who owns each operation

- **A stroke:** only `WorkshopManager.strike`. A blow in the world (`StrikeBranch`) and a tool rubbed over the piece in
  the menu both call it, and `TendBranch` works an automatic piece through the same `WorkBranch.stroke`.
- **Beginning, moving on, finishing, giving up:** only `WorkBranch`. It spends the materials, lays the piece, changes
  its shape, moves it to the next station, forges what comes out (`GearBranch.forge`) and hands materials back.
- **Aiming at what lies on a station** is aiming at the station: `PlacementManager.findTargetItem` asks `castLaid`, for
  a station's own cells stop at its top.
- **What a spent material leaves behind** (`"leaves"`: the flask its water came in) is handed over by `WorkBranch` as
  the thing is finished; giving the work up hands back the material itself instead.
- **Is the air here what a work needs:** only `StationBranch.hasAirFor`. A work that `burns` wants
  `FIRE_OXYGEN_PASCALS` of oxygen, or a sheltered hull. One that `draws` an atom wants `DRAWN_AIR_PASCALS` of every
  particle holding it taken together, asked of the planet's own air at that height, aboard a ship too. Which particles
  those are is worked out once as the works load (`ParticleManager.collectParticleIDsHoldingAtom`).
- **What is at hand:** only `MaterialBranch.survey`, once, and then every question is read from that look. Call it
  before asking `countBatches`, `isKnown`, `hasTool` or `collectTendable`.
- **Is a recipe unlocked:** only `CraftingManager`, reading requirements through `ProgressionManager` exactly as a
  profession's are. A recipe's paper is a discovery at `recipe/<name>` (`WorkshopManager.learn`).
- **Building in stages:** only `BuildManager`. A hammer in the world (`StrikeBranch`) and the panel both come to
  `BuildWorkBranch.strike`, so both cost the same. A `BuildKeeper` (`ShipyardManager` for ships, `ConstructBuildManager`
  for houses) registers in `awake()` and answers only for the world: which builds stand, which one is looked at, where a
  course is, showing a course, finishing and clearing.
- **What a thing is built of:** only `BuildMaterialManager`: `getSurface` for a ship's texture, `getMaterialOfBlock` for
  a block. One nothing claims is the common material's.
- **A spot that is no station** (`StationStruct.setSpot`, a place and a reach) is asked the same questions: a thing
  being built looks round itself through `WorkshopManager`'s Spot section (`survey`, `findTool`, `findItemOf`, `take`,
  `takeItem`, `work`), so what is near, whose it is and what is used first are decided once.
- **A station's list:** `RecipeManager`, indexed once after every recipe loads; never searched per call.
- **Blueprints:** `CraftingManager.copyBlueprint` copies the design a paper names (`ItemBlueprintStruct`) into the
  player's library, `hasBlueprint` says it is there already. `PlacementManager.usePaper` is the reading of any paper.
- **A drafting table's history and name:** `DraftingBranch`; each table builds what changed in its own way.

## The formats

- **A kind of work** (`assets/works/Works.arpg`, `Works` schema): `tool` (none for bare hands), `skill`, `strokes`, the
  `seconds` it then goes on by itself, `burns` (needs air), `draws` (the atom it takes out of the air), `heats`, `hot`
  (only while it glows), `cue`, `effect` and the `stations` it is done at (none for building, done where the thing
  stands). A new station is an item with `"station": "workshop"` and an open `container`, named here.
- **What ships and houses are built of** (`assets/buildmaterials/`, `BuildMaterials` schema, one file a material): the
  `items` that count as it, the one `ordered` and `shown`, what it is `fastening` with, `surfaces` (a ship's textures,
  each with its tonnes and drafting colour), `blocks` and `kilograms_per_block` (a house's). One is `common` for
  textures and one `common_block` for blocks. A block sided and lined (`Dark Timber Roof ...`) is found by the name
  before its side.
- **A recipe that makes a thing** (`assets/recipes/`, `Recipes` schema): `makes` (`item`, `count`), `materials` (each
  `items` by name or file with a `count` or `kilograms`, or `ore_of` an atom), `steps` (each a `work` and the `shapes`
  the piece goes through), `trade`, `limit`, `section`, `requirements`. One that unlocks a table's options has `station`
  and `unlocks` instead.
- **A recipe's paper:** an item with `"teaches"`, the recipe's name; the recipe asks for `discovered` at that path.

## Settings

`CraftingSetting` beside `CraftingPipeline`, one label to a class: the builders' keys, then:

- **Workshop Manager.** What a clean stroke is: hot enough, or in rhythm.
- **Station Branch.** The reach of a station, 8 m, and the oxygen a fire needs.
- **Work Branch.** The shares mending takes and taking apart gives; how trade and care lift the tier.
- **Tend Branch.** How often stations are looked for and how fast a being works by itself.
- **Build Material Builder**, **Build Instance**, **Build Work Branch**, **Build Order Branch.** The keys of a material,
  the strokes to a course, how far what is handed back is spread, and what an order costs and how long it takes.
- **Requirements** and **Discovery.** Words shared by the character page, crafting and the drafting tables. What a being
  finds is named as a path, so a requirement counts everything found under a name.

## Structs kept

`StationStruct` and `MaterialSourceStruct` are filled in place and reused by every look around. `RecipeMaterialStruct`
and `RecipeStepStruct` are a recipe's parts. `BuildPlanStruct` is worked out once and shared with the threads that stand
the ground up, `BuildStoreStruct` is handed between them, the world and the saves, and `BuildSurfaceStruct` is a
material's part. `DraftBlueprintStruct` is the abstract sheet every table subclasses and snapshots for its history.
`DraftLeave` and `DraftStorage` are code paths, not content.

## Traps

- **`BuildStoreStruct` is read by other threads**, so its count of courses is volatile and only `BuildWorkBranch.fit`
  changes it. Course 0 is the ground or the cradle: it costs nothing and is always there.
- **Looking at a station saves nothing.** `StationBranch.findItem` reads; only `resolveItem` makes a generated station's
  own item real and so saved. Call `record` after every change to one.
- **A stroke never takes anything apart.** Taking apart is only ever ordered from the menu, or a few blows too many
  would undo the sword just finished.
- **A step without strokes** (smelting, baking, brewing) shows its shape as it starts, not as it ends: `leaveGoing` is
  the one place a work is left to go on by itself.
- **A recipe never weighs less than what it makes.** Materials put in, less what they leave behind, are the most the
  thing may weigh.
- **The piece moves by itself.** After a step whose next work another station does, `TendBranch` moves it within a
  quarter of a second, so never hold a `StationStruct` as the place of a work.
- **Nothing runs while nobody looks.** A furnace or a cooling piece is worked out from the clock when somebody is near.
- **The workbench's room is wider than its top** (64 by 40 by 32), so a great table fits; `placeCentered` lays things in
  the middle and the rest beside it, and the menu's view is framed on the model and moves back for what hangs over.
- **Recipes load in `awake()` after every item**, and a content piece named as a shown material asks for its content
  first.
