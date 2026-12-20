package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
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
     * Anchoring, and the pose a vehicle enters the world in. Every anchor
     * pays out cable on its own once the anchors are let go, sinking under
     * its own weight until it bites the bottom or its cable runs out, so in
     * water deeper than its reach it only hangs; one that bites lets out a
     * little more, as a scope of cable, and holds there. Weighing hauls
     * every cable in until each anchor hangs at its cathead again, and the
     * capstan turns with the cable as it runs. Each cable is a chain of
     * points from its hawse to its anchor, stepped as a Verlet rope in the
     * vehicle's model frame under gravity, kept to its length and out of the
     * ground, so it hangs, swings and lies as a chain does. An anchor that
     * holds pulls the hawse back whenever the hull drifts farther than its
     * cable, and drags against the hull's drift and swing as much as its
     * share of the anchors that hold, so a hull at anchor stays where it lies
     * yet still floats, rolls and heaves with the sea. A vehicle enters the
     * world level, its bow on the heading given and its design waterline on
     * the still water under it, or where it was put when there is no water
     * there, every anchor already lying on the bottom where it can reach it.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private TideManager tideManager;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 hawseScratch;
    private Vector3 pointScratch;
    private Vector3 gravityScratch;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.offsetScratch = new Vector3();
        this.hawseScratch = new Vector3();
        this.pointScratch = new Vector3();
        this.gravityScratch = new Vector3();
    }

    @Override
    protected void get() {
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.tideManager = get(TideManager.class);
    }

    // Anchor \\

    void dropAnchor(VehicleInstance vehicle) {
        vehicle.setAnchored(true);
    }

    void weighAnchor(VehicleInstance vehicle) {
        vehicle.setAnchored(false);
    }

    // Settle \\

    // Every anchor laid at once where it would come to rest: let go, on the bottom straight under its hawse with a
    // scope of cable out where its cable reaches it, else hanging at the full length of its cable; aboard, at its
    // cathead
    void settleAnchors(VehicleInstance vehicle) {

        VehicleHandle vehicleHandle = vehicle.getVehicleHandle();
        float reach = vehicleHandle.getHandling().getAnchorReach();

        for (int anchorIndex = 0; anchorIndex < vehicleHandle.getAnchorCount(); anchorIndex++) {

            resolveHawse(vehicleHandle.getAnchor(anchorIndex), hawseScratch);

            float depth = vehicle.isAnchored() ? findBottom(vehicle, hawseScratch, reach) : 0f;
            float payout = !vehicle.isAnchored() ? 0f
                    : depth > 0f ? Math.min(reach, depth * EngineSetting.VEHICLE_ANCHOR_SCOPE) : reach;
            float hang = depth > 0f ? depth : payout;

            vehicle.setAnchorPayout(anchorIndex, payout);

            if (depth > 0f)
                holdAt(vehicle, anchorIndex, hawseScratch.x, hawseScratch.y - depth, hawseScratch.z);

            layCable(vehicle, anchorIndex, hawseScratch, hang);
        }
    }

    // How far below a model point the bottom lies within a reach, straight down in the world; zero when it lies
    // deeper
    private float findBottom(VehicleInstance vehicle, Vector3 hawse, float reach) {

        float step = GeometrySetting.SUB_BLOCK_SIZE;

        for (float drop = step; drop <= reach; drop += step) {

            VehicleSpaceUtility.modelToOffset(vehicle, hawse.x, hawse.y, hawse.z, offsetScratch);
            offsetScratch.y -= drop;

            if (isGround(vehicle, offsetScratch))
                return drop;
        }

        return 0f;
    }

    // A cable laid straight down in the world from its hawse by a length, every point at rest
    private void layCable(VehicleInstance vehicle, int anchorIndex, Vector3 hawse, float length) {

        float[] points = vehicle.getCablePoints();
        float[] previous = vehicle.getCablePrevious();
        int count = EngineSetting.VEHICLE_CABLE_POINTS;

        VehicleSpaceUtility.toModelDirection(vehicle, 0f, -1f, 0f, gravityScratch);

        for (int i = 0; i < count; i++) {

            float along = length * i / (count - 1);
            int base = (anchorIndex * count + i) * EngineSetting.AXIS_COUNT;

            points[base] = hawse.x + gravityScratch.x * along;
            points[base + 1] = hawse.y + gravityScratch.y * along;
            points[base + 2] = hawse.z + gravityScratch.z * along;
            previous[base] = points[base];
            previous[base + 1] = points[base + 1];
            previous[base + 2] = points[base + 2];
        }
    }

    // Step \\

    // Every anchor's cable paid out toward the bottom or hauled in, breaking out of the bottom as the anchors are
    // weighed, the capstan turned by the cable that ran over it, and every cable stepped as a rope
    void stepAnchors(VehicleInstance vehicle, float timeStep) {

        VehicleHandle vehicleHandle = vehicle.getVehicleHandle();
        float reach = vehicleHandle.getHandling().getAnchorReach();
        float ran = 0f;

        VehicleSpaceUtility.toModelDirection(vehicle, 0f, -PhysicsSetting.GRAVITY_FORCE * timeStep * timeStep, 0f,
                gravityScratch);

        for (int anchorIndex = 0; anchorIndex < vehicleHandle.getAnchorCount(); anchorIndex++) {

            resolveHawse(vehicleHandle.getAnchor(anchorIndex), hawseScratch);

            if (!vehicle.isAnchored() && vehicle.isAnchorHolding(anchorIndex))
                vehicle.setAnchorHolding(anchorIndex, false, 0L, 0f, 0f, 0f);

            float payout = vehicle.getAnchorPayout(anchorIndex);
            float target = resolvePayoutTarget(vehicle, anchorIndex, reach);
            float rate = target > payout ? EngineSetting.VEHICLE_ANCHOR_PAYOUT_RATE
                    : EngineSetting.VEHICLE_ANCHOR_HAUL_RATE;
            float next = payout + clamp(target - payout, -rate * timeStep, rate * timeStep);

            ran += Math.abs(next - payout);
            vehicle.setAnchorPayout(anchorIndex, next);
            stepCable(vehicle, anchorIndex, hawseScratch, next);

            if (vehicle.isAnchored() && !vehicle.isAnchorHolding(anchorIndex) && next > 0f)
                biteBottom(vehicle, anchorIndex);
        }

        vehicle.setCapstanTurn((vehicle.getCapstanTurn()
                + ran * EngineSetting.VEHICLE_CAPSTAN_TURNS_PER_BLOCK * (vehicle.isAnchored() ? 1f : -1f))
                % EngineSetting.VEHICLE_FULL_TURN);
    }

    // How much cable an anchor is paid out to: none while the anchors are aboard, a scope of the depth from its
    // hawse down to its hold while it holds, so a hull drifting off it soon draws its cable taut, else all it has
    private float resolvePayoutTarget(VehicleInstance vehicle, int anchorIndex, float reach) {

        if (!vehicle.isAnchored())
            return 0f;

        if (!vehicle.isAnchorHolding(anchorIndex))
            return reach;

        VehicleSpaceUtility.modelToOffset(vehicle, hawseScratch.x, hawseScratch.y, hawseScratch.z, offsetScratch);

        float depth = vehicle.getWorldPositionStruct().getPosition().y + offsetScratch.y
                - vehicle.getHoldPoint(anchorIndex, EngineSetting.AXIS_Y);

        return clamp(depth * EngineSetting.VEHICLE_ANCHOR_SCOPE, 0f, reach);
    }

    // One cable stepped as a Verlet rope from its hawse: every free point carried on by its last motion, damped,
    // and pulled down; then held to its length link by link, its hawse fixed and its anchor fixed where it holds;
    // then kept out of the ground
    private void stepCable(VehicleInstance vehicle, int anchorIndex, Vector3 hawse, float payout) {

        float[] points = vehicle.getCablePoints();
        float[] previous = vehicle.getCablePrevious();
        int count = EngineSetting.VEHICLE_CABLE_POINTS;
        int first = anchorIndex * count * EngineSetting.AXIS_COUNT;
        int last = first + (count - 1) * EngineSetting.AXIS_COUNT;
        boolean holding = vehicle.isAnchorHolding(anchorIndex);
        float link = payout / (count - 1);

        if (payout <= 0f) {
            layCable(vehicle, anchorIndex, hawse, 0f);
            return;
        }

        for (int base = first + EngineSetting.AXIS_COUNT; base <= last; base += EngineSetting.AXIS_COUNT)
            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

                float point = points[base + axis];
                float pull = axis == 0 ? gravityScratch.x : axis == 1 ? gravityScratch.y : gravityScratch.z;

                points[base + axis] = point + (point - previous[base + axis]) * EngineSetting.VEHICLE_CABLE_DAMPING
                        + pull;
                previous[base + axis] = point;
            }

        if (holding)
            resolveHoldModel(vehicle, anchorIndex, pointScratch);

        for (int iteration = 0; iteration < EngineSetting.VEHICLE_ROPE_ITERATIONS; iteration++) {

            setPoint(points, first, hawse.x, hawse.y, hawse.z);

            if (holding)
                setPoint(points, last, pointScratch.x, pointScratch.y, pointScratch.z);

            for (int base = first; base < last; base += EngineSetting.AXIS_COUNT)
                VehicleVerletUtility.holdLink(points, base, base + EngineSetting.AXIS_COUNT, link, base == first,
                        holding && base + EngineSetting.AXIS_COUNT == last);
        }

        for (int base = first + EngineSetting.AXIS_COUNT; base <= last; base += EngineSetting.AXIS_COUNT)
            keepAboveGround(vehicle, points, previous, base);
    }

    // A point that has sunk into the ground put back where it stood a step before
    private void keepAboveGround(VehicleInstance vehicle, float[] points, float[] previous, int base) {

        VehicleSpaceUtility.modelToOffset(vehicle, points[base], points[base + 1], points[base + 2], offsetScratch);

        if (!isGround(vehicle, offsetScratch))
            return;

        points[base] = previous[base];
        points[base + 1] = previous[base + 1];
        points[base + 2] = previous[base + 2];
    }

    // An anchor whose crown has reached the bottom takes hold there
    private void biteBottom(VehicleInstance vehicle, int anchorIndex) {

        float[] points = vehicle.getCablePoints();
        int last = (anchorIndex * EngineSetting.VEHICLE_CABLE_POINTS + EngineSetting.VEHICLE_CABLE_POINTS - 1)
                * EngineSetting.AXIS_COUNT;

        VehicleSpaceUtility.modelToOffset(vehicle, points[last], points[last + 1], points[last + 2], offsetScratch);
        offsetScratch.y -= EngineSetting.VEHICLE_ANCHOR_BITE;

        if (!isGround(vehicle, offsetScratch))
            return;

        offsetScratch.y += EngineSetting.VEHICLE_ANCHOR_BITE;
        holdAtOffset(vehicle, anchorIndex, offsetScratch);
    }

    // Forces \\

    // Every anchor that holds pulls its hawse back once the hull has drifted farther from it than its cable, and
    // the anchors drag against the hull's drift and swing as much as their share that holds
    void applyForces(VehicleInstance vehicle) {

        VehicleHandle vehicleHandle = vehicle.getVehicleHandle();
        int anchorCount = vehicleHandle.getAnchorCount();

        if (anchorCount == 0)
            return;

        VehicleHullStruct hull = vehicleHandle.getHull();
        float share = hull.getMass() / anchorCount;
        int holding = 0;

        for (int anchorIndex = 0; anchorIndex < anchorCount; anchorIndex++) {

            if (!vehicle.isAnchorHolding(anchorIndex))
                continue;

            holding++;
            pullHawse(vehicle, anchorIndex, share);
        }

        if (holding == 0)
            return;

        float hold = vehicleHandle.getHandling().getAnchorHold() * holding / anchorCount;
        Vector3 velocity = vehicle.getVelocity();
        Vector3 spin = vehicle.getAngularVelocity();
        float drift = hold * hull.getMass();

        vehicle.applyForce(-velocity.x * drift, 0f, -velocity.z * drift, 0f, 0f, 0f);
        vehicle.getTorque().add(0f, -spin.y * hold * hull.getInertia().y, 0f);
    }

    // A taut cable's pull on its hawse: a spring by how far the hawse lies past the cable's length, damped while it
    // pulls away
    private void pullHawse(VehicleInstance vehicle, int anchorIndex, float share) {

        resolveHawse(vehicle.getVehicleHandle().getAnchor(anchorIndex), hawseScratch);
        VehicleSpaceUtility.modelToOffset(vehicle, hawseScratch.x, hawseScratch.y, hawseScratch.z, offsetScratch);
        VehicleSpaceUtility.toOffset(
                vehicle,
                vehicle.getHoldChunk(anchorIndex),
                vehicle.getHoldPoint(anchorIndex, EngineSetting.AXIS_X),
                vehicle.getHoldPoint(anchorIndex, EngineSetting.AXIS_Y),
                vehicle.getHoldPoint(anchorIndex, EngineSetting.AXIS_Z),
                pointScratch).subtract(offsetScratch);

        float length = pointScratch.length();
        float stretch = length - vehicle.getAnchorPayout(anchorIndex);

        if (stretch <= 0f || length < EngineSetting.DIVISION_EPSILON)
            return;

        pointScratch.multiply(1f / length);

        Vector3 velocity = vehicle.getVelocity();
        Vector3 spin = vehicle.getAngularVelocity();
        float pointX = velocity.x + spin.y * offsetScratch.z - spin.z * offsetScratch.y;
        float pointY = velocity.y + spin.z * offsetScratch.x - spin.x * offsetScratch.z;
        float pointZ = velocity.z + spin.x * offsetScratch.y - spin.y * offsetScratch.x;
        float away = -(pointX * pointScratch.x + pointY * pointScratch.y + pointZ * pointScratch.z);
        float pull = share * (EngineSetting.VEHICLE_ANCHOR_CABLE_STIFFNESS * stretch
                + EngineSetting.VEHICLE_ANCHOR_CABLE_DAMPING * Math.max(away, 0f));

        vehicle.applyForce(
                pointScratch.x * pull, pointScratch.y * pull, pointScratch.z * pull,
                offsetScratch.x, offsetScratch.y, offsetScratch.z);
    }

    // Hold \\

    // The hawse an anchor's cable runs from, the top of the anchor's shank at its cathead, in model blocks
    static Vector3 resolveHawse(VehiclePartStruct anchor, Vector3 out) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return out.set(
                (anchor.getMinX() + anchor.getMaxX()) * 0.5f * scale,
                anchor.getMaxY() * scale,
                (anchor.getMinZ() + anchor.getMaxZ()) * 0.5f * scale);
    }

    // The point an anchor holds at, in model blocks
    private Vector3 resolveHoldModel(VehicleInstance vehicle, int anchorIndex, Vector3 out) {
        return VehicleSpaceUtility.toModel(
                vehicle,
                vehicle.getHoldChunk(anchorIndex),
                vehicle.getHoldPoint(anchorIndex, EngineSetting.AXIS_X),
                vehicle.getHoldPoint(anchorIndex, EngineSetting.AXIS_Y),
                vehicle.getHoldPoint(anchorIndex, EngineSetting.AXIS_Z),
                out);
    }

    // An anchor holding at a model point
    private void holdAt(VehicleInstance vehicle, int anchorIndex, float x, float y, float z) {
        holdAtOffset(vehicle, anchorIndex, VehicleSpaceUtility.modelToOffset(vehicle, x, y, z, offsetScratch));
    }

    // An anchor holding at an offset from the vehicle's centre of mass, kept as the chunk it lies in and a point
    // local to it, so it stays where it bit however far the hull swings
    private void holdAtOffset(VehicleInstance vehicle, int anchorIndex, Vector3 offset) {

        Vector3 position = vehicle.getWorldPositionStruct().getPosition();
        float x = position.x + offset.x;
        float z = position.z + offset.z;

        vehicle.setAnchorHolding(
                anchorIndex,
                true,
                VehicleSpaceUtility.toChunkCoordinate(vehicle, x, z),
                VehicleSpaceUtility.toChunkLocal(x),
                position.y + offset.y,
                VehicleSpaceUtility.toChunkLocal(z));
    }

    // True when an offset from the vehicle's centre of mass lies in solid ground
    private boolean isGround(VehicleInstance vehicle, Vector3 offset) {

        Vector3 position = vehicle.getWorldPositionStruct().getPosition();

        return SubBlockSampleUtility.isSolid(
                worldStreamManager,
                blockManager,
                vehicle.getWorldPositionStruct().getChunkCoordinate(),
                SubBlockSampleUtility.toSub(position.x + offset.x),
                SubBlockSampleUtility.toSub(position.y + offset.y),
                SubBlockSampleUtility.toSub(position.z + offset.z));
    }

    // Pose \\

    // Level, bow on the heading given — a turn about the world's up axis taking the model's x onto the heading
    Quaternion resolveLevelOrientation(float heading, Quaternion out) {
        return out.setFromAxisAngle(0f, 1f, 0f, heading - (float) Math.PI * 0.5f);
    }

    // The centre-of-mass height that puts a level hull's design waterline on the still water under its centre,
    // or leaves it where it stands when there is no water there
    float resolveRestHeight(VehicleInstance vehicle) {

        VehicleHullStruct hull = vehicle.getVehicleHandle().getHull();
        float surface = sampleStillSurface(vehicle.getWorldPositionStruct());

        if (Float.isNaN(surface))
            return vehicle.getWorldPositionStruct().getPosition().y;

        vehicle.getOrientation().transform(offsetScratch.set(hull.getCenterOfMass()));

        return surface - hull.getDraft() + offsetScratch.y;
    }

    // The resting surface of the water under a point: the still tide over the sea, the fill level of any other
    private float sampleStillSurface(WorldPositionStruct point) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(point.getChunkCoordinate());

        if (chunk == null)
            return WorldSetting.LIQUID_NO_SURFACE;

        Vector3 position = point.getPosition();
        int blockX = Math.floorMod((int) Math.floor(position.x), EngineSetting.CHUNK_SIZE);
        int blockZ = Math.floorMod((int) Math.floor(position.z), EngineSetting.CHUNK_SIZE);
        float tide = tideManager.getSurfaceHeightBlocks();
        int waterY = LiquidColumnUtility.findWaterY(chunk, blockManager, blockX, (int) Math.floor(tide), blockZ, tide);

        if (waterY == EngineSetting.INDEX_NOT_FOUND)
            return WorldSetting.LIQUID_NO_SURFACE;

        if (LiquidColumnUtility.isTidal(chunk, blockX, waterY, blockZ))
            return tide;

        return LiquidColumnUtility.findSurfaceHeight(chunk, blockManager, blockX, waterY, blockZ);
    }

    // Utility \\

    private static void setPoint(float[] points, int base, float x, float y, float z) {
        points[base] = x;
        points[base + 1] = y;
        points[base + 2] = z;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
