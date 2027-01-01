# QuestPipeline

Code guide to `application.bootstrap.questpipeline`: the kinds of need people have, the places they tell the way by,
and every player's notebook. The design is `Quest.md`. `.claude/CLAUDE.md` still applies in full.

---

## Where everything lives

| Folder | Holds |
|---|---|
| `needmanager/`, `need/` | `NeedManager` (palette), `NeedLoader`, `NeedBuilder`; `NeedData`, `NeedHandle`, `NeedSource` (where a need comes from, with its `DialogueMatter`), `NeedThingStruct` |
| `landmarkmanager/`, `landmark/` | `LandmarkManager` (by construct name and by asked word), its loader and builder; `LandmarkData`, `LandmarkHandle` |
| `questmanager/` | `QuestManager`: the notebooks, writing down, finding what was brought, settling |
| `quest/` | `NotebookInstance`, `QuestRecordStruct` (one thing asked for), `QuestState` |

Elsewhere: `NpcNeedBranch` (`entitypipeline/npcmanager/`) works out what a resident needs and writes it into a talk;
`NpcWayBranch` tells the way and finds landmarks; `NpcPossessionBranch.findLack()` and `supply()` read and mend a
household's ledger; `NotebookBranch` (`menupipeline/.../menus/notebook/`) writes a journal out as a book, which
`BookBranch` opens; `NotebookArpgBranch` (`savepipeline/savemanager/`) saves it.

## Who owns each operation

- **What somebody needs:** `NpcNeedBranch.findNeed()`. Every need is tried in the order of its file; the draw is by
  identity and need over a window of `days`, then the source must stand: `findOutlaw` (the roamers of
  `NpcRoamBranch`), `findLack` (the ledger), `findReceiver` (a grown one in another home, from its lineage, loaded or
  not).
- **What a talk may say:** `NpcNeedBranch.brief()` adds the need's matter (`ROBBED`, `MENACED`, `LACKING`, `CRAVING`,
  `MESSAGE`) and how far it has come (`ASKED`, `READY`, `SEEN_TO`, `AWAITED`, `STOLEN`), and fills `<want>`, `<whom>`,
  `<way>` and `<reward>`. What is asked for somebody the player was never given the name of says their trade
  (`briefUnnamed`). `briefWay()` adds `KNOWN_WAY` with `<place>` and `<route>`.
- **What a reply does:** the actions `ask` (writes it down), `receive`, `receive_gift` and `miss`, settled by
  `NpcNeedBranch.settle()`, which calls `QuestManager.note()`, `complete()` or `miss()`.
- **A thing brought to a household** is kept in the world's memory by its owner and day
  (`SaveManager.getGivenDay`), and `NpcPossessionBranch.walkUnit()` lays it over the formula.
- **A fallen outlaw:** `NpcManager.fall()` calls `hearFall()`, which adds the stolen thing to what it drops, or marks
  the record `MET`.

- **The journal:** a `NotebookInstance` holds everything asked, written down or not. `findJournal()` finds the item
  (`journal` in its definition), `writeDown()` enters what was said within `QUEST_RECALLED_DAYS` in it, by the item's
  `journalIdentity`, given when first written in. `takeHeard()` tells `HUDBranch` that there is something to write.

## Recipes

- **A new thing to want:** an entry in `things` of `craving` in `assets/needs/Needs.arpg`, with the item and the words
  it is called by, written so that they fit after "I want".
- **A new possession households may ask for:** give it `called` in `assets/possessions/`. Without it nobody asks.
- **A new landmark:** an entry in `assets/landmarks/` with the constructs it stands for and the words people ask by.
  A word that is also said for other reasons ("keep", "well") does not belong in `asked`.
- **A new source:** a `NeedSource`, its `DialogueMatter`, its case in `NpcNeedBranch.draw()`, replies for it, and the
  value in the schemas `Needs`, `Replies`, `Topics`, `Phrases`, `Words` and `QuickReplies`.

## Traps

- **The notebook is written from `DialogueExchangeInstance.getWritten()`,** never `getSaid()`: an action is carried out
  while the language model still words the answer, when nothing is said yet.
- **A record keeps both the asker's name and its title.** Whoever shows it asks the player's
  `DispositionHandle.knowsName` first; showing `getAsker` straight away would give a name nobody told.
- **The record drawn by `findNeed()` is new each time.** Only `note()` puts one in the notebook.
- **`findNeed()` runs when a talk begins or goes on, never per frame.** It allocates and may work out the lineage of
  another home.
- **An open record of the same household answers for all of it.** `findWritten()` matches the asker, its home, or the
  home the word is for.
- **A due day may be `QUEST_DAY_NEVER`** and is then left out of the save.
