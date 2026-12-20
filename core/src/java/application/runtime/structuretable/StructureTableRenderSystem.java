package application.runtime.structuretable;

import java.nio.ByteBuffer;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.shipwright.ShipwrightViewUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;
import engine.util.memory.BufferUtility;

public class StructureTableRenderSystem extends SystemPackage {

    /*
     * Draws the structure drafting table in this window under its menus, on
     * the ship table's paper material: the wooden table across the whole
     * window and the sheet's view in its area as the square
     * ConstructDraftManager draws, with the cursor over the cell it stands
     * on. The sheet is drawn and uploaded whenever the session changes. The
     * texture and the upload buffer are made the first time a table opens in
     * this window, so a window that never uses one holds nothing for it.
     */

    // Internal
    private StructureTableSystem structureTableSystem;
    private ConstructDraftManager constructDraftManager;
    private TextureManager textureManager;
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
    private ModelInstance sheetModel;

    // Textures
    private int sheetTexture;
    private ByteBuffer uploadBuffer;

    // Revisions — what was last drawn and uploaded
    private ConstructDraftSessionInstance drawnSession;
    private int drawnRevision;

    // Scratch
    private Vector4 viewRect;
    private Vector4 inkRect;
    private Vector4 contentRect;
    private Vector4 cursorRect;
    private Vector2 cells;
    private Vector2 mirror;

    // Base \\

    @Override
    protected void create() {

        // Textures
        this.sheetTexture = EngineSetting.GL_HANDLE_NONE;

        // Scratch
        this.viewRect = new Vector4();
        this.inkRect = new Vector4();
        this.contentRect = new Vector4();
        this.cursorRect = new Vector4();
        this.cells = new Vector2();
        this.mirror = new Vector2();
    }

    @Override
    protected void get() {
        this.structureTableSystem = get(StructureTableSystem.class);
        this.constructDraftManager = get(ConstructDraftManager.class);
        this.textureManager = get(TextureManager.class);
        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
    }

    @Override
    protected void dispose() {
        if (sheetTexture != EngineSetting.GL_HANDLE_NONE)
            textureManager.deleteTexture2D(sheetTexture);
    }

    // Resources made the first time a table opens in this window
    private void ensureResources() {

        if (sheetTexture != EngineSetting.GL_HANDLE_NONE)
            return;

        int texels = WorldSetting.CONSTRUCT_DRAFT_SHEET_TEXELS;
        MeshHandle quad = meshManager.getMeshHandleFromMeshName(ShipwrightSetting.SHIPWRIGHT_MESH_QUAD);

        this.fbo = fboManager.cloneFbo(ShipwrightSetting.SHIPWRIGHT_FBO, context.getWindow());
        this.sheetTexture = textureManager.createTexture2D(
                texels, texels, EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_NEAREST);
        this.uploadBuffer = BufferUtility.newByteBuffer(texels * texels * EngineSetting.COLOR_CHANNEL_COUNT);
        this.tableModel = createModel(quad, ShipwrightSetting.SHIPWRIGHT_MODE_TABLE);
        this.sheetModel = createModel(quad, ShipwrightSetting.SHIPWRIGHT_MODE_SHEET);
    }

    private ModelInstance createModel(MeshHandle quad, float mode) {

        ModelInstance model = modelManager.createModel(
                quad, materialManager.cloneMaterial(ShipwrightSetting.SHIPWRIGHT_MATERIAL_PAPER));
        MaterialInstance material = model.getMaterial();

        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_MODE, mode);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_TEXTURE, sheetTexture);

        return model;
    }

    // Render \\

    @Override
    protected void render() {

        if (!structureTableSystem.isOpen())
            return;

        WindowInstance window = context.getWindow();

        if (window.getWidth() <= 0 || window.getHeight() <= 0)
            return;

        ensureResources();

        ConstructDraftSessionInstance session = structureTableSystem.getSession();

        uploadSheet(session);
        renderManager.ensureFboRendered(fbo, window);

        pushTable(window);
        pushSheet(session, window);

        fboRenderSystem.pushFbo(fbo, ShipwrightSetting.SHIPWRIGHT_LAYER, window);
    }

    // Upload \\

    private void uploadSheet(ConstructDraftSessionInstance session) {

        if (session == drawnSession && session.getRevision() == drawnRevision)
            return;

        this.drawnSession = session;
        this.drawnRevision = session.getRevision();

        constructDraftManager.drawSheet(session);

        int width = session.getSheetWidth();
        int height = session.getSheetHeight();

        if (width <= 0 || height <= 0)
            return;

        uploadBuffer.clear();
        uploadBuffer.put(session.getSheetPixels(), 0, width * height * EngineSetting.COLOR_CHANNEL_COUNT);
        textureManager.updateTexture2D(sheetTexture, 0, 0, width, height, uploadBuffer);
    }

    // Draw \\

    private void pushTable(WindowInstance window) {

        viewRect.set(-1f, -1f, 1f, 1f);
        tableModel.getMaterial().setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        renderManager.pushRenderCall(tableModel, fbo, ShipwrightSetting.SHIPWRIGHT_DEPTH_TABLE, window);
    }

    // The sheet's view across its area, fitted to the square StructureTableSystem works the cursor in, the cursor
    // over its cell
    private void pushSheet(ConstructDraftSessionInstance session, WindowInstance window) {

        ElementInstance area = structureTableSystem.getTableMenu()
                .getEntryPoint(WorldSetting.STRUCTURE_TABLE_ENTRY_SHEET);
        float areaWidth = Math.max(1f, area.getComputedW());
        float areaHeight = Math.max(1f, area.getComputedH());
        float size = structureTableSystem.getSheetSize();
        float left = structureTableSystem.getSheetLeft() - area.getComputedLeft();
        float bottom = structureTableSystem.getSheetBottom() - area.getComputedTop();
        float texels = WorldSetting.CONSTRUCT_DRAFT_SHEET_TEXELS;
        MaterialInstance material = sheetModel.getMaterial();

        ShipwrightViewUtility.toViewRect(
                area.getComputedLeft(), area.getComputedTop(), areaWidth, areaHeight, window, viewRect);
        contentRect.set(left / areaWidth, bottom / areaHeight, (left + size) / areaWidth, (bottom + size) / areaHeight);
        inkRect.set(0f, 0f, session.getSheetWidth() / texels, session.getSheetHeight() / texels);
        cells.set(session.getViewSpan(), session.getViewSpan());

        int cursorU = session.getCursorU() - session.getViewLeft();
        int cursorV = session.getCursorV() - session.getViewBottom();

        cursorRect.set(cursorU, cursorV, cursorU + 1f, cursorV + 1f);
        mirror.set(0f, 0f);

        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CONTENT_RECT, contentRect);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_RECT, inkRect);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CELLS, cells);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CURSOR, cursorRect);
        material.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_MIRROR, mirror);
        renderManager.pushRenderCall(sheetModel, fbo, ShipwrightSetting.SHIPWRIGHT_DEPTH_PAPER, window);
    }
}
