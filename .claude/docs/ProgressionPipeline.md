# Progression Pipeline — Instructions for Claude

The progression and statistics system. The design and every formula are in `.claude/docs/Progression.md`. This file
says where things live, which method owns each operation, and the traps. `.claude/CLAUDE.md` still applies in full.

---

## Layout

- **`ProgressionPipeline`** creates the nine registries, then `ProgressionManager`. It is registered in
  `ApplicationBootstrapAssembly` before `ItemPipeline`, because items, loot, NPCs and combat all read it.
- **Registries.** Each is a standard Manager/Loader/Builder plus Handle/Data, with `name2ID` and a palette, loaded in
  `awake()` with `requestAll()`.
  - `attribute`, `gender` and `damagetype`;
  - `stat` (+ `StatFormat`);
  - `tier` (`rollTier`, `getLowestTierID`);
  - `trade`, `skill` and `deed`;
  - `profession` (+ `RequirementKind`, `RequirementStruct`, `RequirementGroupStruct`).
- **Cached engine IDs.** Managers cache the IDs of the names the engine itself uses:
  - `StatManager`: `health`, `damage`, `armor`, …;
  - `DeedManager`: every deed code performs (the `DEED_*` names); a talk's come from its intents' `deed` instead;
  - `DamageTypeManager`: `blunt`, `fall`, `drowning`, `asphyxiation`, `cold`, `heat`, `pressure`, `poison`.

  The names live in `ProgressionSetting` (`STAT_*`, `DEED_*`, `DAMAGE_TYPE_*`). Use the cached getter, never a
  per-call name lookup.
- **`util/`** holds the shared pieces:
  - `ValueMapStruct` (an ID→float map parsed from an ARPG object of names);
  - `ProgressionArpgUtility` (`parseValueMap`, `parseNames`);
  - `ProficiencyStruct` and `ProficiencyUtility` (learn, decay, step: the one rule set for trades, skills and
    morality);
  - `PowerUtility` (`toFactor` for level gaps, `formatAbsolute` for display);
  - `IdentityUtility` (stable 64-bit identities from a name, a line of people, a place or a thing).
- **`progressionmanager/`** holds `ProgressionManager`, the only public entry point, and its package-private
  branches:

| Branch | Owns |
|---|---|
| `StatBranch` | The one stat total: gear, attributes, trades, profession, held skills; cache and preview |
| `ExperienceBranch` | Level curve, window, wield level, experience award, kill experience |
| `AttributeBranch` | Staging, creation staging, clear, confirm |
| `ProficiencyBranch` | Practice, learning, decay settlement, effective skill, step deeds |
| `ConductBranch` | Deeds, morality, affinity, opinion (with what one class thinks of another), kill morality |
| `CareerBranch` | Choose, switch, grant, unlock checks, requirement values, NPC attribute weights |
| `DiscoveryBranch` | Discoveries by path, counts under each path, site names, discovery wording |
| `VitalityBranch` | Wounds, bleeding, regeneration, healing by a share, restore |
| `NourishmentBranch` | What was eaten and drunk: one of a kind at a time, the health it gives back, the stats it lends |
| `GearBranch` | Forging (level, tier, bonuses, the look of an item built from a pattern), item stats, condition, wield check, wear |

**Classes:** `SocialClassManager.resolveSocialClassID(entity)` is the one place that says which class a being is of;
`getRegard` is what its class thinks of another's. A `Professions` entry without a `class` fails to load.

Per-being state lives in `entitypipeline/progression/`:

| Handle | State |
|---|---|
| `ProgressionHandle` | Level, level progress, unspent and staged points, attributes, revision |
| `ProficiencyHandle` | Trades and skills as `ProficiencyStruct`s, revision |
| `ConductHandle` | Identity, morality, affinity list, deed counts |
| `CareerHandle` | Unlocked and granted professions, the honors it was given (`RankPipeline.md`), the active profession, revision |
| `DispositionHandle` | Name, traits, moods and relations; only `DialogueManager` changes it (`.claude/docs/DialoguePipeline.md`) |
| `DiscoveryHandle` | Every name found in order, how many lie at or under every path, revision |
| `NourishmentHandle` | The servings at work and how long ago each was had, revision |

`StatisticsHandle` holds the cached stat totals and the revisions they were built at, plus health, bleed, the
regeneration delay and the defeated flag.

---

## Single call sites

Every caller outside the pipeline goes through `ProgressionManager`. Never reach into a branch, and never write a
handle's fields from outside.

| Operation | Method |
|---|---|
| A being enters or leaves the world | `addBeing` / `removeBeing` (called by `EntityManager`) |
| A being starts over | `resetBeing(entity, identity)` |
| Give the player their save identity | `identify` (called by `SaveManager`) |
| Make an NPC at a level and profession | `raiseBeing` (called by `NpcManager.raise`) |
| Read a stat | `EntityInstance.getStat(statID)` → `resolveStats` |
| Experience | kills only, through `recordKill` (from `DamageBranch`) |
| Spend points | `stageAttribute` / `stageCreationAttribute` → `confirmAttributes` / `clearStagedAttributes` |
| Use an item's skill | `practiceHeldSkill` (or `practiceSkill` for a named one) |
| Take on what a save kept | `restoreLevel`, `restoreAttribute`, `restoreTrade`, `restoreSkill`, `restoreMorality`, `restoreDeed`, `restoreProfession` (from `ProgressionArpgBranch`) |
| Profession | `chooseProfession` (creation), `switchProfession`, `grantProfession` (only from `RankManager.raise`) |
| Something found | `discover(entity, path)`; a lot walked into `discoverSite`; a save restored `clearDiscoveries` |
| Damage to health | `wound(entity, share, bleeding)`, only from `DamageBranch`; full heal `restore` |
| Something eaten or drunk | `consume(entity, item)`, only from `ServingBranch`; a save restored `restoreServing` |
| New gear | `forgeGear` (loot draws, NPC dress); stack splits copy gear through `ItemInstance.copyGear` |
| Gear wear | `wearGear` (weapons, tools), `wearArmor` (wounds) |
| Game time | `getTime()`, the world clock in game seconds |

The UI writes progression only through `ProgressionDisplayBranch` (`menupipeline/menueventsmanager/menus/`). It formats
stats, experience, professions, steps and tier colors, and its `getDisplayRevision` tells a view when to redraw.

---

## Rules that are easy to break

- **Lifecycle.**
  - `get(X.class)` is legal only inside `get()`, for handles and instances too.
  - Progression handles look up their managers in `get()` and allocate their arrays in `awake()`, sized from
    registry counts.
  - Never size anything from a registry in `create()`: the registries have not loaded yet.
- **Relative power.**
  - Scaled stats and item stats are relative to their owner's level.
  - Only a level difference goes through `PowerUtility.toFactor`.
  - Never store or compare absolute values. `formatAbsolute` is for display only.
- **Revisions only count up.**
  - Bump the owning handle's revision whenever anything feeding stats changes. This covers:
    - `InventoryHandle.markChanged` for gear;
    - `ProgressionHandle` for level and attributes;
    - `ProficiencyHandle` for whole steps only, never every fractional gain;
    - `CareerHandle` for profession changes;
    - `NourishmentHandle` when a serving starts or stops lending.
  - A missed bump leaves stale stats; a bump per frame defeats the cache.
- **Steps, not values, invalidate.** Trade and skill bonuses apply per whole step, so practice that does not cross a
  step must not bump the revision.
- **Decay is closed form.** `ProficiencyBranch.settle` catches a being up for any elapsed game time in one step. It
  is spread across frames (`PROFICIENCY_SETTLE_BEINGS_PER_FRAME`). Never loop decay per tick.
- **No IDs in saves or seeds.**
  - Handles keep names or IDs that resolve back to names.
  - Identities come from `IdentityUtility`, never a registry ID.
  - Loot and gear seeds are salted with `ProgressionSetting` salts and name seeds.
- **Gear identity.** Two gear stacks merge only when `ItemInstance.isSameGear` holds. Anything that splits or copies
  a stack calls `copyGear`.
- **Health is a share** from 0 to 1, not points. Max health can change without moving it.
- **Damage types.** Only `DamageBranch` decides mitigation and bleeding, from the `DamageTypeHandle`. A new damage
  source passes a damage type ID to `CombatManager.damage(...)`.
- **The squint is not health.** The vitality overlay (`progressionmanager/VitalitySystem`, pass `Vitality`,
  `LAYER_VITALITY`) is separate from post-processing and from the sun squint. Never couple them.
- **Cold and heat screens** (`progressionmanager/ThermalSystem`, pass `Thermal`, `LAYER_THERMAL`, below vitality) read
  `StatisticsHandle.getThermalStress()`, which only `ExposureBranch` changes. Clothes count through the stats `warmth`
  and `cooling` (degrees), given by items as any stat is (`Snow.md`).
- **Sealing is worn away.** `sealing` is multiplied by tier and condition as every stat of gear is, so the parts of a
  suit add up to more than 1 when new and leak once worn.
- **Zero steady-state garbage.** Totals, previews and gear reads use scratch arrays on their owner. No boxing, no
  lambdas in the per-frame paths (`update`, `settle`, regeneration).

---

## Recipes

- **New stat.** Add an entry to `Stats.arpg`. If the engine reads it, also:
  1. add a `STAT_<NAME>` name to `ProgressionSetting`;
  2. cache its ID in `StatManager`;
  3. read it through `entity.getStat(statManager.get<Name>StatID())` at the one place it applies.
- **New deed fired by code.** Add the entry to `Deeds.arpg`, a `DEED_<NAME>` to `ProgressionSetting` and a cached ID in
  `DeedManager`. Call `ProgressionManager.perform(entity, deedID, magnitude)` from the single method that owns the
  act, as `ShopDealBranch` does.
- **New requirement kind.** Do all four:
  1. add it to `RequirementKind`;
  2. parse it in `ProgressionArpgUtility.parseRequirement` (an ID target through a resolver, a free path as
     `targetName`);
  3. answer and word it in `CareerBranch.resolveRequirementValue` and `describeRequirement`;
  4. add it to the `Professions` and `Recipes` schemas' enum values.
- **New way to discover something.** Call `progressionManager.discover(entity, path)` from the single method that owns
  the act (a room entered, a talk with an architect, a map read). A path names what was found from general to particular
  (`construct/Tower`, `layout/Castle/Hall`, `layout/Castle/plans`), and each new one counts toward every path above it,
  so a `discovered` requirement (`name` a path, `count` how many under it, default 1) asks for one thing or for several
  of a place. The player's walk-in check is `PlayerDiscoverySystem` (`entitypipeline/playermanager`), which asks
  `SettlementManager.findVisit` for the lot the player stands in and records it through `discoverSite`: the construct,
  and the construct within the layout that laid it. Lone constructs scattered by frequency stand in no layout and are
  not found by walking in yet. Discoveries are saved by name with the player.
- **New progression registry.** Mirror `trade/` and `trademanager/` exactly. Create it in `ProgressionPipeline`
  ahead of anything that reads it, and give it a schema under `assets/schemas/` with the next free order.
- **New damage source.** Call `CombatManager.damage(source, target, amount, damageTypeID, direction)` with the type
  cached by `DamageTypeManager`, and add a cached getter there for any new type. Hurts the world deals as a share of
  health (falls, drowning, smothering) live in `physicspipeline/movementmanager/HazardBranch`, which passes
  `share × health` as the amount with no source, so the share lands unchanged.
- **New per-being state.** Add it to the matching handle in `entitypipeline/progression/`, give the handle a name
  based accessor for saving, reset it in that handle's `reset`, and keep it in `ProgressionArpgBranch`.

---

## Settings

`ProgressionSetting` beside `ProgressionPipeline` (in `ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`). The loader and
builder keys come first, one label per class in the order the registries are created (`<Class> Loader`, then
`<Class> Builder`, keys named `<CLASS>_KEY_<NAME>`), then `Progression Arpg Utility`, then the tuning labels:

- **Stats.** The stats the engine reads by name, and the defaults of every optional stat field.
- **Levels & Experience.** An even-level kill is worth experience per level it was made at, a level takes one more such
  kill than the level before, and the window above a level widens with it.
- **Attributes.** Every attribute starts here, creation gives a pool capped per attribute, and each level one more.
- **Power.** The growth every level is worth (with its log10 and natural log worked out once), the widest level gap it
  is raised over, and how absolute values read.
- **Proficiency.** The range and rates trades and skills default to, how learning slows and relearning speeds
  (`PROFICIENCY_EFFORT_SQUARE_DIVISOR` is the halving in the effort integral `m + m² / 2s`), and how neglect wears
  them down over game days.
- **Skills.** The skill bare hands train, the share of fed trades a skill carries, and the practice each use gives.
- **Conduct.** Morality and affinity ranges, how a kill weighs the victim's morality, how a wound sours regard, the
  deeds the engine performs by name, and the salts identities are hashed apart by.
- **Gear Tiers.** Tiers multiply nothing until gear is forged, and luck tilts every draw toward the rarer ranks.
- **Gear.** Condition from new to old, the share of its stats old gear keeps, how far each use wears it, and how rolled
  bonuses are drawn.
- **Vitality.** Health is a share from none to full; a wound holds regeneration off and freshens bleeding, which fades
  with time and with health regained.

The requirement wording (`REQUIREMENT_*`) and discovery paths are `CraftingSetting`'s; `CareerBranch` names them there.

## Structs kept

`ValueMapStruct`, `RequirementStruct` and `RequirementGroupStruct` are immutable parse records owned by the Data that
holds them; `ProficiencyStruct` is a packed per-being record inside `ProficiencyHandle`'s arrays. None is handed out
as a thing of its own, so none moves into the Data, Handle, Instance chain. `RequirementKind` and `StatFormat` are
code paths (what a requirement reads, how a stat prints), not kinds of content, so they stay enums.
