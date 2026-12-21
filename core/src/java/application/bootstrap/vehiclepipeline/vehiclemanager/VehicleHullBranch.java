package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.oceanpipeline.wavemanager.WaveManager;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleColumnStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandlingStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHullStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleLumpStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.LiquidColumnUtility;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.ints.IntComparator;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class VehicleHullBranch extends BranchPackage {

    /*
     * The sea's hold on a hull. Once a step it samples the surface over every column, the live sea over open water and
     * the still surface of any other liquid, and how the water itself moves there. Every sub-step each lump of dry hull
     * is then lifted by the sea it displaces in its column, the share of its turned height under the surface times its
     * dry volume, through its centre, and dragged through the water by how fast that point moves against it, lightly
     * along the hull and hard across and up it. Spray over the rail drains away, but a hull heeled far over, or swamped
     * with half its deck edge under, floods through every edge column that is under. The water aboard fills the lowest
     * lumps and weighs them down, so it runs to the low side and heels the hull further, until it capsizes; it is
     * pumped out while no edge is under and the hull stands upright, and a hull full of water sinks.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private WaveManager waveManager;
    private TideManager tideManager;

    // Scratch
    private Vector3 lowScratch;
    private Vector3 highScratch;
    private Vector3 pointScratch;
    private Vector3 motionScratch;

    // Lump
    private float[] lumpHeights;
    private int[] lumpOrder;
    private IntComparator heightOrder;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.lowScratch = new Vector3();
        this.highScratch = new Vector3();
        this.pointScratch = new Vector3();
        this.motionScratch = new Vector3();

        // Flooding
        this.lumpHeights = new float[0];
        this.lumpOrder = new int[0];
        this.heightOrder = (first, second) -> Float.compare(lumpHeights[first], lumpHeights[second]);
    }

    @Override
    protected void get() {

        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.waveManager = get(WaveManager.class);
        this.tideManager = get(TideManager.class);
    }

    // Sea \\

    void sampleSea(VehicleInstance vehicleInstance) {

        ObjectArrayList<VehicleColumnStruct> columns = vehicleInstance.getVehicleHandle().getHull().getColumns();
        float[] surfaces = vehicleInstance.getColumnSurfaces();
        float[] motion = vehicleInstance.getColumnMotion();

        for (int i = 0; i < columns.size(); i++) {

            surfaces[i] = sampleColumn(vehicleInstance, columns.get(i), motionScratch);
            motion[i * EngineSetting.AXIS_COUNT] = motionScratch.x;
            motion[i * EngineSetting.AXIS_COUNT + 1] = motionScratch.y;
            motion[i * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z] = motionScratch.z;
        }
    }

    private float sampleColumn(
            VehicleInstance vehicleInstance,
            VehicleColumnStruct vehicleColumnStruct,
            Vector3 outMotion) {

        outMotion.set(0f, 0f, 0f);
        resolveEnds(vehicleInstance, vehicleColumnStruct);

        Vector3 position = vehicleInstance.getWorldPositionStruct().getPosition();
        float worldX = position.x + (lowScratch.x + highScratch.x) * EngineSetting.HALF;
        float worldZ = position.z + (lowScratch.z + highScratch.z) * EngineSetting.HALF;
        float lowY = position.y + lowScratch.y;
        long chunkCoordinate = VehicleSpaceUtility.toChunkCoordinate(vehicleInstance, worldX, worldZ);
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunkInstance == null)
            return WorldSetting.LIQUID_NO_SURFACE;

        float localX = VehicleSpaceUtility.toChunkLocal(worldX);
        float localZ = VehicleSpaceUtility.toChunkLocal(worldZ);
        int blockX = (int) Math.floor(localX);
        int blockZ = (int) Math.floor(localZ);
        float tide = tideManager.getSurfaceHeightBlocks();
        int waterY = LiquidColumnUtility.findWaterY(chunkInstance, blockManager, blockX, (int) Math.floor(lowY), blockZ,
                tide);

        if (waterY == EngineSetting.INDEX_NOT_FOUND)
            waterY = LiquidColumnUtility.findWaterY(
                    chunkInstance, blockManager, blockX, (int) Math.floor(tide), blockZ, tide);

        if (waterY == EngineSetting.INDEX_NOT_FOUND)
            return WorldSetting.LIQUID_NO_SURFACE;

        float surface = waveManager.sampleWaterSurface(chunkInstance, chunkCoordinate, blockX, waterY, blockZ, localX,
                localZ);

        if (LiquidColumnUtility.isTidal(chunkInstance, blockX, waterY, blockZ))
            waveManager.sampleSurfaceMotion(chunkCoordinate, localX, localZ, Math.max(0f, surface - lowY), outMotion);

        return surface;
    }

    // Lift & Drag \\

    void applyForces(VehicleInstance vehicleInstance) {

        VehicleHullStruct vehicleHullStruct = vehicleInstance.getVehicleHandle().getHull();
        ObjectArrayList<VehicleLumpStruct> lumps = vehicleHullStruct.getLumps();
        float[] surfaces = vehicleInstance.getColumnSurfaces();
        Matrix4 matrix4 = vehicleInstance.getRotation();
        float gravity = PhysicsSetting.GRAVITY_FORCE * vehicleInstance.getWorldHandle().getGravityMultiplier();
        float positionY = vehicleInstance.getWorldPositionStruct().getPosition().y;
        float reach = vehicleHullStruct.getColumnSize() * EngineSetting.HALF
                * (Math.abs(matrix4.getM10()) + Math.abs(matrix4.getM11()) + Math.abs(matrix4.getM12()));

        ensureLumpScratch(lumps.size());

        for (int i = 0; i < lumps.size(); i++) {

            VehicleLumpStruct vehicleLumpStruct = lumps.get(i);
            float surface = surfaces[vehicleLumpStruct.getColumnIndex()];

            VehicleSpaceUtility.modelToOffset(vehicleInstance, vehicleLumpStruct.getX(), vehicleLumpStruct.getY(),
                    vehicleLumpStruct.getZ(), pointScratch);
            lumpHeights[i] = pointScratch.y;

            if (Float.isNaN(surface))
                continue;

            float submerged = Math.max(0f, Math.min(1f, (surface - (positionY + pointScratch.y - reach))
                    / (EngineSetting.RADIUS_SIDES * reach)));

            if (submerged <= 0f)
                continue;

            float volume = vehicleLumpStruct.getVolume() * submerged;

            vehicleInstance.applyForce(
                    0f, VehicleSetting.VEHICLE_WATER_DENSITY * volume * gravity, 0f,
                    pointScratch.x, pointScratch.y, pointScratch.z);

            applyDrag(vehicleInstance, vehicleLumpStruct.getColumnIndex(), volume);
        }

        applyFloodWater(vehicleInstance, vehicleHullStruct, gravity);
    }

    private void applyFloodWater(VehicleInstance vehicleInstance, VehicleHullStruct vehicleHullStruct, float gravity) {

        float water = vehicleInstance.getFlood() * vehicleHullStruct.getDryVolume();

        if (water <= 0f)
            return;

        ObjectArrayList<VehicleLumpStruct> lumps = vehicleHullStruct.getLumps();

        for (int i = 0; i < lumps.size(); i++)
            lumpOrder[i] = i;

        IntArrays.quickSort(lumpOrder, 0, lumps.size(), heightOrder);

        for (int i = 0; i < lumps.size() && water > 0f; i++) {

            VehicleLumpStruct vehicleLumpStruct = lumps.get(lumpOrder[i]);
            float volume = Math.min(vehicleLumpStruct.getVolume(), water);

            water -= volume;
            VehicleSpaceUtility.modelToOffset(vehicleInstance, vehicleLumpStruct.getX(), vehicleLumpStruct.getY(),
                    vehicleLumpStruct.getZ(), pointScratch);
            vehicleInstance.applyForce(
                    0f, -VehicleSetting.VEHICLE_WATER_DENSITY * volume * gravity, 0f,
                    pointScratch.x, pointScratch.y, pointScratch.z);
        }
    }

    private void ensureLumpScratch(int lumpCount) {

        if (lumpHeights.length >= lumpCount)
            return;

        lumpHeights = new float[lumpCount];
        lumpOrder = new int[lumpCount];
    }

    private void applyDrag(VehicleInstance vehicleInstance, int columnIndex, float volume) {

        VehicleHandlingStruct vehicleHandlingStruct = vehicleInstance.getVehicleHandle().getHandling();
        float surgeDrag = vehicleInstance.getVehicleHandle().getHull().getSurgeDrag();
        Vector3 velocity = vehicleInstance.getVelocity();
        Vector3 spin = vehicleInstance.getAngularVelocity();
        float[] motion = vehicleInstance.getColumnMotion();
        int motionBase = columnIndex * EngineSetting.AXIS_COUNT;

        float relativeX = velocity.x + spin.y * pointScratch.z - spin.z * pointScratch.y - motion[motionBase];
        float relativeY = velocity.y + spin.z * pointScratch.x - spin.x * pointScratch.z - motion[motionBase + 1];
        float relativeZ = velocity.z + spin.x * pointScratch.y - spin.y * pointScratch.x
                - motion[motionBase + EngineSetting.AXIS_Z];

        VehicleSpaceUtility.toModelDirection(vehicleInstance, relativeX, relativeY, relativeZ, motionScratch);

        float linear = VehicleSetting.VEHICLE_DRAG_LINEAR_SPEED;
        float surge = -surgeDrag * volume * (Math.abs(motionScratch.x) + linear) * motionScratch.x;
        float heave = -vehicleHandlingStruct.getHeaveDrag() * volume * (Math.abs(motionScratch.y) + linear)
                * motionScratch.y;
        float sway = -vehicleHandlingStruct.getSwayDrag() * volume * (Math.abs(motionScratch.z) + linear)
                * motionScratch.z;

        VehicleSpaceUtility.toWorldDirection(vehicleInstance, surge, heave, sway, motionScratch);
        vehicleInstance.applyForce(
                motionScratch.x, motionScratch.y, motionScratch.z,
                pointScratch.x, pointScratch.y, pointScratch.z);
    }

    // Flooding \\

    void flood(VehicleInstance vehicleInstance, float timeStep) {

        VehicleHullStruct vehicleHullStruct = vehicleInstance.getVehicleHandle().getHull();
        VehicleHandlingStruct vehicleHandlingStruct = vehicleInstance.getVehicleHandle().getHandling();
        ObjectArrayList<VehicleColumnStruct> columns = vehicleHullStruct.getColumns();
        float[] surfaces = vehicleInstance.getColumnSurfaces();
        float positionY = vehicleInstance.getWorldPositionStruct().getPosition().y;
        int awash = 0;

        for (int i = 0; i < columns.size(); i++) {

            VehicleColumnStruct vehicleColumnStruct = columns.get(i);

            if (!vehicleColumnStruct.isEdge() || Float.isNaN(surfaces[i]))
                continue;

            VehicleSpaceUtility.modelToOffset(
                    vehicleInstance, vehicleColumnStruct.getX(), vehicleColumnStruct.getTop(),
                    vehicleColumnStruct.getZ(), pointScratch);

            if (positionY + pointScratch.y < surfaces[i])
                awash++;
        }

        float flood = vehicleInstance.getFlood();
        float uprightness = VehicleSpaceUtility.resolveUprightness(vehicleInstance);
        float awashShare = (float) awash / Math.max(1, vehicleHullStruct.getEdgeColumnCount());
        boolean swamped = awashShare >= VehicleSetting.VEHICLE_SWAMP_SHARE;
        boolean heeled = uprightness < VehicleSetting.VEHICLE_DOWNFLOOD_UPRIGHTNESS;

        if (awash > 0 && (swamped || heeled))
            flood += vehicleHandlingStruct.getFloodRate() * awashShare * timeStep;
        else if (uprightness > VehicleSetting.VEHICLE_PUMP_UPRIGHTNESS)
            flood -= vehicleHandlingStruct.getPumpRate() * timeStep;

        vehicleInstance.setFlood(Math.max(0f, Math.min(1f, flood)));
    }

    // Utility \\

    private void resolveEnds(VehicleInstance vehicleInstance, VehicleColumnStruct vehicleColumnStruct) {

        VehicleSpaceUtility.modelToOffset(vehicleInstance, vehicleColumnStruct.getX(), vehicleColumnStruct.getBottom(),
                vehicleColumnStruct.getZ(), lowScratch);
        VehicleSpaceUtility.modelToOffset(vehicleInstance, vehicleColumnStruct.getX(), vehicleColumnStruct.getTop(),
                vehicleColumnStruct.getZ(), highScratch);

        if (lowScratch.y <= highScratch.y)
            return;

        pointScratch.set(lowScratch);
        lowScratch.set(highScratch);
        highScratch.set(pointScratch);
    }
}
