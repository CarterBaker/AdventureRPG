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

- Main read 232 when delivery 233 (`PlanetsSnowTools`) was built on it. It replaces the earlier 233 that held only the
  planets: if both zips are at hand, run this one. It holds four pieces of work: the planets, snow and temperature, the
  first half of the editor tools, and three village fixes.
- The next delivery is 234, BASE 233: the rest of the editor tools, and the characters.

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
  meshing `eec6086b2a62cf91` (faces open to the sky are marked for snow). Meshing a chunk takes about 17.4 ms
  against 16.7 before; a flight's median frame is 683.7 ms against 685.0, with no collections (both on one machine
  under the same load).
- **Technique:** depth on terrain is raised in the tessellation stages and prints sink it, as Rise of the Tomb Raider's
  deformable snow does; working the depth out from a climate instead of saving it is this engine's own choice.

## Recent work (233, editor tools, first half)

- View controls, sculpt brushes (Clay, Grab, Mask), weight heat colors, element picking, Loop Cut, Inset, Bevel, Edge
  Slide, Bridge, typed transforms, and keyboard bone editing with Mirror. Keys are data in
  `shortcuts/CharacterEditor.arpg` and `shortcuts/Tools.arpg`. Meshes can hold hand-set normals (`authored_normals`)
  and name the part each face belongs to (`stamps`, `quad_stamps`); nothing writes parts yet.
- **Next half:** body parts as stamps (cut, swap, update), animation posing keys, UV and painting, panels. The code
  guides and the owner's guide for all of it come with that half.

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
  blocks and biomes shift the ids the checksum hashes. Hashed by block and biome name, the corpus is identical to 232's, at the same speed.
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
  the desert house, courtyard house and tavern. Highland and Desert architectures. Canyon trial pieces in
  `constructs/canyon/` (`open_to_sky`), joined at random like any dungeon.
- **Not yet seen in a world:** nothing from 231 or 232 has been looked at on screen. Walking a village, a desert, a
  highland, a road, a river and a canyon is the first check worth making.

## Next

1. **Architecture gating (owner's model, decided).** An architecture is what dresses a structure: every structure
   lays its blocks through slots, so one structure is built in any style without stored copies. Each biome lists
   the architectures it allows; each structure lists the architectures it occurs in naturally; a site draws only
   structures listing its architecture, so desert houses never stand in a forest and tudor houses never in a
   desert. The drafting table may place any. To do:
   - A structure `architectures` list, and tag pools filtered by the site's architecture
     (`ConstructManager.drawConstruct`; pools are per tag today).
   - Remove delivery 232's architecture `roles` map (`ArchitectureData.resolveTag`, `ARCHITECTURE_KEY_ROLES`, the
     schema field) and the `desert_house` and `desert_tavern` tags: the desert buildings become `house` and `tavern`
     listing Desert; tudor and fachwerk buildings list their own and Highland as the owner wants.
   - Slot the unslotted blocks: away Camp, GardenPlot, LeanTo, SnowShelter, Woodshed; caves MinersCamp,
     SmugglersCove; tudor Well.
   - Every architecture fills every slot a structure uses: `dungeon/*` (none fill it), `canyon/*` (Desert only),
     `path/*`, `road/*`, `street/*` (patchy). Redo the audit by decoding every construct and architecture and
     comparing slots.
   - Desert versions of the shared buildings (chapel, smithy, farm, watchtower, windmill and the rest), listing
     Desert, if the owner wants them.
2. **Progression's missing systems (owner's call, decided).** Deeds other than kills, professions granted by the
   world, and trade practice outside skills have no system to start them (their entry points were removed as having
   no caller: `awardExperience`, `practiceTrade`, `performDeed`, `grantProfession`; the branch logic stays). Shops
   and trade, theft and the law, quests, titles and recruitment were never built; 12 of 21 professions are
   unreachable until then. Also: a shopkeeper reacting to items dropped in their shop, blueprint unlocks for the
   drafting table (a design copied into the player's table library), and the flight benchmark's start moving to a
   settlement. Design each system with the owner, then build.
3. **Canyon variety (offered, not decided):** small random changes inside each piece, pieces that step deeper,
   side exits that climb back to the surface, more piece kinds (slot canyon, natural arch, waterfall pool).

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
