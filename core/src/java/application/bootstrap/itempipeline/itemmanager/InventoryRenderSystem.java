package application.bootstrap.itempipeline.itemmanager;

import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.itempipeline.util.InventoryViewUtility;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryHeldStruct;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventorySessionInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryViewStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.tier.TierHandle;
import application.bootstrap.progressionpipeline.tiermanager.TierManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InventoryRenderSystem extends SystemPackage {

    /*
     * Draws the 3D half of this window's open inventory. Each open container
     * is drawn in its panel through the panel's own camera, into the
     * inventory's own target over the menus: its shell — a pocket's box of
     * walls, or the container's own model — and what it holds. A container
     * opened where it lies is also drawn in the world target with the terrain,
     * open without its lid, showing what it holds only when the space is
     * inside its own model; a pocket is never seen in the world. A carried
     * item's landing preview, tinted by fit, goes over its panel, as do
     * equipment icons and a carried item following the cursor. Worn gear with
     * a tier is framed in its slot by the tier frame shader, behind its icon,
     * every effect of the frame read from the tier and animated by the
     * system's own running time. Nothing is drawn while another menu covers
     * the inventory. All transforms come from InventoryViewUtility.
     */

    // Internal
    private InventoryBranch inventoryBranch;
    private InputManager inputManager;
    private ItemModelManager itemModelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private WorldSystem worldSystem;
    private TierManager tierManager;
    private MeshManager meshManager;
    private TextureManager textureManager;

    // Render Target
    private FBOInstance inventoryFBOInstance;

    // Resources
    private int itemMaterialID;
    private int worldMaterialID;
    private int frameMaterialID;
    private MeshData frameMeshData;

    // Frame
    private float frameTime;

    // Scratch
    private Matrix4 iconProjection;
    private Matrix4 transform;
    private Matrix4 transformScratch;
    private Matrix4 worldContainer;
    private Vector4 frameColor;
    private Vector4 frameEffects;
    private Vector2 frameMotion;

    // Texture
    private TextureTileSetStruct shownTextureTileSetStruct;
    private TextureTileSetStruct scratchTextureTileSetStruct;
    private int textureUser;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.iconProjection = new Matrix4();
        this.transform = new Matrix4();
        this.transformScratch = new Matrix4();
        this.worldContainer = new Matrix4();
        this.frameColor = new Vector4();
        this.frameEffects = new Vector4();
        this.frameMotion = new Vector2();

        // Texture
        this.shownTextureTileSetStruct = new TextureTileSetStruct();
        this.scratchTextureTileSetStruct = new TextureTileSetStruct();
        this.textureUser = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.inventoryBranch = get(InventoryBranch.class);
        this.inputManager = get(InputManager.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.worldSystem = get(WorldSystem.class);
        this.tierManager = get(TierManager.class);
        this.meshManager = get(MeshManager.class);
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void awake() {

        // Render Target
        this.inventoryFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_INVENTORY, context.getWindow());

        // Resources
        this.itemMaterialID = materialManager.getMaterialIDFromMaterialName(ItemSetting.INVENTORY_ITEM_MATERIAL);
        this.worldMaterialID = materialManager.getMaterialIDFromMaterialName(ItemSetting.EQUIPMENT_ITEM_MATERIAL);
        this.frameMaterialID = materialManager.getMaterialIDFromMaterialName(ItemSetting.MATERIAL_INVENTORY_FRAME);
        this.frameMeshData = meshManager.getMeshHandleFromMeshName(ItemSetting.MESH_INVENTORY_FRAME).getMeshData();
    }

    @Override
    protected void update() {
        frameTime = (frameTime + internal.getDeltaTime()) % ItemSetting.INVENTORY_FRAME_TIME_PERIOD;
    }

    // Render \\

    @Override
    protected void render() {

        InventorySessionInstance inventorySessionInstance = inventoryBranch.getSession();
        WindowInstance windowInstance = context.getWindow();

        if (inventorySessionInstance == null || inventorySessionInstance.isCovered()) {
            releaseTextureUser();
            return;
        }

        scratchTextureTileSetStruct.clear();
        InventoryViewUtility.composeProjection(windowInstance.getWidth(), windowInstance.getHeight(), iconProjection);
        renderManager.ensureFboRendered(inventoryFBOInstance, windowInstance);

        for (InventoryViewStruct inventoryViewStruct : inventorySessionInstance.getViews()) {

            if (inventoryViewStruct.isShown())
                pushPanel(inventorySessionInstance, inventoryViewStruct, windowInstance);

            if (inventoryViewStruct.isInWorld() && inventoryViewStruct.isWorldPlaced())
                pushWorld(inventoryViewStruct, windowInstance);
        }

        pushSlots(inventorySessionInstance, windowInstance);
        pushHeld(inventorySessionInstance, windowInstance);
        syncTextureUser();

        fboRenderSystem.pushFbo(inventoryFBOInstance, RenderSetting.LAYER_INVENTORY, windowInstance);
    }

    // Panels \\

    private void pushPanel(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct,
            WindowInstance windowInstance) {

        Matrix4 containerMatrix = inventoryViewStruct.getContainerMatrix();
        Matrix4 viewProjection = inventoryViewStruct.getViewProjection();
        ItemDefinitionHandle containerItemDefinitionHandle =
                inventoryViewStruct.getContainerItem().getItemDefinitionHandle();

        InventoryViewUtility.composeShellMatrix(containerMatrix, containerItemDefinitionHandle, transform);
        scratchTextureTileSetStruct.addAll(containerItemDefinitionHandle.getMeshHandle().getTiles());
        pushOverlayMesh(
                resolveShellMesh(containerItemDefinitionHandle), viewProjection, ItemSetting.INVENTORY_TINT_NONE,
                windowInstance);

        ObjectArrayList<ContainerSlotStruct> slots = inventoryViewStruct.getContainerInstance().getSlots();

        for (int i = 0; i < slots.size(); i++) {

            ContainerSlotStruct containerSlotStruct = slots.get(i);
            ItemInstance itemInstance = containerSlotStruct.getItemInstance();

            InventoryViewUtility.composeItemMatrix(
                    containerMatrix, itemInstance.getItemDefinitionHandle().getShape(), containerSlotStruct.getX(),
                    containerSlotStruct.getY(), containerSlotStruct.getZ(), containerSlotStruct.getRotation(),
                    transform, transformScratch);
            pushOverlayItem(itemInstance, viewProjection, ItemSetting.INVENTORY_TINT_NONE, windowInstance);
        }

        if (!inventorySessionInstance.isHolding() || inventorySessionInstance.getDropView() != inventoryViewStruct)
            return;

        InventoryHeldStruct inventoryHeldStruct = inventorySessionInstance.getHeld();
        ItemInstance itemInstance = inventoryHeldStruct.getItemInstance();

        InventoryViewUtility.composeItemMatrix(
                containerMatrix, itemInstance.getItemDefinitionHandle().getShape(), inventorySessionInstance.getDropX(),
                inventorySessionInstance.getDropY(), inventorySessionInstance.getDropZ(),
                inventoryHeldStruct.getRotation(),
                transform, transformScratch);
        pushOverlayItem(
                itemInstance, viewProjection,
                inventorySessionInstance.isDropValid()
                        ? ItemSetting.INVENTORY_TINT_VALID
                        : ItemSetting.INVENTORY_TINT_INVALID,
                windowInstance);
    }

    private MeshData resolveShellMesh(ItemDefinitionHandle containerItemDefinitionHandle) {

        if (containerItemDefinitionHandle.getContainerSpace().isPocket())
            return containerItemDefinitionHandle.getPocketMeshData();

        return containerItemDefinitionHandle.hasOpenMesh()
                ? containerItemDefinitionHandle.getOpenMeshData()
                : containerItemDefinitionHandle.getMeshHandle().getMeshData();
    }

    // World \\

    private void pushWorld(InventoryViewStruct inventoryViewStruct, WindowInstance windowInstance) {

        ItemDefinitionHandle containerItemDefinitionHandle =
                inventoryViewStruct.getContainerItem().getItemDefinitionHandle();

        if (containerItemDefinitionHandle.hasOpenMesh()) {
            transform.set(inventoryViewStruct.getWorldItemMatrix());
            scratchTextureTileSetStruct.addAll(containerItemDefinitionHandle.getMeshHandle().getTiles());
            pushWorldMesh(containerItemDefinitionHandle.getOpenMeshData(), windowInstance);
        }

        if (containerItemDefinitionHandle.getContainerSpace().isPocket())
            return;

        InventoryViewUtility.composeWorldContainerMatrix(
                inventoryViewStruct.getWorldItemMatrix(), containerItemDefinitionHandle, worldContainer);

        ObjectArrayList<ContainerSlotStruct> slots = inventoryViewStruct.getContainerInstance().getSlots();

        for (int i = 0; i < slots.size(); i++) {

            ContainerSlotStruct containerSlotStruct = slots.get(i);
            ItemInstance itemInstance = containerSlotStruct.getItemInstance();

            InventoryViewUtility.composeItemMatrix(
                    worldContainer, itemInstance.getItemDefinitionHandle().getShape(), containerSlotStruct.getX(),
                    containerSlotStruct.getY(), containerSlotStruct.getZ(), containerSlotStruct.getRotation(),
                    transform, transformScratch);
            pushWorldItem(itemInstance, windowInstance);
        }
    }

    private void pushWorldItem(ItemInstance itemInstance, WindowInstance windowInstance) {

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        itemModelManager.collectTiles(itemDefinitionHandle, itemInstance.getLook(), scratchTextureTileSetStruct);

        for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++)
            pushWorldMesh(itemModelManager.getMeshHandle(itemDefinitionHandle, itemInstance.getLook(), mesh)
                    .getMeshData(), windowInstance);
    }

    private void pushWorldMesh(MeshData meshData, WindowInstance windowInstance) {

        ModelInstance modelInstance = itemModelManager.acquireModel(meshData, worldMaterialID);

        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, transform);
        renderManager.pushRenderCall(
                modelInstance, worldSystem.getWorldFbo(), ItemSetting.EQUIPMENT_RENDER_DEPTH, windowInstance);
    }

    // Slots \\

    private void pushSlots(InventorySessionInstance inventorySessionInstance, WindowInstance windowInstance) {

        if (!inventorySessionInstance.hasEquipment())
            return;

        InventoryHandle inventoryHandle = inventorySessionInstance.getInventory();

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes()) {

            ElementInstance slotElementInstance = inventorySessionInstance.getSlotElement(equipmentBoxStruct);

            if (!inventoryHandle.hasItem(equipmentBoxStruct) || !hasArea(slotElementInstance))
                continue;

            pushFrame(inventoryHandle.getItem(equipmentBoxStruct), slotElementInstance, windowInstance);
            pushIcon(
                    inventoryHandle.getItem(equipmentBoxStruct),
                    slotElementInstance.getComputedLeft() + slotElementInstance.getComputedW() * EngineSetting.HALF,
                    slotElementInstance.getComputedTop() + slotElementInstance.getComputedH() * EngineSetting.HALF,
                    Math.min(slotElementInstance.getComputedW(), slotElementInstance.getComputedH()),
                    inventoryHandle.isHidden(equipmentBoxStruct) ? ItemSetting.INVENTORY_TINT_HIDDEN
                            : ItemSetting.INVENTORY_TINT_NONE,
                    windowInstance);
        }
    }

    // Frame \\

    private void pushFrame(
            ItemInstance itemInstance,
            ElementInstance slotElementInstance,
            WindowInstance windowInstance) {

        short tierID = itemInstance.getTierID();

        if (tierID == ProgressionSetting.TIER_NONE)
            return;

        TierHandle tierHandle = tierManager.getTierHandleFromTierID(tierID);
        Color color = tierHandle.getColor();
        ModelInstance modelInstance = itemModelManager.acquireModel(frameMeshData, frameMaterialID);

        transform.set(
                slotElementInstance.getComputedW(), 0, 0, slotElementInstance.getComputedLeft(),
                0, slotElementInstance.getComputedH(), 0, slotElementInstance.getComputedTop(),
                0, 0, 1, -ItemSetting.INVENTORY_DEPTH_RANGE * ItemSetting.INVENTORY_FRAME_DEPTH_SHARE,
                0, 0, 0, 1);
        frameColor.set(color.r, color.g, color.b, 1f);
        frameEffects.set(tierHandle.getGlow(), tierHandle.getPulse(), tierHandle.getSweep(), tierHandle.getMotes());
        frameMotion.set(tierHandle.getSheen(), frameTime);

        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_INVENTORY_PROJECTION, iconProjection);
        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_INVENTORY_MODEL, transform);
        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_FRAME_COLOR, frameColor);
        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_FRAME_EFFECTS, frameEffects);
        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_FRAME_MOTION, frameMotion);

        renderManager.pushRenderCall(
                modelInstance, inventoryFBOInstance, ItemSetting.INVENTORY_DRAW_DEPTH, windowInstance);
    }

    // Held \\

    private void pushHeld(InventorySessionInstance inventorySessionInstance, WindowInstance windowInstance) {

        if (!inventorySessionInstance.isHolding() || inventorySessionInstance.hasDrop())
            return;

        pushIcon(
                inventorySessionInstance.getHeld().getItemInstance(),
                inputManager.getHoverMouseX(windowInstance),
                inputManager.getHoverMouseY(windowInstance),
                ItemSetting.INVENTORY_HELD_ICON_SIZE,
                ItemSetting.INVENTORY_TINT_NONE,
                windowInstance);
    }

    // Draw \\

    private void pushIcon(
            ItemInstance itemInstance,
            float centerX,
            float centerY,
            float size,
            Vector4 tint,
            WindowInstance windowInstance) {

        InventoryViewUtility.composeIconMatrix(
                centerX, centerY, size, itemInstance.getItemDefinitionHandle().getShape(), transform);
        pushOverlayItem(itemInstance, iconProjection, tint, windowInstance);
    }

    private void pushOverlayItem(
            ItemInstance itemInstance,
            Matrix4 projection,
            Vector4 tint,
            WindowInstance windowInstance) {

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        itemModelManager.collectTiles(itemDefinitionHandle, itemInstance.getLook(), scratchTextureTileSetStruct);

        for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++)
            pushOverlayMesh(itemModelManager.getMeshHandle(itemDefinitionHandle, itemInstance.getLook(), mesh)
                    .getMeshData(), projection, tint, windowInstance);
    }

    private void pushOverlayMesh(MeshData meshData, Matrix4 projection, Vector4 tint, WindowInstance windowInstance) {

        ModelInstance modelInstance = itemModelManager.acquireModel(meshData, itemMaterialID);

        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_INVENTORY_PROJECTION, projection);
        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_INVENTORY_MODEL, transform);
        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_INVENTORY_TINT, tint);

        renderManager.pushRenderCall(
                modelInstance, inventoryFBOInstance, ItemSetting.INVENTORY_DRAW_DEPTH, windowInstance);
    }

    // Texture \\

    private void syncTextureUser() {

        if (textureUser != EngineSetting.INDEX_NOT_FOUND
                && scratchTextureTileSetStruct.getTileIDs().equals(shownTextureTileSetStruct.getTileIDs()))
            return;

        shownTextureTileSetStruct.clear();
        shownTextureTileSetStruct.addAll(scratchTextureTileSetStruct);

        if (textureUser == EngineSetting.INDEX_NOT_FOUND)
            this.textureUser = textureManager.registerScreenTextureUser(shownTextureTileSetStruct.getTileIDs());
        else
            textureManager.setTextureUserTiles(textureUser, shownTextureTileSetStruct.getTileIDs());
    }

    private void releaseTextureUser() {

        if (textureUser == EngineSetting.INDEX_NOT_FOUND)
            return;

        textureManager.removeTextureUser(textureUser);
        this.textureUser = EngineSetting.INDEX_NOT_FOUND;
    }

    // Utility \\

    private boolean hasArea(ElementInstance elementInstance) {
        return elementInstance != null && elementInstance.getComputedW() > 0f && elementInstance.getComputedH() > 0f;
    }
}
