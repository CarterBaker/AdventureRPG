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

- "then each will have like social classes and governments and economies.. various forms of each."
- "lore itself needs to say things like the economy was good a few years ago here or they took over and now it is poor."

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

## How people live

- **A government** belongs to the house that rules: a new house keeps the last one's or brings another. Six kinds, all
  data: a crown, a council, a league of merchants, a priesthood, a war chief, and free towns where nobody rules. Each
  says who sits in the capital and who in the other seats, what its lands are called, how power passes on, how much tax
  it takes, how hard it punishes what, how strong it is in war and how well people do under it.
- **An economy** is what most people of a province live by: farming, herding, mining, timber, fishing, trade or
  raiding. It is whatever suits the ground and the government best, strayed a little.
- **How well off a province is** runs from nothing to one. It starts from what the land is worth, rises and sinks with
  good and bad years that whole stretches of country share, loses what the tax takes, and is poorer for about five years
  after the land changed hands. Any day can be asked for, as with who holds the land.
- **A class** is what people are born to by their work, or rise to by what they do: nobles, clergy, merchants, soldiers,
  craftsmen, farmers, labourers, outcasts. A title makes anybody a noble, vows make clergy and owning a shop a merchant.
  The higher of work and deeds counts.
- **All three lists are the owner's data** (`governments/`, `economies/`, `socialclasses/`). Which land gets which is
  drawn.

## How it shows

- **Prices, shelves and tills:** a land's own goods are cheap and what it lacks is dear; tax goes on every price; poor
  land has thin shelves, empty tills and higher prices. Rent from land and shops follows too.
- **Fines** are the government's: a league doubles the fine for theft, priests double it for violence, a war chief asks
  a quarter for a brawl.
- **Clothes:** whoever has no dress of its trade dresses by its class and by how well off the land and itself are, from
  barefoot in a linen shirt to a cloak and rings.
- **Rulers** look their part: a chancellor, merchant prince, high priest or chief in the capital, and a lord, governor,
  prior, headman or mayor elsewhere.
- **People** say how times are, what they live by, what the tax is, who decides things and who comes next, grumble or
  rejoice among themselves, and call a noble "my lord" and a merchant "good sir". Classes think a little better or worse
  of each other before they know them.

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

Of the provinces on land (2,785), 894 live by timber, 684 by herding, 678 by farming, 225 by mining, 130 by trade, 106
by raiding and 68 by fishing. 605 stand under a crown, 496 a council, 478 a war chief, 373 a league, 118 priests, and
715 are free. The middle province is 0.46 well off, one in ten below 0.20 and one in ten above 0.72. Taxes take 9
percent in the middle. 240 provinces changed hands in the last five years. A seat changes its government about three
times in a thousand years. What a shop asks for food runs from 0.64 to 1.74 times its usual price across the world.

## What land is worth

- "islands can have regions and be controlled bviously. Though it needs to be inuitive enough that hey rocks are not
  sought after territory."
- Nobody holds the sea. An island is held like any other land, and good ground is taken by whoever can reach it.
- A claim on poor ground must be stronger, so barren land in the middle of a kingdom belongs to it, and a bare rock
  far out belongs to nobody.

## Not built

Ruling (needs, policies, posts), a player's own kingdom, armies and battles to walk into, languages (taught by a teacher
at a university, never by a book), building styles of their own, towns that grow and shrink with their fortunes, classes
deciding where people live, children succeeding by name, and resources and harbors in what land is worth. What a battle
was and who won belongs to `History.md` once it has a source beside the written one.
