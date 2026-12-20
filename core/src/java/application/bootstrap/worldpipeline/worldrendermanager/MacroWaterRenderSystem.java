package application.bootstrap.worldpipeline.worldrendermanager;

import java.nio.ByteBuffer;
import java.util.Arrays;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.MacroMeshBranch;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroChunkInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroWaterInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

class MacroWaterRenderSystem extends SystemPackage {

    /*
     * Owns every grid's distant sea: one flat plane drawn with the water
     * shader in a single call, lifted to the live tide on the GPU, so it rises
     * and falls with no work here. Where it may show is settled per pixel by
     * two textures. Each macro tile writes its patch of the open water mask
     * when it uploads and clears it when it hides, so the sea stops where the
     * terrain says it stops and a dry basin below sea level stays dry; the
     * coverage texture marks every chunk the grid draws itself, re-resolved
     * only when the anchor or the drawn chunks changed, so chunk water takes
     * over chunk by chunk exactly where the land does. The plane leaves out
     * the cells the grid always draws, the same cells the macro ring never
     * builds, so the water nearest the camera costs nothing here. The plane is
     * drawn through a retained call made with it and removed with it.
     */

    // Internal
    private WorldRenderManager worldRenderManager;
    private MeshManager meshManager;
    private MacroMeshBranch macroMeshBranch;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private TextureManager textureManager;
    private VAOManager vaoManager;
    private RenderManager renderManager;

    // Handles
    private VAOHandle macroWaterVAOHandle;
    private int macroWaterMaterialID;

    // Settings
    private int macroChunkSize;
    private int maskTiles;
    private int maskTexelsPerTile;
    private int maskSpanChunks;
    private int coverageSize;

    // Scratch
    private FloatArrayList planeVertices;
    private ShortArrayList planeIndices;
    private ByteBuffer maskBuffer;
    private ByteBuffer emptyMaskBuffer;
    private byte[] coverageBytes;
    private ByteBuffer coverageBuffer;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.macroChunkSize = EngineSetting.MACRO_CHUNK_SIZE;
        this.maskTiles = WorldSetting.MACRO_WATER_MASK_TILES;
        this.maskTexelsPerTile = WorldSetting.MACRO_WATER_MASK_TEXELS_PER_TILE;
        this.maskSpanChunks = WorldSetting.MACRO_WATER_MASK_SPAN_CHUNKS;
        this.coverageSize = WorldSetting.MACRO_WATER_COVERAGE_SIZE;

        // Scratch
        int maskPatchBytes = maskTexelsPerTile * maskTexelsPerTile * EngineSetting.COLOR_CHANNEL_COUNT;
        int coverageBytesCount = coverageSize * coverageSize * EngineSetting.COLOR_CHANNEL_COUNT;

        this.planeVertices = new FloatArrayList();
        this.planeIndices = new ShortArrayList();
        this.maskBuffer = BufferUtility.newByteBuffer(maskPatchBytes);
        this.emptyMaskBuffer = BufferUtility.newByteBuffer(maskPatchBytes);
        this.coverageBytes = new byte[coverageBytesCount];
        this.coverageBuffer = BufferUtility.newByteBuffer(coverageBytesCount);
    }

    @Override
    protected void get() {

        // Internal
        this.worldRenderManager = get(WorldRenderManager.class);
        this.meshManager = get(MeshManager.class);
        this.macroMeshBranch = get(MacroMeshBranch.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.textureManager = get(TextureManager.class);
        this.vaoManager = get(VAOManager.class);
        this.renderManager = get(RenderManager.class);
    }

    @Override
    protected void start() {

        this.macroWaterVAOHandle = vaoManager.getVAOHandleFromVAOName(WorldSetting.MACRO_WATER_VAO);
        this.macroWaterMaterialID = materialManager.getMaterialIDFromMaterialName(WorldSetting.MACRO_WATER_MATERIAL);
    }

    // Lifecycle \\

    private MacroWaterInstance resolveWater(GridInstance gridInstance) {

        MacroWaterInstance macroWaterInstance = gridInstance.getMacroWaterInstance();

        if (macroWaterInstance != null)
            return macroWaterInstance;

        int renderDistance = gridInstance.getRenderDistance();

        macroMeshBranch.assembleWaterPlane(renderDistance, planeVertices, planeIndices);

        MeshInstance meshInstance = meshManager.createMesh(macroWaterVAOHandle, planeVertices, planeIndices);
        MaterialInstance materialInstance = materialManager.cloneMaterial(macroWaterMaterialID);

        worldRenderManager.prepareMaterial(materialInstance);

        int maskTexture = textureManager.createTexture2D(
                WorldSetting.MACRO_WATER_MASK_SIZE,
                WorldSetting.MACRO_WATER_MASK_SIZE,
                EngineSetting.GL_REPEAT,
                EngineSetting.GL_NEAREST);
        int coverageTexture = textureManager.createTexture2D(
                coverageSize,
                coverageSize,
                EngineSetting.GL_CLAMP_TO_EDGE,
                EngineSetting.GL_NEAREST);

        materialInstance.setUniform(WorldSetting.UNIFORM_MACRO_WATER_MASK, maskTexture);
        materialInstance.setUniform(WorldSetting.UNIFORM_MACRO_WATER_COVERAGE, coverageTexture);

        macroWaterInstance = create(MacroWaterInstance.class);
        macroWaterInstance.constructor(
                meshInstance,
                renderManager.createRetainedCall(modelManager.createModel(meshInstance, materialInstance)),
                maskTexture,
                coverageTexture);
        macroWaterInstance.setPlaneRenderDistance(renderDistance);

        gridInstance.setMacroWaterInstance(macroWaterInstance);

        return macroWaterInstance;
    }

    void disposeWater(GridInstance gridInstance) {

        MacroWaterInstance macroWaterInstance = gridInstance.getMacroWaterInstance();

        if (macroWaterInstance == null)
            return;

        renderManager.removeRetainedCall(macroWaterInstance.getRetainedCall());
        modelManager.removeMesh(macroWaterInstance.getModelInstance());
        textureManager.deleteTexture2D(macroWaterInstance.getMaskTexture());
        textureManager.deleteTexture2D(macroWaterInstance.getCoverageTexture());

        gridInstance.setMacroWaterInstance(null);
    }

    // Plane \\

    private void refreshPlane(MacroWaterInstance macroWaterInstance, GridInstance gridInstance) {

        int renderDistance = gridInstance.getRenderDistance();

        if (macroWaterInstance.getPlaneRenderDistance() == renderDistance)
            return;

        macroMeshBranch.assembleWaterPlane(renderDistance, planeVertices, planeIndices);

        ModelInstance modelInstance = macroWaterInstance.getModelInstance();

        meshManager.updateMesh(macroWaterInstance.getMeshInstance(), planeVertices, planeIndices);
        modelInstance.updateMeshData(macroWaterInstance.getMeshInstance().getMeshData());
        macroWaterInstance.setPlaneRenderDistance(renderDistance);
    }

    // Ring \\

    private void advanceOrigin(MacroWaterInstance macroWaterInstance, GridInstance gridInstance) {

        long activeChunkCoordinate = gridInstance.getActiveChunkCoordinate();

        if (!macroWaterInstance.isAnchored()) {
            macroWaterInstance.anchor(
                    activeChunkCoordinate,
                    Math.floorMod(Coordinate2Long.unpackX(activeChunkCoordinate), maskSpanChunks),
                    Math.floorMod(Coordinate2Long.unpackY(activeChunkCoordinate), maskSpanChunks));
            return;
        }

        long lastActiveChunkCoordinate = macroWaterInstance.getLastActiveChunkCoordinate();

        if (activeChunkCoordinate == lastActiveChunkCoordinate)
            return;

        long step = WorldWrapUtility.unwrapToGridCoordinate(
                gridInstance.getWorldHandle(),
                lastActiveChunkCoordinate,
                activeChunkCoordinate);

        macroWaterInstance.anchor(
                activeChunkCoordinate,
                Math.floorMod(macroWaterInstance.getOriginChunkX() + Coordinate2Long.unpackX(step), maskSpanChunks),
                Math.floorMod(macroWaterInstance.getOriginChunkZ() + Coordinate2Long.unpackY(step), maskSpanChunks));
    }

    private int resolveMaskSlot(
            MacroWaterInstance macroWaterInstance,
            MacroChunkInstance macroChunkInstance,
            GridInstance gridInstance) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                gridInstance.getWorldHandle(),
                gridInstance.getActiveChunkCoordinate(),
                macroChunkInstance.getCoordinate());

        int slotX = Math.floorMod(macroWaterInstance.getOriginChunkX() + Coordinate2Long.unpackX(delta), maskSpanChunks)
                / macroChunkSize;
        int slotZ = Math.floorMod(macroWaterInstance.getOriginChunkZ() + Coordinate2Long.unpackY(delta), maskSpanChunks)
                / macroChunkSize;

        return slotZ * maskTiles + slotX;
    }

    // Mask \\

    void writeMask(MacroChunkInstance macroChunkInstance, GridInstance gridInstance) {

        MacroWaterInstance macroWaterInstance = resolveWater(gridInstance);

        advanceOrigin(macroWaterInstance, gridInstance);

        int slot = resolveMaskSlot(macroWaterInstance, macroChunkInstance, gridInstance);

        maskBuffer.clear();
        maskBuffer.put(macroChunkInstance.getMacroDataSyncContainer().getWaterMask());
        uploadMaskPatch(macroWaterInstance, slot, maskBuffer);

        macroWaterInstance.setSlotOwner(slot, macroChunkInstance);
        macroChunkInstance.setWaterMaskSlot(slot);
    }

    void clearMask(MacroChunkInstance macroChunkInstance, GridInstance gridInstance) {

        MacroWaterInstance macroWaterInstance = gridInstance.getMacroWaterInstance();

        if (macroWaterInstance == null || !macroChunkInstance.hasWaterMaskSlot())
            return;

        int slot = macroChunkInstance.getWaterMaskSlot();

        if (macroWaterInstance.getSlotOwner(slot) == macroChunkInstance) {
            uploadMaskPatch(macroWaterInstance, slot, emptyMaskBuffer);
            macroWaterInstance.setSlotOwner(slot, null);
        }

        macroChunkInstance.setWaterMaskSlot(EngineSetting.INDEX_NOT_FOUND);
    }

    private void uploadMaskPatch(MacroWaterInstance macroWaterInstance, int slot, ByteBuffer pixels) {
        textureManager.updateTexture2D(
                macroWaterInstance.getMaskTexture(),
                (slot % maskTiles) * maskTexelsPerTile,
                (slot / maskTiles) * maskTexelsPerTile,
                maskTexelsPerTile,
                maskTexelsPerTile,
                pixels);
    }

    // Coverage \\

    private void refreshCoverage(MacroWaterInstance macroWaterInstance, GridInstance gridInstance) {

        long anchorCoordinate = gridInstance.getActiveChunkCoordinate();
        int drawnRevision = worldRenderManager.getDrawnRevision();

        if (macroWaterInstance.isCoverageCurrent(anchorCoordinate, drawnRevision))
            return;

        resolveCoverage(gridInstance);
        macroWaterInstance.setCoverageCurrent(anchorCoordinate, drawnRevision);

        coverageBuffer.clear();
        coverageBuffer.put(coverageBytes);
        textureManager.updateTexture2D(macroWaterInstance.getCoverageTexture(), 0, 0, coverageSize, coverageSize,
                coverageBuffer);
    }

    private void resolveCoverage(GridInstance gridInstance) {

        Arrays.fill(coverageBytes, (byte) 0);

        WorldHandle worldHandle = gridInstance.getWorldHandle();
        long activeChunkCoordinate = gridInstance.getActiveChunkCoordinate();
        int activeX = Coordinate2Long.unpackX(activeChunkCoordinate);
        int activeZ = Coordinate2Long.unpackY(activeChunkCoordinate);
        int gridHalf = gridInstance.getRenderHalf();
        int center = coverageSize / EngineSetting.HALVES_PER_WHOLE;
        byte drawn = (byte) EngineSetting.PACKED_COLOR_CHANNEL_MASK;

        for (int z = -gridHalf; z < gridHalf; z++) {
            for (int x = -gridHalf; x < gridHalf; x++) {

                long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(
                        worldHandle,
                        Coordinate2Long.pack(activeX + x, activeZ + z));

                if (!worldRenderManager.isChunkDrawn(gridInstance, chunkCoordinate))
                    continue;

                coverageBytes[((z + center) * coverageSize + x + center) * EngineSetting.COLOR_CHANNEL_COUNT] = drawn;
            }
        }
    }

    // Render \\

    void renderGridWater(GridInstance gridInstance, WindowInstance windowInstance) {

        MacroWaterInstance macroWaterInstance = resolveWater(gridInstance);

        advanceOrigin(macroWaterInstance, gridInstance);
        refreshPlane(macroWaterInstance, gridInstance);
        refreshCoverage(macroWaterInstance, gridInstance);

        macroWaterInstance.getModelInstance().getMaterial().setUniform(WorldSetting.UNIFORM_MACRO_WATER_ANCHOR,
                macroWaterInstance.getAnchorUniform());

        worldRenderManager.pushWaterCall(macroWaterInstance.getRetainedCall(), gridInstance, windowInstance);
    }
}
