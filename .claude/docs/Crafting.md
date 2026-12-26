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

- **Seven stations**, items like any furniture (`items/workshop/Stations`): sawhorse, workbench, furnace, forge, anvil,
  water trough, grindstone. Sold by the smith and the general store, and standing in every smithy.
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
- **Recipes** (103): planks of all 22 trees, the metals, eight tools, nails, weapons, metal armor, 33 pieces of
  furniture and the stations themselves. Seven of the finer ones also need their paper, bought or found.
- **Left for step 5**, wanting cloth, glass or paper: the captain's chair and bed, bedroll, lantern, candlestick, rug,
  easel and leather armor.
- **The Blacksmith** opens by selling ten things of one's own making, a shop and Smithing 15.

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
- **What it takes** follows what each part looks to be made of (`assets/shipmaterials/`): timber, sailcloth, iron,
  brass, gold, aluminium, plastic, glass, and nails at 2% of what they hold. A piece asks for its share of the weight,
  divided by `SHIPYARD_COST_SHARE` (120). What a log or ingot has over stays in the yard and goes into the next piece.
- **Take Down** gives everything back, piece by piece; **Clear the Yard** ends an empty one.
- **Order** brings everything still missing for its worth, a third more and its haulage, a quarter of a day later,
  straight into the yard. No town need be near: a simplification, told to the owner.
- **Launch** stands the finished ship on the nearest deep water, or where she is when she flies. What stood on the
  half-built deck goes with her, and furniture lying near that fits a place she has is set there. She no longer comes
  furnished for nothing.
- **Saved.** Yards and ships stay where they were left (`Save.md`).

## How crafting plays (the owner approved this plan)

Each step is a delivery of its own, in this order:

1. **What things are made of** (built: `UniversePipeline.md`, `made_of`).
2. **Metal and wood** (built: Making things, above): the stations below, by hand and by menu, with recipes for the
   weapons, tools, metal armor and furniture there are, repair and taking apart. The Blacksmith profession opens with
   it.
3. **The shipyard** (built: Building ships, above): ships and vehicles built in stages, and saved in the world with
   their cargo.
4. **Houses in stages**, at the builder's bench.
5. **Cloth, leather, cooking, alchemy and jewelry.**
6. **Space age:** aluminium, plastic, electronics, oxygen from ice and air.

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
