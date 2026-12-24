package application.bootstrap.itempipeline.itemcategory;

import engine.root.DataPackage;

public class ItemCategoryData extends DataPackage {

    /*
     * Immutable item category loaded from ARPG: the kind of thing an item is,
     * and the heading a container's contents are listed under. Categories
     * are listed in the order they are declared, which is the order of their
     * IDs. Owned by ItemCategoryHandle for the engine lifetime.
     */

    // Identity
    private final String itemCategoryName;
    private final short itemCategoryID;

    // Display
    private final String displayName;

    // Constructor \\

    public ItemCategoryData(String itemCategoryName, short itemCategoryID, String displayName) {

        // Identity
        this.itemCategoryName = itemCategoryName;
        this.itemCategoryID = itemCategoryID;

        // Display
        this.displayName = displayName;
    }

    // Accessible \\

    public String getItemCategoryName() {
        return itemCategoryName;
    }

    public short getItemCategoryID() {
        return itemCategoryID;
    }

    public String getDisplayName() {
        return displayName;
    }
}
