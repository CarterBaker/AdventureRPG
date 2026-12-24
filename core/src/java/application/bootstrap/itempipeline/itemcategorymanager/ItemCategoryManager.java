package application.bootstrap.itempipeline.itemcategorymanager;

import application.bootstrap.itempipeline.itemcategory.ItemCategoryHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ItemCategoryManager extends ManagerPackage {

    /*
     * Owns the item category palette for the engine lifetime. IDs follow the
     * order categories are declared in, which is the order a container lists
     * them; a name declared twice is rejected. The first lookup of a name not
     * yet held loads every category file, so an item never waits on the
     * bootstrap batch to reach them.
     */

    // Palette
    private Object2IntOpenHashMap<String> itemCategoryName2ItemCategoryID;
    private ObjectArrayList<ItemCategoryHandle> itemCategoryID2ItemCategoryHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.itemCategoryName2ItemCategoryID = RegistryUtility.createNameIndex();
        this.itemCategoryID2ItemCategoryHandle = RegistryUtility.createPalette();
        create(ItemCategoryLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        if (getItemCategoryIDCount() <= EngineSetting.REGISTRY_RESERVED_ID + 1)
            throwException("No item categories are defined — every item is listed under one.");
    }

    // Management \\

    short registerItemCategoryName(String itemCategoryName) {
        return (short) RegistryUtility.registerID(
                itemCategoryName2ItemCategoryID, itemCategoryID2ItemCategoryHandle, itemCategoryName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addItemCategoryHandle(ItemCategoryHandle itemCategoryHandle) {

        short itemCategoryID = itemCategoryHandle.getItemCategoryID();

        if (itemCategoryID2ItemCategoryHandle.get(itemCategoryID) != null)
            throwException("Duplicate item category name: '" + itemCategoryHandle.getItemCategoryName()
                    + "' is declared more than once — every item category name must be unique");

        itemCategoryID2ItemCategoryHandle.set(itemCategoryID, itemCategoryHandle);
    }

    // Accessible \\

    public short getItemCategoryIDFromItemCategoryName(String itemCategoryName) {

        if (!itemCategoryName2ItemCategoryID.containsKey(itemCategoryName))
            internalLoader.requestAll();

        int itemCategoryID = itemCategoryName2ItemCategoryID.getInt(itemCategoryName);

        if (itemCategoryID == EngineSetting.REGISTRY_ID_NONE)
            throwException("Item category not found: \"" + itemCategoryName + "\"");

        return (short) itemCategoryID;
    }

    public ItemCategoryHandle getItemCategoryHandleFromItemCategoryID(short itemCategoryID) {

        ItemCategoryHandle itemCategoryHandle = RegistryUtility.getHandle(
                itemCategoryID2ItemCategoryHandle, itemCategoryID);

        if (itemCategoryHandle == null)
            throwException("Item category ID not found: " + itemCategoryID);

        return itemCategoryHandle;
    }

    public int getItemCategoryIDCount() {
        return itemCategoryID2ItemCategoryHandle.size();
    }
}
