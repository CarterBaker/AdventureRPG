package application.runtime.inventory;

import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.tier.TierHandle;
import application.bootstrap.progressionpipeline.tiermanager.TierManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.RuntimeSetting;
import application.runtime.menueventsmanager.menus.inventory.InventoryBranch;
import application.runtime.menueventsmanager.menus.inventory.InventoryHeldStruct;
import application.runtime.menueventsmanager.menus.inventory.InventorySessionStruct;
import application.runtime.menueventsmanager.menus.inventory.InventoryViewStruct;
import application.runtime.world.WorldSystem;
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
    private FBOInstance inventoryFbo;

    // Resources
    private int itemMaterialID;
    private int worldMaterialID;
    private int frameMaterialID;
    private MeshData frameMesh;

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

    // Texture — the screen user holding every tile the open inventory draws, and those gathered this frame
    private TextureTileSetStruct shownTiles;
    private TextureTileSetStruct tileScratch;
    private int textureUser;

    // Base \\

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
        this.shownTiles = new TextureTileSetStruct();
        this.tileScratch = new TextureTileSetStruct();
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
        this.inventoryFbo = fboManager.cloneFbo(RuntimeSetting.FBO_INVENTORY, context.getWindow());

        // Resources
        this.itemMaterialID = materialManager.getMaterialIDFromMaterialName(ItemSetting.INVENTORY_ITEM_MATERIAL);
        this.worldMaterialID = materialManager.getMaterialIDFromMaterialName(ItemSetting.EQUIPMENT_ITEM_MATERIAL);
        this.frameMaterialID = materialManager.getMaterialIDFromMaterialName(RuntimeSetting.MATERIAL_INVENTORY_FRAME);
        this.frameMesh = meshManager.getMeshHandleFromMeshName(RuntimeSetting.MESH_INVENTORY_FRAME).getMeshData();
    }

    @Override
    protected void update() {
        frameTime = (frameTime + internal.getDeltaTime()) % RuntimeSetting.INVENTORY_FRAME_TIME_PERIOD;
    }

    // Render \\

    @Override
    protected void render() {

        InventorySessionStruct session = inventoryBranch.getSession();
        WindowInstance window = context.getWindow();

        if (session == null || session.isCovered()) {
            releaseTextureUser();
            return;
        }

        tileScratch.clear();
        InventoryViewUtility.composeProjection(window.getWidth(), window.getHeight(), iconProjection);
        renderManager.ensureFboRendered(inventoryFbo, window);

        for (InventoryViewStruct view : session.getViews()) {

            if (view.isShown())
                pushPanel(session, view, window);

            if (view.isInWorld() && view.isWorldPlaced())
                pushWorld(view, window);
        }

        pushSlots(session, window);
        pushHeld(session, window);
        syncTextureUser();

        fboRenderSystem.pushFbo(inventoryFbo, RuntimeSetting.LAYER_INVENTORY, window);
    }

    // Panels \\

    // The container through its panel's camera: its shell, what it holds, and where a carried item would land
    private void pushPanel(InventorySessionStruct session, InventoryViewStruct view, WindowInstance window) {

        Matrix4 containerMatrix = view.getContainerMatrix();
        Matrix4 viewProjection = view.getViewProjection();
        ItemDefinitionHandle containerItem = view.getContainerItem().getItemDefinitionHandle();

        InventoryViewUtility.composeShellMatrix(containerMatrix, containerItem, transform);
        tileScratch.addAll(containerItem.getMeshHandle().getTiles());
        pushOverlayMesh(resolveShellMesh(containerItem), viewProjection, RuntimeSetting.INVENTORY_TINT_NONE, window);

        ObjectArrayList<ContainerSlotStruct> slots = view.getContainerInstance().getSlots();

        for (int i = 0; i < slots.size(); i++) {

            ContainerSlotStruct slot = slots.get(i);
            ItemDefinitionHandle item = slot.getItemInstance().getItemDefinitionHandle();

            InventoryViewUtility.composeItemMatrix(
                    containerMatrix, item.getShape(), slot.getX(), slot.getY(), slot.getZ(), slot.getRotation(),
                    transform, transformScratch);
            pushOverlayMesh(item, viewProjection, RuntimeSetting.INVENTORY_TINT_NONE, window);
        }

        if (!session.isHolding() || session.getDropView() != view)
            return;

        InventoryHeldStruct held = session.getHeld();
        ItemDefinitionHandle item = held.getItemInstance().getItemDefinitionHandle();

        InventoryViewUtility.composeItemMatrix(
                containerMatrix, item.getShape(), session.getDropX(), session.getDropY(), session.getDropZ(),
                held.getRotation(), transform, transformScratch);
        pushOverlayMesh(
                item,
                viewProjection,
                session.isDropValid() ? RuntimeSetting.INVENTORY_TINT_VALID : RuntimeSetting.INVENTORY_TINT_INVALID,
                window);
    }

    // A pocket shows its box of walls; a space inside the model shows the model, opened when it has a lid
    private MeshData resolveShellMesh(ItemDefinitionHandle containerItem) {

        if (containerItem.getContainerSpace().isPocket())
            return containerItem.getPocketMeshData();

        return containerItem.hasOpenMesh()
                ? containerItem.getOpenMeshData()
                : containerItem.getMeshHandle().getMeshData();
    }

    // World \\

    // Where it stands, a container is drawn open, and a space inside its own model shows what it holds
    private void pushWorld(InventoryViewStruct view, WindowInstance window) {

        ItemDefinitionHandle containerItem = view.getContainerItem().getItemDefinitionHandle();

        if (containerItem.hasOpenMesh()) {
            transform.set(view.getWorldItemMatrix());
            tileScratch.addAll(containerItem.getMeshHandle().getTiles());
            pushWorldMesh(containerItem.getOpenMeshData(), window);
        }

        if (containerItem.getContainerSpace().isPocket())
            return;

        InventoryViewUtility.composeWorldContainerMatrix(view.getWorldItemMatrix(), containerItem, worldContainer);

        ObjectArrayList<ContainerSlotStruct> slots = view.getContainerInstance().getSlots();

        for (int i = 0; i < slots.size(); i++) {

            ContainerSlotStruct slot = slots.get(i);
            ItemDefinitionHandle item = slot.getItemInstance().getItemDefinitionHandle();

            InventoryViewUtility.composeItemMatrix(
                    worldContainer, item.getShape(), slot.getX(), slot.getY(), slot.getZ(), slot.getRotation(),
                    transform, transformScratch);
            pushWorldMesh(item, window);
        }
    }

    private void pushWorldMesh(ItemDefinitionHandle item, WindowInstance window) {
        tileScratch.addAll(item.getMeshHandle().getTiles());
        pushWorldMesh(item.getMeshHandle().getMeshData(), window);
    }

    private void pushWorldMesh(MeshData meshData, WindowInstance window) {

        ModelInstance model = itemModelManager.acquireModel(meshData, worldMaterialID);

        model.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, transform);
        renderManager.pushRenderCall(model, worldSystem.getWorldFbo(), ItemSetting.EQUIPMENT_RENDER_DEPTH, window);
    }

    // Slots \\

    private void pushSlots(InventorySessionStruct session, WindowInstance window) {

        if (!session.hasEquipment())
            return;

        InventoryHandle inventory = session.getInventory();

        for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES) {

            ElementInstance slotElement = session.getSlotElement(equipmentSlot);

            if (!inventory.hasItem(equipmentSlot) || !hasArea(slotElement))
                continue;

            pushFrame(inventory.getItem(equipmentSlot), slotElement, window);
            pushIcon(
                    inventory.getItem(equipmentSlot),
                    slotElement.getComputedLeft() + slotElement.getComputedW() * 0.5f,
                    slotElement.getComputedTop() + slotElement.getComputedH() * 0.5f,
                    Math.min(slotElement.getComputedW(), slotElement.getComputedH()),
                    inventory.isHidden(equipmentSlot) ? RuntimeSetting.INVENTORY_TINT_HIDDEN
                            : RuntimeSetting.INVENTORY_TINT_NONE,
                    window);
        }
    }

    // Frame \\

    // A tiered piece of gear's frame, stretched over its slot and pushed behind every icon
    private void pushFrame(ItemInstance itemInstance, ElementInstance slotElement, WindowInstance window) {

        short tierID = itemInstance.getTierID();

        if (tierID == ProgressionSetting.TIER_NONE)
            return;

        TierHandle tierHandle = tierManager.getTierHandleFromTierID(tierID);
        Color color = tierHandle.getColor();
        ModelInstance model = itemModelManager.acquireModel(frameMesh, frameMaterialID);

        transform.set(
                slotElement.getComputedW(), 0, 0, slotElement.getComputedLeft(),
                0, slotElement.getComputedH(), 0, slotElement.getComputedTop(),
                0, 0, 1, -RuntimeSetting.INVENTORY_DEPTH_RANGE * RuntimeSetting.INVENTORY_FRAME_DEPTH_SHARE,
                0, 0, 0, 1);
        frameColor.set(color.r, color.g, color.b, 1f);
        frameEffects.set(tierHandle.getGlow(), tierHandle.getPulse(), tierHandle.getSweep(), tierHandle.getMotes());
        frameMotion.set(tierHandle.getSheen(), frameTime);

        model.getMaterial().setUniform(RuntimeSetting.UNIFORM_INVENTORY_PROJECTION, iconProjection);
        model.getMaterial().setUniform(RuntimeSetting.UNIFORM_INVENTORY_MODEL, transform);
        model.getMaterial().setUniform(RuntimeSetting.UNIFORM_FRAME_COLOR, frameColor);
        model.getMaterial().setUniform(RuntimeSetting.UNIFORM_FRAME_EFFECTS, frameEffects);
        model.getMaterial().setUniform(RuntimeSetting.UNIFORM_FRAME_MOTION, frameMotion);

        renderManager.pushRenderCall(model, inventoryFbo, RuntimeSetting.INVENTORY_DRAW_DEPTH, window);
    }

    // Held \\

    private void pushHeld(InventorySessionStruct session, WindowInstance window) {

        if (!session.isHolding() || session.hasDrop())
            return;

        pushIcon(
                session.getHeld().getItemInstance(),
                inputManager.getHoverMouseX(window),
                inputManager.getHoverMouseY(window),
                RuntimeSetting.INVENTORY_HELD_ICON_SIZE,
                RuntimeSetting.INVENTORY_TINT_NONE,
                window);
    }

    // Draw \\

    private void pushIcon(
            ItemInstance itemInstance,
            float centerX,
            float centerY,
            float size,
            Vector4 tint,
            WindowInstance window) {

        ItemDefinitionHandle item = itemInstance.getItemDefinitionHandle();

        InventoryViewUtility.composeIconMatrix(centerX, centerY, size, item.getShape(), transform);
        pushOverlayMesh(item, iconProjection, tint, window);
    }

    private void pushOverlayMesh(ItemDefinitionHandle item, Matrix4 projection, Vector4 tint, WindowInstance window) {
        tileScratch.addAll(item.getMeshHandle().getTiles());
        pushOverlayMesh(item.getMeshHandle().getMeshData(), projection, tint, window);
    }

    private void pushOverlayMesh(MeshData meshData, Matrix4 projection, Vector4 tint, WindowInstance window) {

        ModelInstance model = itemModelManager.acquireModel(meshData, itemMaterialID);

        model.getMaterial().setUniform(RuntimeSetting.UNIFORM_INVENTORY_PROJECTION, projection);
        model.getMaterial().setUniform(RuntimeSetting.UNIFORM_INVENTORY_MODEL, transform);
        model.getMaterial().setUniform(RuntimeSetting.UNIFORM_INVENTORY_TINT, tint);

        renderManager.pushRenderCall(model, inventoryFbo, RuntimeSetting.INVENTORY_DRAW_DEPTH, window);
    }

    // Texture \\

    // The open inventory's screen user given the tiles it drew this frame, registered as it opens and sent only when
    // they change
    private void syncTextureUser() {

        if (textureUser != EngineSetting.INDEX_NOT_FOUND && tileScratch.getTileIDs().equals(shownTiles.getTileIDs()))
            return;

        shownTiles.clear();
        shownTiles.addAll(tileScratch);

        if (textureUser == EngineSetting.INDEX_NOT_FOUND)
            this.textureUser = textureManager.registerScreenTextureUser(shownTiles.getTileIDs());
        else
            textureManager.setTextureUserTiles(textureUser, shownTiles.getTileIDs());
    }

    // Lets the tiles go once the inventory closes or is covered
    private void releaseTextureUser() {

        if (textureUser == EngineSetting.INDEX_NOT_FOUND)
            return;

        textureManager.removeTextureUser(textureUser);
        this.textureUser = EngineSetting.INDEX_NOT_FOUND;
    }

    // Utility \\

    private boolean hasArea(ElementInstance element) {
        return element.getComputedW() > 0f && element.getComputedH() > 0f;
    }
}
