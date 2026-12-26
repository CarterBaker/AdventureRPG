package application.bootstrap.shipwrightpipeline.shipyardmanager;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.placementmanager.PlacementManager;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipmaterial.ShipMaterialHandle;
import application.bootstrap.shipwrightpipeline.shipyard.ShipyardHandle;
import application.bootstrap.shipwrightpipeline.shipyard.YardInstance;
import application.bootstrap.shipwrightpipeline.shipyard.YardPlanStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipyardManager extends ManagerPackage {

    /*
     * Owns every building yard: the order each category of vehicle is built in, and the yards standing in the world,
     * each a half-built vehicle on its cradle that grows piece by piece. layKeel() marks one out beside a being where
     * ShipyardBerthBranch finds room, following the plan ShipyardPlanBranch cuts from the finished vehicle. strike() is
     * one blow of a hammer on it and setWorking() has the menu's worker go on at a steady beat, both through
     * ShipyardWorkBranch, while ShipyardOrderBranch has materials sent for. launch() swaps a finished yard for the
     * vehicle itself, whatever was set down aboard it going along, and what was drawn aboard it taken from what lies
     * about the yard. clear() hands back what a bare yard holds. describe() is the line a being reads by looking at it.
     */

    // Internal
    private VehicleManager vehicleManager;
    private VehicleCargoSystem vehicleCargoSystem;
    private PlacementManager placementManager;
    private WorkshopManager workshopManager;
    private FurnishingManager furnishingManager;
    private ProjectileManager projectileManager;
    private SoundCueManager soundCueManager;

    // Branches
    private ShipyardPlanBranch shipyardPlanBranch;
    private ShipyardBerthBranch shipyardBerthBranch;
    private ShipyardWorkBranch shipyardWorkBranch;
    private ShipyardOrderBranch shipyardOrderBranch;

    // Palette
    private ShipyardHandle[] category2Shipyard;

    // Yards
    private ObjectArrayList<YardInstance> yards;

    // Cues
    private int launchCueID;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.shipyardPlanBranch = create(ShipyardPlanBranch.class);
        this.shipyardBerthBranch = create(ShipyardBerthBranch.class);
        this.shipyardWorkBranch = create(ShipyardWorkBranch.class);
        this.shipyardOrderBranch = create(ShipyardOrderBranch.class);

        // Palette
        this.category2Shipyard = new ShipyardHandle[VehicleCategory.VALUES.length];

        // Yards
        this.yards = new ObjectArrayList<>();

        create(ShipyardLoader.class);
    }

    @Override
    protected void get() {

        // Internal
        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.placementManager = get(PlacementManager.class);
        this.workshopManager = get(WorkshopManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        for (VehicleCategory category : VehicleCategory.VALUES)
            if (category2Shipyard[category.ordinal()] == null)
                throwException("No shipyard builds a " + category.getTitle() + ".");

        // Cues
        this.launchCueID = soundCueManager.getCueIDFromCueName(ShipwrightSetting.SOUND_CUE_SHIP_LAUNCH);
    }

    @Override
    protected void update() {
        for (int i = yards.size() - 1; i >= 0; i--) {
            shipyardOrderBranch.deliver(yards.get(i));
            work(yards.get(i));
        }
    }

    // Management \\

    void addShipyard(ShipyardHandle shipyardHandle) {

        if (category2Shipyard[shipyardHandle.getCategory().ordinal()] != null)
            throwException("Two shipyards build a " + shipyardHandle.getCategory().getTitle() + ".");

        category2Shipyard[shipyardHandle.getCategory().ordinal()] = shipyardHandle;
    }

    // Keel \\

    public String layKeel(VehicleHandle vehicleHandle, EntityInstance entityInstance, Vector3 direction) {

        VehicleInstance berthVehicleInstance =
                shipyardBerthBranch.place(vehicleHandle, entityInstance, direction);
        IntArrayList posts = new IntArrayList();
        String refusal = shipyardBerthBranch.berth(berthVehicleInstance, posts);

        if (!refusal.isEmpty())
            return refusal;

        if (!vehicleHandle.isFlying() && shipyardBerthBranch.findWater(berthVehicleInstance) == null)
            return ShipwrightSetting.SHIPYARD_REFUSAL_WATER;

        addYard(vehicleHandle, berthVehicleInstance.getWorldHandle(),
                berthVehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                berthVehicleInstance.getWorldPositionStruct().getPosition(), berthVehicleInstance.getOrientation(),
                posts);

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    public YardInstance addYard(
            VehicleHandle vehicleHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position,
            Quaternion orientation,
            IntArrayList posts) {

        YardPlanStruct yardPlanStruct = shipyardPlanBranch.plan(
                category2Shipyard[vehicleHandle.getCategory().ordinal()], vehicleHandle, posts);
        VehicleInstance vehicleInstance = vehicleManager.createVehicle(
                yardPlanStruct.getCourseVehicle(), worldHandle, chunkCoordinate, position, orientation);
        YardInstance yardInstance = create(YardInstance.class);

        yardPlanStruct.getCourseVehicle().setFinishedVehicle(vehicleHandle);
        vehicleInstance.setFittedPartCount(1);
        vehicleManager.enter(vehicleInstance);
        yardInstance.constructor(yardPlanStruct, vehicleInstance, posts);
        yards.add(yardInstance);

        return yardInstance;
    }

    // Work \\

    public boolean strike(EntityInstance entityInstance, Vector3 origin, Vector3 direction, ItemInstance itemInstance) {

        if (!shipyardWorkBranch.takesStroke(itemInstance))
            return false;

        YardInstance yardInstance = findTarget(entityInstance, origin, direction);

        return yardInstance != null && shipyardWorkBranch.strike(entityInstance, yardInstance, itemInstance);
    }

    public void setWorking(YardInstance yardInstance, EntityInstance entityInstance, boolean takingDown) {
        yardInstance.setWorker(yardInstance.getWorker() == null ? entityInstance : null, takingDown);
    }

    private void work(YardInstance yardInstance) {

        EntityInstance workerEntityInstance = yardInstance.getWorker();

        if (workerEntityInstance == null
                || !yardInstance.beat(internal.getDeltaTime(), CraftingSetting.WORKSHOP_STROKE_SECONDS))
            return;

        if (!isBeside(workerEntityInstance, yardInstance)
                || !(yardInstance.isTakingDown()
                        ? shipyardWorkBranch.takeDown(workerEntityInstance, yardInstance)
                        : shipyardWorkBranch.strike(workerEntityInstance, yardInstance, null)))
            yardInstance.setWorker(null, false);
    }

    public boolean isBeside(EntityInstance entityInstance, YardInstance yardInstance) {

        VehicleInstance vehicleInstance = yardInstance.getVehicle();
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        float reach = vehicleInstance.getVehicleHandle().getBoundingRadius() + CraftingSetting.WORKSHOP_REACH_METERS;

        return entityInstance.getWorldHandle() == vehicleInstance.getWorldHandle()
                && VehicleSpaceUtility.toOffset(vehicleInstance,
                        entityInstance.getWorldPositionStruct().getChunkCoordinate(), position.x, position.y,
                        position.z, new Vector3()).lengthSquared() <= reach * reach;
    }

    // Clear \\

    public void clear(EntityInstance entityInstance, YardInstance yardInstance) {

        ObjectArrayList<VehicleCargoInstance> cargo = yardInstance.getVehicle().getCargo();

        for (int i = 0; i < cargo.size(); i++)
            projectileManager.dropAround(entityInstance, cargo.get(i).getItemInstance(), i, cargo.size());

        shipyardWorkBranch.handBack(entityInstance, yardInstance);
        remove(yardInstance);
    }

    public void remove(YardInstance yardInstance) {

        yards.remove(yardInstance);
        vehicleManager.despawn(yardInstance.getVehicle());
    }

    // Launch \\

    public boolean launch(EntityInstance entityInstance, YardInstance yardInstance) {

        VehicleHandle vehicleHandle = yardInstance.getPlan().getFinishedVehicle();
        VehicleInstance yardVehicleInstance = yardInstance.getVehicle();
        VehicleInstance berthVehicleInstance = vehicleManager.createVehicle(
                vehicleHandle, yardVehicleInstance.getWorldHandle(),
                yardVehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                new Vector3(yardVehicleInstance.getWorldPositionStruct().getPosition()),
                yardVehicleInstance.getOrientation());

        if (!vehicleHandle.isFlying())
            berthVehicleInstance = shipyardBerthBranch.findWater(berthVehicleInstance);

        if (!yardInstance.isFinished() || berthVehicleInstance == null)
            return false;

        shipyardWorkBranch.survey(entityInstance, yardInstance);
        shipyardWorkBranch.handBack(entityInstance, yardInstance);

        VehicleInstance vehicleInstance = vehicleManager.launch(
                vehicleHandle, berthVehicleInstance.getWorldHandle(),
                berthVehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                berthVehicleInstance.getWorldPositionStruct().getPosition(), berthVehicleInstance.getOrientation());

        moveCargo(yardVehicleInstance, vehicleInstance);
        remove(yardInstance);
        furnish(entityInstance, vehicleInstance);
        soundCueManager.playCueAt(launchCueID, vehicleInstance.getWorldHandle(),
                vehicleInstance.getWorldPositionStruct());

        return true;
    }

    private void moveCargo(VehicleInstance yardVehicleInstance, VehicleInstance vehicleInstance) {

        ObjectArrayList<VehicleCargoInstance> cargo = yardVehicleInstance.getCargo();
        int raise = ShipwrightSetting.SHIPYARD_RAISE_BLOCKS * EngineSetting.SUB_VOXEL_RESOLUTION;

        for (int i = 0; i < cargo.size(); i++)
            vehicleCargoSystem.stand(vehicleInstance, cargo.get(i).getItemInstance(), cargo.get(i).getCornerX(),
                    cargo.get(i).getCornerY() - raise, cargo.get(i).getCornerZ(), cargo.get(i).getOrientation());
    }

    private void furnish(EntityInstance entityInstance, VehicleInstance vehicleInstance) {
        for (int slotIndex = 0; slotIndex < vehicleInstance.getVehicleHandle().getCargoSlotCount(); slotIndex++) {

            ItemInstance itemInstance = workshopManager.findItemOf(
                    furnishingManager.getFurnishingHandleFromFurnishingID(vehicleInstance.getVehicleHandle()
                            .getCargoSlot(slotIndex).getFurnishingID()).getItems());

            if (itemInstance != null && itemInstance.getStackCount() == 1
                    && vehicleCargoSystem.furnish(vehicleInstance, slotIndex, itemInstance))
                workshopManager.takeItem(entityInstance, itemInstance);
        }
    }

    // Order \\

    public int resolveOrderPrice(YardInstance yardInstance) {
        return shipyardOrderBranch.resolvePrice(yardInstance);
    }

    public boolean order(EntityInstance entityInstance, YardInstance yardInstance) {
        return shipyardOrderBranch.order(entityInstance, yardInstance);
    }

    // Look \\

    public YardInstance findTarget(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {
        return !yards.isEmpty() && placementManager.findTargetVehicle(entityInstance, origin, direction)
                ? findYard(vehicleCargoSystem.getCastVehicle())
                : null;
    }

    public YardInstance findYard(VehicleInstance vehicleInstance) {

        for (int i = 0; i < yards.size(); i++)
            if (yards.get(i).getVehicle() == vehicleInstance)
                return yards.get(i);

        return null;
    }

    public void survey(EntityInstance entityInstance, YardInstance yardInstance) {
        shipyardWorkBranch.survey(entityInstance, yardInstance);
    }

    public float resolveAtHand(YardInstance yardInstance, ShipMaterialHandle shipMaterialHandle) {
        return shipyardWorkBranch.resolveAtHand(yardInstance, shipMaterialHandle);
    }

    public String describe(EntityInstance entityInstance, YardInstance yardInstance) {

        if (yardInstance.isFinished())
            return ShipwrightSetting.SHIPYARD_FORMAT_FINISHED;

        shipyardWorkBranch.survey(entityInstance, yardInstance);

        String title = yardInstance.getPlan().getShipyard().getStage(
                yardInstance.getPlan().getStageIndex(yardInstance.getFittedCount())).getTitle();
        ShipMaterialHandle shipMaterialHandle = shipyardWorkBranch.findShortage(yardInstance);

        if (shipMaterialHandle == null)
            return String.format(ShipwrightSetting.SHIPYARD_FORMAT_READY, title);

        return String.format(ShipwrightSetting.SHIPYARD_FORMAT_LACKING, title,
                yardInstance.resolveNeed(shipMaterialHandle, yardInstance.getFittedCount()),
                shipMaterialHandle.getRecipeMaterial().getLabel(),
                shipyardWorkBranch.resolveAtHand(yardInstance, shipMaterialHandle));
    }

    // Accessible \\

    public ObjectArrayList<YardInstance> getYards() {
        return yards;
    }
}
