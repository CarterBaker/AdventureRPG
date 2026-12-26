package application.bootstrap.shoppipeline.shop;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.StructPackage;

public class ShopLineStruct extends StructPackage {

    /*
     * One line of a shop's stock: the item it sells, the least and most of it a shop has at once, the chance each one
     * past the least is there, how many go in a stack, and how many days pass before a sold one is replaced.
     */

    // Item
    private final ItemDefinitionHandle itemDefinitionHandle;
    private final int nameSeed;
    private final int stack;

    // Count
    private final int countMin;
    private final int countMax;
    private final float chance;
    private final float days;

    // Constructor \\

    public ShopLineStruct(
            ItemDefinitionHandle itemDefinitionHandle,
            int nameSeed,
            int stack,
            int countMin,
            int countMax,
            float chance,
            float days) {

        // Item
        this.itemDefinitionHandle = itemDefinitionHandle;
        this.nameSeed = nameSeed;
        this.stack = stack;

        // Count
        this.countMin = countMin;
        this.countMax = countMax;
        this.chance = chance;
        this.days = days;
    }

    // Accessible \\

    public ItemDefinitionHandle getItemDefinitionHandle() {
        return itemDefinitionHandle;
    }

    public int getNameSeed() {
        return nameSeed;
    }

    public int getStack() {
        return stack;
    }

    public int getCountMin() {
        return countMin;
    }

    public int getCountMax() {
        return countMax;
    }

    public float getChance() {
        return chance;
    }

    public float getDays() {
        return days;
    }
}
