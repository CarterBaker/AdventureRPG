# WorldPipeline

Code guide to `application.bootstrap.worldpipeline`: where everything lives, which method owns each operation, the
data it reads and the traps. `.claude/CLAUDE.md` still applies in full. Batch 4 covered the world, blocks, coverings,
liquids, grids and streaming, ticks and world rendering; batch 5 terrain generation, biomes, cave biomes, rivers and
trees (the map has its own guide, `MapPipeline.md`); settlements and constructs (batch 6) add theirs when cleaned.

---

## What it is

The playable world: the world palette and the active world, the block and covering palettes, the liquid simulation,
the grids that follow each window, the streams that load chunks, megas and distant macro terrain around them, the
per-block-type ticks and the draw submission for all of it. `WorldPipeline` creates its managers in dependency order:
`WorldManager`, `BlockManager`, `CoveringManager` (coverings name block hosts), the cave biome, biome, liquid,
generation, river, construct, draft, road, architecture, layout, settlement, away life and tree managers, then
`GridManager`, `WorldStreamManager`, `WorldTickManager` (after the stream so it sees the frame's wrap state),
`WorldRenderManager` (after the stream so the render queue is current) and `WorldItemManager`.

## Where everything lives

| Folder | Holds |
|---|---|
| `worldmanager/`, `world/` | `WorldManager` (world palette, active world, live hand placements and player structures, virtual worlds), `WorldLoader`, `WorldBuilder` (world PNG, height layer, companion file), `WorldShapeBufferSystem` (world shape UBO); `WorldData`, `WorldHandle`, `WorldShape`, `WorldPlacementKind`, `WorldPlacementStruct`, `WorldEditRegionStruct`, the globe Structs (`GlobeCapStruct`, `GlobeChartStruct`, `GlobeFrameStruct`, `GlobeTexelStruct`) |
| `blockmanager/`, `block/` | `BlockManager` (block palette, geometry type table, storage pool), `BlockLoader`, `BlockBuilder`, `BlockBufferSystem` (face tile and axis mode UBO), `BlockPlacementSystem` (the one entry for block edits); `BlockData`, `BlockHandle`, `BlockRotationType`, `SubBlockShape`, the subchunk palettes (`BlockPaletteHandle`, `BlockTypePaletteHandle`, `SubBlockPaletteHandle`, `LiquidBlockPaletteHandle`), `BlockStoragePoolStruct` |
| `coveringmanager/`, `covering/` | `CoveringManager` (covering palette, all loaded in `awake()`), `CoveringLoader`, `CoveringBuilder`, `CoveringBufferSystem` (covering tile table UBO); `CoveringData`, `CoveringHandle` |
| `liquidmanager/` | `LiquidManager` (flow ticks, wakes, chunk claims), `LiquidFlowBranch`, `LiquidBasinBranch` (still bodies and permanence), `LiquidTideBranch` (re-levels the sea), `LiquidCellStruct`, `LiquidVisitedStruct` |
| `gridmanager/`, `grid/`, `gridslot/` | `GridManager` (grid factory, slot rebuilds, render settings push), `GridBuildSystem`; `GridInstance` (one per window: slots, active chunk, ranges, chart), `GridRangeStruct`, `WaterTargetStruct`; `GridSlotHandle`, `GridSlotDetailLevel` |
| `worldstreammanager/` | `WorldStreamManager`, the one public entry for streaming: grid registry, coordinate tracking, live edit restreams, wrap frames |
| `chunkstreammanager/`, `chunk/`, `subchunk/` | `ChunkStreamManager`, `ChunkQueueManager` (scan, load, assess, unload budgets), one branch per stage (`GenerationBranch`, `BuildBranch`, `MergeBranch`, `RenderBranch`, `BatchBranch`, `AssessmentBranch`, `DumpBranch`, `TreeBuildBranch`, `TreeRenderBranch`, `ItemLoadBranch`, `ItemRenderBranch`), `QueueOperation`, `ChunkQueueItem`; `ChunkInstance`, `ChunkData` (the stage graph), `ChunkDataSyncContainer`, `ChunkDataUtility`, `ChunkNeighborHandle`, `ChunkLockBatchStruct`, `ChunkLockBatchPoolStruct`, `ChunkLockResult`; `SubChunkInstance`, `LiquidFallStruct` |
| `megastreammanager/`, `megachunk/` | `MegaStreamManager`, `MegaQueueManager`, `MegaAssessBranch`, `MegaMergeBranch`, `MegaDumpBranch`, `MegaRenderBranch`, `MegaTreeBuildBranch`, `MegaTreeRenderBranch`, `MegaTreeAsyncContainer`, `MegaQueueOperation`; `MegaChunkInstance`, `MegaData`, `MegaDataSyncContainer`, `MegaDataUtility`, `MegaBatchHandle` |
| `macrostreammanager/`, `macrochunk/` | `MacroStreamManager`, `MacroQueueManager`, `MacroRingBranch`, `MacroBuildBranch` (samples a tile), `MacroCanopyBranch`, `MacroTreeBranch`, `MacroSettlementBranch`, `MacroRenderBranch`, `MacroBuildAsyncContainer`, `MacroQueueOperation`; `MacroChunkInstance`, `MacroWaterInstance`, `MacroDataSyncContainer` |
| `worldtickmanager/` | `WorldTickManager`, `FullTickBranch`, `PartialTickBranch`, `ComplexTickBranch`, `LiquidTickBranch`, `CoverageTickBranch`, `SubChunkRebuildBranch` |
| `worldrendermanager/` | `WorldRenderManager` (GPU entries of every chunk, mega and macro; the two push call sites), `FrustumCullingSystem`, `MacroRenderSystem`, `MacroWaterRenderSystem`, `WorldRenderInstance`, `RenderType` |
| `worldspawn/` | `WorldSpawnPaletteHandle`, `WorldSpawnStruct` (where NPCs live in a subchunk) |
| `worldgenerationmanager/` | `WorldGenerationManager` (per column terrain, per subchunk fill), `CaveCarveBranch` (hollows caves), `CaveDressingBranch` (cave floors, ceilings, speleothems), `CaveLakeBranch`, `CaveRegionBranch` (which cave biome lines a stretch), the async containers (`TerrainColumnAsyncContainer`, `CaveDensityAsyncContainer`, `CaveVolumeAsyncContainer`, `CaveProbeAsyncContainer`, `StillWaterAsyncContainer`), the per-column and per-site Structs (`Terrain*Struct`, `Cave*Struct`, `GenerationCacheStruct`) |
| `biomemanager/`, `biome/` | `BiomeManager` (palette, biome field, revision), `BiomeLoader`, `BiomeBuilder`, `BiomeArpgUtility` (every biome key), `BiomeRebuildBranch` (live rebuild and retire), `BiomeFieldAsyncContainer`, `BiomeChainStruct`; `BiomeData`, `BiomeHandle`, its parsed parts (`Biome*Struct`), the probable biome records (`ProbableBiomeStruct`, `ProbableEdgeStruct`, `ProbablePatchStruct`, `ProbableBiomePlacement`) |
| `cavebiomemanager/`, `cavebiome/` | `CaveBiomeManager`, `CaveBiomeLoader`, `CaveBiomeBuilder`; `CaveBiomeData`, `CaveBiomeHandle`, `CaveSpeleothemStruct` |
| `rivermanager/`, `river/` | `RiverManager` (the one entry for rivers), `RiverNetworkBranch` (drains a world), `RiverPlanBranch` (plans and smooths a reach), `RiverCacheBranch`, `RiverColumnBranch` (measures columns against reaches), the async containers; `RiverNetworkStruct`, `RiverPathStruct` and the query records |
| `treemanager/`, `tree/` | `TreeManager` (species palette, every standing tree, the one way to touch a tree), `TreeLoader`, `TreeBuilder`, `TreeArpgUtility`, `TreeImpostorArpgUtility`, `TreeImpostorGLSLUtility`, one branch per job (`TreePlacementBranch`, `TreeSiteBranch`, `TreeRegistryBranch`, `TreeDetailBranch`, `TreeGrowthBranch`, `TreePlantBranch`, `TreeChopBranch`, `TreeFallBranch`, `TreeSpaceBranch`, `TreeRebuildBranch`, `TreeSpeciesBranch`), the bridges `TreeImpostorRenderSystem` and `TreeFallRenderSystem`; `TreeData`, `TreeHandle`, `TreeInstance`, `TreeFallInstance`, `TreePaletteHandle`, the species parts and shape records (`Tree*Struct`), the code-path enums `TreeForm`, `TreeDistribution`, `TreeStandIn`, `TreeFallState` |
| `util/` | `ChunkCoordinateUtility` (cell tables and edges), `ChunkWriteUtility`, `ColumnHeightUtility`, `CoverageUtility` (coverage packing), `LiquidColumnUtility`, `LiquidFlowUtility` (flow codes), `MacroTerrainUtility`, `SubBlockUtility` (octants), `TickQuadrant`, `TideUtility`, `WorldPositionUtility`, `WorldPositionStruct`, `WorldWrapUtility`; for generation `BiomeFieldUtility` (field sampling, cell hashes), `GlobeUtility` (cube faces, folds, turns), `TerrainNoiseUtility`, `TerrainShapeUtility`, `TerrainCarveUtility`, `WorldElevationUtility` (height layer), `RiverPathUtility`, the `Tree*Utility` set (skeleton, shape, nodes, LOD, impostor, distribution) and their scratch (`SurfacePointStruct`, `TerrainFeatureStruct`, the lattice Structs, `FrameTransformStruct`, `GlobeViewStruct`, `WorldImagePointStruct`) |

Shared math lives in the math library: `CurveUtility.smoothstep`, `smoothstepClamped`, `smootherstep` and
`cubicBSplineWeight` (the height layer's taps), `RandomUtility.mix64` and `toUnitFloat` (every generation hash),
`PackedColorUtility.parseHexColor` (biome and tree colours), `Coordinate2Long` (every cell key),
`Coordinate3Int`, `Direction3Vector.LATERAL`, `LATERAL_AND_DOWN` and `UP_AND_LATERAL`. `QueueInstance` takes its
budgets through `constructor(maxPerFrame, maxPerBatch)`; the chunk queue passes the world's.

Constants: `WorldSetting` beside `WorldPipeline`, one label to a class, the labels in creation order (world, blocks,
coverings, biomes, liquids, generation, rivers, constructs, settlements, away life, trees, grids, streams, ticks,
rendering), then the data and utility classes, then the constants only other pipelines read and the `ENGINE_` tokens
only shaders read. Each constant sits under the first class that reads it. Batch 5 reviewed the generation labels; batch 6 reviews the
settlement and construct ones.
`WorldSetting` is listed in `ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`. The shared sizes (`CHUNK_SIZE`,
`MEGA_CHUNK_SIZE`, `MACRO_CHUNK_SIZE`, `WORLD_HEIGHT`, the half sizes, the sub-block divisions and axis shifts) stay in
`EngineSetting`, as many pipelines read them.

## Who owns each operation

- **Worlds:** `WorldLoader` scans; `WorldBuilder` reads the world image, its height layer and the companion `.arpg`
  (seed written back on first load). Hand placements change only through `WorldManager`, each change bumping the
  placement revision (and the generation revision when generation stands it up).
- **Blocks:** `BlockBuilder` reads a block file (`BLOCK_KEY_*`), faces left out take the side texture. A material is
  drawn either as liquid or as solid quad records, never both. Every edit goes through `BlockPlacementSystem`.
- **Subchunk storage:** `BlockPaletteHandle` packs IDs into `BLOCK_PALETTE_WORD_BITS` words with a reverse index, going
  direct past its threshold; a partitioned palette keeps a child per geometry type. Every array comes from and goes
  back to `BlockStoragePoolStruct`.
- **Coverings:** all load in `CoveringManager.awake()`, and `CoveringBufferSystem` pushes their tile table once, so the
  stream threads only read. A cell's coverage lives in the subchunk's coverage palette (`CoverageUtility` packs ID and
  level), never in the block palette.
- **Streaming:** `WorldStreamManager.update()` tracks each grid; chunks, megas and macro tiles each stream through their
  own manager. A chunk moves through the `ChunkData` stage graph (each stage names what it needs and leads to, whether it
  may be dumped and the detail level it is kept to); `ChunkQueueManager` sweeps the grid's prioritized slots nearest
  first, then a round robin, paced by the WorldStreaming pool and per-frame budgets. Every chunk leaves through
  `clearChunk()`. Megas stand in for their chunks until each chunk is on the GPU on its own.
- **Live edits:** gather into a `WorldEditRegionStruct` and, once quiet, restream only the chunks and macro tiles the
  region reaches. The restream frame and a wrap frame raise `wrappingPlayer`, and `WorldTickManager` holds every
  branch that frame.
- **Liquids:** `LiquidManager.flow()` per subchunk on the liquid tick, claiming neighbour chunks under their locks;
  `writeLiquid()` and `clearLiquid()` wake what can now move; tidal writes re-level without waking.
- **Generation:** `WorldGenerationManager.computeColumn()` resolves a chunk column (biome field, height layer, cliffs,
  still water, rivers, cave bands, veins); `generateSubChunk()` fills, carves (`CaveCarveBranch`) and dresses
  (`CaveDressingBranch`) each subchunk. Everything reads palettes loaded before the first chunk (biomes, cave biomes,
  trees in `awake()`), lock-free.
- **Biomes:** `BiomeBuilder` reads a file through `BiomeArpgUtility` (`BIOME_KEY_*`); a live edit goes through
  `BiomeRebuildBranch`, which bumps the revision so the field, rivers and map refresh. The field's blending and
  probable patches live in `BiomeFieldUtility`.
- **Rivers:** only through `RiverManager`. A world drains once (`RiverNetworkBranch`, published immutable); a reach is
  planned on first request and cached, so chunks, probes, macro terrain and the map carve the same river.
- **Trees:** only through `TreeManager` (`castTree`, `strikeTree`, planting, felling). Placement is one answer read
  alike by chunks and macro terrain. A tree stays virtual until something near needs its shape. One LOD ladder for every
  drawer; from the shared level on, `TreeImpostorRenderSystem` draws one instance of the species' impostor, uploading
  its atlases the first frame it is seen and then releasing the CPU copy.
- **Drawing:** `WorldRenderManager.pushSurfaceModel()` and `pushWaterModel()` are the only call sites, shared by chunks,
  megas and macros. Water draws forward into the grid's water target. Trees are entries of their own and fade over
  `TREE_FADE_SECONDS` when redrawn.

## Structs kept

All reviewed in batch 4, none moved into the chain: per-thread or pooled scratch (`BlockStoragePoolStruct`,
`ChunkLockBatchStruct`, `ChunkLockBatchPoolStruct`, `LiquidCellStruct`, `LiquidVisitedStruct`), packed per-subchunk
records (`LiquidFallStruct`), records inside a Data or palette (`WorldPlacementStruct`, `WorldSpawnStruct`), short-lived
bundles between two calls (`GridRangeStruct`, `WaterTargetStruct`, `WorldPositionStruct`) and the geometry of one query
or edit run (`WorldEditRegionStruct` and the globe Structs).

Batch 5 reviewed all 57 of its Structs, none moved: the parsed parts of one biome, cave biome or tree species
(`Biome*Struct`, `CaveSpeleothemStruct`, `TreeBranchStruct`, `TreeCarveStruct`, `TreeGrowthStruct`, `TreeLeafStruct`,
`TreeLogStruct`, `TreeTrunkStruct`, `TreeWoodStruct`) are fields of its Data, read by generation threads, and nothing
names or registers them apart from it; immutable products built off the main thread and published to every generation
thread (`RiverNetworkStruct`, `RiverPathStruct`, `TreeImpostorStruct`, the probable biome records), where an Instance,
made by the engine on the main thread, cannot be; and per-thread scratch or one job's bundle (the lattice, surface,
terrain, cave, river query and tree shape Structs, `GenerationCacheStruct`, `BiomeChainStruct`).

## Traps

- `WorldStreamManager` must update before `WorldRenderManager`, and `WorldTickManager` after the stream.
- `MegaStreamManager.resolveMegaForChunk` touches a shared, unlocked registry: main thread only.
- Never save a block or covering ID; IDs differ between runs.
- `ChunkData` and `MegaData` link their required and next stages in a static block after every constant exists.
- The block face axis modes are `ENGINE_` tokens read by `TiledSampling.glsl`; keep them in step with
  `BlockBufferSystem`.
- Biomes, cave biomes and trees must all be loaded before the first chunk generates: the streaming threads only read.
- Anything derived from the biome field checks `BiomeManager.getRevision()`; a cache keyed without it goes stale.
- A `TreeImpostorStruct`'s atlases are gone once uploaded: write the impostor file before `applyImpostor()`, never
  after.
- Never seed a hash with a registry ID; biome and tree hashes start from `RegistryUtility.toNameSeed(name)`.

## Setting notes

- **Globe.** A globe world's image holds its six cube faces side by side in the standard cube map order, each as tall as
  the image, and its cube rotation turns the block grid's cube inside the globe, in degrees about X, Y and Z. Its
  canonical coordinates lay face after face along x a stride of face spans apart, with a margin of spans before and
  after each face, so a place measured past a face's edge still names that face
- **World Map.** The shared day and night and weather overlays any view can show, and how far a world image edit reaches
  past the pixels it changed, through the biome field's blend and warp
- **World.** Live edits restream what they reach of every loaded grid once edits have been quiet this long, and an
  edited world pixel reaches terrain this far past itself, through the biome field and the constructs it places
- **Liquid Flow.** The way a column's water runs, one code per block column: still, one of a ring of directions (east
  first, turning toward south), or churning where water pours onto it from beside; an upright face water pours out
  through, over open air or down onto the same liquid standing lower, falls
- **Liquid Falls.** Water pouring over open air: an upright face carries how far above its top edge its fall's lip
  stands and a churning top face the drop poured onto it, both held to the most the record's fall bits hold; the foot of
  a fall is kept per subchunk as one packed word: the cell it churns, the pool face's extents along x and z less one,
  the drop and the side it pours from
- **Coverage.** A covering's ID and level packed into one short per cell, the same with the face it shows on packed into
  one exact float per vertex, and the table the surface shader reads every covering's tiles from
- **Coverage Reveal.** How a covering's tile shows over a face, which the surface shader draws in full within the detail
  radius and the texture builder bakes for every tile so distant faces and maps approximate it: a texel shows once its
  growth is reached and its alpha clears the cutoff, and takes the biome's tint as far as its chroma stays below the
  band. Shares travel one byte per level, four levels to an int.
- **Coverage Growth.** How often coverage ticks, how many cells of a covered subchunk each tick draws, how far up or
  down a covering spreads, and the salts its rolls are drawn with
- **Covering Defaults.** Every optional field of a covering file
- **Biome Coverings.** The tint a biome lends the coverings that grow in it, and the optional coverings it lays.
- **Biome Habitability.** How readily roaming beings are found on a biome, or an ocean, that names none.
- **Terrain Elevation.** A world's height layer is a grey image beside its world image, one level per world pixel,
  neutral leaving the biomes as they are. Raising pulls land toward the height limit and the sea floor toward the
  surface, lowering pulls land toward the shore and the sea floor down, each by its share of the way, and elevation
  fades in across the shore so coastlines, islands and lakes keep the shape the biome map draws. Sampled through a
  uniform cubic B-spline.
- **Caves.** Long tunnels, deep caverns and thin passages, measured in blocks from the nearest wall.
- **Cave Lakes.** Still water in basin chambers at their own level, at any height; a site is dry only if its heart and
  its four edges are.
- **Cave Regions.** Which cave biome lines each stretch of the underground.
- **Speleothems.** Small stalactites and stalagmites cut from sub-blocks, giant ones built of blocks; a giant needs its
  least span plus a margin for its foot and tip.
- **Biome Trees.** How a biome spreads each kind of tree it links.
- **Rivers.** A world drains over a grid of map cells, each shedding its biome's runoff down the lowest way to the sea; a
  cell whose gathered flow passes the threshold carries a river to the cell it drains into, traced over the ground
  between jittered hearts, smoothed by Chaikin corner cutting, wound across flat land and cut in by its biome. No river
  above ground runs below the highest tide, so where one meets the sea it pours over its lip when the tide falls; a
  reach a biome sends underground runs as a cave river.
- **Tree Parts.** The four parts every species is drawn with, and the texture corner each carries.
- **Tree Mesh.** How a wood vertex packs its face and edge kinds, the empty slots a macro tile's tree model fills with
  its root chunk, and the upright leaf cards a cluster turns beside its level one.
- **Tree Defaults.** Every optional field of a tree species file.
- **Tree Growth.** How a species grows its skeleton, every share of its height or length.
- **Tree Raster.** A node's radius in sub-voxels, and the salts of a leaf cluster's keep and accent rolls.
- **Tree Placement.** Placement salts, the spacing biomes are sought at around a chunk, the ground cache's bound.
- **Tree Clearance.** The room a wild tree keeps around its root: a share of its crown, never less than its trunk and a
  margin.
- **Tree Geometry.** The wood laid around a chunk so borders mesh as if nothing ended, and a root's centre in its block.
- **Tree Lifetime.** How long an untouched tree keeps its grown shape before letting it go.
- **Tree Detail.** How often trees are judged against the LOD ladder, and how long a full tree keeps its detail.
- **Tree Fade.** How long old trees take to fall away under new ones, the dither steps (`TreeFade.glsl` draws sixteen),
  and the uniforms a fade and the macro hand-over band reach the shaders through.
- **Tree LOD.** Level 0 grown in full within the tree detail distance, then each coarser level from its distance, its
  crown merged on a lattice of cells, never smaller than a block. A limb thinner than its level's girth is left out only
  when every cluster it carries lies within half a cell of where it sets out. From the shared level on a tree is its
  species' impostor while nothing has altered it and one is baked.
- **Tree Impostor.** Each species' shared tree, grown from its LOD seed at full age, baked by the editor into a
  hemi-octahedral atlas of frames over the upper hemisphere, each map a BC7 chain down to one texel, the bake's version
  in its source checksum: albedo with coverage, and object-space normal with occlusion. In the world each tree is one
  instance of its species' camera-facing quad carrying its root chunk, place, framing sphere, turn, layer and fade
  start; instances are laid again no more often than an interval. The tree's trunk and crown lumps, judged without
  growing it, also shape macro terrain's stand-ins.
- **Tree Stand-In.** Flat-coloured trees macro terrain draws on tiles sampled at least as finely as its coarsest tier,
  coarser tiles laying the canopy: cone, diamond and dome rings as shares of a lump, a spire's widest point, a trunk's
  reach and taper.
- **Tree Canopy.** The jagged blanket distant macro terrain lays over its woods.
- **Tree Fall.** How a felled piece comes down, rests and breaks into its drops.
- **Tree Chop.** A level stroke's wedge in sub-voxels, and the share of a cross-section that must stand for wood to hold.
