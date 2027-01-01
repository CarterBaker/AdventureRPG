package application.bootstrap.worldpipeline.worlditem;

import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.InstancePackage;
import engine.util.arpg.ArpgObjectStruct;

public class WorldItemInstance extends InstancePackage {

    /*
     * One placed world item at runtime: its definition, chunk, block and packed
     * sub-voxel position, the rough box around every cell its turned shape
     * claims, the look it is drawn with, and, for each mesh it is drawn as,
     * the composite buffer it lies in and its slot there. A door stands ajar
     * while somebody goes through it, and then stops nobody. The
     * WorldItemStruct it was built from keeps the real item, and the loot
     * table it is filled from when it is first needed, across palette
     * rebuilds.
     */

    // Item
    private WorldItemStruct worldItemStruct;

    // Packed
    private ItemDefinitionHandle itemDefinitionHandle;
    private long chunkCoordinate;
    private int packedBlockCoordinate;
    private long packedPosition;
    private int packedItem;

    // Render Slots
    private long look;
    private WorldItemCompositeInstance[] composites;
    private int[] slots;
    private boolean drawn;
    private boolean ajar;

    // Bounds
    private int minX;
    private int minY;
    private int minZ;
    private int maxX;
    private int maxY;
    private int maxZ;

    // Query
    private int queryStamp;

    // Constructor \\

    public void constructor(
            WorldItemStruct worldItemStruct,
            ItemDefinitionHandle itemDefinitionHandle,
            long chunkCoordinate,
            int packedBlockCoordinate,
            long packedPosition,
            int packedItem,
            long look,
            int meshCount) {

        this.worldItemStruct = worldItemStruct;
        this.itemDefinitionHandle = itemDefinitionHandle;
        this.chunkCoordinate = chunkCoordinate;
        this.packedBlockCoordinate = packedBlockCoordinate;
        this.packedPosition = packedPosition;
        this.packedItem = packedItem;
        this.look = look;
        this.composites = new WorldItemCompositeInstance[meshCount];
        this.slots = new int[meshCount];
        this.drawn = false;
        this.ajar = false;
    }

    // Accessible \\

    public boolean hasItemInstance() {
        return worldItemStruct.itemInstance != null;
    }

    public ItemInstance getItemInstance() {
        return worldItemStruct.itemInstance;
    }

    public void setItemInstance(ItemInstance itemInstance) {
        worldItemStruct.itemInstance = itemInstance;
    }

    public WorldItemOrigin getOrigin() {
        return worldItemStruct.origin;
    }

    public void setOrigin(WorldItemOrigin origin) {
        worldItemStruct.origin = origin;
    }

    public ArpgObjectStruct getKept() {
        return worldItemStruct.kept;
    }

    public void setKept(ArpgObjectStruct kept) {
        worldItemStruct.kept = kept;
    }

    public double getRenewDay() {
        return worldItemStruct.renewDay;
    }

    public short getLootTableID() {
        return worldItemStruct.lootTableID;
    }

    public ItemDefinitionHandle getItemDefinitionHandle() {
        return itemDefinitionHandle;
    }

    public long getChunkCoordinate() {
        return chunkCoordinate;
    }

    public int getPackedBlockCoordinate() {
        return packedBlockCoordinate;
    }

    public long getPackedPosition() {
        return packedPosition;
    }

    public int getPackedItem() {
        return packedItem;
    }

    public long getLook() {
        return look;
    }

    public int getMeshCount() {
        return slots.length;
    }

    public WorldItemCompositeInstance getComposite(int meshIndex) {
        return composites[meshIndex];
    }

    public void setComposite(int meshIndex, WorldItemCompositeInstance worldItemCompositeInstance) {
        composites[meshIndex] = worldItemCompositeInstance;
    }

    public int getSlot(int meshIndex) {
        return slots[meshIndex];
    }

    public void setSlot(int meshIndex, int slot) {
        slots[meshIndex] = slot;
    }

    public boolean isDrawn() {
        return drawn;
    }

    public void setDrawn(boolean drawn) {
        this.drawn = drawn;
    }

    public boolean isAjar() {
        return ajar;
    }

    public void setAjar(boolean ajar) {
        this.ajar = ajar;
    }

    public void setBounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
    }

    public int getMinX() {
        return minX;
    }

    public int getMinY() {
        return minY;
    }

    public int getMinZ() {
        return minZ;
    }

    public int getMaxX() {
        return maxX;
    }

    public int getMaxY() {
        return maxY;
    }

    public int getMaxZ() {
        return maxZ;
    }

    public boolean visit(int stamp) {

        if (queryStamp == stamp)
            return false;

        queryStamp = stamp;

        return true;
    }
}