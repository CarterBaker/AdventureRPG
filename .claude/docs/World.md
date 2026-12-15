# World

Design rules of the world pipeline that the code guides do not hold: storms derived from the weather's own history,
and time away lived rather than skipped. Read it before touching settlements' weathering, away lives or anything
that changes the world while no player watches. `.claude/CLAUDE.md` still applies in full.

---

- **Storms break settlements' buildings, derived from the weather's own history.** Where the weather image stood on any
  day is closed form (`WeatherFlowUtility`), so the weather over a column on any day is worked out as the sky showed it
  (`WeatherPatternManager.sampleWeatherAt`, its season's pool from `WeatherManager.resolveWeatherInSeason`). A weather's
  `gustMomentum` is a blow's momentum: in a gusting hour each block of a settlement's lot open to the sky is struck at
  `STORM_STRIKE_CHANCE` by a gust of a drawn share of it, and breaks when its work reaches the block's durability, as a
  blow or a cannonball breaks one (`ConstructWeatheringBranch`, through `ConstructStampBranch` for settlement lots), its
  piece lying at its foot as rubble; the settlement mends it from the rubble a drawn `STORM_MEND_MIN_DAYS` to
  `STORM_MEND_MAX_DAYS` later. Nothing of it is saved. Once a game hour every lot near a player whose blocks broke or
  were mended since is streamed again (`ConstructDraftManager.restreamAround`).
- **Time away is lived, not skipped.** A character's save keeps the game day it was last seen and the life it made
  while away (`AwayLifeRecordStruct`). As it is loaded in the main window, `AwayLifeManager.resume` lives out the days
  since: the away life of the land it stands in (`assets/awaylives/`, the AwayLives schema; a biome's `away_life`, or
  its world's) gives a chance per game day of not living through it (the character is defeated as it comes back) and,
  by race, stages of days each standing a construct drawn by the character's identity, in place of the last or beside
  the first (`AwayLifeSiteBranch` finds dry, unclaimed, gentle ground as the builder's bench judges it), each a player's
  structure the bench can take down. The character is found at the structure stood last, or, when it stood within
  `AWAY_LIFE_OWNED_HOME_REACH_BLOCKS` of a structure of its own with a floor that its away life did not stand, at that
  home, building nothing. Away at least the away life's `set_down_days`, it sets down what it carries in the away
  life's `set_down` equipment slots there; they stand on the structure's floor cells once it is in the world
  (`AwayLifeSetDownBranch`), kept in the world's saves as set down until picked back up, anything without room handed
  back. Leaving the game from the pause menu where the land is perilous shows its warning first. Nothing about a
  camp, cabin or homestead is code.
