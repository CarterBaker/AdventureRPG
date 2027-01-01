package application.bootstrap.craftingpipeline.workshopmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ContainerSpaceStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.universepipeline.particlemanager.ParticleManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleRiderSystem;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.worlditem.WorldItemCastStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Int;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class StationBranch extends BranchPackage {

    /*
     * Finds the workshop stations around a being for WorkshopManager, nearest first, in the chunk it stands in and
     * those beside it and aboard every vehicle near, each with where it stands. A station's own item is made real only
     * when something is done at it, so looking around leaves nothing to save. castLaid() has a being that looks at what
     * lies on a station look at the station. Also answers which of them a kind of work can be done at and whether the
     * air at a being's height is what it needs: enough to feed a fire, or holding what it draws out.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private VehicleManager vehicleManager;
    private VehicleCargoSystem vehicleCargoSystem;
    private VehicleRiderSystem vehicleRiderSystem;
    private SaveManager saveManager;

    // Stations
    private ObjectArrayList<StationStruct> stations;
    private ObjectArrayList<StationStruct> stationPool;

    // Fire
    private short oxygenParticleID;

    // Scratch
    private StationStruct castStationStruct;
    private Matrix4 inverseTransform;
    private Vector3 castOrigin;
    private Vector3 castDirection;
    private Vector3 castPoint;

    // Internal \\

    @Override
    protected void create() {

        // Stations
        this.stations = new ObjectArrayList<>();
        this.stationPool = new ObjectArrayList<>();

        // Scratch
        this.castStationStruct = new StationStruct();
        this.inverseTransform = new Matrix4();
        this.castOrigin = new Vector3();
        this.castDirection = new Vector3();
        this.castPoint = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.vehicleRiderSystem = get(VehicleRiderSystem.class);
        this.saveManager = get(SaveManager.class);
    }

    @Override
    protected void awake() {

        // Fire
        this.oxygenParticleID = get(ParticleManager.class).getParticleIDFromParticleName(CraftingSetting.FIRE_PARTICLE);
    }

    // Survey \\

    void survey(EntityInstance entityInstance) {

        stationPool.addAll(stations);
        stations.clear();

        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();

        for (int offsetZ = -1; offsetZ <= 1; offsetZ++)
            for (int offsetX = -1; offsetX <= 1; offsetX++)
                surveyChunk(entityInstance, WorldWrapUtility.wrapAroundWorld(
                        entityInstance.getWorldHandle(), Coordinate2Long.add(chunkCoordinate, offsetX, offsetZ)));

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();

        for (int i = 0; i < vehicles.size(); i++)
            if (vehicles.get(i).getWorldHandle() == entityInstance.getWorldHandle())
                surveyVehicle(entityInstance, vehicles.get(i));
    }

    private void surveyChunk(EntityInstance entityInstance, long chunkCoordinate) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunkInstance == null)
            return;

        ObjectArrayList<WorldItemInstance> worldItems = chunkInstance.getWorldItemInstancePaletteHandle().getItems();

        for (int i = 0; i < worldItems.size(); i++) {

            if (worldItems.get(i).getItemDefinitionHandle().getStation() != ItemStation.WORKSHOP)
                continue;

            StationStruct stationStruct = takeStation();

            stationStruct.setWorldItem(worldItems.get(i));
            addPlaced(entityInstance, stationStruct);
        }
    }

    private void surveyVehicle(EntityInstance entityInstance, VehicleInstance vehicleInstance) {

        ObjectArrayList<VehicleCargoInstance> cargo = vehicleInstance.getCargo();

        for (int i = 0; i < cargo.size(); i++) {

            if (cargo.get(i).getItemInstance().getItemDefinitionHandle().getStation() != ItemStation.WORKSHOP)
                continue;

            StationStruct stationStruct = takeStation();

            stationStruct.setCargo(vehicleInstance, cargo.get(i));
            addPlaced(entityInstance, stationStruct);
        }
    }

    private StationStruct takeStation() {
        return stationPool.isEmpty() ? new StationStruct() : stationPool.pop();
    }

    private void addPlaced(EntityInstance entityInstance, StationStruct stationStruct) {

        if (!place(entityInstance, stationStruct)) {
            stationPool.add(stationStruct);
            return;
        }

        int index = stations.size();

        while (index > 0 && stations.get(index - 1).getDistance() > stationStruct.getDistance())
            index--;

        stations.add(index, stationStruct);
    }

    // Place \\

    boolean place(EntityInstance entityInstance, StationStruct stationStruct) {

        if (!isThere(stationStruct) || !composeTransform(entityInstance, stationStruct))
            return false;

        ContainerSpaceStruct containerSpaceStruct = stationStruct.getItemDefinitionHandle().getContainerSpace();
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        TransformUtility.transformPoint(
                stationStruct.getTransform(),
                (containerSpaceStruct.getOffset().x + containerSpaceStruct.getSize().x * EngineSetting.HALF) * scale,
                containerSpaceStruct.getOffset().y * scale,
                (containerSpaceStruct.getOffset().z + containerSpaceStruct.getSize().z * EngineSetting.HALF) * scale,
                stationStruct.getTop());

        stationStruct.setDistance((float) Math.sqrt(measureSquared(
                entityInstance.getWorldPositionStruct().getPosition(), stationStruct.getTop())));

        return true;
    }

    private boolean isThere(StationStruct stationStruct) {
        return stationStruct.isAboard()
                ? vehicleCargoSystem.isAboard(stationStruct.getVehicle(), stationStruct.getCargo())
                : worldItemPlacementSystem.isPlaced(stationStruct.getWorldItem());
    }

    private boolean composeTransform(EntityInstance entityInstance, StationStruct stationStruct) {

        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();

        return stationStruct.isAboard()
                ? vehicleCargoSystem.composeTransform(stationStruct.getVehicle(), stationStruct.getCargo(),
                chunkCoordinate, stationStruct.getTransform())
                : worldItemPlacementSystem.composeTransform(stationStruct.getWorldItem(),
                entityInstance.getWorldHandle(), chunkCoordinate, stationStruct.getTransform());
    }

    // Cast \\

    void castLaid(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            WorldItemCastStruct worldItemCastStruct) {

        float nearest = worldItemCastStruct.isHit() ? worldItemCastStruct.getDistance() : maxDistance;

        for (int i = 0; i < stations.size(); i++) {

            StationStruct stationStruct = stations.get(i);

            if (stationStruct.getDistance() > CraftingSetting.WORKSHOP_REACH_METERS)
                return;

            if (stationStruct.isAboard())
                continue;

            castStationStruct.set(stationStruct);

            float distance = place(entityInstance, castStationStruct)
                    ? castContent(castStationStruct, origin, direction)
                    : Float.MAX_VALUE;

            if (distance >= nearest)
                continue;

            nearest = distance;
            worldItemCastStruct.setHit(true);
            worldItemCastStruct.setDistance(distance);
            worldItemCastStruct.setWorldItemInstance(castStationStruct.getWorldItem());
        }
    }

    private float castContent(StationStruct stationStruct, Vector3 origin, Vector3 direction) {

        ItemInstance itemInstance = findItem(stationStruct);

        if (itemInstance == null || itemInstance.getContainerInstance().isEmpty())
            return Float.MAX_VALUE;

        Vector3Int offset = stationStruct.getItemDefinitionHandle().getContainerSpace().getOffset();

        inverseTransform.set(stationStruct.getTransform()).inverse();
        TransformUtility.transformPoint(inverseTransform, origin.x, origin.y, origin.z, castOrigin);
        TransformUtility.transformDirection(inverseTransform, direction.x, direction.y, direction.z, castDirection);
        castOrigin.multiply(EngineSetting.SUB_VOXEL_RESOLUTION).subtract(offset.x, offset.y, offset.z);

        return itemInstance.getContainerInstance().raycastPoint(castOrigin, castDirection, castPoint)
                ? (float) Math.sqrt(measureSquared(castOrigin, castPoint)) / EngineSetting.SUB_VOXEL_RESOLUTION
                : Float.MAX_VALUE;
    }

    // Measure \\

    static float measureSquared(Vector3 from, Vector3 to) {

        float deltaX = from.x - to.x;
        float deltaY = from.y - to.y;
        float deltaZ = from.z - to.z;

        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
    }

    // Item \\

    ItemInstance resolveItem(StationStruct stationStruct) {
        return stationStruct.isAboard()
                ? stationStruct.getCargo().getItemInstance()
                : worldItemPlacementSystem.resolveItemInstance(stationStruct.getWorldItem());
    }

    ItemInstance findItem(StationStruct stationStruct) {

        if (stationStruct.isSpot())
            return null;

        return stationStruct.isAboard() || stationStruct.getWorldItem().hasItemInstance()
                || stationStruct.getWorldItem().getKept() != null
                ? resolveItem(stationStruct)
                : null;
    }

    WorkInstance findWork(StationStruct stationStruct) {

        ItemInstance itemInstance = findItem(stationStruct);

        return itemInstance == null ? null : itemInstance.getWork();
    }

    void record(StationStruct stationStruct) {
        if (!stationStruct.isAboard())
            saveManager.recordItemOpened(stationStruct.getWorldItem());
    }

    // Work \\

    StationStruct findStationFor(
            WorkTypeHandle workTypeHandle,
            StationStruct fromStationStruct,
            ItemShapeStruct itemShapeStruct) {

        float reach = CraftingSetting.WORKSHOP_REACH_METERS * CraftingSetting.WORKSHOP_REACH_METERS;

        for (int i = 0; i < stations.size(); i++) {

            StationStruct stationStruct = stations.get(i);
            WorkInstance workInstance = findWork(stationStruct);

            if (workTypeHandle.isDoneAt(stationStruct.getItemDefinitionHandle().getItemName())
                    && stationStruct.getItemDefinitionHandle().getContainerSpace().holds(itemShapeStruct)
                    && measureSquared(stationStruct.getTop(), fromStationStruct.getTop()) <= reach
                    && (workInstance == null || !workInstance.isBegun()))
                return stationStruct;
        }

        return null;
    }

    boolean hasStationFor(WorkTypeHandle workTypeHandle, StationStruct fromStationStruct) {

        float reach = CraftingSetting.WORKSHOP_REACH_METERS * CraftingSetting.WORKSHOP_REACH_METERS;

        for (int i = 0; i < stations.size(); i++)
            if (workTypeHandle.isDoneAt(stations.get(i).getItemDefinitionHandle().getItemName())
                    && measureSquared(stations.get(i).getTop(), fromStationStruct.getTop()) <= reach)
                return true;

        return false;
    }

    // Air \\

    boolean hasAirFor(EntityInstance entityInstance, WorkTypeHandle workTypeHandle) {
        return (!workTypeHandle.isBurning() || canBurn(entityInstance))
                && (!workTypeHandle.isDrawing() || canDraw(entityInstance, workTypeHandle));
    }

    private boolean canBurn(EntityInstance entityInstance) {
        return vehicleRiderSystem.isSheltered(entityInstance)
                || resolvePressure(entityInstance, oxygenParticleID) >= CraftingSetting.FIRE_OXYGEN_PASCALS;
    }

    private boolean canDraw(EntityInstance entityInstance, WorkTypeHandle workTypeHandle) {

        float pressure = 0f;

        for (short particleID : workTypeHandle.getDrawnParticleIDs())
            pressure += resolvePressure(entityInstance, particleID);

        return pressure >= CraftingSetting.DRAWN_AIR_PASCALS;
    }

    private float resolvePressure(EntityInstance entityInstance, short particleID) {
        return entityInstance.getWorldHandle().getAtmosphere().resolvePartialPressure(
                particleID,
                entityInstance.getWorldPositionStruct().getPosition().y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS);
    }

    // Accessible \\

    ObjectArrayList<StationStruct> getStations() {
        return stations;
    }
}
