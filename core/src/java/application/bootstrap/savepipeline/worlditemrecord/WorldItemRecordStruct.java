package application.bootstrap.savepipeline.worlditemrecord;

import application.bootstrap.itempipeline.item.ItemInstance;
import engine.root.StructPackage;
import engine.util.arpg.ArpgObjectStruct;

public class WorldItemRecordStruct extends StructPackage {

    /*
     * One item a player changed, as the world's saves keep it: what was done,
     * the chunk and packed sub-voxel place and turn it stands at, both in the
     * chunk's canonical axes, the item by name and by the ID it holds this
     * session, the real item as it was last kept (for an item changed or
     * placed), the day someone takes a placed item by formula, and the real
     * item standing in the world it is kept from while one does, read again
     * every time the saves are written.
     */

    // Kind
    private final WorldItemRecordKind kind;

    // Place
    private final long chunkCoordinate;
    private final long packedPosition;

    // Item
    private final String itemName;
    private final int itemID;
    private ArpgObjectStruct kept;
    private ItemInstance live;

    // Time
    private final double goneDay;

    // Constructor \\

    public WorldItemRecordStruct(
            WorldItemRecordKind kind,
            long chunkCoordinate,
            long packedPosition,
            String itemName,
            int itemID,
            ArpgObjectStruct kept,
            double goneDay) {

        // Kind
        this.kind = kind;

        // Place
        this.chunkCoordinate = chunkCoordinate;
        this.packedPosition = packedPosition;

        // Item
        this.itemName = itemName;
        this.itemID = itemID;
        this.kept = kept;

        // Time
        this.goneDay = goneDay;
    }

    // Management \\

    public void setKept(ArpgObjectStruct kept) {
        this.kept = kept;
    }

    // The real item standing in the world it is kept from, none while none does
    public void setLive(ItemInstance live) {
        this.live = live;
    }

    // Accessible \\

    public WorldItemRecordKind getKind() {
        return kind;
    }

    public long getChunkCoordinate() {
        return chunkCoordinate;
    }

    public long getPackedPosition() {
        return packedPosition;
    }

    public String getItemName() {
        return itemName;
    }

    public int getItemID() {
        return itemID;
    }

    // The real item as it was last kept, none for an item taken
    public ArpgObjectStruct getKept() {
        return kept;
    }

    public ItemInstance getLive() {
        return live;
    }

    // The day someone takes a placed item by formula, POSITIVE_INFINITY for none
    public double getGoneDay() {
        return goneDay;
    }

    // True when it is kept of an item at a place
    public boolean isOf(long packedPosition, int itemID) {
        return this.packedPosition == packedPosition && this.itemID == itemID;
    }
}
