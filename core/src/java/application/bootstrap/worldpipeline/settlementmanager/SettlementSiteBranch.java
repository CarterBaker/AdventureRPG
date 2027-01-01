package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;

class SettlementSiteBranch extends BranchPackage {

    /*
     * Async — settles whether a settlement stands in one settlement cell, and what it is. A settlement placed by hand
     * in the cell always stands, of the layout it names, in the architecture it names or else the one its biome builds
     * it in, planned from the numbered layout it names or else the one its cell grows, ignoring every rule. Otherwise,
     * where the world grows settlements on its own, the cell rolls once whether one stands, its centre falls a margin
     * inside the cell, its biome picks one of the architectures it allows, the architecture picks one of the village
     * layouts it grows by their weights, and the ground must be dry, within the layout's heights and level enough
     * across its streets. The cell a province is ruled from always stands, and draws only layouts that are seats. Every
     * roll is a pure function of the world's seed and the cell.
     */

    // Internal
    private WorldManager worldManager;
    private BiomeManager biomeManager;
    private ArchitectureManager architectureManager;
    private LayoutManager layoutManager;
    private SettlementManager settlementManager;
    private SettlementSeatBranch settlementSeatBranch;
    private SettlementSiteAsyncContainer siteContainer;

    // Internal \\

    @Override
    protected void create() {
        this.siteContainer = create(SettlementSiteAsyncContainer.class);
    }

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.architectureManager = get(ArchitectureManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.settlementSeatBranch = get(SettlementSeatBranch.class);
    }

    // Site \\

    SettlementSiteStruct resolveSite(WorldHandle worldHandle, int cellX, int cellZ) {

        WorldPlacementStruct worldPlacementStruct = findPlacedSettlement(worldHandle, cellX, cellZ);

        if (worldPlacementStruct != null)
            return resolvePlacedSite(worldHandle, worldPlacementStruct, cellX, cellZ);

        if (!worldHandle.hasNaturalSettlements())
            return null;

        SettlementSiteStruct seatSettlementSiteStruct = settlementSeatBranch.resolveSeat(worldHandle, cellX, cellZ);

        if (seatSettlementSiteStruct != null)
            return seatSettlementSiteStruct;

        return roll(
                worldHandle.getSeed() ^ WorldSetting.SETTLEMENT_SITE_SALT, cellX, cellZ,
                WorldSetting.SETTLEMENT_CHANCE_SALT) < WorldSetting.SETTLEMENT_CELL_CHANCE
                        ? resolveNaturalSite(worldHandle, cellX, cellZ, 0)
                        : null;
    }

    SettlementSiteStruct resolvePlacementSite(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {
        return resolvePlacedSite(
                worldHandle, worldPlacementStruct,
                resolveCell(WorldWrapUtility.wrapBlockX(worldHandle, worldPlacementStruct.getWorldX())),
                resolveCell(WorldWrapUtility.wrapBlockZ(worldHandle, worldPlacementStruct.getWorldZ())));
    }

    WorldPlacementStruct findPlacedSettlement(WorldHandle worldHandle, int cellX, int cellZ) {

        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);

        for (int i = 0; i < placements.length; i++)
            if (placements[i].getKind() == WorldPlacementKind.SETTLEMENT
                    && isInCell(worldHandle, placements[i], cellX, cellZ))
                return placements[i];

        return null;
    }

    private boolean isInCell(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct, int cellX, int cellZ) {
        return resolveCell(WorldWrapUtility.wrapBlockX(worldHandle, worldPlacementStruct.getWorldX())) == cellX
                && resolveCell(WorldWrapUtility.wrapBlockZ(worldHandle, worldPlacementStruct.getWorldZ())) == cellZ;
    }

    int resolveCell(long wrappedBlock) {
        return (int) (wrappedBlock / WorldSetting.SETTLEMENT_CELL_SIZE_BLOCKS);
    }

    // Placed \\

    private SettlementSiteStruct resolvePlacedSite(
            WorldHandle worldHandle,
            WorldPlacementStruct worldPlacementStruct,
            int cellX,
            int cellZ) {

        if (!layoutManager.hasLayout(worldPlacementStruct.getName()))
            throwException("World \"" + worldHandle.getWorldName() + "\" places settlement \""
                    + worldPlacementStruct.getName() + "\", which no layout file defines.");

        LayoutHandle layoutHandle = layoutManager.getLayoutHandleFromLayoutName(worldPlacementStruct.getName());
        long centerX = WorldWrapUtility.wrapBlockX(worldHandle, worldPlacementStruct.getWorldX());
        long centerZ = WorldWrapUtility.wrapBlockZ(worldHandle, worldPlacementStruct.getWorldZ());

        ArchitectureHandle architectureHandle = worldPlacementStruct.hasArchitecture()
                ? resolveArchitecture(worldPlacementStruct.getArchitectureName(), worldHandle.getWorldName())
                : resolvePlacedArchitecture(worldHandle, layoutHandle, centerX, centerZ);

        long seed = worldPlacementStruct.hasLayout()
                ? resolveLayoutSeed(worldPlacementStruct.getLayout())
                : resolveSeed(worldHandle, cellX, cellZ);

        return new SettlementSiteStruct(
                layoutHandle, architectureHandle, cellX, cellZ, centerX, centerZ, seed);
    }

    private ArchitectureHandle resolvePlacedArchitecture(
            WorldHandle worldHandle,
            LayoutHandle layoutHandle,
            long centerX,
            long centerZ) {

        ObjectList<String> allowed = sampleArchitectureNames(worldHandle, centerX, centerZ);

        for (int i = 0; i < allowed.size(); i++) {

            ArchitectureHandle architectureHandle = resolveArchitecture(allowed.get(i), worldHandle.getWorldName());

            if (architectureHandle.buildsLayout(layoutHandle.getLayoutID()))
                return architectureHandle;
        }

        ObjectArrayList<ArchitectureHandle> architectures = architectureManager.getArchitectureHandles();

        for (int i = 0; i < architectures.size(); i++)
            if (architectures.get(i).buildsLayout(layoutHandle.getLayoutID()))
                return architectures.get(i);

        return throwException("Layout \"" + layoutHandle.getLayoutName()
                + "\" was placed by hand, but no architecture builds it.");
    }

    // Natural \\

    SettlementSiteStruct resolveNaturalSite(WorldHandle worldHandle, int cellX, int cellZ, int leastSeat) {

        long seed = worldHandle.getSeed() ^ WorldSetting.SETTLEMENT_SITE_SALT;
        int cellSize = WorldSetting.SETTLEMENT_CELL_SIZE_BLOCKS;
        int margin = WorldSetting.SETTLEMENT_CELL_MARGIN_BLOCKS;
        int usable = cellSize - EngineSetting.RADIUS_SIDES * margin;
        long centerX = (long) cellX * cellSize + margin + Math.min(usable - 1,
                (int) (roll(seed, cellX, cellZ, WorldSetting.SETTLEMENT_OFFSET_X_SALT) * usable));
        long centerZ = (long) cellZ * cellSize + margin + Math.min(usable - 1,
                (int) (roll(seed, cellX, cellZ, WorldSetting.SETTLEMENT_OFFSET_Z_SALT) * usable));

        ObjectList<String> allowed = sampleArchitectureNames(worldHandle, centerX, centerZ);

        if (allowed.isEmpty())
            return null;

        int pick = Math.min(allowed.size() - 1,
                (int) (roll(seed, cellX, cellZ, WorldSetting.SETTLEMENT_ARCHITECTURE_SALT) * allowed.size()));
        ArchitectureHandle architectureHandle = resolveArchitecture(allowed.get(pick), worldHandle.getWorldName());
        LayoutHandle layoutHandle = settlementManager.drawLayout(
                architectureHandle, leastSeat, roll(seed, cellX, cellZ, WorldSetting.SETTLEMENT_TYPE_SALT));

        if (layoutHandle == null || !standsOnGround(worldHandle, layoutHandle, centerX, centerZ))
            return null;

        return new SettlementSiteStruct(
                layoutHandle, architectureHandle, cellX, cellZ, centerX, centerZ,
                resolveSeed(worldHandle, cellX, cellZ));
    }

    private boolean standsOnGround(
            WorldHandle worldHandle,
            LayoutHandle layoutHandle,
            long centerX,
            long centerZ) {

        int center = layoutManager.probeGround(worldHandle, centerX, centerZ);

        if (center == WorldSetting.LAYOUT_GROUND_FLOODED
                || center < layoutHandle.getMinGroundHeightBlocks()
                || center > layoutHandle.getMaxGroundHeightBlocks())
            return false;

        double reach = layoutHandle.getRadiusBlocks() * WorldSetting.SETTLEMENT_SLOPE_PROBE_FRACTION;
        int lowest = center;
        int highest = center;

        for (int i = 0; i < WorldSetting.SETTLEMENT_SLOPE_PROBES; i++) {

            double angle = EngineSetting.FULL_TURN_RADIANS_DOUBLE * i / WorldSetting.SETTLEMENT_SLOPE_PROBES;
            int ground = layoutManager.probeGround(
                    worldHandle, centerX + Math.cos(angle) * reach, centerZ + Math.sin(angle) * reach);

            if (ground == WorldSetting.LAYOUT_GROUND_FLOODED)
                return false;

            lowest = Math.min(lowest, ground);
            highest = Math.max(highest, ground);
        }

        return highest - lowest <= layoutHandle.getMaxSlopeBlocks();
    }

    // Utility \\

    private ArchitectureHandle resolveArchitecture(String architectureName, String worldName) {

        if (!architectureManager.hasArchitecture(architectureName))
            throwException("World \"" + worldName + "\" asks for architecture \"" + architectureName
                    + "\" through a biome or placement, but no architecture file defines it.");

        return architectureManager.getArchitectureHandleFromArchitectureName(architectureName);
    }

    private ObjectList<String> sampleArchitectureNames(WorldHandle worldHandle, long worldX, long worldZ) {

        SettlementSiteAsyncContainer scratch = siteContainer.getInstance();

        biomeManager.sampleBiomeField(worldHandle, worldX, worldZ, scratch.biomeBlendStruct);

        BiomeHandle biomeHandle = scratch.biomeBlendStruct.getDominantBiome();

        scratch.reset();

        return biomeHandle != null ? biomeHandle.getArchitectureNames() : ObjectLists.emptyList();
    }

    private long resolveSeed(WorldHandle worldHandle, int cellX, int cellZ) {
        return BiomeFieldUtility.hashCell(worldHandle.getSeed() ^ WorldSetting.SETTLEMENT_PLAN_SALT, cellX, cellZ);
    }

    private long resolveLayoutSeed(int layout) {
        return BiomeFieldUtility.hashCell(WorldSetting.SETTLEMENT_LAYOUT_SALT, layout, 0);
    }

    private float roll(long seed, int cellX, int cellZ, long salt) {
        return BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(seed ^ salt, cellX, cellZ));
    }
}
