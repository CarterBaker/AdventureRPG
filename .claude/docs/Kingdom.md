# Kingdoms (design)

Who holds the land, and how it shows. What the owner asked for and what was settled; the code is in
`KingdomPipeline.md`. `.claude/CLAUDE.md` still applies in full.

---

## Owner's words

- "Regions however need to be controllable by factions which again need a flag/banner auto assigned, an architecture
  style picked."
- "the region should be like time/location/seed just like people so we don't necesarily get a 10-20-50 years from now..
  things just shift. we could theoretically go back in time and it'd be a different game but all teh math would check
  out."
- "I want capitols to fall and rise I do not care if a player is here or not. the game keeps moving while they are
  away."
- "a ruler should rule these regions."
- "all of it in the math forumlae for seed/time/location + player offsets ofcourse, everything should follow that rule."

## Rules

- **Worked out, never saved.** Who holds a province follows from the place, the day and the universe's seed, each time
  it is asked, as people do. No day is walked through to reach another, so any day can be asked for in any order, and
  going back gives what was there. What a player does to it will be an offset on top, and only that is saved.
- **Two seeds.** The ground kingdoms are fought over (provinces, seats, castles) is the world's. What happens on it
  (who wins, houses, names, arms) is the universe's, so another universe has another history on the same ground.
- **Land is held by the province** (`Place.md`): about 16 km across, its border on the coast where one is near.
- **A kingdom rises from a seat of power,** the province worth most in its neighbourhood by what people can live on
  there. It holds what its might reaches: might swells and sinks over lifetimes, sea and hills cost it more than
  plains. Where nobody is strong enough the land is free.
- **Land changes hands in wars,** one part of the world at a time, every few years, its provinces falling one after
  another. A kingdom that no longer holds its own capital is gone.
- **Every settled province has a castle or a keep** and somebody in it. The crown sits only in a capital. Everywhere
  else a lord holds the seat and answers to the crown, and a king who falls is the lord of what was the capital, the
  same person in the same castle.
- **Houses.** A kingdom keeps its name; the house that rules it lasts about 120 years, and a new house brings new arms.
- **Arms** keep to the rule of tincture: metal (gold, white) never on metal, color never on color. Free land bears arms
  of its own.
- **Whole lists are data:** tinctures, divisions and charges in `assets/heraldries/`, the word Kingdom in
  `assets/namings/kingdoms/`.

## How it shows

- **Banners** on castles, keeps, gatehouses and wall towers bear the arms of whoever holds the land. A banner anyone
  stands shows them too.
- **Guards and captains** wear a coat of plates halved in the two colors of the arms, captains, lords and kings a cloak
  in the first, and a shield is painted in the first.
- **The title** says the kingdom under the place as a player comes into it.
- **The world map** (editor) colors land by its holder and draws the borders (the Kingdoms layer), and its read-out
  names the holder.
- **People** asked who rules name the crown, the kingdom, the lord and the way to the castle, as far as each applies.

## Measured on TerraArcana

6,144 provinces, 2,785 of them on land, 179 seats of power and about 120 kingdoms at a time. Kingdoms hold about three
quarters of the land, 10 provinces to a middling one and about 110 to the largest. About 54 provinces change hands in a
year, each once in 38 years or so.

## What land is worth

- "islands can have regions and be controlled bviously. Though it needs to be inuitive enough that hey rocks are not
  sought after territory."
- Nobody holds the sea. An island is held like any other land, and good ground is taken by whoever can reach it.
- A claim on poor ground must be stronger, so barren land in the middle of a kingdom belongs to it, and a bare rock
  far out belongs to nobody.

## Not built

Ruling (needs, policies, posts), a player's own kingdom, armies and battles to walk into, languages (taught by a
teacher at a university, never by a book), building styles of their own, governments and economies, children succeeding
by name, and resources and harbors in what land is worth. What a battle was and who won belongs to `History.md` once it
has a source beside the written one.
