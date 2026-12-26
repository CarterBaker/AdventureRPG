package application.bootstrap.shipwrightpipeline.shipyardmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class ShipyardBerthBranch extends BranchPackage {

    /*
     * Where a yard can stand and where what it builds can be set afloat, for ShipyardManager. berth() sets a vehicle
     * down broadside before a being with its keel just over the highest ground beneath it, and cuts a post for every
     * stretch of it reaching from the ground there to its planking; ground too uneven, too far below or already built
     * on by another vehicle is refused. findWater() looks outward from the yard, ring by ring, for the nearest water
     * deep enough under the whole of a boat, turning it each way; a vehicle that flies goes up from where it stands.
     */

    // Internal
    private VehicleManager vehicleManager;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 modelScratch;
    private Quaternion orientationScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.offsetScratch = new Vector3();
        this.modelScratch = new Vector3();
        this.orientationScratch = new Quaternion();
    }

    @Override
    protected void get() {

        // Internal
        this.vehicleManager = get(VehicleManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
    }

    // Berth \\

    VehicleInstance place(VehicleHandle vehicleHandle, EntityInstance entityInstance, Vector3 direction) {
        return vehicleManager.createBeside(vehicleHandle, entityInstance, direction);
    }

    String berth(VehicleInstance berthVehicleInstance, IntArrayList posts) {

        VehicleHandle vehicleHandle = berthVehicleInstance.getVehicleHandle();
        Vector3 position = berthVehicleInstance.getWorldPositionStruct().getPosition();
        int stations = Math.max(1, (vehicleHandle.getMaxX() - vehicleHandle.getMinX())
                / ShipwrightSetting.YARD_POST_SPACING);
        float highest = -Float.MAX_VALUE;
        float lowest = Float.MAX_VALUE;

        for (int i = 0; i <= stations * ShipwrightSetting.YARD_POST_ROWS.length - 1; i++) {

            int x = resolvePostX(vehicleHandle, i / ShipwrightSetting.YARD_POST_ROWS.length, stations);
            int z = resolvePostZ(vehicleHandle, ShipwrightSetting.YARD_POST_ROWS[i
                    % ShipwrightSetting.YARD_POST_ROWS.length]);
            float ground = findGround(berthVehicleInstance, x, z);

            if (Float.isNaN(ground) || isTaken(berthVehicleInstance, x, z))
                return Float.isNaN(ground)
                        ? ShipwrightSetting.SHIPYARD_REFUSAL_GROUND
                        : ShipwrightSetting.SHIPYARD_REFUSAL_TAKEN;

            highest = Math.max(highest, ground);
            lowest = Math.min(lowest, ground);
        }

        float length = (float) (vehicleHandle.getMaxX() - vehicleHandle.getMinX()) / EngineSetting.SUB_VOXEL_RESOLUTION;

        if (highest - lowest > Math.min(ShipwrightSetting.SHIPYARD_SLOPE_METERS_MAX,
                ShipwrightSetting.SHIPYARD_SLOPE_METERS + length * ShipwrightSetting.SHIPYARD_SLOPE_SHARE))
            return ShipwrightSetting.SHIPYARD_REFUSAL_UNEVEN;

        float keel = highest + ShipwrightSetting.SHIPYARD_CLEARANCE_METERS;

        position.y = keel + vehicleHandle.getHull().getCenterOfMass().y
                - (float) vehicleHandle.getMinY() / EngineSetting.SUB_VOXEL_RESOLUTION;
        cutPosts(berthVehicleInstance, stations, keel, posts);

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private void cutPosts(VehicleInstance berthVehicleInstance, int stations, float keel, IntArrayList posts) {

        VehicleHandle vehicleHandle = berthVehicleInstance.getVehicleHandle();
        int raise = ShipwrightSetting.SHIPYARD_RAISE_BLOCKS * EngineSetting.SUB_VOXEL_RESOLUTION;

        for (int station = 0; station < stations; station++)
            for (float row : ShipwrightSetting.YARD_POST_ROWS) {

                int x = resolvePostX(vehicleHandle, station, stations);
                int z = resolvePostZ(vehicleHandle, row);
                int underside = findUnderside(vehicleHandle, x, z);

                if (underside == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                int bottom = vehicleHandle.getMinY() + raise + Math.round(
                        (findGround(berthVehicleInstance, x, z) - keel) * EngineSetting.SUB_VOXEL_RESOLUTION);

                posts.add(x);
                posts.add(z);
                posts.add(Math.max(0, bottom));
                posts.add(underside + raise);
            }
    }

    private static int resolvePostX(VehicleHandle vehicleHandle, int station, int stations) {
        return vehicleHandle.getMinX() + (vehicleHandle.getMaxX() - vehicleHandle.getMinX())
                * (station * EngineSetting.HALVES_PER_WHOLE + 1) / (stations * EngineSetting.HALVES_PER_WHOLE);
    }

    private static int resolvePostZ(VehicleHandle vehicleHandle, float row) {
        return vehicleHandle.getMinZ() + Math.round((vehicleHandle.getMaxZ() - vehicleHandle.getMinZ()) * row);
    }

    private static int findUnderside(VehicleHandle vehicleHandle, int x, int z) {

        for (int y = vehicleHandle.getMinY(); y < vehicleHandle.getMaxY(); y++)
            if (vehicleHandle.getSolidGrid().isFilled(x, y, z))
                return y;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Ground \\

    private float findGround(VehicleInstance berthVehicleInstance, int x, int z) {

        Vector3 position = berthVehicleInstance.getWorldPositionStruct().getPosition();
        long chunkCoordinate = berthVehicleInstance.getWorldPositionStruct().getChunkCoordinate();

        toOffset(berthVehicleInstance, x, z);

        int subX = SubBlockSampleUtility.toSub(position.x + offsetScratch.x);
        int subZ = SubBlockSampleUtility.toSub(position.z + offsetScratch.z);
        int top = SubBlockSampleUtility.toSub(position.y + ShipwrightSetting.SHIPYARD_GROUND_ABOVE_METERS);
        int bottom = SubBlockSampleUtility.toSub(position.y - ShipwrightSetting.SHIPYARD_GROUND_BELOW_METERS);

        for (int subY = top; subY >= bottom; subY--)
            if (SubBlockSampleUtility.isSolid(
                    worldStreamManager, blockManager, chunkCoordinate, subX, subY, subZ))
                return subY == top ? Float.NaN : (subY + 1) * GeometrySetting.SUB_BLOCK_SIZE;

        return Float.NaN;
    }

    private boolean isTaken(VehicleInstance berthVehicleInstance, int x, int z) {

        Vector3 position = berthVehicleInstance.getWorldPositionStruct().getPosition();

        toOffset(berthVehicleInstance, x, z);

        for (int i = 0; i < vehicleManager.getVehicles().size(); i++) {

            VehicleInstance vehicleInstance = vehicleManager.getVehicles().get(i);
            VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

            if (vehicleInstance.getWorldHandle() != berthVehicleInstance.getWorldHandle())
                continue;

            VehicleSpaceUtility.toModel(vehicleInstance,
                    berthVehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                    position.x + offsetScratch.x, position.y, position.z + offsetScratch.z, modelScratch);
            modelScratch.multiply(EngineSetting.SUB_VOXEL_RESOLUTION);

            if (modelScratch.x >= vehicleHandle.getMinX() && modelScratch.x <= vehicleHandle.getMaxX()
                    && modelScratch.z >= vehicleHandle.getMinZ() && modelScratch.z <= vehicleHandle.getMaxZ())
                return true;
        }

        return false;
    }

    private void toOffset(VehicleInstance vehicleInstance, int x, int z) {
        VehicleSpaceUtility.modelToOffset(
                vehicleInstance,
                (float) x / EngineSetting.SUB_VOXEL_RESOLUTION,
                vehicleInstance.getVehicleHandle().getHull().getCenterOfMass().y,
                (float) z / EngineSetting.SUB_VOXEL_RESOLUTION,
                offsetScratch);
    }

    // Water \\

    VehicleInstance findWater(VehicleInstance berthVehicleInstance) {

        VehicleHandle vehicleHandle = berthVehicleInstance.getVehicleHandle();
        Vector3 position = berthVehicleInstance.getWorldPositionStruct().getPosition();
        float heading = VehicleSpaceUtility.resolveHeading(berthVehicleInstance);

        for (int turn = 0; turn < ShipwrightSetting.SHIPYARD_WATER_TURNS; turn++) {

            VehicleInstance afloatVehicleInstance = vehicleManager.createVehicle(
                    vehicleHandle,
                    berthVehicleInstance.getWorldHandle(),
                    berthVehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                    new Vector3(position),
                    vehicleManager.resolveLevelOrientation(
                            heading + turn * (float) Math.PI / ShipwrightSetting.SHIPYARD_WATER_TURNS,
                            orientationScratch));

            if (seek(afloatVehicleInstance, position))
                return afloatVehicleInstance;
        }

        return null;
    }

    private boolean seek(VehicleInstance afloatVehicleInstance, Vector3 center) {

        float centerX = center.x;
        float centerZ = center.z;
        Vector3 position = afloatVehicleInstance.getWorldPositionStruct().getPosition();

        for (int ring = 0; ring < ShipwrightSetting.SHIPYARD_WATER_RINGS; ring++)
            for (int spoke = 0; spoke < ShipwrightSetting.SHIPYARD_WATER_SPOKES; spoke++) {

                float angle = spoke * EngineSetting.FULL_TURN_RADIANS / ShipwrightSetting.SHIPYARD_WATER_SPOKES;
                float radius = ring * ShipwrightSetting.SHIPYARD_WATER_RING_METERS;

                position.x = centerX + radius * (float) Math.cos(angle);
                position.z = centerZ + radius * (float) Math.sin(angle);

                if (floats(afloatVehicleInstance))
                    return true;
            }

        return false;
    }

    private boolean floats(VehicleInstance afloatVehicleInstance) {

        VehicleHandle vehicleHandle = afloatVehicleInstance.getVehicleHandle();
        Vector3 position = afloatVehicleInstance.getWorldPositionStruct().getPosition();
        float draft = vehicleHandle.getHull().getDraft() + ShipwrightSetting.SHIPYARD_CLEARANCE_METERS;
        int across = ShipwrightSetting.SHIPYARD_WATER_SAMPLES;

        for (int i = across * across - 1; i >= 0; i--) {

            toOffset(
                    afloatVehicleInstance,
                    vehicleHandle.getMinX() + (vehicleHandle.getMaxX() - vehicleHandle.getMinX())
                            * (i / across) / (across - 1),
                    vehicleHandle.getMinZ() + (vehicleHandle.getMaxZ() - vehicleHandle.getMinZ())
                            * (i % across) / (across - 1));

            if (vehicleManager.measureDepth(
                    afloatVehicleInstance, position.x + offsetScratch.x, position.z + offsetScratch.z) < draft)
                return false;
        }

        return true;
    }
}
