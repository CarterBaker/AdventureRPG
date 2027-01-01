# Save Pipeline (code guide)

Where the save code lives, who owns each operation, its settings and its traps. The design (one universe, many players;
save only what players change) is in `.claude/docs/Save.md`. `.claude/CLAUDE.md` still applies in full.

---

## Layout

- **`SavePipeline`** (`application/bootstrap/savepipeline/`) creates `SaveManager`, the one public entry point for
  anything written to or read from `Saves/`.
- **`savemanager/`:** `SaveManager` and its package-private branches, one to a kind of saved thing.

| Class | Owns |
|---|---|
| `SaveManager` | The character saves and the world's: listing, writing and restoring a character, the libraries, and every call the world makes into its saves (`recordCell`, `applyEdits`, `recordItemTaken`, `applyItems`, the world's memory) |
| `PlayerSaveBranch` | A window's player captured as a character save and written |
| `PlayerRestoreBranch` | A character save validated whole, then applied to a window's player in place |
| `ChunkEditBranch` | Every cell changed after generation, per world, in region files of square chunks |
| `PlacementSaveBranch` | The structures players stood, per world, each still going up with its store, written again as the world is left |
| `BuildArpgBranch` | The one way the store of anything half built is kept and made again, a yard's and a house's alike: courses fitted, what was put in, what is ordered and when it comes |
| `WorldItemBranch` | Every world item a player changed, per world |
| `WorldMemoryBranch` | The world's memory file: read the first time the world is asked about, held, written with the saves |
| `UniverseSaveBranch` | The universe's file: the moment its one clock counts from, the format everything under `Saves/` was written in, the universe the saves were made in and the three seeds it was drawn from; `isCurrent()` is true only while all of them are there and are the ones being played |
| `StaleSaveBranch` | Saves this game cannot load: asks once at start whether to delete them, before anything reads one |
| `ItemArpgBranch` | The one way a real item is kept and made again (name, stack, whose it is, gear's level, tier, condition and bonuses, look, contents); whatever is as on a new item is left out |
| `ProgressionArpgBranch` | What a character has become, in its save's `progression` block: level, progress, points, attributes, morality, trades, skills, deeds, professions, by name |
| `RemainsArpgBranch` | The one way a body is kept and laid again: whose, by whom, its look, vessel, what is still worn, each part's place, turn and wound, in the canonical axes of its chunk |
| `VehicleSaveBranch` | Which vehicles are folded into the world's memory as their chunk goes (or as they drift out of the loaded world), unfolded as it comes, and noted as the world is written; never one somebody rides |
| `VehicleArpgBranch` | The one way a vehicle or a yard is kept and made again: its type, its drawing when a player drew it, its pose, sails, doors, anchors, gear, shield, water, cargo, and a yard's posts and store |
| `LibrarySaveBranch` | The libraries a player keeps: ships, structures, designs |

- **Data folders:** `chunkedit/` (`ChunkEditRegionStruct`, `ChunkEditStruct`), `worlditemrecord/`
  (`WorldItemRecordStruct`, `WorldItemRecordTableStruct`, `WorldItemRecordKind`), `worldmemory/`
  (`WorldMemoryInstance`, `BeingMemoryStruct`, `RemainsRecordStruct`,
  `VehicleRecordStruct`), `library/` (`SaveLibrary`).
- **`util/`:** `ChunkEditCellUtility` (a chunk's cell packed into one int, the key every saved edit uses),
  `SaveAxisUtility` (a place and a turn carried onto the world's own axes and back, for bodies and vehicles).

## Settings

`SaveSetting` beside `SavePipeline`, in the shader token list, one label per class in creation order; every key of a
character save, a region file, the world items file and the world's memory is a `PLAYER_SAVE_KEY_*`,
`WORLD_MEMORY_KEY_*`, `ITEM_ARPG_KEY_*`, `PROGRESSION_ARPG_KEY_*` or `<CLASS>_KEY_*` setting (`PlayerSaveBranch` and
`PlayerRestoreBranch` share one set). `SAVE_PATH` and the other file paths stay in `EngineSetting`.

- **Chunk edits.** Every cell changed after generation, kept per world in region files of square chunks
  (`CHUNK_EDIT_REGION_CHUNKS`): its block, sub-block mask, orientation (turned to the chunk's canonical axes like the
  mask) and coverage, now and as generation stood it. `getEditDay` answers when a cell was last changed, which melting
  counts from. Prints in snow are never saved.
- **World memory.** What play changes laid over what code derives, kept once per planet: the day a being that never
  fell falls on, the day a possession never taken was taken on, a
  filling's renewed thing with the day it is back (`WorldItemStruct.renewDay`, its record dropped then) (a shop's sold good is kept as one, by its good's
  identity), the day a thing a household lacked was brought to it (`getGivenDay`), what a till gained or gave and the
  day it is filled again (`getTillChange`, `recordTill`), the wrongs known of (`getCrimes`, only the law pipeline
  reads or changes them), the bodies lying about (`keepRemains` as a chunk leaves, `noteRemains` for those still in
  the world as it is written, `restoreRemains` as the chunk returns, until their last day), the shops and land players
  own (`getHoldings`, `RankPipeline.md`), the years in which a being's regard for a character it barely knew fades by
  half and how many times longer the strongest regard lasts, the regard either way below which it is forgotten, and
  the years a name a being was asked to call a character by is kept once it has forgotten the character.

## Structs kept

`WorldMemoryStruct` became `WorldMemoryInstance`, made by `WorldMemoryBranch` (one per world, held and changed for the
session). The rest stay Structs because the chain cannot hold them: `ChunkEditRegionStruct` and `ChunkEditStruct`
(packed records a region file is read into and written from), `WorldItemRecordStruct` and its table (records),
`BeingMemoryStruct` (one being's entry inside the world's memory), `RemainsRecordStruct` (one body's tree, its chunk and
its last day, unread until its chunk is there).

## A character save

`PlayerRestoreBranch` applies a save only when it holds everything `PlayerSaveBranch` writes; one that lacks a part is
logged and skipped whole. `known_names` holds the identities of everybody who told the character their name, and each
notebook entry the asker's `title` beside its name. Food and drink at work are kept as the item's name and how long
ago it was had (`servings`). `bookmarks` holds, for every book left part way, its name, section and character
(`BookmarkArpgBranch`). An item that is a journal keeps its identity as `journal`, and each notebook entry the `journal`
it was written in; `SAVE_FORMAT` is 5 since.

## Stale saves

`SavePipeline` is created right after the universe pipeline, so `SaveManager.awake()` runs before every pipeline that
reads a save. Its first step, `StaleSaveBranch.clear()`, asks when there are files under `Saves/` and
`UniverseSaveBranch.isCurrent()` is false: no file, one that cannot be read, another `SAVE_FORMAT`, another universe or
another seed. The question is the system's own dialog (`WindowPlatform.ask`), since no menu can draw yet. Yes deletes
the whole folder and the start carries on; no ends the process (`EnginePackage.abandonStart`) with nothing disposed or
written. It is the same for the game, the editor and the tools that run the game's bootstrap.

## Work left on a station

The work is part of its station's item (`ItemArpgBranch`): recipe, step, strokes, heat, piece and what was spent, by
name, so it is given back whole when given up after a load.

## Traps

- Format 3 holds what the player answered to situations, its renown by place, the bounties it is owed and the outfit a
  wrong was done in, all with the world's memory.
- **A change to anything written under `Saves/` raises `SaveSetting.SAVE_FORMAT`** in the same change: a key added,
  renamed or read another way, in a character, a world's files or a library. Nothing else tells the start that older
  saves no longer load; forget it and they crash the game or are skipped.
- **Every write under `Saves/` keeps the universe's file beside it** (`SaveManager.keepUniverse`), or the next start
  takes what was written for stale.
- **Nothing else writes under `Saves/`.** A new kind of saved state is a branch here and a `SaveManager` method, kept
  with its day (`Save.md`).
- **What a witness has not told is written as told** and joined into one wrong on reading
  (`WorldMemoryInstance.addCrime`).
- **A vehicle that can no longer be built stays in the file** and is logged each time its chunk comes near.
- **IDs are never saved.** Items, blocks and beings are kept by name or identity; IDs are resolved again on read.
- **The world's memory is shared across threads only for the material tallies.** Mending on any thread adds to them
  under the map's lock; everything else changes on the main thread.
- **Loading never throws worn gear away for its level.** `PlayerRestoreBranch` takes on the progression before the
  inventory, and puts worn items back with `InventoryHandle.restore`, which asks only for the fit; `canEquip` would
  refuse, and so lose, whatever stands above the wield level.
- **A stale save changes nothing.** `PlayerRestoreBranch` validates the whole save before it touches the player; keep
  new fields inside that validation.
