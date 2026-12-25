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

- Main reads 231. Delivery 232 (Building content) is built on 231 and waiting to be applied.
- The next delivery is 233, BASE 232.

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

- Sub-voxel models refuse overlapping boxes; check every new model.
- Drawing cells must be non-negative (generated buildings are shifted one block); roof `cells` are an int32 buffer.
- Furniture in drawings is placed by its corner octant; keep a furnishing table's pieces the same footprint.
- `sampleSurface` lays rivers over the land and can plan rivers; routing and other bulk sampling use `sampleLand`.
- `git rm` stages; never stage. Undo with `git reset -q -- <path>`.
- `SyntaxLint` does not check line length; keep every line within 120 columns by hand.
