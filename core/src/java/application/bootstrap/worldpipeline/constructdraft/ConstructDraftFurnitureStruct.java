package application.bootstrap.worldpipeline.constructdraft;

import engine.root.StructPackage;

public class ConstructDraftFurnitureStruct extends StructPackage {

    /*
     * One piece of furniture set down on a storey: the furnishing table it
     * is drawn from, the packed cell it stands on, its quarter turn, the
     * chance it is there and the loot its containers hold. Never changed
     * once made, so copies of a blueprint share it.
     */

    // Furniture
    private final String furnishingName;
    private final int cell;
    private final int spin;
    private final float chance;
    private final String lootName;

    // Constructor \\

    public ConstructDraftFurnitureStruct(String furnishingName, int cell, int spin, float chance, String lootName) {

        this.furnishingName = furnishingName;
        this.cell = cell;
        this.spin = spin;
        this.chance = chance;
        this.lootName = lootName;
    }

    // Accessible \\

    public String getFurnishingName() {
        return furnishingName;
    }

    public int getCell() {
        return cell;
    }

    public int getSpin() {
        return spin;
    }

    public float getChance() {
        return chance;
    }

    public String getLootName() {
        return lootName;
    }
}
