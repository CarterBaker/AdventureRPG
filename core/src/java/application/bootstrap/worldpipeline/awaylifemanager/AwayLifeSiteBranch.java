package application.bootstrap.worldpipeline.awaylifemanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AwayLifeSiteBranch extends BranchPackage {

    /*
     * Where a structure of a life made away stands, for AwayLifeManager. The
     * ground about a place is walked in widening rings, each starting at a
     * turn drawn by the stay, and the first anchor whose footprint, at its
     * drawn turn, stands wholly on dry ground, clear of every settlement and
     * road and of every construct of the world's and the players', with no
     * more climb under it than the construct allows, is taken: the ground is
     * sampled as the builder's bench samples it, in the chart of the place
     * so a globe's faces fold as they do there. The construct stands on the
     * ground of its anchor, as a player's structure, turned into the world's
     * axes. distance() measures between two world blocks in the same chart.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private SettlementManager settlementManager;
    private LayoutManager layoutManager;
    private ConstructManager constructManager;
    private WorldManager worldManager;

    // Scratch
    private SurfacePointStruct surfacePointStruct;
    private TerrainSurfaceSampleStruct terrainSurfaceSampleStruct;
    private ObjectArrayList<LayoutPlanStruct> layouts;
    private int[] footprint;
    private int[] taken;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.surfacePointStruct = new SurfacePointStruct();
        this.terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        this.layouts = new ObjectArrayList<>();
        this.footprint = new int[WorldSetting.FOOTPRINT_BOUNDS];
        this.taken = new int[WorldSetting.FOOTPRINT_BOUNDS];
    }

    @Override
    protected void get() {

        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.constructManager = get(ConstructManager.class);
        this.worldManager = get(WorldManager.class);
    }

    // Find \\

    WorldPlacementStruct find(
            WorldHandle worldHandle,
            double centerX,
            double centerZ,
            ConstructHandle constructHandle,
            long seed) {

        int reach = WorldSetting.AWAY_LIFE_SITE_REACH_BLOCKS;
        int step = WorldSetting.AWAY_LIFE_SITE_STEP_BLOCKS;
        int quarterTurns = Math.min(
                WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT - 1,
                (int) (BiomeFieldUtility.hash01(seed ^ WorldSetting.AWAY_LIFE_TURN_SALT)
                        * WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT));
        double start = BiomeFieldUtility.hash01(seed ^ WorldSetting.AWAY_LIFE_SITE_SALT)
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        surfacePointStruct.setCanonicalHome(worldHandle, centerX, centerZ);

        long chartX = surfacePointStruct.toChartBlockX((long) Math.floor(centerX), (long) Math.floor(centerZ));
        long chartZ = surfacePointStruct.toChartBlockZ((long) Math.floor(centerX), (long) Math.floor(centerZ));
        double margin = reach + constructHandle.getHorizontalReachBlocks()
                + WorldSetting.AWAY_LIFE_SITE_CLAIM_MARGIN_BLOCKS;

        settlementManager.collectLayouts(
                worldHandle, centerX - margin, centerZ - margin, centerX + margin, centerZ + margin, layouts);
        resolveFootprint(constructHandle, quarterTurns, footprint);

        for (int radius = 0; radius <= reach; radius += step) {

            int count = radius == 0 ? 1
                    : Math.max(WorldSetting.AWAY_LIFE_SITE_MIN_RING_SAMPLES,
                    (int) Math.ceil(EngineSetting.FULL_TURN_RADIANS_DOUBLE * radius / step));

            for (int k = 0; k < count; k++) {

                double angle = start + k * EngineSetting.FULL_TURN_RADIANS_DOUBLE / count;
                long anchorX = chartX + Math.round(Math.cos(angle) * radius);
                long anchorZ = chartZ + Math.round(Math.sin(angle) * radius);

                if (fits(worldHandle, constructHandle, anchorX, anchorZ))
                    return stand(worldHandle, constructHandle, anchorX, anchorZ, quarterTurns);
            }
        }

        return null;
    }

    private boolean fits(WorldHandle worldHandle, ConstructHandle constructHandle, long anchorX, long anchorZ) {

        long minX = anchorX + footprint[WorldSetting.FOOTPRINT_MIN_U];
        long maxX = anchorX + footprint[WorldSetting.FOOTPRINT_MAX_U];
        long minZ = anchorZ + footprint[WorldSetting.FOOTPRINT_MIN_V];
        long maxZ = anchorZ + footprint[WorldSetting.FOOTPRINT_MAX_V];

        if (overlapsPlacements(worldManager.getPlacements(worldHandle), minX, maxX, minZ, maxZ)
                || overlapsPlacements(worldManager.getStructurePlacements(worldHandle), minX, maxX, minZ, maxZ))
            return false;

        int sampleStep = WorldSetting.AWAY_LIFE_SITE_SAMPLE_BLOCKS;
        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;

        for (long z = minZ; z <= maxZ; z = nextSample(z, maxZ, sampleStep)) {
            for (long x = minX; x <= maxX; x = nextSample(x, maxX, sampleStep)) {

                surfacePointStruct.resolveBlock(x, z);

                double worldX = surfacePointStruct.getCanonicalX();
                double worldZ = surfacePointStruct.getCanonicalZ();

                worldGenerationManager.sampleSurface(worldHandle, worldX, worldZ, 1.0, terrainSurfaceSampleStruct);

                if (terrainSurfaceSampleStruct.isOpenWater() || terrainSurfaceSampleStruct.isLakeWater())
                    return false;

                if (!layouts.isEmpty() && layoutManager.isClaimed(
                        worldHandle, layouts, worldX, worldZ, WorldSetting.AWAY_LIFE_SITE_CLAIM_MARGIN_BLOCKS))
                    return false;

                low = Math.min(low, terrainSurfaceSampleStruct.getGroundHeightBlocks());
                high = Math.max(high, terrainSurfaceSampleStruct.getGroundHeightBlocks());
            }
        }

        int maxSlope = constructHandle.getRules().isSlopeLimited()
                ? constructHandle.getRules().getMaxSlopeBlocks()
                : WorldSetting.AWAY_LIFE_SITE_MAX_SLOPE_BLOCKS;

        return (int) Math.floor(high) - (int) Math.floor(low) <= maxSlope;
    }

    private static long nextSample(long at, long last, int step) {
        return at == last ? last + 1 : Math.min(last, at + step);
    }

    private boolean overlapsPlacements(WorldPlacementStruct[] placements, long minX, long maxX, long minZ, long maxZ) {

        int gap = WorldSetting.AWAY_LIFE_BESIDE_GAP_BLOCKS;

        for (int i = 0; i < placements.length; i++) {

            WorldPlacementStruct worldPlacementStruct = placements[i];

            if (worldPlacementStruct.getKind() != WorldPlacementKind.CONSTRUCT
                    || !constructManager.hasConstruct(worldPlacementStruct.getName()))
                continue;

            long anchorX = surfacePointStruct.toChartBlockX(worldPlacementStruct.getWorldX(),
                    worldPlacementStruct.getWorldZ());
            long anchorZ = surfacePointStruct.toChartBlockZ(worldPlacementStruct.getWorldX(),
                    worldPlacementStruct.getWorldZ());
            int quarterTurns = Math.floorMod(
                    worldPlacementStruct.getQuarterTurns()
                    + surfacePointStruct.resolveBlock(anchorX, anchorZ).getTurns(),
                    WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT);

            resolveFootprint(constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName()),
                    quarterTurns, taken);

            if (anchorX + taken[WorldSetting.FOOTPRINT_MAX_U] + gap >= minX && anchorX
                    + taken[WorldSetting.FOOTPRINT_MIN_U] - gap <= maxX
                    && anchorZ + taken[WorldSetting.FOOTPRINT_MAX_V] + gap >= minZ && anchorZ
                    + taken[WorldSetting.FOOTPRINT_MIN_V] - gap <= maxZ)
                return true;
        }

        return false;
    }

    private WorldPlacementStruct stand(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            long anchorX,
            long anchorZ,
            int quarterTurns) {

        surfacePointStruct.resolveBlock(anchorX, anchorZ);

        long worldX = surfacePointStruct.getCanonicalBlockX();
        long worldZ = surfacePointStruct.getCanonicalBlockZ();
        int anchorY = constructHandle.getYOffsetBlocks()
                + worldGenerationManager.probeGroundHeight(worldHandle, worldX, worldZ) + 1;

        return new WorldPlacementStruct(
                WorldPlacementKind.CONSTRUCT,
                constructHandle.getConstructName(),
                CraftingSetting.DRAFTING_NAME_NONE,
                WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL,
                worldX,
                worldZ,
                Math.floorMod(quarterTurns - surfacePointStruct.getTurns(), WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT),
                anchorY,
                0f,
                0f,
                0f,
                null);
    }

    private static void resolveFootprint(ConstructHandle constructHandle, int quarterTurns, int[] out) {

        out[WorldSetting.FOOTPRINT_MIN_U] = ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns);
        out[WorldSetting.FOOTPRINT_MAX_U] = ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns);
        out[WorldSetting.FOOTPRINT_MIN_V] = ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns);
        out[WorldSetting.FOOTPRINT_MAX_V] = ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns);
    }

    // Distance \\

    double distance(WorldHandle worldHandle, double fromX, double fromZ, long toX, long toZ) {

        surfacePointStruct.setCanonicalHome(worldHandle, fromX, fromZ);

        long fromBlockX = (long) Math.floor(fromX);
        long fromBlockZ = (long) Math.floor(fromZ);
        double deltaX = surfacePointStruct.toChartBlockX(toX, toZ)
                - surfacePointStruct.toChartBlockX(fromBlockX, fromBlockZ);
        double deltaZ = surfacePointStruct.toChartBlockZ(toX, toZ)
                - surfacePointStruct.toChartBlockZ(fromBlockX, fromBlockZ);

        return Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
    }
}
