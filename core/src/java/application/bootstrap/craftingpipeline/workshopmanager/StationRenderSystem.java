package application.bootstrap.craftingpipeline.workshopmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.itempipeline.util.InventoryViewUtility;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StationRenderSystem extends SystemPackage {

    /*
     * Draws what lies on the workshop stations around this window's player into the world, with whatever is being made
     * there glowing as hot as it is, and has WorkshopManager look after those stations every frame. A station with
     * nothing on it costs nothing.
     */

    // Internal
    private WorkshopManager workshopManager;
    private PlayerManager playerManager;
    private ClockManager clockManager;
    private ItemModelManager itemModelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private TextureManager textureManager;
    private WorldSystem worldSystem;

    // Resources
    private int itemMaterialID;
    private int heatedMaterialID;

    // Texture
    private TextureTileSetStruct shownTextureTileSetStruct;
    private TextureTileSetStruct scratchTextureTileSetStruct;
    private int textureUser;

    // Scratch
    private Matrix4 containerMatrix;
    private Matrix4 transform;
    private Matrix4 transformScratch;

    // Internal \\

    @Override
    protected void create() {

        // Texture
        this.shownTextureTileSetStruct = new TextureTileSetStruct();
        this.scratchTextureTileSetStruct = new TextureTileSetStruct();
        this.textureUser = EngineSetting.INDEX_NOT_FOUND;

        // Scratch
        this.containerMatrix = new Matrix4();
        this.transform = new Matrix4();
        this.transformScratch = new Matrix4();
    }

    @Override
    protected void get() {

        // Internal
        this.workshopManager = get(WorkshopManager.class);
        this.playerManager = get(PlayerManager.class);
        this.clockManager = get(ClockManager.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.textureManager = get(TextureManager.class);
        this.worldSystem = get(WorldSystem.class);
    }

    @Override
    protected void awake() {

        // Resources
        this.itemMaterialID = materialManager.getMaterialIDFromMaterialName(ItemSetting.EQUIPMENT_ITEM_MATERIAL);
        this.heatedMaterialID = materialManager.getMaterialIDFromMaterialName(CraftingSetting.HEATED_ITEM_MATERIAL);
    }

    @Override
    protected void update() {
        if (isShown())
            workshopManager.tend(getPlayer(), internal.getDeltaTime());
    }

    // Render \\

    @Override
    protected void render() {

        scratchTextureTileSetStruct.clear();

        if (isShown())
            pushStations(getPlayer());

        this.textureUser = textureManager.syncScreenTextureUser(
                textureUser, shownTextureTileSetStruct, scratchTextureTileSetStruct);
    }

    private void pushStations(EntityInstance playerEntityInstance) {

        ObjectArrayList<StationStruct> stations = workshopManager.getStations();

        for (int i = 0; i < stations.size(); i++) {

            ItemInstance itemInstance = workshopManager.findItem(stations.get(i));

            if (itemInstance != null && !itemInstance.getContainerInstance().isEmpty()
                    && workshopManager.place(playerEntityInstance, stations.get(i)))
                pushContents(stations.get(i), itemInstance);
        }
    }

    private void pushContents(StationStruct stationStruct, ItemInstance stationItemInstance) {

        ObjectArrayList<ContainerSlotStruct> slots = stationItemInstance.getContainerInstance().getSlots();

        InventoryViewUtility.composeWorldContainerMatrix(
                stationStruct.getTransform(), stationItemInstance.getItemDefinitionHandle(), containerMatrix);

        for (int i = 0; i < slots.size(); i++) {

            ContainerSlotStruct containerSlotStruct = slots.get(i);
            ItemInstance itemInstance = containerSlotStruct.getItemInstance();

            InventoryViewUtility.composeItemMatrix(
                    containerMatrix, itemInstance.getItemDefinitionHandle().getShape(), containerSlotStruct.getX(),
                    containerSlotStruct.getY(), containerSlotStruct.getZ(), containerSlotStruct.getRotation(),
                    transform, transformScratch);
            pushItem(itemInstance, WorkshopManager.resolveHeat(
                    stationItemInstance, itemInstance, clockManager.getElapsedMillis()));
        }
    }

    private void pushItem(ItemInstance itemInstance, float heat) {

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        itemModelManager.collectTiles(itemDefinitionHandle, itemInstance.getLook(), scratchTextureTileSetStruct);

        for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++) {

            ModelInstance modelInstance = itemModelManager.acquireModel(
                    itemDefinitionHandle, itemInstance.getLook(), mesh, heat > 0f ? heatedMaterialID : itemMaterialID);

            modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, transform);

            if (heat > 0f)
                modelInstance.getMaterial().setUniform(CraftingSetting.UNIFORM_HEAT, heat);

            renderManager.pushRenderCall(modelInstance, worldSystem.getWorldFbo(), ItemSetting.EQUIPMENT_RENDER_DEPTH,
                    context.getWindow());
        }
    }

    // Utility \\

    private boolean isShown() {
        return playerManager.hasPlayerForWindow(context.getWindow().getWindowID())
                && !playerManager.isMenuViewForWindow(context.getWindow().getWindowID());
    }

    private EntityInstance getPlayer() {
        return playerManager.getPlayerForWindow(context.getWindow().getWindowID());
    }
}
