package application.bootstrap.shipwrightpipeline.shipdesignmanager;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
import application.bootstrap.shipwrightpipeline.util.ShipwrightViewUtility;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;

public class ShipDesignRenderSystem extends SystemPackage {

    /*
     * Draws the painter's easel in this window under its menu, with the
     * drafting table's own paper material: the wooden table across the whole
     * window and the design on its canvas in the canvas area, fitted to the
     * square ShipDesignSystem works the cursor in, each texel crisp and the
     * brush's reach about the cursor tinted. The design is the composite of
     * its layers ImageManager keeps uploaded as they are painted. The render
     * target and models are made the first time an easel opens in this
     * window, so a window that never uses one holds nothing for it.
     */

    // Internal
    private ShipDesignSystem shipDesignSystem;
    private ImageManager imageManager;
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;

    // Render Target
    private FBOInstance fBOInstance;

    // Models
    private ModelInstance tableModelInstance;
    private ModelInstance canvasModelInstance;

    // Scratch
    private Vector4 viewRect;
    private Vector4 contentRect;
    private Vector4 inkRect;
    private Vector4 cursorRect;
    private Vector2 cells;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.viewRect = new Vector4();
        this.contentRect = new Vector4();
        this.inkRect = new Vector4(0f, 1f, 1f, 0f);
        this.cursorRect = new Vector4();
        this.cells = new Vector2(ShipwrightSetting.SHIP_DESIGN_SIZE, ShipwrightSetting.SHIP_DESIGN_SIZE);
    }

    @Override
    protected void get() {

        this.shipDesignSystem = get(ShipDesignSystem.class);
        this.imageManager = get(ImageManager.class);
        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
    }

    private void ensureResources() {

        if (fBOInstance != null)
            return;

        MeshHandle quadMeshHandle = meshManager.getMeshHandleFromMeshName(ShipwrightSetting.SHIPWRIGHT_MESH_QUAD);

        this.fBOInstance = fboManager.cloneFbo(ShipwrightSetting.SHIPWRIGHT_FBO, context.getWindow());
        this.tableModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_TABLE);
        this.canvasModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_CANVAS);
    }

    private ModelInstance createModel(MeshHandle quadMeshHandle, float mode) {

        ModelInstance modelInstance = modelManager.createModel(
                quadMeshHandle, materialManager.cloneMaterial(ShipwrightSetting.SHIPWRIGHT_MATERIAL_PAPER));

        modelInstance.getMaterial().setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_MODE, mode);

        return modelInstance;
    }

    // Render \\

    @Override
    protected void render() {

        if (!shipDesignSystem.isOpen())
            return;

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() <= 0 || windowInstance.getHeight() <= 0)
            return;

        ensureResources();
        renderManager.ensureFboRendered(fBOInstance, windowInstance);

        pushTable(windowInstance);
        pushCanvas(shipDesignSystem.getSession(), windowInstance);

        fboRenderSystem.pushFbo(fBOInstance, ShipwrightSetting.SHIPWRIGHT_LAYER, windowInstance);
    }

    private void pushTable(WindowInstance windowInstance) {

        viewRect.set(-1f, -1f, 1f, 1f);
        tableModelInstance.getMaterial().setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        renderManager.pushRenderCall(
                tableModelInstance, fBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_TABLE, windowInstance);
    }

    private void pushCanvas(ShipDesignSessionInstance shipDesignSessionInstance, WindowInstance windowInstance) {

        int texture = imageManager.useTexture(shipDesignSessionInstance.getLayered().getComposite());

        if (texture == EngineSetting.GL_HANDLE_NONE)
            return;

        ElementInstance areaElementInstance =
                shipDesignSystem.getEaselMenu().getEntryPoint(ShipwrightSetting.SHIP_DESIGN_ENTRY_CANVAS);
        float areaWidth = Math.max(1f, areaElementInstance.getComputedW());
        float areaHeight = Math.max(1f, areaElementInstance.getComputedH());
        float size = shipDesignSystem.getCanvasSize();
        float left = shipDesignSystem.getCanvasLeft() - areaElementInstance.getComputedLeft();
        float bottom = shipDesignSystem.getCanvasBottom() - areaElementInstance.getComputedTop();
        int reach = shipDesignSessionInstance.getBrushSize();
        int row = ShipwrightSetting.SHIP_DESIGN_SIZE - 1 - shipDesignSessionInstance.getCursorY();
        MaterialInstance materialInstance = canvasModelInstance.getMaterial();

        ShipwrightViewUtility.toViewRect(
                areaElementInstance.getComputedLeft(), areaElementInstance.getComputedTop(), areaWidth, areaHeight,
                windowInstance, viewRect);
        contentRect.set(left / areaWidth, bottom / areaHeight, (left + size) / areaWidth, (bottom + size) / areaHeight);
        cursorRect.set(shipDesignSessionInstance.getCursorX() - reach, row - reach,
                shipDesignSessionInstance.getCursorX() + reach + 1f, row + reach + 1f);

        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_TEXTURE, texture);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CONTENT_RECT, contentRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_RECT, inkRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CELLS, cells);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CURSOR, cursorRect);
        renderManager.pushRenderCall(
                canvasModelInstance, fBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_PAPER, windowInstance);
    }
}
