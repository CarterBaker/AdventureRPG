package application.bootstrap.shipwrightpipeline.shipyardmanager;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.build.BuildInstance;
import application.bootstrap.craftingpipeline.build.BuildKeeper;
import application.bootstrap.craftingpipeline.build.BuildStoreStruct;
import application.bootstrap.craftingpipeline.buildmanager.BuildManager;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.placementmanager.PlacementManager;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipyard.ShipyardHandle;
import application.bootstrap.shipwrightpipeline.shipyard.YardInstance;
import application.bootstrap.shipwrightpipeline.shipyard.YardPlanStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipyardManager extends ManagerPackage implements BuildKeeper {

    /*
     * Owns every building yard: the order each category of vehicle is built in, and the yards standing in the world,
     * each a half-built vehicle on its cradle that grows piece by piece as BuildManager has it worked on. layKeel()
     * marks one out beside a being where ShipyardBerthBranch finds room, following the plan ShipyardPlanBranch cuts
     * from the finished vehicle. finish() swaps a finished yard for the vehicle itself, whatever was set down aboard
     * it going along, and what was drawn aboard it taken from what lies about the yard.
     */

    // Internal
    private VehicleManager vehicleManager;
    private VehicleCargoSystem vehicleCargoSystem;
    private PlacementManager placementManager;
    private WorkshopManager workshopManager;
    private FurnishingManager furnishingManager;
    private ProjectileManager projectileManager;
    private SoundCueManager soundCueManager;
    private BuildManager buildManager;

    // Branches
    private ShipyardPlanBranch shipyardPlanBranch;
    private ShipyardBerthBranch shipyardBerthBranch;

    // Palette
    private ShipyardHandle[] category2Shipyard;

    // Yards
    private ObjectArrayList<YardInstance> yards;

    // Cues
    private int launchCueID;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 spotScratch;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.shipyardPlanBranch = create(ShipyardPlanBranch.class);
        this.shipyardBerthBranch = create(ShipyardBerthBranch.class);

        // Palette
        this.category2Shipyard = new ShipyardHandle[VehicleCategory.VALUES.length];

        // Yards
        this.yards = new ObjectArrayList<>();

        // Scratch
        this.offsetScratch = new Vector3();
        this.spotScratch = new Vector3();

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
        this.buildManager = get(BuildManager.class);
    }

    @Override
    protected void awake() {

        buildManager.addKeeper(this);
        internalLoader.requestAll();

        for (VehicleCategory category : VehicleCategory.VALUES)
            if (category2Shipyard[category.ordinal()] == null)
                throwException("No shipyard builds a " + category.getTitle() + ".");

        // Cues
        this.launchCueID = soundCueManager.getCueIDFromCueName(ShipwrightSetting.SOUND_CUE_SHIP_LAUNCH);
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
                posts, new BuildStoreStruct());

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    public YardInstance addYard(
            VehicleHandle vehicleHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position,
            Quaternion orientation,
            IntArrayList posts,
            BuildStoreStruct buildStoreStruct) {

        YardPlanStruct yardPlanStruct = shipyardPlanBranch.plan(
                category2Shipyard[vehicleHandle.getCategory().ordinal()], vehicleHandle, posts);
        VehicleInstance vehicleInstance = vehicleManager.createVehicle(
                yardPlanStruct.getCourseVehicle(), worldHandle, chunkCoordinate, position, orientation);
        YardInstance yardInstance = create(YardInstance.class);

        yardPlanStruct.getCourseVehicle().setFinishedVehicle(vehicleHandle);
        buildStoreStruct.setFittedCount(Math.min(buildStoreStruct.getFittedCount(), yardPlanStruct.getCourseCount()));
        vehicleInstance.setFittedPartCount(buildStoreStruct.getFittedCount());
        vehicleManager.enter(vehicleInstance);
        yardInstance.constructor(this, yardPlanStruct, buildStoreStruct, vehicleInstance, posts);
        yards.add(yardInstance);

        return yardInstance;
    }

    // Keeper \\

    @Override
    public ObjectArrayList<YardInstance> getBuilds() {
        return yards;
    }

    @Override
    public YardInstance findTarget(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {
        return !yards.isEmpty() && placementManager.findTargetVehicle(entityInstance, origin, direction)
                ? findYard(vehicleCargoSystem.getCastVehicle())
                : null;
    }

    @Override
    public boolean isBeside(EntityInstance entityInstance, BuildInstance buildInstance) {

        VehicleInstance vehicleInstance = ((YardInstance) buildInstance).getVehicle();
        float reach = vehicleInstance.getVehicleHandle().getBoundingRadius() + CraftingSetting.WORKSHOP_REACH_METERS;

        return entityInstance.getWorldHandle() == vehicleInstance.getWorldHandle()
                && toOffset(entityInstance, vehicleInstance).lengthSquared() <= reach * reach;
    }

    @Override
    public void placeSpot(EntityInstance entityInstance, BuildInstance buildInstance, StationStruct stationStruct) {

        VehicleInstance vehicleInstance = ((YardInstance) buildInstance).getVehicle();
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();

        toOffset(entityInstance, vehicleInstance);
        spotScratch.set(position.x - offsetScratch.x, position.y - offsetScratch.y, position.z - offsetScratch.z);
        stationStruct.setSpot(spotScratch, vehicleInstance.getVehicleHandle().getBoundingRadius()
                + CraftingSetting.WORKSHOP_REACH_METERS);
    }

    @Override
    public void placeCourse(EntityInstance entityInstance, BuildInstance buildInstance, int course, Vector3 out) {

        VehicleInstance vehicleInstance = ((YardInstance) buildInstance).getVehicle();
        VehiclePartStruct vehiclePartStruct = vehicleInstance.getVehicleHandle().getPart(course);
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        float scale = EngineSetting.HALF / EngineSetting.SUB_VOXEL_RESOLUTION;

        toOffset(entityInstance, vehicleInstance);
        spotScratch.set(position.x - offsetScratch.x, position.y - offsetScratch.y, position.z - offsetScratch.z);
        VehicleSpaceUtility.modelToOffset(
                vehicleInstance,
                (vehiclePartStruct.getMinX() + vehiclePartStruct.getMaxX()) * scale,
                (vehiclePartStruct.getMinY() + vehiclePartStruct.getMaxY()) * scale,
                (vehiclePartStruct.getMinZ() + vehiclePartStruct.getMaxZ()) * scale,
                offsetScratch);
        out.set(spotScratch.x + offsetScratch.x, spotScratch.y + offsetScratch.y, spotScratch.z + offsetScratch.z);
    }

    private Vector3 toOffset(EntityInstance entityInstance, VehicleInstance vehicleInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();

        return VehicleSpaceUtility.toOffset(vehicleInstance,
                entityInstance.getWorldPositionStruct().getChunkCoordinate(), position.x, position.y, position.z,
                offsetScratch);
    }

    @Override
    public void showCourse(BuildInstance buildInstance, int course) {
        ((YardInstance) buildInstance).getVehicle().setFittedPartCount(buildInstance.getFittedCount());
    }

    @Override
    public void clear(EntityInstance entityInstance, BuildInstance buildInstance) {

        YardInstance yardInstance = (YardInstance) buildInstance;
        ObjectArrayList<VehicleCargoInstance> cargo = yardInstance.getVehicle().getCargo();

        for (int i = 0; i < cargo.size(); i++)
            projectileManager.dropAround(entityInstance, cargo.get(i).getItemInstance(), i, cargo.size());

        remove(yardInstance);
    }

    public void remove(YardInstance yardInstance) {

        yards.remove(yardInstance);
        vehicleManager.despawn(yardInstance.getVehicle());
    }

    // Launch \\

    @Override
    public boolean isFinishedAtOnce() {
        return false;
    }

    @Override
    public boolean finish(EntityInstance entityInstance, BuildInstance buildInstance) {

        YardInstance yardInstance = (YardInstance) buildInstance;
        VehicleHandle vehicleHandle = yardInstance.getFinishedVehicle();
        VehicleInstance yardVehicleInstance = yardInstance.getVehicle();
        VehicleInstance berthVehicleInstance = vehicleManager.createVehicle(
                vehicleHandle, yardVehicleInstance.getWorldHandle(),
                yardVehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                new Vector3(yardVehicleInstance.getWorldPositionStruct().getPosition()),
                yardVehicleInstance.getOrientation());

        if (!vehicleHandle.isFlying())
            berthVehicleInstance = shipyardBerthBranch.findWater(berthVehicleInstance);

        if (berthVehicleInstance == null)
            return false;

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

    // Accessible \\

    public YardInstance findYard(VehicleInstance vehicleInstance) {

        for (int i = 0; i < yards.size(); i++)
            if (yards.get(i).getVehicle() == vehicleInstance)
                return yards.get(i);

        return null;
    }
}
