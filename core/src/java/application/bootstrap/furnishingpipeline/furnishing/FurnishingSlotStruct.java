package application.bootstrap.furnishingpipeline.furnishing;

import application.bootstrap.lootpipeline.LootSetting;
import engine.root.StructPackage;

public class FurnishingSlotStruct extends StructPackage {

    /*
     * One place an owner comes furnished: the furnishing table that may stand there, by name and resolved ID, the
     * corner of the chosen item's model grid in its owner's sub-voxels, its packed orientation, the chance the place is
     * furnished at all, and the loot table a container standing there is found filled from, by name and resolved ID,
     * and the filling the generated world lays on what stands there. A vehicle and a construct list their places alike
     * and draw one item from the table for each place furnished.
     */

    // Table
    private final String furnishingName;
    private final short furnishingID;

    // Placement
    private final int cornerX;
    private final int cornerY;
    private final int cornerZ;
    private final int orientation;

    // Chance
    private final float chance;

    // Loot
    private final String lootTableName;
    private final short lootTableID;

    // Filling
    private final short fillingID;

    // Constructor \\

    public FurnishingSlotStruct(
            String furnishingName,
            short furnishingID,
            int cornerX,
            int cornerY,
            int cornerZ,
            int orientation,
            float chance,
            String lootTableName,
            short lootTableID,
            short fillingID) {

        // Table
        this.furnishingName = furnishingName;
        this.furnishingID = furnishingID;

        // Placement
        this.cornerX = cornerX;
        this.cornerY = cornerY;
        this.cornerZ = cornerZ;
        this.orientation = orientation;

        // Chance
        this.chance = chance;

        // Loot
        this.lootTableName = lootTableName;
        this.lootTableID = lootTableID;

        // Filling
        this.fillingID = fillingID;
    }

    // Accessible \\

    public String getFurnishingName() {
        return furnishingName;
    }

    public short getFurnishingID() {
        return furnishingID;
    }

    public int getCornerX() {
        return cornerX;
    }

    public int getCornerY() {
        return cornerY;
    }

    public int getCornerZ() {
        return cornerZ;
    }

    public int getOrientation() {
        return orientation;
    }

    public float getChance() {
        return chance;
    }

    public short getLootTableID() {
        return lootTableID;
    }

    public short getFillingID() {
        return fillingID;
    }

    public boolean hasLoot() {
        return lootTableID != LootSetting.LOOT_TABLE_NONE;
    }
}
