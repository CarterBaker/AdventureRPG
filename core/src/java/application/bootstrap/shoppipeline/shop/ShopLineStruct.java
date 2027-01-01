package application.bootstrap.shoppipeline.shop;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.StructPackage;
import engine.util.mathematics.extras.WeightedTableUtility;

public class ShopLineStruct extends StructPackage {

    /*
     * One line of a shop's stock: the items it sells, one of them drawn by its weight each time a place of the line is
     * filled, the least and most of them a shop has at once, the chance each one past the least is there, how many go
     * in a stack, and how many days pass before a sold one is replaced.
     */

    // Items
    private final ItemDefinitionHandle[] items;
    private final float[] cumulativeWeights;
    private final int nameSeed;
    private final int stack;

    // Count
    private final int countMin;
    private final int countMax;
    private final float chance;
    private final float days;

    // Constructor \\

    public ShopLineStruct(
            ItemDefinitionHandle[] items,
            float[] cumulativeWeights,
            int nameSeed,
            int stack,
            int countMin,
            int countMax,
            float chance,
            float days) {

        // Items
        this.items = items;
        this.cumulativeWeights = cumulativeWeights;
        this.nameSeed = nameSeed;
        this.stack = stack;

        // Count
        this.countMin = countMin;
        this.countMax = countMax;
        this.chance = chance;
        this.days = days;
    }

    // Accessible \\

    public ItemDefinitionHandle drawItem(float roll) {
        return items[WeightedTableUtility.pick(cumulativeWeights, roll)];
    }

    public boolean sells(ItemDefinitionHandle itemDefinitionHandle) {

        for (int i = 0; i < items.length; i++)
            if (items[i] == itemDefinitionHandle)
                return true;

        return false;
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
