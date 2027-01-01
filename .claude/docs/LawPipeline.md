# LawPipeline

Code guide to `application.bootstrap.lawpipeline`: the kinds of wrong there are, what is known of whom and where, and
what making it good costs. The design is `Law.md`. `.claude/CLAUDE.md` still applies in full.

---

## Where everything lives

| Folder | Holds |
|---|---|
| `crimemanager/` | `CrimeManager` (palette, the three crimes the engine charges), `CrimeLoader`, `CrimeBuilder` |
| `lawmanager/` | `LawManager` (every outside call), `LawWatchBranch` (what players carry out of places), `LawNewsBranch` (charging, and who has heard), `LawFineBranch` (fines, belief, banishment) |
| `crime/` | `CrimeData`, `CrimeHandle`, `CrimeRecordStruct` (one saved wrong), `CrimeVisitStruct` (a player's stay in a place) |

Elsewhere: `NpcWardenBranch` (`entitypipeline/npcmanager/`) is the law in people's hands: it walks up, warns, waits,
drives out, and writes the matter into a talk; `NpcWitnessBranch` is who saw a killing and tells, `NpcInquestBranch`
who finds a body and looks into it (`NpcWitnessStruct`, `NpcInquestStruct`); `NpcPerceptionBranch.notices()` says who
notices whom; `ItemInstance` holds the owner and whether the thing is stolen; the wrongs are in the world's memory
(`WorldMemoryInstance.getCrimes()`, `SavePipeline.md`).

## Who owns each operation

- **Whose a thing is:** a household's own furniture and what the world generated in a home become the home's as they
  are taken up (`NpcManager.claimItem`, called by `WorldItemPlacementSystem.resolveItemInstance`), a chest's contents
  with it. A good is its shop's from the shelf on.
- **Whose place it is:** `NpcManager.findHome(entity)`, the identity of the peopled home around it, or
  `ShopManager.isAtPeddler` for a pack.
- **When it is stolen:** `LawWatchBranch.carryOut()` alone, every `LAW_WATCH_SECONDS`. Each thing is one `theft` deed;
  the wrong is charged once, with the worth of everything taken in that visit.
- **Charging:** `LawManager.charge()` alone. The same wrong against the same owner is one record that grows.
  `certain` performs `law_broken` and has witnesses think the less of the offender (`NpcManager.witness`).
- **The local scale:** `LawFineBranch` multiplies every fine by `GovernmentHandle.resolveFineScale` of whoever governs where
  it is asked; `LoreWrittenBranch.tellCrime` says the same figure through `LoreHearerStruct`.
- **Reporting a killing:** `LawManager.report()` with where it was done and the day it is known, called by the witness
  and inquest branches alone. A day ahead is a frightened witness who will break; `silence()` takes such a one back when
  the last who would have told is dead.
- **A killing with nobody to blame:** `LawManager.miss()` keeps it as a record whose offender is
  `ProgressionSetting.IDENTITY_NONE`; `isUnsolved()` asks for one near an observer and `solve()` removes it once
  somebody is charged.
- **What a witness is minded to do:** its errand (`NpcTableStruct.setErrand`, `NpcMind.REPORT` or `INSPECT`), which
  comes before any foe and any hour of its day. Each branch ends only its own errand; a witness who was looking into a
  body goes back to it.
- **What saving does to a witness:** `NpcWitnessBranch.keep()` hands the saves what is not told yet as told
  (`WorldMemoryInstance.getUntoldCrimes()`), and `addCrime()` joins what several saw into one wrong as it is read.
  `part()` has everybody tell before a player turns into another character.
- **Who has heard:** `LawNewsBranch.hear(offender, observer)`. Every question on `LawManager` goes through it.
- **What the talk may answer with:** `NpcWardenBranch.brief()` adds `CHARGED`, `DOUBTED`, `BELIEVED`, `PENNILESS`,
  `BANISHED` or `WANTED` and the words of `<charge>` and `<fine>`. Replies carry the actions `atone`, `dismiss` and
  `defy`, settled by `NpcWardenBranch.settle()`.
- **Hushing a witness:** `NpcWitnessBranch.brief()` adds `WITNESS`, and `BRIBABLE` or `COWED` when it would yield,
  with the price as `<hush>`; the replies carry `bribe` and `hush`, settled by its `settle()`.
- **Blows and falls:** `NpcManager` tells the warden branch of both; a blow at a foe or a lawless being is no wrong.

## Recipes

- **A new kind of wrong:** an entry in `assets/crimes/`, a `CRIME_<NAME>` in `LawSetting` with its ID in
  `CrimeManager`, and one `LawManager.charge()` where it happens.
- **People outside the law:** `"lawless": true` in the NPC's file. They neither charge, witness nor are wronged.
- **A shop that asks no questions:** `"discreet": true` in the shop's file.
- **An activity its people sleep through:** `"asleep": true` in the activity's file.

## Traps

- A wrong done with the face hidden is known by the outfit that hid it (`CrimeRecordStruct.isCovered`), one done openly
  by the face: `hear` asks `ReputeManager.isPlaced`. Bounties and disguises are in `EncounterPipeline.md`.
- **`hear()` returns the branch's scratch list.** Use it before the next question.
- **A record's day may lie ahead:** a thing only missed is dated to the day it will be.
- **Deeds perform once per thing taken, crimes once per visit.** Do not tie the two.
- **The alarm of a blow comes before the regard it costs** (`DamageBranch`). The other way round, one killed at a single
  blow already hates whoever did it, and killing a foe is no wrong.
- **A fall is settled a tick after the blow,** in the resident's own turn; whoever stood by may have turned away, which
  is why a cry is looked round at (`NPC_WITNESS_CRY_BLOCKS`).
- **A charge is about identities.** The player's, the owner's and the home's; never hold a resident's slot across it.
