package application.bootstrap.vehiclepipeline.vehicle;

import java.util.Arrays;

import application.bootstrap.entitypipeline.entity.EntityInstance;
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
     * about its centre of mass before VehicleMotionBranch integrates them.
     * It carries the sea it last sampled under each hull column, who stands
     * at its helm and where its rudder lies, the throttle its motors run at
     * and how far their blades have turned, how far its envelope is inflated
     * and toward what, how far each mast's yards are braced and each sail is
     * set, every point of its cloth, how far each door stands open and
     * whether it is opening or shutting, whether its anchors are let go, how
     * much cable each has out, whether each holds the bottom and where, every
     * point of each cable and how far the capstan has turned, how much water
     * it has taken on, and the cargo set down aboard. Cloth and cable points
     * are model blocks, three floats each, the step before kept beside them.
     * Spawned and owned by VehicleManager.
     */

    // Internal
    private VehicleHandle vehicleHandle;
    private WorldHandle worldHandle;

    // Pose
    private WorldPositionStruct worldPositionStruct;
    private Quaternion orientation;
    private Matrix4 rotation;

    // Motion
    private Vector3 velocity;
    private Vector3 angularVelocity;

    // Forces — world axes, torque about the centre of mass
    private Vector3 force;
    private Vector3 torque;

    // Sea — the surface over each column, and the water's motion there, three floats each
    private float[] columnSurfaces;
    private float[] columnMotion;

    // Helm
    private EntityInstance helmsman;
    private float wheelInput;
    private float rudderAngle;

    // Drive — the throttle from full astern to full ahead, how far the blades have turned, the input raising or
    // lowering the envelope's inflation, and the inflation it stands at and is brought toward
    private float throttle;
    private float throttleInput;
    private float motorTurn;
    private float liftInput;
    private float inflation;
    private float inflationTarget;

    // Rig
    private float[] braceAngles;
    private float[] sailHoists;
    private boolean[] sailsSet;

    // Cloth — every point of every piece of cloth, row after row from its pinned edge, and where each stood a step
    // before
    private float[] clothPoints;
    private float[] clothPrevious;
    private float clothClock;

    // Doors
    private float[] doorOpenings;
    private boolean[] doorsOpen;

    // Mooring — the cable each anchor has out, whether it holds the bottom and the world point it holds at, every
    // point of every cable from its hawse to its anchor and where each stood a step before, and the capstan's turn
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
    }

    // Constructor \\

    public void constructor(
            VehicleHandle vehicleHandle,
            WorldHandle worldHandle,
            Vector3 position,
            long chunkCoordinate,
            Quaternion orientation) {

        // Internal
        this.vehicleHandle = vehicleHandle;
        this.worldHandle = worldHandle;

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
        int clothFloats = vehicleHandle.getClothCount() * EngineSetting.VEHICLE_CLOTH_POINTS * EngineSetting.AXIS_COUNT;
        this.clothPoints = new float[clothFloats];
        this.clothPrevious = new float[clothFloats];

        // Doors
        this.doorOpenings = new float[vehicleHandle.getDoorCount()];
        this.doorsOpen = new boolean[vehicleHandle.getDoorCount()];

        // Mooring
        int anchorCount = vehicleHandle.getAnchorCount();
        int cableFloats = anchorCount * EngineSetting.VEHICLE_CABLE_POINTS * EngineSetting.AXIS_COUNT;
        this.anchorPayouts = new float[anchorCount];
        this.anchorsHolding = new boolean[anchorCount];
        this.holdChunks = new long[anchorCount];
        this.holdPoints = new float[anchorCount * EngineSetting.AXIS_COUNT];
        this.cablePoints = new float[cableFloats];
        this.cablePrevious = new float[cableFloats];
    }

    // Pose \\

    // The rotation matrix always follows the orientation — the one place it is rebuilt
    public void refreshRotation() {
        orientation.toMatrix(rotation);
    }

    // Forces \\

    public void clearForces() {
        force.set(0f, 0f, 0f);
        torque.set(0f, 0f, 0f);
    }

    // A force in world axes acting at an offset in blocks from the centre of mass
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

    public void setHelmsman(EntityInstance helmsman) {
        this.helmsman = helmsman;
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

    public void setInflationTarget(float inflationTarget) {
        this.inflationTarget = inflationTarget;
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

    // An anchor biting the bottom at a chunk-local world point, or let go of it
    public void setAnchorHolding(int anchorIndex, boolean holding, long chunkCoordinate, float x, float y, float z) {

        anchorsHolding[anchorIndex] = holding;
        holdChunks[anchorIndex] = chunkCoordinate;
        holdPoints[anchorIndex * EngineSetting.AXIS_COUNT] = x;
        holdPoints[anchorIndex * EngineSetting.AXIS_COUNT + 1] = y;
        holdPoints[anchorIndex * EngineSetting.AXIS_COUNT + 2] = z;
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
        return helmsman;
    }

    public boolean hasHelmsman() {
        return helmsman != null;
    }

    public float getWheelInput() {
        return wheelInput;
    }

    public float getRudderAngle() {
        return rudderAngle;
    }

    // The throttle the motors run at, from -VEHICLE_MOTOR_ASTERN_SHARE full astern to 1 full ahead
    public float getThrottle() {
        return throttle;
    }

    // The helmsman's input on the throttle, 1 opening it ahead, -1 closing it astern, 0 holding it
    public float getThrottleInput() {
        return throttleInput;
    }

    // How far, in radians, every motor's blades have turned
    public float getMotorTurn() {
        return motorTurn;
    }

    // The helmsman's input on the envelope, 1 letting gas in, -1 letting it out, 0 holding it
    public float getLiftInput() {
        return liftInput;
    }

    // How full the envelope stands, from 0 empty to 1 full
    public float getInflation() {
        return inflation;
    }

    public float getInflationTarget() {
        return inflationTarget;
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

    // How far a door stands open, from 0 shut to 1 fully open
    public float getDoorOpening(int doorIndex) {
        return doorOpenings[doorIndex];
    }

    // Whether a door is opening or stands open, rather than shutting or shut
    public boolean isDoorOpen(int doorIndex) {
        return doorsOpen[doorIndex];
    }

    // True while the anchors are let go, whether or not they have reached the bottom
    public boolean isAnchored() {
        return anchored;
    }

    // True while any anchor has cable out, so the vehicle is not yet free to answer its helm
    public boolean isMoored() {

        for (int i = 0; i < anchorPayouts.length; i++)
            if (anchorPayouts[i] > 0f)
                return true;

        return anchored && anchorPayouts.length > 0;
    }

    // How many blocks of cable an anchor has out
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

    // How far, in radians, the capstan has turned as cable ran over it
    public float getCapstanTurn() {
        return capstanTurn;
    }

    // The seconds the cloth has been stepped through, the clock a flag flutters by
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
}
