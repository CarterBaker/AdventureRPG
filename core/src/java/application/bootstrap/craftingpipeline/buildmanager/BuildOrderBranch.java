package application.bootstrap.craftingpipeline.buildmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.build.BuildInstance;
import application.bootstrap.craftingpipeline.build.BuildStoreStruct;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

class BuildOrderBranch extends BranchPackage {

    /*
     * Has everything something being built still lacks sent for, for BuildManager: enough of the thing each material is
     * ordered as to finish it, paid for at once at its worth marked up and by the kilogram for the haulage, and stacked
     * on its ground some hours later by the calendar, whether or not anybody is there to see it.
     */

    // Internal
    private ClockManager clockManager;
    private ShopManager shopManager;
    private BuildMaterialManager buildMaterialManager;
    private BuildWorkBranch buildWorkBranch;

    // Scratch
    private Reference2IntOpenHashMap<ItemDefinitionHandle> neededItems;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.neededItems = new Reference2IntOpenHashMap<>();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.shopManager = get(ShopManager.class);
        this.buildMaterialManager = get(BuildMaterialManager.class);
        this.buildWorkBranch = get(BuildWorkBranch.class);
    }

    // Order \\

    int resolvePrice(BuildInstance buildInstance) {

        neededItems.clear();

        float price = 0f;

        for (short materialID = 1; materialID <= buildMaterialManager.getMaterialCount(); materialID++) {

            BuildMaterialHandle buildMaterialHandle = buildMaterialManager.getMaterialHandleFromMaterialID(materialID);
            ItemDefinitionHandle itemDefinitionHandle = buildMaterialHandle.getOrderedItem();
            float missing = buildInstance.getPlan().resolveNeed(buildMaterialHandle, buildInstance.getFittedCount(),
                    buildInstance.getPlan().getCourseCount())
                    - buildWorkBranch.resolveStock(buildInstance, buildMaterialHandle);

            if (missing <= CraftingSetting.BUILD_ORDER_LEAST_KILOGRAMS)
                continue;

            int count = (int) Math.ceil(missing / itemDefinitionHandle.getWeight());

            neededItems.put(itemDefinitionHandle, count);
            price += count * (itemDefinitionHandle.getValue() * CraftingSetting.BUILD_ORDER_MARK_UP
                    + itemDefinitionHandle.getWeight() * CraftingSetting.BUILD_ORDER_HAULAGE);
        }

        return (int) Math.ceil(price);
    }

    boolean order(EntityInstance entityInstance, BuildInstance buildInstance) {

        int price = resolvePrice(buildInstance);

        if (price == 0 || !buildInstance.getStore().getOrderedItems().isEmpty()
                || shopManager.countMoney(entityInstance) < price)
            return false;

        shopManager.payMoney(entityInstance, price);
        buildInstance.getStore().getOrderedItems().putAll(neededItems);
        buildInstance.getStore().setDeliveryDay(clockManager.getCalendarDay() + CraftingSetting.BUILD_ORDER_DAYS);

        return true;
    }

    void deliver(BuildInstance buildInstance) {

        BuildStoreStruct buildStoreStruct = buildInstance.getStore();

        if (buildStoreStruct.getOrderedItems().isEmpty()
                || clockManager.getCalendarDay() < buildStoreStruct.getDeliveryDay())
            return;

        for (Reference2IntOpenHashMap.Entry<ItemDefinitionHandle> entry
                : buildStoreStruct.getOrderedItems().reference2IntEntrySet())
            buildStoreStruct.getStoredItems().addTo(entry.getKey(), entry.getIntValue());

        buildStoreStruct.getOrderedItems().clear();
    }
}
