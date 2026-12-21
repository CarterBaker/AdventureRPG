package editor.runtime.voxelpreview;

import application.bootstrap.entitypipeline.placement.PlacementPreviewKind;
import application.bootstrap.entitypipeline.placementmanager.PlacementPreviewRenderSystem;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.kernel.windowpipeline.window.WindowInstance;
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
    private FBOInstance sceneFbo;

    // Materials
    private int previewMaterialID;
    private int[] overlayMaterialIDs;

    // Placement — the meshes where they stand, one item's place, and the cutaway boxed once for every draw
    private Matrix4 restMatrix;
    private Matrix4 itemMatrix;
    private Matrix4 ghostMatrix;
    private Float cutawayNone;

    // Base \\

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

        this.sceneFbo = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_SCENE, context.getWindow());

        // Materials
        this.previewMaterialID = materialManager.getMaterialIDFromMaterialName(EditorSetting.ITEM_VIEWER_MATERIAL);
        itemModelManager.registerPaintedTwin(
                previewMaterialID,
                materialManager.getMaterialIDFromMaterialName(EditorSetting.ITEM_VIEWER_PAINTED_MATERIAL));
        this.overlayMaterialIDs = new int[EditorSetting.VOXEL_PREVIEW_OVERLAY_MATERIALS.length];

        for (int overlay = 0; overlay < overlayMaterialIDs.length; overlay++)
            overlayMaterialIDs[overlay] = materialManager.getMaterialIDFromMaterialName(
                    EditorSetting.VOXEL_PREVIEW_OVERLAY_MATERIALS[overlay]);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance window = context.getWindow();

        for (int i = 0; i < voxelPreviewSystem.getMeshes().size(); i++)
            push(itemModelManager.acquireModel(voxelPreviewSystem.getMeshes().get(i).getMeshData(), previewMaterialID),
                    restMatrix, window);

        for (int i = 0; i < voxelPreviewSystem.getItems().size(); i++) {

            itemRotationBufferSystem.composeTransform(
                    voxelPreviewSystem.getItemCorner(i, EngineSetting.AXIS_X),
                    voxelPreviewSystem.getItemCorner(i, EngineSetting.AXIS_Y),
                    voxelPreviewSystem.getItemCorner(i, EngineSetting.AXIS_Z),
                    voxelPreviewSystem.getItemOrientation(i),
                    itemMatrix);
            push(itemModelManager.acquireModel(voxelPreviewSystem.getItems().get(i).getMeshHandle(), previewMaterialID),
                    itemMatrix, window);
        }

        for (int overlay = 0; overlay < overlayMaterialIDs.length; overlay++) {

            ObjectArrayList<MeshInstance> overlayMeshes = voxelPreviewSystem.getOverlayMeshes(overlay);

            for (int i = 0; i < overlayMeshes.size(); i++)
                renderManager.pushRenderCall(
                        itemModelManager.acquireModel(overlayMeshes.get(i).getMeshData(), overlayMaterialIDs[overlay]),
                        sceneFbo, EditorSetting.VOXEL_PREVIEW_OVERLAY_DEPTH, window);
        }

        pushPlacement(voxelPreviewSystem.getPlacement(), window);
        fboRenderSystem.pushFbo(sceneFbo, RenderSetting.LAYER_WORLD, window);
    }

    // The placement preview drawn as the game draws its own, a frame or a ghost, over what is laid
    private void pushPlacement(VoxelPreviewPlacementStruct placement, WindowInstance window) {

        if (placement.getKind() == PlacementPreviewKind.NONE)
            return;

        if (placement.getKind() != PlacementPreviewKind.ITEM) {
            placementPreviewRenderSystem.pushFrame(
                    placement.getCornerX(), placement.getCornerY(), placement.getCornerZ(), placement.getSize(),
                    placement.getKind(), placement.isValid(), sceneFbo, EditorSetting.VOXEL_PREVIEW_OVERLAY_DEPTH,
                    window);
            return;
        }

        itemRotationBufferSystem.composeTransform(
                placement.getCornerX(), placement.getCornerY(), placement.getCornerZ(), placement.getOrientation(),
                ghostMatrix);
        placementPreviewRenderSystem.pushGhost(
                placement.getItem(), ghostMatrix, placement.isValid(), sceneFbo,
                EditorSetting.VOXEL_PREVIEW_OVERLAY_DEPTH, window);
    }

    private void push(ModelInstance model, Matrix4 placement, WindowInstance window) {

        model.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, placement);
        model.getMaterial().setUniform(EditorSetting.ITEM_VIEWER_UNIFORM_CUTAWAY_HEIGHT, cutawayNone);
        renderManager.pushRenderCall(model, sceneFbo, EditorSetting.VOXEL_PREVIEW_DEPTH, window);
    }
}
