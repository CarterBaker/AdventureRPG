package application.bootstrap.physicspipeline.ragdollmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.physicsnoisemanager.PhysicsNoiseManager;
import application.bootstrap.physicspipeline.ragdoll.RagdollStruct;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

class RagdollStepBranch extends BranchPackage {

    /*
     * Moves one dead body by one fixed step as a chain of rigid parts, by extended position based dynamics: the step is
     * cut into short substeps, and in each every part falls freely, then is put right — its joints brought together,
     * its bends held within what the joint allows, its flesh lifted out of the ground and out of solid furniture and
     * held there by friction, and the part a hand holds drawn after the hand — and its speed is read back from how far
     * it really moved. Water carries most of its weight and slows it, so a body sinks slowly. Ground drawn rough is
     * felt where it is drawn. Nothing moves while the ground about the body is not loaded, and a body that has stopped
     * sleeps.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private PhysicsNoiseManager physicsNoiseManager;

    // Settings
    private int axisX;
    private int axisY;
    private int axisZ;
    private int axes;
    private int turnFloats;
    private float cellSize;

    // Body
    private RagdollStruct ragdollStruct;
    private long chunkCoordinate;
    private float[] positions;
    private float[] turns;
    private float[] previousPositions;
    private float[] previousTurns;
    private float[] speeds;
    private float[] spins;

    // Item Boxes
    private FloatArrayList itemBoxes;
    private int boxStride;

    // Bounds
    private float minX;
    private float minY;
    private float minZ;
    private float maxX;
    private float maxY;
    private float maxZ;

    // Turned
    private float turnedX;
    private float turnedY;
    private float turnedZ;

    // Contact
    private int contactPart;
    private float contactX;
    private float contactY;
    private float contactZ;
    private float contactRadius;
    private boolean contacted;

    // Scratch
    private Vector3 detailScratch;
    private Vector3 warpScratch;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.axisX = EngineSetting.AXIS_X;
        this.axisY = EngineSetting.AXIS_Y;
        this.axisZ = EngineSetting.AXIS_Z;
        this.axes = EngineSetting.AXIS_COUNT;
        this.turnFloats = EngineSetting.VECTOR4_COMPONENT_COUNT;
        this.cellSize = GeometrySetting.SUB_BLOCK_SIZE;

        // Item Boxes
        this.itemBoxes = new FloatArrayList();
        this.boxStride = EngineSetting.AXIS_COUNT * EngineSetting.RANGE_ENDS;

        // Scratch
        this.detailScratch = new Vector3();
        this.warpScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.physicsNoiseManager = get(PhysicsNoiseManager.class);
    }

    // Step \\

    void step(RagdollStruct ragdollStruct, WorldHandle worldHandle, long chunkCoordinate, float deltaTime) {

        if (!begin(ragdollStruct, worldHandle, chunkCoordinate))
            return;

        float substep = deltaTime / PhysicsSetting.RAGDOLL_SUBSTEPS;

        for (int i = 0; i < PhysicsSetting.RAGDOLL_SUBSTEPS; i++)
            stepOnce(substep);

        if (isStill())
            ragdollStruct.countStill(deltaTime);
        else
            ragdollStruct.countMoving();
    }

    boolean isSupported(RagdollStruct ragdollStruct, WorldHandle worldHandle, long chunkCoordinate) {

        if (!begin(ragdollStruct, worldHandle, chunkCoordinate))
            return true;

        for (int part = 0; part < ragdollStruct.getPartCount(); part++) {

            if (!ragdollStruct.getPresent()[part])
                continue;

            contacted = false;
            touch(part, PhysicsSetting.RAGDOLL_SUPPORT_MARGIN_METERS, false);

            if (contacted)
                return true;
        }

        return false;
    }

    private boolean begin(RagdollStruct ragdollStruct, WorldHandle worldHandle, long chunkCoordinate) {

        this.ragdollStruct = ragdollStruct;
        this.chunkCoordinate = chunkCoordinate;
        this.positions = ragdollStruct.getPositions();
        this.turns = ragdollStruct.getTurns();
        this.previousPositions = ragdollStruct.getPreviousPositions();
        this.previousTurns = ragdollStruct.getPreviousTurns();
        this.speeds = ragdollStruct.getSpeeds();
        this.spins = ragdollStruct.getSpins();

        resolveBounds();

        if (!isGroundLoaded())
            return false;

        worldItemSpaceSystem.collectSolidBoxes(worldHandle, chunkCoordinate, minX, minY, minZ, maxX, maxY, maxZ,
                itemBoxes);

        for (int part = 0; part < ragdollStruct.getPartCount(); part++)
            if (ragdollStruct.getPresent()[part])
                feelGround(part);

        return true;
    }

    private void resolveBounds() {

        this.minX = Float.MAX_VALUE;
        this.minY = Float.MAX_VALUE;
        this.minZ = Float.MAX_VALUE;
        this.maxX = -Float.MAX_VALUE;
        this.maxY = -Float.MAX_VALUE;
        this.maxZ = -Float.MAX_VALUE;

        for (int part = 0; part < ragdollStruct.getPartCount(); part++) {

            if (!ragdollStruct.getPresent()[part])
                continue;

            int offset = part * axes;
            float margin = PhysicsSetting.RAGDOLL_BOUNDS_MARGIN_METERS;

            this.minX = Math.min(minX, positions[offset + axisX] - margin);
            this.minY = Math.min(minY, positions[offset + axisY] - margin);
            this.minZ = Math.min(minZ, positions[offset + axisZ] - margin);
            this.maxX = Math.max(maxX, positions[offset + axisX] + margin);
            this.maxY = Math.max(maxY, positions[offset + axisY] + margin);
            this.maxZ = Math.max(maxZ, positions[offset + axisZ] + margin);
        }
    }

    private boolean isGroundLoaded() {

        int firstX = Math.floorDiv((int) Math.floor(minX), EngineSetting.CHUNK_SIZE);
        int firstZ = Math.floorDiv((int) Math.floor(minZ), EngineSetting.CHUNK_SIZE);
        int lastX = Math.floorDiv((int) Math.floor(maxX), EngineSetting.CHUNK_SIZE);
        int lastZ = Math.floorDiv((int) Math.floor(maxZ), EngineSetting.CHUNK_SIZE);

        for (int x = firstX; x <= lastX; x++)
            for (int z = firstZ; z <= lastZ; z++)
                if (worldStreamManager.getChunkInstance(Coordinate2Long.add(chunkCoordinate, x, z)) == null)
                    return false;

        return true;
    }

    private void feelGround(int part) {

        int offset = part * axes;
        float x = positions[offset + axisX];
        float y = positions[offset + axisY];
        float z = positions[offset + axisZ];
        BlockHandle blockHandle = sample(x, y, z);

        ragdollStruct.getWet()[part] = blockHandle != null
                && blockHandle.getGeometry() == DynamicGeometryType.LIQUID;
        ragdollStruct.getRises()[part] = 0f;

        for (int i = 0; i < PhysicsSetting.RAGDOLL_GROUND_PROBE_CELLS; i++) {

            BlockHandle groundBlockHandle = sample(x, y - i * cellSize, z);

            if (groundBlockHandle == null || groundBlockHandle.getGeometry() == DynamicGeometryType.LIQUID)
                continue;

            if (groundBlockHandle.isNatural() && groundBlockHandle.getGeometry() == DynamicGeometryType.FULL) {
                physicsNoiseManager.sampleFields(chunkCoordinate, x, y - i * cellSize, z, detailScratch, warpScratch);
                ragdollStruct.getRises()[part] = Math.max(0f,
                        detailScratch.y * EngineSetting.NATURAL_DETAIL_NORMAL_AMPLITUDE_BLOCKS + warpScratch.y);
            }

            return;
        }
    }

    private BlockHandle sample(float x, float y, float z) {
        return SubBlockSampleUtility.getSubBlockAt(worldStreamManager, blockManager, chunkCoordinate,
                SubBlockSampleUtility.toSub(x), SubBlockSampleUtility.toSub(y), SubBlockSampleUtility.toSub(z));
    }

    // Substep \\

    private void stepOnce(float substep) {

        System.arraycopy(positions, 0, previousPositions, 0, positions.length);
        System.arraycopy(turns, 0, previousTurns, 0, turns.length);

        for (int part = 0; part < ragdollStruct.getPartCount(); part++)
            if (ragdollStruct.getPresent()[part])
                fall(part, substep);

        drawToHand(substep);

        for (int part = 0; part < ragdollStruct.getPartCount(); part++)
            if (ragdollStruct.isJointed(part)) {
                closeJoint(part);
                limitBend(part);
            }

        for (int part = 0; part < ragdollStruct.getPartCount(); part++)
            if (ragdollStruct.getPresent()[part])
                touch(part, 0f, true);

        for (int part = 0; part < ragdollStruct.getPartCount(); part++)
            if (ragdollStruct.getPresent()[part])
                readSpeed(part, substep);
    }

    private void fall(int part, float substep) {

        int offset = part * axes;
        boolean wet = ragdollStruct.getWet()[part];
        float weight = wet ? PhysicsSetting.RAGDOLL_WET_WEIGHT_SHARE : 1f;
        float keep = 1f - Math.min(1f,
                (wet ? PhysicsSetting.RAGDOLL_WET_DRAG : PhysicsSetting.RAGDOLL_DRAG) * substep);
        float keepSpin = 1f - Math.min(1f,
                (wet ? PhysicsSetting.RAGDOLL_WET_DRAG : PhysicsSetting.RAGDOLL_SPIN_DRAG) * substep);

        speeds[offset + axisY] -= PhysicsSetting.GRAVITY_FORCE * weight * substep;

        float speed = length(speeds[offset + axisX], speeds[offset + axisY], speeds[offset + axisZ]);
        float held = speed > PhysicsSetting.RAGDOLL_SPEED_MAX ? PhysicsSetting.RAGDOLL_SPEED_MAX / speed : 1f;

        for (int axis = 0; axis < axes; axis++) {
            speeds[offset + axis] *= keep * held;
            spins[offset + axis] *= keepSpin;
            positions[offset + axis] += speeds[offset + axis] * substep;
        }

        spin(part, spins[offset + axisX] * substep, spins[offset + axisY] * substep, spins[offset + axisZ] * substep);
    }

    private void drawToHand(float substep) {

        int part = ragdollStruct.getHeldPart();

        if (part == EngineSetting.INDEX_NOT_FOUND)
            return;

        int offset = part * axes;
        Vector3 target = ragdollStruct.getHoldTarget();
        float toX = target.x - positions[offset + axisX];
        float toY = target.y - positions[offset + axisY];
        float toZ = target.z - positions[offset + axisZ];
        float distance = length(toX, toY, toZ);

        if (distance <= EngineSetting.DIVISION_EPSILON)
            return;

        float share = Math.min(1f, PhysicsSetting.RAGDOLL_HOLD_SPEED * substep / distance);

        positions[offset + axisX] += toX * share;
        positions[offset + axisY] += toY * share;
        positions[offset + axisZ] += toZ * share;
    }

    private void readSpeed(int part, float substep) {

        int offset = part * axes;
        int turn = part * turnFloats;

        for (int axis = 0; axis < axes; axis++)
            speeds[offset + axis] = (positions[offset + axis] - previousPositions[offset + axis]) / substep;

        float w = turns[turn];
        float x = turns[turn + PhysicsSetting.RAGDOLL_TURN_X];
        float y = turns[turn + PhysicsSetting.RAGDOLL_TURN_Y];
        float z = turns[turn + PhysicsSetting.RAGDOLL_TURN_Z];
        float pw = previousTurns[turn];
        float px = -previousTurns[turn + PhysicsSetting.RAGDOLL_TURN_X];
        float py = -previousTurns[turn + PhysicsSetting.RAGDOLL_TURN_Y];
        float pz = -previousTurns[turn + PhysicsSetting.RAGDOLL_TURN_Z];
        float scale = (w * pw - x * px - y * py - z * pz < 0f
                ? -PhysicsSetting.RAGDOLL_HALF_ANGLES : PhysicsSetting.RAGDOLL_HALF_ANGLES) / substep;

        spins[offset + axisX] = (w * px + x * pw + y * pz - z * py) * scale;
        spins[offset + axisY] = (w * py - x * pz + y * pw + z * px) * scale;
        spins[offset + axisZ] = (w * pz + x * py - y * px + z * pw) * scale;
    }

    private boolean isStill() {

        for (int part = 0; part < ragdollStruct.getPartCount(); part++) {

            int offset = part * axes;

            if (ragdollStruct.getPresent()[part]
                    && (length(speeds[offset + axisX], speeds[offset + axisY],
                            speeds[offset + axisZ]) > PhysicsSetting.RAGDOLL_STILL_SPEED
                            || length(spins[offset + axisX], spins[offset + axisY],
                                    spins[offset + axisZ]) > PhysicsSetting.RAGDOLL_STILL_SPIN))
                return false;
        }

        return ragdollStruct.getHeldPart() == EngineSetting.INDEX_NOT_FOUND;
    }

    // Joints \\

    private void closeJoint(int part) {

        int parent = ragdollStruct.getParents()[part];
        int offset = part * axes;
        int parentOffset = parent * axes;
        float[] jointsOnParent = ragdollStruct.getJointsOnParent();
        float[] jointsOnChild = ragdollStruct.getJointsOnChild();

        turn(turns, parent, jointsOnParent[offset + axisX], jointsOnParent[offset + axisY],
                jointsOnParent[offset + axisZ]);

        float parentX = turnedX;
        float parentY = turnedY;
        float parentZ = turnedZ;

        turn(turns, part, jointsOnChild[offset + axisX], jointsOnChild[offset + axisY], jointsOnChild[offset + axisZ]);

        float childX = turnedX;
        float childY = turnedY;
        float childZ = turnedZ;
        float gapX = positions[offset + axisX] + childX - positions[parentOffset + axisX] - parentX;
        float gapY = positions[offset + axisY] + childY - positions[parentOffset + axisY] - parentY;
        float gapZ = positions[offset + axisZ] + childZ - positions[parentOffset + axisZ] - parentZ;
        float gap = length(gapX, gapY, gapZ);

        if (gap <= PhysicsSetting.RAGDOLL_GAP_EPSILON_METERS)
            return;

        float nx = gapX / gap;
        float ny = gapY / gap;
        float nz = gapZ / gap;
        float share = gap / (resolveGive(parent, parentX, parentY, parentZ, nx, ny, nz)
                + resolveGive(part, childX, childY, childZ, nx, ny, nz));

        move(parent, parentX, parentY, parentZ, nx, ny, nz, share);
        move(part, childX, childY, childZ, nx, ny, nz, -share);
    }

    private void limitBend(int part) {

        int parent = ragdollStruct.getParents()[part];
        int offset = part * axes;
        int turn = part * turnFloats;
        int parentTurn = parent * turnFloats;
        float w = turns[turn];
        float x = turns[turn + PhysicsSetting.RAGDOLL_TURN_X];
        float y = turns[turn + PhysicsSetting.RAGDOLL_TURN_Y];
        float z = turns[turn + PhysicsSetting.RAGDOLL_TURN_Z];
        float pw = turns[parentTurn];
        float px = -turns[parentTurn + PhysicsSetting.RAGDOLL_TURN_X];
        float py = -turns[parentTurn + PhysicsSetting.RAGDOLL_TURN_Y];
        float pz = -turns[parentTurn + PhysicsSetting.RAGDOLL_TURN_Z];
        float bendW = pw * w - px * x - py * y - pz * z;
        float bendX = pw * x + px * w + py * z - pz * y;
        float bendY = pw * y - px * z + py * w + pz * x;
        float bendZ = pw * z + px * y - py * x + pz * w;
        float sine = length(bendX, bendY, bendZ);

        if (sine <= EngineSetting.DIVISION_EPSILON)
            return;

        float side = bendW < 0f ? -1f : 1f;
        float scale = PhysicsSetting.RAGDOLL_HALF_ANGLES * (float) Math.atan2(sine, bendW * side) / sine * side;

        bendX *= scale;
        bendY *= scale;
        bendZ *= scale;

        float overX = resolveOver(bendX, offset + axisX);
        float overY = resolveOver(bendY, offset + axisY);
        float overZ = resolveOver(bendZ, offset + axisZ);

        if (overX == 0f && overY == 0f && overZ == 0f)
            return;

        turn(turns, parent, overX, overY, overZ);

        float give = ragdollStruct.getInverseInertias()[part];
        float parentGive = ragdollStruct.getInverseInertias()[parent];
        float share = PhysicsSetting.RAGDOLL_BEND_STIFFNESS / (give + parentGive);
        float backX = turnedX * share;
        float backY = turnedY * share;
        float backZ = turnedZ * share;

        spin(part, -backX * give, -backY * give, -backZ * give);
        spin(parent, backX * parentGive, backY * parentGive, backZ * parentGive);
    }

    private float resolveOver(float bend, int index) {
        return bend - Math.max(ragdollStruct.getBendMin()[index], Math.min(ragdollStruct.getBendMax()[index], bend));
    }

    // Contact \\

    private void touch(int part, float margin, boolean solve) {

        float[] pointOffsets = ragdollStruct.getPointOffsets();
        int offset = part * axes;

        for (int i = ragdollStruct.getPointStarts()[part]; i < ragdollStruct.getPointStarts()[part + 1]; i++) {

            int point = i * axes;

            turn(turns, part, pointOffsets[point + axisX], pointOffsets[point + axisY], pointOffsets[point + axisZ]);

            this.contactPart = part;
            this.contactX = positions[offset + axisX] + turnedX;
            this.contactY = positions[offset + axisY] + turnedY;
            this.contactZ = positions[offset + axisZ] + turnedZ;
            this.contactRadius = ragdollStruct.getPointRadii()[i] + margin;

            touchCells(solve);
            touchItems(solve);
        }
    }

    private void touchCells(boolean solve) {

        int firstX = SubBlockSampleUtility.toSub(contactX - contactRadius);
        int firstY = SubBlockSampleUtility.toSub(contactY - contactRadius - ragdollStruct.getRises()[contactPart]);
        int firstZ = SubBlockSampleUtility.toSub(contactZ - contactRadius);
        int lastX = SubBlockSampleUtility.toSub(contactX + contactRadius);
        int lastY = SubBlockSampleUtility.toSub(contactY + contactRadius);
        int lastZ = SubBlockSampleUtility.toSub(contactZ + contactRadius);

        for (int y = firstY; y <= lastY; y++)
            for (int x = firstX; x <= lastX; x++)
                for (int z = firstZ; z <= lastZ; z++)
                    if (isSolid(x, y, z))
                        touchCell(x, y, z, solve);
    }

    private void touchCell(int x, int y, int z, boolean solve) {

        boolean topOpen = !isSolid(x, y + 1, z);

        touchBox(
                x * cellSize,
                y * cellSize,
                z * cellSize,
                (x + 1) * cellSize,
                (y + 1) * cellSize + (topOpen ? ragdollStruct.getRises()[contactPart] : 0f),
                (z + 1) * cellSize,
                !isSolid(x - 1, y, z),
                !isSolid(x + 1, y, z),
                !isSolid(x, y - 1, z),
                topOpen,
                !isSolid(x, y, z - 1),
                !isSolid(x, y, z + 1),
                solve);
    }

    private boolean isSolid(int x, int y, int z) {
        return SubBlockSampleUtility.isSolid(worldStreamManager, blockManager, chunkCoordinate, x, y, z);
    }

    private void touchItems(boolean solve) {
        for (int i = 0; i < itemBoxes.size(); i += boxStride)
            touchBox(
                    itemBoxes.getFloat(i + axisX),
                    itemBoxes.getFloat(i + axisY),
                    itemBoxes.getFloat(i + axisZ),
                    itemBoxes.getFloat(i + axes + axisX),
                    itemBoxes.getFloat(i + axes + axisY),
                    itemBoxes.getFloat(i + axes + axisZ),
                    true, true, false, true, true, true, solve);
    }

    private void touchBox(
            float boxMinX, float boxMinY, float boxMinZ,
            float boxMaxX, float boxMaxY, float boxMaxZ,
            boolean openMinX, boolean openMaxX,
            boolean openMinY, boolean openMaxY,
            boolean openMinZ, boolean openMaxZ,
            boolean solve) {

        float nearX = Math.max(boxMinX, Math.min(boxMaxX, contactX));
        float nearY = Math.max(boxMinY, Math.min(boxMaxY, contactY));
        float nearZ = Math.max(boxMinZ, Math.min(boxMaxZ, contactZ));
        float awayX = contactX - nearX;
        float awayY = contactY - nearY;
        float awayZ = contactZ - nearZ;
        float distance = length(awayX, awayY, awayZ);

        if (distance >= contactRadius)
            return;

        this.contacted = true;

        if (!solve)
            return;

        if (distance > PhysicsSetting.RAGDOLL_GAP_EPSILON_METERS) {
            press(awayX / distance, awayY / distance, awayZ / distance, contactRadius - distance);
            return;
        }

        float outMinX = openMinX ? contactX - boxMinX : Float.MAX_VALUE;
        float outMaxX = openMaxX ? boxMaxX - contactX : Float.MAX_VALUE;
        float outMinY = openMinY ? contactY - boxMinY : Float.MAX_VALUE;
        float outMaxY = openMaxY ? boxMaxY - contactY : Float.MAX_VALUE;
        float outMinZ = openMinZ ? contactZ - boxMinZ : Float.MAX_VALUE;
        float outMaxZ = openMaxZ ? boxMaxZ - contactZ : Float.MAX_VALUE;
        float least = Math.min(Math.min(Math.min(outMinX, outMaxX), Math.min(outMinY, outMaxY)),
                Math.min(outMinZ, outMaxZ));

        if (least == Float.MAX_VALUE || least == outMaxY)
            press(0f, 1f, 0f, Math.min(boxMaxY - contactY, cellSize) + contactRadius);
        else if (least == outMinX)
            press(-1f, 0f, 0f, least + contactRadius);
        else if (least == outMaxX)
            press(1f, 0f, 0f, least + contactRadius);
        else if (least == outMinZ)
            press(0f, 0f, -1f, least + contactRadius);
        else if (least == outMaxZ)
            press(0f, 0f, 1f, least + contactRadius);
        else
            press(0f, -1f, 0f, least + contactRadius);
    }

    private void press(float nx, float ny, float nz, float depth) {

        int offset = contactPart * axes;
        float lift = Math.min(depth, PhysicsSetting.RAGDOLL_LIFT_MAX_METERS);
        float armX = contactX - nx * contactRadius - positions[offset + axisX];
        float armY = contactY - ny * contactRadius - positions[offset + axisY];
        float armZ = contactZ - nz * contactRadius - positions[offset + axisZ];

        move(contactPart, armX, armY, armZ, nx, ny, nz,
                lift / resolveGive(contactPart, armX, armY, armZ, nx, ny, nz));
        rub(armX, armY, armZ, nx, ny, nz, lift);

        this.contactX += nx * lift;
        this.contactY += ny * lift;
        this.contactZ += nz * lift;
    }

    private void rub(float armX, float armY, float armZ, float nx, float ny, float nz, float lift) {

        int offset = contactPart * axes;

        unturn(turns, contactPart, armX, armY, armZ);
        turn(previousTurns, contactPart, turnedX, turnedY, turnedZ);

        float slidX = positions[offset + axisX] + armX - previousPositions[offset + axisX] - turnedX;
        float slidY = positions[offset + axisY] + armY - previousPositions[offset + axisY] - turnedY;
        float slidZ = positions[offset + axisZ] + armZ - previousPositions[offset + axisZ] - turnedZ;
        float along = slidX * nx + slidY * ny + slidZ * nz;

        slidX -= nx * along;
        slidY -= ny * along;
        slidZ -= nz * along;

        float slid = length(slidX, slidY, slidZ);

        if (slid <= PhysicsSetting.RAGDOLL_GAP_EPSILON_METERS)
            return;

        float held = Math.min(slid, lift * PhysicsSetting.RAGDOLL_FRICTION);
        float tx = slidX / slid;
        float ty = slidY / slid;
        float tz = slidZ / slid;

        move(contactPart, armX, armY, armZ, tx, ty, tz,
                -held / resolveGive(contactPart, armX, armY, armZ, tx, ty, tz));
    }

    // Utility \\

    private float resolveGive(int part, float armX, float armY, float armZ, float nx, float ny, float nz) {

        float crossX = armY * nz - armZ * ny;
        float crossY = armZ * nx - armX * nz;
        float crossZ = armX * ny - armY * nx;

        return ragdollStruct.getInverseMasses()[part]
                + (crossX * crossX + crossY * crossY + crossZ * crossZ) * ragdollStruct.getInverseInertias()[part];
    }

    private void move(int part, float armX, float armY, float armZ, float nx, float ny, float nz, float impulse) {

        int offset = part * axes;
        float shift = impulse * ragdollStruct.getInverseMasses()[part];
        float swing = impulse * ragdollStruct.getInverseInertias()[part];

        positions[offset + axisX] += nx * shift;
        positions[offset + axisY] += ny * shift;
        positions[offset + axisZ] += nz * shift;
        spin(part, (armY * nz - armZ * ny) * swing, (armZ * nx - armX * nz) * swing, (armX * ny - armY * nx) * swing);
    }

    private void spin(int part, float x, float y, float z) {

        int turn = part * turnFloats;
        float w = turns[turn];
        float qx = turns[turn + PhysicsSetting.RAGDOLL_TURN_X];
        float qy = turns[turn + PhysicsSetting.RAGDOLL_TURN_Y];
        float qz = turns[turn + PhysicsSetting.RAGDOLL_TURN_Z];
        float half = EngineSetting.HALF;
        float turnedW = w - half * (x * qx + y * qy + z * qz);
        float nextX = qx + half * (x * w + y * qz - z * qy);
        float nextY = qy + half * (y * w + z * qx - x * qz);
        float nextZ = qz + half * (z * w + x * qy - y * qx);
        float norm = (float) Math.sqrt(turnedW * turnedW + nextX * nextX + nextY * nextY + nextZ * nextZ);

        turns[turn] = turnedW / norm;
        turns[turn + PhysicsSetting.RAGDOLL_TURN_X] = nextX / norm;
        turns[turn + PhysicsSetting.RAGDOLL_TURN_Y] = nextY / norm;
        turns[turn + PhysicsSetting.RAGDOLL_TURN_Z] = nextZ / norm;
    }

    private void turn(float[] source, int part, float x, float y, float z) {

        int turn = part * turnFloats;

        turnBy(
                source[turn],
                source[turn + PhysicsSetting.RAGDOLL_TURN_X],
                source[turn + PhysicsSetting.RAGDOLL_TURN_Y],
                source[turn + PhysicsSetting.RAGDOLL_TURN_Z],
                x,
                y,
                z);
    }

    private void unturn(float[] source, int part, float x, float y, float z) {

        int turn = part * turnFloats;

        turnBy(
                source[turn],
                -source[turn + PhysicsSetting.RAGDOLL_TURN_X],
                -source[turn + PhysicsSetting.RAGDOLL_TURN_Y],
                -source[turn + PhysicsSetting.RAGDOLL_TURN_Z],
                x,
                y,
                z);
    }

    private void turnBy(float w, float qx, float qy, float qz, float x, float y, float z) {

        float crossX = PhysicsSetting.RAGDOLL_HALF_ANGLES * (qy * z - qz * y);
        float crossY = PhysicsSetting.RAGDOLL_HALF_ANGLES * (qz * x - qx * z);
        float crossZ = PhysicsSetting.RAGDOLL_HALF_ANGLES * (qx * y - qy * x);

        this.turnedX = x + w * crossX + qy * crossZ - qz * crossY;
        this.turnedY = y + w * crossY + qz * crossX - qx * crossZ;
        this.turnedZ = z + w * crossZ + qx * crossY - qy * crossX;
    }

    private static float length(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }
}
