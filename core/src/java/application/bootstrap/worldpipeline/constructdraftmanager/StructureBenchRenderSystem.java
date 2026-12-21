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
import application.bootstrap.worldpipeline.constructdraft.ConstructSiteInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;
import engine.util.memory.BufferUtility;

public class StructureBenchRenderSystem extends SystemPackage {

    /*
     * Draws the builder's bench in this window under its menu, on the ship
     * table's paper material as an easel's canvas: the wooden table across
     * the whole window and the site's map in its area, a texel a block, with
     * the footprint of the structure chosen over the cursor. The map is
     * uploaded whenever the site changes. The texture and the upload buffer
     * are made the first time a bench opens in this window, so a window that
     * never uses one holds nothing for it.
     */

    // Internal
    private StructureBenchSystem structureBenchSystem;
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
    private ModelInstance mapModelInstance;

    // Textures
    private int mapTexture;
    private ByteBuffer uploadBuffer;

    // Revision
    private int drawnRevision;

    // Scratch
    private Vector4 viewRect;
    private Vector4 inkRect;
    private Vector4 contentRect;
    private Vector4 cursorRect;
    private Vector2 cells;

    // Internal \\

    @Override
    protected void create() {

        // Textures
        this.mapTexture = EngineSetting.GL_HANDLE_NONE;

        // Revision
        this.drawnRevision = EngineSetting.INDEX_NOT_FOUND;

        // Scratch
        this.viewRect = new Vector4();
        this.inkRect = new Vector4();
        this.contentRect = new Vector4();
        this.cursorRect = new Vector4();
        this.cells = new Vector2(WorldSetting.CONSTRUCT_SITE_BLOCKS, WorldSetting.CONSTRUCT_SITE_BLOCKS);
    }

    @Override
    protected void get() {

        this.structureBenchSystem = get(StructureBenchSystem.class);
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
        if (mapTexture != EngineSetting.GL_HANDLE_NONE)
            textureManager.deleteTexture2D(mapTexture);
    }

    private void ensureResources() {

        if (mapTexture != EngineSetting.GL_HANDLE_NONE)
            return;

        int texels = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        MeshHandle quadMeshHandle = meshManager.getMeshHandleFromMeshName(ShipwrightSetting.SHIPWRIGHT_MESH_QUAD);

        this.fBOInstance = fboManager.cloneFbo(ShipwrightSetting.SHIPWRIGHT_FBO, context.getWindow());
        this.mapTexture = textureManager.createTexture2D(
                texels, texels, EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_NEAREST);
        this.uploadBuffer = BufferUtility.newByteBuffer(texels * texels * EngineSetting.COLOR_CHANNEL_COUNT);
        this.tableModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_TABLE);
        this.mapModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_CANVAS);
    }

    private ModelInstance createModel(MeshHandle quadMeshHandle, float mode) {

        ModelInstance modelInstance = modelManager.createModel(
                quadMeshHandle, materialManager.cloneMaterial(ShipwrightSetting.SHIPWRIGHT_MATERIAL_PAPER));
        MaterialInstance materialInstance = modelInstance.getMaterial();

        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_MODE, mode);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_TEXTURE, mapTexture);

        return modelInstance;
    }

    // Render \\

    @Override
    protected void render() {

        if (!structureBenchSystem.isOpen())
            return;

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() <= 0 || windowInstance.getHeight() <= 0)
            return;

        ensureResources();

        ConstructSiteInstance constructSiteInstance = structureBenchSystem.getSite();

        uploadMap(constructSiteInstance);
        renderManager.ensureFboRendered(fBOInstance, windowInstance);

        pushTable(windowInstance);
        pushMap(constructSiteInstance, windowInstance);

        fboRenderSystem.pushFbo(fBOInstance, ShipwrightSetting.SHIPWRIGHT_LAYER, windowInstance);
    }

    // Upload \\

    private void uploadMap(ConstructSiteInstance constructSiteInstance) {

        if (constructSiteInstance.getRevision() == drawnRevision)
            return;

        int texels = WorldSetting.CONSTRUCT_SITE_BLOCKS;

        this.drawnRevision = constructSiteInstance.getRevision();

        uploadBuffer.clear();
        uploadBuffer.put(constructSiteInstance.getPixels(), 0, texels * texels * EngineSetting.COLOR_CHANNEL_COUNT);
        textureManager.updateTexture2D(mapTexture, 0, 0, texels, texels, uploadBuffer);
    }

    // Draw \\

    private void pushTable(WindowInstance windowInstance) {

        viewRect.set(-1f, -1f, 1f, 1f);
        tableModelInstance.getMaterial().setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        renderManager.pushRenderCall(
                tableModelInstance, fBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_TABLE, windowInstance);
    }

    private void pushMap(ConstructSiteInstance constructSiteInstance, WindowInstance windowInstance) {

        ElementInstance areaElementInstance = structureBenchSystem.getBenchMenu()
                .getEntryPoint(WorldSetting.STRUCTURE_BENCH_ENTRY_MAP);
        float areaWidth = Math.max(1f, areaElementInstance.getComputedW());
        float areaHeight = Math.max(1f, areaElementInstance.getComputedH());
        float size = structureBenchSystem.getMapSize();
        float left = structureBenchSystem.getMapLeft() - areaElementInstance.getComputedLeft();
        float bottom = structureBenchSystem.getMapBottom() - areaElementInstance.getComputedTop();
        int cursorU = constructSiteInstance.getCursorU();
        int cursorV = constructSiteInstance.getCursorV();
        MaterialInstance materialInstance = mapModelInstance.getMaterial();

        ShipwrightViewUtility.toViewRect(
                areaElementInstance.getComputedLeft(), areaElementInstance.getComputedTop(), areaWidth, areaHeight,
                windowInstance, viewRect);
        contentRect.set(left / areaWidth, bottom / areaHeight, (left + size) / areaWidth, (bottom + size) / areaHeight);
        inkRect.set(0f, 0f, 1f, 1f);

        if (constructSiteInstance.hasChosen())
            cursorRect.set(
                    constructSiteInstance.getCursorMinU(), constructSiteInstance.getCursorMinV(),
                    constructSiteInstance.getCursorMaxU() + 1f, constructSiteInstance.getCursorMaxV() + 1f);
        else
            cursorRect.set(cursorU, cursorV, cursorU + 1f, cursorV + 1f);

        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CONTENT_RECT, contentRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_RECT, inkRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CELLS, cells);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CURSOR, cursorRect);
        renderManager.pushRenderCall(
                mapModelInstance, fBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_PAPER, windowInstance);
    }
}
