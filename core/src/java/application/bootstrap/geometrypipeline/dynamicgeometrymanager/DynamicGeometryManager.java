package application.bootstrap.geometrypipeline.dynamicgeometrymanager;

import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;

public class DynamicGeometryManager extends ManagerPackage {

    /*
     * Entry point for dynamic geometry assembly. Delegates chunk, subchunk and
     * chunk tree builds to GeometryBuildManager, exposes font glyph assembly
     * to the menu pipeline, and owns the shared async scratch used by
     * synchronous builds. The sources it meshes from — blocks, biomes,
     * coverings and trees — bind themselves in as they awake and the build
     * branches take them up at start, so geometry never asks for the world
     * and an engine without one, the launcher, simply never builds.
     */

    // Internal
    private DynamicGeometryAsyncContainer dynamicGeometryAsyncContainer;
    private GeometryBuildManager geometryBuildManager;

    // Settings
    private int worldHeight;

    // Sources
    private BlockManager blockManager;
    private BlockHandle airBlockHandle;
    private DynamicGeometryType airDynamicGeometryType;
    private BiomeManager biomeManager;
    private CoveringManager coveringManager;
    private ContentManager contentManager;
    private TreeManager treeManager;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.dynamicGeometryAsyncContainer = create(DynamicGeometryAsyncContainer.class);
        this.geometryBuildManager = create(GeometryBuildManager.class);
        create(MacroMeshBranch.class);
        create(TreeShapeMeshBranch.class);

        // Settings
        this.worldHeight = EngineSetting.WORLD_HEIGHT;
    }

    // Sources \\

    public void bindBlockManager(BlockManager blockManager) {

        this.blockManager = blockManager;
        this.airBlockHandle = blockManager.getBlockHandleFromBlockName(WorldSetting.AIR_BLOCK_NAME);
        this.airDynamicGeometryType = airBlockHandle.getGeometry();
    }

    public void bindBiomeManager(BiomeManager biomeManager) {
        this.biomeManager = biomeManager;
    }

    public void bindCoveringManager(CoveringManager coveringManager) {
        this.coveringManager = coveringManager;
    }

    public void bindContentManager(ContentManager contentManager) {
        this.contentManager = contentManager;
    }

    public void bindTreeManager(TreeManager treeManager) {
        this.treeManager = treeManager;
    }

    BlockManager getBlockManager() {
        return blockManager;
    }

    BlockHandle getAirBlockHandle() {
        return airBlockHandle;
    }

    DynamicGeometryType getAirDynamicGeometryType() {
        return airDynamicGeometryType;
    }

    BiomeManager getBiomeManager() {
        return biomeManager;
    }

    CoveringManager getCoveringManager() {
        return coveringManager;
    }

    ContentManager getContentManager() {
        return contentManager;
    }

    TreeManager getTreeManager() {
        return treeManager;
    }

    // Chunk Geometry \\

    public boolean build(
            DynamicGeometryAsyncContainer dynamicGeometryAsyncContainer,
            ChunkInstance chunkInstance) {

        boolean success = true;
        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (int i = 0; i < worldHeight; i++) {
            if (!geometryBuildManager.build(dynamicGeometryAsyncContainer, chunkInstance, subChunks[i]))
                success = false;
        }

        return success;
    }

    public boolean buildSubChunk(
            DynamicGeometryAsyncContainer dynamicGeometryAsyncContainer,
            ChunkInstance chunkInstance,
            int subChunkIndex) {
        return geometryBuildManager.build(
                dynamicGeometryAsyncContainer,
                chunkInstance,
                chunkInstance.getSubChunks()[subChunkIndex]);
    }

    // Tree Geometry \\

    public boolean buildTrees(ChunkInstance chunkInstance) {
        return geometryBuildManager.buildTrees(chunkInstance);
    }

    // Accessible \\

    public DynamicGeometryAsyncContainer getDynamicGeometryAsyncInstance() {
        return dynamicGeometryAsyncContainer;
    }
}