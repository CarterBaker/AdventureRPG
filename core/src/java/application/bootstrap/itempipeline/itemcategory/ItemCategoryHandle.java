package application.bootstrap.itempipeline.itemcategory;

import engine.root.HandlePackage;

public class ItemCategoryHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded item category. Registered and owned by
     * ItemCategoryManager. Delegates all accessors through ItemCategoryData.
     */

    // Internal
    private ItemCategoryData itemCategoryData;

    // Constructor \\

    public void constructor(ItemCategoryData itemCategoryData) {

        // Internal
        this.itemCategoryData = itemCategoryData;
    }

    // Accessible \\

    public String getItemCategoryName() {
        return itemCategoryData.getItemCategoryName();
    }

    public short getItemCategoryID() {
        return itemCategoryData.getItemCategoryID();
    }

    public String getDisplayName() {
        return itemCategoryData.getDisplayName();
    }
}
