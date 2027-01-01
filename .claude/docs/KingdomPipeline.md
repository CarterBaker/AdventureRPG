# KingdomPipeline

Code guide to `application.bootstrap.kingdompipeline` and everything that asks it: where things live, which method owns
each operation and the traps. The design is in `Kingdom.md`. `.claude/CLAUDE.md` still applies in full.

---

## Where everything lives

| Folder | Holds |
|---|---|
| `heraldrymanager/`, `heraldry/` | `HeraldryManager`, `HeraldryLoader`, `HeraldryBuilder` (`assets/heraldries/`, schema `Heraldries`); `HeraldryData`, `HeraldryHandle`, `HeraldryListStruct`, `ArmsStruct` (one coat of arms), `ArmsPart` |
| `kingdommanager/`, `kingdom/` | `KingdomManager` (the one way in), `KingdomAtlasBranch` (the ground, once a world), `KingdomClaimBranch` (who holds a province on a day), `KingdomHouseBranch` (name, house, arms); `KingdomAtlasStruct`, `KingdomStruct` |

Elsewhere: `SettlementSeatBranch` (the seat settlement of a province), `NpcSeatBranch` (who sits in it),
`MapKingdomBranch` (the map's images), `PlaceTitleBranch` (the title's third line), `ItemPatternHandle.showArms`
(banners, coats, shields). Constants: `KingdomSetting`. The pipeline is created after the naming and world pipelines.

## Who owns each operation

- **Who holds it:** `KingdomManager.findKingdom(world, provinceID)`, null for free land, any thread. The province comes
  from `PlaceManager.resolveProvince`. Whoever asks has the world's map open first (`WorldManager.openMap` or
  `requestMap`).
- **Whose arms:** `KingdomManager.findArms(chunkInstance)`: the kingdom's, or the free province's own.
- **The atlas** is built once for a world (about 130 ms, by whoever asks first, which is a generation worker in play)
  and again when the map or a biome changes. All holders of a day take about 15 ms; each is kept until the day turns.
- **What land is worth** (`KingdomAtlasBranch.weighGround`): how well people live in the heart's biome, how level it is
  and how much of the ground about the heart is land, strayed by the world's seed. Resources and harbors join it here.
- **The claim:** might less the cost of the way, and it must beat what the land asks for (`resolveLeastClaim`), which
  grows as the land is worth less. A province of the sea has no ways, so nobody holds it. A kingdom rises only where a
  biome names a building style. `KINGDOM_MIGHT_WAVE_YEARS` are the lengths of the waves of luck;
  `KINGDOM_BEAT_YEARS` how often a theatre of war settles.
- **The seat of a province:** `SettlementManager.getSeatCell(world, provinceID)`. A layout says by `seat` what it is fit
  for: absent or 0 none, 1 a province's seat, 2 a seat of power. `SettlementSiteBranch.resolveSite` asks it before its
  own chance, so the seat always stands. About 8 ms a province, once.
- **Who sits there:** `NpcSeatBranch.find` and `resolveHolder`. An NPC that `rules` and names a `vassal` is that vassal
  wherever no kingdom has its crown: one spot, one being, two callings.
- **What people say:** `NpcRankBranch.briefRuler` sets the matters `RULED`, `RULER`, `SWORN` and `CAPITAL` and the values
  `RULER`, `SEAT`, `REALM` and `CROWN`.

## Showing arms on an item

- A choice of an item pattern that `shows` a part of the arms (`FIELD`, `SECOND`, `DIVISION`, `CHARGE`, `CHARGE_COLOR`)
  takes the option whose `arms` is that part's name. An option of weight 0 is never rolled and only shown so
  (the shield's tinctures).
- A world item standing by itself shows them as it is placed (`WorldItemPlacementSystem.resolveLook`). Gear shows them
  when `EntityManager.dressEntity` is given arms, which `NpcManager` does for an NPC with `wears_arms`.
- A worn model with a pattern is drawn in the finishes of its look: `ItemPatternHandle.writeTileSwaps` fills the box's
  `SkinnedTileSwapStruct`, which the draw writes to the variant texel (`CharacterAppearance.glsl`), two swaps at most.

## The map

`MapKingdomBranch` keeps two images: the province of each of 512 by 512 texels a face, worked out once, and a pixel to
a province with its holder and color, worked out each day. `WorldMapKingdom.glsl` takes the holder most of the four
texels about a pixel share, so borders are smooth close up, and draws lines of one width at every zoom.

## Traps

- Never save a seat's number or a kingdom: say the province of its capital (`KingdomStruct.getCapitalProvinceID`).
- A tincture, division or charge added to a heraldry needs an option of that name in every pattern that shows it, or the
  item keeps its first look.
- Texture tiles with a roughness, growth, tint or emissive map are limited to 255 in all: dyed cloths have none.
- Changing `KingdomSetting`, the word lists or a layout's `seat` changes history for every world.
