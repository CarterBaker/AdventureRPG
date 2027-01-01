package application.bootstrap.craftingpipeline.buildmaterial;

import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.DataPackage;

public class BuildMaterialData extends DataPackage {

    /*
     * Immutable material ships and houses are built of, read from its file: the items that are it, weighed, and the
     * one a town sends when it is ordered, what holds it in place, by name, and how much of that to every kilogram,
     * whether it stands for every surface of a ship no material claims, how much of it a block of a house takes, and
     * whether every block no material claims is made of it. Owned by BuildMaterialHandle.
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

    // Blocks
    private final float blockKilograms;
    private final boolean commonBlock;

    // Constructor \\

    public BuildMaterialData(
            String materialName,
            short materialID,
            RecipeMaterialStruct recipeMaterialStruct,
            ItemDefinitionHandle orderedItemDefinitionHandle,
            String fasteningName,
            float fasteningShare,
            boolean common,
            float blockKilograms,
            boolean commonBlock) {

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

        // Blocks
        this.blockKilograms = blockKilograms;
        this.commonBlock = commonBlock;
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

    public float getBlockKilograms() {
        return blockKilograms;
    }

    public boolean isCommonBlock() {
        return commonBlock;
    }
}
