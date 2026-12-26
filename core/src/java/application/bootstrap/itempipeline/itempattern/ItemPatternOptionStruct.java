package application.bootstrap.itempipeline.itempattern;

import engine.root.StructPackage;

public class ItemPatternOptionStruct extends StructPackage {

    /*
     * One option of an item pattern's choice: the resource it stands for, a part's mesh or a finish's texture, how
     * likely it is against the others open to the same piece of gear, and the lowest and highest gear tier it is
     * open to.
     */

    // Identity
    private final String resourceName;

    // Roll
    private final float weight;
    private final short lowestTierID;
    private final short highestTierID;

    // Constructor \\

    public ItemPatternOptionStruct(String resourceName, float weight, short lowestTierID, short highestTierID) {

        // Identity
        this.resourceName = resourceName;

        // Roll
        this.weight = weight;
        this.lowestTierID = lowestTierID;
        this.highestTierID = highestTierID;
    }

    // Accessible \\

    public String getResourceName() {
        return resourceName;
    }

    public short getLowestTierID() {
        return lowestTierID;
    }

    public float getWeight(short tierID) {
        return tierID >= lowestTierID && tierID <= highestTierID ? weight : 0f;
    }
}
