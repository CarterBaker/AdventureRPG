package application.bootstrap.worldpipeline.worlditem;

import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.lootpipeline.LootSetting;
import engine.root.StructPackage;
import engine.util.arpg.ArpgObjectStruct;

public class WorldItemStruct extends StructPackage {

    /*
     * Persistent record of one placed item in a subchunk: its packed sub-voxel
     * position and rotation, packed item ID, the loot table a container found
     * here is filled from, how it came to stand there, the real item as the
     * world's saves kept it (none when they keep nothing of it), and the real
     * item standing there once one is needed, made from what was kept, else
     * filled from the loot table. What a filling laid for a while only has the
     * day another thing takes its place; everything else lies there for good.
     */

    // Packed
    public long packedPosition;
    public int packedItem;
    public short lootTableID;
    public WorldItemOrigin origin;
    public ArpgObjectStruct kept;
    public ItemInstance itemInstance;
    public double renewDay;

    // Constructor \\

    public WorldItemStruct(long packedPosition, int packedItem, short lootTableID, ItemInstance itemInstance) {
        this(packedPosition, packedItem, lootTableID, WorldItemOrigin.GENERATED, null, itemInstance);
    }

    public WorldItemStruct(long packedPosition, int packedItem, double renewDay) {

        this(packedPosition, packedItem, LootSetting.LOOT_TABLE_NONE, null);

        this.renewDay = renewDay;
    }

    public WorldItemStruct(
            long packedPosition,
            int packedItem,
            short lootTableID,
            WorldItemOrigin origin,
            ArpgObjectStruct kept,
            ItemInstance itemInstance) {

        this.packedPosition = packedPosition;
        this.packedItem = packedItem;
        this.lootTableID = lootTableID;
        this.origin = origin;
        this.kept = kept;
        this.itemInstance = itemInstance;
        this.renewDay = Double.POSITIVE_INFINITY;
    }
}
