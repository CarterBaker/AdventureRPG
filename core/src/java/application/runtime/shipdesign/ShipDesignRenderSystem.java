package application.runtime.shipdesign;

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
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.shipwright.ShipwrightViewUtility;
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
    private FBOInstance fbo;

    // Models
    private ModelInstance tableModel;
    private ModelInstance canvasModel;

    // Scratch
    private Vector4 viewRect;
    private Vector4 contentRect;
    private Vector4 inkRect;
    private Vector4 cursorRect;
    private Vector2 cells;

    // Base \\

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

    // Resources made the first time an easel opens in this window
    private void ensureResources() {

        if (fbo != null)
            return;

        MeshHandle quad = meshManager.getMeshHandleFromMeshName(ShipwrightSetting.SHIPWRIGHT_MESH_QUAD);

        this.fbo = fboManager.cloneFbo(ShipwrightSetting.SHIPWRIGHT_FBO, context.getWindow());
        this.tableModel = createModel(quad, ShipwrightSetting.SHIPWRIGHT_MODE_TABLE);
        this.canvasModel = createModel(quad, ShipwrightSetting.SHIPWRIGHT_MODE_CANVAS);
    }

    private ModelInstance createModel(MeshHandle quad, float mode) {

        ModelInstance model = modelManager.createModel(
                quad, materialManager.cloneMaterial(ShipwrightSetting.SHIPWRIGHT_MATERIAL_PAPER));

        model.getMaterial().setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_MODE, mode);

        return model;
    }

    // Render \\

    @Override
    protected void render() {

        if (!shipDesignSystem.isOpen())
            return;

        WindowInstance window = context.getWindow();

        if (window.getWidth() <= 0 || window.getHeight() <= 0)
            return;

        ensureResources();
        renderManager.ensureFboRendered(fbo, window);

        pushTable(window);
        pushCanvas(shipDesignSystem.getSession(), window);

        fboRenderSystem.pushFbo(fbo, ShipwrightSetting.SHIPWRIGHT_LAYER, window);
    }

    private void pushTable(WindowInstance window) {

        viewRect.set(-1f, -1f, 1f, 1f);
        tableModel.getMaterial().setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        renderManager.pushRenderCall(tableModel, fbo, ShipwrightSetting.SHIPWRIGHT_DEPTH_TABLE, window);
    }

    // The canvas's paper across its area, the design laid over the fitted square and the brush's reach tinted
    private void pushCanvas(ShipDesignSessionInstance session, WindowInstance window) {

        int texture = imageManager.useTexture(session.getLayered().getComposite());

        if (texture == EngineSetting.GL_HANDLE_NONE)
            return;

        ElementInstance area =
                shipDesignSystem.getEaselMenu().getEntryPoint(ShipwrightSetting.SHIP_DESIGN_ENTRY_CANVAS);
        float areaWidth = Math.max(1f, area.getComputedW());
        float areaHeight = Math.max(1f, area.getComputedH());
        float size = shipDesignSystem.getCanvasSize();
        float left = shipDesignSystem.getCanvasLeft() - area.getComputedLeft();
        float bottom = shipDesignSystem.getCanvasBottom() - area.getComputedTop();
        int reach = session.getBrushSize();
        int row = ShipwrightSetting.SHIP_DESIGN_SIZE - 1 - session.getCursorY();
        MaterialInstance material = canvasModel.getMaterial();

        ShipwrightViewUtility.toViewRect(
                area.getComputedLeft(), area.getComputedTop(), areaWidth, areaHeight, window, viewRect);
        contentRect.set(left / areaWidth, bottom / areaHeight, (left + size) / areaWidth, (bottom + size) / areaHeight);
        cursorRect.set(session.getCursorX() - reach, row - reach,
                session.getCursorX() + reach + 1f, row + reach + 1f);

        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_TEXTURE, texture);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CONTENT_RECT, contentRect);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_RECT, inkRect);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CELLS, cells);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CURSOR, cursorRect);
        renderManager.pushRenderCall(canvasModel, fbo, ShipwrightSetting.SHIPWRIGHT_DEPTH_PAPER, window);
    }
}
