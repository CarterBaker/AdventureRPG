package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ChunkWriteUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SettlementWorksBranch extends BranchPackage {

    /*
     * What a settlement works to mend what players broke, for SettlementManager. A settlement is known by its plan's
     * centre. A block of a building of it is its to mend unless a player owns that building (findMender); what mending
     * took is tallied in the world's memory by where the block's material comes from, and the derived world shows it:
     * the quarry pit the settlement digs stands a drawn way out past its edge, dug down layer by layer, a block for
     * every block of stone and earth it used, and the wood lot it cuts stands another drawn way out, cleared of trees
     * wider as the wood it used grows, every tree WOOD_LOT_BLOCKS_PER_TREE blocks of it; what it bought shows nowhere
     * but the tally. Any thread.
     */

    // Internal
    private SaveManager saveManager;
    private WorldGenerationManager worldGenerationManager;
    private LayoutManager layoutManager;
    private SettlementCollectBranch settlementCollectBranch;

    // Internal \\

    @Override
    protected void get() {

        this.saveManager = get(SaveManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.settlementCollectBranch = get(SettlementCollectBranch.class);
    }

    // Mender \\

    long findMender(WorldHandle worldHandle, double worldX, double worldY, double worldZ) {

        LayoutVisitStruct layoutVisitStruct = visit(worldHandle, worldX, worldY, worldZ);

        return layoutVisitStruct.isFound()
                && !saveManager.isPlaceOwned(worldHandle, layoutVisitStruct.getHomeIdentity())
                ? toSettlement(layoutVisitStruct.getPlan()) : WorldSetting.SETTLEMENT_NONE;
    }

    long findSettlement(WorldHandle worldHandle, double worldX, double worldY, double worldZ) {

        LayoutVisitStruct layoutVisitStruct = visit(worldHandle, worldX, worldY, worldZ);

        return layoutVisitStruct.isFound() ? toSettlement(layoutVisitStruct.getPlan()) : WorldSetting.SETTLEMENT_NONE;
    }

    private LayoutVisitStruct visit(WorldHandle worldHandle, double worldX, double worldY, double worldZ) {

        ObjectArrayList<LayoutPlanStruct> plans = settlementCollectBranch.collectAround(
                worldHandle, worldX, worldZ, 0.0);
        LayoutVisitStruct layoutVisitStruct = new LayoutVisitStruct();

        layoutManager.findVisit(worldHandle, plans, worldX, worldY, worldZ, layoutVisitStruct);

        return layoutVisitStruct;
    }

    static long toSettlement(LayoutPlanStruct layoutPlanStruct) {
        return BiomeFieldUtility.hashCell(
                WorldSetting.SETTLEMENT_KEY_SALT,
                (int) Math.floor(layoutPlanStruct.getReferenceX()),
                (int) Math.floor(layoutPlanStruct.getReferenceZ()));
    }

    // Quarry \\

    void dig(
            WorldHandle worldHandle,
            long chunkCoordinate,
            GlobeFrameStruct globeFrameStruct,
            SubChunkInstance[] subChunks) {

        long canonical = WorldWrapUtility.wrapAroundWorld(worldHandle, globeFrameStruct.getCanonicalCoordinate());
        double originX = (double) Coordinate2Long.unpackX(canonical) * EngineSetting.CHUNK_SIZE;
        double originZ = (double) Coordinate2Long.unpackY(canonical) * EngineSetting.CHUNK_SIZE;
        double half = EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE;
        ObjectArrayList<LayoutPlanStruct> plans = settlementCollectBranch.collectAround(
                worldHandle, originX + half, originZ + half, WorldSetting.SETTLEMENT_WORKS_REACH_BLOCKS);

        for (int i = 0; i < plans.size(); i++) {

            LayoutPlanStruct layoutPlanStruct = plans.get(i);
            int dug = saveManager.getMaterialTally(worldHandle, toSettlement(layoutPlanStruct), MaterialSource.QUARRY);

            if (dug > 0)
                digPit(chunkCoordinate, globeFrameStruct.getTurns(), subChunks, layoutPlanStruct, dug, originX,
                        originZ);
        }
    }

    private void digPit(
            long chunkCoordinate,
            int turns,
            SubChunkInstance[] subChunks,
            LayoutPlanStruct layoutPlanStruct,
            int dug,
            double originX,
            double originZ) {

        int width = WorldSetting.QUARRY_WIDTH_BLOCKS;
        int layer = width * width;
        long pitX = (long) Math.floor(resolveSiteX(layoutPlanStruct, WorldSetting.QUARRY_SITE_SALT))
                - width / EngineSetting.HALVES_PER_WHOLE;
        long pitZ = (long) Math.floor(resolveSiteZ(layoutPlanStruct, WorldSetting.QUARRY_SITE_SALT))
                - width / EngineSetting.HALVES_PER_WHOLE;

        for (int cellZ = 0; cellZ < EngineSetting.CHUNK_SIZE; cellZ++)
            for (int cellX = 0; cellX < EngineSetting.CHUNK_SIZE; cellX++) {

                long columnX = (long) originX + cellX - pitX;
                long columnZ = (long) originZ + cellZ - pitZ;

                if (columnX < 0 || columnX >= width || columnZ < 0 || columnZ >= width)
                    continue;

                int column = (int) (columnZ * width + columnX);

                if (dug <= column)
                    continue;

                int depth = (dug - 1 - column) / layer + 1;
                int localX = GlobeUtility.turnCellX(cellX, cellZ, -turns, EngineSetting.CHUNK_SIZE);
                int localZ = GlobeUtility.turnCellZ(cellX, cellZ, -turns, EngineSetting.CHUNK_SIZE);
                int topY = worldGenerationManager.getColumnGroundHeight(chunkCoordinate, localX, localZ);

                ChunkWriteUtility.clearColumn(
                        subChunks, localX, Math.max(1, topY - depth + 1),
                        worldGenerationManager.getColumnSurfaceTopY(chunkCoordinate, localX, localZ), localZ);
            }
    }

    // Wood Lot \\

    boolean isFelled(WorldHandle worldHandle, ObjectArrayList<LayoutPlanStruct> plans, double worldX, double worldZ) {

        for (int i = 0; i < plans.size(); i++) {

            LayoutPlanStruct layoutPlanStruct = plans.get(i);
            int wood = saveManager.getMaterialTally(worldHandle, toSettlement(layoutPlanStruct),
                    MaterialSource.WOODLOT);

            if (wood == 0)
                continue;

            double trees = Math.ceil((double) wood / WorldSetting.WOOD_LOT_BLOCKS_PER_TREE);
            double radius = Math.sqrt(trees * WorldSetting.WOOD_LOT_AREA_PER_TREE / Math.PI);
            double deltaX = WorldWrapUtility.wrappedBlockDeltaX(
                    worldHandle, (long) Math.floor(worldX), (long) Math.floor(resolveSiteX(layoutPlanStruct,
                            WorldSetting.WOOD_LOT_SITE_SALT)));
            double deltaZ = WorldWrapUtility.wrappedBlockDeltaZ(
                    worldHandle, (long) Math.floor(worldZ), (long) Math.floor(resolveSiteZ(layoutPlanStruct,
                            WorldSetting.WOOD_LOT_SITE_SALT)));

            if (deltaX * deltaX + deltaZ * deltaZ <= radius * radius)
                return true;
        }

        return false;
    }

    // Site \\

    private static double resolveSiteX(LayoutPlanStruct layoutPlanStruct, long salt) {
        return layoutPlanStruct.getReferenceX() + Math.cos(resolveBearing(layoutPlanStruct, salt))
                * resolveSiteDistance(layoutPlanStruct);
    }

    private static double resolveSiteZ(LayoutPlanStruct layoutPlanStruct, long salt) {
        return layoutPlanStruct.getReferenceZ() + Math.sin(resolveBearing(layoutPlanStruct, salt))
                * resolveSiteDistance(layoutPlanStruct);
    }

    private static double resolveBearing(LayoutPlanStruct layoutPlanStruct, long salt) {
        return BiomeFieldUtility.hash01(toSettlement(layoutPlanStruct) ^ salt) * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
    }

    private static double resolveSiteDistance(LayoutPlanStruct layoutPlanStruct) {
        return Math.max(layoutPlanStruct.getMaxX() - layoutPlanStruct.getMinX(), layoutPlanStruct.getMaxZ()
                - layoutPlanStruct.getMinZ()) * EngineSetting.HALF_DOUBLE
                + WorldSetting.SETTLEMENT_WORKS_MARGIN_BLOCKS;
    }
}
