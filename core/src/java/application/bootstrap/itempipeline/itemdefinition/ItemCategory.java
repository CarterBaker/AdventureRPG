package application.bootstrap.itempipeline.itemdefinition;

import application.bootstrap.itempipeline.ItemSetting;

public enum ItemCategory {

    /*
     * The kind of thing an item is. A container's contents are listed grouped
     * under these headers, in this order, and an item's ARPG names its
     * category by the lower-case constant name.
     */

    WEAPON(ItemSetting.ITEM_CATEGORY_TITLE_WEAPON),
    TOOL(ItemSetting.ITEM_CATEGORY_TITLE_TOOL),
    ARMOR(ItemSetting.ITEM_CATEGORY_TITLE_ARMOR),
    CLOTHING(ItemSetting.ITEM_CATEGORY_TITLE_CLOTHING),
    JEWELRY(ItemSetting.ITEM_CATEGORY_TITLE_JEWELRY),
    CONTAINER(ItemSetting.ITEM_CATEGORY_TITLE_CONTAINER),
    FURNITURE(ItemSetting.ITEM_CATEGORY_TITLE_FURNITURE),
    CONSUMABLE(ItemSetting.ITEM_CATEGORY_TITLE_CONSUMABLE),
    MATERIAL(ItemSetting.ITEM_CATEGORY_TITLE_MATERIAL),
    MISC(ItemSetting.ITEM_CATEGORY_TITLE_MISC);

    // Values
    public static final ItemCategory[] VALUES = values();

    // Internal
    private final String title;

    // Constructor \\

    ItemCategory(String title) {
        this.title = title;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }
}
