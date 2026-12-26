# Handoff

The one pick-up file: where the project stands, what comes next, and what is still open. Read `CLAUDE.md` first,
then this file. The engine cleanup (batches 1 to 23, deliveries 217 to 232) is finished; its history is in git. Update
this file before every delivery and send it with the zip.

## Starting a conversation

1. Check the version as `CLAUDE.md` (Version) says, and bring the working tree up to `main`.
2. Take the first item under Next that is not marked done, and talk it through with the owner before building
   anything not already decided.
3. Work as `CLAUDE.md` (Each change) says, deliver, and update this file: mark what was done with its delivery
   number, move anything found to Open findings.

## Deliveries

- 234 (`CharactersToolsBuildings`) is applied: main read 234 when delivery 235 was built on it.
- 235 joins several pieces of work, each with its section below. It replaces an earlier 235 (`BlockBevel`) that held
  only the block bevel and was never applied: if both zips are at hand, run this one.
- **Saves after 235:** a character saved by 234 or earlier is skipped with a logged error and its file left alone, since
  saves now keep the notebook, the professions granted and the honors (`PlayerRestoreBranch.isPlayerValid`). What was
  changed in the world is kept. Recordings made before 235 do not open.

## Recent work (235, block bevel)

- **Blocks have flat faces again.** The owner saw blocks look like cones. Since the bevel was rewritten in mid-September
  (commits `8b00e73aa` and `a861cb5e3`) it curved over a quarter block from every edge, so a one-block cube had no flat
  face; the engine cleanup never changed it (the game of delivery 218 draws the same shape). It now rounds 0.15 m, and
  the row of vertices behind it is slid up to it, so the rest of the face is flat. No vertices were added.
- **Seen in the game:** single blocks, steps, half blocks, inner corners, brick beside stone, and snow lying on them,
  each beside the old bevel. Frame time is the same (medians of about 1.13 s against 1.20 s, software rendering).
- **Left as it was:** the gentle lean and bend of natural blocks is the edge warp (`NATURAL_EDGE_WARP_*` in
  `EngineSetting`, which physics reads too), not the bevel.

## Recent work (235, weather and day and night on every planet)

- **Weather comes from climate and moving storms** (`docs/Weather.md`, `docs/WeatherPipeline.md`), in place of the
  noise image: each planet's wind belts, wet and dry lands and rain shadows are worked out once from its spin, tilt,
  seas and mountains; highs and lows with fronts travel along the belts, worked out from the clock alone; and how
  unsettled and how windy the air is choose among the weathers a biome already had, each keeping its share. The World
  Map, snow, storm damage, wind, temperature and recordings read the same answer. Weather files are unchanged.
- **Season files no longer give a wind direction**; the climate does. The sea's swell comes from one fixed direction
  (`OceanSetting.OCEAN_SWELL_DIRECTION_DEGREES`), since its waves must not turn under the player.
- **Recorder files are version 5** (a take's weather track holds the day it plays); older takes do not open.
- **The World Map's Weather layer** works on every planet and stands where the weather really is, each weather drawn as
  its own clouds, rain, snow, storm or dust (`MapWeatherBranch`, `docs/MapPipeline.md`).
- **Day And Night** follows each planet's own sun.
- **Seen:** TerraArcana, Mars, Jupiter, Venus, Pluto and Neptune on the globe, a new game on TerraArcana and on Mars,
  and snow over a year at 31 places on each: it lies all year at the poles, on TerraArcana's northern and glacier lands
  and on both caps of Mars. **Not seen:** a storm passing over a player from start to end, a recording played back.

## Recent work (235, shops and trade)

- **Shops** (`docs/Shop.md`, `docs/ShopPipeline.md`): real goods in real buildings kept by a household, prices from
  worth, stock, wear and distance, coins as items, a till, haggling as talk, offers for things set down, peddlers, and
  blueprint papers for the drafting table. Owner's choice: real goods plus a price list.
- **Every item has a `value`.** Floor cells leave out every cell a furnishing but a rug stands in.
- **Benchmark base:** generation `ec323de7f4e1d7e5`, meshing `13d59f349b60cf91`. 234 already gave the second: its new
  textures moved every block's tile number on by 121, and the shapes are identical (every record compared). The flight
  starts over the walled town at `WorldSetting.BENCHMARK_FLIGHT_START_*`.
- **Not seen:** the benchmark flight to its end, a desert shop, a peddler, a full till saved.

## Recent work (235, people keep to their schedules)

- **Owner's rule** (`docs/Population.md`): positions and actions are predetermined from seed, time and place, as chunks
  are; near a player the schedule is filled in, gaps included, and followed on screen; player actions are the one
  variable that deviates it; drift is corrected once the player is far enough away; no real simulation, super cheap
  when nearby.
- **How:** `NpcRoutineBranch` answers what a day has a resident do in any window, `NpcJourneyBranch` carries it along
  one leg at a time, `NpcDoorBranch` opens the doors on it. `NpcWanderBranch` is gone. Residents and items come in at
  the new `ITEM_STAND_DATA` stage, further out than they are drawn.
- **The town no longer empties each game hour:** what a storm broke or was mended is laid in block by block
  (`ConstructStormWatchBranch`), never by reloading the chunks.
- **Checked in a tudor town of 233 with a castle:** staying against arriving, from two directions, after a clock jump
  and after a save and load: nobody does anything else, over 98 in 100 stand in the same spot, the rest within a few
  metres. Talk, attack and kill move only those concerned; they rejoin. Nobody jumps.
- **Known, small:** about one leg in 500 finds no way and goes straight through what is between; a group at one
  workplace may stand at other spots of it from visit to visit; after loading into the middle of a town it takes some
  seconds until everybody stands in place.
- **Not seen:** the desert towns, a roamer walking for a whole day, other planets.

## Recent work (235, law and quests)

- **Law** (`docs/Law.md`, `docs/LawPipeline.md`): things have owners, crimes are kept in the world memory with their
  day and place, who has heard is worked out from day and distance, wardens, fines, banishment, stolen goods.
- **Quests** (`docs/Quest.md`, `docs/QuestPipeline.md`): needs are a formula of person, place and day, never saved until
  a player takes one up; landmarks and directions; the notebook, saved with the character.
- **Seen since:** a paid fine ends every pursuit, and crimes, the notebook and the whole character come through a real
  save and load unchanged. **Not seen:** a suspicion talked away, stolen goods sold on, an outlaw's fall ending a need.

## Recent work (235, rank and property)

- **Ranks** (`docs/Rank.md`, `docs/RankPipeline.md`): ranks are data; captains, rulers and priests give them in talk;
  honors and grants are saved with the character. Who rules where is worked out from the castles near a place.
- **Property:** shops bought from their keepers and land claimed with a deed, kept in the world's memory with the day
  their takings were last handed over.
- **The Blacksmith** profession still waits: the owner has yet to decide crafting.
- **Not seen:** a lord ruling from a keep, the desert chapel's priest, ground nobody rules.

## Recent work (235, the canyon trial redone)

- **Owner's words:** the first canyons stood above the ground in odd colors and were not up to standard; they were to be
  deeper, with connected caves, wooden villages in the sides, bridges, natural bridges and streams, laid like roads but
  still a dungeon kept out of world generation. Natural canyons in the terrain come later, as their own feature.
- **Passages** (`docs/World.md`, Passages; `docs/WorldPipeline.md`): a construct type laid along a line and cut from the
  ground down, usable by any layout through `dungeon_passage` and `dungeon_lots`. `CanyonTrial` is a gorge, ravines and
  caves of them with the carved gate, cliff village, camps and dens; `Crypt` gained winding caverns. The 19 old pieces,
  `open_to_sky` and its code are gone. The assets were drawn by an offline generator (not in the repo).
- **Desert biomes have a river `wall_block`**, so canyon and river walls are cut in their own sandstone or granite.
- **Checked:** 110 sites planned, 109 with a full gorge and about a third fed by a real river (the odd one is in Open
  findings). Seen in the game: three canyons on TerraArcana, with the fall, village, bridges, walkways, a camp, the gate
  and cave rooms. **Not seen:** the vault behind the gate, a fight in one, `Crypt` with its caverns, other planets.
- **Benchmark:** generation and meshing checksums are unchanged.

## Recent work (234, building styles and canyons)

- **Architecture gating** (owner's model, `docs/World.md`): a construct lists the `architectures` it occurs in and a
  site draws only those listing its own (or none). Cottage, Longhouse, Townhouse, Tavern and the tudor Overpass are
  Tudor and Highland; Chapel, Farm, Smithy, Watchtower, Well and Windmill are Tudor, Fachwerk and Highland; the
  fachwerk buildings Fachwerk; the desert ones Desert; forts, roads and dungeons list none. The `roles` map and the
  `desert_*` tags are gone. Made without the owner's word, and told: the seven desert versions (Chapel, Farm, Overpass,
  Smithy, Watchtower, Well, Windmill).
- **Slots:** every plain block lies in one and all four architectures fill all 44. Left bare on purpose: air, water,
  lava, ores, and blocks wearing grass or moss.
- **Parts laid by chance:** a part's `chance`, any construct may use it, editable in the Construct Editor's Properties.
- **Found on the walk and fixed:** villages without their inn or smithy (leading roles are now fitted before houses);
  canyon walls standing up out of the ground and canyons cut through lakes; half blocks of ground left hanging over
  canyons, cleared footprints, road shoulders and quarry pits; the texture of every two-sided wall and roof facing east
  or west smeared into lines (`TiledSampling.glsl` read the wrong plane; `BlockBufferSystem` and its UBO are gone);
  walls built inside out beside stairwells and in the chapel, and an open strip around the chapel between its storeys
  (`ConstructDrawingBranch`); 66 drawn windows that never showed, being drawn across two blocks.
- **Benchmark:** the shapes are unchanged: its corpus holds no buildings or canyons, so
  it does not cover them. Places with either generate differently, on purpose.
- **Seen in the game:** villages in all four styles, a desert bridge, a river.

## Recent work (234, characters)

- **New man and woman** on one rig with every finger jointed, mirrored to the last digit; average people by default,
  heroic by the sliders (92 of them, 14 for the nose alone). The body is modelled smooth, without anatomy: the owner
  wants none in the release. The few adult overlay images of earlier deliveries are unchanged and sit behind
  `EntitySetting.APPEARANCE_ADULT_LAYERS_SHOWN`, off.
- **Look:** flat colors, two light tones, drawn eyes. Tattoos, freckles, blemishes, blush, makeup, face, hand and
  muscle lines and beards are images laid over any skin tone.
- **Hair:** 18 styles of strand cards for either body; the long ones hang and swing on springs, resting on the
  shoulders. Gravity acts on a spring only by how far the body leans from the way its hair was modelled.
- **Hats decide the hair** (`feature_swaps`, `docs/CharacterEditorPipeline.md`): each hat names what each style becomes
  beneath it. Hairbands have a slot of their own, which helms take too.
- **Clothes from the start:** a new character wears its template's `outfit`, starts in daylight and somewhere people
  could live, and the creator shows it dressed.
- **Hands close** round what they hold and make fists to fight; five punches and five fist guards. Every humanoid clip
  was redone on the new body.
- **Known, small:** the back of Spiky reads like petals and the Mohawk is large behind; the braid kinks under a coif;
  Pixie shows a gap at one side; a staff is held in one hand.

## Recent work (233, snow and temperature)

- **Snow** (`docs/Snow.md`) is worked out from place, height, season and the last week's weather, never simulated or
  saved. Lasting snow in the arctic, on high peaks and at the poles of Mars and Pluto. Prints, trenches and shovelled
  clearings live in a texture the ground shader sinks to and are **not saved**.
- **Snow shovel, snowballs, Snow blocks that melt** by the warmth where they stand.
- **Temperature:** biomes have their own warmth, air cools with height, full sun adds 15 degrees and any shade takes it
  away. Players bear 2 to 52 degrees undressed, more in clothes with `warmth` and `cooling`. Frost, sweat and flame
  screens; the owner approved their look.
- **Changed for everything:** the sky's light falls slower than the sun's, so shade under a low sun is lighter.
- **Seen in the game:** digging and its piece, picking up and throwing, melting in the desert, both screens, the arctic
  at midsummer, a Mars pole by day, stress in sun against shade. **Not seen:** the puff where a snowball lands, Pluto's
  snow, a residents' town in deep snow, clothes changing the stress by eye.
- **Benchmark base** moved to generation `ec323de7f4e1d7e5` (new blocks and biome fields shift the ids it hashes),
  meshing `eec6086b2a62cf91` until 234 (faces open to the sky are marked for snow). Meshing a chunk takes about 17.4 ms
  against 16.7 before; a flight's median frame is 683.7 ms against 685.0, with no collections (both on one machine
  under the same load).
- **Technique:** depth on terrain is raised in the tessellation stages and prints sink it, as Rise of the Tomb Raider's
  deformable snow does; working the depth out from a climate instead of saving it is this engine's own choice.

## Recent work (234, tools and weapons)

- **Swords, daggers, hatchets, battle axes, pickaxes, shovels, staffs and shields are built from parts** with smooth
  models and real metals, leathers and woods; the owner approved the designs ("Beautiful. Think we are calling that
  good."). Each one found has its own mix, and rarer tiers open finer parts. Code and format: `docs/ItemPipeline.md`;
  editing: `docs/EditorAssets.md`. New kinds and parts are data (`assets/itempatterns/`, `assets/mesh/items/parts/`).
- **Hands:** the pattern's `grip` meets the race's hand anchor with +Z along the handle and an edge toward −X. The off
  hand's anchor must be the main hand's turned half way about the handle, or a one-sided edge points up the arm.
- **Seen in the game:** every kind in both hands, on the ground, one of several lifted, in a pack and in the inventory;
  a look through a save and back; patterns, parts and paint open in the editor. **Not seen:** a being's own weapons in
  a village, a weapon laid on a ship. Weapons and tools have no placement ghost, as before.
- **Saves keep what a character has become:** gear's level, tier, condition and bonuses, and the character's level,
  points, attributes, trades, skills, morality, deeds and professions (`ProgressionArpgBranch`). Checked through a real
  save and load; a character saved before this is refused. Professions granted by the
  world have a flag nothing sets yet: when something does, keep it there too.
- **Reshaping a part:** a blade widened in the Mesh tab, saved, and seen on the sword in the game. With two character
  tabs open the wrong one took Grab, Rotate and Scale and got stuck; `CharacterEditorModeSystem.isWorkedIn` stops it.
- **Repaired on the way:** the mesh tabs refused every model on the item rig since races gained a `species`.

## Recent work (233, editor tools, first half)

- View controls, sculpt brushes (Clay, Grab, Mask), weight heat colors, element picking, Loop Cut, Inset, Bevel, Edge
  Slide, Bridge, typed transforms, and keyboard bone editing with Mirror. Keys are data in
  `shortcuts/CharacterEditor.arpg` and `shortcuts/Tools.arpg`. Meshes can hold hand-set normals (`authored_normals`)
  and name the part each face belongs to (`stamps`, `quad_stamps`); nothing writes parts yet.
- The code guides and the owner's guide (`docs/EditorControls.docx`) for both halves came with the second half.

## Recent work (234, editor tools, second half)

- **A body is made of stamps.** Every face names its part; Body Parts (Tools tab of Mesh and Sculpt) cuts parts into
  stamps and puts stamps back. Aim a stamp at the same part to swap it, or where it is missing to fill the gap. The
  twelve
  Humanoid stamps are cut from the new bodies: save the parts again whenever a body, its rig or its clips change.
- **Animation:** `G` `R` `S` posing with axes and typed numbers, whole-pose key, copy, paste and mirror, ghosts and the
  motion path, stepping between keys.
- **Painting and images:** Ctrl erases, Shift lays a line, Alt picks a colour. **UV Editor:** the whole part shows when
  nothing is selected; `G` `R` `S`. **Hair:** drawing with nothing open starts a groom.
- **World:** placements undo and redo, the selection box works on the globe, Follow and the planners' values are in
  Properties, a position off the world is refused (it crashed).
- **Everywhere:** the last thing a tool said shows whole in the hint bar, typed values replace the old one, a click that
  closes a dialog stays out of the canvas, mouse movement no longer gets lost on a slow frame, panel text no longer
  blinks when a panel refreshes.
- **Seen working in the running editor:** head, arm and torso swaps with undo, saving all parts and updating the body
  from
  them (nothing changes), posing and keying, painting, UV and hair gestures, a new image, placing, turning, deleting and
  undoing in the world. **Not tried by hand:** Shift and Ctrl with the middle button, picking in the flat view, bridging
  loops of different counts, Alt clearing a bone's position or scale, laying a missing part on a cut body.
- **Known and small:** a crowded hint bar runs past its end; the Stamps panel shows one row in a very small dock; the
  Biome Planner's and Ship Viewer's few buttons are still inside their windows; a stamp's mesh reads as raw data in
  Properties; image layers have no blend modes.

## Recent work (234, planets in the editor)

- **Picking a planet no longer crashes.** The map asked for thousands of pictures at once for every planet but
  TerraArcana and ran out of memory (`docs/MapPipeline.md`, Traps). All nine open, in the menu and in a game.
- **No more false red marks** in the Hierarchy: the checker did not know the blocks the game builds from two-sided
  kinds, such as "White Plaster Wall Lined Oak Planks" (`pairs` in a schema, `docs/ARPG.md`). It also refused to save
  the buildings using them.
- **World Map:** opens the planet being played on by itself, follows the player from planet to planet, and zooms out to
  the star system with names, paths and the player; a click on a planet there opens it (`docs/EditorWorld.md`).
- **Globes turn by the ground:** a drag keeps the point pressed under the pointer, the wheel closes on the pointer.
- **Seen in the running editor:** all of it, on TerraArcana, Mars, Jupiter, Saturn and Neptune. A player out in space
  was tried with a stand-in place, not a ship flown there by hand.

## Recent work (233, village fixes)

- A street whose two ends fall in the same routing cell is laid straight (`RoadRouteBranch`); it looped until memory
  ran out.
- A belonging inserted into a home's list no longer leaves the last one marked as held (`NpcLedgerStruct`); it crashed
  the game near towns and left homes without some of their furniture.
- A foundation fills only columns that reach the building's ground layer (`ConstructStampBranch`), so stone no longer
  walls houses in up to their eaves or fills overpasses. Village chunks generate differently, on purpose.

## Recent work (233, the universe)

- **A universe of planets** (`docs/UniversePipeline.md`): `universes/Universe.arpg` holds the star, the one scale for
  every size and distance and the comets; `planets/` holds the solar system, TerraArcana in Earth's place, Pluto and
  its moons. Atoms make particles, particles make atmospheres, a species says what it breathes and bears. Code still
  says "world" for a planet.
- **Maps** are six square faces a planet of any side up to 32768, read in the background, kept only while wanted; a
  small overview stands for the rest. The editor's world tools show the planet picked in the Hierarchy, none by
  default.
- **One clock** a computer (`Saves/Universe.arpg`); each planet has its own seasons. Day and year length are shared.
- **Flight between planets:** a star drive on any ship (`docs/Vehicle.md`, 5a). Flown from TerraArcana to Mars and
  landed, and back. The change of ground took 4 ms on the last crossing, because out in space the old planet's chunks
  and far hills are already let go a few a frame.
- **Benchmark base** moved, for the planets alone, to generation `0828887542e70e93`, meshing `8063acd09669ad1c`: new
  blocks and biomes shift the ids the checksum hashes. Hashed by block and biome name, the corpus is identical to
  232's, at the same speed.
- **Not yet seen on screen:** the comets and meteor showers, and most planets by daylight. Mars and Jupiter were
  walked. Colors of the others may want the owner's eye.
- **Offered to the owner, not decided:** native rocks and soils for the rocky planets (only Metallic Hydrogen and
  Superionic Ice are new), native plants and creatures, moons to land on, saving vehicles (a ship left behind is gone
  when the game closes), longer days on other planets, naming the planet ahead of a ship.

## Recent work (231 and 232)

- **Two-sided blocks:** sided kinds in `blocks/TerraArcanaBlocks.arpg` (`outside`, `inside`, `faces`) expand to one
  `CARDINAL` block per pairing, named `<outside> <Kind> Lined <inside>`; placement orients them; chunk edits save
  orientation.
- **Drawn constructs:** one-octant walls facing open ground, partitions, roofs facing downslope, floors a whole block
  thick (`CONSTRUCT_DRAWING_FLOOR_OCTANTS`), stairs three octants wide. Doors 1.5 by 2.5 blocks; ships use the cabin
  door. Bodies snapped to sixteenths, a human 9/16 by 5/16.
- **Layouts** are steps of `LayoutPart`s, one branch each behind `SettlementStep`: Hamlet, Roadside, Village
  (hillside), Ringed, Waterside, Town, Crypt, CanyonTrial.
- **Paths:** roads routed by `RoadRouteBranch` (bare-land samples only), arched bridges, cut and fill limits;
  rivers' meanders grown by `RiverMeanderUtility`; `PathLineUtility` shared by both.
- **Buildings** redrawn and new, written by an offline generator in the scratchpad (not in the repo): cottage,
  longhouse, townhouse, tavern, watchtower, farm, smithy, chapel, Fachwerk house, burgher's house and inn, cabin, and
  the desert house, courtyard house and tavern. Highland and Desert architectures. Canyon trial passages,
  gate, village, camps and dens in `constructs/canyon/`.

## Next

1. **Crafting for the Blacksmith (owner's call).** Progression's missing systems were built in 235 (shops, the law,
   quests, rank and property, blueprints). Only the Blacksmith profession still cannot be reached: it waits for crafting
   to be designed with the owner.

## Standing decisions

These came out of the cleanup and still hold; the rules themselves are in `CLAUDE.md` and the three always-loaded
files.

- **Testing (owner's decision).** Test what the change needs, never nothing: compile, launch the game and the editor
  once, and run the benchmark before and after where a hot path changed. Keep testing to a minimum otherwise.
- **Bake, but compute terrain (owner's decision).** Noise an image holds without losing quality is baked and read;
  the shape of the terrain, caves and veins is computed from each world's seed. A bake may change generated output;
  that delivery says so and its checksums become the base.
- **Benchmark** (`docs/Build.md`, Benchmark): generation and meshing checksums must not change unless the delivery
  says why. Last flight: 335.8 ms median per frame (cloud container, software rendering, so only allocation and
  collections compare across machines).
- **Kinds are data, formulas are code (owner's decision).** Layout parts, site rules, roof kinds, the two ways a piece
  is carried and the shading models stay code because each is its own formula; everything that only varies by value
  is data.
- **Buildings are drawings** in thin two-sided parts; forts, the well, the windmill and overpasses stay layered.
- **The layout planner keeps its row tables** (`LayoutPlannerNode`, `LayoutPlannerParameter`, `LayoutPlannerRole`):
  they list the format's fields, not content kinds. A schema the planner reads would let a new field appear without
  code; not taken.

## Open findings

- **The follow camera has no collision** and passes through hills, seeing the ground from below. It always has; ask
  the owner before changing it.
- **Storm-worn buildings may never lose a block:** `ConstructStampBranch.weatherRun` and `layRubble` take a cell for
  empty when its block is ID 0, but air is a block with its own ID, so the test never passes. Seen while tracing the
  same mistake in the passages (`ChunkWriteUtility.isFilled` is right). Fixing it changes how every old building looks,
  so ask the owner first.
- **A canyon site with no room** (409101, 59784 on TerraArcana, 1 of 110) grows nothing; the map still marks it.
- **Generation hot spots:** vein richness reads (`WorldGenerationManager.sampleVeinRichness`), probable patch coverage
  (`BiomeFieldUtility.computeScatterCoverage`; a per-thread patch cache is the next step), the cave and vein lattice
  noise (the C kernels' vector noise, a kernel batch of its own), and meshing's sub-cell and vertex colour reads (a
  per-build vertex colour cache).
- **Load-time garbage left:** ARPG file reads, image decoding, river network arrays, the block storage pool's first
  fills.
- **Streaming:** only textures stream. Sounds load on request; the first sound placed in the world at a distance
  brings in distance tiers (the `TextureStreamBranch` pattern).
- **Retained draws:** every static draw uses the retained path; moving things stay per frame. New static draws join
  it.

## Traps learned

- A grid's globe chart is stale from the moment its player is set down elsewhere until the next frame; positions are
  canonical until then (`GridInstance.resolveFrame`).
- Sub-voxel models refuse overlapping boxes; check every new model.
- Drawing cells must be non-negative (generated buildings are shifted one block); roof `cells` are an int32 buffer.
- Furniture in drawings is placed by its corner octant; keep a furnishing table's pieces the same footprint.
- `sampleSurface` lays rivers over the land and can plan rivers; routing and other bulk sampling use `sampleLand`.
- `git rm` stages; never stage. Undo with `git reset -q -- <path>`.
- The development `time month` command moves the calendar on by that many months; it does not set the month.
- A block of snow is checked for melting every 16 seconds at 60 frames a second, so a slow test machine seems to stall.
- `SyntaxLint` does not check line length; keep every line within 120 columns by hand.
