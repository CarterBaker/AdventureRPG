package application.bootstrap.vehiclepipeline.vehicle;

import java.util.Arrays;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VehicleInstance extends InstancePackage {

    /*
     * One vehicle in the world. Its pose is the world position of its centre
     * of mass and the turn from its model axes to the world's, the rotation
     * matrix of that turn kept current with it; it moves with a linear and an
     * angular velocity, and every step gathers the forces and torques on it
     * about its centre of mass before VehicleMotionBranch integrates them. It
     * carries the sea it last sampled under each hull column, who stands at
     * its helm and where its rudder lies, the throttle its motors run at and
     * how far their blades have turned, how far its envelope is inflated,
     * how far each mast's yards are braced and each sail is set,
     * every point of its cloth, how far each door stands open and whether it
     * is opening or shutting, whether its anchors are let go, how much cable
     * each has out, whether each holds the bottom and where, every point of
     * each cable and how far the capstan has turned, how much water it has
     * taken on, the cargo set down aboard, its voyage among the planets, and
     * everything it does as it flies.
     * Cloth and cable points are model blocks, three floats each, the step
     * before kept beside them. Spawned and owned by VehicleManager.
     */

    // Internal
    private VehicleHandle vehicleHandle;
    private WorldHandle worldHandle;

    // Building
    private int fittedPartCount;

    // Pose
    private WorldPositionStruct worldPositionStruct;
    private Quaternion orientation;
    private Matrix4 rotation;

    // Motion
    private Vector3 velocity;
    private Vector3 angularVelocity;

    // Force
    private Vector3 force;
    private Vector3 torque;

    // Column
    private float[] columnSurfaces;
    private float[] columnMotion;

    // Helm
    private EntityInstance helmsmanEntityInstance;
    private float wheelInput;
    private float rudderAngle;

    // Throttle
    private float throttle;
    private float throttleInput;
    private float motorTurn;
    private float liftInput;
    private float inflation;

    // Rig
    private float[] braceAngles;
    private float[] sailHoists;
    private boolean[] sailsSet;

    // Cloth
    private float[] clothPoints;
    private float[] clothPrevious;
    private float clothClock;

    // Doors
    private float[] doorOpenings;
    private boolean[] doorsOpen;

    // Anchors
    private boolean anchored;
    private float[] anchorPayouts;
    private boolean[] anchorsHolding;
    private long[] holdChunks;
    private float[] holdPoints;
    private float[] cablePoints;
    private float[] cablePrevious;
    private float capstanTurn;

    // Flooding
    private float flood;

    // Cargo
    private ObjectArrayList<VehicleCargoInstance> cargo;

    // Voyage
    private VoyageStruct voyageStruct;

    // Flight
    private VehicleFlightInstance vehicleFlightInstance;

    // Internal \\

    @Override
    protected void create() {

        // Pose
        this.worldPositionStruct = new WorldPositionStruct();
        this.orientation = new Quaternion(1f, 0f, 0f, 0f);
        this.rotation = new Matrix4();

        // Motion
        this.velocity = new Vector3();
        this.angularVelocity = new Vector3();

        // Forces
        this.force = new Vector3();
        this.torque = new Vector3();

        // Cargo
        this.cargo = new ObjectArrayList<>();

        // Voyage
        this.voyageStruct = new VoyageStruct();
    }

    // Constructor \\

    public void constructor(
            VehicleHandle vehicleHandle,
            WorldHandle worldHandle,
            Vector3 position,
            long chunkCoordinate,
            Quaternion orientation,
            VehicleFlightInstance vehicleFlightInstance) {

        // Internal
        this.vehicleHandle = vehicleHandle;
        this.worldHandle = worldHandle;

        // Building
        this.fittedPartCount = vehicleHandle.getPartCount();

        // Pose
        this.worldPositionStruct.setPosition(position);
        this.worldPositionStruct.setChunkCoordinate(chunkCoordinate);
        this.orientation.set(orientation).normalize();
        refreshRotation();

        // Sea
        int columnCount = vehicleHandle.getHull().getColumns().size();

        this.columnSurfaces = new float[columnCount];
        this.columnMotion = new float[columnCount * EngineSetting.AXIS_COUNT];
        Arrays.fill(columnSurfaces, WorldSetting.LIQUID_NO_SURFACE);

        // Rig
        this.braceAngles = new float[vehicleHandle.getMastCount()];
        this.sailHoists = new float[vehicleHandle.getSailCount()];
        this.sailsSet = new boolean[vehicleHandle.getSailCount()];

        // Cloth
        int clothFloats = vehicleHandle.getClothCount() * VehicleSetting.VEHICLE_CLOTH_POINTS
                * EngineSetting.AXIS_COUNT;

        this.clothPoints = new float[clothFloats];
        this.clothPrevious = new float[clothFloats];

        // Doors
        this.doorOpenings = new float[vehicleHandle.getDoorCount()];
        this.doorsOpen = new boolean[vehicleHandle.getDoorCount()];

        // Mooring
        int anchorCount = vehicleHandle.getAnchorCount();
        int cableFloats = anchorCount * VehicleSetting.VEHICLE_CABLE_POINTS * EngineSetting.AXIS_COUNT;

        this.anchorPayouts = new float[anchorCount];
        this.anchorsHolding = new boolean[anchorCount];
        this.holdChunks = new long[anchorCount];
        this.holdPoints = new float[anchorCount * EngineSetting.AXIS_COUNT];
        this.cablePoints = new float[cableFloats];
        this.cablePrevious = new float[cableFloats];

        // Flight
        this.vehicleFlightInstance = vehicleFlightInstance;
    }

    // Building \\

    public void setFittedPartCount(int fittedPartCount) {
        this.fittedPartCount = fittedPartCount;
    }

    // Pose \\

    public void refreshRotation() {
        orientation.toMatrix(rotation);
    }

    public void setWorldHandle(WorldHandle worldHandle) {
        this.worldHandle = worldHandle;
    }

    // Forces \\

    public void clearForces() {

        force.set(0f, 0f, 0f);
        torque.set(0f, 0f, 0f);
    }

    public void applyForce(
            float forceX,
            float forceY,
            float forceZ,
            float offsetX,
            float offsetY,
            float offsetZ) {

        force.add(forceX, forceY, forceZ);
        torque.add(
                offsetY * forceZ - offsetZ * forceY,
                offsetZ * forceX - offsetX * forceZ,
                offsetX * forceY - offsetY * forceX);
    }

    // Helm \\

    public void setHelmsman(EntityInstance helmsmanEntityInstance) {

        this.helmsmanEntityInstance = helmsmanEntityInstance;
        this.wheelInput = 0f;
        this.throttleInput = 0f;
        this.liftInput = 0f;
    }

    public void setWheelInput(float wheelInput) {
        this.wheelInput = wheelInput;
    }

    public void setRudderAngle(float rudderAngle) {
        this.rudderAngle = rudderAngle;
    }

    // Drive \\

    public void setThrottle(float throttle) {
        this.throttle = throttle;
    }

    public void setThrottleInput(float throttleInput) {
        this.throttleInput = throttleInput;
    }

    public void setMotorTurn(float motorTurn) {
        this.motorTurn = motorTurn;
    }

    public void setLiftInput(float liftInput) {
        this.liftInput = liftInput;
    }

    public void setInflation(float inflation) {
        this.inflation = inflation;
    }

    // Rig \\

    public void setBraceAngle(int mastIndex, float braceAngle) {
        braceAngles[mastIndex] = braceAngle;
    }

    public void setSailHoist(int sailIndex, float hoist) {
        sailHoists[sailIndex] = hoist;
    }

    public void setSailSet(int sailIndex, boolean set) {
        sailsSet[sailIndex] = set;
    }

    // Doors \\

    public void setDoorOpening(int doorIndex, float opening) {
        doorOpenings[doorIndex] = opening;
    }

    public void setDoorOpen(int doorIndex, boolean open) {
        doorsOpen[doorIndex] = open;
    }

    // Mooring \\

    public void setAnchored(boolean anchored) {
        this.anchored = anchored;
    }

    public void setAnchorPayout(int anchorIndex, float payout) {
        anchorPayouts[anchorIndex] = payout;
    }

    public void setAnchorHolding(int anchorIndex, boolean holding, long chunkCoordinate, float x, float y, float z) {

        anchorsHolding[anchorIndex] = holding;
        holdChunks[anchorIndex] = chunkCoordinate;
        holdPoints[anchorIndex * EngineSetting.AXIS_COUNT] = x;
        holdPoints[anchorIndex * EngineSetting.AXIS_COUNT + 1] = y;
        holdPoints[anchorIndex * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z] = z;
    }

    public void setCapstanTurn(float capstanTurn) {
        this.capstanTurn = capstanTurn;
    }

    // Cloth \\

    public void setClothClock(float clothClock) {
        this.clothClock = clothClock;
    }

    // Flooding \\

    public void setFlood(float flood) {
        this.flood = flood;
    }

    // Accessible \\

    public VehicleHandle getVehicleHandle() {
        return vehicleHandle;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public boolean isBuilding() {
        return vehicleHandle.isBuiltInCourses();
    }

    public int getFittedPartCount() {
        return fittedPartCount;
    }

    public boolean isFitted(int partIndex) {
        return partIndex < fittedPartCount;
    }

    public WorldPositionStruct getWorldPositionStruct() {
        return worldPositionStruct;
    }

    public Quaternion getOrientation() {
        return orientation;
    }

    public Matrix4 getRotation() {
        return rotation;
    }

    public Vector3 getVelocity() {
        return velocity;
    }

    public Vector3 getAngularVelocity() {
        return angularVelocity;
    }

    public Vector3 getForce() {
        return force;
    }

    public Vector3 getTorque() {
        return torque;
    }

    public float[] getColumnSurfaces() {
        return columnSurfaces;
    }

    public float[] getColumnMotion() {
        return columnMotion;
    }

    public EntityInstance getHelmsman() {
        return helmsmanEntityInstance;
    }

    public float getWheelInput() {
        return wheelInput;
    }

    public float getRudderAngle() {
        return rudderAngle;
    }

    public float getThrottle() {
        return throttle;
    }

    public float getThrottleInput() {
        return throttleInput;
    }

    public float getMotorTurn() {
        return motorTurn;
    }

    public float getLiftInput() {
        return liftInput;
    }

    public float getInflation() {
        return inflation;
    }

    public float getBraceAngle(int mastIndex) {
        return braceAngles[mastIndex];
    }

    public float getSailHoist(int sailIndex) {
        return sailHoists[sailIndex];
    }

    public boolean isSailSet(int sailIndex) {
        return sailsSet[sailIndex];
    }

    public float getDoorOpening(int doorIndex) {
        return doorOpenings[doorIndex];
    }

    public boolean isDoorOpen(int doorIndex) {
        return doorsOpen[doorIndex];
    }

    public boolean isAnchored() {
        return anchored;
    }

    public boolean isMoored() {

        for (int i = 0; i < anchorPayouts.length; i++)
            if (anchorPayouts[i] > 0f)
                return true;

        return anchored && anchorPayouts.length > 0;
    }

    public float getAnchorPayout(int anchorIndex) {
        return anchorPayouts[anchorIndex];
    }

    public boolean isAnchorHolding(int anchorIndex) {
        return anchorsHolding[anchorIndex];
    }

    public long getHoldChunk(int anchorIndex) {
        return holdChunks[anchorIndex];
    }

    public float getHoldPoint(int anchorIndex, int axis) {
        return holdPoints[anchorIndex * EngineSetting.AXIS_COUNT + axis];
    }

    public float[] getCablePoints() {
        return cablePoints;
    }

    public float[] getCablePrevious() {
        return cablePrevious;
    }

    public float getCapstanTurn() {
        return capstanTurn;
    }

    public float getClothClock() {
        return clothClock;
    }

    public float[] getClothPoints() {
        return clothPoints;
    }

    public float[] getClothPrevious() {
        return clothPrevious;
    }

    public float getFlood() {
        return flood;
    }

    public ObjectArrayList<VehicleCargoInstance> getCargo() {
        return cargo;
    }

    public VoyageStruct getVoyage() {
        return voyageStruct;
    }

    public VehicleFlightInstance getFlight() {
        return vehicleFlightInstance;
    }
}
