package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.entitypipeline.placement.PlacementPreviewKind;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate4Long;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class PlacementPreviewRenderSystem extends SystemPackage {

    /*
     * Draws what an action would do where it aims, as a building game's
     * placement preview: a frame round the cell or octant a piece goes into,
     * green where the game takes it and red where it refuses, black round the
     * block a held tool breaks, and the ghost of an item set down, its own
     * model in green or red, screen-door dithered. The frame is one cube's
     * twelve edges, meshed once from sub-voxel bars and scaled to a cell or
     * an octant, standing a little proud so it never shares a face's plane.
     * Every material writes the G-buffer flat and glowing, so lighting never
     * dims it. The game hands it a preview resolved against the world, placed
     * relative to the viewer's chunk; the editor's voxel previews hand it a
     * frame by its corner and size directly, the same frame and colours.
     */

    // Internal
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private ItemModelManager itemModelManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private SubVoxelManager subVoxelManager;

    // Frame
    private ObjectArrayList<MeshInstance> frameMeshes;

    // Materials
    private int validMaterialID;
    private int refusedMaterialID;
    private int breakMaterialID;
    private int ghostValidMaterialID;
    private int ghostRefusedMaterialID;

    // Settings
    private int chunkSize;
    private int subVoxelResolution;
    private float frameGrowth;

    // Scratch
    private Matrix4 frameMatrix;
    private Matrix4 ghostMatrix;

    // Base \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.subVoxelResolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.frameGrowth = EngineSetting.PLACEMENT_PREVIEW_FRAME_GROWTH;

        // Scratch
        this.frameMatrix = new Matrix4();
        this.ghostMatrix = new Matrix4();
    }

    @Override
    protected void get() {
        this.renderManager = get(RenderManager.class);
        this.materialManager = get(MaterialManager.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.subVoxelManager = get(SubVoxelManager.class);
    }

    @Override
    protected void awake() {

        // Materials
        this.validMaterialID = resolveMaterial(EngineSetting.PLACEMENT_PREVIEW_VALID_MATERIAL);
        this.refusedMaterialID = resolveMaterial(EngineSetting.PLACEMENT_PREVIEW_REFUSED_MATERIAL);
        this.breakMaterialID = resolveMaterial(EngineSetting.PLACEMENT_PREVIEW_BREAK_MATERIAL);
        this.ghostValidMaterialID = resolveMaterial(EngineSetting.PLACEMENT_PREVIEW_GHOST_VALID_MATERIAL);
        this.ghostRefusedMaterialID = resolveMaterial(EngineSetting.PLACEMENT_PREVIEW_GHOST_REFUSED_MATERIAL);

        // Frame
        this.frameMeshes = buildFrame();
    }

    private int resolveMaterial(String materialName) {
        return materialManager.getMaterialIDFromMaterialName(materialName);
    }

    // One cube's twelve edges as bars of sub-voxels, meshed once as an item mesh one block across
    private ObjectArrayList<MeshInstance> buildFrame() {

        SubVoxelGridStruct grid = new SubVoxelGridStruct();
        int thickness = EngineSetting.PLACEMENT_PREVIEW_FRAME_THICKNESS;
        int[] sides = { 0, subVoxelResolution - thickness };

        for (int a : sides)
            for (int b : sides) {
                grid.fillBox(0, a, b, subVoxelResolution, a + thickness, b + thickness, 0, false);
                grid.fillBox(a, 0, b, a + thickness, subVoxelResolution, b + thickness, 0, false);
                grid.fillBox(a, b, 0, a + thickness, b + thickness, subVoxelResolution, 0, false);
            }

        return subVoxelManager.createGridMeshes(grid, new int[1]);
    }

    // Render \\

    // The preview an entity's actions resolved, placed relative to the viewer's chunk
    public void pushPreview(
            PlacementPreviewStruct preview,
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            FBOInstance targetFbo,
            WindowInstance window) {

        if (preview.getKind() == PlacementPreviewKind.NONE)
            return;

        long originX = (long) Coordinate2Long.unpackX(viewerChunkCoordinate) * chunkSize;
        long originZ = (long) Coordinate2Long.unpackY(viewerChunkCoordinate) * chunkSize;
        long chunkX = (long) Coordinate2Long.unpackX(preview.getChunkCoordinate()) * chunkSize;
        long chunkZ = (long) Coordinate2Long.unpackY(preview.getChunkCoordinate()) * chunkSize;

        if (preview.getKind() == PlacementPreviewKind.ITEM) {

            long packed = preview.getPackedPosition();
            float resolution = subVoxelResolution;

            itemRotationBufferSystem.composeTransform(
                    WorldWrapUtility.wrappedBlockDeltaX(worldHandle, chunkX, originX)
                            + Coordinate4Long.unpackX(packed) / resolution,
                    Coordinate4Long.unpackY(packed) / resolution,
                    WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, chunkZ, originZ)
                            + Coordinate4Long.unpackZ(packed) / resolution,
                    Coordinate4Long.unpackW(packed),
                    ghostMatrix);
            pushGhost(preview.getItem(), ghostMatrix, preview.isValid(), targetFbo,
                    EngineSetting.PLACEMENT_PREVIEW_RENDER_DEPTH, window);
            return;
        }

        float cornerX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, chunkX + preview.getBlockX(), originX);
        float cornerY = preview.getBlockY();
        float cornerZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, chunkZ + preview.getBlockZ(), originZ);
        float size = EngineSetting.BLOCK_SIZE;

        if (preview.hasOctant()) {
            size = GeometrySetting.SUB_BLOCK_SIZE;
            cornerX += SubBlockUtility.getOctantX(preview.getOctant()) * size;
            cornerY += SubBlockUtility.getOctantY(preview.getOctant()) * size;
            cornerZ += SubBlockUtility.getOctantZ(preview.getOctant()) * size;
        }

        pushFrame(cornerX, cornerY, cornerZ, size, preview.getKind(), preview.isValid(), targetFbo,
                EngineSetting.PLACEMENT_PREVIEW_RENDER_DEPTH, window);
    }

    // The frame round a cube given by its corner and size, in the colour a kind and the game's answer give it
    public void pushFrame(
            float cornerX,
            float cornerY,
            float cornerZ,
            float size,
            PlacementPreviewKind kind,
            boolean valid,
            FBOInstance targetFbo,
            int depth,
            WindowInstance window) {

        float scale = size * (1f + frameGrowth);
        float inset = size * frameGrowth * 0.5f;
        int materialID = kind == PlacementPreviewKind.BREAK && valid
                ? breakMaterialID
                : valid ? validMaterialID : refusedMaterialID;

        frameMatrix.set(
                scale, 0, 0, cornerX - inset,
                0, scale, 0, cornerY - inset,
                0, 0, scale, cornerZ - inset,
                0, 0, 0, 1);

        for (int i = 0; i < frameMeshes.size(); i++) {

            ModelInstance model = itemModelManager.acquireModel(frameMeshes.get(i).getMeshData(), materialID);

            model.getMaterial().setUniform(EngineSetting.UNIFORM_ITEM_MODEL, frameMatrix);
            renderManager.pushRenderCall(model, targetFbo, depth, window);
        }
    }

    // An item's ghost where a placement matrix stands it, green where it may be set down and red where it may not
    public void pushGhost(
            ItemDefinitionHandle item,
            Matrix4 placement,
            boolean valid,
            FBOInstance targetFbo,
            int depth,
            WindowInstance window) {

        ModelInstance model = itemModelManager.acquireModel(
                item.getMeshHandle(), valid ? ghostValidMaterialID : ghostRefusedMaterialID);

        model.getMaterial().setUniform(EngineSetting.UNIFORM_ITEM_MODEL, placement);
        renderManager.pushRenderCall(model, targetFbo, depth, window);
    }
}
