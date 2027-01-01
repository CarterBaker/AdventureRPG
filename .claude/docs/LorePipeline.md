# LorePipeline

Code guide to `application.bootstrap.lorepipeline`: what people can tell of the world when somebody asks. What a reply
does with it is in `Dialogue.md` §10. `.claude/CLAUDE.md` still applies in full.

---

## What it is

The language model knows nothing about this game, and must not be left to guess. So when a player asks about anything
the game holds, the game looks it up in its own data and hands the model the facts, and the model only puts them into
words. An item, recipe, shop, profession, crime or planet added to the data is known of at once, with no training and
nothing written about it. What no data says (how haggling works, what a banishment means) is written in `assets/lores/`.

## Where everything lives

| Folder | Holds |
|---|---|
| `aspectmanager/`, `aspect/` | `AspectManager`: what can be asked of a thing (`assets/aspects/`) and which of them a line asks, its loader and builder; `AspectData`, `AspectHandle` |
| `loremanager/` | `LoreManager` (the written lore and `brief()`), its loader and builder; `LoreIndexBranch` (which thing a line speaks of); `LoreSourceBranch` and its five sources: `LoreWrittenBranch`, `LoreItemBranch`, `LoreProfessionBranch`, `LoreWorldBranch`, `LoreHistoryBranch` (`HistoryPipeline.md`) |
| `lore/` | `LoreData`, `LoreHandle`; `LorePhraseStruct` (a line as word numbers), `LoreHearerStruct` (who is asked), `LoreTellingStruct` (the facts gathered for one turn), `LoreSureness` (how surely they are known) |
| `util/` | `LoreWordUtility`: names in small letters, articles, plurals, lists |

## A turn

1. `NpcManager.brief()` calls `LoreManager.brief()` last of all, before every turn. The console trainer calls it too.
2. `LoreIndexBranch.find()` takes the longest run of the line's words that names something, in the plural as in the
   singular. A line that names nothing but says "it", "that" or "one", or is two words at most, means the thing named
   before (`DialogueExchangeInstance.getSubject()`).
3. `AspectManager.findAsked()` says what is asked of it, from the rest of the line.
4. The source tells what the being asked (`LoreHearerStruct`: who it is, its profession, how well it likes the one
   asking, who governs there) knows, fact by fact. The first fact under the aspect asked is the answer; with none asked,
   the first of all.
5. The talk's matters gain `KNOWS`, `PARTLY` (the thing is known, but not what was asked of it) or `UNTAUGHT`, and the
   values `<known>` (every fact) and `<lore>` (the answer). The replies `tell_lore`, `tell_partly` and `tell_unlearned`
   say them, in the voice `known`. A source that says how surely its facts are known gives `HALF_KNOWN` or `HEARSAY` in
   the place of `KNOWS`, and one that keeps a fact back gives `GUARDED` and no value: `tell_half`, `tell_hearsay` and
   `tell_guarded` say those, and their own words hold the doubt, so the fact itself stays a plain sentence.

## Who knows what

- **How a thing is made** is known to a profession that learns the recipe's trade or starts with it. Anybody else
  names the trade and who would know ("Making it is smithing work, and a blacksmith would know how").
- **Other worlds** are known to those the written lore `space` names under `professions`.
- **Books people can read** are items, so they are known as any item is; what stands in them is not (`BookPipeline.md`).
- **Written lore** is known to its `professions`, or to everybody when it names none.
- **A child** knows nothing of any of it.
- **What happened in the past** is known by intellect, and seldom (`HistoryPipeline.md`).
- What a thing is, what it is worth, who sells it and what a profession or a crime comes to is common knowledge.

## Recipes

- **Something new people should know:** an entry in `assets/lores/Lores.arpg`, made in the Lore tab: the words it is
  `raised_by`, and `facts`, each a plain sentence under one `aspect`. Write a fact as somebody would say it, whole in
  itself, with numbers in figures. The first fact under an aspect is the one given as the answer. Keep it to four or
  so: all of them are read by the model each time.
- **A new way of asking:** a phrase under the aspect in `assets/aspects/Aspects.arpg`. Aspects are listed by which one
  wins when a line raises several, so "how do I make" is `make` and not `how`, and "why did they make" is `why`.
- **A new part of the game to know of:** a `LoreSourceBranch` with its place in `LoreSetting.LORE_SOURCE_*`, created in
  `LoreManager`.
- **The written lore is edited while the game runs** by the Lore tab: `retireLores()`, `rebuildLore()` for each entry,
  then `gatherSubjects()`, which empties the index and has every source name its things again. Each source must
  therefore name everything it holds in `gather()`, and nothing anywhere else.

## Traps

- **An entry being edited may be missing:** ask `hasLore()` or `isLoreKnownBy()`. The entry `space` is required by the
  schema, because other worlds are known to those it names.
- **The first to claim a phrase keeps it:** written lore, then items, professions, worlds and histories. A plain word in
  `raised_by` takes the item or profession of that name away ("blacksmith" under smithing would).
- **An item's name less its first word names it too** ("a sword" is the iron sword) where the item is worth anything and
  nothing else goes by that.
- **Facts are worked out when asked,** by walking the shops and recipes once. That is once in a turn of talk, never per
  frame.
- **The wording of the facts was trained on.** `lore/facts.py` in the training kit words them letter for letter as
  this code does; change one and change the other, or answers fall back to the fact as it stands more often.
