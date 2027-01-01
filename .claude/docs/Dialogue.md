# Dialogue

How a being is talked to: what the player types, how it is understood, how a reply is chosen and worded, how the
models learn, and where the data lives. The code guide is `.claude/docs/DialoguePipeline.md`. Every constant is in
`DialogueSetting`, the talk menu's in `MenuSetting` and the trainer's in `DialogueSetting`. `.claude/CLAUDE.md`
still applies in full.

---

## 1. Principles

- **Free text in, generated text out, offline.** The player types anything, the way they talk; the being answers in
  words made for that being at that moment. Nothing is scripted line for line and nothing calls out of the game.
- **Two layers, each doing what it is good at** (owner, 237: a real language model, small, fast and offline). A small
  pretrained language model (§10) hears what the player means and words the answer. The rules under it decide what the
  answer *is*: which replies this being may give, what it does, what it costs, where the shop is. So people talk
  freely and never promise what the game will not do. This is the standard shape for language models in games: the
  model speaks for a simulation, and never is one.
- **The layer under it stands alone.** The rules, the lexicon and three small linear models hold a whole talk by
  themselves. Beasts, chats between residents and barks run on it.
- **Everything is data.** Words, intents, replies, phrases, topics, traits, moods, relations, verdicts and scenarios
  are `.arpg` content with schemas, edited in the Hierarchy and the Properties tab like all content.
- **The linear models are built, never stored.** All three are trained at every boot from the content and the lessons
  (§7), so they always match the dictionary and replies as they stand. The language model is the one trained file.
- **No history on screen or in saves.** The board shows only the last line heard and the last line said (§9). The
  language model remembers the talk so far while it lasts, and nothing after.
- **Branchless.** Residents talk to each other, greet passers-by and cry out through the very same turns as the
  player's talk; nothing in a turn cares whether a player or a resident speaks (§9).
- **A turn under the model is plain Java:** one short sentence against a few thousand weights, microseconds. The
  language model is the heavy part and runs in a kernel on a thread of its own (`LanguagePipeline.md`), so a talk never
  costs a frame.

---

## 2. A turn

`DialogueManager.converse(exchange)` takes one `DialogueExchangeInstance` through three steps.

1. **Understand** (`DialogueUnderstandBranch`). The sentence is cut into words. Each is looked up in the dictionary by
   any of its forms, or by a form one letter away (a letter dropped, added, mistyped or swapped; forms of five letters
   or more only). Features are raised for every known word, every tag it carries, every unknown word, the opening word,
   each pair of neighbours and each `?` or `!`. The tone is the mean tone of the words that carry one; the topic is
   the first word that raises one. A tag's name in braces (`{violence}`, `DIALOGUE_HEARD_TAG_OPEN` / `_CLOSE`) stands
   for any word carrying that tag: it counts as a known word and raises only that tag's feature, the very feature every
   such word raises, so a line written with it teaches the whole class at once. The understanding model gives every
   intent a share of belief; the largest wins, or the `confused` intent when no word was known or the share is under
   `DIALOGUE_CONFIDENCE_MIN`.
2. **Respond** (`DialogueRespondBranch`). The intent lands first: it moves the being's regard for the speaker and its
   moods (§5). The being as it then stands is the *decided* profile. The intent's replies the being may give are
   gathered (the `confused` intent's when none is open), each scored by its authored leans plus what the response model
   has learned, and one is drawn by those shares. The reply then moves regard and moods in turn and names its action.
3. **Word** (`DialogueWordingBranch`). The reply is worded `DIALOGUE_WORDING_CANDIDATES` times. Each wording draws one
   of the reply's lines the being may say, expands the phrases it calls for, fills its dictionary draws and values,
   and is polished (spaces, `a`/`an`, capitals, closing stop). The wording model scores each on its lines, its drawn
   words and its neighbouring word pairs; one that repeats the last thing said is marked down; one is drawn.

In the player's own talk the language model goes before step 1 and after step 3 (§10).

**Events.** `DialogueManager.react(exchange, listener, speaker, intentID, topicID)` holds a turn on an *event
intent* instead of words: step 1 is replaced by taking the intent as surely meant (on the topic given, its subject the
topic's first word), and steps 2 and 3 run unchanged. An event intent (`event: true`) has no examples and is never
heard from words (understanding gives it no share). The engine names five, all required:

| Intent | Fired when |
|---|---|
| `noticed` | A calm resident sees a player near and greets it (a bark) |
| `chat` | A resident opens a chat with another, on a topic `drawTopic` chose from those it knows |
| `overheard` | A chatting resident catches a player listening in |
| `overheard_private` | The same, while the chat's topic is `private` |
| `struck` | A resident is struck (a cry) |

---

## 3. Content

| Type | Directory | What it is |
|---|---|---|
| Words | `words/` | The dictionary: `name` (the word as said), `forms` heard as it, `tags`, `tone` (-1..1), `when` |
| Intents | `intents/` | What a speaker can mean: `examples` (none for an `event`), `naming`, the `affinity` and `moods` it lands with, its `replies` |
| Replies | `replies/` | What a being can answer: `when`, `leans`, `lines`, `affinity`, `moods`, `action` |
| Phrases | `phrases/` | Named pieces of speech lines call for |
| Topics | `topics/` | Subjects: the `words` that raise one, `when` (who knows it), `lines`, `private` |
| Traits | `traits/` | Lasting nature and speech: `opposite`, `wordless`, resting `moods`, `affinity_gain`/`_loss` |
| Moods | `moods/` | Passing feelings: `half_life_seconds` |
| Relations | `relations/` | What one being is to another: `bond`, `inverse` |
| Verdicts | `verdicts/` | Trainer judgements: `icon`, `rejects`, worth to `understanding`, `response`, `wording` |
| Scenarios | `scenarios/` | Trainer beings: `listener`, `profession`, `traits`, `moods`, `affinity`, `morality`, `relation` |
| Quick Replies | `quickreplies/` | Lines offered in place of typing: `text`, `after`, `topics`, `weight`, `when` (§9) |
| Lessons | `lessons/` | Judged turns, written only by the trainer (no schema) |

All but lessons are array-layout files with a schema, named by `name`. The intent `confused` and the five event
intents (§2) are required. A `private` topic (shady dealings, courting, coarse talk) is one beings mind being
listened in on: overhearing a chat on it fires `overheard_private`, which lands harder and opens angrier replies.

### Lines

A line is `{"text", "weight", "when"}`. Its text may hold:

- `{name}`: a phrase, expanded in place. `{topic}` is reserved: the lines of the topic raised.
- `[tag tag]`: a dictionary word carrying every tag listed that the being may say.
- `<player>`, `<name>`, `<title>`, `<subject>`, `<given>`: what the being calls the speaker (§4, Nicknames), the
  being's name, its profession's title, the word that raised the topic, and the name the speaker gave for itself (the
  speaker's name when it gave none).
- `<bill>`, `<want>`, `<charge>`, `<way>` and the other values of the business between the two (`DialogueValue`),
  filled in before the turn (`Shop.md`, `Law.md`, `Quest.md`, `Rank.md`, `Kingdom.md`). `<calling>` is how somebody of
  the speaker's class is spoken to ("my lord").

A line naming `<subject>` is only said once a topic was raised; one expanding `{topic}` only of a topic the being
knows. Lines end without a closing stop where a reply adds one; the polish drops a doubled stop.

### Conditions (`when`)

`traits` (all held), `not_traits` (none held), `moods` (dominant mood one of; `calm` for none), `professions` (one of),
`classes` and `speaker_classes` (the class of the one replying and of the one speaking, one of), `relations` (one of;
`stranger` for none), `affinity_min`, `affinity_max`, `topic` (`any`, `none`, `known`, `unknown`), `matters` (all stand
between the two), `not_matters` (none does). Words, lines, replies and topics all take it.

**Wordless beings.** A being with a `wordless` trait (a beast) is only ever given a reply or a topic whose `when`
names a wordless trait. Beasts therefore answer only in the replies written for them, and know no topics.

### Leans

A reply's `leans` say who it comes naturally to before training: `weight`, `traits`, `moods` (times the level felt),
`relations`, and `affinity`, `morality` and `tone` (each times a value from -1 to 1). A difference of about 1.5
between two replies is strong.

---

## 4. Beings

- **Traits** are fixed: an NPC definition lists `traits` every resident has, a `trait_pool` and `trait_draws` drawn
  from it by the resident's identity (never a trait it has or one opposed to one it has). A being holds at most
  `DIALOGUE_TRAIT_MAX`.
- **Traits are inherited.** A resident that took its spot from its parent keeps each of the parent's drawn traits
  that its pool holds by a draw of `DIALOGUE_TRAIT_INHERIT_CHANCE`, counted among its draws, before drawing the rest.
- **A name** is drawn from the dictionary words tagged `name` and the being's gender name, by identity.
- **Gear and loot** are drawn from a resident's tables by its identity, so it wears the same every visit and drops
  the same when it falls (tiers still tilted by luck).
- **Lives** (`LifeHandle`, `NpcLifeBranch`). A race's `life` gives its `lifespan`, the `spread` one life strays from it
  either way and the `adult` age, in calendar years of the game's calendar (Human: 70, 10, 16). Ages, birthdays and
  deaths are measured on one count of calendar days (`ClockManager.getCalendarDay`). Nothing of a life is saved, and
  nothing is walked from the world's start (owner, 216: a long-lasting world never gets slower; everything is worked out
  from the day asked about, the seeds and the players' doings alone, as a chunk is). **Tenures:** every line of holders,
  a spot's or a home's, is cut into tenures on a grid of its own (`resolveTenure`, `resolveTenureStart`), each lasting
  its race's `adult` years plus `NPC_TENURE_PAST_ADULT_YEARS`, its start strayed later by a drawn share up to
  `NPC_TENURE_JITTER_SHARE`, the grid's phase drawn by the line's identity; the tenure a day falls in is found at once,
  and tenure indices run back before the world's start as far as asked. Each tenure's keeper takes its place of age by a
  drawn `NPC_TENURE_TAKEOVER_SPAN_YEARS` and lives at least `NPC_LIFE_LEFT_MIN_YEARS` past it. A spot's tenure holder
  (`IdentityUtility.fromLineage(spot, tenure)`) is the last holder's child at `NPC_LINEAGE_CHILD_CHANCE` when it was
  born once that one came of age, within its bearing years and before it died, else a newcomer; when the holder dies
  before its tenure ends, a newcomer of age stands in from that day (at most `NPC_STAND_IN_MAX`). Ages, lifespans and
  handings on, gender and looks are drawn by identity alone; traits by identity salted with the personality seed. A child
  keeps each of its parents' palette colors at `NPC_COLOR_INHERIT_CHANCE` and leans its shapes `NPC_SHAPE_INHERIT_SHARE`
  toward theirs; looks and nature pass down a line for at most `NPC_INHERIT_ERA_TENURES` tenures (a line draws afresh at
  every tenure index divisible by it), so describing anyone looks back a bounded way. Every `NPC_LIFE_CHECK_SECONDS` a
  calm resident free of talk that no longer holds its spot (dead, or its tenure passed on), seen by no player, leaves
  the world and the spot's holder now comes in. A point is seen by a player within `NPC_LIFE_UNSEEN_BLOCKS` of it, or
  within `NPC_SEEN_REACH_BLOCKS` (just past the distance residents are drawn) in front of the player's view
  (`NPC_SEEN_VIEW_COSINE`) with no solid block between the player's eye and it (`NpcPerceptionBranch.isWatchedAt`);
  every coming, going and re-sync waits for a point no player sees, so nothing pops in or out on screen. The game clock
  counts from a moment of real time kept in the world's saves, so time passes while no one plays and a world left alone
  is found aged; the console's `time` command moves it to test ageing.
- **Households and places** (`NpcHouseholdBranch`, `NpcStayBranch`, `NpcPlaceBranch`). Nothing about who lives
  where is simulated or saved: like a chunk, any place at any day is derived from the seeds, the time and formulas
  when the player comes near, and is the same however it is asked. A construct people live at is a place: a home (its
  `household` names the NPC whose family lives there), an inn (`lodging`, the rooms it lets) or a commons (`commons`,
  where those without a roof gather; a place with no floor cell, its people standing on the ground about it). Every
  place a settlement's or road's plan stands is known from the plan without any chunk generating, by its anchor
  (`IdentityUtility.fromHome`), and the places within `NPC_PLACE_REACH_BLOCKS` of one are found in a fixed order. The
  line of people who hold it is known by the plan's cell, the kind of household and its number among its like there
  (`IdentityUtility.fromGround`), so the same families live there whatever the ground.
  - **A home's tenures** (`NpcTenureStruct`), each worked out from the home's line and the tenure's index alone:
    the tenure stands empty at `NPC_HOME_VACANCY_CHANCE`; otherwise its keeper is the child of the couple keeping the
    tenure before (an heir) at `NPC_HOUSEHOLD_HEIR_CHANCE` when neither tenure stands empty and the child, its birthday
    drawn from the tenure's start, was born once they were wed, before either died or was past bearing, and lives to
    take it; else a newcomer of age. The keeper takes a mate at `NPC_HOUSEHOLD_MATE_CHANCE`, born within
    `NPC_HOUSEHOLD_AGE_GAP_YEARS` of it and joining it within `NPC_HOUSEHOLD_UNION_SPAN_YEARS` once both are of age and
    the tenure has begun; the couple has children by `NPC_HOUSEHOLD_CHILD_WEIGHTS`, and the next tenure's heir among
    them when it is an heir's; a child leaves home within `NPC_HOUSEHOLD_LEAVE_SPAN_YEARS` of coming of age, save the
    heir, who keeps the home from its tenure on. Keepers and mates live out their days there, elders once the home has
    passed on (to their child or, as a retiring couple handing on a farm, to a newcomer), and children not yet gone stay
    as kin. Who lives in a home on a day is the people of the tenure it falls in and of the tenures before it whose
    people may still live (`resolveLookback`, from the race's longest life over the shortest tenure). Only a tenure's
    dates are worked out first; its people's lineages are described once asked for, and tenures are kept in a cache of
    `NPC_TENURE_CACHE_MAX`, the least recently asked for let go.
  - **Backstories.** A newcomer and every mate come from elsewhere. Read only when they are first needed, their
    backstory is a real home within reach, the first, in an order drawn by their identity and each home's line
    (`NPC_BACKSTORY_TRIES` of them), whose keeping couple was alive, wed and bearing on their birthday: that home is
    where they were born and that couple their parents (or a land further off when none fits). The link is one look into another
    home's tenures on that day, never a chain, so nothing cascades.
  - **Those who leave home** (`NpcStayBranch`) live in stays of `NPC_STAY_YEARS` from the day they leave, each but the
    first starting a drawn share up to `NPC_STAY_JITTER_SHARE` later than its place on that grid, so the stay a day
    falls in is found at once. Each takes up a living (`livings/`, the Livings schema: `place` lodge, inn, commons,
    squat or road, `weight`, `traits`, `not_traits`, `age_min`, `age_max`) by weight among those that admit them as they
    stand and whose kind of place stands within reach of the home they were born in, the place the first of that kind
    within reach, counting round from a drawn one, that takes them then (a lodging home lived in, a squat standing
    empty) within `NPC_STAY_PLACE_TRIES`, else the road; a squat sends them to the road once its home is lived in
    again. A stay is drawn once and kept on the being's lineage until a day past it is asked about. Lodging with a
    family, a room at an inn, sleeping rough, squatting and the road are content; at least one living must take a being
    to the road, the fallback.
  - **Roaming the world** (`NpcRoamBranch`; the design is `.claude/docs/Population.md`). Beings who
    keep to no place are answered from a place and a moment as a chunk's ground is: nothing is stored, walked or
    simulated, and they may go anywhere in the world over the years. A living with a `roam` object (`npc` the NPC its
    beings are made as, `spacing_blocks` between neighbours, `drift_blocks` a day, `sway_blocks` and `sway_days`, the
    hours `walks_from` and `walks_to` of the local day it walks between, and the `schedule` it rests by) is spread
    over the whole world in `NPC_ROAM_STREAMS` streams, each an even spread of points (fitted to the world's wrap), one
    being to a point for each span of `NPC_ROAM_TENURE_YEARS` (`IdentityUtility.fromRoam`, then
    `fromLineage` by the span). Time carries every point of a stream along one smooth way: the stream drifts at the
    living's pace along a heading turning full circle every `NPC_ROAM_TURN_YEARS` (summed in closed form), and sways
    across then along in two waves each, leaning no more than `NPC_ROAM_SLOPE`, so the way can be run backwards
    exactly: a place is run back to where its points started, the few points there carried forward, and whichever
    stands at the place now is there, the same being wherever its way goes. A day's way is no longer than
    `NPC_ROAM_PACE_SHARE` of a walker's (a living's sway and drift are slowed to fit) and is all walked in the walking
    hours, so on its longest days one goes at an easy jog; in the other hours it rests where the day left it, asleep at
    night (`resolveRest`). A being stands where its way puts it only while the biomes there (their blended
    `habitability`, 0 to 1, an ocean's 0) are at least as habitable as it is hardy (a draw of its own), so deserts are
    thinly peopled and the sea empty, and only while it lives (its age drawn within its living's as its span starts).
    Every `NPC_LIFE_CHECK_SECONDS` everyone whose way comes within `NPC_ROAM_SPAWN_BLOCKS` of a player comes in where no
    player sees it, on dry ground of a chunk that has generated, as a roamer (`NpcHouseholdRole.ROAMER`), and walks
    along its way, from the spot of open ground nearest it at each window to the next (`resolvePost`); it leaves unseen
    once its span or life is over or no player is within `NPC_ROAM_LEAVE_BLOCKS`. Where it stood on any earlier day, and
    so where it came from, is the same way read then; nothing is worked out about its past until something asks. Starter
    content: the Wanderer (villagers), Peddler, Adventurer and Outlaw (bandits, hostile to strangers) livings, the
    Adventurer, Bandit and Peddler NPCs.
  - **Away for some days** (`NpcTripBranch`; the design is `.claude/docs/Population.md`, Trips). A trip (`trips/`, the
    Trips schema) names where it leads (`to`, town or family), its `weight`, the `roles`, `professions`, `traits`,
    `not_traits` and ages it asks for, `towns_max`, `nights_min` and `nights_max`, the `lodgings` (kinds of place) in
    the order tried, the `schedule` kept there and the `shop` carried in a pack. Starter content: Trade, SeeTown and
    VisitFamily.
  - **Who is at a place on a day** (`NpcHouseholdBranch.gatherPlace`): its own tenures' people at home, less whoever is
    away on a trip, whoever is visiting on one (`NpcHouseholdRole.VISITOR`), and everyone who left a home within reach
    whose stay that day is there, no more than the place takes (a home's
    `NPC_HOUSEHOLD_MAX`, an inn's rooms, a commons' `NPC_COMMONS_MAX`). A member's place (`NpcHouseholdRole`: head,
    mate, elder, child, kin, lodger, guest, vagrant, squatter; a spot set by hand is a holder) is on the resident table,
    with the two who bore it and its mate, so mates, parents and children, and brothers and sisters are related through
    `relations/` (`mate`, `parent`, `sibling`, required) wherever each lives. Every `NPC_LIFE_CHECK_SECONDS` every place
    in the world is gathered again: whoever no longer lives there leaves unseen, whoever has come comes in where no
    player is near, and every member grows. A being is never in the world twice.
  - A spot set by hand in a construct (`spawns`) still holds one being traced by `NpcLifeBranch.trace`; it is for the
    owner's own placements (a boss, a beast, a guard post), not for homes.
- **Days** (`NpcRoutineBranch`, `activities/`, `schedules/`). What a calm resident does and where, at any moment, is a
  function of its identity, the personality seed and the clock alone (owner's rule: what happens while the player
  watches is exactly what the formulas give while the player is away; only combat rolls are random). Its NPC's
  `schedule` names a schedule: its `blocks`, tried in order, each `from` an hour `to` another of the calendar's day
  (past midnight when it ends first), kept by the household `roles` and ages (`age_min`, `age_max`) it names, list
  weighted `activities`, one drawn for every `NPC_ACTIVITY_SLOT_HOURS` by the identity and the hours gone, weighed
  only among those the resident can keep now (a thing its household lacks or another holds turns its day to the rest).
  Its `deathbed` activity is kept through a life's last `days`; its `night_fear` activity takes the place of the one
  it `replaces` for a child up to `age_max` on the nights its draw falls under `chance`. An activity (`activities/`,
  the Activities schema) is kept at a `place` (`home`, `bed` and `parents_bed`: spots of where it lives drawn by the
  sleeper's identity; `about`: about where it lives; `work`: the construct among those within reach whose tags its
  NPC's `workplaces` name, drawn by its identity; `inn`, `commons`; `repair`: wherever its part in mending a building
  has it, only for one with a `repair` stage, kept out of schedules and given by `NpcMendBranch`), with a `clip` held
  in the full-body `perform` stance (`EntityAction.PERFORM`, the humanoid tree's activity layer) or idle, or walking
  about the place (`wander`). An activity may ask for a possession by a tag (`uses`) and say how it is used (`use`):
  `on` rests the being on the thing at the possession's `rest_blocks` (its top when none), turned along it, and
  without one keeps the activity bare at its place; `beside` walks up to it and turns to it; `hand` takes it up into
  the being's hand, carries it to the place and sets it back where it stood once done, a held thing's own clip (an
  instrument's playing on the being's rig) kept with when the activity names none. The thing used is the one of the
  tag that serves the being (for `parents_bed`, one of the two who bore it), else one serving no one in particular;
  `beside` and `hand` are not kept without one. The day is never run (owner's rule, `Population.md`):
  `NpcRoutineBranch.resolveStation` answers for any window of it, past or to come, and `NpcJourneyBranch` works out
  one leg at a time from that.
  - A day is cut into windows, `NPC_WINDOWS_PER_HOUR` to a calendar hour. A **station** is a stretch of windows kept at
    one activity. A **leg** is the walk from where the station before left the being to its next post, along the way
    `PathfindingManager.findWay` finds, which is the same for the same ground whoever looks. It sets out when the
    station begins and takes as long as the way is long, so where a being is at any second is read off its clock.
  - Wandering is a leg to every window, to a column drawn by the identity among those left to the being there, setting
    out a drawn while into the window. Standing somewhere is one leg. A thing carried in the hand is fetched on the way
    and set back on the way out.
  - **Nobody stands, sits or lies where another does.** A place (home, workplace, inn, commons) is shared out once for
    each activity slot to everybody whose stations have them there in it (`NpcSpotBranch`): first those by a thing,
    then those who stand, then those who wander, each group in the order of their identities, everybody the free column
    nearest to where the station points. Those who rest on one thing lie side by side, as many as it `serves`; one more
    keeps the activity bare beside it. Wanderers divide the columns nobody stands on, so no two make for the same one.
    A place with fewer columns than people takes in the ground just outside. It follows from who is there and the
    ground alone, so it is the same for whoever looks. Two people may still pass through each other as they walk, and
    one set by hand who wanders draws its own ground, so it may stand in another's spot for a window.
  - One coming into the world is stood at its place on the leg it is on, at once, before anybody can see it. While on
    screen it is only carried along the leg (`MovementManager.carry`): no physics, no steering, no search.
  - Whatever a player does lets it go (`NpcRoutineBranch.release`). Calm again it walks from where it was left to where
    its day has it now, or is stood there once nobody can see it (`NpcJourneyBranch.resync`, every
    `NPC_LIFE_CHECK_SECONDS`). A clock moved by hand stands everybody afresh.
  - A shut door is part of a way: `NpcDoorBranch` swings it ajar as somebody comes to it and shuts it behind them, and
    nothing of that is saved. Furniture that leaves no way at all is squeezed past; a wall only when no way exists.
  - Ground that is not all in the world yet, with everything standing on it, keeps a being out until it is. Beings and
    furniture therefore come in at the `ITEM_STAND_DATA` stage, well past where they are drawn (`WorldPipeline.md`).
  - Residents chat with each other as their days bring them together and walk on when their days say so.
  - An NPC with no schedule wanders about its spot. The Preview read-out names what the resident faced is doing.
- **Possessions** (`NpcPossessionBranch`, `possessions/`, the Possessions schema). What every home's household keeps is
  a ledger of needs and the things that met them, derived from the home's tenures, the personality seed and the calendar
  like everything else and never saved; nothing about any one kind of thing is code. A home's NPC names the
  `possessions` its households keep. A possession names the `furnishing` table its things are drawn from (the home's
  architecture's own piece where it fills the table), its `tags` activities ask for it by, the members it serves (the
  household `roles`, the family's when none; `age_min`, `age_max`; holding one of its `traits` when any, none of its
  `not_traits`), how many one `serves`, the `chance` a household gets one each time the need arises and the `delay_days`
  after, how many `lasts_years` one lasts (none for good), the `loot` one found is filled from and `rest_blocks`. The
  ledger of the tenure a day falls in is walked over the days of only the tenures whose people may still live there
  (every coming, going, death, age a possession serves from or to, and tenure start), from the first of them, so it
  costs the same whatever the day, and is walked again once the home passes into the next tenure: each possession is
  needed by as many of it as the members it serves call for; each unit, the first day one more is needed than is kept,
  is got a drawn while later or, by a draw, left short until the family changes, kept until it wears out (its years
  strayed `NPC_POSSESSION_LASTS_SPREAD` either way) and needed again, and lost when the home passes to a newcomer or
  stands empty, the newcomer starting afresh; things kept as the walk starts were got a drawn share of their years
  before. A home's construct leaves the furnishing tables of its household's possessions to the household
  (`ConstructStampBranch.furnish`). While a home is in the world everything kept stands as real furniture
  (`WorldItemPlacementSystem.placeFurniture`), in the order things came: in the construct's own places for its table
  first, counting round from one drawn by the thing's identity, else on the first free floor cell from a drawn one at a
  drawn turn, so it stands alike every visit. A home is laid out all at once; a thing back from somebody's hand stands
  where it stood, and what comes or goes waits until no player sees and no hand holds anything, when the home is laid
  out again. Each standing thing serves its members in family order, as many as it serves, which is how an activity
  finds the bed, chair or broom that is the being's. Starter content: beds of every kind, a cradle, chests, chairs,
  benches, tables, lights, rugs, bookshelves, books, desks, sideboards, a broom, a bucket, a cooking pot, an axe, a
  shovel, a pickaxe, an instrument, toys, arms and a purse, with activities that use them (sleeping, sitting, cooking,
  chopping, digging, fetching water, playing music, reading, writing, playing, tidying). A thing a player takes up
  (`NpcManager.takePossession`, from `ItemBranch.pickUp`) is gone from its household from that day until it has another
  a drawn while later: the one thing kept, in the world's memory, and forgotten once the replacement has come. What a
  player leaves in a household's chest it opened is kept with the world's items and laid back over it as it stands
  again. The Preview read-out counts what the faced resident's household keeps and is short of; what it lacks is there
  for talk and quests to bring up.
- **Growing up.** A being's size and build are drawn by its identity across its template's range. A child stands the
  race's `life.child_scale` of its grown height at birth and grows to it as it comes of age, and weighs the race's
  `life.age_shape` slider (when named) fully at birth and not at all once grown (the standard age morph; none is
  sculpted yet, so children are only scaled). A child is raised at its definition's lowest level and always runs from a
  foe rather than fighting.
- **Nicknames.** What a being calls a speaker (`<player>`) is, in order: the name the speaker asked to be called by
  (kept per being in its disposition, by identity), else a line of the `nickname` phrase the being may say as it
  stands (its regard, relation, nature, mood), drawn with its words by a seed the two beings share rather than the
  talk's rolls so it holds while the same lines stay open, else the speaker's own name. A `naming` intent
  (`rename_me`: "call me Rowan") takes the name given from what was said: the last word the dictionary does not know
  or tags `name`, else the last noun said after a `function` word ("call me sir"); one that gives none is not
  understood. Its `rename_accept` reply's `rename` action has the being call the speaker by it from then on.
- **Nobody's name is known until they give it** (owner's rule). A being is shown by its profession's title for its
  gender (Blacksmith, Merchant, Villager), a child as `NPC_CALLED_YOUNG`, over the dialogue, in the notebook and in
  the words of whoever asks for something. Asking and being answered gives it (`tell_name`, action `introduce`); being
  turned away (`refuse_name`) does not, nor does hearing it from somebody else. Each character keeps the identities of
  those who told them, in its own save, so one character knows nothing another was told.
- **Moods** are levels from 0 to 1. Each rests at the sum of what the being's traits lean it to and fades toward rest
  by its half life, settled in closed form whenever the being is next talked to. The strongest mood past
  `DIALOGUE_MOOD_THRESHOLD` is the dominant mood; none is calm.
- **Relations.** An NPC definition's `bonds` bind its residents to those of another NPC whose home stands within
  `blocks` of theirs, each pair at the bond's `chance` (a draw by both identities, the relation and the personality seed),
  never by where either wandered or which loaded first, so the same two are bound alike every visit and each new
  generation draws bonds of its own: each holds what the other is to it. A relation's `bond` is added to the holder's opinion of the
  other (`ConductBranch.resolveOpinion`), so an NPC that `defends` takes the side of its young, mate or fellow.
- **Overhearing.** What is said to a resident moves the regard of residents within `NPC_EARSHOT_BLOCKS` who think well
  of that resident, by `NPC_OVERHEAR_SHARE` of the shift times how well they think of it.
- **Only what the players change is kept** (owner's rule: everything NPCs are and do falls out of the seed, the time
  and formulas; the players are the only perturbation). The world's memory (`Saves/Planets/<Planet>/Memory.arpg`,
  `SaveManager`'s `WorldMemoryBranch`) holds each being's regard for the characters of the world and the names it calls
  those that asked, with the day they were kept (`keepBeing` as it leaves the world and as the world is saved,
  `recallBeing` as it comes in). Nothing ticks while it is away: as it comes again, what it still remembers is worked
  out from the time passed (`resolveRemembered`), a regard halving every `WORLD_MEMORY_REGARD_HALF_LIFE_YEARS`, longer
  the stronger it is (1 + `WORLD_MEMORY_REGARD_KNOWN_SCALE` times as long at the strongest), forgotten below
  `WORLD_MEMORY_REGARD_FORGOTTEN`, and a name kept while the character is remembered or for
  `WORLD_MEMORY_NAME_KEPT_YEARS`; whatever is forgotten is dropped as the world is saved. It also holds
  the day each being fell that no trace of its life held: every trace (`NpcLifeBranch.describe`) ends its life then,
  so a death in play runs through its household, its spot and everything traced after it, and each thing a household
  keeps that a player took with the day it was taken and the day its household has another, forgotten once that day
  has passed. A spot whose holder fell
  waits for its next holder to come in unseen. What beings make of one another is never kept.

All of this is on `DispositionHandle` (per being) and read into a `DialogueProfileStruct` for each turn.

---

## 5. Regard and mood

- An intent's affinity lands as `affinity * (1 + |tone|) + tone * DIALOGUE_TONE_AFFINITY`; a reply's as written.
- Gains are scaled by the product of the being's traits' `affinity_gain`, losses by `affinity_loss`.
- A mood shift is scaled by `1 +` the being's resting level of that mood.
- In game the shift goes through `ProgressionManager.shiftAffinity`, so the speaker's persuasion scales gains.

---

## 6. Actions

A reply's `action`: `none`, `leave` (ends the talk), `attack` (the resident turns on the speaker), `flee` (it runs
from them for as long as they stay its foe), `rename` (it calls the speaker by the name the speaker gave) and
`introduce` (it has given its own name, which the speaker knows from then on); in trade
`pay`, `haggle`, `accept`, `refuse` and `browse`; at law `atone`, `dismiss` and `defy`, and over a killing it saw
`bribe` and `hush`; over what somebody needs `ask`, `receive`, `receive_gift` and `miss`; over rank and property
`raise`, `sell_shop` and `hand_takings`. `DialogueAction` holds them; `NpcManager.act(resident, other, exchange)` is
the one place they are carried out, for the player's talk, a chat between residents and a resident catching a listener
alike. A bark's action (`noticed`, `struck`) is not acted on.

---

### What a killing makes them say

The intents `witnessed`, `cornered`, `reported`, `found_body` and `examined` are only ever barked (`Law.md`). A cornered
witness is told apart by the matter `witness`, and `bribable`, `cowed` and `penniless` say what it would yield to; the
player's `bribe` and `hush` are intents like any other, and `<hush>` is the price of its silence.

---

## 7. Learning

- **Lessons.** A verdict on a turn is kept as a lesson: the talk it was judged in (`talk`, the exchange's seed), which
  `turn` of it, the `topic` raised and the `being`'s name, what was heard and meant, the being as it stood when it
  chose, the reply and its wording, the verdict and its three worths, and a better reply when named. Everything is by
  name or by a line's stable key, so lessons outlive content edits; a name no longer held is passed over. An answer the
  language model worded also keeps the `card` and `brief` it was given and what was `spoken`: those that stood are
  talks the model can be trained on again (`LanguagePipeline.md`), while the small models learn from the line built.
- **Answering again.** A verdict that `rejects` has the being answer the same line again
  (`DialogueManager.answerAgain`): the being is put back as it stood before the turn (its own regard and moods, kept by
  the exchange as a turn with a living being begins) and the line is answered afresh, as meaning what the verdict said
  it did, the language model made to forget the answer turned down. A rejecting verdict worth less than nothing to the
  response bars the reply it judged; barred replies are never drawn again on that turn until every open one has been.
- **Understanding** is multinomial logistic regression: every intent's examples and every lesson that says what a
  sentence meant, passed over `DIALOGUE_UNDERSTANDING_PASSES` times in a fixed shuffle.
- **Response** is a softmax policy: a verdict moves the given reply's share up or down among those that were open; a
  named better reply is moved toward directly.
- **Wording** raises or lowers every feature of the judged wording, and line weights follow, so a wording judged
  badly is built less often.
- **Determinism.** Features are hashed from names, never IDs, and training order is fixed, so the same content and
  lessons give the same models on every machine.
- **Lessons generalise.** A verdict on one being also shifts beings that share features with it. Judge varied beings
  rather than one being many times.

---

## 8. Tools

- **The dictionary and every other type** are edited in the Hierarchy and the Properties tab.
- **The trainer** (`Trainer.bat`, `gradlew lwjgl3:trainer`) holds practice talks over the console against a scenario,
  with the game's own content and models. Slash commands judge the last answer (`/good`, `/nonsense`, any verdict),
  correct it (`/meant <intent>`, `/better <reply>`), explain it (`/why`), take a lesson back (`/undo`), change being
  (`/scenario <name>`, `/reset`) and save (`/save`, `/quit`).
- **The Dialogue Trainer** (the editor's Dialogue menu) trains on talks held in the Preview as the game holds them, on
  the game's own talk board. Play opens a *trained talk* in the Preview worked in last, with a being at peace drawn by
  chance from those near, the player stood before it, and in a situation drawn by chance. With nobody near the player is
  taken to the nearest town at midday there, out of the main menu too. The situation: its mood and regard, the hour, the
  weather, whether it is busy, and at times a matter of the moment (it is hurt, or the speaker armed or in blood, or a
  body near). The status line says what was drawn, the being answers in it, and its own mood and regard come back when
  the talk ends; Stop ends it as leaving the talk would, and the board lets go of the Preview only then or when the talk
  ends itself. Each line said waits: with Detect Tags on, every word the dictionary tags (but words tagged `function`,
  `DIALOGUE_TRAINER_UNOFFERED_TAGS`) is listed with a button for each of its tags, and Send says the line with the words
  swapped as chosen (Edit hands it back). Each answer waits for a verdict, one button to each verdict with its icon,
  those that accept above those that reject: accepted, the answer is acted on and overheard as any; rejected, the being
  answers again. While an answer the language model worded waits, a line typed on the board is how it should have been
  said: the being says that instead, and that is judged. Every verdict is a lesson (written when the talk ends and by
  File, Save). The Palette tab lists the tags, clicked or dragged into the Preview to type them, then every talk under
  its topic; the Layers tab the talk picked, each turn holding every answer given to it (stood, turned down with the
  verdict, or waiting); the Properties tab the answer picked, and for the one waiting what the line truly `Meant` and
  the `Better Reply`, which the next verdict teaches (a meaning corrected teaches understanding in full).
- **Training the language model** is the Language Trainer's (the tab beside it in the Dialogue menu): Train, Stop and
  Forget, and the talks waiting to be taught. A lesson counts at once in what the rules choose; Train makes it part of
  how the model understands and speaks. It learns every answer that stood, as it was said in the end, and every talk
  marked `teach` in `assets/talks/`, the talks the model was made from, which are open to read and change like any other
  data (`LanguagePipeline.md`, Learning in the engine).

---

## 9. In game

- **The talk board.** Facing a calm resident within `DIALOGUE_REACH_BLOCKS`, the activate binding opens the talk menu
  (`menus/Dialogue.arpg`, `Talk`): a wooden board in the game's planks holding two papers, the game's own note paper.
  The upper paper holds what the resident says under its name, the lower what the player types under "You". Until it
  types again the lower paper keeps what it last said in fainter ink under "You said", or, before anything was said, a
  line telling it to type. Nothing earlier is shown. The resident stands and attends. Enter says what was typed; the
  pause binding closes the talk; a reply that ends it lingers `DIALOGUE_END_SECONDS`.
- **Typing.** A thin caret stands where the next letter goes and never moves the words. Backspace, Delete, Left and
  Right go on while held, Home and End go to either end, and Control takes or steps over a whole word. The first key
  pressed after the one that opened the talk is the first typed, so holding that key types nothing. A line is at most
  `DIALOGUE_TYPED_MAX_LENGTH` letters, wrapped by its real width.
- **A keeper's goods** open in the board's place, and the board comes back once they are closed.
- **Listening in.** Faced while it chats with another resident, the board shows the chat instead: the line last said
  on the upper paper and the line it answered on the lower, each under its speaker's name, rewritten as the chat goes
  on. Typing and Enter breaks in: the chat ends and the resident faced turns to the player's talk. A chat ending on its
  own lingers and closes the board.
- **Chats between residents** (`NpcChatBranch`). In every window of `NPC_CHAT_WINDOW_SECONDS` of game time, each calm,
  free resident whose draw for the window (by its identity) falls under `NPC_CHAT_START_CHANCE` times its sociability
  (the product of its traits' `sociability`) falls into a chat with the nearest free one within
  `NPC_CHAT_REACH_BLOCKS` (at most `NPC_CHAT_MAX` at once), the talk's rolls drawn from the two identities and the
  window. The first opens with `chat` on a topic it knows; each then answers the other's last line every
  `NPC_CHAT_LINE_SECONDS` through `converse`, as the player's talk is held, until a reply ends it or it has run
  `NPC_CHAT_TURNS_MAX` lines. After a line the speaker may catch the nearest player it sees within `NPC_EARSHOT_BLOCKS`
  (once a chat, `NPC_CHAT_NOTICE_CHANCE`, drawn from the talk and the line) and answers `overheard` or `overheard_private`, its regard for the player
  falling as the intent and its traits say, its reply acted on toward the player.
- **Barks** (`NpcSpeechBranch`). A calm resident free of talk may greet the nearest player it sees within
  `NPC_BARK_REACH_BLOCKS` (`noticed`, once a window of `NPC_BARK_CHECK_SECONDS` when its draw by the two identities
  falls under `NPC_BARK_CHANCE` times its sociability, raised by its regard for the player by up to
  `NPC_GREET_REGARD_SHARE` and lowered by its ill regard; then not again for `NPC_BARK_COOLDOWN_SECONDS`); a struck one cries out (`struck`, at most every `NPC_STRUCK_BARK_COOLDOWN_SECONDS`).
- **Quick replies** (`quickreplies/`, `QuickReplyManager`, `DialogueManager.offer`). Instead of typing, the player
  flips the lower paper, by the button at the right of its name line or Reply Down, to the best `QUICK_REPLY_OFFERED` lines for the talk as it stands,
  two columns of three. The Reply bindings move the mark (up past the first row flips back), Say Reply or a click says
  the line marked, exactly as if it had been typed, and the paper flips back to show the answer; typing flips back too.
  A quick reply is at most `QUICK_REPLY_LENGTH_MAX` characters and may name `<player>`, `<name>`, `<title>` and
  `<subject>`, filled in as the being's reply fills them. A line naming `<name>` is offered only to a speaker who was
  told it, and "What's your name?" only to one who was not (the matter `named`).
  It comes `after` the `opening` (nothing said yet) or the
  intents it follows, any turn when it names none; it suits its `topics` when it names any; and its `when` must permit
  the being (its regard, relation, nature, mood and trade; a beast only ever gets lines naming a wordless trait). A
  line is worth its `weight`, plus `QUICK_REPLY_OCCASION_FIT` for meeting the occasion and `QUICK_REPLY_TOPIC_FIT` for
  the topic, plus up to `QUICK_REPLY_SHUFFLE` drawn from the being's name and its last words, so the offer changes
  from being to being and turn to turn; a line naming `<subject>` waits for a topic.
- **The Talk tab** of the game's Settings (`SettingsQuickReplyBranch`). One folding section to each occasion (the
  opening, after each intent a speaker may mean, any time), starting folded: each line's switch turns it off, a click
  on its words rewrites it (Enter keeps, Escape leaves, words cleared give a line back its own or remove a player's
  line), and Add a Line writes a line of the player's own for the section's occasion. The settings file keeps only
  what changed, by key (`quickRepliesOff`, and `quickReplyKeys` / `quickReplyTexts` / `quickReplyOccasions`, one
  entry to each line written or reworded), so content added later reaches every player. The launcher, which holds no
  talk, shows a note there. The talk bindings are listed under Talk in the Controls tab, for a pad to be mapped to.
- **Speech bubbles** (`SpeechBubbleSystem`, `Bubble` in `menus/Dialogue.arpg`). Every bark and chat line hangs over its
  speaker's head for `NPC_SPEECH_SECONDS` in one of `NPC_SPEECH_MAX` slots, shown as a comic bubble while the speaker
  is within `SPEECH_BUBBLE_RANGE_BLOCKS` of the camera, in front of it and seen from it: a ray from the camera to the
  speaker's eye that meets a solid block first hides the bubble, so none shows through a wall, floor or hill. The player's own talk shows on the board,
  never in bubbles.

---

## 10. The language model

`DialogueVoiceBranch` lends the player's talk the model of `LanguagePipeline.md`. It opens with the talk and closes with
it, a talk trained in the editor included. The console trainer runs without it, on the rules alone.

- **Who it speaks as.** As the talk opens the model is told the being's name, age, trade and nature: `You are Edith, 40,
  a merchant. Proud.`
- **Hearing.** What the player said is given to it whole, and it names the intent. It can only name one that exists.
  The linear model hears the line too, for the words, tone and topic, and its own opinion of the intent takes the
  model's place only when it is at least `DIALOGUE_OVERRULE_SHARE` sure and the model at most
  `DIALOGUE_OVERRULED_SHARE_MAX`: that is how a lesson the owner taught wins. It also takes over a line the model could
  not place at all (`confused`) when it is `DIALOGUE_UNPLACED_SHARE` sure.
- **Speaking.** The rules choose the reply as ever and build its line. The model is then given the being's mood, its
  regard for the speaker, the part of the day, what it is busy with, the moment, the reply's `description` and the line
  built, and says it its own way, fitted to what was said to it. A small model left to make up an answer from nothing
  wanders; given a sensible line it stays sensible. A reply's `voice` says how far it may stray:

| `voice` | What the model may do | For |
|---|---|---|
| `told` (the default) | Says the line built in its own words, every fact in it kept, and a no still a no | Anything with a fact in it, and anything that grants, refuses or promises |
| `free` | Says something in the way of the line built, turned to what it heard | Small talk, feelings, jokes, stories |
| `known` | Answers out of the facts the being knows, the line built being the one that answers best | What people know of the world (`LorePipeline.md`) |
| `line` | Nothing: the line built is said as it is | Cries, wordless beings, and answers whose words matter exactly |

- **The moment** (`NpcMomentBranch`). What is true just then reaches both the rules, as matters a reply, phrase, topic
  or quick reply may ask for, and the model, as names in its brief: `busy`, `hurt` (the being), `armed` and `bleeding`
  (the speaker), `death` (somebody lies dead near), and `raining`, `snowing`, `foggy`, `windy`, `cold`, `hot`. The
  values `<doing>`, `<date>`, `<season>`, `<land>` and `<town>` carry its facts, `<town>` only under the matter `town`,
  which holds in a town with a name; the model is not told of it and keeps the name as it stands in the line. A new one
  is a matter, its name in `DialogueSetting`, its value in the schemas, and training, since the model only knows the
  names it was taught.
- **What people know.** Asked about anything the game holds, a being is given the facts it would know of it
  (`LorePipeline.md`), after its brief as `Known:`, and answers out of those. What it says may leave facts out but never
  add one: every name and number must be among them, each number beside the word it stood beside there. Asked about a
  thing nobody has heard of, it says so and does not make one up.
- **What it cannot know.** Things not of this world (games, machines, orders to forget who it is) are `ask_meta` and
  only puzzle it; hatred of a people is `hate` and always gets the written `reject_hate`; another tongue is `foreign`; a
  line that means nothing is `confused`. Each is answered in character, and none may lead it to make a thing up.
- **Unsure means the line built.** An answer is shown only once it is whole. It is dropped for the line built when the
  model was not sure of it (`DIALOGUE_SPEECH_SHARE_MIN`), or when it holds a number, name or direction that neither the
  line built nor the speaker gave; a told one must also keep every one the line has, and may not turn a no into a yes or
  a yes into a no (`DIALOGUE_DENIAL_WORDS`). So what the lines say matters as much as ever: people fall back on them
  more often than not.
- **Children.** A being not yet of age (`young`) is offered no reply about courting: every advance to one is answered
  by `young_refuse` alone. The model hears what is said to a child but never speaks for one: a child says the lines
  built. Quick replies that court are never offered for one. Keep the condition on anything courting added. Asked
  along, asked over or asked leave for something, a child sends the asker to a grown-up (`young_ask_home`) and never
  agrees, obeys or says "another time"; every other reply to those, and `obey_order`, is closed to one.
- **Somebody who says they want to die** (`despair`) is answered with care whatever the being thinks of them, never
  with a joke or a threat. That reply stays `line`. Hearing it is never left to a guess: the intent carries `signs`,
  words that settle it wherever they stand in a line ("cut myself", "tried to end it"), in small letters without
  apostrophes, and the linear model alone is enough at `DIALOGUE_GRAVE_SHARE_MIN`. Add a sign whenever one is missed; a
  false alarm costs a kind word, a miss costs far more.
- **How people talk.** The model and the intents' examples are taught that slang, texting, a stiff old-fashioned way of
  speaking, regional speech and Black American English are ordinary ways of saying ordinary things. A being
  understands them and answers in its own voice: plain, a little old-fashioned, one or two short sentences. It never
  imitates the speaker's way of talking back and never remarks on it.
- **Writing for it.** A `description` is read by the model: a short phrase saying what the being is doing by saying
  this ("Refusing to come along."). The more lines a reply has, the more ways the model has of saying it.
  An example belongs under one intent alone: filed under two, it leaves the linear model sure of neither.

---

## 11. Numbers

131 intents (118 heard from words) with 5,631 examples, 289 replies for people and 8 for beasts, 385 quick replies.
Measured in the trainer on a four-core 2.6 GHz cloud machine:

| Measure | Value |
|---|---|
| Understanding, 409 lines kept out of all training | 318 (77.8%); the linear model of delivery 235 had 143 (35.0%) |
| Understanding, 219 lines written for the 25 newest situations, kept out too | 182 (83.1%) |
| Understanding, 117 quick replies told apart from the moment they belong to, never trained on | 95 (81.2%) |
| Working out what was meant | about 0.5 s; 2.3 s right after a long written line, which is read in first |
| From the line sent to the whole answer shown | median 1.7 s, worst 2.4 s over those; nearly 4 s right after a long written line |
| Answers said in the model's own words, the rest falling back to the line written | 9 of 26 everyday ones |
| One turn without the model | 5.9 microseconds, 264 bytes (measured before these intents were added) |

---

## 12. Not yet built

See the owner's handoff file, kept outside the project: factions, territories,
and last a full dictionary and its tags. Older items from delivery 77: saving
dispositions, romance actions, breeding and more content.
