package editor.bootstrap.treeviewerpipeline.treeviewermanager;

import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.treeviewerpipeline.TreeViewerSetting;
import editor.bootstrap.treeviewerpipeline.treeviewer.TreePreviewLayerStruct;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TreeViewerRenderSystem extends SystemPackage {

    /*
     * Draws the layer the Layers tab shows into this window's scene target,
     * standing on the origin: its bark and leaf meshes with the viewer's bark
     * and leaf materials, which shade the wood and leaves exactly as the
     * game's G-buffer receives them and light them here, as an editor
     * viewport has no lighting pass, or, for a layer the world draws as its
     * impostor, the impostor's quad facing the camera with the viewer's
     * impostor material, from the very arrays the world's instances read.
     * Every draw takes a model of its own from ItemModelManager; the meshes
     * are the viewer manager's and shared by every viewer.
     */

    // Internal
    private TreeViewerManager treeViewerManager;
    private TreeManager treeManager;
    private TreeViewerLayerSystem treeViewerLayerSystem;
    private ItemModelManager itemModelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;

    // Render Target
    private FBOInstance fboInstance;

    // Materials
    private int barkMaterialID;
    private int leafMaterialID;
    private int impostorMaterialID;

    // Placement
    private Matrix4 layerMatrix;

    // Internal \\

    @Override
    protected void create() {
        this.layerMatrix = new Matrix4();
    }

    @Override
    protected void get() {

        this.treeViewerManager = get(TreeViewerManager.class);
        this.treeManager = get(TreeManager.class);
        this.treeViewerLayerSystem = get(TreeViewerLayerSystem.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
    }

    @Override
    protected void awake() {

        this.fboInstance = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_VIEWER, context.getWindow());

        // Materials
        this.barkMaterialID = materialManager.getMaterialIDFromMaterialName(TreeViewerSetting.MATERIAL_BARK);
        this.leafMaterialID = materialManager.getMaterialIDFromMaterialName(TreeViewerSetting.MATERIAL_LEAF);
        this.impostorMaterialID = materialManager.getMaterialIDFromMaterialName(TreeViewerSetting.MATERIAL_IMPOSTOR);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        int shown = treeViewerLayerSystem.getShownLayer();

        if (shown != EngineSetting.INDEX_NOT_FOUND && treeViewerManager.isPreviewImpostorLayer(shown))
            pushImpostor(treeViewerManager.getPreviewImpostorInstance(shown), windowInstance);
        else if (shown != EngineSetting.INDEX_NOT_FOUND) {

            TreePreviewLayerStruct treePreviewLayerStruct = treeViewerManager.getPreviewLayer(shown);

            pushMeshes(treePreviewLayerStruct.getBarkMeshes(), barkMaterialID, windowInstance);
            pushMeshes(treePreviewLayerStruct.getLeafMeshes(), leafMaterialID, windowInstance);
        }

        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_WORLD, windowInstance);
    }

    private void pushImpostor(float[] instance, WindowInstance windowInstance) {

        ModelInstance modelInstance = itemModelManager.acquireModel(treeManager.getImpostorQuad(), impostorMaterialID);

        modelInstance.getMaterial().setUniform(
                WorldSetting.UNIFORM_TREE_IMPOSTOR_ALBEDO, treeManager.getImpostorAlbedoArray());
        modelInstance.getMaterial().setUniform(
                WorldSetting.UNIFORM_TREE_IMPOSTOR_NORMAL, treeManager.getImpostorNormalArray());
        modelInstance.getMaterial().setUniform(
                TreeViewerSetting.UNIFORM_IMPOSTOR_CENTER_Y, instance[WorldSetting.TREE_IMPOSTOR_CENTER_Y_FLOAT]);
        modelInstance.getMaterial().setUniform(
                TreeViewerSetting.UNIFORM_IMPOSTOR_RADIUS, instance[WorldSetting.TREE_IMPOSTOR_RADIUS_FLOAT]);
        modelInstance.getMaterial().setUniform(
                TreeViewerSetting.UNIFORM_IMPOSTOR_LAYER, instance[WorldSetting.TREE_IMPOSTOR_LAYER_FLOAT]);
        renderManager.pushRenderCall(modelInstance, fboInstance, TreeViewerSetting.DEPTH_TREE, windowInstance);
    }

    private void pushMeshes(ObjectArrayList<MeshInstance> meshes, int materialID, WindowInstance windowInstance) {

        for (int i = 0; i < meshes.size(); i++) {

            ModelInstance modelInstance = itemModelManager.acquireModel(meshes.get(i).getMeshData(), materialID);

            modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, layerMatrix);
            renderManager.pushRenderCall(modelInstance, fboInstance, TreeViewerSetting.DEPTH_TREE, windowInstance);
        }
    }
}
