# Saves

How the game keeps what players change and derives everything else: one universe to a computer, every save through the
save pipeline, world items kept by the world. The code guide is `.claude/docs/SavePipeline.md`. Read it before
touching `application.bootstrap.savepipeline`, anything written under `Saves/`, or anything that decides what is
saved. `.claude/CLAUDE.md` still applies in full.

---

- **One universe, many players.** The game has one universe to a computer (perhaps a second for multiplayer, kept
  apart); a save is a player within it, standing on one of its planets. What belongs to the world (cells changed after generation, structures players
  stood) is kept once per world under `Saves/Planets/<Planet>/`, shared by every character, never in a character's save.
- **Every save goes through the save pipeline.** `SaveManager` (`application.bootstrap.savepipeline`) owns what is
  written to and read from `Saves/`, a branch to each kind (`PlayerSaveBranch`, `ChunkEditBranch`,
  `PlacementSaveBranch`, `LibrarySaveBranch`, `WorldMemoryBranch`, `WorldItemBranch`); other systems call it, never a
  file of their own under `Saves/`. A real item is kept and made again only through `ItemArpgBranch` (by name, its stack,
  its gear and what it holds), for a character's equipment and the world's items alike. The libraries a player keeps
  (`SaveLibrary`: ships, structures, designs) are listed, read, written and deleted through `SaveManager.listLibrary`
  and its `*LibraryEntry` methods; files of other kinds a library keeps beside its entries (a design's picture and bake)
  go into the folder `resolveLibraryDirectory` names. Cells changed after generation are recorded through
  `SaveManager.recordCell` by `BlockPlacementSystem`, kept by name in canonical chunk axes in region files of
  `CHUNK_EDIT_REGION_CHUNKS` square, laid back over every chunk generated (`SaveManager.applyEdits`, `GenerationBranch`)
  and written whenever a character is saved. What generation stood in each changed cell is kept as it is overwritten, so
  `BlockPlacementSystem.restoreCell` gives a cell back as it was built and the saves forget it; villagers mend their own
  village's buildings that way, and those who live along a road between settlements the buildings of that road
  (`NpcRepairBranch`, the `REPAIR` mind), never a structure a player stood or the world's own placements. Every edit
  keeps the day it was made (`hours` in the region file), and a cell a player broke in a settlement's building
  (`SettlementManager.findMender`) settles back as its chunk generates once a drawn `SETTLE_MEND_MIN_DAYS` to
  `SETTLE_MEND_MAX_DAYS` have passed, forgotten like a cell its villagers mend. Either way the settlement's tally of the
  material it used is raised in the world's memory by where the block's material comes from (its required tool type's
  `source`: quarry, wood lot or bought), and the derived world shows it (`SettlementWorksBranch`): a quarry pit a drawn
  bearing past the settlement's edge dug a block for every block of stone and earth, a wood lot cleared of trees as wide
  as the wood used; what was bought shows only in the tally, for the economy to come.
- **The universe has one clock.** `Saves/Universe.arpg` (`UniverseSaveBranch`) keeps the moment of real time it counts
  from, written when the first character is made; the time on every planet is worked out from it, so it passes while
  no one plays. Leaving a planet writes what it remembers (`SaveManager.leaveWorld`).
- **Saves belong to one universe.** The same file keeps the universe's name and the three seeds everything is
  drawn from (`UniversePipeline.md`, Seeds), and the format the saves were written in. What players did in another
  universe or under another seed would lie on other ground among other people, and an older format cannot be read.
- **Old saves are cleaned up at start (owner's rule).** The game and the editor find saves they cannot load before
  anything reads one and ask whether to delete them: yes deletes everything under `Saves/`, the libraries of ships,
  structures and designs included, and carries on; no closes. Nothing ever converts an old save.
- **World items are kept by the world.** Every world item a player changes is kept in the world's
  `Saves/Planets/<Planet>/Items.arpg` (`WorldItemBranch`, canonical chunk axes, read on the main thread as the world's
  clock is wired and laid back over every chunk generated, `SaveManager.applyItems`): an item generation stands that a
  player took (`recordItemTaken`, from `ItemBranch.pickUp` and a door turned by `ItemActionBranch`), what a player left
  in a real item it opened (`recordItemOpened`, from `WorldItemPlacementSystem.resolveItemInstance`, a household's
  things included through `applyDerivedItem`), and an item set down in play (`recordItemPlaced`: set down, a door
  turned, a player's shot landed, a thing set down while away), kept whole until the day someone takes it by formula
  (never inside a structure of a player's, after `WORLD_ITEM_SETTLEMENT_LINGER_DAYS` in a settlement,
  `WORLD_ITEM_WILD_LINGER_DAYS` elsewhere), the record then forgotten; set back where generation stood it, its taking is
  forgotten. Every world item knows its origin (`WorldItemOrigin`: generated, placed, or derived for a household), which
  decides what is kept.
- **Save only what the players change; derive everything else (owner's rule).** Whatever code can work out from the
  seeds, the time and formulas (every being's life, family, looks, nature, bonds, where it is and what it does)
  is never saved, however long the world was left. The world's memory (`Saves/Planets/<Planet>/Memory.arpg`,
  `WorldMemoryBranch`) keeps only the perturbations: each being's regard for the characters of the world and the names
  it calls them by with the day they were kept (what it still remembers worked out from the time passed as it comes
  again, never ticked down while away), the day each being fell that no trace of its life held, each thing a household
  keeps that a player took, until its household has another, each thing a player brought a household that lacked it,
  each good a shop sold or lost, until its place on the shelf is filled again, the silver a till gained or gave, until
  it is filled again, each wrong somebody knows of, with the place and the day, until it is made good or forgotten, each
  body lying in the world with what is on it, until it is carried off or its last day, each vehicle and building yard
  where it was left, with its cargo, its state and, when a player drew it, the drawing it was built from, and each shop
  or piece of land a player owns, with the day its takings were last handed over (see `.claude/docs/Dialogue.md` §4,
  `Shop.md`, `Law.md`, `Quest.md` and `Rank.md`). A new kind of saved state needs a player's doing behind it, and is
  kept with its day so its consequences are worked out from the time passed rather than updated while no one looks.
  Nothing derived is ever walked forward from the world's start: whatever a day holds is worked out from that day
  (tenures, stays), at the same cost on any day.
- **Every NPC is a formula of location, time and seed, like a chunk.** Nothing of the population is saved but the
  players' perturbations (see `.claude/docs/Population.md`).
