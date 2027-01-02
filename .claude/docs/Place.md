# Places, Towns, Oceans, Provinces and their Names (design)

What the owner asked for and what was settled: every stretch of land and water has a name of its own, and the name
shows on the screen as the player comes into it. The code is in `NamingPipeline.md` (making a name) and
`WorldPipeline.md` (Places). `.claude/CLAUDE.md` still applies in full.

---

## Owner's words

- "I want biomes to be exactly like they are." Nothing here changes what a world generates.
- "things like swamps and stuff and hills and mountains and the little regions that spawn inside big ones all need to
  have an auto name assigned, or created/generated from a list of vale of ... forest etc. then prefixes and suffixes."
- "when entering a region it should do the RPG thing where it says it on screen."
- "names themselves may need to be a system."
- "yes towns get names in the same style and the name pops up rpg style same as the rest."
- "all of it in the math forumlae for seed/time/location + player offsets ofcourse, everything should follow that rule."
- "oceans should be named for oceans, should be much larger, though islands can have regions and be controlled [...] you
  sail into my games version of the bermuda triangle or something or teh red sea or whatever it should know."

## What has a name

- **Places** are what the player reads. A stretch of one painted biome is a place, and so is every small biome inside it
  (a fen in a forest, a tor on a moor). Land too wide to be one place is divided into places about 8 km across.
- **Seas** go by the names they were painted with: the Glasswater Sea, the Sea of Lanterns, the Kraken's Gate. A sea
  biome given a `place_naming` is named from the word lists instead, and its water is divided into seas about 130 km
  across, sixteen times as wide as places on land.
- **Oceans** lie around the seas. Each planet has at most one heart a cube face for them, and water belongs to the
  nearest at sea; TerraArcana has four. A sea named from the word lists lies whole in one ocean. A painted sea may be
  wider than that, or lie in several waters, and keeps its name on both sides of an ocean's border. Water that does not
  join up over about 2,000 square kilometres is a lake and part of no ocean.
- **Storied waters** are the few stretches of open sea that sailors tell of ("The Drowned Man's Triangle"), 24 to 56 km
  across, over whatever seas lie there; TerraArcana has ten. A reputation is a name and a border. Nothing happens there
  yet; whatever is to happen asks for the place and its ID.
- **Towns** are every settlement whose layout says what it is named by (`naming`): hamlets, villages, towns, the
  waterside, crypts and canyon trials. A town that grows keeps its name.
- **Provinces** lie underneath: fixed borders about 16 km across, for kingdoms to hold. They follow the coast wherever
  land or water of their own kind is near enough. At sea a province is named for the isles in it ("The Skarn Isles"),
  since the water goes by its sea. Who holds one is not decided here (`PlaceProvinceBranch` knows no ruler).

## Rules

- **Worked out, never saved.** A name and a border come from the world's seed, the painted map and the word lists, so
  the same spot answers the same forever, on any thread, in any order.
- **Repainting the map or changing a word list renames places.** After release, neither may change under a save.
- **One of a kind keeps its name.** A biome without `place_naming` is one place wherever it is painted, called by its
  `display_name`: Mount Aurethys, the Drowned Throne, the painted seas of TerraArcana, Valles Marineris, every band of
  the gas giants.
- **Names repeat far apart,** as real ones do. About one in a thousand borders has the same name on both sides. Use the
  ID to tell two places apart, never the name.
- **A town is named in the tongue of the ground at its centre,** by its world's seed and the cell it stands in, never by
  who lives there. No two neighbouring towns were found with one name.
- **The tongue belongs to the painted biome,** so what lies inside a land is named as its people speak. A province is
  named in the tongue of the ground its heart stands on.
- **Titles above a province are left free.** No province is called a kingdom, an empire, a sultanate, a khanate or a
  principality; kingdoms take those.

## The eight tongues

| Tongue | Where | Sounds like |
|---|---|---|
| Aldermeric | Aldermere, the temperate isles, seas and lakes | Ashbourne, Wakebury, Edith |
| Norren | The frozen north and the cold seas | Skarnhold, Hrimdal, Astrid |
| Sylvan | Thornwyld | Lorloth, Caelwyld |
| Aurelian | Solmara's heartlands | Briganteria, Casteloria |
| Qadiri | The deserts | Sharabad, Hamaran |
| Varskan | The steppe and tundra of Varsk | Krasivna, Gleb |
| Veyan | The warm isles and reefs | Keloroa, Umavanu |
| Astral | Other planets and moons | Latin, as real planetary maps are named |

## The title

- It shows the place, a rule, and beneath it what the place lies in: the place around a town, the land or sea around a
  small place, the province around a wide stretch of land, the ocean around a sea. A province or an ocean crossed inside
  one place is announced alone. Inside a town nothing but the town is announced, and provinces crossed at sea are not.
- **Only what is new is written** ("only the new things when it pops up and always ordered top to bottom [...] we do not
  skip a space between"). A name that stood in its place the last time a title showed is left out, and the ones below it
  move up, so a kingdom is named on entering it and not again while the player stays in it.
- It waits until the player has been in the place 1.5 seconds, runs 6 seconds, and does not repeat a name until the
  player has been gone 8 minutes. At 1.5 metres a second that came to one title about every 8 minutes, and at 5
  metres a second about every 3, over 40 long walks of TerraArcana.
- At sea, at 10 metres a second, a new sea comes about every 45 minutes, with the reefs, wrecks and banks passed over
  between them.
- A town begins where its streets may reach. One that lays no streets, such as a crypt, begins inside its walls and
  passages.
- It never shows in a menu that stops play, in the editor's own tabs, or out in space.
- The third line, smaller, is the kingdom that holds the land (`Kingdom.md`), and stays empty where nobody does
  and on open sea, which is far wider than what any kingdom holds of it.

## People

Asked what place this is, people in a town say the town's name, and its kingdom when it has one (`tell_town`); outside
one they say the kingdom (`tell_realm`), and where nobody rules the land (`tell_place`).

## Not built

Anything happening in storied waters, people who know the names of the places and seas round them, a sound under the
title, and names on the player's own map.
