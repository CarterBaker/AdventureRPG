# Population

How every NPC in the world comes to be where it is, who it is and what it does. This is the owner's design, settled
in delivery 216; it is never to be redesigned, only extended. The code is described in
`.claude/docs/DialoguePipeline.md` and the rules in detail in `.claude/docs/Dialogue.md` §4. `.claude/CLAUDE.md` still
applies in full.

---

## The principle

- **Every NPC is a formula of location, time and seed, like a chunk.** Who stands at a place at a moment, who they
  are (identity, name, looks, gear, nature, age) and what they are doing is worked out from where, when and the
  seeds alone (the engine's for bloodlines, the universe's for natures and doings and for the ground:
  `UniversePipeline.md`, Seeds), the way a chunk's ground is decided. The owner's picture: lives drawn like noise that
  moves smoothly and rhythmically as one variable, time, increases. Freeze time and every being is a dot where its life
  has put it; move time forward and every dot glides along its life. Puppets on strings, with no free will, yet as alive as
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
- Beings that act for themselves near a player and are matched to the formula only out of sight, so that what they did
  on screen was not what the formula had (235).

## How the formula is built

- **Settled people** (`NpcHouseholdBranch`, `NpcLifeBranch`). Every home, each flat of a tenement one of its own, inn and commons is a place known from the
  settlement plans by its anchor. A home's history is cut into tenures on a jittered grid of its own (a race's coming
  of age plus `NPC_TENURE_PAST_ADULT_YEARS` each), so the tenure a day falls in is found at once; each tenure's keeper,
  mate, children and heir are draws by the identity of the home's line and the tenure's index, with one look at the
  tenure before for an heir. Those who leave home live in fixed stays of `NPC_STAY_YEARS` from the day they left
  (`NpcStayBranch`). Who stays at a place is asked of every home about it, so `NpcGuestBranch` keeps that turned round:
  each home is surveyed once, a few a frame, and again only on the day something in it changes.
  A stay's place is drawn evenly among all of its kind within reach, so no home fills up while the next stands empty.
  A spot set by hand holds one being per tenure the same way.
- **Students** (`assets/livings/Student`). Some who leave home between 16 and 26 live in a hall of the university near
  their home, and go to its classes. Professors are the heads of homes in the same building (`CoursePipeline.md`).
- **People who roam** (`NpcRoamBranch`). Each roaming living is an even spread of points over the whole world. Time
  carries every point along one smooth way (a drift whose heading turns slowly, plus gentle waves), and that way can
  be run backwards exactly, so "who is here now?" is answered by running the place back to where its points started:
  the cost is the same anywhere and on any day, and every being stays itself wherever its way takes it. Each point
  holds one being for a span of years. It walks between its living's hours by the sun where it is, each day's way in
  those hours, and rests where the day left it for the others.
- **People away from home** (`NpcTripBranch`, `NpcRouteBranch`). Nobody travels: the formula says who is where at the
  moment somebody looks. **Each place answers only for itself (owner's rule):** a shop found first says its merchant is
  not home, a town found first says the merchant is there, and neither needs to know of the other, because both draw
  the same trip from the same seeds. See Trips below.
- **The land is part of the formula.** It only ever thins people, never moves them, so identities never change: a
  biome's `habitability` against a being's own hardiness, and never on water. Deserts are thinly peopled and the sea
  empty.
- **On screen as off it (owner's rule).** Positions and actions are predetermined from the seed, the time and the
  place, as chunks are. When a player comes near, each being's schedule is filled in from the formula, gaps included, so
  it knows what to do cheaply, as if it were never on the screen when it is on the screen: it stands where it would have
  stood, partway down a street if that is where its day has it, and goes on from there on the ways, at the times and to
  the places the formula gives, whoever watches and from wherever they came.
- **Player actions are the one variable that deviates it (owner's rule).** A greeting, a talk, a blow, a theft and
  whatever follows from them are player actions. Anything else that takes a being off its schedule is a bug.
- **What drifted is corrected once the player is far enough away.** Let go by a player, a being walks from where it was
  left to where its schedule has it now; nobody seeing it, it is simply stood there.
- **No real simulation; super cheap when nearby (owner's rule).** A being near a player costs its share of a walk along
  a way worked out once, and between walks nothing. It never searches for something to do, never steers round others and
  never runs the player's physics while it keeps to its schedule.

## Trips

- **When and who.** The calendar is cut into periods of `NPC_TRIP_PERIOD_DAYS`. In each, a home by a draw sends one of
  its people away once, on a trip that starts and ends inside the period, so no period ever looks into another. The
  kinds of trip are data (`assets/trips/`): where one leads (a town or family), who may go, how far, how many nights,
  where they stay, the schedule kept there and the pack carried. Trading, seeing a town and visiting family ship.
- **Where to.** Each town sends out `NPC_ROUTE_STREAMS` routes a period along real roads, and the draw of a home picks
  one. A town finds its visitors by looking back along the roads to the towns that could have sent them, as a roamer is
  found by running a place back to where its points started. A trip to family leads to the home the being came from,
  when that is close by.
- **How long.** Every leg goes at a walker's pace along the road's true length, with a night at each town between. From
  the hour one comes to the road to the hour one leaves it at the last, it is away: its home comes in without it, its
  shop stands with nobody minding it, and it is found on the road, or in the inn, the commons or the family's home it
  stays at.
- **What it costs.** Only the towns near a player are ever worked out, once a period, on the thread pipeline and a few
  homes a frame; a town's places are not peopled until its visitors are known.

## Mending

- **The math that breaks a building sends the people to mend it (owner's rule).** The record that says when each block
  of a building falls and when it is set back (`World.md`, storms) is read once for a whole town and day
  (`NpcMendBranch`), and gives every building with blocks to set back that day its hands. Nobody looks for damage and
  nothing is followed: whoever stands under a hole is setting the very block that closes it.
- **Who.** An NPC whose file says `mends` can. One of those who live there comes first. A building with nobody able (an
  old couple, a shop, a hall), or with more work than one can do, hires from the homes near it, in a drawn order: one
  hand to a home, a second only when no other home is left. Whoever is away on a trip, too young, an elder or on a
  deathbed is not asked. In the rare storm that leaves more work than the town has hands, the rest is mended unseen.
- **The day of it.** Early, somebody of the house walks to the hand's home and asks. The hand picks up what came down
  about the building, gathers what the first block is made of (digs clay, fells timber, breaks stone, cuts thatch, or
  fetches it from the commons), then stands to one hole after another until its last is closed, and goes back to its
  own day. What it needs from its home (a hammer, a shovel) is lent to it for the day, so nobody else there takes it.
- **What is data.** Every stage is an activity (`repair`: `hire`, `collect`, `gather`, `mend`), a gathering one naming
  the build `materials` it is for; one with none serves every material no other names.

## What stands on it

- **Shops** (`Shop.md`): who keeps one is the first of the household at home, never a visitor; its goods are a draw by
  the shop and the day. One away to trade carries a pack of its own.
- **Furniture.** A home is laid out once, everything its household keeps in the order it came, and a thing taken in the
  hand goes back to where it stood, so a house looks the same to one who stayed all day and one who has just come.
- **The law** (`Law.md`): only the wrong, its place and its day are saved. Who has heard is a formula of distance and
  days.
- **Needs** (`Quest.md`): who wants what is a draw by identity over a stretch of days, true only while what it is about
  stands. A thing brought to a household is saved with its day and laid over the ledger.
- **Rule** (`Rank.md`): who holds a castle is whoever its spawn makes today, traced without the castle being there; which
  castle a place answers to is a formula of where they stand.

## How to extend it

Always extend the formula, never replace it:

- **Purpose** (a rumoured ruin, a pilgrimage, a fair): another file in `assets/trips/` where a trip leads to a town or
  to family, and another `TripDestination` for a new kind of place, answered from both ends as those are.
- **A life's change of course** (home, poor, homeless, criminal, pirate): the same way read at another day, never a
  stored history.
- **New facts about a being** (a trade, a debt, a horse): a draw by its identity and its tenure or stay, the same on
  every visit and at every day.
- **New player effects**: a saved offset by identity with its day, worked out from the time passed, dropped once moot.

Before any change to NPCs, check it against this file. If a request seems to need a simulation, a region, a range
limit or a stored population, say so and find the formula-shaped way instead.
