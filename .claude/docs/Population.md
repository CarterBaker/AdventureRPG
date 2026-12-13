# Population

How every NPC in the world comes to be where it is, who it is and what it does. This is the owner's design, settled
in delivery 216; it is never to be redesigned, only extended. The code is described in
`.claude/docs/DialoguePipeline.md` and the rules in detail in `.claude/docs/Dialogue.md` §4. `.claude/CLAUDE.md` still
applies in full.

---

## The principle

- **Every NPC is a formula of location, time and seed, like a chunk.** Who stands at a place at a moment, who they
  are (identity, name, looks, gear, nature, age) and what they are doing is worked out from where, when and the
  world's seed alone, the way a chunk's ground is decided. The owner's picture: lives drawn like noise that moves
  smoothly and rhythmically as one variable, time, increases. Freeze time and every being is a dot where its life has
  put it; move time forward and every dot glides along its life. Puppets on strings, with no free will, yet as alive as
  the formula makes them.
- **The players are the only perturbation.** What a player does to a being (kills it, changes its regard, gives it a
  name to call them by, takes its household's things) is saved by the being's identity with the day it happened, and
  laid over the formula as an offset whenever the formula gives that being again, as chunk edits are laid over
  generation. Its consequences are worked out from the time passed (regard fades by the years since, worked out on
  return, never ticked down while away), and a record is dropped once it no longer changes what the formula gives.
- **Nothing is simulated, walked or stored.** No step through time from the world's start, no cache that grows with
  the world's age, no saved population. Any place on any day costs the same as any other, so a world centuries old is
  as fast as a new one.
- **Nothing limits where a life may lead.** No home-range limit, no region that owns beings, no map of territories a
  being is kept to. A life may lead anywhere in the world over the years.
- **Minimal work until needed.** Presence, identity, looks and gear come first; a being's past (birthplace, family,
  story) is worked out only when something asks: a player who knows it, or talk that asks.

## What the owner rejected (never bring these back)

- Simulating NPCs forward in time, or walking any timeline from the world's start (216).
- Tying beings to their homes with a range limit, which would forbid the drifter who becomes a pirate (216).
- Cutting the map into regions or cells that own beings and are searched for them (216).
- Saving NPC state that the formula could give.

## How the formula is built

- **Settled people** (`NpcHouseholdBranch`, `NpcLifeBranch`). Every home, inn and commons is a place known from the
  settlement plans by its anchor. A home's history is cut into tenures on a jittered grid of its own (a race's coming
  of age plus `NPC_TENURE_PAST_ADULT_YEARS` each), so the tenure a day falls in is found at once; each tenure's keeper,
  mate, children and heir are draws by the home's identity and the tenure's index, with one look at the tenure before
  for an heir. Those who leave home live in fixed stays of `NPC_STAY_YEARS` from the day they left (`NpcStayBranch`).
  A spot set by hand holds one being per tenure the same way.
- **People who roam** (`NpcRoamBranch`). Each roaming living is an even spread of points over the whole world. Time
  carries every point along one smooth way (a drift whose heading turns slowly, plus gentle waves), and that way can
  be run backwards exactly, so "who is here now?" is answered by running the place back to where its points started:
  the cost is the same anywhere and on any day, and every being stays itself wherever its way takes it. Each point
  holds one being for a span of years.
- **The land is part of the formula.** It only ever thins people, never moves them, so identities never change: a
  biome's `habitability` against a being's own hardiness, and never on water. Deserts are thinly peopled and the sea
  empty.
- **Loaded beings live their schedule; unseen ones meet the formula (owner's rule).** Near a player a being comes in
  where none sees it, on the ground the world generated there. While loaded it acts as any game's NPC: the formula says
  what it should be doing and where (its schedule, its way), and it walks there and keeps it on its own feet, never
  snapped to the formula on a tick, so whatever is watched moves smoothly. Only where no player sees it (out of view,
  behind a wall or far off) is one that was held up stood where the formula has it again, and one coming back into
  view comes with every player interaction laid over it. Seen means near, or in front of a player's view with nothing
  solid between.

## How to extend it

Always extend the formula, never replace it:

- **Purpose** (journeys to a market, a relative, a rumoured ruin): activities and destinations drawn by identity and
  time, laid over where the formula puts a being.
- **A life's change of course** (home, poor, homeless, criminal, pirate): the same way read at another day, never a
  stored history.
- **New facts about a being** (a trade, a debt, a horse): a draw by its identity and its tenure or stay, the same on
  every visit and at every day.
- **New player effects**: a saved offset by identity with its day, worked out from the time passed, dropped once moot.

Before any change to NPCs, check it against this file. If a request seems to need a simulation, a region, a range
limit or a stored population, say so and find the formula-shaped way instead.
