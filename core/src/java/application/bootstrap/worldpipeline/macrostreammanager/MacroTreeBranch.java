package application.bootstrap.worldpipeline.macrostreammanager;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeModelUtility;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeStandInUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeSiteStruct;
import application.bootstrap.worldpipeline.tree.TreeStandIn;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.util.TreeImpostorUtility;
import application.bootstrap.worldpipeline.util.TreeLodUtility;
import application.bootstrap.worldpipeline.util.TreeSkeletonUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.graphics.color.PackedColorUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

public class MacroTreeBranch extends BranchPackage {

    /*
     * Async — the trees the macro terrain nearer than its canopy stands in one
     * by one, on a tile sampled finely enough to show them. Every wild tree
     * rooted in the tile is found exactly where chunk placement finds it,
     * through TreeManager.collectSites(), stood on the tile's own surface and
     * handed over as its species' impostor instance, which
     * TreeImpostorRenderSystem draws while the grid does not hold the tree's
     * chunk. A tile near the grid whose tree stands nearer than the impostor
     * stage draws it as a model of itself at its own LOD instead, the very
     * look the grid would draw it with, every vertex naming the chunk its
     * tree roots in, so it yields whole the moment the grid draws that chunk.
     * Only a species with no impostor baked yet falls back to the flat-colored
     * stand-ins its crown is judged as: resolveStandIn() is the one place a
     * tile's resolution picks how finely, the finest tiles faceting each lump
     * round over a tapered trunk, coarser ones keeping each lump a plain
     * diamond and the coarsest drawing the whole crown as one spire reaching
     * down to the root, and a crown spanning a good share of a cell drawn
     * finer than its tile asks. A root under water is left out: a cell wholly
     * dry or wholly wet answers from its corners, and a shore cell asks the
     * terrain at the root itself. The shapes are laid into the tile's mesh by
     * MacroMeshBranch.
     */

    // Internal
    private TreeManager treeManager;
    private WorldGenerationManager worldGenerationManager;

    // Settings
    private int chunkSize;
    private int macroChunkSize;
    private int tileSizeBlocks;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.macroChunkSize = EngineSetting.MACRO_CHUNK_SIZE;
        this.tileSizeBlocks = WorldSetting.MACRO_TILE_SIZE_BLOCKS;
    }

    @Override
    protected void get() {

        this.treeManager = get(TreeManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Sample \\

    boolean drawsStandIns(int cellsPerSide) {
        return cellsPerSide >= WorldSetting.TREE_STAND_IN_MIN_CELLS_PER_SIDE;
    }

    TreeStandIn resolveStandIn(int cellsPerSide) {

        if (cellsPerSide >= WorldSetting.TREE_STAND_IN_FACETED_CELLS_PER_SIDE)
            return TreeStandIn.FACETED;

        if (cellsPerSide >= WorldSetting.TREE_STAND_IN_PLAIN_CELLS_PER_SIDE)
            return TreeStandIn.PLAIN;

        return TreeStandIn.SPIRE;
    }

    private TreeStandIn resolveShape(TreeStandIn tier, float crownRadius, int cellsPerSide) {

        float cells = crownRadius * cellsPerSide / tileSizeBlocks;
        TreeStandIn bySize = cells >= WorldSetting.TREE_STAND_IN_FACETED_CROWN_CELLS
                ? TreeStandIn.FACETED
                : cells >= WorldSetting.TREE_STAND_IN_PLAIN_CROWN_CELLS ? TreeStandIn.PLAIN : TreeStandIn.SPIRE;

        return bySize.ordinal() < tier.ordinal() ? bySize : tier;
    }

    // Worker
    void sampleStandIns(MacroBuildAsyncContainer macroBuildAsyncContainer, WorldHandle worldHandle, long coordinate) {

        macroBuildAsyncContainer.crownsMacroStandInStruct.clear();
        macroBuildAsyncContainer.trunksMacroStandInStruct.clear();

        if (!macroBuildAsyncContainer.standIns)
            return;

        TreeStandIn tier = resolveStandIn(macroBuildAsyncContainer.cellsPerSide);

        long originX = (long) Coordinate2Long.unpackX(coordinate) * chunkSize;
        long originZ = (long) Coordinate2Long.unpackY(coordinate) * chunkSize;

        treeManager.collectSites(
                macroBuildAsyncContainer.homeSurfacePointStruct,
                originX,
                originZ,
                originX + tileSizeBlocks - 1,
                originZ + tileSizeBlocks - 1,
                macroBuildAsyncContainer.sites);

        for (int i = 0; i < macroBuildAsyncContainer.sites.size(); i++)
            standIn(macroBuildAsyncContainer, worldHandle, tier, macroBuildAsyncContainer.sites.get(i), originX,
                    originZ);

        macroBuildAsyncContainer.sites.clear();
    }

    private void standIn(
            MacroBuildAsyncContainer macroBuildAsyncContainer,
            WorldHandle worldHandle,
            TreeStandIn tier,
            TreeSiteStruct treeSiteStruct,
            long originX,
            long originZ) {

        int blockX = (int) WorldWrapUtility.wrappedBlockDeltaX(worldHandle, treeSiteStruct.getAnchorX(), originX);
        int blockZ = (int) WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, treeSiteStruct.getAnchorZ(), originZ);
        float rootX = blockX + WorldSetting.TREE_ROOT_CENTER_BLOCKS;
        float rootZ = blockZ + WorldSetting.TREE_ROOT_CENTER_BLOCKS;

        if (isFlooded(macroBuildAsyncContainer, worldHandle, treeSiteStruct, rootX, rootZ))
            return;

        TreeHandle treeHandle = treeSiteStruct.getTreeHandle();
        float rootY = resolveSurface(macroBuildAsyncContainer, rootX, rootZ);
        float cover = blockZ / chunkSize * macroChunkSize + blockX / chunkSize;
        int lod = macroBuildAsyncContainer.treeModels
                ? treeManager.resolveTreeLod(worldHandle, treeSiteStruct.getAnchorX(), treeSiteStruct.getAnchorZ())
                : WorldSetting.TREE_LOD_IMPOSTOR;

        if (TreeLodUtility.isImpostor(treeHandle, lod, false)) {
            addImpostor(macroBuildAsyncContainer, treeSiteStruct, rootY);
            return;
        }

        if (macroBuildAsyncContainer.treeModels) {

            int barkStart = macroBuildAsyncContainer.modelBark.size();
            int leafStart = macroBuildAsyncContainer.modelLeaves.size();

            TreeModelUtility.emitSite(
                    treeHandle, treeSiteStruct.getSeed(), treeSiteStruct.getAge(), rootX, rootY, rootZ, lod,
                    macroBuildAsyncContainer.treeModelStruct, macroBuildAsyncContainer.modelBark,
                    macroBuildAsyncContainer.modelLeaves);
            TreeModelUtility.markCover(macroBuildAsyncContainer.modelBark, barkStart, cover);
            TreeModelUtility.markCover(macroBuildAsyncContainer.modelLeaves, leafStart, cover);
            return;
        }

        float matureHeight = TreeSkeletonUtility.resolveMatureHeight(treeHandle, treeSiteStruct.getSeed());
        float turn = TreeStandInUtility.resolveTurn(treeSiteStruct.getSeed());
        float[] crown = macroBuildAsyncContainer.crown;
        int leafAlbedo = treeHandle.getPartAlbedos()[WorldSetting.TREE_PART_LEAF];
        int barkAlbedo = treeHandle.getPartAlbedos()[WorldSetting.TREE_PART_BARK];

        TreeImpostorUtility.estimateCrown(treeHandle, matureHeight, treeSiteStruct.getAge(), crown);

        TreeStandIn shape = resolveShape(tier, crown[WorldSetting.TREE_IMPOSTOR_CROWN_RADIUS],
                macroBuildAsyncContainer.cellsPerSide);

        if (crown[WorldSetting.TREE_IMPOSTOR_CROWN_RADIUS] > 0f)
            TreeStandInUtility.emitCrown(
                    macroBuildAsyncContainer.crownsMacroStandInStruct, shape, treeHandle.getForm(), crown,
                    macroBuildAsyncContainer.lumps,
                    rootX, rootY, rootZ, turn,
                    leafAlbedo, PackedColorUtility.scale(leafAlbedo, WorldSetting.TREE_CANOPY_SIDE_SHADE), cover);

        TreeStandInUtility.emitTrunk(
                macroBuildAsyncContainer.trunksMacroStandInStruct, shape, rootX, rootY, rootZ,
                crown[WorldSetting.TREE_IMPOSTOR_TRUNK_HALF_WIDTH], crown[WorldSetting.TREE_IMPOSTOR_TRUNK_TOP], turn,
                barkAlbedo, PackedColorUtility.scale(barkAlbedo, WorldSetting.TREE_CANOPY_SIDE_SHADE), cover);
    }

    private void addImpostor(
            MacroBuildAsyncContainer macroBuildAsyncContainer,
            TreeSiteStruct treeSiteStruct,
            float rootY) {

        TreeHandle treeHandle = treeSiteStruct.getTreeHandle();

        if (TreeLodUtility.writeImpostorInstance(
                treeHandle, treeSiteStruct.getSeed(),
                TreeSkeletonUtility.resolveMatureHeight(treeHandle, treeSiteStruct.getSeed()),
                treeSiteStruct.getAge(), treeSiteStruct.getAnchorX(), treeSiteStruct.getAnchorZ(), rootY,
                macroBuildAsyncContainer.impostor, 0)) {
            macroBuildAsyncContainer.impostor[WorldSetting.TREE_IMPOSTOR_FADE_START_FLOAT] =
                    WorldSetting.TREE_IMPOSTOR_WHOLE_START;
            macroBuildAsyncContainer.impostor[WorldSetting.TREE_IMPOSTOR_FADE_DIRECTION_FLOAT] =
                    WorldSetting.TREE_IMPOSTOR_RISING;
            macroBuildAsyncContainer.modelImpostors.addElements(macroBuildAsyncContainer.modelImpostors.size(),
                    macroBuildAsyncContainer.impostor);
        }
    }

    // Water \\

    private boolean isFlooded(
            MacroBuildAsyncContainer macroBuildAsyncContainer,
            WorldHandle worldHandle,
            TreeSiteStruct treeSiteStruct,
            float rootX,
            float rootZ) {

        int corner = resolveCellCorner(macroBuildAsyncContainer, rootX, rootZ);
        int samplesPerSide = macroBuildAsyncContainer.getSamplesPerSide();
        int wetCorners = countWet(macroBuildAsyncContainer, corner) + countWet(macroBuildAsyncContainer, corner + 1)
                + countWet(macroBuildAsyncContainer, corner + samplesPerSide)
                + countWet(macroBuildAsyncContainer, corner + samplesPerSide + 1);

        if (wetCorners == 0)
            return false;

        if (wetCorners == RenderSetting.QUAD_VERTEX_COUNT)
            return true;

        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = macroBuildAsyncContainer.terrainSurfaceSampleStruct;
        SurfacePointStruct anchorSurfacePointStruct =
                macroBuildAsyncContainer.homeSurfacePointStruct.resolve(treeSiteStruct.getAnchorX(),
                treeSiteStruct.getAnchorZ());

        worldGenerationManager.sampleSurface(worldHandle, anchorSurfacePointStruct.getCanonicalX(),
                anchorSurfacePointStruct.getCanonicalZ(), terrainSurfaceSampleStruct);

        return terrainSurfaceSampleStruct.isOpenWater() || terrainSurfaceSampleStruct.isLakeWater();
    }

    private int countWet(MacroBuildAsyncContainer macroBuildAsyncContainer, int sample) {
        return macroBuildAsyncContainer.openWater[sample] || macroBuildAsyncContainer.stillWater[sample] ? 1 : 0;
    }

    // Surface \\

    private float resolveSurface(MacroBuildAsyncContainer macroBuildAsyncContainer, float x, float z) {

        float cellSizeBlocks = (float) tileSizeBlocks / macroBuildAsyncContainer.cellsPerSide;
        int corner = resolveCellCorner(macroBuildAsyncContainer, x, z);
        int samplesPerSide = macroBuildAsyncContainer.getSamplesPerSide();
        float shareX = Math.min(x / cellSizeBlocks - corner % samplesPerSide, 1f);
        float shareZ = Math.min(z / cellSizeBlocks - corner / samplesPerSide, 1f);
        float low = macroBuildAsyncContainer.heightBlocks[corner];
        float lowNext = macroBuildAsyncContainer.heightBlocks[corner + 1];
        float high = macroBuildAsyncContainer.heightBlocks[corner + samplesPerSide];
        float highNext = macroBuildAsyncContainer.heightBlocks[corner + samplesPerSide + 1];

        if (shareX + shareZ <= 1f)
            return low + (lowNext - low) * shareX + (high - low) * shareZ;

        return highNext + (high - highNext) * (1f - shareX) + (lowNext - highNext) * (1f - shareZ);
    }

    private int resolveCellCorner(MacroBuildAsyncContainer macroBuildAsyncContainer, float x, float z) {

        float cellSizeBlocks = (float) tileSizeBlocks / macroBuildAsyncContainer.cellsPerSide;
        int lastCell = macroBuildAsyncContainer.cellsPerSide - 1;
        int cellX = Math.min((int) (x / cellSizeBlocks), lastCell);
        int cellZ = Math.min((int) (z / cellSizeBlocks), lastCell);

        return cellZ * macroBuildAsyncContainer.getSamplesPerSide() + cellX;
    }
}
