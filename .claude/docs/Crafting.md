# Crafting

The crafting framework: what exists, the data it reads and what is still the owner's to decide. `.claude/CLAUDE.md`
still applies in full.

---

## What exists

- **Recipes are data** (`assets/recipes/<path>.arpg`, the `Recipes` schema, listed in the Hierarchy). One that makes a
  thing is in `CraftingPipeline.md`; one that opens options at a table has a `display_name`, the `station` it belongs to
  (the name of an item that is a station, such as `furniture/Furniture/draftingTable`), the `section` it is listed
  under, the station options it `unlocks`, and the `requirements` that unlock it, written exactly as a profession's
  (groups whose `all` list must hold at once: level, morality, trade, skill, deed count, profession, grant, discoveries
  under a path).
- **`CraftingPipeline`** (`craftingpipeline/`) creates `RecipeManager` (palette, loaded in `awake()`, recipes indexed
  by station and by every option they unlock) and `CraftingManager`, the one place an unlock is answered:
  `isUnlocked(entity, recipe)` (through `ProgressionManager.meetsRequirements`, the same reading a profession's
  requirements take), `isLocked(entity, unlockName)` and `describeLock(unlockName)` (the requirements in words,
  through `ProgressionManager.describeRequirements`, the one wording the character page also uses).
- **An option no recipe names is open to all**, so the game plays whole before any recipe is written; nothing is
  locked for no being (the editor's tables). A station may name a discovery to fall back on instead
  (`isLocked(entity, unlockName, discoveryName)`, `describeLock(unlockName, discoveryName)`): the option then opens
  once the being has found anything at or under that path, while recipes, where any name the option, always decide.
  It is the rule for structures: a construct's option opens when the construct is discovered (walked into), and a
  recipe can ask for more, as a great castle asks for many of its rooms (`discovered`, `name: layout/Castle`,
  `count: 6`) or a talk with an architect (any path such a talk records). See `.claude/docs/ProgressionPipeline.md`
  for how discoveries are recorded. The builder's bench offers a construct by its own unlock,
  `structure/build/<construct>` behind `construct/<construct>` (a castle's or a dungeon's pieces each discovered as the
  player walks them), and always offers the player's own kept structures.
- **The drafting table is locked through it.** Every option of the table is named
  `shipwright/<tool>/<option>` (`ShipwrightManager.getOptionUnlockName`): the tool's lower-case name (`deck`, `walls`,
  `openings`, `stairs`, `furniture`, `styles`, `masts`), then the option's enum name, the helm, capstan or console, a
  drive, a furnishing table's name, a style's name or `mast`. In the game a locked option is refused where it would be
  set down, the ghost says why ("Locked: needs ..."), and a locked style is refused when picked.
- **Blueprints unlock designs.** A blueprint paper (an item with `"blueprint"`) read by the player copies its design
  into their library, where the table it belongs to opens it. Papers are bought at a draughtsman's or found
  (`Shop.md`).
- **Every drafting table shares one core** (`craftingpipeline/drafting`): `DraftBlueprintStruct` (what a table draws:
  a whole `copy`, `set`, the shown name) and `DraftSessionInstance` (the crafter, blueprint, saved name, history,
  stroke, cursor, placement problem, status, name typed and sheet pixels), which each table's session extends with its
  own tools (`ShipwrightSessionInstance`, `ConstructDraftSessionInstance`); both keep their files through
  `DraftStorage` and name them through `DraftNameUtility`. The operations they share are
  `CraftingManager`'s (`DraftingBranch`: `undoDraft`, `redoDraft`, `renameDraft`); each table then builds what
  changed its own way, and each table's screen leaves through `DraftLeave` and, in the editor, writes the game's
  assets through a `DraftAssetWriter` its tab sets. Never give a table history, a cursor or naming of its own.
- **Examples** in `recipes/shipwright/`, to edit or delete freely: `Motors` (console, inboard and outboard motors at
  Seafaring 10), `AirShips` (fan, envelope, landing gear and ramp at 30), `StarShips` (thruster,
  gravity drive, life support, shield and navigation table at 60) and `SpaceLasers` (the laser turret at 75).

## Making things (step 2, metal and wood)

- **Seven stations** for them, items like any furniture (`items/workshop/Stations`): sawhorse, workbench, furnace,
  forge, anvil, water trough, grindstone. Sold by the smith and the general store, and standing in every smithy.
- **By hand in the world:** a material in hand is laid on a station with Interact; a blow with the right tool works what
  lies there; bare hands take it back. The line under the crosshair says what it is becoming and the one thing to do
  next.
- **By hand close up:** Interact opens a station as a chest is opened. Materials are dragged onto it, then the tool is
  dragged across the piece, or the bare cursor held on it with the tool in hand or in the pack.
- **From the menu:** the list down the side holds what can be made now, then what is missing something, then what is not
  known yet and what it takes to learn. Make has the character work it through at a steady beat; By Hand lays it ready
  and leaves the strokes to the player; the two can be changed over halfway, and Stop gives back whatever was spent.
- **The piece shows how far it is:** ingot, bar, rod, blade; boards, frame, body. A hot one glows and cools in a minute;
  struck cold it goes back to the fire. Sparks, sawdust, smoke, steam and sound come with each stroke.
- **A furnace starts by itself** once what lies in it makes something: any ore gives the metal it holds, by weight, so
  one rule covers every ore there is or will be. Charcoal comes from wood burned in it alone.
- **How good it comes out:** at its maker's level; the trade's level and clean strokes (struck while it glows brightly,
  or in an even rhythm) make a rarer tier likelier. What the menu does by itself is plain work, and careful hands do
  better. The parts of a sword or an axe are picked in the menu among those the trade has reached.
- **Repair** takes up to half the materials, by how worn the thing is; **Take Apart** gives half back, rounded down, and
  is only ever done when asked for.
- **Metals:** iron, silver, gold and copper, tin, zinc, lead, nickel, cobalt, bismuth, antimony, titanium, tungsten,
  platinum, uranium, chromium, manganese, magnesium, aluminium, molybdenum and brass, from the ores already in the
  ground.
- **Recipes** for them (103): planks of all 22 trees, the metals, eight tools, nails, weapons, metal armor, 33 pieces of
  furniture and the stations themselves. Seven of the finer ones also need their paper, bought or found.
- **The Blacksmith** opens by selling ten things of one's own making, a shop and Smithing 15.

## Cloth, leather, food, draughts and jewelry (step 5)

- **Six more stations:** loom, sewing table, tanning rack, cooking hearth, alchemy table and jeweler's bench, sold at
  the general store, the outfitter's and the smith's, or made. The kitchen fire of a furnished house is mostly the
  hearth, and where its desk would stand there may be a sewing table or a loom. Work goes on at the older stations where
  it belongs there: cloth is dyed at the water trough, grain milled at the grindstone, dough kneaded at the workbench,
  glass blown at the furnace.
- **Gathering.** Use with a bare hand, or anything but gear in it, takes what grows in a tall plant: flax, wild grain
  and straw, yarrow, snowbell, heather, moonbloom, clover, lichen, brambleberries, mushrooms. It leaves the plant cut
  short, and there is nothing more to take until it has grown back. What a covering gives is its loot table.
- **Cloth:** flax to thread to linen or sailcloth, fleece to yarn to wool cloth, berries to dye it crimson. **Leather:**
  a raw hide scraped, then tanned with acorns, cones or pods and a flask of water. There are no animals yet, so hides,
  fleece and tallow come from shops and chests alone.
- **Clothes, leather armor and bags** are cut with the knife and sewn with the needle at the sewing table. Everything
  step 2 left out for want of cloth, glass or paper is made now, with books, paper, torches, bowls, buckets and the
  like.
- **Food and drink.** Use eats or drinks what is held, wherever Use would do nothing else; Walk and Use sets it down. It
  gives health back slowly, wounded or not, and some of it lends warmth, cooling, quicker healing or a readier tongue
  for a while. One thing of a kind (meal, snack, drink, draught) works at a time, the last one had. Nobody ever needs to
  eat.
- **Draughts:** health, warming and cooling from the start, swiftness at Alchemy 5, stoneskin at 8 and fortune at 12
  with their papers. Herbs are crushed, then brewed over a flame.
- **Nothing is lost:** an empty flask is filled at any water, and the flask, bottle or bowl comes back when what it held
  is drunk, eaten or used up in making something.
- **Jewelry:** rings of copper, silver and gold are forged and hammered, then finished at the jeweler's bench, where
  rough stones from the ground are cut and set. There is no place on the body for a necklace, so all of it is rings.
- **Recipes** (75, so 178 in all). Six of the finer ones need their paper: expedition pack, captain's chair, captain's
  bed, stoneskin and fortune draughts, diamond ring.
- **Skills:** foraging, sewing, cookery, brewing and jewelcraft, feeding tailoring, cooking, alchemy and the new trade
  jewelry.

## The space age (step 6)

- **Four more stations:** refinery and moulding press (made with Smithing 8, or from the smith), electronics bench and
  air plant (made with Engineering, or from the draughtsman). 20 recipes, so 198 in all; the space suit's needs its
  paper.
- **Aluminium** is smelted from bauxite as any metal is, at Smithing 20. **Plastic:** oil shale refined into pellets,
  pellets pressed into sheets and shells. The shale is the content `rocks/OilShaleSeams`, which lines the grey
  `ShaleSeams` stretches underground; the block `Oil Shale` is taken too, though no world places it. A seam block gives
  one to five pieces and a sheet takes 24 (6 kg), so about eight blocks of seam to a sheet.
- **Electronics:** quartz and charcoal smelt into silicon, silicon is sliced into wafers, a copper ingot drawn into
  wire, and a wafer, wire, tin and a plastic sheet are soldered into circuit boards with the soldering iron.
- **Oxygen:** a tank is filled at an air plant, from ice, or by drawing it out of the air around. Any air holding oxygen
  in any form will do, so Mars has it to give, its air being carbon dioxide; the moon has only its ice.
- **A tank is breathed from** with Use, as food is eaten: fifteen minutes of breath under water, buried, in poisoned air
  or in none. The empty tank comes back.
- **The space suit** is an ordinary set of clothes, a suit and a helmet. Together they seal the body against thin air
  and bear the cold and heat of the moon; breath still comes from a tank, and air that presses too hard, as on Venus,
  still crushes. The suit is worn over everything else, armor included, which goes on counting under it. Below about
  two thirds of its condition it leaks, until it is repaired. Whether there should be a suit at all is the owner's to
  confirm: taking it out is deleting its two items, their recipes, paper, models and textures.
- **Ships want circuit boards** for whatever glows on them: drives, shields, consoles and lasers.
- **Goods for a ship or a home:** moulded chair, metal table, crew bunk and panel lamp.
- **Skills:** plastics and electronics, feeding the new trade engineering.

## Building ships

- **Lay Keel** takes the place of Launch at the drafting table. It marks out a yard in front of the player, within reach
  of deep water for a ship that floats, on open ground for one that flies: the ship stands six blocks up on posts that
  reach down to whatever ground is there. A slope of more than 5 m, solid ground in the way or another vessel refuses
  it, in words.
- **One yard, two ways.** By hand: a hammer swung at the ship fits the next piece after three strokes, from what lies
  within 8 m of her, the player's own chests, pack and hands. From the menu: E on the ship shows the stages, what is
  still needed against what is at hand, and Add Materials, which strikes by itself until it is stopped or something runs
  out. Both go through one stroke, so both cost the same.
- **Pieces and stages.** A finished ship is cut into pieces of about one load each, fitted from the bottom up, stage by
  stage: keel, ribs, planking, decks, masts, sails and fittings for a ship; keel, ribs, planking, cabin, balloon,
  engines for an airship; metal frame, skin, decks, machines, ramp and landing gear for a spaceship. The stages are data
  (`assets/shipyards/`), one yard to a `VehicleCategory`, and every kind of part belongs to exactly one stage.
- **What it takes** follows what each part looks to be made of (`assets/buildmaterials/`): timber, sailcloth, iron,
  brass, gold, aluminium, plastic, circuit boards, glass, and nails at 2% of what they hold. A piece asks for its share
  of the weight, divided by `SHIPYARD_COST_SHARE` (120). What a log or ingot has over stays in the yard and goes into
  the next piece.
- **Take Down** gives everything back, piece by piece; **Clear the Yard** ends an empty one.
- **Order** brings everything still missing for its worth, a third more and its haulage, a quarter of a day later,
  straight into the yard. No town need be near: a simplification, told to the owner.
- **Launch** stands the finished ship on the nearest deep water, or where she is when she flies. What stood on the
  half-built deck goes with her, and furniture lying near that fits a place she has is set there. She no longer comes
  furnished for nothing.
- **Saved.** Yards and ships stay where they were left (`Save.md`).

## Building houses

- **The builder's bench lays a building out** instead of standing it up: four pegs mark its corners, and the bench says
  what it will take before it is placed. From there it goes up like a ship: a hammer swung at it fits the next piece
  after three strokes, or E opens the same panel, with Add Materials, Order and Take Down.
- **Stages** are data (`assets/constructstages/House.arpg`): foundation, frame, floors and stairs, walls, roof, windows,
  furniture. Whatever a building is drawn with falls into one of them, so every structure, found, bought or drawn at the
  table, can be built without a word more in its file. A stage a building has nothing for is left out.
- **What it takes** follows its blocks: each material says how much of it a whole block takes, and half a block takes
  half. A cabin takes less than one oak and a little plaster, glass and thatch; a great tavern about three oaks. A piece
  of furniture takes a quarter of the weight of the lightest thing that may stand there, in timber.
- **It is done** the moment its last piece is in, and is a building like any other from then on. Until then nobody lives
  in it and no chest in it is filled.
- **Take Down** gives everything back piece by piece, and **Clear the Ground** ends an empty plot. The bench's own Take
  Down and Pick Up give back everything at once, finished or not, for whole items only: what is short of one is lost.
- **Free:** the ground levelled for it, and the footing down to uneven land under its foundation.
- **Saved** as it stands, with what was put in and what is on its way.

## How crafting plays (the owner approved this plan)

Each step is a delivery of its own, in this order:

1. **What things are made of** (built: `UniversePipeline.md`, `made_of`).
2. **Metal and wood** (built: Making things, above): the stations below, by hand and by menu, with recipes for the
   weapons, tools, metal armor and furniture there are, repair and taking apart. The Blacksmith profession opens with
   it.
3. **The shipyard** (built: Building ships, above): ships and vehicles built in stages, and saved in the world with
   their cargo.
4. **Houses in stages** (built: Building houses, above), at the builder's bench.
5. **Cloth, leather, cooking, alchemy and jewelry** (built: the section of that name, above).
6. **Space age:** aluminium, plastic, electronics, oxygen from ice and air (built: The space age, above).

The rules:

- **By hand and by menu, one cost and one result**, the way backpacks have both. By hand, materials within reach are
  worked with a tool, and good handwork can come out a better tier. The menu is a list down the side of the same screen:
  what can be made comes first, what is had and needed in pictures, and one Make button.
- **Nearby** is the ground, the player's own chests, then their pack and hands, within 8 metres, taken in that order.
  Never anybody else's property.
- **A job may take several stations**, all within 8 metres of each other: sawhorse (saw), workbench (hammer, knife),
  furnace, forge (tongs), anvil (hammer), water trough (tongs), grindstone. Fire needs oxygen in the air
  (`PlanetAtmosphereStruct`). No bars or timers: glow, sparks and sound say how the work stands.
- **Recipes:** simple ones are known from the start, finer ones come by trade level or from a bought or found paper.
  What is made comes out at its maker's level, trade skill raises the chance of a better tier, and the same stations
  repair for part of the materials and take apart for half of them.
- **Ships and vehicles** ask for a moderate amount: 1 kg of material to every 120 kg the ship weighs, so a galleon takes
  about 40 oaks and a raft one. Launch becomes Lay Keel, at the water's edge or on open ground for flyers; pieces are
  hammered on or added from the menu, and each stage shows (keel, ribs, planking, decks, masts, sails). The player may
  leave and come back, and may order timber to the yard.
- **Houses** at the builder's bench cost materials too, in stages.
