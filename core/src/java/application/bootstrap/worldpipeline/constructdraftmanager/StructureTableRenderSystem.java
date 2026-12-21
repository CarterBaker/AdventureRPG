package application.bootstrap.worldpipeline.constructdraftmanager;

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
import application.bootstrap.shipwrightpipeline.util.ShipwrightViewUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.kernel.windowpipeline.window.WindowInstance;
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
    private FBOInstance fBOInstance;

    // Models
    private ModelInstance tableModelInstance;
    private ModelInstance sheetModelInstance;

    // Textures
    private int sheetTexture;
    private ByteBuffer uploadBuffer;

    // Revisions
    private ConstructDraftSessionInstance drawnConstructDraftSessionInstance;
    private int drawnRevision;

    // Scratch
    private Vector4 viewRect;
    private Vector4 inkRect;
    private Vector4 contentRect;
    private Vector4 cursorRect;
    private Vector2 cells;
    private Vector2 mirror;

    // Internal \\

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

    private void ensureResources() {

        if (sheetTexture != EngineSetting.GL_HANDLE_NONE)
            return;

        int texels = WorldSetting.CONSTRUCT_DRAFT_SHEET_TEXELS;
        MeshHandle quadMeshHandle = meshManager.getMeshHandleFromMeshName(ShipwrightSetting.SHIPWRIGHT_MESH_QUAD);

        this.fBOInstance = fboManager.cloneFbo(ShipwrightSetting.SHIPWRIGHT_FBO, context.getWindow());
        this.sheetTexture = textureManager.createTexture2D(
                texels, texels, EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_NEAREST);
        this.uploadBuffer = BufferUtility.newByteBuffer(texels * texels * EngineSetting.COLOR_CHANNEL_COUNT);
        this.tableModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_TABLE);
        this.sheetModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_SHEET);
    }

    private ModelInstance createModel(MeshHandle quadMeshHandle, float mode) {

        ModelInstance modelInstance = modelManager.createModel(
                quadMeshHandle, materialManager.cloneMaterial(ShipwrightSetting.SHIPWRIGHT_MATERIAL_PAPER));
        MaterialInstance materialInstance = modelInstance.getMaterial();

        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_MODE, mode);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_TEXTURE, sheetTexture);

        return modelInstance;
    }

    // Render \\

    @Override
    protected void render() {

        if (!structureTableSystem.isOpen())
            return;

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() <= 0 || windowInstance.getHeight() <= 0)
            return;

        ensureResources();

        ConstructDraftSessionInstance constructDraftSessionInstance = structureTableSystem.getSession();

        uploadSheet(constructDraftSessionInstance);
        renderManager.ensureFboRendered(fBOInstance, windowInstance);

        pushTable(windowInstance);
        pushSheet(constructDraftSessionInstance, windowInstance);

        fboRenderSystem.pushFbo(fBOInstance, ShipwrightSetting.SHIPWRIGHT_LAYER, windowInstance);
    }

    // Upload \\

    private void uploadSheet(ConstructDraftSessionInstance constructDraftSessionInstance) {

        if (constructDraftSessionInstance == drawnConstructDraftSessionInstance
                && constructDraftSessionInstance.getRevision() == drawnRevision)
            return;

        this.drawnConstructDraftSessionInstance = constructDraftSessionInstance;
        this.drawnRevision = constructDraftSessionInstance.getRevision();

        constructDraftManager.drawSheet(constructDraftSessionInstance);

        int width = constructDraftSessionInstance.getSheetWidth();
        int height = constructDraftSessionInstance.getSheetHeight();

        if (width <= 0 || height <= 0)
            return;

        uploadBuffer.clear();
        uploadBuffer.put(
                constructDraftSessionInstance.getSheetPixels(), 0, width * height * EngineSetting.COLOR_CHANNEL_COUNT);
        textureManager.updateTexture2D(sheetTexture, 0, 0, width, height, uploadBuffer);
    }

    // Draw \\

    private void pushTable(WindowInstance windowInstance) {

        viewRect.set(-1f, -1f, 1f, 1f);
        tableModelInstance.getMaterial().setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        renderManager.pushRenderCall(
                tableModelInstance, fBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_TABLE, windowInstance);
    }

    private void pushSheet(ConstructDraftSessionInstance constructDraftSessionInstance, WindowInstance windowInstance) {

        ElementInstance areaElementInstance = structureTableSystem.getTableMenu()
                .getEntryPoint(WorldSetting.STRUCTURE_TABLE_ENTRY_SHEET);
        float areaWidth = Math.max(1f, areaElementInstance.getComputedW());
        float areaHeight = Math.max(1f, areaElementInstance.getComputedH());
        float size = structureTableSystem.getSheetSize();
        float left = structureTableSystem.getSheetLeft() - areaElementInstance.getComputedLeft();
        float bottom = structureTableSystem.getSheetBottom() - areaElementInstance.getComputedTop();
        float texels = WorldSetting.CONSTRUCT_DRAFT_SHEET_TEXELS;
        MaterialInstance materialInstance = sheetModelInstance.getMaterial();

        ShipwrightViewUtility.toViewRect(
                areaElementInstance.getComputedLeft(), areaElementInstance.getComputedTop(), areaWidth, areaHeight,
                windowInstance, viewRect);
        contentRect.set(left / areaWidth, bottom / areaHeight, (left + size) / areaWidth, (bottom + size) / areaHeight);
        inkRect.set(
                0f, 0f, constructDraftSessionInstance.getSheetWidth() / texels,
                constructDraftSessionInstance.getSheetHeight() / texels);
        cells.set(constructDraftSessionInstance.getViewSpan(), constructDraftSessionInstance.getViewSpan());

        int cursorU = constructDraftSessionInstance.getCursorU() - constructDraftSessionInstance.getViewLeft();
        int cursorV = constructDraftSessionInstance.getCursorV() - constructDraftSessionInstance.getViewBottom();

        cursorRect.set(cursorU, cursorV, cursorU + 1f, cursorV + 1f);
        mirror.set(0f, 0f);

        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CONTENT_RECT, contentRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_RECT, inkRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CELLS, cells);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CURSOR, cursorRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_MIRROR, mirror);
        renderManager.pushRenderCall(
                sheetModelInstance, fBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_PAPER, windowInstance);
    }
}
