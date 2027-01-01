# World

The world's game design: constructs, layouts, the drafting table, the builder's bench, storm weathering and time away.
The editor tabs that author them are in `EditorWorld.md`; the shared drafting core in `Crafting.md`.

---

## Constructs and layouts

- **Constructs.** Everything a world stands up from authored blocks is a construct (`assets/constructs/`, Constructs
  schema, `ConstructManager`), of a `type`:
  - `simple` stands whole, scattered by frequency or set on a layout's lot.
  - `partial` is one piece of a whole, placed only by a layout. Its `connectors` (name, `entrance` or `exit`, `socket`,
    `offset`, horizontal `facing`) say what it joins: an exit joins an entrance of the same socket, the joined piece
    turned to face back and stood one block past it (`ConstructPlacementUtility.resolveJoin`).
  - `road` lays no blocks; its `road` (width, weighted surface, shoulder, base, clearance, grade, bridge, tunnel) runs
    along a planned centreline.
  - `tags` are the roles a layout draws it for (`house`, `tavern`, `street`, `road`, `path`...) at its `weight` among
    its type (`ConstructManager.drawConstruct`). A settlement's roads are the road constructs tagged for each kind, one
    per architecture (`resolveRoad`; path falls back to road, road to street). No construct lists, no road types.
  - `architectures` are the building styles a construct occurs in naturally (owner's model): a site draws only the
    constructs listing its architecture, or listing none, so a desert house never stands in a forest nor a tudor house
    in a desert. Each biome names the architectures it grows. The drafting table and a hand placement may stand any
    construct in any architecture.
  - Every whole bare block lies in a slot (`group/place`), so one construct is dressed by any architecture and never
    copied per style; water, air, lava, ores and blocks wearing a covering take none. Every architecture fills every
    slot any construct uses (`foundation_slot`, a road's slots and `dungeon/*`, `canyon/*` included).
  - `parts` are its layers. A part with a `chance` below 1 is laid only at that share of its placements, rolled from the
    world, the construct and its anchor, so one piece differs from place to place and is the same every visit.
- **Drawn constructs.** A construct drawn at the table keeps its `drawing` and is built from it on load
  (`ConstructDrawingBranch`, via `ConstructBuilder`): storeys of `CONSTRUCT_DRAWING_STOREY_OCTANTS` octants, each with
  packed octant cells (across in the low 12 bits, along in the next 12, then a byte of the cell's own: a stair's turn, a
  cell's wear) for `floors`, `walls`, `half_walls`, `railings`, `windows`, `doorways`, `stairs`, `wear`; `roofs`
  (`flat`, `shed`, `gable`, `hip`, a `pitch` in octants per octant, a `turn`, `cells`; gable ends walled); `furniture`.
  Each role's material is named in `materials` (`wall`, `partition`, `window`, `beam`, `stair`, `roof`, `floor`: a whole
  bare block, slotted so any architecture dresses it; a partition falls back to the wall). Walls are one octant thick; a
  wall with open ground beside it faces out to it and one with rooms both sides is a partition, so two-sided materials
  show finish outside and lining inside. A floor is a whole block thick (`CONSTRUCT_DRAWING_FLOOR_OCTANTS`), so its top
  is a block's and homes find floor cells; walls, windows, doorways and stairs are measured from it, and a wall with no
  floor under it reaches down to its storey's foot. A window is one block high and always shows; draw it on whole
  blocks, since one lying across two widens to both. Stairs are three octants wide; doorways are cut as drawn, a door
  three octants wide. The village houses, taverns, farm, smithy, chapel, watchtower, the cabin and the desert buildings
  are drawn constructs (owner's decision: buildings are drawings in thin two-sided parts; fortifications, well, windmill
  and overpasses stay layered). Nothing is required or mirrored; wear crumbles a storey from its name seed, the same
  every build.
- **Layouts.** The shape of every place stood up from constructs (`assets/layouts/`, Layouts schema, `LayoutManager`):
  its `placement` (`free`, grown by free settlement sites, or `placed`, only where a world names it), what it is named
  by (`naming`, `Place.md`), and its `steps`,
  each a `part` run in order with only the keys that part reads and the `odds` it runs at all (owner's decision: one
  formula and one branch per part, variety from data):
  - `center` places its role by `site` (middle, high ground, hillside, waterside, edge); `ring` rings it with a street;
    `spokes` run out from the heart, fanned by `spread_degrees`; `axis` is one main street through; `grid` lays
    crossing streets; `lanes` branch off; `approach` winds from the streets up to a centre set apart; `wall` raises a
    curtain wall with gates and towers; `overpasses` bridge buildings over spokes; `lots` line every street, stepped up
    slopes when `terrace`, the ground round each graded to its floor so every door is walked to from the street;
    `trails` run out to outposts.
  - `dungeon_start`, `dungeon_grow`, `dungeon_end`, `dungeon_cap` stand a start partial, join fill pieces exit to
    entrance up to a count, opening further exits at a chance, lay the end piece at the deepest exit and cap the rest.
    A piece below ground is buried and never drawn from afar.
  - Cities: a province's seat of the second rank is a city, rings and spokes (`City`) or blocks (`GridCity`), about 480
    blocks across in its wall, with the castle in the middle, tenements and shops round it and houses toward the wall.
    Most capitals are cities, and so are most other seats; towns, villages and hamlets lie between them.
  - A building may hold many homes (`dwellings`): a `Tenement` has three storeys of two flats, a `GreatTenement` four, a
    `TallHouse` one flat to a storey, in timber or in sandstone with a roof to walk on. Every flat has its own family.
  - A settlement is a free layout stood up in a world (`SettlementManager`, drawn from the site architecture's
    `layouts`, all when it names none), its roles drawn from the constructs its architecture may draw.
    Styles: Tudor, Fachwerk, Highland (cobblestone and slate), Desert (sandstone, flat roofs and roof terraces), each
    named by the biomes that grow it.
  - `dungeon_passage` lays passages, from the land itself when it comes first and from open exits after, a share of them
    (`chance`) bent round to meet a second exit and close a loop. `dungeon_lots` stands constructs on the places
    passages leave for them (`stand`: `alcove`, `floor`, `chamber`), its leading roles first.
- **Passages (owner's decision).** A dungeon is not only fixed pieces: a construct of type `passage` is laid along a
  winding line as a road is, any length, width and depth, by any layout and from any piece's exit. It is part of the
  dungeon, never of world generation, and is always cut from the ground down: nothing of it stands above the land. Its
  `passage` says what it is, either open to the sky (`cliff`: depth, lean, shelves) or roofed (`roof`: height, a chamber
  at its end, a lining), and what it carries, each optional: a `stream`, `arches` of rock left standing, a `ledge` both
  sides with alcoves hollowed over it, `timber` bridges from ledge to ledge and boardwalks climbing to it.
  - Walls, ledges and caves are cut in the rock the land's own cliffs and river walls are made of (the biome's river
    `wall_block`), so every canyon matches its desert. Natural caves breaking through a wall are walled off.
  - A stream runs in water that never runs dry, down the floor's fall. It is led in from the nearest river or lake its
    `source_reach_blocks` finds and falls over the rim, else it springs from the wall partway up.
- **The canyon trial** (`CanyonTrial`, Desert) is a dungeon laid that way: a gorge some 400 blocks long sinking 42 to 58
  into the ground, a carved gate at its deep end with dungeon halls behind it and the boss's vault at their far end,
  side ravines climbing out to the surface, caves winding off into chambers (some joining two parts of the canyon), a
  wooden village in the alcoves of its ledges (hall, stores, houses), rope-low timber bridges, camps on its floor and
  dens and shrines in its caves. Where the land leaves no room it shifts, turns or shortens to keep to dry ground.
  Natural canyons in the terrain are to be a feature of their own.
  - A hand placement of kind `settlement` names any layout, dungeons included. No settlement types.
- **Roads and rivers.** Spokes, axes, approaches, trails and the roads between settlements are routed over the land,
  round hills and up slopes in switchbacks, tunnelling only where no way round is cheaper; grids, rings and lanes keep
  the shape their part draws. Roads cut into slopes rather than ramp onto them, and a road with no tunnel climbs
  steeper rather than trench through a hill. Bridges marked `arch` are masonry arches between piers. Rivers keep
  draining to the sea; their bends are grown by a meander model within each reach's valley floor.

## The drafting table and the builder's bench

- **The structure drafting table** (`ConstructDraftManager`, `worldpipeline.constructdraftmanager`, on the drafting core
  of `Crafting.md`) is the engine side of the game's table and the editor's Structure Table alike. Storey by storey its
  tools (`ConstructDraftTool`) paint floors, walls, half walls, railings, windows, doorways, roofs (kind, pitch, turn)
  and wear, and set stairs and furniture; a click lays one cell, a drag every cell between. Only the shared unlocks
  (`structure/<tool>`, `structure/furniture/<furnishing>`) are checked. The sheet keeps `CONSTRUCT_DRAFT_BORDER_CELLS`
  clear round the drawing, growing as it is drawn into, and zooms toward the cursor. Structures save as drawn constructs
  to `assets/constructs/drawn/` in the editor (`InfoManager.writeDocument`, `DraftAssetWriter`) and to
  `Saves/Structures/` in the game. The runtime only shows the sheet and forwards input
  (`worldpipeline/constructdraftmanager/StructureTable*System`, `menus/StructureTable.arpg`), opened by an item whose
  `station` is `architect`.
- **The player is in charge in the game:** nothing the game's table lays is random. Authoring tools
  (`ConstructDraftTool.isAuthoring`, Wear so far) are the editor's alone, in its `Authoring` menu; the game's table
  refuses them; furniture always stands. Randomness belongs only to generation (ruins, castles).
- **The builder's bench** (`ConstructSiteBranch`, through `ConstructDraftManager`'s Site methods and a
  `ConstructSiteInstance`; `worldpipeline/constructdraftmanager/StructureBench*System`, `menus/StructureBench.arpg`),
  opened by an item whose `station` is `builder`, is where the player places structures.
  - It surveys the `CONSTRUCT_SITE_BLOCKS` square about the player on the map thread, a texel a block, homed on the
    player's chunk (a globe answers as a torus): ground shaded as the World Map's, water, and every block a settlement,
    road or placed construct takes.
  - It lists the player's kept structures (registered under `saved/` at start and every save,
    `ConstructManager.addSavedConstruct`) and every simple or partial land construct whose `structure/build/<construct>`
    unlock the player holds (open once discovered, `construct/<construct>`), by name. The map is green where the
    chosen one fits at its turn (inside the square, on nothing taken, dry for land, corners and anchor within its slope
    rule or `CONSTRUCT_SITE_MAX_SLOPE_BLOCKS`), red elsewhere.
  - Placing adds a player placement (`WorldManager.addStructurePlacement`, apart from the world's own, saved through
    `SaveManager` to `Saves/Planets/<Planet>/Placements.arpg`), stood up by generation as hand placements are, and
    restreams round it. It is only laid out: it carries a `BuildStoreStruct` and goes up piece by piece from real
    materials (`Crafting.md`, Building houses), and the bench shows what the chosen structure takes. The player's
    structures show blue: Pick Up takes one down to place again (how a structure moves), Take Down only removes it
    (`removeStructurePlacement`); both hand back what it was built of. Settlements and the world's own are never the
    player's to take.
  - A structure may stand inside one of the player's own, kept within its footprint on a storey it holds (Storey
    buttons, `CONSTRUCT_SITE_STOREY_BLOCKS` a storey), its anchor kept in the placement (`y`,
    `WorldPlacementStruct.hasAnchorY`); a structure holding another comes down only once that is gone.
  - A found partial piece builds as its formula does: every open exit of the player's pieces that the chosen piece
    joins by a same-socket entrance (`resolveJoin`, first entrance per exit) is tinted green over the blocks it would
    cover, clear of everything; placing stands it as the join puts it, so a modular house or castle grows piece by
    piece. Nothing is random.

## The world while no player watches

- **Storms and age break settlements' buildings, derived from the weather's own history.** Where the storms of any day
  stood is closed form (`Weather.md`), so the weather over a town on any day is worked out as the sky showed it
  (`WeatherPatternManager.sampleWeatherAt`, its season's pool from `WeatherManager.resolveWeatherInSeason`), once an
  hour for the whole town. Only the topmost block of a column above the ground is worn. In a gusting hour each is
  struck at `STORM_STRIKE_CHANCE` by a drawn share of the weather's `gustMomentum`, breaking when its work reaches the
  block's durability, as a blow does; on any day age takes one at `AGE_STRIKE_CHANCE`, the more durable the more
  seldom. Its piece lies at the foot of the wall. Nothing of it is saved.
- **The same record says when people mend it (owner's rule: the math that says when something breaks says when
  somebody gathers materials or hires a hand).** What falls on a day is seen to on the first day after it, and after a
  drawn wait of up to `STORM_MEND_DELAY_DAYS`, whose working hours are calm, no later than `STORM_MEND_MAX_DAYS`. That
  morning the pieces are picked up, then the material is gathered, and from `STORM_MEND_FROM_HOUR` on the blocks go
  back one after another, by as many hands as the work needs. Who they are is `Population.md`, Mending. Buried
  buildings, placed layouts (dungeons) and worlds without weather lose nothing.
- **Seen or not, it is the same.** A chunk is stamped with the building as the record has it at that moment, and a
  town somebody stays in is brought along block by block as each falls and is mended (`ConstructStormWatchBranch`), so
  whoever lives there stays and one who comes late finds what one who stayed all day has seen happen.
- **Time away is lived, not skipped.** A character's save keeps the day it was last seen and the life it made away
  (`AwayLifeRecordInstance`). Loaded in the main window, `AwayLifeManager.resume` lives out the days since. The land's
  away life (`assets/awaylives/`, AwayLives schema; a biome's `away_life`, or its world's) gives a daily chance of not
  surviving (the character is defeated as it returns) and, by race, stages of days, each standing a construct drawn by
  the character's identity, in place of the last or beside the first (`AwayLifeSiteBranch` finds dry, unclaimed, gentle
  ground as the bench judges it), each a player structure the bench can take down. The character is found at the last
  structure, or at a home of its own with a floor within `AWAY_LIFE_OWNED_HOME_REACH_BLOCKS` that its away life did not
  stand, building nothing. Away at least `set_down_days`, it sets down what its `set_down` slots carry on the
  structure's floor cells (`AwayLifeSetDownBranch`), kept in the world's saves until picked up, the rest handed back.
  Leaving from the pause menu where the land is perilous warns first. Nothing about a camp, cabin or homestead is code.
