package application.bootstrap.craftingpipeline.buildmaterial;

import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.HandlePackage;

public class BuildMaterialHandle extends HandlePackage {

    /*
     * Persistent build material. Wraps BuildMaterialData and delegates all access through it.
     */

    // Internal
    private BuildMaterialData buildMaterialData;

    // Constructor \\

    public void constructor(BuildMaterialData buildMaterialData) {
        this.buildMaterialData = buildMaterialData;
    }

    // Accessible \\

    public String getMaterialName() {
        return buildMaterialData.getMaterialName();
    }

    public short getMaterialID() {
        return buildMaterialData.getMaterialID();
    }

    public RecipeMaterialStruct getRecipeMaterial() {
        return buildMaterialData.getRecipeMaterial();
    }

    public boolean isMadeOf(ItemDefinitionHandle itemDefinitionHandle) {
        return buildMaterialData.getRecipeMaterial().names(itemDefinitionHandle);
    }

    public ItemDefinitionHandle getOrderedItem() {
        return buildMaterialData.getOrderedItem();
    }

    public boolean isFastened() {
        return buildMaterialData.getFasteningShare() > 0f;
    }

    public String getFasteningName() {
        return buildMaterialData.getFasteningName();
    }

    public float getFasteningShare() {
        return buildMaterialData.getFasteningShare();
    }

    public boolean isCommon() {
        return buildMaterialData.isCommon();
    }

    public float getBlockKilograms() {
        return buildMaterialData.getBlockKilograms();
    }

    public boolean isCommonBlock() {
        return buildMaterialData.isCommonBlock();
    }
}
