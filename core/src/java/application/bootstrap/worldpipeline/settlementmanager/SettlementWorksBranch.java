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
     * What a settlement works to mend what players broke, for
     * SettlementManager. A settlement is known by its plan's centre. A block
     * of a building of it is its to mend (findMender); what mending took is
     * tallied in the world's memory by where the block's material comes from,
     * and the derived world shows it: the quarry pit the settlement digs
     * stands a drawn way out past its edge, dug down layer by layer, a block
     * for every block of stone and earth it used, and the wood lot it cuts
     * stands another drawn way out, cleared of trees wider as the wood it used
     * grows, every tree WOOD_LOT_BLOCKS_PER_TREE blocks of it; what it bought
     * shows nowhere but the tally. Any thread.
     */

    // Internal
    private SaveManager saveManager;
    private WorldGenerationManager worldGenerationManager;
    private LayoutManager layoutManager;
    private SettlementCollectBranch settlementCollectBranch;

    // Base \\

    @Override
    protected void get() {
        this.saveManager = get(SaveManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.settlementCollectBranch = get(SettlementCollectBranch.class);
    }

    // Mender \\

    // The settlement whose building holds a world point, SETTLEMENT_NONE when no building of one does
    long findMender(WorldHandle worldHandle, double worldX, double worldY, double worldZ) {

        ObjectArrayList<LayoutPlanStruct> plans = settlementCollectBranch.collectAround(
                worldHandle, worldX, worldZ, 0.0);
        LayoutVisitStruct visit = new LayoutVisitStruct();

        layoutManager.findVisit(worldHandle, plans, worldX, worldY, worldZ, visit);

        return visit.isFound() ? toSettlement(visit.getPlan()) : WorldSetting.SETTLEMENT_NONE;
    }

    // A settlement as the world's memory knows it, by its plan's centre
    static long toSettlement(LayoutPlanStruct plan) {
        return BiomeFieldUtility.hashCell(
                WorldSetting.SETTLEMENT_KEY_SALT,
                (int) Math.floor(plan.getReferenceX()),
                (int) Math.floor(plan.getReferenceZ()));
    }

    // Quarry \\

    // Every quarry pit reaching a freshly generated chunk dug into it as deep as its settlement's tally of stone and
    // earth has taken it, layer by layer from the ground down
    void dig(WorldHandle worldHandle, long chunkCoordinate, GlobeFrameStruct frame, SubChunkInstance[] subChunks) {

        long canonical = WorldWrapUtility.wrapAroundWorld(worldHandle, frame.getCanonicalCoordinate());
        double originX = (double) Coordinate2Long.unpackX(canonical) * EngineSetting.CHUNK_SIZE;
        double originZ = (double) Coordinate2Long.unpackY(canonical) * EngineSetting.CHUNK_SIZE;
        double half = EngineSetting.CHUNK_SIZE * 0.5;
        ObjectArrayList<LayoutPlanStruct> plans = settlementCollectBranch.collectAround(
                worldHandle, originX + half, originZ + half, WorldSetting.SETTLEMENT_WORKS_REACH_BLOCKS);

        for (int i = 0; i < plans.size(); i++) {

            LayoutPlanStruct plan = plans.get(i);
            int dug = saveManager.getMaterialTally(worldHandle, toSettlement(plan), MaterialSource.QUARRY);

            if (dug > 0)
                digPit(chunkCoordinate, frame.getTurns(), subChunks, plan, dug, originX, originZ);
        }
    }

    private void digPit(
            long chunkCoordinate,
            int turns,
            SubChunkInstance[] subChunks,
            LayoutPlanStruct plan,
            int dug,
            double originX,
            double originZ) {

        int width = WorldSetting.QUARRY_WIDTH_BLOCKS;
        int layer = width * width;
        long pitX = (long) Math.floor(resolveSiteX(plan, WorldSetting.QUARRY_SITE_SALT)) - width / 2;
        long pitZ = (long) Math.floor(resolveSiteZ(plan, WorldSetting.QUARRY_SITE_SALT)) - width / 2;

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

                ChunkWriteUtility.clearColumn(subChunks, localX, Math.max(1, topY - depth + 1), topY, localZ);
            }
    }

    // Wood Lot \\

    // True when a world column lies in a settlement's wood lot, cleared as wide as the trees its wood has taken
    boolean isFelled(WorldHandle worldHandle, double worldX, double worldZ) {

        ObjectArrayList<LayoutPlanStruct> plans = settlementCollectBranch.collectAround(
                worldHandle, worldX, worldZ, WorldSetting.SETTLEMENT_WORKS_REACH_BLOCKS);

        for (int i = 0; i < plans.size(); i++) {

            LayoutPlanStruct plan = plans.get(i);
            int wood = saveManager.getMaterialTally(worldHandle, toSettlement(plan), MaterialSource.WOODLOT);

            if (wood == 0)
                continue;

            double trees = Math.ceil((double) wood / WorldSetting.WOOD_LOT_BLOCKS_PER_TREE);
            double radius = Math.sqrt(trees * WorldSetting.WOOD_LOT_AREA_PER_TREE / Math.PI);
            double deltaX = WorldWrapUtility.wrappedBlockDeltaX(
                    worldHandle, (long) Math.floor(worldX), (long) Math.floor(resolveSiteX(plan,
                            WorldSetting.WOOD_LOT_SITE_SALT)));
            double deltaZ = WorldWrapUtility.wrappedBlockDeltaZ(
                    worldHandle, (long) Math.floor(worldZ), (long) Math.floor(resolveSiteZ(plan,
                            WorldSetting.WOOD_LOT_SITE_SALT)));

            if (deltaX * deltaX + deltaZ * deltaZ <= radius * radius)
                return true;
        }

        return false;
    }

    // Site \\

    // Where a settlement works one of its sources: a drawn bearing out from its centre, past its edge
    private static double resolveSiteX(LayoutPlanStruct plan, long salt) {
        return plan.getReferenceX() + Math.cos(resolveBearing(plan, salt)) * resolveSiteDistance(plan);
    }

    private static double resolveSiteZ(LayoutPlanStruct plan, long salt) {
        return plan.getReferenceZ() + Math.sin(resolveBearing(plan, salt)) * resolveSiteDistance(plan);
    }

    private static double resolveBearing(LayoutPlanStruct plan, long salt) {
        return BiomeFieldUtility.hash01(toSettlement(plan) ^ salt) * Math.PI * 2.0;
    }

    private static double resolveSiteDistance(LayoutPlanStruct plan) {
        return Math.max(plan.getMaxX() - plan.getMinX(), plan.getMaxZ() - plan.getMinZ()) * 0.5
                + WorldSetting.SETTLEMENT_WORKS_MARGIN_BLOCKS;
    }
}
