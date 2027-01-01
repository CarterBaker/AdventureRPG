package application.bootstrap.itempipeline.itempattern;

import engine.root.StructPackage;

public class ItemPatternOptionStruct extends StructPackage {

    /*
     * One option of an item pattern's choice: the resource it stands for, a part's mesh or a finish's texture with its
     * tile, how likely it is against the others open to the same piece of gear, the lowest and highest gear tier it is
     * open to, and what it is called in a coat of arms, empty where it shows none.
     */

    // Identity
    private final String resourceName;
    private final int tile;

    // Arms
    private final String shownName;

    // Roll
    private final float weight;
    private final short lowestTierID;
    private final short highestTierID;

    // Constructor \\

    public ItemPatternOptionStruct(
            String resourceName,
            int tile,
            String shownName,
            float weight,
            short lowestTierID,
            short highestTierID) {

        // Identity
        this.resourceName = resourceName;
        this.tile = tile;

        // Arms
        this.shownName = shownName;

        // Roll
        this.weight = weight;
        this.lowestTierID = lowestTierID;
        this.highestTierID = highestTierID;
    }

    // Accessible \\

    public String getResourceName() {
        return resourceName;
    }

    public int getTile() {
        return tile;
    }

    public String getShownName() {
        return shownName;
    }

    public short getLowestTierID() {
        return lowestTierID;
    }

    public float getWeight(short tierID) {
        return tierID >= lowestTierID && tierID <= highestTierID ? weight : 0f;
    }
}
