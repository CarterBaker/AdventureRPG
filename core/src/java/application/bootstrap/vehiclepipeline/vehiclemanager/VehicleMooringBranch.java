package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.util.VehicleVerletUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHullStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.LiquidColumnUtility;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

class VehicleMooringBranch extends BranchPackage {

    /*
     * Anchoring, and the pose a vehicle enters the world in. Every anchor pays out cable on its own once the anchors
     * are let go, sinking under its own weight until it bites the bottom or its cable runs out, so in water deeper than
     * its reach it only hangs; one that bites lets out a little more, as a scope of cable, and holds there. Weighing
     * hauls every cable in until each anchor hangs at its cathead again, and the capstan turns with the cable as it
     * runs. Each cable is a chain of points from its hawse to its anchor, stepped as a Verlet rope in the vehicle's
     * model frame under gravity, kept to its length and out of the ground, so it hangs, swings and lies as a chain
     * does. An anchor that holds pulls the hawse back whenever the hull drifts farther than its cable, and drags
     * against the hull's drift and swing as much as its share of the anchors that hold, so a hull at anchor stays where
     * it lies yet still floats, rolls and heaves with the sea. A vehicle enters the world level, its bow on the heading
     * given and its design waterline on the still water under it, or where it was put when there is no water there,
     * every anchor already lying on the bottom where it can reach it.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private TideManager tideManager;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 hawseScratch;
    private Vector3 pointScratch;
    private WorldPositionStruct pointScratchWorldPositionStruct;
    private Vector3 gravityScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.offsetScratch = new Vector3();
        this.hawseScratch = new Vector3();
        this.pointScratch = new Vector3();
        this.pointScratchWorldPositionStruct = new WorldPositionStruct();
        this.gravityScratch = new Vector3();
    }

    @Override
    protected void get() {

        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.tideManager = get(TideManager.class);
    }

    // Anchor \\

    void dropAnchor(VehicleInstance vehicleInstance) {
        vehicleInstance.setAnchored(true);
    }

    void weighAnchor(VehicleInstance vehicleInstance) {
        vehicleInstance.setAnchored(false);
    }

    // Settle \\

    void settleAnchors(VehicleInstance vehicleInstance) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        float reach = vehicleHandle.getHandling().getAnchorReach();

        for (int anchorIndex = 0; anchorIndex < vehicleHandle.getAnchorCount(); anchorIndex++) {

            resolveHawse(vehicleHandle.getAnchor(anchorIndex), hawseScratch);

            float depth = vehicleInstance.isAnchored() ? findBottom(vehicleInstance, hawseScratch, reach) : 0f;
            float payout = !vehicleInstance.isAnchored() ? 0f
                    : depth > 0f ? Math.min(reach, depth * VehicleSetting.VEHICLE_ANCHOR_SCOPE) : reach;
            float hang = depth > 0f ? depth : payout;

            vehicleInstance.setAnchorPayout(anchorIndex, payout);

            if (depth > 0f)
                holdAt(vehicleInstance, anchorIndex, hawseScratch.x, hawseScratch.y - depth, hawseScratch.z);

            layCable(vehicleInstance, anchorIndex, hawseScratch, hang);
        }
    }

    private float findBottom(VehicleInstance vehicleInstance, Vector3 hawse, float reach) {

        float step = GeometrySetting.SUB_BLOCK_SIZE;

        for (float drop = step; drop <= reach; drop += step) {

            VehicleSpaceUtility.modelToOffset(vehicleInstance, hawse.x, hawse.y, hawse.z, offsetScratch);
            offsetScratch.y -= drop;

            if (isGround(vehicleInstance, offsetScratch))
                return drop;
        }

        return 0f;
    }

    private void layCable(VehicleInstance vehicleInstance, int anchorIndex, Vector3 hawse, float length) {

        float[] points = vehicleInstance.getCablePoints();
        float[] previous = vehicleInstance.getCablePrevious();
        int count = VehicleSetting.VEHICLE_CABLE_POINTS;

        VehicleSpaceUtility.toModelDirection(vehicleInstance, 0f, -1f, 0f, gravityScratch);

        for (int i = 0; i < count; i++) {

            float along = length * i / (count - 1);
            int base = (anchorIndex * count + i) * EngineSetting.AXIS_COUNT;

            points[base] = hawse.x + gravityScratch.x * along;
            points[base + 1] = hawse.y + gravityScratch.y * along;
            points[base + EngineSetting.AXIS_Z] = hawse.z + gravityScratch.z * along;
            previous[base] = points[base];
            previous[base + 1] = points[base + 1];
            previous[base + EngineSetting.AXIS_Z] = points[base + EngineSetting.AXIS_Z];
        }
    }

    // Step \\

    void stepAnchors(VehicleInstance vehicleInstance, float timeStep) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        float reach = vehicleHandle.getHandling().getAnchorReach();
        float ran = 0f;

        VehicleSpaceUtility.toModelDirection(vehicleInstance, 0f, -PhysicsSetting.GRAVITY_FORCE * timeStep * timeStep,
                0f,
                gravityScratch);

        for (int anchorIndex = 0; anchorIndex < vehicleHandle.getAnchorCount(); anchorIndex++) {

            resolveHawse(vehicleHandle.getAnchor(anchorIndex), hawseScratch);

            if (!vehicleInstance.isAnchored() && vehicleInstance.isAnchorHolding(anchorIndex))
                vehicleInstance.setAnchorHolding(anchorIndex, false, 0L, 0f, 0f, 0f);

            float payout = vehicleInstance.getAnchorPayout(anchorIndex);
            float target = resolvePayoutTarget(vehicleInstance, anchorIndex, reach);
            float rate = target > payout ? VehicleSetting.VEHICLE_ANCHOR_PAYOUT_RATE
                    : VehicleSetting.VEHICLE_ANCHOR_HAUL_RATE;
            float next = payout + Math.clamp(target - payout, -rate * timeStep, rate * timeStep);

            ran += Math.abs(next - payout);
            vehicleInstance.setAnchorPayout(anchorIndex, next);
            stepCable(vehicleInstance, anchorIndex, hawseScratch, next);

            if (vehicleInstance.isAnchored() && !vehicleInstance.isAnchorHolding(anchorIndex) && next > 0f)
                biteBottom(vehicleInstance, anchorIndex);
        }

        vehicleInstance.setCapstanTurn((vehicleInstance.getCapstanTurn()
                + ran * VehicleSetting.VEHICLE_CAPSTAN_TURNS_PER_BLOCK * (vehicleInstance.isAnchored() ? 1f : -1f))
                % VehicleSetting.VEHICLE_FULL_TURN);
    }

    private float resolvePayoutTarget(VehicleInstance vehicleInstance, int anchorIndex, float reach) {

        if (!vehicleInstance.isAnchored())
            return 0f;

        if (!vehicleInstance.isAnchorHolding(anchorIndex))
            return reach;

        VehicleSpaceUtility.modelToOffset(vehicleInstance, hawseScratch.x, hawseScratch.y, hawseScratch.z,
                offsetScratch);

        float depth = vehicleInstance.getWorldPositionStruct().getPosition().y + offsetScratch.y
                - vehicleInstance.getHoldPoint(anchorIndex, EngineSetting.AXIS_Y);

        return Math.clamp(depth * VehicleSetting.VEHICLE_ANCHOR_SCOPE, 0f, reach);
    }

    private void stepCable(VehicleInstance vehicleInstance, int anchorIndex, Vector3 hawse, float payout) {

        float[] points = vehicleInstance.getCablePoints();
        float[] previous = vehicleInstance.getCablePrevious();
        int count = VehicleSetting.VEHICLE_CABLE_POINTS;
        int first = anchorIndex * count * EngineSetting.AXIS_COUNT;
        int last = first + (count - 1) * EngineSetting.AXIS_COUNT;
        boolean holding = vehicleInstance.isAnchorHolding(anchorIndex);
        float link = payout / (count - 1);

        if (payout <= 0f) {
            layCable(vehicleInstance, anchorIndex, hawse, 0f);
            return;
        }

        for (int base = first + EngineSetting.AXIS_COUNT; base <= last; base += EngineSetting.AXIS_COUNT)
            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

                float point = points[base + axis];
                float pull = axis == 0 ? gravityScratch.x : axis == 1 ? gravityScratch.y : gravityScratch.z;

                points[base + axis] = point + (point - previous[base + axis]) * VehicleSetting.VEHICLE_CABLE_DAMPING
                        + pull;
                previous[base + axis] = point;
            }

        if (holding)
            resolveHoldModel(vehicleInstance, anchorIndex, pointScratch);

        for (int iteration = 0; iteration < VehicleSetting.VEHICLE_ROPE_ITERATIONS; iteration++) {

            setPoint(points, first, hawse.x, hawse.y, hawse.z);

            if (holding)
                setPoint(points, last, pointScratch.x, pointScratch.y, pointScratch.z);

            for (int base = first; base < last; base += EngineSetting.AXIS_COUNT)
                VehicleVerletUtility.holdLink(points, base, base + EngineSetting.AXIS_COUNT, link, base == first,
                        holding && base + EngineSetting.AXIS_COUNT == last);
        }

        for (int base = first + EngineSetting.AXIS_COUNT; base <= last; base += EngineSetting.AXIS_COUNT)
            keepAboveGround(vehicleInstance, points, previous, base);
    }

    private void keepAboveGround(VehicleInstance vehicleInstance, float[] points, float[] previous, int base) {

        VehicleSpaceUtility.modelToOffset(vehicleInstance, points[base], points[base + 1],
                points[base + EngineSetting.AXIS_Z], offsetScratch);

        if (!isGround(vehicleInstance, offsetScratch))
            return;

        points[base] = previous[base];
        points[base + 1] = previous[base + 1];
        points[base + EngineSetting.AXIS_Z] = previous[base + EngineSetting.AXIS_Z];
    }

    private void biteBottom(VehicleInstance vehicleInstance, int anchorIndex) {

        float[] points = vehicleInstance.getCablePoints();
        int last = (anchorIndex * VehicleSetting.VEHICLE_CABLE_POINTS + VehicleSetting.VEHICLE_CABLE_POINTS - 1)
                * EngineSetting.AXIS_COUNT;

        VehicleSpaceUtility.modelToOffset(vehicleInstance, points[last], points[last + 1],
                points[last + EngineSetting.AXIS_Z], offsetScratch);
        offsetScratch.y -= VehicleSetting.VEHICLE_ANCHOR_BITE;

        if (!isGround(vehicleInstance, offsetScratch))
            return;

        offsetScratch.y += VehicleSetting.VEHICLE_ANCHOR_BITE;
        holdAtOffset(vehicleInstance, anchorIndex, offsetScratch);
    }

    // Forces \\

    void applyForces(VehicleInstance vehicleInstance) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        int anchorCount = vehicleHandle.getAnchorCount();

        if (anchorCount == 0)
            return;

        VehicleHullStruct vehicleHullStruct = vehicleHandle.getHull();
        float share = vehicleHullStruct.getMass() / anchorCount;
        int holding = 0;

        for (int anchorIndex = 0; anchorIndex < anchorCount; anchorIndex++) {

            if (!vehicleInstance.isAnchorHolding(anchorIndex))
                continue;

            holding++;
            pullHawse(vehicleInstance, anchorIndex, share);
        }

        if (holding == 0)
            return;

        float hold = vehicleHandle.getHandling().getAnchorHold() * holding / anchorCount;
        Vector3 velocity = vehicleInstance.getVelocity();
        Vector3 spin = vehicleInstance.getAngularVelocity();
        float drift = hold * vehicleHullStruct.getMass();

        vehicleInstance.applyForce(-velocity.x * drift, 0f, -velocity.z * drift, 0f, 0f, 0f);
        vehicleInstance.getTorque().add(0f, -spin.y * hold * vehicleHullStruct.getInertia().y, 0f);
    }

    private void pullHawse(VehicleInstance vehicleInstance, int anchorIndex, float share) {

        resolveHawse(vehicleInstance.getVehicleHandle().getAnchor(anchorIndex), hawseScratch);
        VehicleSpaceUtility.modelToOffset(vehicleInstance, hawseScratch.x, hawseScratch.y, hawseScratch.z,
                offsetScratch);
        VehicleSpaceUtility.toOffset(
                vehicleInstance,
                vehicleInstance.getHoldChunk(anchorIndex),
                vehicleInstance.getHoldPoint(anchorIndex, EngineSetting.AXIS_X),
                vehicleInstance.getHoldPoint(anchorIndex, EngineSetting.AXIS_Y),
                vehicleInstance.getHoldPoint(anchorIndex, EngineSetting.AXIS_Z),
                pointScratch).subtract(offsetScratch);

        float length = pointScratch.length();
        float stretch = length - vehicleInstance.getAnchorPayout(anchorIndex);

        if (stretch <= 0f || length < EngineSetting.DIVISION_EPSILON)
            return;

        pointScratch.multiply(1f / length);

        Vector3 velocity = vehicleInstance.getVelocity();
        Vector3 spin = vehicleInstance.getAngularVelocity();
        float pointX = velocity.x + spin.y * offsetScratch.z - spin.z * offsetScratch.y;
        float pointY = velocity.y + spin.z * offsetScratch.x - spin.x * offsetScratch.z;
        float pointZ = velocity.z + spin.x * offsetScratch.y - spin.y * offsetScratch.x;
        float away = -(pointX * pointScratch.x + pointY * pointScratch.y + pointZ * pointScratch.z);
        float pull = share * (VehicleSetting.VEHICLE_ANCHOR_CABLE_STIFFNESS * stretch
                + VehicleSetting.VEHICLE_ANCHOR_CABLE_DAMPING * Math.max(away, 0f));

        vehicleInstance.applyForce(
                pointScratch.x * pull, pointScratch.y * pull, pointScratch.z * pull,
                offsetScratch.x, offsetScratch.y, offsetScratch.z);
    }

    // Hold \\

    static Vector3 resolveHawse(VehiclePartStruct anchorVehiclePartStruct, Vector3 out) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return out.set(
                (anchorVehiclePartStruct.getMinX() + anchorVehiclePartStruct.getMaxX()) * EngineSetting.HALF * scale,
                anchorVehiclePartStruct.getMaxY() * scale,
                (anchorVehiclePartStruct.getMinZ() + anchorVehiclePartStruct.getMaxZ()) * EngineSetting.HALF * scale);
    }

    private Vector3 resolveHoldModel(VehicleInstance vehicleInstance, int anchorIndex, Vector3 out) {
        return VehicleSpaceUtility.toModel(
                vehicleInstance,
                vehicleInstance.getHoldChunk(anchorIndex),
                vehicleInstance.getHoldPoint(anchorIndex, EngineSetting.AXIS_X),
                vehicleInstance.getHoldPoint(anchorIndex, EngineSetting.AXIS_Y),
                vehicleInstance.getHoldPoint(anchorIndex, EngineSetting.AXIS_Z),
                out);
    }

    private void holdAt(VehicleInstance vehicleInstance, int anchorIndex, float x, float y, float z) {
        holdAtOffset(vehicleInstance, anchorIndex,
                VehicleSpaceUtility.modelToOffset(vehicleInstance, x, y, z, offsetScratch));
    }

    private void holdAtOffset(VehicleInstance vehicleInstance, int anchorIndex, Vector3 offset) {

        Vector3 position = vehicleInstance.getWorldPositionStruct().getPosition();
        float x = position.x + offset.x;
        float z = position.z + offset.z;

        vehicleInstance.setAnchorHolding(
                anchorIndex,
                true,
                VehicleSpaceUtility.toChunkCoordinate(vehicleInstance, x, z),
                VehicleSpaceUtility.toChunkLocal(x),
                position.y + offset.y,
                VehicleSpaceUtility.toChunkLocal(z));
    }

    private boolean isGround(VehicleInstance vehicleInstance, Vector3 offset) {

        Vector3 position = vehicleInstance.getWorldPositionStruct().getPosition();

        return SubBlockSampleUtility.isSolid(
                worldStreamManager,
                blockManager,
                vehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                SubBlockSampleUtility.toSub(position.x + offset.x),
                SubBlockSampleUtility.toSub(position.y + offset.y),
                SubBlockSampleUtility.toSub(position.z + offset.z));
    }

    // Pose \\

    Quaternion resolveLevelOrientation(float heading, Quaternion out) {
        return out.setFromAxisAngle(0f, 1f, 0f, heading - EngineSetting.QUARTER_TURN_RADIANS);
    }

    float resolveRestHeight(VehicleInstance vehicleInstance) {

        VehicleHullStruct vehicleHullStruct = vehicleInstance.getVehicleHandle().getHull();
        float surface = sampleStillSurface(vehicleInstance.getWorldPositionStruct());

        if (Float.isNaN(surface))
            return vehicleInstance.getWorldPositionStruct().getPosition().y;

        vehicleInstance.getOrientation().transform(offsetScratch.set(vehicleHullStruct.getCenterOfMass()));

        return surface - vehicleHullStruct.getDraft() + offsetScratch.y;
    }

    private float sampleStillSurface(WorldPositionStruct pointWorldPositionStruct) {

        ChunkInstance chunkInstance =
                worldStreamManager.getChunkInstance(pointWorldPositionStruct.getChunkCoordinate());

        if (chunkInstance == null)
            return WorldSetting.LIQUID_NO_SURFACE;

        Vector3 position = pointWorldPositionStruct.getPosition();
        int blockX = Math.floorMod((int) Math.floor(position.x), EngineSetting.CHUNK_SIZE);
        int blockZ = Math.floorMod((int) Math.floor(position.z), EngineSetting.CHUNK_SIZE);
        float tide = tideManager.getSurfaceHeightBlocks();
        int waterY = LiquidColumnUtility.findWaterY(chunkInstance, blockManager, blockX, (int) Math.floor(tide), blockZ,
                tide);

        if (waterY == EngineSetting.INDEX_NOT_FOUND)
            return WorldSetting.LIQUID_NO_SURFACE;

        if (LiquidColumnUtility.isTidal(chunkInstance, blockX, waterY, blockZ))
            return tide;

        return LiquidColumnUtility.findSurfaceHeight(chunkInstance, blockManager, blockX, waterY, blockZ);
    }

    float measureDepth(VehicleInstance vehicleInstance, float x, float z) {

        pointScratchWorldPositionStruct.setChunkCoordinate(
                VehicleSpaceUtility.toChunkCoordinate(vehicleInstance, x, z));
        pointScratchWorldPositionStruct.getPosition().set(
                VehicleSpaceUtility.toChunkLocal(x), 0f, VehicleSpaceUtility.toChunkLocal(z));

        float surface = sampleStillSurface(pointScratchWorldPositionStruct);

        if (Float.isNaN(surface))
            return 0f;

        return surface - LiquidColumnUtility.findFloorHeight(
                worldStreamManager.getChunkInstance(pointScratchWorldPositionStruct.getChunkCoordinate()),
                blockManager,
                (int) pointScratchWorldPositionStruct.getPosition().x,
                (int) Math.ceil(surface) - 1,
                (int) pointScratchWorldPositionStruct.getPosition().z,
                0);
    }

    // Utility \\

    private static void setPoint(float[] points, int base, float x, float y, float z) {

        points[base] = x;
        points[base + 1] = y;
        points[base + EngineSetting.AXIS_Z] = z;
    }
}
