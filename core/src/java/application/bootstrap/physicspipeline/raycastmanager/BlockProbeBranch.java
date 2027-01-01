package application.bootstrap.physicspipeline.raycastmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.physicsnoisemanager.PhysicsNoiseManager;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

class BlockProbeBranch extends BranchPackage {

    /*
     * Sends a small box along a ray and answers how far it goes before it meets solid ground or a wall as they are
     * drawn, for a camera that must not see from inside them. The box is stepped along at less than a sub-block, and
     * the step it is stopped in is halved until the stop is steady. Natural blocks are met where the terrain noise
     * bends them, and open ground at the top of the snow lying on it. What already stands closer to the start than the
     * box is wide narrows that side of the box for the whole way, so a wall beside the start or a ceiling close over it
     * never stops a ray running along it. Liquid lets the box through, and so do chunks not loaded.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private PhysicsNoiseManager physicsNoiseManager;
    private SnowManager snowManager;

    // Settings
    private float subBlockSize;
    private float skin;
    private int axisX;
    private int axisY;
    private int axisZ;

    // Probe
    private WorldHandle worldHandle;
    private long chunkCoordinate;
    private Vector3 origin;
    private Vector3 direction;
    private float radius;

    // Limits
    private float[] limitMin;
    private float[] limitMax;

    // Box
    private float[] center;
    private int[] firstCell;
    private int[] lastCell;
    private int[] firstPlainCell;
    private int[] lastPlainCell;

    // Scratch
    private int[] cellScratch;
    private Vector3 detailScratch;
    private Vector3 warpScratch;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.subBlockSize = GeometrySetting.SUB_BLOCK_SIZE;
        this.skin = PhysicsSetting.COLLISION_SKIN_BLOCKS;
        this.axisX = EngineSetting.AXIS_X;
        this.axisY = EngineSetting.AXIS_Y;
        this.axisZ = EngineSetting.AXIS_Z;

        // Limits
        this.limitMin = new float[EngineSetting.AXIS_COUNT];
        this.limitMax = new float[EngineSetting.AXIS_COUNT];

        // Box
        this.center = new float[EngineSetting.AXIS_COUNT];
        this.firstCell = new int[EngineSetting.AXIS_COUNT];
        this.lastCell = new int[EngineSetting.AXIS_COUNT];
        this.firstPlainCell = new int[EngineSetting.AXIS_COUNT];
        this.lastPlainCell = new int[EngineSetting.AXIS_COUNT];

        // Scratch
        this.cellScratch = new int[EngineSetting.AXIS_COUNT];
        this.detailScratch = new Vector3();
        this.warpScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.physicsNoiseManager = get(PhysicsNoiseManager.class);
        this.snowManager = get(SnowManager.class);
    }

    // Probe \\

    float probe(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float radius,
            float maxDistance) {

        this.worldHandle = worldHandle;
        this.chunkCoordinate = chunkCoordinate;
        this.origin = origin;
        this.direction = direction;
        this.radius = radius;

        if (!narrowAtStart())
            return 0f;

        float clear = 0f;

        while (clear < maxDistance) {

            float distance = Math.min(clear + PhysicsSetting.PROBE_STEP_METERS, maxDistance);

            if (isBlockedAt(distance))
                return resolveStop(clear, distance);

            clear = distance;
        }

        return clear;
    }

    private float resolveStop(float clear, float blocked) {

        for (int i = 0; i < PhysicsSetting.PROBE_HALVINGS; i++) {

            float middle = (clear + blocked) * EngineSetting.HALF;

            if (isBlockedAt(middle))
                blocked = middle;
            else
                clear = middle;
        }

        return clear;
    }

    // Start \\

    private boolean narrowAtStart() {

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {
            limitMin[axis] = Float.MAX_VALUE;
            limitMax[axis] = Float.MAX_VALUE;
        }

        placeAt(0f);

        for (int x = firstCell[axisX]; x <= lastCell[axisX]; x++)
            for (int y = firstCell[axisY]; y <= lastCell[axisY]; y++)
                for (int z = firstCell[axisZ]; z <= lastCell[axisZ]; z++)
                    if (isBlocking(x, y, z) && !narrowBeside(x, y, z))
                        return false;

        return true;
    }

    private boolean narrowBeside(int cellX, int cellY, int cellZ) {

        int widestAxis = EngineSetting.INDEX_NOT_FOUND;
        boolean widestBelow = false;
        float widestGap = 0f;

        cellScratch[axisX] = cellX;
        cellScratch[axisY] = cellY;
        cellScratch[axisZ] = cellZ;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            float gapBelow = center[axis] - (cellScratch[axis] + 1) * subBlockSize;
            float gapAbove = cellScratch[axis] * subBlockSize - center[axis];
            float gap = Math.max(gapBelow, gapAbove);

            if (gap < widestGap)
                continue;

            widestAxis = axis;
            widestBelow = gapBelow > gapAbove;
            widestGap = gap;
        }

        if (widestAxis == EngineSetting.INDEX_NOT_FOUND)
            return false;

        float[] limits = widestBelow ? limitMin : limitMax;

        limits[widestAxis] = Math.min(limits[widestAxis], Math.max(widestGap - skin, 0f));

        return true;
    }

    // Box \\

    private boolean isBlockedAt(float distance) {

        placeAt(distance);

        for (int x = firstCell[axisX]; x <= lastCell[axisX]; x++)
            for (int y = firstCell[axisY]; y <= lastCell[axisY]; y++)
                for (int z = firstCell[axisZ]; z <= lastCell[axisZ]; z++)
                    if (isBlocking(x, y, z))
                        return true;

        return false;
    }

    private void placeAt(float distance) {

        center[axisX] = origin.x + direction.x * distance;
        center[axisY] = origin.y + direction.y * distance;
        center[axisZ] = origin.z + direction.z * distance;

        float snowDepth = snowManager.getDepthAt(
                worldHandle, chunkCoordinate, center[axisX], center[axisY], center[axisZ]);

        physicsNoiseManager.sampleFields(
                chunkCoordinate, center[axisX], center[axisY], center[axisZ], detailScratch, warpScratch);

        reachAlong(axisX, detailScratch.x, warpScratch.x, 0f);
        reachAlong(axisY, detailScratch.y, warpScratch.y, snowDepth);
        reachAlong(axisZ, detailScratch.z, warpScratch.z, 0f);
    }

    private void reachAlong(int axis, float detail, float warp, float snowDepth) {

        float raised = warp + detail * EngineSetting.NATURAL_DETAIL_NORMAL_AMPLITUDE_BLOCKS;
        float bulgeMin = Math.max(0f, Math.max(warp, raised));
        float bulgeMax = Math.max(0f, -Math.min(warp, raised));

        firstCell[axis] = SubBlockSampleUtility.toSub(
                center[axis] - Math.min(radius + snowDepth + bulgeMin, limitMin[axis]));
        lastCell[axis] = SubBlockSampleUtility.toSub(center[axis] + Math.min(radius + bulgeMax, limitMax[axis]));
        firstPlainCell[axis] = SubBlockSampleUtility.toSub(
                center[axis] - Math.min(radius + snowDepth, limitMin[axis]));
        lastPlainCell[axis] = SubBlockSampleUtility.toSub(center[axis] + Math.min(radius, limitMax[axis]));
    }

    private boolean isBlocking(int cellX, int cellY, int cellZ) {

        if (cellY < 0)
            return true;

        BlockHandle blockHandle = SubBlockSampleUtility.getSubBlockAt(
                worldStreamManager, blockManager, chunkCoordinate, cellX, cellY, cellZ);

        if (blockHandle == null || blockHandle.getGeometry() == DynamicGeometryType.LIQUID)
            return false;

        return blockHandle.isNatural() || isPlainReach(cellX, cellY, cellZ);
    }

    private boolean isPlainReach(int cellX, int cellY, int cellZ) {
        return cellX >= firstPlainCell[axisX] && cellX <= lastPlainCell[axisX]
                && cellY >= firstPlainCell[axisY] && cellY <= lastPlainCell[axisY]
                && cellZ >= firstPlainCell[axisZ] && cellZ <= lastPlainCell[axisZ];
    }
}
