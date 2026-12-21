package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import java.nio.ByteBuffer;

import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.itempipeline.util.InventoryViewUtility;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.render.MaskStruct;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPreviewStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.util.ShipwrightViewUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;
import engine.util.memory.BufferUtility;

public class ShipwrightRenderSystem extends SystemPackage {

    /*
     * Draws the drafting table in this window under its menus: the wooden
     * table across the whole window, the sheet in its area ruled in octants,
     * heavier every block, with the ink ShipwrightDraftBranch draws at
     * SHIPWRIGHT_INK_SCALE texels to the octant, the
     * cursor and — while a deck is drawn — its mirror across the centre
     * line, and the side and top views each on a card fitted into its area.
     * Over the menus, each catalogue tile's picture is drawn in its icon area
     * turned to the three-quarter view the inventory's slots show, fitted by
     * the bounds of its own model — an item, or a fitting built as a ship
     * builds it, drawn with the vehicle icon material — and clipped to
     * where the catalogue's list shows, and hidden while a dialog covers the
     * table. The sheet is drawn and uploaded whenever the session changes,
     * the views whenever it compiles. Textures and the upload buffer are made the first
     * time a table opens in this window, so a window that never uses one
     * holds nothing for it.
     */

    // Internal
    private ShipwrightSystem shipwrightSystem;
    private ShipwrightCatalogueSystem shipwrightCatalogueSystem;
    private ShipwrightDialogSystem shipwrightDialogSystem;
    private ItemModelManager itemModelManager;
    private ShipwrightManager shipwrightManager;
    private TextureManager textureManager;
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;

    // Render Target
    private FBOInstance fBOInstance;
    private FBOInstance iconFBOInstance;
    private int itemMaterialID;
    private int vehicleMaterialID;

    // Models
    private ModelInstance tableModelInstance;
    private ModelInstance sheetModelInstance;
    private ModelInstance sideModelInstance;
    private ModelInstance topModelInstance;

    // Textures
    private int sheetTexture;
    private int sideTexture;
    private int topTexture;
    private ByteBuffer uploadBuffer;

    // Revisions
    private ShipwrightSessionInstance drawnShipwrightSessionInstance;
    private int drawnRevision;
    private ShipwrightSessionInstance viewShipwrightSessionInstance;
    private int viewRevision;

    // Scratch
    private Vector4 viewRect;
    private Vector4 inkRect;
    private Vector4 contentRect;
    private Vector4 cursorRect;
    private Vector2 cells;
    private Vector2 mirror;
    private Matrix4 iconProjection;
    private Matrix4 iconTransform;
    private MaskStruct iconMaskStruct;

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
        this.iconProjection = new Matrix4();
        this.iconTransform = new Matrix4();
        this.iconMaskStruct = new MaskStruct();
    }

    @Override
    protected void get() {

        this.shipwrightSystem = get(ShipwrightSystem.class);
        this.shipwrightCatalogueSystem = get(ShipwrightCatalogueSystem.class);
        this.shipwrightDialogSystem = get(ShipwrightDialogSystem.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.shipwrightManager = get(ShipwrightManager.class);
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

        if (sheetTexture == EngineSetting.GL_HANDLE_NONE)
            return;

        textureManager.deleteTexture2D(sheetTexture);
        textureManager.deleteTexture2D(sideTexture);
        textureManager.deleteTexture2D(topTexture);
    }

    private void ensureResources() {

        if (sheetTexture != EngineSetting.GL_HANDLE_NONE)
            return;

        WindowInstance windowInstance = context.getWindow();
        MeshHandle quadMeshHandle = meshManager.getMeshHandleFromMeshName(ShipwrightSetting.SHIPWRIGHT_MESH_QUAD);

        this.fBOInstance = fboManager.cloneFbo(ShipwrightSetting.SHIPWRIGHT_FBO, windowInstance);
        this.iconFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_INVENTORY, windowInstance);
        this.itemMaterialID = materialManager.getMaterialIDFromMaterialName(ItemSetting.INVENTORY_ITEM_MATERIAL);
        this.vehicleMaterialID = materialManager.getMaterialIDFromMaterialName(VehicleSetting.VEHICLE_MATERIAL_ICON);
        this.sheetTexture = createTexture(ShipwrightSetting.SHIPWRIGHT_SHEET_TEXELS_X,
                ShipwrightSetting.SHIPWRIGHT_SHEET_TEXELS_Y);
        this.sideTexture = createTexture(ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_X,
                ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_Y);
        this.topTexture = createTexture(ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_X,
                ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_Y);
        this.uploadBuffer = BufferUtility.newByteBuffer(Math.max(
                ShipwrightSetting.SHIPWRIGHT_SHEET_TEXELS_X * ShipwrightSetting.SHIPWRIGHT_SHEET_TEXELS_Y,
                Math.max(ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_X * ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_Y,
                        ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_X * ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_Y))
                * EngineSetting.COLOR_CHANNEL_COUNT);

        this.tableModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_TABLE, sheetTexture);
        this.sheetModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_SHEET, sheetTexture);
        this.sideModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_CARD, sideTexture);
        this.topModelInstance = createModel(quadMeshHandle, ShipwrightSetting.SHIPWRIGHT_MODE_CARD, topTexture);
    }

    private int createTexture(int width, int height) {
        return textureManager.createTexture2D(width, height, EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_NEAREST);
    }

    private ModelInstance createModel(MeshHandle quadMeshHandle, float mode, int texture) {

        ModelInstance modelInstance = modelManager.createModel(
                quadMeshHandle, materialManager.cloneMaterial(ShipwrightSetting.SHIPWRIGHT_MATERIAL_PAPER));
        MaterialInstance materialInstance = modelInstance.getMaterial();

        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_MODE, mode);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_TEXTURE, texture);

        return modelInstance;
    }

    // Render \\

    @Override
    protected void render() {

        if (!shipwrightSystem.isOpen())
            return;

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() <= 0 || windowInstance.getHeight() <= 0)
            return;

        ensureResources();

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();

        uploadSheet(shipwrightSessionInstance);
        uploadViews(shipwrightSessionInstance);
        renderManager.ensureFboRendered(fBOInstance, windowInstance);

        pushTable(windowInstance);
        pushSheet(shipwrightSessionInstance, windowInstance);
        pushCard(
                sideModelInstance, ShipwrightSetting.SHIPWRIGHT_ENTRY_SIDE, shipwrightSessionInstance.getSideWidth(),
                shipwrightSessionInstance.getSideHeight(), ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_X,
                ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_Y, windowInstance);
        pushCard(
                topModelInstance, ShipwrightSetting.SHIPWRIGHT_ENTRY_TOP, shipwrightSessionInstance.getTopWidth(),
                shipwrightSessionInstance.getTopHeight(), ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_X,
                ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_Y, windowInstance);

        fboRenderSystem.pushFbo(fBOInstance, ShipwrightSetting.SHIPWRIGHT_LAYER, windowInstance);

        if (!shipwrightDialogSystem.isOpen())
            pushIcons(windowInstance);
    }

    // Upload \\

    private void uploadSheet(ShipwrightSessionInstance shipwrightSessionInstance) {

        if (shipwrightSessionInstance == drawnShipwrightSessionInstance
                && shipwrightSessionInstance.getRevision() == drawnRevision)
            return;

        this.drawnShipwrightSessionInstance = shipwrightSessionInstance;
        this.drawnRevision = shipwrightSessionInstance.getRevision();

        shipwrightManager.drawSheet(shipwrightSessionInstance);
        upload(
                sheetTexture, shipwrightSessionInstance.getSheetPixels(),
                shipwrightSessionInstance.getSheetWidth() * ShipwrightSetting.SHIPWRIGHT_INK_SCALE,
                shipwrightSessionInstance.getSheetHeight() * ShipwrightSetting.SHIPWRIGHT_INK_SCALE);
    }

    private void uploadViews(ShipwrightSessionInstance shipwrightSessionInstance) {

        if (shipwrightSessionInstance == viewShipwrightSessionInstance
                && shipwrightSessionInstance.getViewRevision() == viewRevision)
            return;

        this.viewShipwrightSessionInstance = shipwrightSessionInstance;
        this.viewRevision = shipwrightSessionInstance.getViewRevision();

        upload(
                sideTexture, shipwrightSessionInstance.getSidePixels(), shipwrightSessionInstance.getSideWidth(),
                shipwrightSessionInstance.getSideHeight());
        upload(
                topTexture, shipwrightSessionInstance.getTopPixels(), shipwrightSessionInstance.getTopWidth(),
                shipwrightSessionInstance.getTopHeight());
    }

    private void upload(int texture, byte[] pixels, int width, int height) {

        if (width <= 0 || height <= 0)
            return;

        uploadBuffer.clear();
        uploadBuffer.put(pixels, 0, width * height * EngineSetting.COLOR_CHANNEL_COUNT);
        textureManager.updateTexture2D(texture, 0, 0, width, height, uploadBuffer);
    }

    // Draw \\

    private void pushTable(WindowInstance windowInstance) {

        viewRect.set(-1f, -1f, 1f, 1f);
        tableModelInstance.getMaterial().setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        renderManager.pushRenderCall(
                tableModelInstance, fBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_TABLE, windowInstance);
    }

    private void pushSheet(ShipwrightSessionInstance shipwrightSessionInstance, WindowInstance windowInstance) {

        ElementInstance areaElementInstance =
                shipwrightSystem.getTableMenu().getEntryPoint(ShipwrightSetting.SHIPWRIGHT_ENTRY_SHEET);
        float areaWidth = Math.max(1f, areaElementInstance.getComputedW());
        float areaHeight = Math.max(1f, areaElementInstance.getComputedH());
        MaterialInstance materialInstance = sheetModelInstance.getMaterial();

        ShipwrightViewUtility.toViewRect(
                areaElementInstance.getComputedLeft(), areaElementInstance.getComputedTop(), areaWidth, areaHeight,
                windowInstance, viewRect);
        contentRect.set(
                (shipwrightSystem.getSheetLeft() - areaElementInstance.getComputedLeft()) / areaWidth,
                (shipwrightSystem.getSheetBottom() - areaElementInstance.getComputedTop()) / areaHeight,
                (shipwrightSystem.getSheetLeft() + shipwrightSystem.getSheetWidth()
                        - areaElementInstance.getComputedLeft()) / areaWidth,
                (shipwrightSystem.getSheetBottom() + shipwrightSystem.getSheetHeight()
                        - areaElementInstance.getComputedTop()) / areaHeight);
        inkRect.set(0f, 0f,
                (float) shipwrightSessionInstance.getSheetWidth() * ShipwrightSetting.SHIPWRIGHT_INK_SCALE
                        / ShipwrightSetting.SHIPWRIGHT_SHEET_TEXELS_X,
                (float) shipwrightSessionInstance.getSheetHeight() * ShipwrightSetting.SHIPWRIGHT_INK_SCALE
                        / ShipwrightSetting.SHIPWRIGHT_SHEET_TEXELS_Y);
        cells.set(shipwrightSessionInstance.getSheetWidth(), shipwrightSessionInstance.getSheetHeight());

        cursorRect.set(shipwrightSessionInstance.getCursorU(), shipwrightSessionInstance.getCursorV(),
                shipwrightSessionInstance.getCursorU() + 1f, shipwrightSessionInstance.getCursorV() + 1f);
        mirror.set(
                shipwrightSessionInstance.isMirroring() ? 1f : 0f,
                shipwrightSessionInstance.getSheetHeight() * EngineSetting.HALF);

        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CONTENT_RECT, contentRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_RECT, inkRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CELLS, cells);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CURSOR, cursorRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_MIRROR, mirror);
        renderManager.pushRenderCall(
                sheetModelInstance, fBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_PAPER, windowInstance);
    }

    private void pushCard(
            ModelInstance modelInstance,
            int entryPoint,
            int width,
            int height,
            int texelsX,
            int texelsY,
            WindowInstance windowInstance) {

        ElementInstance areaElementInstance = shipwrightSystem.getTableMenu().getEntryPoint(entryPoint);
        float areaWidth = Math.max(1f, areaElementInstance.getComputedW());
        float areaHeight = Math.max(1f, areaElementInstance.getComputedH());
        float margin = ShipwrightSetting.SHIPWRIGHT_CARD_MARGIN;
        float room = 1f - margin * EngineSetting.RANGE_ENDS;
        float scale = Math.min(room * areaWidth / Math.max(1, width), room * areaHeight / Math.max(1, height));
        float contentWidth = width * scale / areaWidth;
        float contentHeight = height * scale / areaHeight;
        MaterialInstance materialInstance = modelInstance.getMaterial();

        ShipwrightViewUtility.toViewRect(
                areaElementInstance.getComputedLeft(), areaElementInstance.getComputedTop(), areaWidth, areaHeight,
                windowInstance, viewRect);
        contentRect.set(
                (1f - contentWidth) * EngineSetting.HALF,
                (1f - contentHeight) * EngineSetting.HALF,
                (1f + contentWidth) * EngineSetting.HALF,
                (1f + contentHeight) * EngineSetting.HALF);
        inkRect.set(0f, 0f, (float) width / texelsX, (float) height / texelsY);

        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_VIEW_RECT, viewRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_CONTENT_RECT, contentRect);
        materialInstance.setUniform(ShipwrightSetting.SHIPWRIGHT_UNIFORM_INK_RECT, inkRect);
        renderManager.pushRenderCall(
                modelInstance, fBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_PAPER, windowInstance);
    }

    // Icons \\

    private void pushIcons(WindowInstance windowInstance) {

        ElementInstance listElementInstance = shipwrightCatalogueSystem.getListElement();

        if (listElementInstance == null || shipwrightCatalogueSystem.getTileCount() == 0
                || listElementInstance.getComputedW() <= 0f || listElementInstance.getComputedH() <= 0f)
            return;

        iconMaskStruct.set((int) listElementInstance.getComputedLeft(), (int) listElementInstance.getComputedTop(),
                (int) listElementInstance.getComputedW(), (int) listElementInstance.getComputedH());
        InventoryViewUtility.composeProjection(windowInstance.getWidth(), windowInstance.getHeight(), iconProjection);
        renderManager.ensureFboRendered(iconFBOInstance, windowInstance);

        for (int i = 0; i < shipwrightCatalogueSystem.getTileCount(); i++) {

            ElementInstance iconElementInstance = shipwrightCatalogueSystem.getIconElement(i);

            if (iconElementInstance == null || !isIconVisible(iconElementInstance))
                continue;

            ItemDefinitionHandle itemDefinitionHandle = shipwrightCatalogueSystem.getTileItem(i);
            ShipPreviewStruct shipPreviewStruct = shipwrightCatalogueSystem.getTilePreview(i);

            if (itemDefinitionHandle != null)
                pushItemIcon(itemDefinitionHandle, iconElementInstance, windowInstance);
            else if (shipPreviewStruct != null)
                pushPreviewIcon(shipPreviewStruct, iconElementInstance, windowInstance);
        }

        fboRenderSystem.pushFbo(iconFBOInstance, RenderSetting.LAYER_INVENTORY, windowInstance);
    }

    private void pushItemIcon(
            ItemDefinitionHandle itemDefinitionHandle,
            ElementInstance iconElementInstance,
            WindowInstance windowInstance) {

        MeshData meshData = itemDefinitionHandle.getMeshHandle().getMeshData();
        Vector3 boundsMin = meshData.getBoundsMin();
        Vector3 boundsMax = meshData.getBoundsMax();
        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        composeIcon(iconElementInstance,
                Math.round(boundsMin.x * resolution),
                Math.round(boundsMin.y * resolution),
                Math.round(boundsMin.z * resolution),
                Math.max(1, Math.round((boundsMax.x - boundsMin.x) * resolution)),
                Math.max(1, Math.round((boundsMax.y - boundsMin.y) * resolution)),
                Math.max(1, Math.round((boundsMax.z - boundsMin.z) * resolution)));
        pushIconMesh(meshData, itemMaterialID, windowInstance);
    }

    private void pushPreviewIcon(
            ShipPreviewStruct shipPreviewStruct,
            ElementInstance iconElementInstance,
            WindowInstance windowInstance) {

        composeIcon(
                iconElementInstance, shipPreviewStruct.getMinX(), shipPreviewStruct.getMinY(),
                shipPreviewStruct.getMinZ(), shipPreviewStruct.getSizeX(), shipPreviewStruct.getSizeY(),
                shipPreviewStruct.getSizeZ());

        for (int i = 0; i < shipPreviewStruct.getMeshes().size(); i++)
            pushIconMesh(shipPreviewStruct.getMeshes().get(i).getMeshData(), vehicleMaterialID, windowInstance);
    }

    private void composeIcon(
            ElementInstance iconElementInstance,
            int minX,
            int minY,
            int minZ,
            int sizeX,
            int sizeY,
            int sizeZ) {
        InventoryViewUtility.composeIconMatrix(
                iconElementInstance.getComputedLeft() + iconElementInstance.getComputedW() * EngineSetting.HALF,
                iconElementInstance.getComputedTop() + iconElementInstance.getComputedH() * EngineSetting.HALF,
                Math.min(
                        iconElementInstance.getComputedW(),
                        iconElementInstance.getComputedH()) * ShipwrightSetting.SHIPWRIGHT_ICON_ZOOM,
                minX, minY, minZ, sizeX, sizeY, sizeZ, iconTransform);
    }

    private void pushIconMesh(MeshData meshData, int materialID, WindowInstance windowInstance) {

        ModelInstance modelInstance = itemModelManager.acquireModel(meshData, materialID);
        MaterialInstance materialInstance = modelInstance.getMaterial();

        materialInstance.setUniform(ItemSetting.UNIFORM_INVENTORY_PROJECTION, iconProjection);
        materialInstance.setUniform(ItemSetting.UNIFORM_INVENTORY_MODEL, iconTransform);
        materialInstance.setUniform(ItemSetting.UNIFORM_INVENTORY_TINT, ItemSetting.INVENTORY_TINT_NONE);
        renderManager.pushRenderCall(
                modelInstance, iconFBOInstance, ShipwrightSetting.SHIPWRIGHT_DEPTH_ICON, iconMaskStruct,
                windowInstance);
    }

    private boolean isIconVisible(ElementInstance iconElementInstance) {
        return iconElementInstance.getComputedW() > 0f
                && iconElementInstance.getComputedH() > 0f
                && iconElementInstance.getComputedLeft() < iconMaskStruct.getX() + iconMaskStruct.getW()
                && iconElementInstance.getComputedLeft() + iconElementInstance.getComputedW() > iconMaskStruct.getX()
                && iconElementInstance.getComputedTop() < iconMaskStruct.getY() + iconMaskStruct.getH()
                && iconElementInstance.getComputedTop() + iconElementInstance.getComputedH() > iconMaskStruct.getY();
    }
}
