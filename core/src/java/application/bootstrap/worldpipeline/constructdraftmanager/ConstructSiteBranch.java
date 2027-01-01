package application.bootstrap.worldpipeline.constructdraftmanager;

import java.util.Arrays;
import java.util.Objects;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.build.BuildStoreStruct;
import application.bootstrap.craftingpipeline.craftingmanager.CraftingManager;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.mappipeline.mapmanager.MapManager;
import application.bootstrap.mappipeline.util.MapShadeUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructJoinStruct;
import application.bootstrap.worldpipeline.construct.ConstructRulesStruct;
import application.bootstrap.worldpipeline.construct.ConstructSurfaceType;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructdraft.ConstructSiteInstance;
import application.bootstrap.worldpipeline.constructmanager.ConstructBuildManager;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldImagePointStruct;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.graphics.color.PackedColorUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructSiteBranch extends BranchPackage {

    /*
     * The builder's bench, for ConstructDraftManager. Opening it homes the
     * site on the chunk the player stands in and surveys the square about
     * them on the map thread, a texel a block: the ground sampled as the map
     * samples it and shaded alike, water marked, every block a settlement or
     * road claims or a placed construct of the world's covers taken, and
     * every block a structure the player placed covers owned by it, each
     * with its running sums. The structures offered are the player's own
     * kept ones and every simple construct or piece standing on land whose
     * build unlock the player holds, sorted by name, so a piece of a castle
     * or a dungeon found in the world can be built. Once a structure and its
     * turn are chosen every anchor is judged in a pass: its footprint within
     * the square, clear of everything taken, dry unless the construct takes
     * either, and its corners and anchor within the climb its rules allow,
     * or, set inside one of the player's own structures, its footprint within
     * that structure's on a storey it holds, standing on that floor. A piece
     * is also offered every open exit of the player's own pieces it joins by
     * an entrance, as the dungeon formula joins them, standing, turned and
     * raised where the join puts it, clear of everything taken and of the
     * player's other structures. The map is tinted green where the structure
     * fits and red where it does not.
     * Placing stands the construct at the cursor as a player's placement,
     * turned from the chart's axes into the world's, kept in the player's
     * saves, and streams the world and the map around it again. Only the
     * player's own placements can be taken down or picked up, which takes one
     * down and chooses its structure at its turn to be placed again; a
     * settlement's buildings are never theirs to take.
     */

    // Internal
    private ThreadHandle threadHandle;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;
    private WorldGenerationManager worldGenerationManager;
    private ConstructManager constructManager;
    private ConstructBuildManager constructBuildManager;
    private SettlementManager settlementManager;
    private LayoutManager layoutManager;
    private CraftingManager craftingManager;
    private MapManager mapManager;
    private ConstructSiteAsyncContainer siteContainer;

    // Scratch
    private GlobeFrameStruct globeFrameStruct;
    private SurfacePointStruct homeSurfacePointStruct;
    private WorldImagePointStruct worldImagePointStruct;
    private int[] bounds;
    private int[] ownerBounds;
    private int[] nestedBounds;
    private int[] joinBounds;
    private ConstructJoinStruct constructJoinStruct;

    // Hosts
    private int[] hostRects;
    private int[] hostTops;

    // Take Down
    private int takenTurns;
    private boolean takenKept;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.siteContainer = create(ConstructSiteAsyncContainer.class);
        this.globeFrameStruct = new GlobeFrameStruct();
        this.homeSurfacePointStruct = new SurfacePointStruct();
        this.worldImagePointStruct = new WorldImagePointStruct();
        this.bounds = new int[WorldSetting.FOOTPRINT_BOUNDS];
        this.ownerBounds = new int[WorldSetting.FOOTPRINT_BOUNDS];
        this.nestedBounds = new int[WorldSetting.FOOTPRINT_BOUNDS];
        this.joinBounds = new int[WorldSetting.FOOTPRINT_BOUNDS];
        this.constructJoinStruct = new ConstructJoinStruct();
        this.hostRects = new int[0];
        this.hostTops = new int[0];
    }

    @Override
    protected void get() {

        this.threadHandle = getThreadHandleFromThreadName(MapSetting.MAP_THREAD_NAME);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.constructManager = get(ConstructManager.class);
        this.constructBuildManager = get(ConstructBuildManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.craftingManager = get(CraftingManager.class);
        this.mapManager = get(MapManager.class);
    }

    // Open \\

    boolean open(ConstructSiteInstance constructSiteInstance, EntityInstance entityInstance) {

        if (constructSiteInstance.getSurveyState() == WorldSetting.CONSTRUCT_SITE_SURVEY_RUNNING)
            return false;

        GridInstance gridInstance = worldStreamManager.getGridForFocal(entityInstance);

        if (gridInstance == null)
            return false;

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        Vector3 position = worldPositionStruct.getPosition();

        gridInstance.resolveFrame(chunkCoordinate, globeFrameStruct);
        constructSiteInstance.home(
                entityInstance.getWorldHandle(),
                chunkCoordinate,
                globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns(),
                (long) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + (long) position.x,
                (long) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + (long) position.z,
                entityInstance);
        constructSiteInstance.setStatus(WorldSetting.CONSTRUCT_SITE_STATUS_SURVEYING);
        collectOffered(constructSiteInstance, entityInstance);
        survey(constructSiteInstance);

        return true;
    }

    private void collectOffered(ConstructSiteInstance constructSiteInstance, EntityInstance entityInstance) {

        ObjectArrayList<String> constructNames = constructSiteInstance.getConstructNames();
        ObjectArrayList<String> labels = constructSiteInstance.getLabels();
        ConstructHandle[] constructHandles = constructManager.getConstructHandles();

        constructNames.clear();
        labels.clear();

        for (int i = 0; i < constructHandles.length; i++)
            if (isOffered(constructHandles[i], entityInstance))
                constructNames.add(constructHandles[i].getConstructName());

        constructNames.sort((first, second) -> toLabel(first).compareToIgnoreCase(toLabel(second)));

        for (int i = 0; i < constructNames.size(); i++)
            labels.add(toLabel(constructNames.get(i)));

        constructSiteInstance.setChosen(constructNames.isEmpty() ? EngineSetting.INDEX_NOT_FOUND : 0);
        constructSiteInstance.setTurns(0);
    }

    private boolean isOffered(ConstructHandle constructHandle, EntityInstance entityInstance) {

        String constructName = constructHandle.getConstructName();
        ConstructSurfaceType surfaceType = constructHandle.getRules().getSurfaceType();

        if (constructHandle.getType() != ConstructType.SIMPLE && constructHandle.getType() != ConstructType.PARTIAL
                || surfaceType == ConstructSurfaceType.CAVE
                || surfaceType == ConstructSurfaceType.UNDERWATER)
            return false;

        return constructName.startsWith(WorldSetting.CONSTRUCT_SAVED_FOLDER)
                || !craftingManager.isLocked(
                        entityInstance,
                        WorldSetting.CONSTRUCT_SITE_UNLOCK_PREFIX + constructName,
                        CraftingSetting.DISCOVERY_PREFIX_CONSTRUCT + constructName);
    }

    static String toLabel(String constructName) {
        return DraftNameUtility.toWords(
                constructName.substring(constructName.lastIndexOf(EngineSetting.PATH_SEPARATOR) + 1));
    }

    // Survey \\

    private void survey(ConstructSiteInstance constructSiteInstance) {
        executeAsync(threadHandle, () -> {

            ConstructSiteAsyncContainer scratch = siteContainer.getInstance();

            try {
                scratch.surfacePointStruct.setHome(
                        constructSiteInstance.getWorldHandle(), constructSiteInstance.getHomeChunk(),
                        constructSiteInstance.getHomeCanonicalChunk(), constructSiteInstance.getHomeTurns());
                gatherLayouts(scratch, constructSiteInstance);
                sampleGround(scratch, constructSiteInstance);
                shadeGround(constructSiteInstance);
                takePlacements(scratch, constructSiteInstance,
                        worldManager.getPlacements(constructSiteInstance.getWorldHandle()), false);
                takePlacements(scratch, constructSiteInstance,
                        worldManager.getStructurePlacements(constructSiteInstance.getWorldHandle()), true);
                stampOwners(constructSiteInstance, scratch.footprint);
                buildSums(constructSiteInstance);
            } finally {
                scratch.reset();
                constructSiteInstance.finishSurvey();
            }
        });
    }

    private void gatherLayouts(ConstructSiteAsyncContainer scratch, ConstructSiteInstance constructSiteInstance) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        double minX = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;

        for (int corner = 0; corner < WorldSetting.FOOTPRINT_CORNERS; corner++) {

            scratch.surfacePointStruct.resolveBlock(
                    constructSiteInstance.getOriginX() + (corner & 1) * (size - 1),
                    constructSiteInstance.getOriginZ() + (corner >> 1) * (size - 1));
            minX = Math.min(minX, scratch.surfacePointStruct.getCanonicalX());
            minZ = Math.min(minZ, scratch.surfacePointStruct.getCanonicalZ());
            maxX = Math.max(maxX, scratch.surfacePointStruct.getCanonicalX());
            maxZ = Math.max(maxZ, scratch.surfacePointStruct.getCanonicalZ());
        }

        settlementManager.collectLayouts(constructSiteInstance.getWorldHandle(), minX, minZ, maxX, maxZ,
                scratch.layouts);
    }

    private void sampleGround(ConstructSiteAsyncContainer scratch, ConstructSiteInstance constructSiteInstance) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        WorldHandle worldHandle = constructSiteInstance.getWorldHandle();
        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = scratch.terrainSurfaceSampleStruct;
        float[] heights = constructSiteInstance.getHeights();
        int[] colors = constructSiteInstance.getColors();
        boolean[] water = constructSiteInstance.getWater();
        boolean[] taken = constructSiteInstance.getTaken();

        for (int v = 0; v < size; v++) {
            for (int u = 0; u < size; u++) {

                int texel = v * size + u;

                scratch.surfacePointStruct.resolveBlock(constructSiteInstance.getOriginX() + u,
                        constructSiteInstance.getOriginZ() + v);

                double worldX = scratch.surfacePointStruct.getCanonicalX();
                double worldZ = scratch.surfacePointStruct.getCanonicalZ();

                worldGenerationManager.sampleSurface(worldHandle, worldX, worldZ, 1.0, terrainSurfaceSampleStruct);
                heights[texel] = terrainSurfaceSampleStruct.getGroundHeightBlocks();
                water[texel] = terrainSurfaceSampleStruct.isOpenWater() || terrainSurfaceSampleStruct.isLakeWater();
                colors[texel] = water[texel]
                        ? MapShadeUtility.shadeWater(
                                terrainSurfaceSampleStruct.getTopColor(),
                                terrainSurfaceSampleStruct.getWaterSurfaceBlocks() - heights[texel])
                        : terrainSurfaceSampleStruct.getTopColor();
                taken[texel] = !scratch.layouts.isEmpty()
                        && layoutManager.isClaimed(worldHandle, scratch.layouts, worldX, worldZ, 0.0);

                if (taken[texel])
                    colors[texel] = sampleLayoutColor(scratch, worldHandle, worldX, worldZ, colors[texel]);
            }
        }
    }

    private int sampleLayoutColor(
            ConstructSiteAsyncContainer scratch,
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            int groundColor) {

        layoutManager.sampleSurface(
                worldHandle, scratch.layouts, worldX, worldZ, WorldSetting.BLOCK_CENTER_OFFSET,
                scratch.layoutSurfaceStruct);

        return scratch.layoutSurfaceStruct.getKind().isColored()
                ? scratch.layoutSurfaceStruct.getTopColor() : groundColor;
    }

    private void shadeGround(ConstructSiteInstance constructSiteInstance) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        float[] heights = constructSiteInstance.getHeights();
        int[] colors = constructSiteInstance.getColors();
        boolean[] water = constructSiteInstance.getWater();

        for (int v = 0; v < size; v++) {
            for (int u = 0; u < size; u++) {

                int texel = v * size + u;

                if (water[texel])
                    continue;

                float slopeX = (heights[v * size + Math.min(size - 1, u + 1)]
                        - heights[v * size + Math.max(0, u - 1)]) * EngineSetting.HALF;
                float slopeZ = (heights[Math.min(size - 1, v + 1) * size + u]
                        - heights[Math.max(0, v - 1) * size + u]) * EngineSetting.HALF;

                colors[texel] = MapShadeUtility.shadeLand(
                        colors[texel], colors[texel], slopeX, slopeZ,
                        MapSetting.MAP_LIGHT_X, MapSetting.MAP_LIGHT_Z, 1f);
            }
        }
    }

    private void takePlacements(
            ConstructSiteAsyncContainer scratch,
            ConstructSiteInstance constructSiteInstance,
            WorldPlacementStruct[] placements,
            boolean players) {

        SurfacePointStruct surfacePointStruct = scratch.surfacePointStruct;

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
            ConstructHandle constructHandle =
                    constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName());
            long anchorU = anchorX - constructSiteInstance.getOriginX();
            long anchorV = anchorZ - constructSiteInstance.getOriginZ();

            if (!players)
                takeFootprint(constructSiteInstance, constructHandle, quarterTurns, anchorU, anchorV,
                        scratch.footprint);
            else if (reachesSquare(constructHandle, quarterTurns, anchorU, anchorV, scratch.footprint))
                constructSiteInstance.addPlacement(worldPlacementStruct, (int) anchorU, (int) anchorV, quarterTurns);
        }
    }

    private static boolean reachesSquare(
            ConstructHandle constructHandle,
            int quarterTurns,
            long anchorU,
            long anchorV,
            int[] footprint) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;

        resolveBounds(constructHandle, quarterTurns, footprint);

        return anchorU + footprint[WorldSetting.FOOTPRINT_MAX_U] >= 0 && anchorU
                + footprint[WorldSetting.FOOTPRINT_MIN_U] < size
                && anchorV + footprint[WorldSetting.FOOTPRINT_MAX_V] >= 0 && anchorV
                + footprint[WorldSetting.FOOTPRINT_MIN_V] < size;
    }

    private void takeFootprint(
            ConstructSiteInstance constructSiteInstance,
            ConstructHandle constructHandle,
            int quarterTurns,
            long anchorU,
            long anchorV,
            int[] footprint) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        boolean[] taken = constructSiteInstance.getTaken();

        resolveBounds(constructHandle, quarterTurns, footprint);

        long minU = Math.max(0, anchorU + footprint[WorldSetting.FOOTPRINT_MIN_U]);
        long maxU = Math.min(size - 1, anchorU + footprint[WorldSetting.FOOTPRINT_MAX_U]);
        long minV = Math.max(0, anchorV + footprint[WorldSetting.FOOTPRINT_MIN_V]);
        long maxV = Math.min(size - 1, anchorV + footprint[WorldSetting.FOOTPRINT_MAX_V]);

        for (long v = minV; v <= maxV; v++)
            for (long u = minU; u <= maxU; u++)
                taken[(int) v * size + (int) u] = true;
    }

    private void stampOwners(ConstructSiteInstance constructSiteInstance, int[] rect) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int[] owners = constructSiteInstance.getOwners();
        boolean[] owned = constructSiteInstance.getOwned();

        Arrays.fill(owners, EngineSetting.INDEX_NOT_FOUND);
        Arrays.fill(owned, false);

        for (int index = 0; index < constructSiteInstance.getPlacementCount(); index++) {

            resolvePlacedRect(constructSiteInstance, index, rect);

            for (int v = Math.max(0, rect[WorldSetting.FOOTPRINT_MIN_V]); v <= Math.min(size - 1,
                    rect[WorldSetting.FOOTPRINT_MAX_V]); v++) {
                for (int u = Math.max(0, rect[WorldSetting.FOOTPRINT_MIN_U]); u <= Math.min(size - 1,
                        rect[WorldSetting.FOOTPRINT_MAX_U]); u++) {
                    owners[v * size + u] = index;
                    owned[v * size + u] = true;
                }
            }
        }
    }

    private void resolvePlacedRect(ConstructSiteInstance constructSiteInstance, int index, int[] out) {

        resolveBounds(resolvePlacedHandle(constructSiteInstance, index), constructSiteInstance.getPlacedTurns(index),
                out);
        out[WorldSetting.FOOTPRINT_MIN_U] += constructSiteInstance.getPlacedU(index);
        out[WorldSetting.FOOTPRINT_MAX_U] += constructSiteInstance.getPlacedU(index);
        out[WorldSetting.FOOTPRINT_MIN_V] += constructSiteInstance.getPlacedV(index);
        out[WorldSetting.FOOTPRINT_MAX_V] += constructSiteInstance.getPlacedV(index);
    }

    private ConstructHandle resolvePlacedHandle(ConstructSiteInstance constructSiteInstance, int index) {
        return constructManager.getConstructHandleFromConstructName(constructSiteInstance.getPlacement(
                index).getName());
    }

    private void buildSums(ConstructSiteInstance constructSiteInstance) {

        buildSums(constructSiteInstance.getWater(), constructSiteInstance.getWaterSums());
        buildSums(constructSiteInstance.getTaken(), constructSiteInstance.getTakenSums());
        buildSums(constructSiteInstance.getOwned(), constructSiteInstance.getOwnedSums());
    }

    private static void buildSums(boolean[] cells, int[] sums) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int stride = size + 1;

        for (int v = 0; v < size; v++) {

            int row = 0;

            for (int u = 0; u < size; u++) {
                row += cells[v * size + u] ? 1 : 0;
                sums[(v + 1) * stride + u + 1] = sums[v * stride + u + 1] + row;
            }
        }
    }

    private static int sumRect(int[] sums, int minU, int minV, int maxU, int maxV) {

        int stride = WorldSetting.CONSTRUCT_SITE_BLOCKS + 1;

        return sums[(maxV + 1) * stride + maxU + 1] - sums[minV * stride + maxU + 1]
                - sums[(maxV + 1) * stride + minU] + sums[minV * stride + minU];
    }

    // Choice \\

    void step(ConstructSiteInstance constructSiteInstance, int step) {

        int count = constructSiteInstance.getConstructNames().size();

        if (count > 0)
            constructSiteInstance.setChosen(Math.floorMod(constructSiteInstance.getChosen() + step, count));
    }

    void choose(ConstructSiteInstance constructSiteInstance, String constructName) {

        int index = constructSiteInstance.getConstructNames().indexOf(constructName);

        if (index != EngineSetting.INDEX_NOT_FOUND)
            constructSiteInstance.setChosen(index);
    }

    void turn(ConstructSiteInstance constructSiteInstance, int step) {
        constructSiteInstance.setTurns(Math.floorMod(constructSiteInstance.getTurns() + step,
                WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT));
    }

    void stepLevel(ConstructSiteInstance constructSiteInstance, int step) {
        constructSiteInstance.setLevel(Math.max(0,
                Math.min(WorldSetting.CONSTRUCT_DRAFT_MAX_STOREYS - 1, constructSiteInstance.getLevel() + step)));
    }

    // Fit \\

    private void price(ConstructSiteInstance constructSiteInstance) {

        String constructName = constructSiteInstance.hasChosen() ? constructSiteInstance.getChosenName() : null;

        if (Objects.equals(constructName, constructSiteInstance.getPricedName()))
            return;

        constructSiteInstance.setPrice(constructName, constructName == null
                ? CraftingSetting.DRAFTING_STATUS_NONE
                : constructBuildManager.describeCost(
                        constructManager.getConstructHandleFromConstructName(constructName)));
    }

    void update(ConstructSiteInstance constructSiteInstance) {

        if (!constructSiteInstance.isSurveyed() || !constructSiteInstance.isFitStale())
            return;

        if (constructSiteInstance.getStatus().equals(WorldSetting.CONSTRUCT_SITE_STATUS_SURVEYING))
            constructSiteInstance.setStatus(constructSiteInstance.hasChosen()
                    ? CraftingSetting.DRAFTING_STATUS_NONE
                    : WorldSetting.CONSTRUCT_SITE_STATUS_NOTHING);

        price(constructSiteInstance);
        resolveFits(constructSiteInstance);
        draw(constructSiteInstance);
        constructSiteInstance.clearFitStale();
    }

    private void resolveFits(ConstructSiteInstance constructSiteInstance) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        boolean[] fits = constructSiteInstance.getFits();

        if (!constructSiteInstance.hasChosen()) {
            Arrays.fill(fits, false);
            constructSiteInstance.setFootprint(0, 0, 0, 0);
            constructSiteInstance.clearJoins();
            return;
        }

        ConstructHandle constructHandle =
                constructManager.getConstructHandleFromConstructName(constructSiteInstance.getChosenName());
        ConstructRulesStruct constructRulesStruct = constructHandle.getRules();
        int maxSlope = constructRulesStruct.isSlopeLimited()
                ? constructRulesStruct.getMaxSlopeBlocks()
                : WorldSetting.CONSTRUCT_SITE_MAX_SLOPE_BLOCKS;
        boolean dryOnly = constructRulesStruct.getSurfaceType() == ConstructSurfaceType.LAND;

        resolveBounds(constructHandle, constructSiteInstance.getTurns(), bounds);
        constructSiteInstance.setFootprint(bounds[WorldSetting.FOOTPRINT_MIN_U], bounds[WorldSetting.FOOTPRINT_MAX_U],
                bounds[WorldSetting.FOOTPRINT_MIN_V], bounds[WorldSetting.FOOTPRINT_MAX_V]);
        resolveHosts(constructSiteInstance);

        for (int v = 0; v < size; v++)
            for (int u = 0; u < size; u++)
                fits[v * size + u] = fits(constructSiteInstance, u, v, maxSlope, dryOnly);

        resolveJoins(constructSiteInstance, constructHandle);
    }

    private void resolveJoins(ConstructSiteInstance constructSiteInstance, ConstructHandle constructHandle) {

        ConstructConnectorStruct[] entrances = constructHandle.getConnectors();

        constructSiteInstance.clearJoins();

        if (entrances.length == 0)
            return;

        for (int host = 0; host < constructSiteInstance.getPlacementCount(); host++) {

            ConstructConnectorStruct[] exits = resolvePlacedHandle(constructSiteInstance, host).getConnectors();

            if (exits.length == 0)
                continue;

            int hostY = resolvePlacedY(constructSiteInstance, host);

            for (int e = 0; e < exits.length; e++)
                for (int k = 0; k < entrances.length; k++)
                    if (exits[e].joins(entrances[k])
                            && addJoin(constructSiteInstance, constructHandle, host, hostY, exits[e], entrances[k]))
                        break;
        }
    }

    private boolean addJoin(
            ConstructSiteInstance constructSiteInstance,
            ConstructHandle constructHandle,
            int host,
            int hostY,
            ConstructConnectorStruct exitConstructConnectorStruct,
            ConstructConnectorStruct entranceConstructConnectorStruct) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int[] owners = constructSiteInstance.getOwners();

        ConstructPlacementUtility.resolveJoin(
                constructSiteInstance.getPlacedU(host), hostY, constructSiteInstance.getPlacedV(host),
                constructSiteInstance.getPlacedTurns(host), exitConstructConnectorStruct,
                entranceConstructConnectorStruct, constructJoinStruct);
        resolveBounds(constructHandle, constructJoinStruct.getQuarterTurns(), joinBounds);

        int anchorU = (int) constructJoinStruct.getX();
        int anchorV = (int) constructJoinStruct.getZ();

        joinBounds[WorldSetting.FOOTPRINT_MIN_U] += anchorU;
        joinBounds[WorldSetting.FOOTPRINT_MAX_U] += anchorU;
        joinBounds[WorldSetting.FOOTPRINT_MIN_V] += anchorV;
        joinBounds[WorldSetting.FOOTPRINT_MAX_V] += anchorV;

        if (joinBounds[WorldSetting.FOOTPRINT_MIN_U] < 0 || joinBounds[WorldSetting.FOOTPRINT_MIN_V] < 0
                || joinBounds[WorldSetting.FOOTPRINT_MAX_U] >= size || joinBounds[WorldSetting.FOOTPRINT_MAX_V] >= size
                || sumRect(constructSiteInstance.getTakenSums(), joinBounds[WorldSetting.FOOTPRINT_MIN_U],
                joinBounds[WorldSetting.FOOTPRINT_MIN_V], joinBounds[WorldSetting.FOOTPRINT_MAX_U],
                joinBounds[WorldSetting.FOOTPRINT_MAX_V]) != 0)
            return false;

        for (int v = joinBounds[WorldSetting.FOOTPRINT_MIN_V]; v <= joinBounds[WorldSetting.FOOTPRINT_MAX_V]; v++) {
            for (int u = joinBounds[WorldSetting.FOOTPRINT_MIN_U]; u <= joinBounds[WorldSetting.FOOTPRINT_MAX_U]; u++) {

                int owner = owners[v * size + u];

                if (owner != EngineSetting.INDEX_NOT_FOUND && owner != host)
                    return false;
            }
        }

        constructSiteInstance.addJoin(anchorU, anchorV, constructJoinStruct.getY(),
                constructJoinStruct.getQuarterTurns(), joinBounds);

        return true;
    }

    private void resolveHosts(ConstructSiteInstance constructSiteInstance) {

        int count = constructSiteInstance.getPlacementCount();

        if (hostRects.length < count * WorldSetting.FOOTPRINT_BOUNDS) {
            this.hostRects = new int[count * WorldSetting.FOOTPRINT_BOUNDS];
            this.hostTops = new int[count];
        }

        for (int index = 0; index < count; index++) {
            resolvePlacedRect(constructSiteInstance, index, ownerBounds);
            System.arraycopy(ownerBounds, 0, hostRects, index * WorldSetting.FOOTPRINT_BOUNDS,
                    WorldSetting.FOOTPRINT_BOUNDS);
            hostTops[index] = resolvePlacedHandle(constructSiteInstance, index).getMaxOffsetY();
        }
    }

    private boolean fits(ConstructSiteInstance constructSiteInstance, int u, int v, int maxSlope, boolean dryOnly) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int minU = u + bounds[WorldSetting.FOOTPRINT_MIN_U];
        int maxU = u + bounds[WorldSetting.FOOTPRINT_MAX_U];
        int minV = v + bounds[WorldSetting.FOOTPRINT_MIN_V];
        int maxV = v + bounds[WorldSetting.FOOTPRINT_MAX_V];

        if (minU < 0 || minV < 0 || maxU >= size || maxV >= size)
            return false;

        int host = constructSiteInstance.getOwners()[v * size + u];

        if (host != EngineSetting.INDEX_NOT_FOUND)
            return fitsInside(constructSiteInstance, host, minU, minV, maxU, maxV);

        if (constructSiteInstance.getLevel() != 0)
            return false;

        if (sumRect(constructSiteInstance.getTakenSums(), minU, minV, maxU, maxV) != 0
                || sumRect(constructSiteInstance.getOwnedSums(), minU, minV, maxU, maxV) != 0
                || dryOnly && sumRect(constructSiteInstance.getWaterSums(), minU, minV, maxU, maxV) != 0)
            return false;

        float[] heights = constructSiteInstance.getHeights();
        float anchor = heights[v * size + u];
        float low = Math.min(anchor, Math.min(
                Math.min(heights[minV * size + minU], heights[minV * size + maxU]),
                Math.min(heights[maxV * size + minU], heights[maxV * size + maxU])));
        float high = Math.max(anchor, Math.max(
                Math.max(heights[minV * size + minU], heights[minV * size + maxU]),
                Math.max(heights[maxV * size + minU], heights[maxV * size + maxU])));

        return (int) Math.floor(high) - (int) Math.floor(low) <= maxSlope;
    }

    private boolean fitsInside(
            ConstructSiteInstance constructSiteInstance,
            int host,
            int minU,
            int minV,
            int maxU,
            int maxV) {

        int rect = host * WorldSetting.FOOTPRINT_BOUNDS;

        return minU >= hostRects[rect + WorldSetting.FOOTPRINT_MIN_U]
                && maxU <= hostRects[rect + WorldSetting.FOOTPRINT_MAX_U]
                && minV >= hostRects[rect + WorldSetting.FOOTPRINT_MIN_V]
                && maxV <= hostRects[rect + WorldSetting.FOOTPRINT_MAX_V]
                && constructSiteInstance.getLevel() * WorldSetting.CONSTRUCT_SITE_STOREY_BLOCKS <= hostTops[host];
    }

    private static void resolveBounds(ConstructHandle constructHandle, int quarterTurns, int[] out) {

        int firstU = ConstructPlacementUtility.rotateX(
                constructHandle.getMinOffsetX(), constructHandle.getMinOffsetZ(), quarterTurns);
        int firstV = ConstructPlacementUtility.rotateZ(
                constructHandle.getMinOffsetX(), constructHandle.getMinOffsetZ(), quarterTurns);
        int secondU = ConstructPlacementUtility.rotateX(
                constructHandle.getMaxOffsetX(), constructHandle.getMaxOffsetZ(), quarterTurns);
        int secondV = ConstructPlacementUtility.rotateZ(
                constructHandle.getMaxOffsetX(), constructHandle.getMaxOffsetZ(), quarterTurns);

        out[WorldSetting.FOOTPRINT_MIN_U] = Math.min(firstU, secondU);
        out[WorldSetting.FOOTPRINT_MAX_U] = Math.max(firstU, secondU);
        out[WorldSetting.FOOTPRINT_MIN_V] = Math.min(firstV, secondV);
        out[WorldSetting.FOOTPRINT_MAX_V] = Math.max(firstV, secondV);
    }

    private void draw(ConstructSiteInstance constructSiteInstance) {

        int texels = WorldSetting.CONSTRUCT_SITE_BLOCKS * WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int[] colors = constructSiteInstance.getColors();
        boolean[] owned = constructSiteInstance.getOwned();
        boolean[] fits = constructSiteInstance.getFits();
        int[] joinAt = constructSiteInstance.getJoinAt();
        byte[] pixels = constructSiteInstance.getPixels();

        for (int texel = 0; texel < texels; texel++) {

            int color = colors[texel];

            if (constructSiteInstance.hasChosen() && (fits[texel] || joinAt[texel] != EngineSetting.INDEX_NOT_FOUND))
                color = PackedColorUtility.mix(
                        color, WorldSetting.CONSTRUCT_SITE_COLOR_FITS, WorldSetting.CONSTRUCT_SITE_TINT);
            else if (owned[texel])
                color = PackedColorUtility.mix(
                        color, WorldSetting.CONSTRUCT_SITE_COLOR_OWNED, WorldSetting.CONSTRUCT_SITE_TINT);
            else if (constructSiteInstance.hasChosen())
                color = PackedColorUtility.mix(
                        color, WorldSetting.CONSTRUCT_SITE_COLOR_REFUSED, WorldSetting.CONSTRUCT_SITE_TINT);

            MapShadeUtility.writeTexel(pixels, texel, color);
        }
    }

    // Place \\

    void place(ConstructSiteInstance constructSiteInstance) {

        if (!constructSiteInstance.hasChosen()) {
            constructSiteInstance.setStatus(WorldSetting.CONSTRUCT_SITE_REFUSAL_UNCHOSEN);
            return;
        }

        if (!constructSiteInstance.isSurveyed() || !constructSiteInstance.fitsAtCursor()) {
            constructSiteInstance.setStatus(WorldSetting.CONSTRUCT_SITE_REFUSAL_GROUND);
            return;
        }

        WorldHandle worldHandle = constructSiteInstance.getWorldHandle();
        ConstructHandle constructHandle =
                constructManager.getConstructHandleFromConstructName(constructSiteInstance.getChosenName());
        int joined = constructSiteInstance.getJoinAtCursor();
        boolean joining = joined != EngineSetting.INDEX_NOT_FOUND;
        int anchorU = joining ? constructSiteInstance.getJoinU(joined) : constructSiteInstance.getCursorU();
        int anchorV = joining ? constructSiteInstance.getJoinV(joined) : constructSiteInstance.getCursorV();
        int quarterTurns = constructSiteInstance.getCursorTurns();
        long anchorX = constructSiteInstance.getOriginX() + anchorU;
        long anchorZ = constructSiteInstance.getOriginZ() + anchorV;

        homeSurfacePointStruct.setHome(worldHandle, constructSiteInstance.getHomeChunk(),
                constructSiteInstance.getHomeCanonicalChunk(), constructSiteInstance.getHomeTurns());

        int anchorY = joining ? constructSiteInstance.getJoinY(joined)
                : resolveAnchorY(constructSiteInstance, constructHandle, anchorX, anchorZ);

        homeSurfacePointStruct.resolveBlock(anchorX, anchorZ);

        WorldPlacementStruct worldPlacementStruct = new WorldPlacementStruct(
                WorldPlacementKind.CONSTRUCT,
                constructSiteInstance.getChosenName(),
                CraftingSetting.DRAFTING_NAME_NONE,
                WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL,
                homeSurfacePointStruct.getCanonicalBlockX(),
                homeSurfacePointStruct.getCanonicalBlockZ(),
                Math.floorMod(quarterTurns - homeSurfacePointStruct.getTurns(),
                WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT),
                anchorY,
                0f,
                0f,
                0f,
                new BuildStoreStruct());
        boolean kept = worldManager.addStructurePlacement(worldHandle, worldPlacementStruct);

        constructSiteInstance.addPlacement(worldPlacementStruct, anchorU, anchorV, quarterTurns);
        refreshOwners(constructSiteInstance);
        restream(worldHandle, worldPlacementStruct);
        constructSiteInstance.setStatus(kept
                ? WorldSetting.CONSTRUCT_SITE_STATUS_PLACED
                + constructSiteInstance.getLabels().get(constructSiteInstance.getChosen())
                : WorldSetting.CONSTRUCT_SITE_STATUS_NOT_KEPT);
    }

    private int resolveAnchorY(
            ConstructSiteInstance constructSiteInstance,
            ConstructHandle constructHandle,
            long anchorX,
            long anchorZ) {

        int host = constructSiteInstance.getOwnerAtCursor();

        return constructHandle.getYOffsetBlocks() + (host != EngineSetting.INDEX_NOT_FOUND
                ? resolvePlacedY(constructSiteInstance, host) + constructSiteInstance.getLevel()
                * WorldSetting.CONSTRUCT_SITE_STOREY_BLOCKS
                : resolveGroundY(constructSiteInstance.getWorldHandle(), anchorX, anchorZ));
    }

    private int resolvePlacedY(ConstructSiteInstance constructSiteInstance, int index) {

        WorldPlacementStruct worldPlacementStruct = constructSiteInstance.getPlacement(index);

        if (worldPlacementStruct.hasAnchorY())
            return worldPlacementStruct.getAnchorY();

        return resolvePlacedHandle(constructSiteInstance, index).getYOffsetBlocks() + resolveGroundY(
                constructSiteInstance.getWorldHandle(),
                constructSiteInstance.getOriginX() + constructSiteInstance.getPlacedU(index),
                constructSiteInstance.getOriginZ() + constructSiteInstance.getPlacedV(index));
    }

    private int resolveGroundY(WorldHandle worldHandle, long chartX, long chartZ) {

        homeSurfacePointStruct.resolveBlock(chartX, chartZ);

        return worldGenerationManager.probeGroundHeight(
                worldHandle, homeSurfacePointStruct.getCanonicalBlockX(), homeSurfacePointStruct.getCanonicalBlockZ())
                + 1;
    }

    // Take Down \\

    void pickUp(ConstructSiteInstance constructSiteInstance) {

        WorldPlacementStruct worldPlacementStruct = takeDown(constructSiteInstance);

        if (worldPlacementStruct == null)
            return;

        choose(constructSiteInstance, worldPlacementStruct.getName());
        constructSiteInstance.setTurns(takenTurns);
        constructSiteInstance.setStatus(takenKept
                ? WorldSetting.CONSTRUCT_SITE_STATUS_PICKED_UP + toLabel(worldPlacementStruct.getName())
                        + WorldSetting.CONSTRUCT_SITE_STATUS_PLACE_AGAIN
                : WorldSetting.CONSTRUCT_SITE_STATUS_NOT_FORGOTTEN);
    }

    void remove(ConstructSiteInstance constructSiteInstance) {

        WorldPlacementStruct worldPlacementStruct = takeDown(constructSiteInstance);

        if (worldPlacementStruct != null)
            constructSiteInstance.setStatus(takenKept
                    ? WorldSetting.CONSTRUCT_SITE_STATUS_TAKEN_DOWN + toLabel(worldPlacementStruct.getName())
                    : WorldSetting.CONSTRUCT_SITE_STATUS_NOT_FORGOTTEN);
    }

    private WorldPlacementStruct takeDown(ConstructSiteInstance constructSiteInstance) {

        int owner = constructSiteInstance.isSurveyed() ? constructSiteInstance.getOwnerAtCursor()
                : EngineSetting.INDEX_NOT_FOUND;

        if (owner == EngineSetting.INDEX_NOT_FOUND) {
            constructSiteInstance.setStatus(constructSiteInstance.isSurveyed()
                    && constructSiteInstance.isTakenAtCursor()
                    ? WorldSetting.CONSTRUCT_SITE_REFUSAL_NOT_YOURS
                    : WorldSetting.CONSTRUCT_SITE_REFUSAL_NOTHING_HERE);
            return null;
        }

        if (holdsAnother(constructSiteInstance, owner)) {
            constructSiteInstance.setStatus(WorldSetting.CONSTRUCT_SITE_REFUSAL_HOLDS);
            return null;
        }

        WorldHandle worldHandle = constructSiteInstance.getWorldHandle();
        WorldPlacementStruct worldPlacementStruct = constructSiteInstance.getPlacement(owner);

        this.takenTurns = constructSiteInstance.getPlacedTurns(owner);
        constructBuildManager.takeApart(constructSiteInstance.getCrafter(), worldHandle, worldPlacementStruct);
        this.takenKept = worldManager.removeStructurePlacement(worldHandle, worldPlacementStruct);
        constructSiteInstance.removePlacement(owner);
        refreshOwners(constructSiteInstance);
        restream(worldHandle, worldPlacementStruct);

        return worldPlacementStruct;
    }

    private boolean holdsAnother(ConstructSiteInstance constructSiteInstance, int host) {

        resolvePlacedRect(constructSiteInstance, host, ownerBounds);

        for (int index = host + 1; index < constructSiteInstance.getPlacementCount(); index++) {

            resolvePlacedRect(constructSiteInstance, index, nestedBounds);

            if (nestedBounds[WorldSetting.FOOTPRINT_MIN_U] >= ownerBounds[WorldSetting.FOOTPRINT_MIN_U]
                    && nestedBounds[WorldSetting.FOOTPRINT_MAX_U] <= ownerBounds[WorldSetting.FOOTPRINT_MAX_U]
                    && nestedBounds[WorldSetting.FOOTPRINT_MIN_V] >= ownerBounds[WorldSetting.FOOTPRINT_MIN_V]
                    && nestedBounds[WorldSetting.FOOTPRINT_MAX_V] <= ownerBounds[WorldSetting.FOOTPRINT_MAX_V])
                return true;
        }

        return false;
    }

    private void refreshOwners(ConstructSiteInstance constructSiteInstance) {

        stampOwners(constructSiteInstance, ownerBounds);
        buildSums(constructSiteInstance.getOwned(), constructSiteInstance.getOwnedSums());
        constructSiteInstance.markFitStale();
    }

    void restream(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {

        ConstructHandle constructHandle =
                constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName());

        restreamAround(
                worldHandle,
                worldPlacementStruct.getWorldX() + WorldSetting.BLOCK_CENTER_OFFSET,
                worldPlacementStruct.getWorldZ() + WorldSetting.BLOCK_CENTER_OFFSET,
                constructHandle.getHorizontalReachBlocks());
    }

    private void restreamAround(WorldHandle worldHandle, double worldX, double worldZ, double reachBlocks) {

        worldImagePointStruct.locateImage(worldHandle, worldX, worldZ);

        int pixelX = (int) Math.floor(worldImagePointStruct.getImageX());
        int pixelZ = (int) Math.floor(worldImagePointStruct.getImageY());
        int reach = WorldSetting.CONSTRUCT_SITE_RESTREAM_MARGIN_PIXELS + (int) Math.ceil(
                reachBlocks / worldHandle.getBlocksPerPixel());

        mapManager.invalidateWorldPixels(worldHandle, pixelX - reach, pixelZ - reach, pixelX + reach, pixelZ + reach);
        worldStreamManager.requestLiveRebuild(
                worldHandle, pixelX - reach, pixelZ - reach, pixelX + reach, pixelZ + reach);
    }
}
