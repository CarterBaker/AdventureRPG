package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.placement.PlacementPreviewKind;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.itempipeline.ItemSetting;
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

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.subVoxelResolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.frameGrowth = EntitySetting.PLACEMENT_PREVIEW_FRAME_GROWTH;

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
        this.validMaterialID = resolveMaterial(EntitySetting.PLACEMENT_PREVIEW_VALID_MATERIAL);
        this.refusedMaterialID = resolveMaterial(EntitySetting.PLACEMENT_PREVIEW_REFUSED_MATERIAL);
        this.breakMaterialID = resolveMaterial(EntitySetting.PLACEMENT_PREVIEW_BREAK_MATERIAL);
        this.ghostValidMaterialID = resolveMaterial(EntitySetting.PLACEMENT_PREVIEW_GHOST_VALID_MATERIAL);
        this.ghostRefusedMaterialID = resolveMaterial(EntitySetting.PLACEMENT_PREVIEW_GHOST_REFUSED_MATERIAL);

        // Frame
        this.frameMeshes = buildFrame();
    }

    private int resolveMaterial(String materialName) {
        return materialManager.getMaterialIDFromMaterialName(materialName);
    }

    private ObjectArrayList<MeshInstance> buildFrame() {

        SubVoxelGridStruct subVoxelGridStruct = new SubVoxelGridStruct();
        int thickness = EntitySetting.PLACEMENT_PREVIEW_FRAME_THICKNESS;
        int[] sides = { 0, subVoxelResolution - thickness };

        for (int a : sides)
            for (int b : sides) {
                subVoxelGridStruct.fillBox(0, a, b, subVoxelResolution, a + thickness, b + thickness, 0, false);
                subVoxelGridStruct.fillBox(a, 0, b, a + thickness, subVoxelResolution, b + thickness, 0, false);
                subVoxelGridStruct.fillBox(a, b, 0, a + thickness, b + thickness, subVoxelResolution, 0, false);
            }

        return subVoxelManager.createGridMeshes(subVoxelGridStruct, new int[1]);
    }

    // Render \\

    public void pushPreview(
            PlacementPreviewStruct placementPreviewStruct,
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        if (placementPreviewStruct.getKind() == PlacementPreviewKind.NONE)
            return;

        long originX = (long) Coordinate2Long.unpackX(viewerChunkCoordinate) * chunkSize;
        long originZ = (long) Coordinate2Long.unpackY(viewerChunkCoordinate) * chunkSize;
        long chunkX = (long) Coordinate2Long.unpackX(placementPreviewStruct.getChunkCoordinate()) * chunkSize;
        long chunkZ = (long) Coordinate2Long.unpackY(placementPreviewStruct.getChunkCoordinate()) * chunkSize;

        if (placementPreviewStruct.getKind() == PlacementPreviewKind.ITEM) {

            long packed = placementPreviewStruct.getPackedPosition();
            float resolution = subVoxelResolution;

            itemRotationBufferSystem.composeTransform(
                    WorldWrapUtility.wrappedBlockDeltaX(worldHandle, chunkX, originX)
                            + Coordinate4Long.unpackX(packed) / resolution,
                    Coordinate4Long.unpackY(packed) / resolution,
                    WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, chunkZ, originZ)
                            + Coordinate4Long.unpackZ(packed) / resolution,
                    Coordinate4Long.unpackW(packed),
                    ghostMatrix);
            pushGhost(placementPreviewStruct.getItem(), placementPreviewStruct.getLook(), ghostMatrix,
                    placementPreviewStruct.isValid(), fboInstance, EntitySetting.PLACEMENT_PREVIEW_RENDER_DEPTH, windowInstance);
            return;
        }

        float cornerX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, chunkX + placementPreviewStruct.getBlockX(),
                originX);
        float cornerY = placementPreviewStruct.getBlockY();
        float cornerZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, chunkZ + placementPreviewStruct.getBlockZ(),
                originZ);
        float size = EngineSetting.BLOCK_SIZE;

        if (placementPreviewStruct.hasOctant()) {
            size = GeometrySetting.SUB_BLOCK_SIZE;
            cornerX += SubBlockUtility.getOctantX(placementPreviewStruct.getOctant()) * size;
            cornerY += SubBlockUtility.getOctantY(placementPreviewStruct.getOctant()) * size;
            cornerZ += SubBlockUtility.getOctantZ(placementPreviewStruct.getOctant()) * size;
        }

        pushFrame(cornerX, cornerY, cornerZ, size, placementPreviewStruct.getKind(), placementPreviewStruct.isValid(),
                fboInstance,
                EntitySetting.PLACEMENT_PREVIEW_RENDER_DEPTH, windowInstance);
    }

    public void pushFrame(
            float cornerX,
            float cornerY,
            float cornerZ,
            float size,
            PlacementPreviewKind kind,
            boolean valid,
            FBOInstance fboInstance,
            int depth,
            WindowInstance windowInstance) {

        float scale = size * (1f + frameGrowth);
        float inset = size * frameGrowth * EngineSetting.HALF;
        int materialID = kind == PlacementPreviewKind.BREAK && valid
                ? breakMaterialID
                : valid ? validMaterialID : refusedMaterialID;

        frameMatrix.set(
                scale, 0, 0, cornerX - inset,
                0, scale, 0, cornerY - inset,
                0, 0, scale, cornerZ - inset,
                0, 0, 0, 1);

        for (int i = 0; i < frameMeshes.size(); i++) {

            ModelInstance modelInstance = itemModelManager.acquireModel(frameMeshes.get(i).getMeshData(), materialID);

            modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, frameMatrix);
            renderManager.pushRenderCall(modelInstance, fboInstance, depth, windowInstance);
        }
    }

    public void pushGhost(
            ItemDefinitionHandle itemDefinitionHandle,
            long look,
            Matrix4 placement,
            boolean valid,
            FBOInstance fboInstance,
            int depth,
            WindowInstance windowInstance) {
        for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++) {

            ModelInstance modelInstance = itemModelManager.acquireModel(
                    itemDefinitionHandle, look, mesh, valid ? ghostValidMaterialID : ghostRefusedMaterialID);

            modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, placement);
            renderManager.pushRenderCall(modelInstance, fboInstance, depth, windowInstance);
        }
    }
}
