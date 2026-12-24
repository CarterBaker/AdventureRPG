package application.bootstrap.itempipeline.itemcategorymanager;

import java.io.File;

import application.bootstrap.itempipeline.itemcategory.ItemCategoryHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ItemCategoryLoader extends LoaderPackage {

    /*
     * Scans the item category ARPG directory and loads every category into
     * ItemCategoryManager. The manager asks for every file at once the first
     * time a category it does not hold is named, so items may name their
     * category before the bootstrap batch reaches the file.
     */

    // Internal
    private ItemCategoryManager itemCategoryManager;
    private ItemCategoryBuilder itemCategoryBuilder;

    // Internal \\

    @Override
    protected void scan() {

        File root = new File(EngineSetting.ITEM_CATEGORY_PATH);

        FileUtility.verifyDirectory(root, "Item category directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.itemCategoryBuilder = create(ItemCategoryBuilder.class);
    }

    @Override
    protected void get() {
        this.itemCategoryManager = get(ItemCategoryManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<ItemCategoryHandle> itemCategories = itemCategoryBuilder.build(file);

        for (int i = 0; i < itemCategories.size(); i++)
            itemCategoryManager.addItemCategoryHandle(itemCategories.get(i));
    }
}
