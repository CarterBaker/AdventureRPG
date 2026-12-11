package application.bootstrap.worldpipeline.worlditem;

import application.bootstrap.itempipeline.item.ItemInstance;
import engine.root.StructPackage;
import engine.util.arpg.ArpgObjectStruct;

public class WorldItemStruct extends StructPackage {

    /*
     * Persistent record of one placed item in a subchunk: its packed sub-voxel
     * position and rotation, packed item ID, the loot table a container found
     * here is filled from, how it came to stand there, the real item as the
     * world's saves kept it (none when they keep nothing of it), and the real
     * item standing there once one is needed, made from what was kept, else
     * filled from the loot table.
     */

    public long packedPosition; // chunk-local sub-voxel XYZ + rotation via Coordinate4Long
    public int packedItem; // item ID + metadata
    public short lootTableID; // the loot table its contents are drawn from, LOOT_TABLE_NONE when it comes empty
    public WorldItemOrigin origin; // how it came to stand here
    public ArpgObjectStruct kept; // the real item as the world's saves kept it, null when they keep nothing of it
    public ItemInstance itemInstance; // the real item standing here, null until one is needed

    // Generated where it stands, nothing of it kept
    public WorldItemStruct(long packedPosition, int packedItem, short lootTableID, ItemInstance itemInstance) {
        this(packedPosition, packedItem, lootTableID, WorldItemOrigin.GENERATED, null, itemInstance);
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
    }
}
