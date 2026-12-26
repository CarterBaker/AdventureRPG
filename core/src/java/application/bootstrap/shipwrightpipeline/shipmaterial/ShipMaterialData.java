package application.bootstrap.shipwrightpipeline.shipmaterial;

import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.DataPackage;

public class ShipMaterialData extends DataPackage {

    /*
     * Immutable material ships are built of, read from its file: the items that are it, weighed, and the one a town
     * sends when it is ordered, what holds it in place, by name, and how much of that to every kilogram, and whether it
     * stands for every surface no material claims. Owned by ShipMaterialHandle.
     */

    // Identity
    private final String materialName;
    private final short materialID;

    // Items
    private final RecipeMaterialStruct recipeMaterialStruct;
    private final ItemDefinitionHandle orderedItemDefinitionHandle;

    // Fastening
    private final String fasteningName;
    private final float fasteningShare;

    // Surfaces
    private final boolean common;

    // Constructor \\

    public ShipMaterialData(
            String materialName,
            short materialID,
            RecipeMaterialStruct recipeMaterialStruct,
            ItemDefinitionHandle orderedItemDefinitionHandle,
            String fasteningName,
            float fasteningShare,
            boolean common) {

        // Identity
        this.materialName = materialName;
        this.materialID = materialID;

        // Items
        this.recipeMaterialStruct = recipeMaterialStruct;
        this.orderedItemDefinitionHandle = orderedItemDefinitionHandle;

        // Fastening
        this.fasteningName = fasteningName;
        this.fasteningShare = fasteningShare;

        // Surfaces
        this.common = common;
    }

    // Accessible \\

    public String getMaterialName() {
        return materialName;
    }

    public short getMaterialID() {
        return materialID;
    }

    public RecipeMaterialStruct getRecipeMaterial() {
        return recipeMaterialStruct;
    }

    public ItemDefinitionHandle getOrderedItem() {
        return orderedItemDefinitionHandle;
    }

    public String getFasteningName() {
        return fasteningName;
    }

    public float getFasteningShare() {
        return fasteningShare;
    }

    public boolean isCommon() {
        return common;
    }
}
