package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.savepipeline.savemanager.SaveManager;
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
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector3;

class ItemBranch extends BranchPackage {

    /*
     * World item placement and pickup for PlacementManager. Placement sets
     * the main-hand item against the face the ray met — a block's, a
     * sub-block's or another item's, containers included — oriented by the
     * camera, one at a time from a stack, and leaves it in hand when no spot
     * by that face is free; pickup hands the world item's real item, contents
     * included, to the entity as the item it is carried as, and removes it
     * from the world only once it fits, a thing a household kept taken from
     * it as NpcManager hears; both are kept in the world's saves. Its preview resolves the very spot
     * placing would, so the ghost shown is where the item goes, or where it
     * was refused.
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

    // Cues
    private int pickUpCueID;
    private int setDownCueID;

    // Settings
    private int chunkSize;
    private int subVoxelResolution;
    private int subVoxelsPerSubBlock;

    // Scratch
    private WorldItemPlacementStruct placementStruct;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.subVoxelResolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.subVoxelsPerSubBlock = subVoxelResolution / EngineSetting.SUB_BLOCK_DIVISIONS;

        // Scratch
        this.placementStruct = new WorldItemPlacementStruct();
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
    }

    @Override
    protected void awake() {

        // Cues
        this.pickUpCueID = soundCueManager.getCueIDFromCueName(EngineSetting.SOUND_CUE_PICK_UP);
        this.setDownCueID = soundCueManager.getCueIDFromCueName(EngineSetting.SOUND_CUE_SET_DOWN);
    }

    // Place \\

    boolean place(EntityInstance entity, Vector3 direction, BlockCastStruct castStruct) {
        return resolveOnBlock(entity, direction, castStruct) && setDown(entity);
    }

    boolean placeOnItem(EntityInstance entity, Vector3 direction, WorldItemCastStruct itemCastStruct) {
        return resolveOnItem(entity, direction, itemCastStruct) && setDown(entity);
    }

    // The ghost of the main-hand item where place() would set it against the face a block cast struck, green where
    // it fits and red at the spot by that face where it does not
    void previewOnBlock(
            EntityInstance entity,
            Vector3 direction,
            BlockCastStruct castStruct,
            PlacementPreviewStruct out) {
        writePreview(entity, resolveOnBlock(entity, direction, castStruct), out);
    }

    // The ghost of the main-hand item where placeOnItem() would set it against the item an item cast struck
    void previewOnItem(
            EntityInstance entity,
            Vector3 direction,
            WorldItemCastStruct itemCastStruct,
            PlacementPreviewStruct out) {
        writePreview(entity, resolveOnItem(entity, direction, itemCastStruct), out);
    }

    private void writePreview(EntityInstance entity, boolean valid, PlacementPreviewStruct out) {
        out.setItem(
                valid,
                entity.getInventoryHandle().getMainHand().getItemDefinitionHandle(),
                placementStruct.getChunkCoordinate(),
                placementStruct.getPackedPosition());
    }

    private boolean resolveOnBlock(EntityInstance entity, Vector3 direction, BlockCastStruct castStruct) {

        Direction3Vector hitFace = castStruct.getHitFace();
        int hitOctant = castStruct.getHitOctant();
        int cellY = castStruct.getSubChunkY() * chunkSize + castStruct.getBlockY();

        return resolveSpot(
                entity,
                direction,
                castStruct.getChunkCoordinate(),
                resolveAnchor(castStruct.getBlockX(), SubBlockUtility.getOctantX(hitOctant),
                        castStruct.getHitSubX(), hitFace.x),
                resolveAnchor(cellY, SubBlockUtility.getOctantY(hitOctant),
                        castStruct.getHitSubY(), hitFace.y),
                resolveAnchor(castStruct.getBlockZ(), SubBlockUtility.getOctantZ(hitOctant),
                        castStruct.getHitSubZ(), hitFace.z),
                hitFace);
    }

    private boolean resolveOnItem(EntityInstance entity, Vector3 direction, WorldItemCastStruct itemCastStruct) {
        return resolveSpot(
                entity,
                direction,
                itemCastStruct.getChunkCoordinate(),
                itemCastStruct.getAnchorX(),
                itemCastStruct.getAnchorY(),
                itemCastStruct.getAnchorZ(),
                itemCastStruct.getHitFace());
    }

    // The spot the main-hand item would take by a face, turned by the camera, written to the placement scratch —
    // false where the world has none, the scratch then holding the spot it was refused
    private boolean resolveSpot(
            EntityInstance entity,
            Vector3 direction,
            long frameChunk,
            int anchorX,
            int anchorY,
            int anchorZ,
            Direction3Vector hitFace) {

        InventoryHandle inventoryHandle = entity.getInventoryHandle();

        if (!inventoryHandle.hasMainHand())
            return false;

        return worldItemSpaceSystem.resolvePlacement(
                entity.getWorldHandle(),
                frameChunk,
                inventoryHandle.getMainHand().getItemDefinitionHandle(),
                itemRotationBufferSystem.resolvePlacementOrientation(hitFace, direction),
                anchorX,
                anchorY,
                anchorZ,
                hitFace,
                placementStruct);
    }

    // One item leaves the main hand for the spot resolved
    private boolean setDown(EntityInstance entity) {

        saveManager.recordItemPlaced(worldItemPlacementSystem.placeItem(
                placementStruct, entity.getInventoryHandle().takeOne(EquipmentSlot.MAIN_HAND)));
        soundCueManager.playCueAt(setDownCueID, entity.getWorldHandle(), entity.getWorldPositionStruct());

        return true;
    }

    // The sub-voxel just outside the hit sub-block's face along that face's axis, or the hit sub-voxel across it
    private int resolveAnchor(int cell, int octantAxis, int hitSub, int faceComponent) {

        int cellStart = cell * subVoxelResolution;

        if (faceComponent > 0)
            return cellStart + (octantAxis + 1) * subVoxelsPerSubBlock;

        if (faceComponent < 0)
            return cellStart + octantAxis * subVoxelsPerSubBlock - 1;

        return cellStart + hitSub;
    }

    // Pick Up \\

    boolean pickUp(EntityInstance entity, WorldItemInstance worldItemInstance) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate());

        if (chunk == null)
            return false;

        ItemInstance itemInstance = itemManager.toCarried(
                worldItemPlacementSystem.resolveItemInstance(worldItemInstance));

        if (!entity.getInventoryHandle().give(itemInstance))
            return false;

        worldItemPlacementSystem.removeItem(chunk, worldItemInstance);
        saveManager.recordItemTaken(worldItemInstance);
        npcManager.takePossession(worldItemInstance);
        soundCueManager.playCueAt(pickUpCueID, entity.getWorldHandle(), entity.getWorldPositionStruct());

        return true;
    }
}
