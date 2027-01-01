# EncounterPipeline

Code guide to `application.bootstrap.encounterpipeline` and `application.bootstrap.reputepipeline`: situations between
people and the player, and who the player is taken for. The design is in `Encounter.md`. `.claude/CLAUDE.md` still
applies in full.

---

## Where everything lives

| Folder | Holds |
|---|---|
| `encountermanager/` | `EncounterManager` (the one way in), loader and builder (`assets/encounters/`, one situation to a file, schema `Encounters`), `EncounterLinkBranch` (names looked up once all is loaded), `EncounterDrawBranch` (who is minded to what, and what is found), `EncounterMeetingBranch` (those going on), `EncounterMemoryBranch` (what was answered before) |
| `encounter/` | `EncounterData`, `EncounterHandle`, `EncounterMeetingInstance`, `EncounterWhoStruct`, `EncounterAnswerStruct`, `EncounterFactStruct`, `EncounterEffectStruct`, `EncounterTurnStruct`, `EncounterRecordStruct` (saved) |
| `factmanager/` | `FactManager` and the `*FactBranch` families: what a situation may ask about |
| `effectmanager/` | `EffectManager` and the `*EffectBranch` families: what it may bring about |
| `reputepipeline/guisemanager/`, `guise/` | Guises: what clothes pass for whom (`assets/guises/`, schema `Guises`) |
| `reputepipeline/reputemanager/`, `repute/` | `ReputeManager` and its branches: renown, looks, faces, bounties; `ReputeFactBranch` and `ReputeEffectBranch`, lent to the encounters |

Elsewhere: `NpcEncounterBranch` (walks a being up and has it speak), `NpcOutlawBranch` (which lawless people are wanted,
and the values `<guise>`, `<bounty>`, `<due>`), `DialogueStandingBranch` (hears whether a line is one of the answers
standing open), `WorldItemPlacementSystem` (turns a poster to whoever is wanted there), `LawNewsBranch` (a wrong done
covered is known by the outfit), `EncounterArpgBranch` (saves).

## Who owns each operation

- **Does anything come up:** `NpcEncounterBranch.seek`, every 1.5 seconds, for a player nobody is talking to or after.
  `EncounterDrawBranch.isMinded` is the cheap test (a draw by the being, the situation and the stretch of days); facts
  are only asked of those who pass it.
- **How a situation goes:** `EncounterMeetingBranch`: `meet`, `speak`, then `openTalk`, `brief` (the answers that stand),
  `settle` (the one given), `part` or `closeTalk` (ignored).
- **Is the player known:** `ReputeManager.isStranger`, drawn by the two of them, what hides the face, and the day.
- **Is a guise believed:** `ReputeManager.isBelieved`: never by whoever knows the face or has heard of the lie.
- **Fame:** `ReputeRenownBranch`: the renown of deeds (`renown` in `assets/deeds/`) by place, carrying further the more
  there is, half forgotten in half a year.
- **Bounty:** the posted fine when it is `BOUNTY_FINE_MIN` or more. An outlaw's is drawn by its level.

## Recipes

- **A new situation:** a new file under `assets/encounters/<folder>/`. No code. Names of facts and effects are the
  `FACT_` and `EFFECT_` constants of `EncounterSetting` and `ReputeSetting`; the schema lists them for the editor.
- **A new fact or effect:** a method and one `declare` line in the branch it belongs to, its name in the pipeline's
  Setting, and its name in the schema `Encounters`. A pipeline of its own facts makes its own `FactBranch` or
  `EffectBranch`; nothing else changes.
- **A new guise:** a file under `assets/guises/`: what is worn, for whom it passes, who has a right to it, the crime.

## Traps

- A `FactBranch` or `EffectBranch` fetches what it needs first and calls `super.get()` last: that is what declares.
- `charged` and `bounty` go together: who has heard of the bounty has heard of the crime. A situation about a bounty
  never asks for `!charged`.
- "No" facts: `days_since` and `mourned_days` are -1 for never, so `max: -1` means never and `min: 0` means ever.
- A line the player may pick must be heard as the answer it belongs to: two answers share a wording only when their
  facts shut each other out. Use `<own>` for the player's own name; `<player>` is what the being calls it.
- The wording turns "..." into a full stop. Write whole sentences.
- Lines that could be read as grave ("I am quite alive") are taken for a cry for help and answered as one, first.
- A new texture needs the bake tool before the game starts (`ARPG.md`).
- A guard coming for the player keeps every other situation away until it is settled.
