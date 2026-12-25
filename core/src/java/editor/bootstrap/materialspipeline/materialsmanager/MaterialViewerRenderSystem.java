package editor.bootstrap.materialspipeline.materialsmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.ShapeMeshBranch;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import editor.runtime.EditorSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;

public class MaterialViewerRenderSystem extends SystemPackage {

    /*
     * Draws the material laid onto the shape chosen by the Shape option into
     * this window's scene target, with the viewer's material, which reads
     * each map from the image the brush lays it from, as MaterialsManager
     * hands it on as an editor texture, and lights it by the Light tool's
     * light, as an editor viewport has no lighting pass. Every shape is built
     * once by the geometry pipeline's shape branch, when the window opens, and the model only takes another's mesh
     * when the shape changes; a map's texture is handed on afresh only when
     * it changes, and the parameters every frame through the same vectors, so
     * nothing is made per frame. Nothing is drawn until every map's texture
     * is up.
     */

    // Internal
    private ShapeMeshBranch shapeMeshBranch;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private ToolManager toolManager;
    private MaterialsManager materialsManager;
    private MaterialViewerLightSystem materialViewerLightSystem;

    // Render Target
    private FBOInstance fboInstance;

    // Shapes
    private MeshInstance[] shapeMeshes;
    private ModelInstance modelInstance;
    private int shownShape;

    // Uniforms
    private int[] mapTextures;
    private Integer[] mapTextureValues;
    private Vector3 baseColor;
    private Vector4 surface;

    // Internal \\

    @Override
    protected void create() {

        // Shapes
        this.shapeMeshes = new MeshInstance[ToolSetting.TOOL_SHAPE_NAMES.length];

        // Uniforms
        this.mapTextures = new int[MaterialsSetting.MATERIAL_VIEWER_SHOWN_MAPS.length];
        this.mapTextureValues = new Integer[MaterialsSetting.MATERIAL_VIEWER_SHOWN_MAPS.length];
        this.baseColor = new Vector3();
        this.surface = new Vector4();
    }

    @Override
    protected void get() {

        this.shapeMeshBranch = get(ShapeMeshBranch.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.toolManager = get(ToolManager.class);
        this.materialsManager = get(MaterialsManager.class);
        this.materialViewerLightSystem = get(MaterialViewerLightSystem.class);
    }

    @Override
    protected void awake() {

        this.fboInstance = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_VIEWER, context.getWindow());

        for (int shape = 0; shape < shapeMeshes.length; shape++)
            shapeMeshes[shape] = shapeMeshBranch.createShapeMesh(shape, ItemSetting.PAINTED_ITEM_VAO);

        this.shownShape = GeometrySetting.SHAPE_MESH_SPHERE;
        this.modelInstance = modelManager.createModel(
                shapeMeshes[shownShape],
                materialManager.getMaterialIDFromMaterialName(MaterialsSetting.MATERIAL_VIEWER_MATERIAL_VIEWER));
    }

    @Override
    protected void dispose() {
        for (int shape = 0; shape < shapeMeshes.length; shape++)
            if (shapeMeshes[shape] != null)
                modelManager.removeMesh(shapeMeshes[shape]);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() <= 0 || windowInstance.getHeight() <= 0)
            return;

        showShape();

        if (!resolveMaps())
            return;

        pushUniforms(modelInstance.getMaterial());

        renderManager.pushRenderCall(
                modelInstance, fboInstance, MaterialsSetting.MATERIAL_VIEWER_DEPTH_SHAPE, windowInstance);
        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_WORLD, windowInstance);
    }

    private void showShape() {

        int shape = Math.clamp(
                (int) toolManager.getOption(ToolCanvas.MATERIAL_VIEWER, ToolOption.SHAPE),
                0,
                shapeMeshes.length - 1);

        if (shape == shownShape)
            return;

        this.shownShape = shape;
        modelInstance.updateMeshData(shapeMeshes[shape].getMeshData());
    }

    private boolean resolveMaps() {

        boolean ready = true;

        for (int i = 0; i < mapTextures.length; i++) {

            int texture = materialsManager.usePreviewTexture(MaterialsSetting.MATERIAL_VIEWER_SHOWN_MAPS[i]);

            if (texture != mapTextures[i] || mapTextureValues[i] == null) {
                mapTextures[i] = texture;
                mapTextureValues[i] = texture;
            }

            ready &= texture != 0;
        }

        return ready;
    }

    private void pushUniforms(MaterialInstance materialInstance) {

        baseColor.set(
                materialsManager.getParameter(MaterialsSetting.MATERIALS_PARAMETER_RED),
                materialsManager.getParameter(MaterialsSetting.MATERIALS_PARAMETER_GREEN),
                materialsManager.getParameter(MaterialsSetting.MATERIALS_PARAMETER_BLUE));
        surface.set(
                materialsManager.getParameter(MaterialsSetting.MATERIALS_PARAMETER_TILING),
                materialsManager.getParameter(MaterialsSetting.MATERIALS_PARAMETER_NORMAL_STRENGTH),
                materialsManager.getParameter(MaterialsSetting.MATERIALS_PARAMETER_ROUGHNESS),
                materialsManager.getParameter(MaterialsSetting.MATERIALS_PARAMETER_METALLIC));

        for (int i = 0; i < mapTextureValues.length; i++)
            materialInstance.setUniform(MaterialsSetting.MATERIAL_VIEWER_UNIFORM_MAPS[i], mapTextureValues[i]);

        materialInstance.setUniform(MaterialsSetting.MATERIAL_VIEWER_UNIFORM_BASE_COLOR, baseColor);
        materialInstance.setUniform(MaterialsSetting.MATERIAL_VIEWER_UNIFORM_SURFACE, surface);
        materialInstance.setUniform(
                MaterialsSetting.MATERIAL_VIEWER_UNIFORM_LIGHT_DIRECTION,
                materialViewerLightSystem.getLightDirection());
    }
}
