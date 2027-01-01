# RankPipeline

Code guide to `application.bootstrap.rankpipeline`: the ranks a player can be raised to, and the shops and land players
own. The design is `Rank.md`. `.claude/CLAUDE.md` still applies in full.

---

## Where everything lives

| Folder | Holds |
|---|---|
| `rankmanager/` | `RankManager` (palette, who was raised to what, what is wanting, raising), `RankLoader`, `RankBuilder` |
| `rank/` | `RankData`, `RankHandle`, `RankTestStruct` (a requirement and what is said while it is not met) |
| `holdingmanager/` | `HoldingManager`: buying, takings, what a talk may say of either |
| `holding/` | `HoldingRecordStruct` (one saved holding, a shop or land), `LandVerdict` (whether ground may be claimed, and the words for it) |

Elsewhere, in `entitypipeline/npcmanager/`: `NpcSeatBranch` says who rules where; `NpcRankBranch` puts ranks and rulers
into a talk and raises; `NpcHoldingBranch` puts a shop's sale and what is due into a talk, judges ground and claims it.
Holdings are in the world's memory (`SaveManager.getHoldings`), honors and grants in `CareerHandle` with the character.

## Who owns each operation

- **Raising:** `RankManager.raise()` alone: it keeps the honor, grants the profession and performs the deed. An honor is
  a hash of the rank's name, and of the giver for a rank with `each`, so a title is given once by each ruler.
- **What is wanting:** `RankManager.findWanting()`: the tests in the order of the file, then the giver's regard.
- **Which rank a talk is about:** the one the speaker named by a word in its `asked`, else the first the giver has that
  the speaker is ready for, else the first it has not given (`NpcRankBranch.findRank`).
- **Who rules:** `NpcSeatBranch.find(entity)`. A construct is a seat when a spawn certain to be there (not of a part,
  chance 1) is an NPC with `rules`, and a place answers to the seat of its province and to the crown of whichever
  kingdom holds it (`KingdomPipeline.md`). The ruler is traced as its spawn would be (`NpcLifeBranch.trace`), so the name is
  the one of whoever stands there. The answer is kept for the chunk and the day, and dropped when anybody falls.
- **A killed king:** `NpcRankBranch.hearFall()` performs the NPC's `slain_unseen` deed when a player killed it and
  `NpcPerceptionBranch.findNoticing` finds nobody.
- **Claiming ground:** `PlacementManager.usePaper()` → `NpcManager.claimLand()`. `NpcManager.surveyLand()` is the same
  verdict for the note on screen (`HUDBranch`), asked again only as the player moves to another block.
- **An owned shop:** `SaveManager.isPlaceOwned()` stops its household mending it (`SettlementManager.findMender`,
  `NpcRepairBranch`); `ShopDealBranch.resolvePrice()` gives its owner the owner's share.

## Recipes

- **A new rank:** an entry in `assets/ranks/`, its deed in `assets/deeds/`, and its name in the `grants` of whoever
  gives it. No code.
- **A new ruler:** an NPC with `rules` (the higher the stronger) and a spawn at its seat in the construct.
- **A shop that can be bought:** a `price` in the shop's file. Peddlers carry theirs and have none.
- **Another size of deed:** an item with `claim_blocks`, on a ruler's shop.

## Traps

- **A word may ask for only one rank,** and one an asker would say of a person ("captain", "lord") should not be one.
- **A place's identity is a shop's identity.** A holding of land keeps its seat's, a shop's its own, and `isLand` tells
  them apart.
- **`find()` leaves its answer in the branch.** Read the seat and the name before asking of another entity.
- **A profession a rank opens unlocks on the being's next frame,** not within the talk.
