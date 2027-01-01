# Naming Pipeline (code guide)

Makes names from word lists and a seed, for anything in the game that wants one. What places and provinces are and how
their names were designed is in `Place.md`. `.claude/CLAUDE.md` still applies in full.

---

## What it is

`NamingPipeline` creates `NamingManager`, before the world pipeline (biomes name their namings as they are built). It
knows nothing of places, towns, people or kingdoms: it is handed what kind of thing to name, in which tongue, and a
seed.

## Where everything lives

| Folder | Holds |
|---|---|
| `naming/` | `NamingData`, `NamingHandle` (one file's rules by word ID), `NamingFormStruct` (one way to write a word: text and words in turn) |
| `namingmanager/` | `NamingManager` (palette, validation, `drawName`), `NamingLoader`, `NamingBuilder`, `NamingDrawAsyncContainer` (the name being written, one per thread) |
| `assets/namings/` | `tongues/` (8), `places/<kind>/` (113), `provinces/Land` and `provinces/Isles`, `waters/Ocean` and `waters/Legend`, `settlements/` (4), `kingdoms/Kingdom` |

## The files

A naming is a set of `rules`: each word, and the forms it may be written as, one drawn evenly. Text in angle brackets is
another word: `"<root><end>"`, `"The <form> of <lore>"`. List a form twice to make it twice as likely.

- **A kind of place** has the rule `name`, where every name starts, and the words only it uses (`form`, `end`).
- **A tongue** has no `name` rule. It explains the words every kind may use: `stem`, `root`, `person`, `epithet`,
  `lore`, `creature`, `realm`, `waters`, `town` (with `townend`) and `haven` (a town by the water, with `havenend`).
- **A word is looked up in the file that uses it first, then in the tongue.** So `<form>` is the kind's own and
  `<root>` the land's.

## Who owns each operation

- **Drawing a name:** only `NamingManager.drawName(namingID, tongueID, seed)`, on any thread, with no state kept. The
  same three give the same name. Resolve the two IDs once (`getNamingIDFromNamingName`); keep the string, since drawing
  makes one.
- **A seed for it:** the caller's, mixed from the world's seed and what the thing is (`RandomUtility.mix64`). Never an
  ID that differs between runs.
- **Checking:** every kind is checked against every tongue once all are loaded: each word must be explained and none by
  itself. `requireNaming(owner, name, tongue)` is for a builder whose file names one.

## Adding

- **A kind of thing:** one file under a folder of its own, drafted as text and sealed with the ARPG tool (`ARPG.md`).
  Read a few hundred drawn names before keeping it: joins such as "Stonestone" and unlucky words come from the roots.
- **A tongue:** one file with the same words the others have.
- **A kind of settlement:** one file under `settlements/`, named by the `naming` of its layouts. Layouts that grow into
  one another share one file, so a village that becomes a town keeps its name.
- **Ships:** a kind file, a tongue and a seed. No code here changes.

## Traps

- Every file loads at start (130 small ones), because each is checked against each.
- Adding, removing or moving a form renames everything drawn from that word.
