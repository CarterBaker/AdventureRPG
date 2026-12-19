package application.bootstrap.worldpipeline.awaylifemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.SurfacePointStruct;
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

    // Scratch — main thread
    private SurfacePointStruct home;
    private TerrainSurfaceSampleStruct sample;
    private ObjectArrayList<LayoutPlanStruct> layouts;
    private int[] footprint;
    private int[] taken;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.home = new SurfacePointStruct();
        this.sample = new TerrainSurfaceSampleStruct();
        this.layouts = new ObjectArrayList<>();
        this.footprint = new int[4];
        this.taken = new int[4];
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

    // A construct stood as a player's structure at the first anchor about a world block where it fits, the search
    // and its turn drawn by a seed; null when nowhere within reach takes it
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
        double start = BiomeFieldUtility.hash01(seed ^ WorldSetting.AWAY_LIFE_SITE_SALT) * Math.PI * 2.0;

        home.setCanonicalHome(worldHandle, centerX, centerZ);

        long chartX = home.toChartBlockX((long) Math.floor(centerX), (long) Math.floor(centerZ));
        long chartZ = home.toChartBlockZ((long) Math.floor(centerX), (long) Math.floor(centerZ));
        double margin = reach + constructHandle.getHorizontalReachBlocks()
                + WorldSetting.AWAY_LIFE_SITE_CLAIM_MARGIN_BLOCKS;

        settlementManager.collectLayouts(
                worldHandle, centerX - margin, centerZ - margin, centerX + margin, centerZ + margin, layouts);
        resolveFootprint(constructHandle, quarterTurns, footprint);

        for (int radius = 0; radius <= reach; radius += step) {

            int count = radius == 0 ? 1 : Math.max(8, (int) Math.ceil(Math.PI * 2.0 * radius / step));

            for (int k = 0; k < count; k++) {

                double angle = start + k * Math.PI * 2.0 / count;
                long anchorX = chartX + Math.round(Math.cos(angle) * radius);
                long anchorZ = chartZ + Math.round(Math.sin(angle) * radius);

                if (fits(worldHandle, constructHandle, anchorX, anchorZ))
                    return stand(worldHandle, constructHandle, anchorX, anchorZ, quarterTurns);
            }
        }

        return null;
    }

    // True when the footprint about an anchor of the chart stands wholly on dry ground claimed by nothing, clear of
    // every construct stood, within the climb the construct allows
    private boolean fits(WorldHandle worldHandle, ConstructHandle constructHandle, long anchorX, long anchorZ) {

        long minX = anchorX + footprint[0];
        long maxX = anchorX + footprint[1];
        long minZ = anchorZ + footprint[2];
        long maxZ = anchorZ + footprint[3];

        if (overlapsPlacements(worldManager.getPlacements(worldHandle), minX, maxX, minZ, maxZ)
                || overlapsPlacements(worldManager.getStructurePlacements(worldHandle), minX, maxX, minZ, maxZ))
            return false;

        int sampleStep = WorldSetting.AWAY_LIFE_SITE_SAMPLE_BLOCKS;
        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;

        for (long z = minZ; z <= maxZ; z = nextSample(z, maxZ, sampleStep)) {
            for (long x = minX; x <= maxX; x = nextSample(x, maxX, sampleStep)) {

                home.resolveBlock(x, z);

                double worldX = home.getCanonicalX();
                double worldZ = home.getCanonicalZ();

                worldGenerationManager.sampleSurface(worldHandle, worldX, worldZ, 1.0, sample);

                if (sample.isOpenWater() || sample.isLakeWater())
                    return false;

                if (!layouts.isEmpty() && layoutManager.isClaimed(
                        worldHandle, layouts, worldX, worldZ, WorldSetting.AWAY_LIFE_SITE_CLAIM_MARGIN_BLOCKS))
                    return false;

                low = Math.min(low, sample.getGroundHeightBlocks());
                high = Math.max(high, sample.getGroundHeightBlocks());
            }
        }

        int maxSlope = constructHandle.getRules().isSlopeLimited()
                ? constructHandle.getRules().getMaxSlopeBlocks()
                : WorldSetting.AWAY_LIFE_SITE_MAX_SLOPE_BLOCKS;

        return (int) Math.floor(high) - (int) Math.floor(low) <= maxSlope;
    }

    // The next column sampled across a span, its far edge always among them
    private static long nextSample(long at, long last, int step) {
        return at == last ? last + 1 : Math.min(last, at + step);
    }

    // True when any construct stood reaches the rectangle of the chart, kept a gap from it
    private boolean overlapsPlacements(WorldPlacementStruct[] placements, long minX, long maxX, long minZ, long maxZ) {

        int gap = WorldSetting.AWAY_LIFE_BESIDE_GAP_BLOCKS;

        for (int i = 0; i < placements.length; i++) {

            WorldPlacementStruct placement = placements[i];

            if (placement.getKind() != WorldPlacementKind.CONSTRUCT
                    || !constructManager.hasConstruct(placement.getName()))
                continue;

            long anchorX = home.toChartBlockX(placement.getWorldX(), placement.getWorldZ());
            long anchorZ = home.toChartBlockZ(placement.getWorldX(), placement.getWorldZ());
            int quarterTurns = Math.floorMod(
                    placement.getQuarterTurns() + home.resolveBlock(anchorX, anchorZ).getTurns(),
                    WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT);

            resolveFootprint(constructManager.getConstructHandleFromConstructName(placement.getName()),
                    quarterTurns, taken);

            if (anchorX + taken[1] + gap >= minX && anchorX + taken[0] - gap <= maxX
                    && anchorZ + taken[3] + gap >= minZ && anchorZ + taken[2] - gap <= maxZ)
                return true;
        }

        return false;
    }

    // The construct stood at an anchor of the chart, on its ground, turned from the chart's axes into the world's
    private WorldPlacementStruct stand(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            long anchorX,
            long anchorZ,
            int quarterTurns) {

        home.resolveBlock(anchorX, anchorZ);

        long worldX = home.getCanonicalBlockX();
        long worldZ = home.getCanonicalBlockZ();
        int anchorY = constructHandle.getYOffsetBlocks()
                + worldGenerationManager.probeGroundHeight(worldHandle, worldX, worldZ) + 1;

        return new WorldPlacementStruct(
                WorldPlacementKind.CONSTRUCT,
                constructHandle.getConstructName(),
                EngineSetting.DRAFTING_NAME_NONE,
                WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL,
                worldX,
                worldZ,
                Math.floorMod(quarterTurns - home.getTurns(), WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT),
                anchorY,
                0f,
                0f,
                0f);
    }

    // A construct's footprint about its anchor turned by quarter turns, as min and max across, then along
    private static void resolveFootprint(ConstructHandle constructHandle, int quarterTurns, int[] out) {
        out[0] = ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns);
        out[1] = ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns);
        out[2] = ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns);
        out[3] = ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns);
    }

    // Distance \\

    // How far apart two world blocks stand, measured in the chart about the first
    double distance(WorldHandle worldHandle, double fromX, double fromZ, long toX, long toZ) {

        home.setCanonicalHome(worldHandle, fromX, fromZ);

        long fromBlockX = (long) Math.floor(fromX);
        long fromBlockZ = (long) Math.floor(fromZ);
        double deltaX = home.toChartBlockX(toX, toZ) - home.toChartBlockX(fromBlockX, fromBlockZ);
        double deltaZ = home.toChartBlockZ(toX, toZ) - home.toChartBlockZ(fromBlockX, fromBlockZ);

        return Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
    }
}
