package editor.bootstrap.shipviewerpipeline.shipviewermanager;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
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
import editor.bootstrap.shipviewerpipeline.ShipViewerSetting;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipViewerRenderSystem extends SystemPackage {

    /*
     * Draws the shown ship into this window's scene target at rest in its own
     * model space: every mesh ShipViewerSystem lays out with the viewer's
     * material, which shades the faces exactly as the game's G-buffer
     * receives them and lights them here, as an editor viewport has no
     * lighting pass, and cuts away everything above the deck shown. Every
     * cargo slot is drawn as the first item its furnishing offers, turned and
     * placed in the slot with the same material, which places and textures an
     * item's mesh as it does the ship's, never cut in the item's own space,
     * and passed over where the cutaway takes its slot. Nothing is meshed for the viewer, and every draw
     * takes a model of its own from ItemModelManager.
     */

    // Internal
    private ShipViewerSystem shipViewerSystem;
    private ItemModelManager itemModelManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private FurnishingManager furnishingManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;

    // Render Target
    private FBOInstance fboInstance;

    // Materials
    private int buildMaterialID;

    // Placement
    private Matrix4 restMatrix;
    private Matrix4 itemMatrix;

    // Cutaway
    private float cutawayHeight;
    private Float shownCutaway;
    private Float itemCutaway;

    // Internal \\

    @Override
    protected void create() {

        this.restMatrix = new Matrix4();
        this.itemMatrix = new Matrix4();
        this.cutawayHeight = EditorSetting.ITEM_VIEWER_CUTAWAY_NONE;
        this.shownCutaway = cutawayHeight;
        this.itemCutaway = EditorSetting.ITEM_VIEWER_CUTAWAY_NONE;
    }

    @Override
    protected void get() {

        this.shipViewerSystem = get(ShipViewerSystem.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
    }

    @Override
    protected void awake() {

        this.fboInstance = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_VIEWER, context.getWindow());

        // Materials
        this.buildMaterialID = materialManager.getMaterialIDFromMaterialName(EditorSetting.ITEM_VIEWER_MATERIAL);
        itemModelManager.registerPaintedTwin(
                buildMaterialID,
                materialManager.getMaterialIDFromMaterialName(EditorSetting.ITEM_VIEWER_PAINTED_MATERIAL));
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (shipViewerSystem.isShown()) {
            resolveCutaway();
            pushMeshes(shipViewerSystem.getMeshes(), windowInstance);
            pushCargo(shipViewerSystem.getCargo(), windowInstance);
        }

        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_WORLD, windowInstance);
    }

    private void resolveCutaway() {

        float height = shipViewerSystem.getCutawayHeight();

        if (height == cutawayHeight)
            return;

        this.cutawayHeight = height;
        this.shownCutaway = height;
    }

    private void pushMeshes(ObjectArrayList<MeshInstance> meshes, WindowInstance windowInstance) {
        for (int i = 0; i < meshes.size(); i++) {

            ModelInstance modelInstance = itemModelManager.acquireModel(meshes.get(i).getMeshData(), buildMaterialID);

            modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, restMatrix);
            modelInstance.getMaterial().setUniform(EditorSetting.ITEM_VIEWER_UNIFORM_CUTAWAY_HEIGHT, shownCutaway);
            renderManager.pushRenderCall(modelInstance, fboInstance, ShipViewerSetting.DEPTH_SHIP, windowInstance);
        }
    }

    private void pushCargo(ObjectArrayList<FurnishingSlotStruct> cargo, WindowInstance windowInstance) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        for (int i = 0; i < cargo.size(); i++) {

            FurnishingSlotStruct furnishingSlotStruct = cargo.get(i);

            if (furnishingSlotStruct.getCornerY() / resolution >= cutawayHeight)
                continue;

            ItemDefinitionHandle itemDefinitionHandle =
                    furnishingManager.getFurnishingHandleFromFurnishingID(furnishingSlotStruct.getFurnishingID())
                    .getItems()[0];

            itemRotationBufferSystem.composeTransform(
                    furnishingSlotStruct.getCornerX() / resolution,
                    furnishingSlotStruct.getCornerY() / resolution,
                    furnishingSlotStruct.getCornerZ() / resolution,
                    furnishingSlotStruct.getOrientation(),
                    itemMatrix);

            for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++) {

                ModelInstance modelInstance = itemModelManager.acquireModel(
                        itemDefinitionHandle, ItemSetting.ITEM_LOOK_DEFAULT, mesh, buildMaterialID);

                modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, itemMatrix);
                modelInstance.getMaterial().setUniform(EditorSetting.ITEM_VIEWER_UNIFORM_CUTAWAY_HEIGHT, itemCutaway);
                renderManager.pushRenderCall(modelInstance, fboInstance, ShipViewerSetting.DEPTH_SHIP, windowInstance);
            }
        }
    }
}
