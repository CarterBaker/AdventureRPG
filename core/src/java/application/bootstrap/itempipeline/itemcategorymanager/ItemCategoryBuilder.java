package application.bootstrap.itempipeline.itemcategorymanager;

import java.io.File;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemcategory.ItemCategoryData;
import application.bootstrap.itempipeline.itemcategory.ItemCategoryHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ItemCategoryBuilder extends BuilderPackage {

    /*
     * Parses item category ARPG files into ItemCategoryHandle instances: each
     * entry of the "item_categories" array is a name and the heading it is
     * shown under, registered in file order. Bootstrap-only.
     */

    // Internal
    private ItemCategoryManager itemCategoryManager;

    // Internal \\

    @Override
    protected void get() {
        this.itemCategoryManager = get(ItemCategoryManager.class);
    }

    // Build \\

    ObjectArrayList<ItemCategoryHandle> build(File arpgFile) {

        ArpgArrayStruct categoryArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), ItemSetting.ITEM_CATEGORY_KEY_CATEGORIES);
        ObjectArrayList<ItemCategoryHandle> itemCategories = new ObjectArrayList<>();

        for (int i = 0; i < categoryArray.size(); i++)
            itemCategories.add(parseItemCategory(categoryArray.get(i).getAsObject()));

        return itemCategories;
    }

    // Parse \\

    private ItemCategoryHandle parseItemCategory(ArpgObjectStruct categoryArpg) {

        String itemCategoryName = ArpgUtility.validateString(categoryArpg, ItemSetting.ITEM_CATEGORY_KEY_NAME);
        ItemCategoryHandle itemCategoryHandle = create(ItemCategoryHandle.class);

        itemCategoryHandle.constructor(new ItemCategoryData(
                itemCategoryName,
                itemCategoryManager.registerItemCategoryName(itemCategoryName),
                ArpgUtility.getString(categoryArpg, ItemSetting.ITEM_CATEGORY_KEY_DISPLAY_NAME, itemCategoryName)));

        return itemCategoryHandle;
    }
}
