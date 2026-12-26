package application.bootstrap.craftingpipeline.recipe;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;

public class RecipeMaterialStruct extends StructPackage {

    /*
     * One material a recipe takes for each time it is made: the items that are it, by name or by the file they are
     * listed in, or the atom whose ore it is, and how much of it, so many of them or so many kilograms, an ore giving
     * only what it holds of its atom. Shown to a being as one of them under its own label. What each item is worth
     * toward it is worked out once and kept.
     */

    // Items
    private final String[] itemNames;
    private final short oreAtomID;

    // Amount
    private final boolean weighed;
    private final float amount;

    // Shown
    private final ItemDefinitionHandle shownItemDefinitionHandle;
    private final String label;

    // Worth
    private final Int2FloatOpenHashMap itemID2Worth;

    // Constructor \\

    public RecipeMaterialStruct(
            String[] itemNames,
            short oreAtomID,
            boolean weighed,
            float amount,
            ItemDefinitionHandle shownItemDefinitionHandle,
            String label) {

        // Items
        this.itemNames = itemNames;
        this.oreAtomID = oreAtomID;

        // Amount
        this.weighed = weighed;
        this.amount = amount;

        // Shown
        this.shownItemDefinitionHandle = shownItemDefinitionHandle;
        this.label = label;

        // Worth
        this.itemID2Worth = new Int2FloatOpenHashMap();
    }

    // Accessible \\

    public boolean names(ItemDefinitionHandle itemDefinitionHandle) {

        String definitionName = ItemRegistryUtility.toDefinitionName(itemDefinitionHandle.getItemName());

        for (String itemName : itemNames)
            if (itemDefinitionHandle.getItemName().equals(itemName) || definitionName.equals(itemName))
                return true;

        return false;
    }

    public short getOreAtomID() {
        return oreAtomID;
    }

    public boolean isWeighed() {
        return weighed;
    }

    public float getAmount() {
        return amount;
    }

    public ItemDefinitionHandle getShownItem() {
        return shownItemDefinitionHandle;
    }

    public String getLabel() {
        return label;
    }

    public Int2FloatOpenHashMap getWorths() {
        return itemID2Worth;
    }
}
