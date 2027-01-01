package application.bootstrap.craftingpipeline.build;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

public class BuildStoreStruct extends StructPackage {

    /*
     * All that is kept of something half built: how many of its courses stand, the first, which costs nothing, always
     * among them, everything that was put into it, item by item, and what is on its way from the nearest town and
     * when it comes. Read by the threads that stand the ground up, so how far it has come is seen at once.
     */

    // Courses
    private volatile int fittedCount;

    // Store
    private final Reference2IntOpenHashMap<ItemDefinitionHandle> storedItems;
    private final Reference2IntOpenHashMap<ItemDefinitionHandle> orderedItems;
    private double deliveryDay;

    // Constructor \\

    public BuildStoreStruct() {

        // Courses
        this.fittedCount = 1;

        // Store
        this.storedItems = new Reference2IntOpenHashMap<>();
        this.orderedItems = new Reference2IntOpenHashMap<>();
    }

    // Accessible \\

    public int getFittedCount() {
        return fittedCount;
    }

    public void setFittedCount(int fittedCount) {
        this.fittedCount = fittedCount;
    }

    public Reference2IntOpenHashMap<ItemDefinitionHandle> getStoredItems() {
        return storedItems;
    }

    public Reference2IntOpenHashMap<ItemDefinitionHandle> getOrderedItems() {
        return orderedItems;
    }

    public double getDeliveryDay() {
        return deliveryDay;
    }

    public void setDeliveryDay(double deliveryDay) {
        this.deliveryDay = deliveryDay;
    }
}
