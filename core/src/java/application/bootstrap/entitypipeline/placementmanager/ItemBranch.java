package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.worlditem.WorldItemCastStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemPlacementStruct;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate4Long;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector3;

class ItemBranch extends BranchPackage {

    /*
     * World item placement and pickup for PlacementManager. Placement sets
     * the main-hand item against the face the ray met — a block's, a
     * sub-block's or another item's, containers included — oriented by the
     * camera, one at a time from a stack, and leaves it in hand when no spot
     * by that face is free; a thing with a spine
     * stands on end on a shelf's board, or beside one that does; pickup hands the world item's real item, contents
     * included, to the entity as the item it is carried as, and removes it
     * from the world only once it fits and nothing stands on it, a thing a household kept taken from
     * it as NpcManager hears, and a shop's good taken off its shelf as
     * ShopManager does, who also hears what is set down in a shop; both are
     * kept in the world's saves. Its preview resolves the very spot placing
     * would, so the ghost shown is where the item goes, or where it was
     * refused.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private ItemManager itemManager;
    private SoundCueManager soundCueManager;
    private NpcManager npcManager;
    private SaveManager saveManager;
    private ShopManager shopManager;

    // Cues
    private int pickUpCueID;
    private int setDownCueID;

    // Settings
    private int chunkSize;
    private int subVoxelResolution;
    private int subVoxelsPerSubBlock;

    // Scratch
    private WorldItemPlacementStruct worldItemPlacementStruct;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.subVoxelResolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.subVoxelsPerSubBlock = subVoxelResolution / EngineSetting.SUB_BLOCK_DIVISIONS;

        // Scratch
        this.worldItemPlacementStruct = new WorldItemPlacementStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.itemManager = get(ItemManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.npcManager = get(NpcManager.class);
        this.saveManager = get(SaveManager.class);
        this.shopManager = get(ShopManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.pickUpCueID = soundCueManager.getCueIDFromCueName(SoundSetting.SOUND_CUE_PICK_UP);
        this.setDownCueID = soundCueManager.getCueIDFromCueName(SoundSetting.SOUND_CUE_SET_DOWN);
    }

    // Place \\

    boolean place(EntityInstance entityInstance, Vector3 direction, BlockCastStruct blockCastStruct) {
        return resolveOnBlock(entityInstance, direction, blockCastStruct) && setDown(entityInstance);
    }

    boolean placeOnItem(EntityInstance entityInstance, Vector3 direction, WorldItemCastStruct worldItemCastStruct) {
        return resolveOnItem(entityInstance, direction, worldItemCastStruct) && setDown(entityInstance);
    }

    void previewOnBlock(
            EntityInstance entityInstance,
            Vector3 direction,
            BlockCastStruct blockCastStruct,
            PlacementPreviewStruct placementPreviewStruct) {
        writePreview(entityInstance, resolveOnBlock(entityInstance, direction, blockCastStruct),
                placementPreviewStruct);
    }

    void previewOnItem(
            EntityInstance entityInstance,
            Vector3 direction,
            WorldItemCastStruct worldItemCastStruct,
            PlacementPreviewStruct placementPreviewStruct) {
        writePreview(entityInstance, resolveOnItem(entityInstance, direction, worldItemCastStruct),
                placementPreviewStruct);
    }

    private void writePreview(
            EntityInstance entityInstance,
            boolean valid,
            PlacementPreviewStruct placementPreviewStruct) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        placementPreviewStruct.setItem(
                valid,
                itemInstance.getItemDefinitionHandle(),
                itemInstance.getLook(),
                worldItemPlacementStruct.getChunkCoordinate(),
                worldItemPlacementStruct.getPackedPosition());
    }

    private boolean resolveOnBlock(EntityInstance entityInstance, Vector3 direction, BlockCastStruct blockCastStruct) {

        Direction3Vector hitFace = blockCastStruct.getHitFace();
        int hitOctant = blockCastStruct.getHitOctant();
        int cellY = blockCastStruct.getSubChunkY() * chunkSize + blockCastStruct.getBlockY();

        return resolveSpot(
                entityInstance,
                itemRotationBufferSystem.resolvePlacementOrientation(hitFace, direction),
                blockCastStruct.getChunkCoordinate(),
                resolveAnchor(blockCastStruct.getBlockX(), SubBlockUtility.getOctantX(hitOctant),
                        blockCastStruct.getHitSubX(), hitFace.x),
                resolveAnchor(cellY, SubBlockUtility.getOctantY(hitOctant),
                        blockCastStruct.getHitSubY(), hitFace.y),
                resolveAnchor(blockCastStruct.getBlockZ(), SubBlockUtility.getOctantZ(hitOctant),
                        blockCastStruct.getHitSubZ(), hitFace.z),
                hitFace);
    }

    private boolean resolveOnItem(
            EntityInstance entityInstance,
            Vector3 direction,
            WorldItemCastStruct worldItemCastStruct) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        if (itemInstance != null && itemInstance.getItemDefinitionHandle().isSpined()
                && worldItemSpaceSystem.resolveBoardPlacement(
                        entityInstance.getWorldHandle(), worldItemCastStruct, itemInstance.getItemDefinitionHandle(),
                        worldItemPlacementStruct))
            return true;

        return resolveSpot(
                entityInstance,
                resolveOrientation(itemInstance, direction, worldItemCastStruct),
                worldItemCastStruct.getChunkCoordinate(),
                worldItemCastStruct.getAnchorX(),
                worldItemCastStruct.getAnchorY(),
                worldItemCastStruct.getAnchorZ(),
                worldItemCastStruct.getHitFace());
    }

    private int resolveOrientation(
            ItemInstance itemInstance,
            Vector3 direction,
            WorldItemCastStruct worldItemCastStruct) {

        WorldItemInstance worldItemInstance = worldItemCastStruct.getWorldItemInstance();
        int orientation = Coordinate4Long.unpackW(worldItemInstance.getPackedPosition());

        return itemInstance != null && itemInstance.getItemDefinitionHandle().isSpined()
                && worldItemInstance.getItemDefinitionHandle().isSpined()
                && !itemRotationBufferSystem.isUpright(orientation)
                && worldItemCastStruct.getHitFace() != Direction3Vector.UP
                ? orientation
                : itemRotationBufferSystem.resolvePlacementOrientation(worldItemCastStruct.getHitFace(), direction);
    }

    private boolean resolveSpot(
            EntityInstance entityInstance,
            int orientation,
            long frameChunk,
            int anchorX,
            int anchorY,
            int anchorZ,
            Direction3Vector hitFace) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        if (!inventoryHandle.hasMainHand())
            return false;

        return worldItemSpaceSystem.resolvePlacement(
                entityInstance.getWorldHandle(),
                frameChunk,
                inventoryHandle.getMainHand().getItemDefinitionHandle(),
                orientation,
                anchorX,
                anchorY,
                anchorZ,
                hitFace,
                worldItemPlacementStruct);
    }

    private boolean setDown(EntityInstance entityInstance) {

        WorldItemInstance worldItemInstance = worldItemPlacementSystem.placeItem(
                worldItemPlacementStruct, entityInstance.getInventoryHandle().takeOneFromMainHand());

        saveManager.recordItemPlaced(worldItemInstance);
        shopManager.setDown(entityInstance, worldItemInstance);
        soundCueManager.playCueAt(setDownCueID, entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct());

        return true;
    }

    private int resolveAnchor(int cell, int octantAxis, int hitSub, int faceComponent) {

        int cellStart = cell * subVoxelResolution;

        if (faceComponent > 0)
            return cellStart + (octantAxis + 1) * subVoxelsPerSubBlock;

        if (faceComponent < 0)
            return cellStart + octantAxis * subVoxelsPerSubBlock - 1;

        return cellStart + hitSub;
    }

    // Pick Up \\

    boolean pickUp(EntityInstance entityInstance, WorldItemInstance worldItemInstance) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate());

        if (chunkInstance == null || !worldItemSpaceSystem.isBare(chunkInstance.getWorldHandle(), worldItemInstance))
            return false;

        ItemInstance itemInstance = itemManager.toCarried(
                worldItemPlacementSystem.resolveItemInstance(worldItemInstance));

        if (!entityInstance.getInventoryHandle().give(itemInstance))
            return false;

        worldItemPlacementSystem.removeItem(chunkInstance, worldItemInstance);
        saveManager.recordItemTaken(worldItemInstance);
        npcManager.takePossession(worldItemInstance);
        shopManager.takeGood(worldItemInstance);
        soundCueManager.playCueAt(pickUpCueID, entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct());

        return true;
    }
}
