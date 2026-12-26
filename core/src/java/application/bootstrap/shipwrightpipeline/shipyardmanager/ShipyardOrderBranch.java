package application.bootstrap.shipwrightpipeline.shipyardmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipmaterial.ShipMaterialHandle;
import application.bootstrap.shipwrightpipeline.shipmaterialmanager.ShipMaterialManager;
import application.bootstrap.shipwrightpipeline.shipyard.YardInstance;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

class ShipyardOrderBranch extends BranchPackage {

    /*
     * Has everything a yard still lacks sent for, for ShipyardManager: enough of the thing each material is ordered as
     * to finish the vehicle, paid for at once at its worth marked up and by the kilogram for the haulage, and stacked
     * in the yard some hours later by the calendar, whether or not anybody is there to see it.
     */

    // Internal
    private ClockManager clockManager;
    private ShopManager shopManager;
    private ShipMaterialManager shipMaterialManager;
    private ShipyardWorkBranch shipyardWorkBranch;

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
        this.shipMaterialManager = get(ShipMaterialManager.class);
        this.shipyardWorkBranch = get(ShipyardWorkBranch.class);
    }

    // Order \\

    int resolvePrice(YardInstance yardInstance) {

        neededItems.clear();

        float price = 0f;

        for (short materialID = 1; materialID <= shipMaterialManager.getMaterialCount(); materialID++) {

            ShipMaterialHandle shipMaterialHandle = shipMaterialManager.getMaterialHandleFromMaterialID(materialID);
            ItemDefinitionHandle itemDefinitionHandle = shipMaterialHandle.getOrderedItem();
            float missing = yardInstance.resolveNeed(shipMaterialHandle, yardInstance.getFittedCount(),
                    yardInstance.getPlan().getCourseCount())
                    - shipyardWorkBranch.resolveStock(yardInstance, shipMaterialHandle);

            if (missing <= ShipwrightSetting.SHIPYARD_ORDER_LEAST_KILOGRAMS)
                continue;

            int count = (int) Math.ceil(missing / itemDefinitionHandle.getWeight());

            neededItems.put(itemDefinitionHandle, count);
            price += count * (itemDefinitionHandle.getValue() * ShipwrightSetting.SHIPYARD_ORDER_MARK_UP
                    + itemDefinitionHandle.getWeight() * ShipwrightSetting.SHIPYARD_ORDER_HAULAGE);
        }

        return (int) Math.ceil(price);
    }

    boolean order(EntityInstance entityInstance, YardInstance yardInstance) {

        int price = resolvePrice(yardInstance);

        if (price == 0 || !yardInstance.getOrderedItems().isEmpty()
                || shopManager.countMoney(entityInstance) < price)
            return false;

        shopManager.payMoney(entityInstance, price);
        yardInstance.getOrderedItems().putAll(neededItems);
        yardInstance.setDeliveryDay(clockManager.getCalendarDay() + ShipwrightSetting.SHIPYARD_ORDER_DAYS);

        return true;
    }

    void deliver(YardInstance yardInstance) {
        if (!yardInstance.getOrderedItems().isEmpty()
                && clockManager.getCalendarDay() >= yardInstance.getDeliveryDay())
            yardInstance.deliver();
    }
}
