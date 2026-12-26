package application.bootstrap.shipwrightpipeline.shipmaterial;

import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.HandlePackage;

public class ShipMaterialHandle extends HandlePackage {

    /*
     * Persistent ship material. Wraps ShipMaterialData and delegates all access through it.
     */

    // Internal
    private ShipMaterialData shipMaterialData;

    // Constructor \\

    public void constructor(ShipMaterialData shipMaterialData) {
        this.shipMaterialData = shipMaterialData;
    }

    // Accessible \\

    public String getMaterialName() {
        return shipMaterialData.getMaterialName();
    }

    public short getMaterialID() {
        return shipMaterialData.getMaterialID();
    }

    public RecipeMaterialStruct getRecipeMaterial() {
        return shipMaterialData.getRecipeMaterial();
    }

    public boolean isMadeOf(ItemDefinitionHandle itemDefinitionHandle) {
        return shipMaterialData.getRecipeMaterial().names(itemDefinitionHandle);
    }

    public ItemDefinitionHandle getOrderedItem() {
        return shipMaterialData.getOrderedItem();
    }

    public boolean isFastened() {
        return shipMaterialData.getFasteningShare() > 0f;
    }

    public String getFasteningName() {
        return shipMaterialData.getFasteningName();
    }

    public float getFasteningShare() {
        return shipMaterialData.getFasteningShare();
    }

    public boolean isCommon() {
        return shipMaterialData.isCommon();
    }
}
