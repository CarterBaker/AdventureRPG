package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.entitypipeline.placement.PlacementPreviewKind;
import application.bootstrap.entitypipeline.placementmanager.PlacementPreviewRenderSystem;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.constructeditor.VoxelPreviewPlacementStruct;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VoxelPreviewRenderSystem extends SystemPackage {

    /*
     * Draws what the window's VoxelPreviewSystem lays into its scene target:
     * every mesh where it stands, its corner at the model origin, and every
     * item turned and stood at its corner, with the item viewer material the
     * Ship Viewer draws hulls and cargo with, which shades faces as the
     * game's G-buffer receives them and lights them here, never cut away, and
     * every overlay's meshes over them in that overlay's see-through
     * material, then the placement preview through the game's own
     * PlacementPreviewRenderSystem, so a tab's frame and ghost are the
     * game's. Every draw takes a model of its own from ItemModelManager.
     */

    // Internal
    private VoxelPreviewSystem voxelPreviewSystem;
    private ItemModelManager itemModelManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private PlacementPreviewRenderSystem placementPreviewRenderSystem;

    // Render Target
    private FBOInstance fboInstance;

    // Materials
    private int previewMaterialID;
    private int[] overlayMaterialIDs;

    // Placement
    private Matrix4 restMatrix;
    private Matrix4 itemMatrix;
    private Matrix4 ghostMatrix;
    private Float cutawayNone;

    // Internal \\

    @Override
    protected void create() {

        this.restMatrix = new Matrix4();
        this.itemMatrix = new Matrix4();
        this.ghostMatrix = new Matrix4();
        this.cutawayNone = EditorSetting.ITEM_VIEWER_CUTAWAY_NONE;
    }

    @Override
    protected void get() {

        this.voxelPreviewSystem = get(VoxelPreviewSystem.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.placementPreviewRenderSystem = get(PlacementPreviewRenderSystem.class);
    }

    @Override
    protected void awake() {

        this.fboInstance = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_VIEWER, context.getWindow());

        // Materials
        this.previewMaterialID = materialManager.getMaterialIDFromMaterialName(EditorSetting.ITEM_VIEWER_MATERIAL);
        itemModelManager.registerPaintedTwin(
                previewMaterialID,
                materialManager.getMaterialIDFromMaterialName(EditorSetting.ITEM_VIEWER_PAINTED_MATERIAL));
        this.overlayMaterialIDs = new int[ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_MATERIALS.length];

        for (int overlay = 0; overlay < overlayMaterialIDs.length; overlay++)
            overlayMaterialIDs[overlay] = materialManager.getMaterialIDFromMaterialName(
                    ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_MATERIALS[overlay]);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        for (int i = 0; i < voxelPreviewSystem.getMeshes().size(); i++)
            push(itemModelManager.acquireModel(voxelPreviewSystem.getMeshes().get(i).getMeshData(), previewMaterialID),
                    restMatrix, windowInstance);

        for (int i = 0; i < voxelPreviewSystem.getItems().size(); i++) {

            itemRotationBufferSystem.composeTransform(
                    voxelPreviewSystem.getItemCorner(i, EngineSetting.AXIS_X),
                    voxelPreviewSystem.getItemCorner(i, EngineSetting.AXIS_Y),
                    voxelPreviewSystem.getItemCorner(i, EngineSetting.AXIS_Z),
                    voxelPreviewSystem.getItemOrientation(i),
                    itemMatrix);

            ItemDefinitionHandle itemDefinitionHandle = voxelPreviewSystem.getItems().get(i);

            for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++)
                push(itemModelManager.acquireModel(
                        itemDefinitionHandle, ItemSetting.ITEM_LOOK_DEFAULT, mesh, previewMaterialID),
                        itemMatrix, windowInstance);
        }

        for (int overlay = 0; overlay < overlayMaterialIDs.length; overlay++) {

            ObjectArrayList<MeshInstance> overlayMeshes = voxelPreviewSystem.getOverlayMeshes(overlay);

            for (int i = 0; i < overlayMeshes.size(); i++)
                renderManager.pushRenderCall(
                        itemModelManager.acquireModel(overlayMeshes.get(i).getMeshData(), overlayMaterialIDs[overlay]),
                        fboInstance, ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_DEPTH, windowInstance);
        }

        pushPlacement(voxelPreviewSystem.getPlacement(), windowInstance);
        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_WORLD, windowInstance);
    }

    private void pushPlacement(VoxelPreviewPlacementStruct voxelPreviewPlacementStruct, WindowInstance windowInstance) {

        if (voxelPreviewPlacementStruct.getKind() == PlacementPreviewKind.NONE)
            return;

        if (voxelPreviewPlacementStruct.getKind() != PlacementPreviewKind.ITEM) {
            placementPreviewRenderSystem.pushFrame(
                    voxelPreviewPlacementStruct.getCornerX(), voxelPreviewPlacementStruct.getCornerY(),
                    voxelPreviewPlacementStruct.getCornerZ(), voxelPreviewPlacementStruct.getSize(),
                    voxelPreviewPlacementStruct.getKind(), voxelPreviewPlacementStruct.isValid(), fboInstance,
                    ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_DEPTH,
                    windowInstance);
            return;
        }

        itemRotationBufferSystem.composeTransform(
                voxelPreviewPlacementStruct.getCornerX(), voxelPreviewPlacementStruct.getCornerY(),
                voxelPreviewPlacementStruct.getCornerZ(), voxelPreviewPlacementStruct.getOrientation(),
                ghostMatrix);
        placementPreviewRenderSystem.pushGhost(
                voxelPreviewPlacementStruct.getItem(), ItemSetting.ITEM_LOOK_DEFAULT, ghostMatrix,
                voxelPreviewPlacementStruct.isValid(), fboInstance,
                ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_DEPTH, windowInstance);
    }

    private void push(ModelInstance modelInstance, Matrix4 placement, WindowInstance windowInstance) {

        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, placement);
        modelInstance.getMaterial().setUniform(EditorSetting.ITEM_VIEWER_UNIFORM_CUTAWAY_HEIGHT, cutawayNone);
        renderManager.pushRenderCall(
                modelInstance, fboInstance, ConstructEditorSetting.VOXEL_PREVIEW_DEPTH, windowInstance);
    }
}
