package application.bootstrap.worldpipeline.worlditemmanager;

import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.reputepipeline.repute.PortraitStruct;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstancePaletteHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemOrigin;
import application.bootstrap.worldpipeline.worlditem.WorldItemPaletteHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemPlacementStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Coordinate4Long;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldItemPlacementSystem extends SystemPackage {

    /*
     * Single entry point for placing and removing world items, opening them where they stand, and turning one into
     * another item in its place, as a door swings open or a cannon is loaded. Chunk loads stage item palettes off the
     * main thread, commit them on it as they stand in the world, and push those near enough to be drawn to
     * WorldItemRenderSystem; runtime placement stands an item on a spot WorldItemSpaceSystem resolved, updating the
     * subchunk, chunk palette and renderer together. resolveItemInstance() keeps an item's real contents on its
     * subchunk struct, filling a container found furnished with loot the first time it is needed, whether a construct
     * furnished it or a household came by it and placeFurniture() stood it, or makes it as the world's saves kept it; a
     * thing that shows a coat of arms shows those of whoever holds the land it stands on; every item knows how it came
     * to stand, and the real item made is kept by the world's saves as a player changes it. placeFilling() stands what
     * lies on a household's furniture, unless a player has taken it. placeGood() stands a shop's
     * good, which the shop keeps account of and nobody opens before it is paid for. swingItem() draws a door as it
     * looks open and lets everybody through while it stays the item it was, and shutItem() ends that.
     * composeTransform() is the one CPU-side placement of a world item — its block-space model matrix relative to a
     * chunk, turned exactly as the item shader turns it.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;
    private ItemModelManager itemModelManager;
    private LootTableManager lootTableManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private WorldItemRenderSystem worldItemRenderSystem;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private WorldStreamManager worldStreamManager;
    private SaveManager saveManager;
    private NpcManager npcManager;
    private ShopManager shopManager;
    private KingdomManager kingdomManager;
    private ReputeManager reputeManager;

    // Scratch
    private WorldItemPlacementStruct scratchWorldItemPlacementStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.scratchWorldItemPlacementStruct = new WorldItemPlacementStruct();
    }

    @Override
    protected void get() {

        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.worldItemRenderSystem = get(WorldItemRenderSystem.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.saveManager = get(SaveManager.class);
        this.npcManager = get(NpcManager.class);
        this.shopManager = get(ShopManager.class);
        this.kingdomManager = get(KingdomManager.class);
        this.reputeManager = get(ReputeManager.class);
    }

    // Chunk Load Flow \\

    public void buildChunkInstances(ChunkInstance chunkInstance, long chunkCoordinate) {

        WorldItemInstancePaletteHandle worldItemInstancePaletteHandle =
                chunkInstance.getWorldItemInstancePaletteHandle();

        worldItemInstancePaletteHandle.beginStage();

        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (int i = 0; i < EngineSetting.WORLD_HEIGHT; i++) {
            WorldItemPaletteHandle worldItemPaletteHandle = subChunks[i].getWorldItemPaletteHandle();

            if (worldItemPaletteHandle.isEmpty())
                continue;

            ObjectArrayList<WorldItemStruct> structs = worldItemPaletteHandle.getItems();

            for (int j = 0; j < structs.size(); j++) {
                WorldItemInstance worldItemInstance = buildInstance(structs.get(j), chunkInstance);

                if (worldItemInstance != null)
                    worldItemInstancePaletteHandle.stageItem(worldItemInstance);
            }
        }
    }

    public void pushChunkToRenderer(ChunkInstance chunkInstance, long chunkCoordinate) {
        worldItemRenderSystem.push(chunkCoordinate, chunkInstance.getWorldItemInstancePaletteHandle().getItems());
    }

    public void pullChunkFromRenderer(long chunkCoordinate) {
        worldItemRenderSystem.pull(chunkCoordinate);
    }

    // Runtime Placement \\

    public WorldItemInstance placeItem(WorldItemPlacementStruct worldItemPlacementStruct, ItemInstance itemInstance) {

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        return stand(worldItemPlacementStruct, itemDefinitionHandle, new WorldItemStruct(
                worldItemPlacementStruct.getPackedPosition(),
                itemDefinitionHandle.getItemID(),
                LootSetting.LOOT_TABLE_NONE,
                WorldItemOrigin.PLACED,
                null,
                itemInstance));
    }

    public WorldItemInstance placeFurniture(
            WorldItemPlacementStruct worldItemPlacementStruct,
            ItemDefinitionHandle itemDefinitionHandle,
            short lootTableID) {

        WorldItemStruct worldItemStruct = new WorldItemStruct(
                worldItemPlacementStruct.getPackedPosition(),
                itemDefinitionHandle.getItemID(),
                lootTableID,
                WorldItemOrigin.DERIVED,
                null,
                null);

        saveManager.applyDerivedItem(
                worldStreamManager.getChunkInstance(worldItemPlacementStruct.getChunkCoordinate()), worldItemStruct);

        return stand(worldItemPlacementStruct, itemDefinitionHandle, worldItemStruct);
    }

    public WorldItemInstance placeFilling(
            WorldItemPlacementStruct worldItemPlacementStruct,
            ItemDefinitionHandle itemDefinitionHandle,
            double renewDay) {

        WorldItemStruct worldItemStruct = new WorldItemStruct(
                worldItemPlacementStruct.getPackedPosition(), itemDefinitionHandle.getItemID(), renewDay);
        ChunkInstance chunkInstance =
                worldStreamManager.getChunkInstance(worldItemPlacementStruct.getChunkCoordinate());

        if (saveManager.isItemTaken(chunkInstance, worldItemStruct))
            return null;

        saveManager.applyDerivedItem(chunkInstance, worldItemStruct);

        return stand(worldItemPlacementStruct, itemDefinitionHandle, worldItemStruct);
    }

    public WorldItemInstance placeGood(WorldItemPlacementStruct worldItemPlacementStruct, ItemInstance itemInstance) {

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        return stand(worldItemPlacementStruct, itemDefinitionHandle, new WorldItemStruct(
                worldItemPlacementStruct.getPackedPosition(),
                itemDefinitionHandle.getItemID(),
                LootSetting.LOOT_TABLE_NONE,
                WorldItemOrigin.DERIVED,
                null,
                itemInstance));
    }

    private WorldItemInstance stand(
            WorldItemPlacementStruct worldItemPlacementStruct,
            ItemDefinitionHandle itemDefinitionHandle,
            WorldItemStruct worldItemStruct) {

        long chunkCoordinate = worldItemPlacementStruct.getChunkCoordinate();
        long packedPosition = worldItemPlacementStruct.getPackedPosition();
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);
        int subChunkCoordinate = (Coordinate4Long.unpackY(packedPosition) / EngineSetting.SUB_VOXEL_RESOLUTION)
                / EngineSetting.CHUNK_SIZE;

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkCoordinate);

        subChunkInstance.getWorldItemPaletteHandle().addItem(worldItemStruct);

        WorldItemInstance worldItemInstance = buildInstance(worldItemStruct, chunkInstance, itemDefinitionHandle);

        chunkInstance.getWorldItemInstancePaletteHandle().addItem(worldItemInstance);

        worldItemRenderSystem.addItem(worldItemInstance, chunkCoordinate);

        return worldItemInstance;
    }

    // Runtime Removal \\

    public void removeItem(ChunkInstance chunkInstance, WorldItemInstance worldItemInstance) {

        worldItemRenderSystem.removeItem(worldItemInstance);

        chunkInstance.getWorldItemInstancePaletteHandle().removeItem(worldItemInstance);

        int subY = Coordinate4Long.unpackY(worldItemInstance.getPackedPosition());
        int subChunkCoordinate = (subY / EngineSetting.SUB_VOXEL_RESOLUTION) / EngineSetting.CHUNK_SIZE;
        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkCoordinate);

        removeMatchingStruct(subChunkInstance, worldItemInstance.getPackedPosition(),
                worldItemInstance.getPackedItem());
    }

    // Runtime Replacement \\

    public WorldItemInstance replaceItem(
            WorldItemInstance worldItemInstance,
            ItemDefinitionHandle itemDefinitionHandle) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate());

        if (chunkInstance == null || !fitsInPlace(chunkInstance, worldItemInstance, itemDefinitionHandle))
            return null;

        removeItem(chunkInstance, worldItemInstance);
        scratchWorldItemPlacementStruct.set(
                worldItemInstance.getChunkCoordinate(), worldItemInstance.getPackedPosition());

        return placeItem(scratchWorldItemPlacementStruct, itemManager.createItem(itemDefinitionHandle));
    }

    private boolean fitsInPlace(
            ChunkInstance chunkInstance,
            WorldItemInstance worldItemInstance,
            ItemDefinitionHandle itemDefinitionHandle) {

        long packedPosition = worldItemInstance.getPackedPosition();

        return worldItemSpaceSystem.fits(
                chunkInstance.getWorldHandle(),
                worldItemInstance.getChunkCoordinate(),
                itemDefinitionHandle,
                Coordinate4Long.unpackW(packedPosition),
                Coordinate4Long.unpackX(packedPosition),
                Coordinate4Long.unpackY(packedPosition),
                Coordinate4Long.unpackZ(packedPosition),
                worldItemInstance);
    }

    // Swing \\

    public WorldItemInstance swingItem(WorldItemInstance worldItemInstance) {

        long chunkCoordinate = worldItemInstance.getChunkCoordinate();
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);
        ItemDefinitionHandle itemDefinitionHandle = itemDefinitionManager.getItemHandleFromItemName(
                worldItemInstance.getItemDefinitionHandle().getHandAction().getBecomesItemName());

        if (chunkInstance == null || !fitsInPlace(chunkInstance, worldItemInstance, itemDefinitionHandle))
            return null;

        WorldItemInstance swungWorldItemInstance = buildInstance(
                new WorldItemStruct(
                        worldItemInstance.getPackedPosition(),
                        itemDefinitionHandle.getItemID(),
                        LootSetting.LOOT_TABLE_NONE,
                        WorldItemOrigin.DERIVED,
                        null,
                        null),
                chunkInstance, itemDefinitionHandle);

        worldItemInstance.setAjar(true);
        worldItemRenderSystem.hideItem(worldItemInstance);
        worldItemRenderSystem.addItem(swungWorldItemInstance, chunkCoordinate);

        return swungWorldItemInstance;
    }

    public void shutItem(WorldItemInstance worldItemInstance, WorldItemInstance swungWorldItemInstance) {

        worldItemRenderSystem.removeItem(swungWorldItemInstance);
        worldItemInstance.setAjar(false);
        worldItemRenderSystem.showItem(worldItemInstance);
    }

    // State \\

    public boolean isPlaced(WorldItemInstance worldItemInstance) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate());

        return chunkInstance != null && chunkInstance.getWorldItemInstancePaletteHandle().contains(worldItemInstance);
    }

    // Open \\

    public boolean canOpen(WorldItemInstance worldItemInstance) {
        return worldItemInstance.getItemDefinitionHandle().isContainer()
                && !shopManager.isGood(worldItemInstance)
                && worldItemSpaceSystem.isLidClear(worldItemInstance);
    }

    public boolean opensInRuntime(WorldItemInstance worldItemInstance) {
        return canOpen(worldItemInstance) || worldItemInstance.getItemDefinitionHandle().isStation();
    }

    public void setItemOpen(WorldItemInstance worldItemInstance, boolean open) {

        worldItemSpaceSystem.setOpen(worldItemInstance, open);

        if (open)
            worldItemRenderSystem.hideItem(worldItemInstance);
        else
            worldItemRenderSystem.showItem(worldItemInstance);
    }

    // Transform \\

    public boolean composeTransform(
            WorldItemInstance worldItemInstance,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Matrix4 out) {

        float svr = EngineSetting.SUB_VOXEL_RESOLUTION;
        long packed = worldItemInstance.getPackedPosition();

        for (int offsetZ = -1; offsetZ <= 1; offsetZ++)
            for (int offsetX = -1; offsetX <= 1; offsetX++) {

                long neighbourCoordinate = WorldWrapUtility.wrapAroundWorld(
                        worldHandle, Coordinate2Long.add(chunkCoordinate, offsetX, offsetZ));

                if (neighbourCoordinate != worldItemInstance.getChunkCoordinate())
                    continue;

                itemRotationBufferSystem.composeTransform(
                        offsetX * EngineSetting.CHUNK_SIZE + Coordinate4Long.unpackX(packed) / svr,
                        Coordinate4Long.unpackY(packed) / svr,
                        offsetZ * EngineSetting.CHUNK_SIZE + Coordinate4Long.unpackZ(packed) / svr,
                        Coordinate4Long.unpackW(packed),
                        out);
                return true;
            }

        return false;
    }

    // Contents \\

    public ItemInstance resolveItemInstance(WorldItemInstance worldItemInstance) {

        if (worldItemInstance.hasItemInstance())
            return worldItemInstance.getItemInstance();

        ItemInstance itemInstance = worldItemInstance.getKept() != null
                ? saveManager.restoreItem(worldItemInstance.getKept()) : null;

        if (itemInstance == null) {

            itemInstance = itemManager.createItem(worldItemInstance.getItemDefinitionHandle());
            itemInstance.setLook(worldItemInstance.getLook());

            if (worldItemInstance.getLootTableID() != LootSetting.LOOT_TABLE_NONE)
                lootTableManager.fillContainer(itemInstance, worldItemInstance.getLootTableID(),
                        resolvePlaceSeed(worldItemInstance.getChunkCoordinate(),
                                worldItemInstance.getPackedPosition()));

            npcManager.claimItem(worldItemInstance, itemInstance);
        }

        worldItemInstance.setItemInstance(itemInstance);
        saveManager.recordItemOpened(worldItemInstance);

        return itemInstance;
    }

    private long resolvePlaceSeed(long chunkCoordinate, long packedPosition) {

        long chunkSeed = BiomeFieldUtility.hashCell(
                worldStreamManager.getActiveWorldHandle().getSeed() ^ LootSetting.LOOT_CONTAINER_SALT,
                Coordinate2Long.unpackX(chunkCoordinate),
                Coordinate2Long.unpackY(chunkCoordinate));

        return BiomeFieldUtility.hashCell(chunkSeed, (int) packedPosition,
                (int) (packedPosition >>> WorldSetting.WORLD_ITEM_POSITION_HIGH_SHIFT));
    }

    // Instances \\

    private WorldItemInstance buildInstance(WorldItemStruct worldItemStruct, ChunkInstance chunkInstance) {

        int itemID = worldItemStruct.packedItem & EngineSetting.REGISTRY_ITEM_ID_MASK;

        if (itemID == EngineSetting.REGISTRY_RESERVED_ID)
            return null;

        ItemDefinitionHandle itemDefinitionHandle = itemDefinitionManager.getItemHandleFromItemID(itemID);

        if (itemDefinitionHandle == null)
            return null;

        return buildInstance(worldItemStruct, chunkInstance, itemDefinitionHandle);
    }

    private WorldItemInstance buildInstance(
            WorldItemStruct worldItemStruct,
            ChunkInstance chunkInstance,
            ItemDefinitionHandle itemDefinitionHandle) {

        int SVR = EngineSetting.SUB_VOXEL_RESOLUTION;

        int subX = Coordinate4Long.unpackX(worldItemStruct.packedPosition);
        int subY = Coordinate4Long.unpackY(worldItemStruct.packedPosition);
        int subZ = Coordinate4Long.unpackZ(worldItemStruct.packedPosition);
        int packedBlockCoordinate = Coordinate3Int.pack(subX / SVR, subY / SVR, subZ / SVR);
        WorldItemInstance worldItemInstance = create(WorldItemInstance.class);

        worldItemInstance.constructor(worldItemStruct, itemDefinitionHandle, chunkInstance.getCoordinate(),
                packedBlockCoordinate,
                worldItemStruct.packedPosition, worldItemStruct.packedItem,
                resolveLook(worldItemStruct, itemDefinitionHandle, chunkInstance),
                itemModelManager.getMeshCount(itemDefinitionHandle));
        worldItemSpaceSystem.resolveBounds(worldItemInstance);

        return worldItemInstance;
    }

    private long resolveLook(
            WorldItemStruct worldItemStruct,
            ItemDefinitionHandle itemDefinitionHandle,
            ChunkInstance chunkInstance) {

        if (!itemDefinitionHandle.hasItemPattern())
            return ItemSetting.ITEM_LOOK_DEFAULT;

        if (worldItemStruct.itemInstance != null)
            return worldItemStruct.itemInstance.getLook();

        if (worldItemStruct.kept != null)
            return saveManager.restoreLook(worldItemStruct.kept, itemDefinitionHandle);

        if (itemDefinitionHandle.getItemPatternHandle().showsPortrait())
            return resolvePortrait(itemDefinitionHandle.getItemPatternHandle(), chunkInstance);

        long look = itemDefinitionHandle.getItemPatternHandle().rollLook(
                resolvePlaceSeed(chunkInstance.getCoordinate(), worldItemStruct.packedPosition),
                ProgressionSetting.TIER_NONE);

        return itemDefinitionHandle.getItemPatternHandle().showsArms()
                ? itemDefinitionHandle.getItemPatternHandle().showArms(look, kingdomManager.findArms(chunkInstance))
                : look;
    }

    private long resolvePortrait(ItemPatternHandle itemPatternHandle, ChunkInstance chunkInstance) {

        PortraitStruct portraitStruct = reputeManager.findWanted(
                chunkInstance.getWorldHandle(),
                (Coordinate2Long.unpackX(chunkInstance.getCoordinate()) + EngineSetting.HALF_DOUBLE)
                        * EngineSetting.CHUNK_SIZE,
                (Coordinate2Long.unpackY(chunkInstance.getCoordinate()) + EngineSetting.HALF_DOUBLE)
                        * EngineSetting.CHUNK_SIZE);

        return portraitStruct != null
                ? itemPatternHandle.showPortrait(ItemSetting.ITEM_LOOK_DEFAULT, portraitStruct)
                : ItemSetting.ITEM_LOOK_DEFAULT;
    }

    // Utility \\

    private void removeMatchingStruct(
            SubChunkInstance subChunkInstance,
            long packedPosition,
            int packedItem) {

        WorldItemPaletteHandle worldItemPaletteHandle = subChunkInstance.getWorldItemPaletteHandle();
        ObjectArrayList<WorldItemStruct> structs = worldItemPaletteHandle.getItems();

        for (int i = 0; i < structs.size(); i++) {
            WorldItemStruct worldItemStruct = structs.get(i);

            if (worldItemStruct.packedPosition == packedPosition && worldItemStruct.packedItem == packedItem) {
                worldItemPaletteHandle.removeItem(worldItemStruct);
                return;
            }
        }
    }
}