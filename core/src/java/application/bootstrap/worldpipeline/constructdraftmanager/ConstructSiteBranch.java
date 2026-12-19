package application.bootstrap.worldpipeline.constructdraftmanager;

import java.util.Arrays;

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
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.SurfacePointStruct;
import application.bootstrap.worldpipeline.util.WorldImagePointStruct;
import application.bootstrap.worldpipeline.util.WorldPositionStruct;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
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
    private SettlementManager settlementManager;
    private LayoutManager layoutManager;
    private CraftingManager craftingManager;
    private MapManager mapManager;
    private ConstructSiteAsyncContainer siteContainer;

    // Scratch — main thread only
    private GlobeFrameStruct frame;
    private SurfacePointStruct home;
    private WorldImagePointStruct imagePoint;
    private int[] bounds;
    private int[] ownerBounds;
    private int[] nestedBounds;
    private int[] joinBounds;
    private ConstructJoinStruct join;

    // Hosts — every one of the player's structures' blocks in the square, four to each, and its highest floor
    private int[] hostRects;
    private int[] hostTops;

    // Take Down — the turn the structure last taken down stood at, and whether the player's saves kept the change
    private int takenTurns;
    private boolean takenKept;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.siteContainer = create(ConstructSiteAsyncContainer.class);
        this.frame = new GlobeFrameStruct();
        this.home = new SurfacePointStruct();
        this.imagePoint = new WorldImagePointStruct();
        this.bounds = new int[4];
        this.ownerBounds = new int[4];
        this.nestedBounds = new int[4];
        this.joinBounds = new int[4];
        this.join = new ConstructJoinStruct();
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
        this.settlementManager = get(SettlementManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.craftingManager = get(CraftingManager.class);
        this.mapManager = get(MapManager.class);
    }

    // Open \\

    // The square about a being homed and surveyed, and the structures it may build offered; false while a survey
    // still runs or the being stands in no streamed grid
    boolean open(ConstructSiteInstance site, EntityInstance entity) {

        if (site.getSurveyState() == ConstructSiteInstance.SURVEY_RUNNING)
            return false;

        GridInstance grid = worldStreamManager.getGridForFocal(entity);

        if (grid == null)
            return false;

        WorldPositionStruct worldPosition = entity.getWorldPositionStruct();
        long chunkCoordinate = worldPosition.getChunkCoordinate();
        Vector3 position = worldPosition.getPosition();

        grid.resolveFrame(chunkCoordinate, frame);
        site.home(
                entity.getWorldHandle(),
                chunkCoordinate,
                frame.getCanonicalCoordinate(),
                frame.getTurns(),
                (long) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + (long) position.x,
                (long) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + (long) position.z,
                entity);
        site.setStatus(WorldSetting.CONSTRUCT_SITE_STATUS_SURVEYING);
        collectOffered(site, entity);
        survey(site);

        return true;
    }

    // The player's own kept structures and every simple construct or piece on land the being has unlocked, sorted by
    // name
    private void collectOffered(ConstructSiteInstance site, EntityInstance entity) {

        ObjectArrayList<String> constructNames = site.getConstructNames();
        ObjectArrayList<String> labels = site.getLabels();
        ConstructHandle[] constructHandles = constructManager.getConstructHandles();

        constructNames.clear();
        labels.clear();

        for (int i = 0; i < constructHandles.length; i++)
            if (isOffered(constructHandles[i], entity))
                constructNames.add(constructHandles[i].getConstructName());

        constructNames.sort((first, second) -> toLabel(first).compareToIgnoreCase(toLabel(second)));

        for (int i = 0; i < constructNames.size(); i++)
            labels.add(toLabel(constructNames.get(i)));

        site.setChosen(constructNames.isEmpty() ? EngineSetting.INDEX_NOT_FOUND : 0);
        site.setTurns(0);
    }

    private boolean isOffered(ConstructHandle constructHandle, EntityInstance entity) {

        String constructName = constructHandle.getConstructName();
        ConstructSurfaceType surfaceType = constructHandle.getRules().getSurfaceType();

        if (constructHandle.getType() != ConstructType.SIMPLE && constructHandle.getType() != ConstructType.PARTIAL
                || surfaceType == ConstructSurfaceType.CAVE
                || surfaceType == ConstructSurfaceType.UNDERWATER)
            return false;

        return constructName.startsWith(WorldSetting.CONSTRUCT_SAVED_FOLDER)
                || !craftingManager.isLocked(
                        entity,
                        WorldSetting.CONSTRUCT_SITE_UNLOCK_PREFIX + constructName,
                        EngineSetting.DISCOVERY_PREFIX_CONSTRUCT + constructName);
    }

    // A construct's name as the bench lists it: its last part in words
    static String toLabel(String constructName) {
        return DraftNameUtility.toWords(
                constructName.substring(constructName.lastIndexOf(EngineSetting.PATH_SEPARATOR) + 1));
    }

    // Survey \\

    private void survey(ConstructSiteInstance site) {

        executeAsync(threadHandle, () -> {

            ConstructSiteAsyncContainer scratch = siteContainer.getInstance();

            try {
                scratch.home.setHome(
                        site.getWorldHandle(), site.getHomeChunk(), site.getHomeCanonicalChunk(), site.getHomeTurns());
                gatherLayouts(scratch, site);
                sampleGround(scratch, site);
                shadeGround(site);
                takePlacements(scratch, site, worldManager.getPlacements(site.getWorldHandle()), false);
                takePlacements(scratch, site, worldManager.getStructurePlacements(site.getWorldHandle()), true);
                stampOwners(site, scratch.footprint);
                buildSums(site);
            } finally {
                scratch.reset();
                site.finishSurvey();
            }
        });
    }

    // Every settlement and road reaching the square, gathered over the world blocks its corners stand on
    private void gatherLayouts(ConstructSiteAsyncContainer scratch, ConstructSiteInstance site) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        double minX = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;

        for (int corner = 0; corner < 4; corner++) {

            scratch.home.resolveBlock(
                    site.getOriginX() + (corner & 1) * (size - 1),
                    site.getOriginZ() + (corner >> 1) * (size - 1));
            minX = Math.min(minX, scratch.home.getCanonicalX());
            minZ = Math.min(minZ, scratch.home.getCanonicalZ());
            maxX = Math.max(maxX, scratch.home.getCanonicalX());
            maxZ = Math.max(maxZ, scratch.home.getCanonicalZ());
        }

        settlementManager.collectLayouts(site.getWorldHandle(), minX, minZ, maxX, maxZ, scratch.layouts);
    }

    // The ground of every block of the square, and whether water or a settlement or road lies on it
    private void sampleGround(ConstructSiteAsyncContainer scratch, ConstructSiteInstance site) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        WorldHandle worldHandle = site.getWorldHandle();
        TerrainSurfaceSampleStruct sample = scratch.sample;
        float[] heights = site.getHeights();
        int[] colors = site.getColors();
        boolean[] water = site.getWater();
        boolean[] taken = site.getTaken();

        for (int v = 0; v < size; v++) {
            for (int u = 0; u < size; u++) {

                int texel = v * size + u;

                scratch.home.resolveBlock(site.getOriginX() + u, site.getOriginZ() + v);

                double worldX = scratch.home.getCanonicalX();
                double worldZ = scratch.home.getCanonicalZ();

                worldGenerationManager.sampleSurface(worldHandle, worldX, worldZ, 1.0, sample);
                heights[texel] = sample.getGroundHeightBlocks();
                water[texel] = sample.isOpenWater() || sample.isLakeWater();
                colors[texel] = water[texel]
                        ? MapShadeUtility.shadeWater(
                                sample.getTopColor(), sample.getWaterSurfaceBlocks() - heights[texel])
                        : sample.getTopColor();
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
                worldHandle, scratch.layouts, worldX, worldZ, WorldSetting.BLOCK_CENTER_OFFSET, scratch.layoutSurface);

        return scratch.layoutSurface.isFound() ? scratch.layoutSurface.getTopColor() : groundColor;
    }

    // Dry ground hill-shaded by the slope across its neighbours, as the map shades it
    private void shadeGround(ConstructSiteInstance site) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        float[] heights = site.getHeights();
        int[] colors = site.getColors();
        boolean[] water = site.getWater();

        for (int v = 0; v < size; v++) {
            for (int u = 0; u < size; u++) {

                int texel = v * size + u;

                if (water[texel])
                    continue;

                float slopeX = (heights[v * size + Math.min(size - 1, u + 1)]
                        - heights[v * size + Math.max(0, u - 1)]) * 0.5f;
                float slopeZ = (heights[Math.min(size - 1, v + 1) * size + u]
                        - heights[Math.max(0, v - 1) * size + u]) * 0.5f;

                colors[texel] = MapShadeUtility.shadeLand(
                        colors[texel], colors[texel], slopeX, slopeZ,
                        MapSetting.MAP_LIGHT_X, MapSetting.MAP_LIGHT_Z, 1f);
            }
        }
    }

    // Every block a placed construct of the world's covers within the square taken, or every structure the player
    // placed reaching it kept with its anchor and turn there
    private void takePlacements(
            ConstructSiteAsyncContainer scratch,
            ConstructSiteInstance site,
            WorldPlacementStruct[] placements,
            boolean players) {

        SurfacePointStruct siteHome = scratch.home;

        for (int i = 0; i < placements.length; i++) {

            WorldPlacementStruct placement = placements[i];

            if (placement.getKind() != WorldPlacementKind.CONSTRUCT
                    || !constructManager.hasConstruct(placement.getName()))
                continue;

            long anchorX = siteHome.toChartBlockX(placement.getWorldX(), placement.getWorldZ());
            long anchorZ = siteHome.toChartBlockZ(placement.getWorldX(), placement.getWorldZ());
            int quarterTurns = Math.floorMod(
                    placement.getQuarterTurns() + siteHome.resolveBlock(anchorX, anchorZ).getTurns(),
                    WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT);
            ConstructHandle constructHandle = constructManager.getConstructHandleFromConstructName(placement.getName());
            long anchorU = anchorX - site.getOriginX();
            long anchorV = anchorZ - site.getOriginZ();

            if (!players)
                takeFootprint(site, constructHandle, quarterTurns, anchorU, anchorV, scratch.footprint);
            else if (reachesSquare(constructHandle, quarterTurns, anchorU, anchorV, scratch.footprint))
                site.addPlacement(placement, (int) anchorU, (int) anchorV, quarterTurns);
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

        return anchorU + footprint[1] >= 0 && anchorU + footprint[0] < size
                && anchorV + footprint[3] >= 0 && anchorV + footprint[2] < size;
    }

    private void takeFootprint(
            ConstructSiteInstance site,
            ConstructHandle constructHandle,
            int quarterTurns,
            long anchorU,
            long anchorV,
            int[] footprint) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        boolean[] taken = site.getTaken();

        resolveBounds(constructHandle, quarterTurns, footprint);

        long minU = Math.max(0, anchorU + footprint[0]);
        long maxU = Math.min(size - 1, anchorU + footprint[1]);
        long minV = Math.max(0, anchorV + footprint[2]);
        long maxV = Math.min(size - 1, anchorV + footprint[3]);

        for (long v = minV; v <= maxV; v++)
            for (long u = minU; u <= maxU; u++)
                taken[(int) v * size + (int) u] = true;
    }

    // Every block one of the player's structures covers named by it, a later one over an earlier
    private void stampOwners(ConstructSiteInstance site, int[] rect) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int[] owners = site.getOwners();
        boolean[] owned = site.getOwned();

        Arrays.fill(owners, EngineSetting.INDEX_NOT_FOUND);
        Arrays.fill(owned, false);

        for (int index = 0; index < site.getPlacementCount(); index++) {

            resolvePlacedRect(site, index, rect);

            for (int v = Math.max(0, rect[2]); v <= Math.min(size - 1, rect[3]); v++) {
                for (int u = Math.max(0, rect[0]); u <= Math.min(size - 1, rect[1]); u++) {
                    owners[v * size + u] = index;
                    owned[v * size + u] = true;
                }
            }
        }
    }

    // The blocks one of the player's structures covers in the square, as min and max across, then along
    private void resolvePlacedRect(ConstructSiteInstance site, int index, int[] out) {

        resolveBounds(resolvePlacedHandle(site, index), site.getPlacedTurns(index), out);
        out[0] += site.getPlacedU(index);
        out[1] += site.getPlacedU(index);
        out[2] += site.getPlacedV(index);
        out[3] += site.getPlacedV(index);
    }

    private ConstructHandle resolvePlacedHandle(ConstructSiteInstance site, int index) {
        return constructManager.getConstructHandleFromConstructName(site.getPlacement(index).getName());
    }

    // The running sums of water, of ground taken and of ground the player's structures stand on, a row and a column
    // of zeros before the square
    private void buildSums(ConstructSiteInstance site) {
        buildSums(site.getWater(), site.getWaterSums());
        buildSums(site.getTaken(), site.getTakenSums());
        buildSums(site.getOwned(), site.getOwnedSums());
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

    void step(ConstructSiteInstance site, int step) {

        int count = site.getConstructNames().size();

        if (count > 0)
            site.setChosen(Math.floorMod(site.getChosen() + step, count));
    }

    void choose(ConstructSiteInstance site, String constructName) {

        int index = site.getConstructNames().indexOf(constructName);

        if (index != EngineSetting.INDEX_NOT_FOUND)
            site.setChosen(index);
    }

    void turn(ConstructSiteInstance site, int step) {
        site.setTurns(Math.floorMod(site.getTurns() + step, WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT));
    }

    // The storey of one of the player's structures the one chosen is set on, up or down
    void stepLevel(ConstructSiteInstance site, int step) {
        site.setLevel(Math.max(0, Math.min(WorldSetting.CONSTRUCT_DRAFT_MAX_STOREYS - 1, site.getLevel() + step)));
    }

    // Fit \\

    // Once surveyed, every anchor judged again for the structure chosen and its turn after either changed, and the
    // map drawn from them
    void update(ConstructSiteInstance site) {

        if (!site.isSurveyed() || !site.isFitStale())
            return;

        if (site.getStatus().equals(WorldSetting.CONSTRUCT_SITE_STATUS_SURVEYING))
            site.setStatus(site.hasChosen()
                    ? EngineSetting.DRAFTING_STATUS_NONE
                    : WorldSetting.CONSTRUCT_SITE_STATUS_NOTHING);

        resolveFits(site);
        draw(site);
        site.clearFitStale();
    }

    private void resolveFits(ConstructSiteInstance site) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        boolean[] fits = site.getFits();

        if (!site.hasChosen()) {
            Arrays.fill(fits, false);
            site.setFootprint(0, 0, 0, 0);
            site.clearJoins();
            return;
        }

        ConstructHandle constructHandle = constructManager.getConstructHandleFromConstructName(site.getChosenName());
        ConstructRulesStruct rules = constructHandle.getRules();
        int maxSlope = rules.isSlopeLimited()
                ? rules.getMaxSlopeBlocks()
                : WorldSetting.CONSTRUCT_SITE_MAX_SLOPE_BLOCKS;
        boolean dryOnly = rules.getSurfaceType() == ConstructSurfaceType.LAND;

        resolveBounds(constructHandle, site.getTurns(), bounds);
        site.setFootprint(bounds[0], bounds[1], bounds[2], bounds[3]);
        resolveHosts(site);

        for (int v = 0; v < size; v++)
            for (int u = 0; u < size; u++)
                fits[v * size + u] = fits(site, u, v, maxSlope, dryOnly);

        resolveJoins(site, constructHandle);
    }

    // Every open exit of the player's own pieces the piece chosen joins by an entrance, the first entrance that
    // takes each exit, so the next piece of a castle or a dungeon is set on where the last one leads
    private void resolveJoins(ConstructSiteInstance site, ConstructHandle constructHandle) {

        ConstructConnectorStruct[] entrances = constructHandle.getConnectors();

        site.clearJoins();

        if (entrances.length == 0)
            return;

        for (int host = 0; host < site.getPlacementCount(); host++) {

            ConstructConnectorStruct[] exits = resolvePlacedHandle(site, host).getConnectors();

            if (exits.length == 0)
                continue;

            int hostY = resolvePlacedY(site, host);

            for (int e = 0; e < exits.length; e++)
                for (int k = 0; k < entrances.length; k++)
                    if (exits[e].joins(entrances[k])
                            && addJoin(site, constructHandle, host, hostY, exits[e], entrances[k]))
                        break;
        }
    }

    // The piece chosen joined at one exit of a host, kept when it lies within the square clear of everything taken
    // and of every structure of the player's but the host; false otherwise
    private boolean addJoin(
            ConstructSiteInstance site,
            ConstructHandle constructHandle,
            int host,
            int hostY,
            ConstructConnectorStruct exit,
            ConstructConnectorStruct entrance) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int[] owners = site.getOwners();

        ConstructPlacementUtility.resolveJoin(
                site.getPlacedU(host), hostY, site.getPlacedV(host), site.getPlacedTurns(host), exit, entrance, join);
        resolveBounds(constructHandle, join.getQuarterTurns(), joinBounds);

        int anchorU = (int) join.getX();
        int anchorV = (int) join.getZ();

        joinBounds[0] += anchorU;
        joinBounds[1] += anchorU;
        joinBounds[2] += anchorV;
        joinBounds[3] += anchorV;

        if (joinBounds[0] < 0 || joinBounds[2] < 0 || joinBounds[1] >= size || joinBounds[3] >= size
                || sumRect(site.getTakenSums(), joinBounds[0], joinBounds[2], joinBounds[1], joinBounds[3]) != 0)
            return false;

        for (int v = joinBounds[2]; v <= joinBounds[3]; v++) {
            for (int u = joinBounds[0]; u <= joinBounds[1]; u++) {

                int owner = owners[v * size + u];

                if (owner != EngineSetting.INDEX_NOT_FOUND && owner != host)
                    return false;
            }
        }

        site.addJoin(anchorU, anchorV, join.getY(), join.getQuarterTurns(), joinBounds);

        return true;
    }

    // Every one of the player's structures as a host: the blocks it covers and the highest storey floor it holds
    private void resolveHosts(ConstructSiteInstance site) {

        int count = site.getPlacementCount();

        if (hostRects.length < count * 4) {
            this.hostRects = new int[count * 4];
            this.hostTops = new int[count];
        }

        for (int index = 0; index < count; index++) {
            resolvePlacedRect(site, index, ownerBounds);
            System.arraycopy(ownerBounds, 0, hostRects, index * 4, 4);
            hostTops[index] = resolvePlacedHandle(site, index).getMaxOffsetY();
        }
    }

    // Inside one of the player's structures the footprint keeps within it on a storey it holds; on open ground it
    // stands on its ground floor clear of everything, dry where it must be and within its climb
    private boolean fits(ConstructSiteInstance site, int u, int v, int maxSlope, boolean dryOnly) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int minU = u + bounds[0];
        int maxU = u + bounds[1];
        int minV = v + bounds[2];
        int maxV = v + bounds[3];

        if (minU < 0 || minV < 0 || maxU >= size || maxV >= size)
            return false;

        int host = site.getOwners()[v * size + u];

        if (host != EngineSetting.INDEX_NOT_FOUND)
            return fitsInside(site, host, minU, minV, maxU, maxV);

        if (site.getLevel() != 0)
            return false;

        if (sumRect(site.getTakenSums(), minU, minV, maxU, maxV) != 0
                || sumRect(site.getOwnedSums(), minU, minV, maxU, maxV) != 0
                || dryOnly && sumRect(site.getWaterSums(), minU, minV, maxU, maxV) != 0)
            return false;

        float[] heights = site.getHeights();
        float anchor = heights[v * size + u];
        float low = Math.min(anchor, Math.min(
                Math.min(heights[minV * size + minU], heights[minV * size + maxU]),
                Math.min(heights[maxV * size + minU], heights[maxV * size + maxU])));
        float high = Math.max(anchor, Math.max(
                Math.max(heights[minV * size + minU], heights[minV * size + maxU]),
                Math.max(heights[maxV * size + minU], heights[maxV * size + maxU])));

        return (int) Math.floor(high) - (int) Math.floor(low) <= maxSlope;
    }

    private boolean fitsInside(ConstructSiteInstance site, int host, int minU, int minV, int maxU, int maxV) {

        int rect = host * 4;

        return minU >= hostRects[rect] && maxU <= hostRects[rect + 1]
                && minV >= hostRects[rect + 2] && maxV <= hostRects[rect + 3]
                && site.getLevel() * WorldSetting.CONSTRUCT_SITE_STOREY_BLOCKS <= hostTops[host];
    }

    // A construct's footprint about its anchor turned by quarter turns, as min and max across, then along
    private static void resolveBounds(ConstructHandle constructHandle, int quarterTurns, int[] out) {

        int firstU = ConstructPlacementUtility.rotateX(
                constructHandle.getMinOffsetX(), constructHandle.getMinOffsetZ(), quarterTurns);
        int firstV = ConstructPlacementUtility.rotateZ(
                constructHandle.getMinOffsetX(), constructHandle.getMinOffsetZ(), quarterTurns);
        int secondU = ConstructPlacementUtility.rotateX(
                constructHandle.getMaxOffsetX(), constructHandle.getMaxOffsetZ(), quarterTurns);
        int secondV = ConstructPlacementUtility.rotateZ(
                constructHandle.getMaxOffsetX(), constructHandle.getMaxOffsetZ(), quarterTurns);

        out[0] = Math.min(firstU, secondU);
        out[1] = Math.max(firstU, secondU);
        out[2] = Math.min(firstV, secondV);
        out[3] = Math.max(firstV, secondV);
    }

    // The ground's colours tinted green where the structure chosen fits, blue where the player's structures stand
    // and it does not, and red elsewhere it does not
    private void draw(ConstructSiteInstance site) {

        int texels = WorldSetting.CONSTRUCT_SITE_BLOCKS * WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int[] colors = site.getColors();
        boolean[] owned = site.getOwned();
        boolean[] fits = site.getFits();
        int[] joinAt = site.getJoinAt();
        byte[] pixels = site.getPixels();

        for (int texel = 0; texel < texels; texel++) {

            int color = colors[texel];

            if (site.hasChosen() && (fits[texel] || joinAt[texel] != EngineSetting.INDEX_NOT_FOUND))
                color = PackedColorUtility.mix(
                        color, WorldSetting.CONSTRUCT_SITE_COLOR_FITS, WorldSetting.CONSTRUCT_SITE_TINT);
            else if (owned[texel])
                color = PackedColorUtility.mix(
                        color, WorldSetting.CONSTRUCT_SITE_COLOR_OWNED, WorldSetting.CONSTRUCT_SITE_TINT);
            else if (site.hasChosen())
                color = PackedColorUtility.mix(
                        color, WorldSetting.CONSTRUCT_SITE_COLOR_REFUSED, WorldSetting.CONSTRUCT_SITE_TINT);

            MapShadeUtility.writeTexel(pixels, texel, color);
        }
    }

    // Place \\

    // The structure chosen stood at the cursor as the player's, or where the join under the cursor puts it, kept in
    // their saves and streamed in around it
    void place(ConstructSiteInstance site) {

        if (!site.hasChosen()) {
            site.setStatus(WorldSetting.CONSTRUCT_SITE_REFUSAL_UNCHOSEN);
            return;
        }

        if (!site.isSurveyed() || !site.fitsAtCursor()) {
            site.setStatus(WorldSetting.CONSTRUCT_SITE_REFUSAL_GROUND);
            return;
        }

        WorldHandle worldHandle = site.getWorldHandle();
        ConstructHandle constructHandle = constructManager.getConstructHandleFromConstructName(site.getChosenName());
        int joined = site.getJoinAtCursor();
        boolean joining = joined != EngineSetting.INDEX_NOT_FOUND;
        int anchorU = joining ? site.getJoinU(joined) : site.getCursorU();
        int anchorV = joining ? site.getJoinV(joined) : site.getCursorV();
        int quarterTurns = site.getCursorTurns();
        long anchorX = site.getOriginX() + anchorU;
        long anchorZ = site.getOriginZ() + anchorV;

        home.setHome(worldHandle, site.getHomeChunk(), site.getHomeCanonicalChunk(), site.getHomeTurns());

        int anchorY = joining ? site.getJoinY(joined) : resolveAnchorY(site, constructHandle, anchorX, anchorZ);

        home.resolveBlock(anchorX, anchorZ);

        WorldPlacementStruct placement = new WorldPlacementStruct(
                WorldPlacementKind.CONSTRUCT,
                site.getChosenName(),
                EngineSetting.DRAFTING_NAME_NONE,
                WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL,
                home.getCanonicalBlockX(),
                home.getCanonicalBlockZ(),
                Math.floorMod(quarterTurns - home.getTurns(), WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT),
                anchorY,
                0f,
                0f,
                0f);
        boolean kept = worldManager.addStructurePlacement(worldHandle, placement);

        site.addPlacement(placement, anchorU, anchorV, quarterTurns);
        refreshOwners(site);
        restream(worldHandle, placement);
        site.setStatus(kept
                ? WorldSetting.CONSTRUCT_SITE_STATUS_PLACED + site.getLabels().get(site.getChosen())
                : WorldSetting.CONSTRUCT_SITE_STATUS_NOT_KEPT);
    }

    // The block a structure set at the cursor stands at: on the storey chosen of the player's structure there, or on
    // the ground
    private int resolveAnchorY(
            ConstructSiteInstance site,
            ConstructHandle constructHandle,
            long anchorX,
            long anchorZ) {

        int host = site.getOwnerAtCursor();

        return constructHandle.getYOffsetBlocks() + (host != EngineSetting.INDEX_NOT_FOUND
                ? resolvePlacedY(site, host) + site.getLevel() * WorldSetting.CONSTRUCT_SITE_STOREY_BLOCKS
                : resolveGroundY(site.getWorldHandle(), anchorX, anchorZ));
    }

    // The block one of the player's structures stands at, worked out from the ground it stands on when it keeps none
    private int resolvePlacedY(ConstructSiteInstance site, int index) {

        WorldPlacementStruct placement = site.getPlacement(index);

        if (placement.hasAnchorY())
            return placement.getAnchorY();

        return resolvePlacedHandle(site, index).getYOffsetBlocks() + resolveGroundY(
                site.getWorldHandle(),
                site.getOriginX() + site.getPlacedU(index),
                site.getOriginZ() + site.getPlacedV(index));
    }

    // The block above the ground of a column of the square's chart, as generation stands a construct on it
    private int resolveGroundY(WorldHandle worldHandle, long chartX, long chartZ) {

        home.resolveBlock(chartX, chartZ);

        return worldGenerationManager.probeGroundHeight(
                worldHandle, home.getCanonicalBlockX(), home.getCanonicalBlockZ()) + 1;
    }

    // Take Down \\

    // The player's structure under the cursor taken down, its structure then chosen at its turn to be placed again
    void pickUp(ConstructSiteInstance site) {

        WorldPlacementStruct placement = takeDown(site);

        if (placement == null)
            return;

        choose(site, placement.getName());
        site.setTurns(takenTurns);
        site.setStatus(takenKept
                ? WorldSetting.CONSTRUCT_SITE_STATUS_PICKED_UP + toLabel(placement.getName())
                        + WorldSetting.CONSTRUCT_SITE_STATUS_PLACE_AGAIN
                : WorldSetting.CONSTRUCT_SITE_STATUS_NOT_FORGOTTEN);
    }

    void remove(ConstructSiteInstance site) {

        WorldPlacementStruct placement = takeDown(site);

        if (placement != null)
            site.setStatus(takenKept
                    ? WorldSetting.CONSTRUCT_SITE_STATUS_TAKEN_DOWN + toLabel(placement.getName())
                    : WorldSetting.CONSTRUCT_SITE_STATUS_NOT_FORGOTTEN);
    }

    // The player's structure under the cursor taken out of the world and their saves, its turn and whether the saves
    // kept the change left for the caller; null, the status saying why, when none of theirs stands there
    private WorldPlacementStruct takeDown(ConstructSiteInstance site) {

        int owner = site.isSurveyed() ? site.getOwnerAtCursor() : EngineSetting.INDEX_NOT_FOUND;

        if (owner == EngineSetting.INDEX_NOT_FOUND) {
            site.setStatus(site.isSurveyed() && site.isTakenAtCursor()
                    ? WorldSetting.CONSTRUCT_SITE_REFUSAL_NOT_YOURS
                    : WorldSetting.CONSTRUCT_SITE_REFUSAL_NOTHING_HERE);
            return null;
        }

        if (holdsAnother(site, owner)) {
            site.setStatus(WorldSetting.CONSTRUCT_SITE_REFUSAL_HOLDS);
            return null;
        }

        WorldHandle worldHandle = site.getWorldHandle();
        WorldPlacementStruct placement = site.getPlacement(owner);

        this.takenTurns = site.getPlacedTurns(owner);
        this.takenKept = worldManager.removeStructurePlacement(worldHandle, placement);
        site.removePlacement(owner);
        refreshOwners(site);
        restream(worldHandle, placement);

        return placement;
    }

    // True while another of the player's structures stands inside this one, placed after it within its blocks
    private boolean holdsAnother(ConstructSiteInstance site, int host) {

        resolvePlacedRect(site, host, ownerBounds);

        for (int index = host + 1; index < site.getPlacementCount(); index++) {

            resolvePlacedRect(site, index, nestedBounds);

            if (nestedBounds[0] >= ownerBounds[0] && nestedBounds[1] <= ownerBounds[1]
                    && nestedBounds[2] >= ownerBounds[2] && nestedBounds[3] <= ownerBounds[3])
                return true;
        }

        return false;
    }

    private void refreshOwners(ConstructSiteInstance site) {
        stampOwners(site, ownerBounds);
        buildSums(site.getOwned(), site.getOwnedSums());
        site.markFitStale();
    }

    // The map and the world streamed again as far as the placed construct reaches
    void restream(WorldHandle worldHandle, WorldPlacementStruct placement) {

        ConstructHandle constructHandle = constructManager.getConstructHandleFromConstructName(placement.getName());

        restreamAround(
                worldHandle,
                placement.getWorldX() + WorldSetting.BLOCK_CENTER_OFFSET,
                placement.getWorldZ() + WorldSetting.BLOCK_CENTER_OFFSET,
                constructHandle.getHorizontalReachBlocks());
    }

    // Main thread — the world and its map about a world column built again, out to a reach in blocks
    void restreamAround(WorldHandle worldHandle, double worldX, double worldZ, double reachBlocks) {

        imagePoint.locateImage(worldHandle, worldX, worldZ);

        int pixelX = (int) Math.floor(imagePoint.getImageX());
        int pixelZ = (int) Math.floor(imagePoint.getImageY());
        int reach = WorldSetting.CONSTRUCT_SITE_RESTREAM_MARGIN_PIXELS + (int) Math.ceil(
                reachBlocks / WorldImagePointStruct.resolvePixelBlocks());

        mapManager.invalidateWorldPixels(worldHandle, pixelX - reach, pixelZ - reach, pixelX + reach, pixelZ + reach);
        worldStreamManager.requestLiveRebuild(
                worldHandle, pixelX - reach, pixelZ - reach, pixelX + reach, pixelZ + reach);
    }
}
