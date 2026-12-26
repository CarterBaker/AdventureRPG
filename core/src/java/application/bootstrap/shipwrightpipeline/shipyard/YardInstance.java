package application.bootstrap.shipwrightpipeline.shipyard;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipmaterial.ShipMaterialHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

public class YardInstance extends InstancePackage {

    /*
     * One building yard standing in the world: the plan it follows, the half-built vehicle in it and the posts it
     * stands on, everything that was put into it, item by item, the strokes the next piece has taken, what is on its
     * way from the nearest town and when it comes, and who the menu has working at it, putting up or taking down.
     * What was put in and not yet built with is worked out from the pieces fitted, so nothing is counted twice.
     */

    // Yard
    private YardPlanStruct yardPlanStruct;
    private VehicleInstance vehicleInstance;
    private IntArrayList posts;

    // Store
    private Reference2IntOpenHashMap<ItemDefinitionHandle> storedItems;
    private Reference2IntOpenHashMap<ItemDefinitionHandle> orderedItems;
    private double deliveryDay;

    // Work
    private int strokes;
    private EntityInstance workerEntityInstance;
    private boolean takingDown;
    private float beatSeconds;

    // Constructor \\

    public void constructor(YardPlanStruct yardPlanStruct, VehicleInstance vehicleInstance, IntArrayList posts) {

        // Yard
        this.yardPlanStruct = yardPlanStruct;
        this.vehicleInstance = vehicleInstance;
        this.posts = posts;

        // Store
        this.storedItems = new Reference2IntOpenHashMap<>();
        this.orderedItems = new Reference2IntOpenHashMap<>();
    }

    // Store \\

    public void deliver() {

        for (Reference2IntOpenHashMap.Entry<ItemDefinitionHandle> entry : orderedItems.reference2IntEntrySet())
            storedItems.addTo(entry.getKey(), entry.getIntValue());

        orderedItems.clear();
    }

    public float resolveUsed(ShipMaterialHandle shipMaterialHandle) {
        return resolveNeed(shipMaterialHandle, 1, getFittedCount());
    }

    public float resolveNeed(ShipMaterialHandle shipMaterialHandle, int firstCourse, int lastCourse) {

        float kilograms = 0f;

        for (int course = firstCourse; course < lastCourse; course++)
            kilograms += resolveNeed(shipMaterialHandle, course);

        return kilograms;
    }

    public float resolveNeed(ShipMaterialHandle shipMaterialHandle, int course) {

        ShipMaterialHandle courseShipMaterialHandle = yardPlanStruct.getMaterial(course);
        float kilograms = yardPlanStruct.getKilograms(course);
        float need = courseShipMaterialHandle == shipMaterialHandle ? kilograms : 0f;

        return courseShipMaterialHandle.isFastened()
                && courseShipMaterialHandle.getFasteningName().equals(shipMaterialHandle.getMaterialName())
                ? need + kilograms * courseShipMaterialHandle.getFasteningShare()
                : need;
    }

    // Work \\

    public boolean strike() {

        this.strokes = (strokes + 1) % ShipwrightSetting.SHIPYARD_STROKES_PER_COURSE;

        return strokes == 0;
    }

    public void setWorker(EntityInstance workerEntityInstance, boolean takingDown) {

        this.workerEntityInstance = workerEntityInstance;
        this.takingDown = takingDown;
        this.beatSeconds = 0f;
    }

    public boolean beat(float deltaTime, float seconds) {

        this.beatSeconds += deltaTime;

        if (beatSeconds < seconds)
            return false;

        this.beatSeconds = 0f;

        return true;
    }

    // Accessible \\

    public YardPlanStruct getPlan() {
        return yardPlanStruct;
    }

    public VehicleInstance getVehicle() {
        return vehicleInstance;
    }

    public IntArrayList getPosts() {
        return posts;
    }

    public int getFittedCount() {
        return vehicleInstance.getFittedPartCount();
    }

    public boolean isFinished() {
        return getFittedCount() >= yardPlanStruct.getCourseCount();
    }

    public boolean isBare() {
        return getFittedCount() <= 1;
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

    public EntityInstance getWorker() {
        return workerEntityInstance;
    }

    public boolean isTakingDown() {
        return takingDown;
    }
}
