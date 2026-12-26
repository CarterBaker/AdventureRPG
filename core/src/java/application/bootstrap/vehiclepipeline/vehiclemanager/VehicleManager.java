package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCourseDesignStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleDesignStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHullStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VehicleManager extends ManagerPackage {

    /*
     * Owns the vehicle palette and every vehicle in the world; spawn() and
     * despawn() are the one way a vehicle enters and leaves it. Vehicles step
     * in UPDATE on their own fixed clock, ahead of the entity pipeline, so
     * every entity moved and every camera placed this frame meets a vehicle
     * where it is drawn. Each step a vehicle whose chunk is loaded steers and
     * trims through VehicleRigBranch, pays out or hauls in its anchors' cables
     * through VehicleMooringBranch, blows its cloth through
     * VehicleClothBranch, samples the sea and floods through
     * VehicleHullBranch, then over every sub-step gathers gravity, the sea's
     * lift and drag, its sails, motors, envelope and rudder, the land and its
     * anchors, and VehicleMotionBranch integrates them. A vehicle is never
     * pinned to the world: at anchor it still floats and rocks, held only by
     * its cables. A puppet's cloth and cables are stepped through animate().
     * Riders are carried to where the deck now stands once every vehicle has
     * stepped, and every door swings toward open or shut. The helm, the sails,
     * the doors and the anchor change only through here, and an entity leaving
     * the world lets go of every vehicle through releaseEntity(). Every
     * vehicle type is drawn at the drafting table, the game's own by the
     * editor and the player's in the game, and enters the palette through
     * registerVehicle(), at boot or while the game runs; a type drawn again
     * under the same name replaces the old one, which keeps sailing where it
     * already floats and frees its meshes once the last of it leaves the
     * world. A vehicle made to fly is borne by VehicleFlightBranch once it has
     * left the ground, its air kept by VehicleAirBranch, its shield by
     * VehicleShieldBranch, its lasers by VehicleLaserBranch and its navigation
     * table by VehicleNavigationBranch; once it has flown out of a planet's
     * sky it is carried among the planets, its place there read through
     * findVoyageFrame(). A ramp opens only where the vehicle stands on its
     * gear, and no door that would let the air out opens in flight.
     * spawnBeside() sets a vehicle beside an entity with everything aboard it
     * comes with, launch() one just built with nothing aboard. A vehicle still
     * being built stands as it is until the shipyard launches it: it never
     * steps, sounds or turns the water away.
     * Every vehicle is heard through VehicleSoundBranch, and while the game is
     * paused no vehicle steps and every one falls silent. While held — a
     * recording plays back in their stead — none steps or is drawn, and
     * createPuppet() makes the drawn-only vehicles a recording poses instead.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private ClockManager clockManager;
    private WorldManager worldManager;
    private VehicleRiderSystem vehicleRiderSystem;
    private VehicleCargoSystem vehicleCargoSystem;

    // Branches
    private VehicleAssemblyBranch vehicleAssemblyBranch;
    private VehicleAirBranch vehicleAirBranch;
    private VehicleFlightBranch vehicleFlightBranch;
    private VehicleNavigationBranch vehicleNavigationBranch;
    private VehicleShieldBranch vehicleShieldBranch;
    private VehicleLaserBranch vehicleLaserBranch;
    private VehicleMotionBranch vehicleMotionBranch;
    private VehicleHullBranch vehicleHullBranch;
    private VehicleRigBranch vehicleRigBranch;
    private VehicleGroundBranch vehicleGroundBranch;
    private VehicleMooringBranch vehicleMooringBranch;
    private VehicleClothBranch vehicleClothBranch;
    private VehicleDoorBranch vehicleDoorBranch;
    private VehicleSoundBranch vehicleSoundBranch;

    // Palette
    private Object2ObjectOpenHashMap<String, VehicleHandle> vehicleName2VehicleHandle;
    private ObjectArrayList<VehicleHandle> vehicleHandles;

    // Status
    private int paletteRevision;

    // Retired
    private ObjectArrayList<VehicleHandle> retiredHandles;

    // Vehicles
    private ObjectArrayList<VehicleInstance> vehicles;
    private boolean held;

    // Clock
    private float timeStep;
    private float accumulatedTime;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 modelScratch;
    private Quaternion orientationScratch;
    private WorldPositionStruct spawnScratchWorldPositionStruct;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.vehicleName2VehicleHandle = new Object2ObjectOpenHashMap<>();
        this.vehicleHandles = new ObjectArrayList<>();
        this.retiredHandles = new ObjectArrayList<>();

        // Branches
        create(VehicleHullFormBranch.class);
        this.vehicleAirBranch = create(VehicleAirBranch.class);
        this.vehicleAssemblyBranch = create(VehicleAssemblyBranch.class);
        this.vehicleFlightBranch = create(VehicleFlightBranch.class);
        this.vehicleNavigationBranch = create(VehicleNavigationBranch.class);
        this.vehicleShieldBranch = create(VehicleShieldBranch.class);
        this.vehicleLaserBranch = create(VehicleLaserBranch.class);
        this.vehicleMotionBranch = create(VehicleMotionBranch.class);
        this.vehicleHullBranch = create(VehicleHullBranch.class);
        this.vehicleRigBranch = create(VehicleRigBranch.class);
        this.vehicleGroundBranch = create(VehicleGroundBranch.class);
        this.vehicleMooringBranch = create(VehicleMooringBranch.class);
        this.vehicleClothBranch = create(VehicleClothBranch.class);
        this.vehicleDoorBranch = create(VehicleDoorBranch.class);
        this.vehicleSoundBranch = create(VehicleSoundBranch.class);

        // Systems
        this.vehicleRiderSystem = create(VehicleRiderSystem.class);
        create(VehicleCastSystem.class);
        create(VehicleControlSystem.class);
        this.vehicleCargoSystem = create(VehicleCargoSystem.class);
        create(VehicleRenderSystem.class);
        create(VehicleHullMaskSystem.class);

        // Vehicles
        this.vehicles = new ObjectArrayList<>();

        // Clock
        this.timeStep = EngineSetting.FIXED_TIME_STEP;

        // Scratch
        this.offsetScratch = new Vector3();
        this.modelScratch = new Vector3();
        this.orientationScratch = new Quaternion();
        this.spawnScratchWorldPositionStruct = new WorldPositionStruct();
    }

    @Override
    protected void get() {

        this.worldStreamManager = get(WorldStreamManager.class);
        this.clockManager = get(ClockManager.class);
        this.worldManager = get(WorldManager.class);
    }

    // Management \\

    public VehicleHandle registerVehicle(VehicleDesignStruct vehicleDesignStruct) {

        VehicleHandle vehicleHandle = vehicleAssemblyBranch.assemble(vehicleDesignStruct);
        VehicleHandle replacedVehicleHandle = vehicleName2VehicleHandle.put(vehicleHandle.getVehicleName(),
                vehicleHandle);

        paletteRevision++;

        if (replacedVehicleHandle == null) {
            vehicleHandles.add(vehicleHandle);
            return vehicleHandle;
        }

        vehicleHandles.set(vehicleHandles.indexOf(replacedVehicleHandle), vehicleHandle);
        retire(replacedVehicleHandle);

        return vehicleHandle;
    }

    public VehicleHandle assembleCourses(VehicleCourseDesignStruct vehicleCourseDesignStruct) {
        return vehicleAssemblyBranch.assembleCourses(vehicleCourseDesignStruct);
    }

    public VehicleHandle assembleApart(VehicleDesignStruct vehicleDesignStruct) {
        return vehicleAssemblyBranch.assemble(vehicleDesignStruct);
    }

    private boolean isRegistered(VehicleHandle vehicleHandle) {
        return vehicleName2VehicleHandle.get(vehicleHandle.getVehicleName()) == vehicleHandle;
    }

    private void retire(VehicleHandle vehicleHandle) {

        retiredHandles.add(vehicleHandle);
        releaseRetired();
    }

    private void retireUnlisted(VehicleHandle vehicleHandle) {

        if (vehicleHandle.getFinishedVehicle() != null)
            retireUnlisted(vehicleHandle.getFinishedVehicle());

        if (!isRegistered(vehicleHandle) && !retiredHandles.contains(vehicleHandle))
            retiredHandles.add(vehicleHandle);
    }

    private void releaseRetired() {
        for (int i = retiredHandles.size() - 1; i >= 0; i--) {

            VehicleHandle retiredVehicleHandle = retiredHandles.get(i);

            if (isAfloat(retiredVehicleHandle))
                continue;

            vehicleAssemblyBranch.release(retiredVehicleHandle);
            retiredHandles.remove(i);
        }
    }

    private boolean isAfloat(VehicleHandle vehicleHandle) {

        for (int i = 0; i < vehicles.size(); i++)
            if (vehicles.get(i).getVehicleHandle() == vehicleHandle
                    || vehicles.get(i).getVehicleHandle().getFinishedVehicle() == vehicleHandle)
                return true;

        return false;
    }

    // Update \\

    @Override
    protected void update() {

        boolean moving = !held && !clockManager.isPaused();

        for (int i = 0; i < vehicles.size(); i++)
            if (!vehicles.get(i).isBuilding())
                vehicleSoundBranch.update(vehicles.get(i), moving);

        if (vehicles.isEmpty() || !moving) {
            accumulatedTime = 0f;
            return;
        }

        accumulatedTime += internal.getDeltaTime();

        int steps = 0;

        while (accumulatedTime >= timeStep && steps < EngineSetting.MAX_FIXED_STEPS_PER_FRAME) {

            for (int i = 0; i < vehicles.size(); i++)
                if (!vehicles.get(i).isBuilding())
                    stepVehicle(vehicles.get(i));

            accumulatedTime -= timeStep;
            steps++;
        }

        if (steps == EngineSetting.MAX_FIXED_STEPS_PER_FRAME)
            accumulatedTime = Math.min(accumulatedTime, timeStep);

        vehicleRiderSystem.carryRiders();
    }

    private void stepVehicle(VehicleInstance vehicleInstance) {

        boolean flying = vehicleFlightBranch.isHigh(vehicleInstance);

        if (vehicleInstance.getWorldHandle() != worldManager.getActiveWorld() || !flying && worldStreamManager
                .getChunkInstance(vehicleInstance.getWorldPositionStruct().getChunkCoordinate()) == null)
            return;

        vehicleDoorBranch.swing(vehicleInstance, timeStep);
        vehicleRigBranch.trim(vehicleInstance, timeStep);
        vehicleClothBranch.step(vehicleInstance, timeStep);

        if (vehicleInstance.getVehicleHandle().isFlying())
            stepFlight(vehicleInstance);

        if (vehicleInstance.getVoyage().isUnderway()) {
            vehicleFlightBranch.voyage(vehicleInstance, timeStep);
            return;
        }

        vehicleMooringBranch.stepAnchors(vehicleInstance, timeStep);
        vehicleHullBranch.sampleSea(vehicleInstance);
        vehicleHullBranch.flood(vehicleInstance, timeStep);

        vehicleFlightBranch.rest(vehicleInstance, timeStep);

        if (vehicleFlightBranch.isAtRest(vehicleInstance)) {
            vehicleInstance.clearForces();
            vehicleGroundBranch.applyForces(vehicleInstance);
            return;
        }

        float subStep = timeStep / VehicleSetting.VEHICLE_SUB_STEPS;

        for (int i = 0; i < VehicleSetting.VEHICLE_SUB_STEPS; i++) {

            vehicleInstance.clearForces();
            applyBearing(vehicleInstance);
            vehicleHullBranch.applyForces(vehicleInstance);
            vehicleGroundBranch.applyForces(vehicleInstance);
            vehicleMooringBranch.applyForces(vehicleInstance);
            vehicleMotionBranch.integrate(vehicleInstance, subStep);
        }

        WorldPositionUtility.settleChunk(vehicleInstance.getWorldHandle(), vehicleInstance.getWorldPositionStruct());
        vehicleFlightBranch.leaveSky(vehicleInstance);
    }

    private void stepFlight(VehicleInstance vehicleInstance) {

        vehicleFlightBranch.settle(vehicleInstance, timeStep);
        vehicleFlightBranch.turn(vehicleInstance, timeStep);
        vehicleDoorBranch.fold(vehicleInstance, timeStep);
        vehicleAirBranch.step(vehicleInstance);
        vehicleShieldBranch.step(vehicleInstance, timeStep);
        vehicleLaserBranch.step(vehicleInstance, timeStep);
    }

    private void applyBearing(VehicleInstance vehicleInstance) {

        if (vehicleFlightBranch.isHovering(vehicleInstance)) {
            vehicleFlightBranch.applyForces(vehicleInstance);
            return;
        }

        vehicleMotionBranch.applyGravity(vehicleInstance);
        vehicleRigBranch.applyForces(vehicleInstance);
        vehicleFlightBranch.breakFall(vehicleInstance);
    }

    // Survey \\

    public VehicleHullStruct surveyHull(
            String vehicleName,
            ObjectArrayList<VehiclePartStruct> parts,
            float draft,
            float centerOfMassHeight) {
        return vehicleAssemblyBranch.surveyHull(vehicleName, parts, draft, centerOfMassHeight);
    }

    public float resolveDisplacement(String vehicleName, ObjectArrayList<VehiclePartStruct> parts, float draft) {
        return vehicleAssemblyBranch.resolveDisplacement(vehicleName, parts, draft);
    }

    public float solveDraft(String vehicleName, ObjectArrayList<VehiclePartStruct> parts, float mass) {
        return vehicleAssemblyBranch.solveDraft(vehicleName, parts, mass);
    }

    public float resolveRightingArm(VehicleHullStruct vehicleHullStruct, float heel) {
        return vehicleAssemblyBranch.resolveRightingArm(vehicleHullStruct, heel);
    }

    public int countTriangles(ObjectArrayList<VehiclePartStruct> parts) {
        return vehicleAssemblyBranch.countTriangles(parts);
    }

    public ObjectArrayList<MeshInstance> buildRestingMeshes(ObjectArrayList<VehiclePartStruct> parts) {
        return vehicleAssemblyBranch.buildRestingMeshes(parts);
    }

    public SubVoxelGridStruct buildSolidGrid(ObjectArrayList<VehiclePartStruct> parts) {
        return vehicleAssemblyBranch.buildSolidGrid(parts);
    }

    public boolean isAirtight(ObjectArrayList<VehiclePartStruct> parts, IntArrayList cargoBoxes) {
        return vehicleAssemblyBranch.isAirtight(parts, cargoBoxes);
    }

    // Spawn \\

    public VehicleInstance spawn(
            VehicleHandle vehicleHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position,
            float heading) {

        VehicleInstance vehicleInstance = launch(vehicleHandle, worldHandle, chunkCoordinate, position,
                vehicleMooringBranch.resolveLevelOrientation(heading, orientationScratch));

        vehicleCargoSystem.stow(vehicleInstance);

        return vehicleInstance;
    }

    public VehicleInstance launch(
            VehicleHandle vehicleHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position,
            Quaternion orientation) {

        VehicleInstance vehicleInstance = createVehicle(
                vehicleHandle, worldHandle, chunkCoordinate, position, orientation);

        vehicleInstance.getWorldPositionStruct().getPosition().y =
                vehicleMooringBranch.resolveRestHeight(vehicleInstance);
        standOnGear(vehicleInstance);
        vehicleMooringBranch.dropAnchor(vehicleInstance);
        enter(vehicleInstance);

        return vehicleInstance;
    }

    public VehicleInstance createVehicle(
            VehicleHandle vehicleHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position,
            Quaternion orientation) {

        VehicleInstance vehicleInstance = create(VehicleInstance.class);

        vehicleInstance.constructor(vehicleHandle, worldHandle, position, chunkCoordinate, orientation,
                createFlight(vehicleHandle));

        return vehicleInstance;
    }

    public void enter(VehicleInstance vehicleInstance) {

        vehicles.add(vehicleInstance);

        if (vehicleInstance.isBuilding())
            return;

        vehicleSoundBranch.attach(vehicleInstance);
        vehicleMooringBranch.settleAnchors(vehicleInstance);
        vehicleClothBranch.settle(vehicleInstance);
    }

    private void standOnGear(VehicleInstance vehicleInstance) {

        if (!vehicleInstance.getVehicleHandle().isFlying())
            return;

        FloatArrayList feet = vehicleInstance.getVehicleHandle().getFlight().getFeet();
        Vector3 position = vehicleInstance.getWorldPositionStruct().getPosition();

        if (!feet.isEmpty()) {
            vehicleInstance.getFlight().setGearOpening(1f);
            position.y -= Math.min(0f, feet.getFloat(1));
        }

        position.y += vehicleGroundBranch.resolveRise(vehicleInstance);
    }

    private VehicleFlightInstance createFlight(VehicleHandle vehicleHandle) {

        VehicleFlightInstance vehicleFlightInstance = create(VehicleFlightInstance.class);

        vehicleFlightInstance.constructor(vehicleHandle);

        return vehicleFlightInstance;
    }

    public VehicleInstance spawnBeside(VehicleHandle vehicleHandle, EntityInstance entityInstance, Vector3 direction) {

        float heading = placeBeside(vehicleHandle, entityInstance, direction);

        return spawn(
                vehicleHandle,
                entityInstance.getWorldHandle(),
                spawnScratchWorldPositionStruct.getChunkCoordinate(),
                spawnScratchWorldPositionStruct.getPosition(),
                heading);
    }

    public VehicleInstance createBeside(VehicleHandle vehicleHandle, EntityInstance entityInstance, Vector3 direction) {

        float heading = placeBeside(vehicleHandle, entityInstance, direction);

        return createVehicle(
                vehicleHandle,
                entityInstance.getWorldHandle(),
                spawnScratchWorldPositionStruct.getChunkCoordinate(),
                new Vector3(spawnScratchWorldPositionStruct.getPosition()),
                resolveLevelOrientation(heading, orientationScratch));
    }

    private float placeBeside(VehicleHandle vehicleHandle, EntityInstance entityInstance, Vector3 direction) {

        float directionLength = (float) Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float forwardX = directionLength > 0f ? direction.x / directionLength : 0f;
        float forwardZ = directionLength > 0f ? direction.z / directionLength : 1f;

        Vector3 centerOfMass = vehicleHandle.getHull().getCenterOfMass();
        float halfBeam = (vehicleHandle.getMaxZ() - vehicleHandle.getMinZ()) * EngineSetting.HALF
                / EngineSetting.SUB_VOXEL_RESOLUTION;
        float distance = halfBeam + VehicleSetting.VEHICLE_SPAWN_CLEARANCE;
        Vector3 feet = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();

        spawnScratchWorldPositionStruct
                .setChunkCoordinate(entityInstance.getWorldPositionStruct().getChunkCoordinate());
        spawnScratchWorldPositionStruct.getPosition().set(
                feet.x + size.x * EngineSetting.HALF + forwardX * distance,
                feet.y + centerOfMass.y,
                feet.z + size.z * EngineSetting.HALF + forwardZ * distance);
        WorldPositionUtility.settleChunk(entityInstance.getWorldHandle(), spawnScratchWorldPositionStruct);

        return (float) Math.atan2(forwardX, forwardZ) + EngineSetting.QUARTER_TURN_RADIANS;
    }

    public Quaternion resolveLevelOrientation(float heading, Quaternion out) {
        return vehicleMooringBranch.resolveLevelOrientation(heading, out);
    }

    public float measureDepth(VehicleInstance vehicleInstance, float x, float z) {
        return vehicleMooringBranch.measureDepth(vehicleInstance, x, z);
    }

    public void despawn(VehicleInstance vehicleInstance) {

        if (!vehicles.remove(vehicleInstance))
            return;

        vehicleSoundBranch.detach(vehicleInstance);
        vehicleInstance.setHelmsman(null);
        vehicleRiderSystem.releaseVehicle(vehicleInstance);

        retireUnlisted(vehicleInstance.getVehicleHandle());
        releaseRetired();
    }

    public VehicleInstance createPuppet(
            VehicleHandle vehicleHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position,
            Quaternion orientation) {

        VehicleInstance puppetVehicleInstance = createVehicle(
                vehicleHandle, worldHandle, chunkCoordinate, position, orientation);

        vehicleMooringBranch.settleAnchors(puppetVehicleInstance);
        vehicleClothBranch.settle(puppetVehicleInstance);

        return puppetVehicleInstance;
    }

    public void animate(VehicleInstance puppetVehicleInstance, float seconds) {

        int steps = Math.min(EngineSetting.MAX_FIXED_STEPS_PER_FRAME, (int) Math.ceil(seconds / timeStep));

        for (int step = 0; step < steps; step++) {
            vehicleMooringBranch.stepAnchors(puppetVehicleInstance, timeStep);
            vehicleClothBranch.step(puppetVehicleInstance, timeStep);
        }
    }

    // Hold \\

    public void setHeld(boolean held) {
        this.held = held;
    }

    public boolean isHeld() {
        return held;
    }

    // Helm \\

    public void takeHelm(VehicleInstance vehicleInstance, EntityInstance entityInstance) {

        releaseHelm(entityInstance);
        vehicleInstance.setHelmsman(entityInstance);
        vehicleInstance.setThrottle(vehicleInstance.getVehicleHandle().isFlying() ? 0f : 1f);
        vehicleSoundBranch.helm(vehicleInstance);
    }

    public void releaseHelm(EntityInstance entityInstance) {
        for (int i = 0; i < vehicles.size(); i++)
            if (vehicles.get(i).getHelmsman() == entityInstance)
                vehicles.get(i).setHelmsman(null);
    }

    public void releaseEntity(EntityInstance entityInstance) {

        releaseHelm(entityInstance);
        vehicleRiderSystem.releaseEntity(entityInstance);
    }

    public VehicleInstance findHelmFor(EntityInstance entityInstance) {

        for (int i = 0; i < vehicles.size(); i++)
            if (vehicles.get(i).getHelmsman() == entityInstance)
                return vehicles.get(i);

        return null;
    }

    // Rig \\

    public void setSail(VehicleInstance vehicleInstance, int sailIndex, boolean set) {
        vehicleInstance.setSailSet(sailIndex, set);
    }

    public void toggleYard(VehicleInstance vehicleInstance, int yardPartIndex) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        boolean anySet = false;

        for (int sailIndex = 0; sailIndex < vehicleHandle.getSailCount(); sailIndex++)
            if (vehicleHandle.getSail(sailIndex).getYardIndex() == yardPartIndex
                    && vehicleInstance.isSailSet(sailIndex))
                anySet = true;

        for (int sailIndex = 0; sailIndex < vehicleHandle.getSailCount(); sailIndex++)
            if (vehicleHandle.getSail(sailIndex).getYardIndex() == yardPartIndex)
                setSail(vehicleInstance, sailIndex, !anySet);

        vehicleSoundBranch.hoist(vehicleInstance, !anySet);
    }

    // Doors \\

    public void toggleDoor(VehicleInstance vehicleInstance, int doorIndex) {

        boolean open = !vehicleInstance.isDoorOpen(doorIndex);

        if (open && !mayOpen(vehicleInstance, vehicleInstance.getVehicleHandle().getDoor(doorIndex)))
            return;

        if (!open
                && !vehicleCargoSystem.isPartClear(vehicleInstance,
                vehicleInstance.getVehicleHandle().getDoor(doorIndex)))
            return;

        vehicleInstance.setDoorOpen(doorIndex, open);
        vehicleInstance.getFlight().setAirStale(true);
        vehicleSoundBranch.door(vehicleInstance);
    }

    private boolean mayOpen(VehicleInstance vehicleInstance, VehiclePartStruct doorVehiclePartStruct) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        if (doorVehiclePartStruct.getRole() == VehiclePartRole.RAMP
                && (!vehicleFlightInstance.isLanded() || vehicleFlightInstance.getGearOpening() < 1f)) {
            vehicleFlightInstance.tell(vehicleFlightInstance.isLanded()
                    ? VehicleSetting.NOTICE_RAMP_LOW : VehicleSetting.NOTICE_RAMP_FLYING);
            return false;
        }

        if (vehicleFlightInstance.isLanded() || vehicleFlightInstance.isOutsideBreathable()
                || !vehicleAirBranch.wouldVent(vehicleInstance, doorVehiclePartStruct))
            return true;

        vehicleFlightInstance.tell(VehicleSetting.NOTICE_WOULD_VENT);

        return false;
    }

    boolean mayUnseal(VehicleInstance vehicleInstance, VehicleCargoInstance vehicleCargoInstance) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        if (vehicleFlightInstance.isLanded() || vehicleFlightInstance.isOutsideBreathable()
                || !vehicleCargoInstance.getItemInstance().getItemDefinitionHandle().isSolid()
                || !vehicleAirBranch.wouldVent(vehicleInstance,
                        vehicleCargoInstance.getMinX(), vehicleCargoInstance.getMinY(), vehicleCargoInstance.getMinZ(),
                        vehicleCargoInstance.getMaxX(), vehicleCargoInstance.getMaxY(), vehicleCargoInstance.getMaxZ()))
            return true;

        vehicleFlightInstance.tell(VehicleSetting.NOTICE_WOULD_VENT);

        return false;
    }

    // Shield \\

    public void strikeShield(VehicleInstance vehicleInstance, long chunkCoordinate, Vector3 place, float blow) {
        vehicleShieldBranch.strikeShield(vehicleInstance, chunkCoordinate, place, blow);
    }

    // Glow \\

    public FloatArrayList gatherGlows(VehicleInstance vehicleInstance) {

        FloatArrayList glows = vehicleInstance.getFlight().getGlows();

        glows.clear();

        if (!vehicleInstance.getVehicleHandle().isFlying())
            return glows;

        vehicleFlightBranch.burn(vehicleInstance);
        vehicleLaserBranch.shine(vehicleInstance);

        if (vehicleRiderSystem.hasRider(vehicleInstance))
            vehicleNavigationBranch.draw(vehicleInstance);

        return glows;
    }

    // Notice \\

    public String takeNotice(EntityInstance entityInstance) {

        VehicleInstance vehicleInstance = vehicleRiderSystem.findVehicle(entityInstance);

        return vehicleInstance == null ? null : vehicleInstance.getFlight().takeNotice();
    }

    // Anchor \\

    public void toggleAnchor(VehicleInstance vehicleInstance) {

        if (vehicleInstance.isAnchored())
            vehicleMooringBranch.weighAnchor(vehicleInstance);
        else
            vehicleMooringBranch.dropAnchor(vehicleInstance);

        vehicleSoundBranch.anchor(vehicleInstance);
    }

    // Query \\

    public VehicleInstance findVehicleNear(
            WorldHandle worldHandle,
            long chunkCoordinate,
            float x,
            float y,
            float z,
            float margin) {

        VehicleInstance nearestVehicleInstance = null;
        float nearestDistance = Float.MAX_VALUE;

        for (int i = 0; i < vehicles.size(); i++) {

            VehicleInstance vehicleInstance = vehicles.get(i);

            if (vehicleInstance.getWorldHandle() != worldHandle)
                continue;

            float reach = vehicleInstance.getVehicleHandle().getBoundingRadius() + margin;
            float distance = VehicleSpaceUtility.toOffset(vehicleInstance, chunkCoordinate, x, y, z, offsetScratch)
                    .lengthSquared();

            if (distance > reach * reach || distance >= nearestDistance)
                continue;

            nearestVehicleInstance = vehicleInstance;
            nearestDistance = distance;
        }

        return nearestVehicleInstance;
    }

    public boolean isInsideHull(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {

        for (int i = 0; i < vehicles.size(); i++) {

            VehicleInstance vehicleInstance = vehicles.get(i);

            if (vehicleInstance.getWorldHandle() != worldHandle
                    || vehicleInstance.getFlood() >= VehicleSetting.VEHICLE_DRY_FLOOD_LIMIT)
                continue;

            float reach = vehicleInstance.getVehicleHandle().getBoundingRadius();

            if (VehicleSpaceUtility.toOffset(vehicleInstance, chunkCoordinate, x, y, z, offsetScratch)
                    .lengthSquared() > reach * reach)
                continue;

            VehicleSpaceUtility.offsetToModel(vehicleInstance, offsetScratch, modelScratch);

            if (vehicleInstance.getVehicleHandle().getHull().isDry(modelScratch.x, modelScratch.y, modelScratch.z))
                return true;
        }

        return false;
    }

    // Voyage \\

    public void carryVoyages() {
        for (int i = 0; i < vehicles.size(); i++)
            vehicleFlightBranch.rideAlong(vehicles.get(i));
    }

    public SpaceFrameStruct findVoyageFrame(EntityInstance entityInstance) {

        VehicleInstance vehicleInstance = vehicleRiderSystem.findVehicle(entityInstance);

        return vehicleInstance == null || !vehicleInstance.getVoyage().isUnderway()
                ? null
                : vehicleInstance.getVoyage().getSpaceFrame();
    }

    // Accessible \\

    public boolean isRidden(VehicleInstance vehicleInstance) {
        return vehicleRiderSystem.hasRider(vehicleInstance);
    }

    public ObjectArrayList<VehicleInstance> getVehicles() {
        return vehicles;
    }

    public ObjectArrayList<VehicleHandle> getVehicleHandles() {
        return vehicleHandles;
    }

    public int getPaletteRevision() {
        return paletteRevision;
    }

    public boolean hasVehicle(String vehicleName) {
        return vehicleName2VehicleHandle.containsKey(vehicleName);
    }

    public VehicleHandle getVehicleHandleFromVehicleName(String vehicleName) {

        VehicleHandle vehicleHandle = vehicleName2VehicleHandle.get(vehicleName);

        if (vehicleHandle == null)
            throwException("[VehicleManager] No vehicle is registered as \"" + vehicleName + "\"");

        return vehicleHandle;
    }

    public VehicleHandle findVehicleHandle(String query) {

        VehicleHandle matchVehicleHandle = null;

        for (int i = 0; i < vehicleHandles.size(); i++) {

            VehicleHandle vehicleHandle = vehicleHandles.get(i);
            String vehicleName = vehicleHandle.getVehicleName();
            String localName = vehicleName.substring(vehicleName.lastIndexOf(EngineSetting.PATH_SEPARATOR) + 1);

            if (vehicleName.equalsIgnoreCase(query))
                return vehicleHandle;

            if (!localName.equalsIgnoreCase(query) && !vehicleHandle.getDisplayName().equalsIgnoreCase(query))
                continue;

            if (matchVehicleHandle != null && matchVehicleHandle != vehicleHandle)
                return null;

            matchVehicleHandle = vehicleHandle;
        }

        return matchVehicleHandle;
    }
}
