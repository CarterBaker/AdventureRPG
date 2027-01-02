# WorldPipeline

Code guide to `application.bootstrap.worldpipeline`: where everything lives, which method owns each operation, the
data it reads and the traps. `.claude/CLAUDE.md` still applies in full. Batch 4 covered the world, blocks, coverings,
liquids, grids and streaming, ticks and world rendering; batch 5 terrain generation, biomes, cave biomes, rivers and
trees (the map has its own guide, `MapPipeline.md`); batch 6 settlements, constructs, layouts, roads, the drafting
table and builder's bench, away lives and world items (their game design is `World.md`).

---

## What it is

The playable world: the world palette and the active world, the block and covering palettes, the liquid simulation,
the grids that follow each window, the streams that load chunks, megas and distant macro terrain around them, the
per-block-type ticks and the draw submission for all of it. `WorldPipeline` creates its managers in dependency order:
`WorldManager`, `BlockManager`, `CoveringManager` (coverings name block hosts), the cave biome, biome, place, liquid,
generation, river, construct, draft, road, architecture, layout, settlement, away life and tree managers, then
`GridManager`, `WorldStreamManager`, `WorldTickManager` (after the stream so it sees the frame's wrap state),
`WorldRenderManager` (after the stream so the render queue is current) and `WorldItemManager`.

## Where everything lives

| Folder | Holds |
|---|---|
| `worldmanager/`, `world/` | `WorldManager` (world palette, active world, live hand placements and player structures, virtual worlds), `WorldLoader`, `WorldBuilder` (world PNG, height layer, companion file), `WorldShapeBufferSystem` (world shape UBO); `WorldData`, `WorldHandle`, `WorldShape`, `WorldPlacementKind`, `WorldPlacementStruct`, `WorldEditRegionStruct`, the globe Structs (`GlobeCapStruct`, `GlobeChartStruct`, `GlobeFrameStruct`, `GlobeTexelStruct`), and the shared scratch and position records the utilities use (`WorldPositionStruct`, `SurfacePointStruct`, `TerrainFeatureStruct`, `LatticePointStruct`, `PlacementLatticeStruct`, `ScatterLatticeStruct`, `FrameTransformStruct`, `GlobeViewStruct`, `WorldImagePointStruct`, `TickQuadrant`) |
| `blockmanager/`, `block/` | `BlockManager` (block palette, geometry type table, storage pool), `BlockLoader`, `BlockBuilder`, `BlockPlacementSystem` (the one entry for block edits); `BlockData`, `BlockHandle`, `BlockRotationType`, `BlockSide` (a two-sided block's outside or inside), `SubBlockShape`, the subchunk palettes (`BlockPaletteHandle`, `BlockTypePaletteHandle`, `SubBlockPaletteHandle`, `LiquidBlockPaletteHandle`), `BlockStoragePoolStruct` |
| `coveringmanager/`, `covering/` | `CoveringManager` (covering palette, all loaded in `awake()`), `CoveringLoader`, `CoveringBuilder`, `CoveringBufferSystem` (covering tile table UBO); `CoveringData`, `CoveringHandle` |
| `liquidmanager/` | `LiquidManager` (flow ticks, wakes, chunk claims), `LiquidFlowBranch`, `LiquidBasinBranch` (still bodies and permanence), `LiquidTideBranch` (re-levels the sea), `LiquidCellStruct`, `LiquidVisitedStruct` |
| `gridmanager/`, `grid/`, `gridslot/` | `GridManager` (grid factory, slot rebuilds, render settings push), `GridBuildSystem`; `GridInstance` (one per window: slots, active chunk, ranges, chart), `GridRangeStruct`, `WaterTargetStruct`; `GridSlotHandle`, `GridSlotDetailLevel` |
| `worldstreammanager/` | `WorldStreamManager`, the one public entry for streaming: grid registry, coordinate tracking, live edit restreams, wrap frames |
| `chunkstreammanager/`, `chunk/`, `subchunk/` | `ChunkStreamManager`, `ChunkQueueManager` (scan, load, assess, unload budgets), one branch per stage (`GenerationBranch`, `BuildBranch`, `MergeBranch`, `RenderBranch`, `BatchBranch`, `AssessmentBranch`, `DumpBranch`, `TreeBuildBranch`, `TreeRenderBranch`, `ItemLoadBranch`, `ItemStandBranch`, `ItemRenderBranch`), `QueueOperation`, `ChunkQueueItem`; `ChunkInstance`, `ChunkData` (the stage graph), `ChunkDataSyncContainer`, `ChunkDataUtility`, `ChunkNeighborHandle`, `ChunkLockBatchStruct`, `ChunkLockBatchPoolStruct`, `ChunkLockResult`; `SubChunkInstance`, `LiquidFallStruct` |
| `megastreammanager/`, `megachunk/` | `MegaStreamManager`, `MegaQueueManager`, `MegaAssessBranch`, `MegaMergeBranch`, `MegaDumpBranch`, `MegaRenderBranch`, `MegaTreeBuildBranch`, `MegaTreeRenderBranch`, `MegaTreeAsyncContainer`, `MegaQueueOperation`; `MegaChunkInstance`, `MegaData`, `MegaDataSyncContainer`, `MegaDataUtility`, `MegaBatchHandle` |
| `macrostreammanager/`, `macrochunk/` | `MacroStreamManager`, `MacroQueueManager`, `MacroRingBranch`, `MacroBuildBranch` (samples a tile), `MacroCanopyBranch`, `MacroTreeBranch`, `MacroSettlementBranch`, `MacroRenderBranch`, `MacroBuildAsyncContainer`, `MacroQueueOperation`; `MacroChunkInstance`, `MacroWaterInstance`, `MacroDataSyncContainer` |
| `worldtickmanager/` | `WorldTickManager`, `FullTickBranch`, `PartialTickBranch`, `ComplexTickBranch`, `LiquidTickBranch`, `CoverageTickBranch`, `MeltTickBranch` (blocks with `melts`: a sixteenth of each part's cells a visit, by the warmth and sun where they stand since they were last read or changed), `SubChunkRebuildBranch` |
| `worldrendermanager/` | `WorldRenderManager` (GPU entries of every chunk, mega and macro; the two push call sites), `FrustumCullingSystem`, `MacroRenderSystem`, `MacroWaterRenderSystem`, `WorldRenderInstance`, `RenderType` |
| Per window (`RuntimeContext` creates them) | `gridmanager/WorldSystem` (the window's grid and world target), `liquidmanager/WaterSystem`, `BubbleSystem`, `WaterfallSpraySystem`, `treemanager/TreeSystem` (falling trees), `constructdraftmanager/StructureTableSystem`, `StructureTableDialogSystem`, `StructureTableRenderSystem`, `StructureBenchSystem`, `StructureBenchRenderSystem`; `particlemanager/PuffSystem` (draws every puff); `particlemanager/PuffManager` with `particle/PuffStyleStruct` and `PuffRingStruct` is the one way to throw up flakes, sparks, dust or steam anywhere (snow, stations, explosions on a shield; a style without gravity is thrown every way); `particle/ParticlePoolStruct` and `util/ParticleUtility` are shared by the water and wind particles. The benchmark contexts add `worldstreammanager/StreamBenchmarkSystem` and `FlightBenchmarkSystem` |
| `worldspawn/` | `WorldSpawnPaletteHandle`, `WorldSpawnStruct` (where NPCs live in a subchunk) |
| `worldgenerationmanager/` | `WorldGenerationManager` (per column terrain, per subchunk fill), `CaveCarveBranch` (hollows caves), `CaveDressingBranch` (cave floors, ceilings, speleothems), `CaveLakeBranch`, `CaveRegionBranch` (which cave biome lines a stretch), the async containers (`TerrainColumnAsyncContainer`, `CaveDensityAsyncContainer`, `CaveVolumeAsyncContainer`, `CaveProbeAsyncContainer`, `StillWaterAsyncContainer`), the per-column and per-site Structs (`Terrain*Struct`, `Cave*Struct`, `GenerationCacheStruct`) |
| `biomemanager/`, `biome/` | `BiomeManager` (palette, biome field, revision), `BiomeLoader`, `BiomeBuilder`, `BiomeArpgUtility` (every biome key), `BiomeRebuildBranch` (live rebuild and retire), `BiomeFieldAsyncContainer`, `BiomeChainStruct`; `BiomeData`, `BiomeHandle`, `BiomeSpotStruct` (the one painted biome and one patch a spot lies in), its parsed parts (`Biome*Struct`), the probable biome records (`ProbableBiomeStruct`, `ProbableEdgeStruct`, `ProbablePatchStruct`, `ProbableBiomePlacement`) |
| `placemanager/`, `place/` | `PlaceManager` (`resolvePlaces`: the place, the stretch around it and the province of a spot; `resolveTown`: a settlement's name), `PlaceStretchBranch` (a stretch counted out or divided among hearts), `PlaceSpreadBranch` (counts out joined pixels up to a limit), `PlaceOceanBranch` (the ocean a sea is part of, lakes told apart), `PlaceLegendBranch` (storied waters), `PlaceTownBranch`, `PlaceProvinceBranch`, `PlaceHeartBranch` (the nearest jittered heart, across cube edges), `PlaceCacheBranch` (the last 16,384 answers), `PlaceAsyncContainer`; `PlaceStruct` (ID, name and, on open sea, its ocean), `PlaceSpotStruct` |
| `cavebiomemanager/`, `cavebiome/` | `CaveBiomeManager`, `CaveBiomeLoader`, `CaveBiomeBuilder`; `CaveBiomeData`, `CaveBiomeHandle`, `CaveSpeleothemStruct` |
| `rivermanager/`, `river/` | `RiverManager` (the one entry for rivers), `RiverNetworkBranch` (drains a world), `RiverPlanBranch` (traces, smooths and winds a reach), `RiverCacheBranch`, `RiverColumnBranch` (measures columns against reaches), the async containers; `RiverNetworkStruct`, `RiverPathStruct`, `RiverMeanderStruct` (a line being wound) and the query records |
| `treemanager/`, `tree/` | `TreeManager` (species palette, every standing tree, the one way to touch a tree), `TreeLoader`, `TreeBuilder`, `TreeArpgUtility`, `TreeImpostorArpgUtility`, `TreeImpostorGLSLUtility`, one branch per job (`TreePlacementBranch`, `TreeSiteBranch`, `TreeRegistryBranch`, `TreeDetailBranch`, `TreeGrowthBranch`, `TreePlantBranch`, `TreeChopBranch`, `TreeFallBranch`, `TreeSpaceBranch`, `TreeRebuildBranch`, `TreeSpeciesBranch`), the bridges `TreeImpostorRenderSystem` and `TreeFallRenderSystem`; `TreeData`, `TreeHandle`, `TreeInstance`, `TreeFallInstance`, `TreePaletteHandle`, the species parts and shape records (`Tree*Struct`), the code-path enums `TreeForm`, `TreeDistribution`, `TreeStandIn`, `TreeFallState` |
| `architecturemanager/`, `architecture/` | `ArchitectureManager` (architecture palette, block slots `group/place`), `ArchitectureLoader`, `ArchitectureBuilder`; `ArchitectureData`, `ArchitectureHandle`, `ArchitectureWallStruct` |
| `constructmanager/`, `construct/` | `ConstructManager` (construct palette, tag pools, live rebuilds, player structures under `saved/`, generation's one stamping entry), `ConstructLoader`, `ConstructBuilder` (the one parse, file or live edit), `ConstructDrawingBranch` (a drawing into octants), `ConstructPlacementBranch` (hand placements), `ConstructStampBranch` (blocks, furnishing, spawns, a building's damage into a chunk), `ConstructWeatheringBranch` (what storms and age bring down of a lot and when each block is cleared and mended, by day and hand, one record a lot), `ConstructStormWatchBranch` (lays what was broken, cleared or mended since into the standing world), `ConstructStampAsyncContainer`, `ConstructBuildManager` (the player's structures still going up), `ConstructBuildPlanBranch` (cuts one into courses), `ConstructBuildLayBranch` (lays a course into the loaded world), `ConstructStageLoader`, `ConstructStageBuilder`; `ConstructData`, `ConstructHandle`, `ConstructStagesData`, `ConstructStagesHandle`, `ConstructStageStruct`, `ConstructBuildInstance`, `ConstructBuildPlanStruct`, `ConstructType`, `ConstructRoofKind`, `ConstructDrawingRole`, `ConstructSurfaceType`, `ConstructConnectorRole`, `ConstructDamageStruct` (that record), `ConstructGustLogStruct` (a town's gusts by the hour), the parsed parts (`Construct*Struct`) |
| `constructdraftmanager/`, `constructdraft/` | `ConstructDraftManager` (the drafting table and the builder's bench), `ConstructDraftEditBranch` (tools, strokes, history), `ConstructDraftLibraryBranch` (read and write kept structures), `ConstructDraftSheetBranch` (extent, view, sheet pixels), `ConstructSiteBranch` (bench survey, fit map, place, pick up, take down), `ConstructSiteAsyncContainer`; `ConstructDraftSessionInstance`, `ConstructSiteInstance`, `ConstructBlueprintStruct`, `ConstructDraftStoreyStruct`, `ConstructDraftRoofStruct`, `ConstructDraftFurnitureStruct`, `ConstructDraftTool`, `ConstructDraftLayer` |
| `layoutmanager/`, `layout/` | `LayoutManager` (layout palette; the one home of planned layouts: lot fitting, yards, stamping, distant surface, claims), `LayoutLoader`, `LayoutBuilder`, `LayoutArpgUtility` (every layout key), `LayoutLotBranch`, `LayoutYardBranch` (levels the ground round every lot before anything is laid), `LayoutStampBranch`, `LayoutSurfaceBranch`; `LayoutData`, `LayoutHandle`, `LayoutPart` (one step's formula: its keys, needs, gives and drawn construct type), `LayoutProduct`, `LayoutSite`, `LayoutPlacement`, `LayoutRoadKind`, the plan records (`LayoutDraftStruct`, `LayoutPlanStruct`, `LayoutLotStruct`, `LayoutWallStruct`, `LayoutSurfaceStruct`, `LayoutVisitStruct`) and parsed parts (`LayoutStepStruct`, `LayoutRangeStruct`, `LayoutRoleStruct`, `LayoutRandomStruct`) |
| `roadmanager/`, `road/` | `RoadManager` (route a road over the land, plan it against the land, lay its share of a chunk), `RoadRouteBranch` (the cheapest way over a grid of cells, steep climbs and water costing more), `RoadPlanBranch` (heights, grade, fill and cutting limits, bridges, tunnels, map colours), `RoadStampBranch` (ground, trestle or arched bridges, tunnels), the async containers; `RoadPathStruct`, `RoadQueryStruct`, `RoadBridgeStruct`, `RoadTunnelStruct`, `RoadSpanType` |
| `settlementmanager/` | `SettlementManager` (generation's one settlement entry, village draw tables, revision), `SettlementSiteBranch` (one site a cell), `SettlementSeatBranch` (the seat of each province), `SettlementPlanBranch` (runs a layout's steps), one branch per part implementing `SettlementStep` (`SettlementCenterBranch`, `SettlementRingBranch`, `SettlementSpokesBranch`, `SettlementAxisBranch`, `SettlementGridBranch`, `SettlementLanesBranch`, `SettlementApproachBranch`, `SettlementWallBranch`, `SettlementOverpassBranch`, `SettlementLotsBranch`, `SettlementDungeonStartBranch`, `SettlementDungeonGrowBranch`, `SettlementDungeonEndBranch`, `SettlementDungeonCapBranch`), `SettlementDungeonBranch` (what the dungeon parts share), `SettlementTrailBranch` (streets, exits, trails and the trails part), `SettlementLinkBranch` (roads east and south), `SettlementTravelBranch` (from town to town along the roads: which town a road leads to on a side, and the plan and road there, and the nearest town to anywhere; thread-safe), `SettlementCacheBranch` (cells, guarded by its map), `SettlementCollectBranch` (layouts reaching a rectangle), `SettlementWorksBranch` (quarry pits, wood lots, mending), `SettlementVisitBranch`, the async containers; `SettlementSiteStruct`, `SettlementPlanStruct`, `SettlementCellStruct`, `SettlementDrawStruct` |
| `awaylifemanager/`, `awaylife/` | `AwayLifeManager` (away life palette, `resume`), `AwayLifeLoader`, `AwayLifeBuilder`, `AwayLifeStayBranch`, `AwayLifeSiteBranch`, `AwayLifeSetDownBranch`; `AwayLifeData`, `AwayLifeHandle`, `AwayLifeRecordInstance` (one per character slot, owned by `SaveManager`), `AwayLifeStageStruct` |
| `worlditemmanager/`, `worlditem/` | `WorldItemManager`, `WorldItemPlacementSystem` (the one entry to place, remove, open and turn items), `WorldItemSpaceSystem` (fit, placement, collision, casts, shelter), `WorldItemRenderSystem` (composite buffers per item type); `WorldItemInstance`, `WorldItemInstancePaletteHandle`, `WorldItemPaletteHandle`, `WorldItemCompositeInstance`, `WorldItemStruct`, `WorldItemPlacementStruct`, `WorldItemCastStruct`, `WorldItemOrigin` |
| `util/` | `ChunkCoordinateUtility` (cell tables and edges), `ChunkWriteUtility`, `ColumnHeightUtility`, `CoverageUtility` (coverage packing), `LiquidColumnUtility`, `LiquidFlowUtility` (flow codes), `MacroTerrainUtility`, `SubBlockUtility` (octants), `TideUtility`, `WorldPositionUtility`, `WorldWrapUtility`; for generation `BiomeFieldUtility` (field sampling, cell hashes), `PlacementNoiseUtility` (the baked placement noise tile), `GlobeUtility` (cube faces, folds, turns), `TerrainNoiseUtility`, `TerrainShapeUtility`, `TerrainCarveUtility`, `WorldElevationUtility` (height layer), `RiverPathUtility`, `RiverMeanderUtility` (grows meanders), `PathLineUtility` (corner cutting and resampling, shared by rivers and roads), the `Tree*Utility` set; for settlements `ConstructPlacementUtility` (cells, anchors, quarter turns, slots, joins), `RoadPathUtility` (centrelines), `WorldPlacementArpgUtility` (the hand placement keys) (skeleton, shape, nodes, LOD, impostor, distribution) |

Shared math lives in the math library: `CurveUtility.smoothstep`, `smoothstepClamped`, `smootherstep` and
`cubicBSplineWeight` (the height layer's taps), `PeriodUtility.wrap` and `wrapFraction` (every wrap into a period),
`RandomUtility.mix64` and `toUnitFloat` (every generation hash), `PackedColorUtility.parseHexColor` (biome and tree
colours), `Coordinate2Long` (every cell key), `Coordinate3Int`, `Direction3Vector.LATERAL`, `LATERAL_AND_DOWN` and
`UP_AND_LATERAL`. `QueueInstance` takes its budgets through `constructor(maxPerFrame, maxPerBatch)`; the chunk queue
passes the world's.

Constants: `WorldSetting` beside `WorldPipeline`, one label to a class, the labels in creation order (world, blocks,
coverings, biomes, liquids, generation, rivers, constructs, settlements, away life, trees, grids, streams, ticks,
rendering), then the data and utility classes, then the constants only other pipelines read and the `ENGINE_` tokens
only shaders read. Each constant sits under the first class that reads it. Batches 5 and 6 reviewed every label and
nothing in it is unread. ARPG keys are named per reading class (`CONSTRUCT_KEY_*`, `CONSTRUCT_DRAWING_KEY_*`,
`LAYOUT_KEY_*`, `ARCHITECTURE_KEY_*`, `AWAY_LIFE_KEY_*`, `WORLD_PLACEMENT_KEY_*`); a drawn structure's writer
(`ConstructDraftLibraryBranch`) uses the reader's keys.
`WorldSetting` is listed in `ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`. The shared sizes (`CHUNK_SIZE`,
`MEGA_CHUNK_SIZE`, `MACRO_CHUNK_SIZE`, `WORLD_HEIGHT`, the half sizes, the sub-block divisions and axis shifts) stay in
`EngineSetting`, as many pipelines read them.

## Who owns each operation

- **What a block is made of:** `"made_of"`, required of every solid block that breaks and refused on any other, read by
  `SubstanceManager.parseMakeup` (`UniversePipeline.md`). A two-sided block is made of what its outside finish is.
- **Places and provinces** (`Place.md`): only `PlaceManager.resolvePlaces(surfacePointStruct, placeSpotStruct)`, on any
  thread, on a globe whose map is in memory (`WorldManager.requestMap`); about 11 microseconds a spot asked cold. It
  reads the biome field through `BiomeManager.sampleBiomeSpot`, which walks the same patches generation blends, so a
  named fen is the fen that stands there. A patch is known by its hash, a stretch no wider than a place (256 pixels on
  TerraArcana) by its first pixel, a divided one by its heart's cell, a province by `Coordinate2Long.pack(cellX,
  cellZ)`, `cellX` counting the cells of every cube face in turn (32 by 32 a face on TerraArcana, 6,144 in all). IDs are
  one world's: key by the world as well.
- **Seas and oceans:** `PlaceStruct.isOpenSea()` and `getOcean()` on the stretch, `PlaceSpotStruct.getSurroundings()`
  for what lies around it (ocean at sea, province on land). The ocean of a sea named from the word lists is worked out
  from the sea's own heart or first pixel, so it lies in one; that of a sea that keeps its own name from the spot, so
  one place ID may come with either of two oceans: compare IDs, never the structs. Whether water is open is counted out
  to 8,192 pixels once every 30 km or so and remembered as a bit a pixel: about 26 microseconds a spot asked cold over
  the whole globe, 10 milliseconds at worst.
- **Which town a spot is in:** only `SettlementManager.findTown(worldHandle, x, y, z)`, then `PlaceManager.resolveTown`.
  About a microsecond in a town already planned; the first look at ground nobody has come near plans its settlement (5
  milliseconds on average), so never ask it in a loop over unvisited land. A layout that lays streets is entered at its
  radius, any other inside its lots and passages (`LayoutSurfaceBranch.findTown`).
- **Worlds:** a world is a planet (`UniversePipeline.md`). `WorldLoader` scans `assets/planets/`; `WorldBuilder` reads
  the planet's `.arpg` and its small `Overview.png` only (seed written back on first load).
- **Maps:** a planet's map is six square images beside its file, `<Planet>/Map_1.png` to `Map_6.png` (one to a cube
  face) with `Height_1.png` to `Height_6.png`, of any side that divides its size, up to 32768 square, each planet its
  own. `WorldMapBranch` alone holds them in memory: whoever needs one asks every frame (`WorldManager.requestMap`),
  the faces are read on the streaming threads into tiles that keep only what differs (`TilePixmap`), and a map nobody
  has asked for in `WORLD_MAP_IDLE_SECONDS` is dropped unless it holds unsaved edits. `openMap` waits for one instead
  and is only for a player's first arrival. Hand placements change only through `WorldManager`, each change bumping the
  placement revision (and the generation revision when generation stands it up).
- **Blocks:** `BlockBuilder` reads a block file (`BLOCK_KEY_*`), faces left out take the side texture. A material is
  drawn either as liquid or as solid quad records, never both. An entry with `outside` and `inside` is a two-sided kind
  (Roof, Wall, Floor): built after the file's plain blocks into one block per pairing, named `<outside> <kind> Lined
  <inside>`, each face showing the finish its `faces` name, breaking and sounding as its outside. A `CARDINAL` block's
  orientation is `UP` turned so its north face is its outside. Every edit goes through `BlockPlacementSystem`, which
  orients a placed two-sided block to the run it joins or to face its builder.
- **Subchunk storage:** `BlockPaletteHandle` packs IDs into `BLOCK_PALETTE_WORD_BITS` words with a reverse index, going
  direct past its threshold; a partitioned palette keeps a child per geometry type. Every array comes from and goes
  back to `BlockStoragePoolStruct`.
- **Coverings:** all load in `CoveringManager.awake()`, and `CoveringBufferSystem` pushes their tile table once, so the
  stream threads only read. A cell's coverage lives in the subchunk's coverage palette (`CoverageUtility` packs ID and
  level), never in the block palette. `"gathers"` names the loot table of what is taken by hand from a tall one; the
  entity pipeline's `CoverageBranch` draws it and cuts the covering short, and it grows back as any covering does.
- **Streaming:** `WorldStreamManager.update()` tracks each grid; chunks, megas and macro tiles each stream through their
  own manager. A chunk moves through the `ChunkData` stage graph (each stage names what it needs and leads to, whether
  it may be dumped and the detail level it is kept to); `ChunkQueueManager` sweeps the grid's prioritized slots nearest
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
- **Placement noise:** `PlacementNoiseUtility` bakes one seamless 256-texel tile of the engine's simplex noise at class
  load and reads it bilinearly, each seed at its own offset; on a globe a sharpened triplanar blend of three planes. Its
  spread matches 2D simplex, so a threshold means the same on flat and globe worlds. It drives what only needs a natural
  look: the biome border warp, probable patch outlines (shape warp, edge noise, sharp stretches) and tree patches.
  Terrain shape, caves and ore veins never read it; they stay computed from each world's seed so no two worlds share a
  pattern a player could learn. `BiomeBuilder` reads a file through `BiomeArpgUtility` (`BIOME_KEY_*`); a live edit goes
  through `BiomeRebuildBranch`, which bumps the revision so the field, rivers and map refresh. The field's blending and
  probable patches live in `BiomeFieldUtility`.
- **Rivers:** only through `RiverManager`. A world drains once (`RiverNetworkBranch`, published immutable); a reach is
  planned on first request and cached, so chunks, probes, macro terrain and the map carve the same river.
- **Trees:** only through `TreeManager` (`castTree`, `strikeTree`, planting, felling). Placement is one answer read
  alike by chunks and macro terrain. A tree stays virtual until something near needs its shape. One LOD ladder for every
  drawer; from the shared level on, `TreeImpostorRenderSystem` draws one instance of the species' impostor, uploading
  its atlases the first frame it is seen and then releasing the CPU copy.
- **Drawing:** `WorldRenderManager.pushSurfaceCall()` and `pushWaterCall()` are the only call sites, shared by chunks,
  megas and macros. Every world draw is a retained call (`RenderPipeline.md`) made with its model: a `RenderEntry`
  holds one, `MacroChunkInstance` holds its land, canopy and trees as theirs, `MacroWaterInstance` its plane's; each
  is removed with its model. `prepareMaterial()` sets the cloud noise and sea noise textures once on every cloned
  material; per push only the slot and grid UBOs are set. Water draws forward into the grid's water target. Trees are
  entries of their own and fade over `TREE_FADE_SECONDS` when redrawn.

- **Constructs:** `ConstructManager` resolves every construct in `awake()` and publishes an immutable name-sorted
  snapshot with one pool per type, tag and architecture (`ConstructTagStruct`, `ConstructPoolStruct`), so workers walk
  them lock-free. `ConstructBuilder` is the one parse for a file, a live edit and a player's kept structure; a drawn
  construct builds through `ConstructDrawingBranch`, which lays floors a whole block thick, and also keeps per block and
  role the way its outside faces (walls out to open ground, partitions where rooms lie both sides, roofs down their
  slope, gables out past the roof), turning two-sided materials to suit. Clearing goes to
  `WorldGenerationManager.getColumnSurfaceTopY()`, never the ground height: a smooth surface carries a half block cap
  one above it, which would hang in the air. Parts laid by chance follow the certain blocks (`getCertainBlockCount()`,
  `getParts()`); whoever walks a construct's blocks walks the certain ones, then each part
  `ConstructPlacementUtility.isPartLaid()` says is laid. Footprint and floor cells read certain blocks only. A floor
  cell is one no furnishing of the construct stands on, whole shape and all, a rug excepted. Residents and their
  belongings stand on floor cells, every roofed one: a porch under the eaves fills with spare beds, so a roof ends at
  its house's front wall. Roles are drawn by `ConstructManager.drawConstruct()` for the site's architecture, never by
  tag alone. A chunk's share goes through `ConstructManager` only: self-placed by frequency, by hand
  (`ConstructPlacementBranch`) or on a layout's lot, each stamped by `ConstructStampBranch` (blocks in their
  architecture's slots, furnishing, spawns, storm damage). A live edit throws a catchable `InternalException` and leaves
  the old data in place.
- **Dwellings:** a construct is one dwelling or several (`dwellings`: a box of blocks each, and the household living
  there when it is not the construct's own). `ConstructDwellingStruct` keeps its run of the construct's floor cells.
  The first is the main one: shops, rooms to let and work are its alone. Every dwelling is a place of its own to the
  people code (`IdentityUtility.fromHome` takes its number). A dwelling with `students` is a hall that many live in,
  and one with a `teacher` is a class room, the number being the dwelling whose head teaches there
  (`CoursePipeline.md`).
- **Roles on a town's streets** (`SettlementLotsBranch`): a role a layout names is tried on every street of its band, so
  a city always finds ground for its university; only the fill role gives up after `SETTLEMENT_ROLE_ATTEMPTS`.
- **Spare cells:** `ConstructWalkwayBranch` sorts each dwelling's floor cells so the ones nobody must cross to reach a
  door, a stair or the rest of the rooms come first. A household's things stand only on those, rugs excepted; put one
  anywhere else and a family is shut in.
- **Seats:** every province people live in has one settlement whose layout is a `seat`, found by `SettlementSeatBranch`
  before a cell's own chance is asked (`KingdomPipeline.md`).
- **Layouts and settlements:** a layout is a list of steps, each naming a `LayoutPart`; `LayoutArpgUtility` refuses a
  key its part does not read, a missing required key, and a step that needs what no step before it gives.
  `SettlementPlanBranch` runs the steps in order through `part2Step` (a table by part, never a chain), passing over a
  step whose odds fall short; all plan state (hub, anchor, ring, streets, exits, gates, dungeon exits) lives in
  `SettlementPlanAsyncContainer`. The planner grows a `LayoutDraftStruct`, fitting every lot through `LayoutManager` (a
  terraced lot stands on its own ground within `LAYOUT_LOT_TERRACE_BLOCKS` of its street), and seals it into an
  immutable `LayoutPlanStruct`. `SettlementLotsBranch` fits every leading role from the first street on before the fill
  role takes what is left, so an inn or a smithy is never crowded out by houses. One `lots` step may keep to a band of
  distances from the centre (`from_blocks`, `to_blocks`), so a city has tenements at its heart and houses at its rim. A
  `straight` street is not wound round the land: what a city's grid and spokes are laid as. A seat of rank 2 is a city
  (`layouts/City`, `layouts/GridCity`); `layouts/Town` is rank 1. Laying, distant surface and claims then
  go through `LayoutManager` alone. Free sites grow only `FREE` layouts. `SettlementManager` settles a cell's site, plan
  and roads on first request (`SettlementCacheBranch`) and raises its revision on any layout edit; a hand placement is
  planned afresh and never cached.
- **Yards:** before a chunk's layouts are laid, `LayoutYardBranch` cuts and fills the land round every lot to that
  building's ground (`LayoutLotStruct.getGroundY`), per quarter of a block in half-block layers: level inside the
  lot's box and at its foot, then at most a half step every half block out to `LAYOUT_YARD_REACH_BLOCKS`, and never
  steeper than that from a road's edge either. Between two lots the nearer is followed. Columns a road, a wall or water
  holds stay as they are. It is a graded pad with a skirt, as terrain tools stamp under buildings.
  - **The numbers hang together:** two columns lie between a street and a lot, so `LAYOUT_LOT_TERRACE_BLOCKS` (1.5, at
    most two blocks once floors are whole) is the most a door may stand off its street and still be walked to in half
    steps. A door leaves half a block over a head, so the ground at its foot may lie half a step off its floor, no more.
  - `ConstructStampBranch.clearFootprint` clears down to a construct's lowest block only in columns it has a block in at
    ground level (`footprintGrounded`), and elsewhere, under eaves and arches, down to the ground.
  - **Not graded:** constructs that place themselves, are placed by hand or are built by a player, those that do not
    clear their terrain, buried ones, and the distant terrain, which shows the land as it was.
- **Passages:** `PassageManager` (`passagemanager/`, data in `passage/`) plans and cuts constructs of type `passage`.
  Planning (`PassagePlanBranch`, from the land or from a `LayoutExitStruct`) is one container run through
  `PassageSurveyBranch` (the site on a coarse grid; the heading, sideways shift and length that keep driest and most
  level), `PassageLineBranch` (the wander, widths, floor, walls as a run per height, the ledge) and
  `PassageFeatureBranch` (stream and its source, arches, bridges, boardwalks, alcoves, exits, stands), and ends in an
  immutable `PassagePathStruct` kept on the layout's plan. Cutting runs after world generation, chunk by chunk, from
  `LayoutStampBranch`: every passage of the place is sealed (`PassageCutBranch.seal`: its walls, shelves and floor laid
  solid in the land's rock), then every one cut, then their timber built (`PassageBuildBranch`). Keep that order: a
  passage sealed after another was cut would wall it shut. `ChunkWriteUtility.isFilled` tells rock from air; a cleared
  cell holds the Air block, never ID 0. The distant surface reads a passage as `LayoutSurfaceKind.SUNKEN`.
- **Dungeon exits:** the dungeon steps share two lists of `LayoutExitStruct` in `SettlementPlanAsyncContainer`, open and
  closed, whether a piece's connector or a passage left them, so pieces grow from passages and passages from pieces. A
  step opens the closed ones again as it starts. Only a piece's doorway is capped. A piece under the ground of a place
  with passages is refused where it would break the surface or cross one.
- **Roads:** `RoadManager.routePath()` routes a road over the land (`RoadRouteBranch`, sampling bare land only, never
  rivers, so routing never plans a river) and then plans it; `planPath()` plans a centreline the caller drew, as grids,
  rings and lanes keep their shape. Planning settles heights, bridges and tunnels once, so every chunk lays the same
  road, and writes only the chunk's own columns. A road never rides more than `ROAD_MAX_FILL_BLOCKS` over dry ground,
  and one without a tunnel never sinks more than `ROAD_MAX_CUT_BLOCKS` under it.
- **Rivers' meanders:** `RiverPlanBranch.windLine()` measures each node's valley room left and right and its flatness,
  then `RiverMeanderUtility` grows the bends; both hearts never move.
- **Drafting table and bench:** everything goes through `ConstructDraftManager`; the runtime only shows the sheet or the
  bench map and forwards input. The bench surveys on the map thread and hands back through `ConstructSiteInstance`.
- **Away lives:** `AwayLifeManager.resume` is the one way a returning character lives out its time away.
- **World items:** placement, removal, opening and replacement only through `WorldItemPlacementSystem`; space queries
  only through `WorldItemSpaceSystem`. Items draw as instanced composite buffers, one per item type per grid, so they
  need no retained calls; settlement pieces are blocks and draw with their chunks.
- **Items standing (`ITEM_STAND_DATA`):** `ItemStandBranch` commits a chunk's items and brings its residents in out to
  the NEAR range, before and further out than `ItemRenderBranch` draws them, so whoever lives beyond sight can walk into
  it and nobody reads the floor before its furniture stands. A chunk unloaded or restreamed takes both out again.
- **A shut door ajar:** an item whose bare-hand use turns it into another is a door. `swingItem` draws it as that other
  while the real one stays where it stands, `shutItem` draws it shut again; ajar it stops nobody and nothing is saved.
  `collectWalkBoxes` gives the pathfinder the solid items with the doors kept apart.
- **Blocks the weather changes under the players' eyes** go in one at a time through `BlockPlacementSystem.layCell`,
  `STORM_CELLS_PER_FRAME` a frame, recording nothing. Never restream a chunk for them: that takes out everybody and
  everything in it.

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

Batch 6 reviewed its 39 and moved one: the away life record, state `SaveManager` owns and hands out, is now
`AwayLifeRecordInstance`. The rest stay: parsed parts of one construct, architecture, layout, away life, furnishing
table or loot table (`Construct*Struct` parts, `ArchitectureWallStruct`, `LayoutRangeStruct`, `LayoutRoleStruct`,
`LayoutDungeonStruct`, `RoadBridgeStruct`, `RoadTunnelStruct`, `AwayLifeStageStruct`, `FurnishingSlotStruct`,
`LootEntryStruct`); plans made off the main thread in bulk and shared read-only (`LayoutPlanStruct`,
`SettlementPlanStruct`, `SettlementSiteStruct`, `SettlementCellStruct`, `RoadPathStruct`, `LayoutLotStruct`); one
planner's or query's scratch (`LayoutDraftStruct`, `RoadQueryStruct`, `LayoutSurfaceStruct`, `LayoutVisitStruct`,
`WorldItemCastStruct`, `WorldItemPlacementStruct`); the drafting table's blueprint and its undo snapshots
(`ConstructBlueprintStruct`, `ConstructDraftStoreyStruct`, `ConstructDraftRoofStruct`,
`ConstructDraftFurnitureStruct`); and the packed per-subchunk item record (`WorldItemStruct`).

## Traps

- **Generation is exact; speed never changes a world.** The benchmark checksums prove it; a deliberate change to the
  look (the baked placement noise at delivery 227) states its new checksums. Exact reuse only:
  `SurfacePointStruct` keeps the face tangent of the last U and V it resolved (reset on every new home);
  `resolveCellContent` finds the vein lattice point once per block for every vein it tries; settlement gathering
  folds each cell once per row (`SettlementCollectAsyncContainer.neighbourCells`) and keeps the layouts it finds in
  two sorted parallel lists (`putOrdered` binary-searches, an equal key replaces); a tree site asks
  `SettlementManager.isClaimedOrFelled` once, which gathers the layouts once for both checks at the larger margin;
  tree sites judge crowding from flat copies of their place and clearance (`TreeSiteAsyncContainer`); a cave region
  cell folds its point without the tangent (`SurfacePointStruct.resolveFace`); `GlobeUtility.foldPoint` returns at
  once for a point already on its face; content and coverings test a host block in an ID bitmask
  (`RegistryUtility.createIDMask`).
- `WorldStreamManager` must update before `WorldRenderManager`, and `WorldTickManager` after the stream.
- `MegaStreamManager.resolveMegaForChunk` touches a shared, unlocked registry: main thread only.
- Never save a block or covering ID; IDs differ between runs.
- `ChunkData` and `MegaData` link their required and next stages in a static block after every constant exists.
- A face's texture lies on the plane of its world normal (`TiledSampling.glsl`), never the texture face's: a turned
  block shows its north texture on an east face, and the wrong plane smears it. The encoded face gives only the spin.
- `ConstructDrawingBranch` packs open cells a border wider than drawn ones; read them back with `toOpenU`, `toOpenV`.
- Biomes, cave biomes and trees must all be loaded before the first chunk generates: the streaming threads only read.
- Anything derived from the biome field checks `BiomeManager.getRevision()`; a cache keyed without it goes stale.
- A `TreeImpostorStruct`'s atlases are gone once uploaded: write the impostor file before `applyImpostor()`, never
  after.
- Never seed a hash with a registry ID; biome and tree hashes start from `RegistryUtility.toNameSeed(name)`.
- Two bounds layouts: a footprint is `FOOTPRINT_MIN_U, MAX_U, MIN_V, MAX_V` (min and max across, then along), a
  drafting sheet's bounds `DRAFT_BOUND_MIN_U, MIN_V, MAX_U, MAX_V`. Index them only by those names.
- Threads: the generation methods of `ConstructManager`, `LayoutManager`, `RoadManager` and `SettlementManager` run on
  workers and only read published snapshots; `SettlementCacheBranch` cells are guarded by their map;
  `ConstructWeatheringBranch.isDown` runs on any thread with its storm hours under their own lock,
  `ConstructStormWatchBranch` on the main thread; the drafting table, the bench and away lives run on the main thread.
- Settlements settle again when the sum of the hand placement, layout and road construct revisions, with the biome
  revision, changes; the first three only rise, so their sum changes whenever any does.
- A world item enters its subchunk, its chunk's palette and the renderer in that order and leaves in reverse. A chunk's
  item palette is staged on the streaming thread under the chunk's lock and committed on the main thread as it reaches
  the renderer; a rebuilt palette holds new `WorldItemInstance`s.
- A container's loot is salted by the world, chunk and spot, so it holds the same loot every session.

## Setting notes

- **Globe.** A planet's map holds its six cube faces in the standard cube map order, each an image of its own, and its
  cube rotation turns the block grid's cube inside the globe, in degrees about X, Y and Z. Its canonical coordinates lay
  face after face along x a stride of face spans apart, with a margin of spans before and after each face, so a place
  measured past a face's edge still names that face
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
- **Place Spread, Heart, Stretch, Ocean, Legend, Province, Town and Cache.** How far off a cell's heart may stand, how
  many cells about a spot are asked, the width of a cell of places, seas, oceans, storied waters and provinces, how much
  water makes an ocean, how often and how far a water has a reputation, and the answers remembered. A heart of another
  kind counts as one cell farther, which is what bends a province's edge to the coast; an island farther than that from
  any land heart belongs to the sea's province.
- **Terrain Elevation.** A world's height layer is a grey image beside each face of its map, one level per world pixel,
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
- **Rivers.** A world drains over a grid of map cells, each shedding its biome's runoff down the lowest way to the sea;
  a cell whose gathered flow passes the threshold carries a river to the cell it drains into, traced over the ground
  between jittered hearts, smoothed by Chaikin corner cutting, wound across flat land and cut in by its biome. No river
  above ground runs below the highest tide, so where one meets the sea it pours over its lip when the tide falls; a
  reach a biome sends underground runs as a cave river.
- **River channels.** Width grows as the square root of the flow and depth as its 0.4 power (the hydraulic geometry of
  real rivers), through `RiverPathUtility.resolveHalfWidth` and `resolveDepth`; a biome scales both. Only the main river
  into a heart grows toward that heart's flow; a tributary keeps its own size to where it joins. `resolveSwell` widens
  and narrows a reach over about nine widths and `resolvePool` dips and lifts its bed, deeper in the narrows; both fade
  out at the hearts, so reaches always meet at one width. Depths are whole blocks, so the smallest streams stay even.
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
- **Tree Chop.** A level stroke's wedge in sub-voxels, and the share of a cross-section that must stand for wood to
  hold.
- **Construct Drawing.** A construct drawn at a land drafting table, in octants: each storey's height, how high its half
  walls, railings, doorways and windows reach above its floor, how a cell is packed (across, along, then a byte of its
  own: a stair's turn or a cell's wear), how steep a roof may be, and how wear crumbles a storey, the floor least and
  the top most; a turn steps east, south, west then north.
- **Construct Draft.** The drafting table's sheet of octant cells, the border kept clear round what is drawn, its zoom,
  the options it steps through and the materials and slots a new drawing starts with, by `ConstructDrawingRole`; the
  sheet's RGBA colours by `ConstructDraftLayer`.
- **Construct Site.** The builder's bench: a square of blocks about the player surveyed at a texel a block, the climb
  allowed where a construct's rules set none, the fit tints, the folder kept structures register under, the unlock a
  construct is built by, the restream reach in world image pixels, and the blocks a drawn storey rises.
- **Construct Stages and Construct Build.** The keys of `assets/constructstages/`; how a block's stage, height and
  material pack into the long the courses are sorted by, the fewest blocks to a course and how many courses a great
  building is cut into, the peg at a plot's corners and how far round it still counts as looked at.
- **Structure Bench and Structure Table.** The two screens' menus, entries, row templates and words; their paper,
  cursor and colours are the ship table's.
- **Construct Content, Tags and Slots.** The space a layer row leaves untouched, a footprint column with no solid block,
  the salts of furnishing and spawn rolls; the tag a road construct carries for each road kind and the salt an
  architecture's road is drawn with; a slot is `group/place`, a furniture slot a furnishing table in its folder.
- **Roads.** Centrelines a few blocks a point, bent by seeded harmonics, and the defaults of every optional road field.
- **Layouts and Dungeons.** How lots keep apart from each other and from roads, their ground and walls' battlements; the
  share of further exits a dungeon follows and how many pieces it tries on an open exit.
- **Settlements and Links.** One settlement cell per so many blocks each way, at most one settlement a margin inside
  it; how its ring, streets, lanes, wall, lots and trails are drawn; the roads east and south and their side trails.
- **World Placements and Menu Cameras.** A numbered layout (0 grows the cell's own) and the ground anchor height; how
  high a camera placement may look out from, its held yaw, and the main menu's view in a world without one.
- **Construct Weathering, Construct Storm Watch.** How often a gusting hour and a day of age strike a block, how long
  a break waits and at the latest, the days a record keeps, foresees and logs, the hours pieces are cleared and blocks
  set back, how many blocks make work for a hand and how many hands at most, the salts, and the sweep's reach round a
  player and pace. What a player broke of a settlement mends by the settlement works' own days, with the quarry and
  wood lot reach and size and the wood per tree.
- **World Items.** The days an item set down in play lies in a settlement or the wild before it is taken, its salt,
  and the save record keys.
- **Away Life.** The default entry, the search reach and spacing of a stage's construct, its claimed-ground gap and
  climb, how far a later stage stands from the first and a player may wander before a new life begins, the fewest days
  that count, the home reach, the default set-down days, and the salts.
