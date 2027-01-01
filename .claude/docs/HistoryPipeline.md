# HistoryPipeline

Code guide to `application.bootstrap.historypipeline`: what happened before today, and who still knows of it. The
design is `History.md`, and how a fact reaches a talk is `LorePipeline.md`. `.claude/CLAUDE.md` still applies in full.

---

## Where everything lives

| Folder | Holds |
|---|---|
| `historymanager/` | `HistoryManager` (the palette and `tell()`), its loader and builder; `HistoryMindBranch` (how surely a being knows a fact) |
| `history/` | `HistoryData`, `HistoryHandle`; `HistoryFactStruct` (one fact: its aspects, depth, trust and lines) |
| `assets/histories/` | What happened, by the schema `Histories` |

The pipeline is created after the lore, universe and calendar pipelines. `LoreHistoryBranch` in the lore pipeline names
every history to the index and calls `HistoryManager.tell()`.

## How surely somebody knows a fact

`HistoryMindBranch.resolveSureness()` compares two numbers:

- **Depth:** the history's obscurity, drawn by the universe's world seed between `obscurity_min` and `obscurity_max`,
  plus the fact's own `depth`, plus `HISTORY_FADE_PER_YEAR` for each year since.
- **Reach:** the being's intellect, plus a stray of its own for each fact. Intellect is the middle of three draws by
  its identity and the personality seed, so most are middling, plus half the share its profession gives to
  `understanding`.

Reach at the depth is `SURE`; short of it by no more than that sureness's place in `HISTORY_SHORTFALLS` is `HALF`, then
`HEARSAY`, and anything less is `NONE`. All of it is a formula: nothing is stored, and a being answers the same every
time.

`HistoryManager.resolveShare()` says what share of a profession reaches a fact at least that surely. It is worked out
from the same formula (`HistoryMindBranch.resolveShare`), not counted, and agrees with counting people.

## Edited while the game runs

The Lore tab (`EditorToolsPipeline.md`) changes what is written. `retireHistories()` empties the palette and
`rebuildHistory()` builds one entry again from its tree; an ID stays with its name. An entry that cannot be built is
missing until it can, so whatever walks the palette asks `hasHistory()` first. 5,000 entries of four facts are built
again in 11 to 21 ms.

## A telling

1. `HistoryManager.tell()` picks the answer: a fact under the aspect asked before any other, then the one known most
   surely, then the deepest, which is the last in the file.
2. A fact the being is `SURE` of, asked by somebody it likes less than the fact's `trust`, is kept back. The talk gains
   `GUARDED` and no fact.
3. Otherwise the answer is told, then every other fact known just as surely.
4. The talk gains `KNOWS`, `HALF_KNOWN` or `HEARSAY` (`LoreSureness`), or `UNTAUGHT` when nothing is known. The replies
   `tell_lore`, `tell_half`, `tell_hearsay` and `tell_guarded` say so.

## Recipes

- **Something that happened** is an entry in `assets/histories/` (any file there, made in the Lore tab), only ever from
  the owner's words. `age` is its place in the calendar's `ages` and `year` the year within that age
  (`CalendarPipeline.md`): age 1, year 0 is the Great Collapse. List the facts from the plainest to the deepest. Write
  each line as a plain sentence, whole in itself: the reply around it says how sure the speaker is. `<ago>` is the years
  since, in round hundreds.
- **One event to an entry (owner's rule),** and no fact in two of them. Several facts in an entry are the one event
  known more and more deeply. What is so today is not an event: it goes in `assets/lores/` ("there are still dragons").
- **Battles and who controls what** will be a source of their own beside `LoreHistoryBranch`, telling what the faction
  and territory systems really hold, and weighed by the same mind.
- **After changing a depth, an obscurity or a constant of the mind,** read the new figures in the Lore tab and write
  them in `History.md`.

## Traps

- **What has not happened yet is told by nobody.** An entry dated after today (`HistoryManager.isPast`) is silent until
  the clock reaches it, and the Lore tab says so.
- **An entry's name is part of its draw:** renaming one draws its obscurity again, and its figures move within
  `obscurity_min` and `obscurity_max`.
- **The written lore claims its words first.** Nothing in `assets/lores/` may be `raised_by` a word of a history.
- **A plain word in `raised_by` is heard everywhere:** "history" alone would answer "what is the history of this town"
  with the end of the world.
- **A talk is briefed once a turn,** so the mind is worked out as it is asked and nothing is cached.
