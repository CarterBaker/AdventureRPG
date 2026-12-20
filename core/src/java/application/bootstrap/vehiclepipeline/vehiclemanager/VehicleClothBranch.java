package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.util.VehicleVerletUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

public class VehicleClothBranch extends BranchPackage {

    /*
     * Every sail and flag as cloth: a grid of points VEHICLE_CLOTH_COLUMNS across and VEHICLE_CLOTH_ROWS down from the
     * edge it is bent to, stepped as Verlet cloth in the vehicle's model frame. A sail's head is held along its yard,
     * braced with it, and its two clews are drawn toward where the sheets hold them, so the wind fills it into a belly
     * between them; its rows close up toward the head as it is taken in, so a furled sail hangs gathered under its
     * yard. A flag is held along its pole and streams to leeward, fluttering as hard as the wind blows. The wind each
     * point meets is the wind over the grid less the vehicle's own way, pressing the cloth by how fast it blows past
     * the point, gravity pulls every point down, and the links between neighbours keep the cloth its size. The sails'
     * drive is worked out by VehicleRigBranch from the wind and the canvas set; the cloth is how that canvas is seen.
     */

    // Internal
    private VehicleRigBranch vehicleRigBranch;

    // Scratch
    private Vector3 windScratch;
    private Vector3 gravityScratch;
    private Vector3 restScratch;
    private Quaternion turnScratch;
    private Matrix4 turnMatrix;
    private Matrix4 braceMatrix;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.windScratch = new Vector3();
        this.gravityScratch = new Vector3();
        this.restScratch = new Vector3();
        this.turnScratch = new Quaternion();
        this.turnMatrix = new Matrix4();
        this.braceMatrix = new Matrix4();
    }

    @Override
    protected void get() {
        this.vehicleRigBranch = get(VehicleRigBranch.class);
    }

    // Settle \\

    void settle(VehicleInstance vehicleInstance) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        float[] points = vehicleInstance.getClothPoints();
        float[] previous = vehicleInstance.getClothPrevious();

        for (int clothIndex = 0; clothIndex < vehicleHandle.getClothCount(); clothIndex++) {

            VehiclePartStruct vehiclePartStruct = vehicleHandle.getCloth(clothIndex);
            float gather = resolveGather(vehicleInstance, vehiclePartStruct);

            resolveFrame(vehicleInstance, vehiclePartStruct);

            for (int row = 0; row < VehicleSetting.VEHICLE_CLOTH_ROWS; row++)
                for (int column = 0; column < VehicleSetting.VEHICLE_CLOTH_COLUMNS; column++) {

                    int base = toBase(clothIndex, column, row);

                    resolveRest(vehiclePartStruct, column, row, gather, restScratch);
                    points[base] = restScratch.x;
                    points[base + 1] = restScratch.y;
                    points[base + EngineSetting.AXIS_Z] = restScratch.z;
                    previous[base] = restScratch.x;
                    previous[base + 1] = restScratch.y;
                    previous[base + EngineSetting.AXIS_Z] = restScratch.z;
                }
        }
    }

    // Step \\

    void step(VehicleInstance vehicleInstance, float timeStep) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

        if (vehicleHandle.getClothCount() == 0)
            return;

        vehicleInstance.setClothClock(vehicleInstance.getClothClock() + timeStep);
        vehicleRigBranch.resolveApparentWind(vehicleInstance, windScratch);
        VehicleSpaceUtility.toModelDirection(vehicleInstance, 0f, -PhysicsSetting.GRAVITY_FORCE, 0f, gravityScratch);

        for (int clothIndex = 0; clothIndex < vehicleHandle.getClothCount(); clothIndex++)
            stepCloth(vehicleInstance, clothIndex, vehicleHandle.getCloth(clothIndex), timeStep);
    }

    private void stepCloth(
            VehicleInstance vehicleInstance,
            int clothIndex,
            VehiclePartStruct vehiclePartStruct,
            float timeStep) {

        float[] points = vehicleInstance.getClothPoints();
        float[] previous = vehicleInstance.getClothPrevious();
        boolean sail = vehiclePartStruct.getRole() == VehiclePartRole.SAIL;
        float gather = resolveGather(vehicleInstance, vehiclePartStruct);
        float exposure = sail ? Math.max(gather, VehicleSetting.VEHICLE_SAIL_FURLED_SCALE) : 1f;
        float flutter = sail ? 0f : VehicleSetting.VEHICLE_FLAG_FLUTTER * windScratch.length();
        float stepSquared = timeStep * timeStep;
        float clock = vehicleInstance.getClothClock() * VehicleSetting.VEHICLE_FLAG_FLUTTER_RATE;

        resolveFrame(vehicleInstance, vehiclePartStruct);

        for (int row = 1; row < VehicleSetting.VEHICLE_CLOTH_ROWS; row++)
            for (int column = 0; column < VehicleSetting.VEHICLE_CLOTH_COLUMNS; column++) {

                int base = toBase(clothIndex, column, row);
                float wave = flutter * (float) Math.sin(clock + row * VehicleSetting.VEHICLE_FLAG_FLUTTER_PHASE
                        + column * VehicleSetting.VEHICLE_FLAG_FLUTTER_PHASE * EngineSetting.HALF);

                for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

                    float point = points[base + axis];
                    float speed = (point - previous[base + axis]) / timeStep;
                    float wind = axis == 0 ? windScratch.x : axis == 1 ? windScratch.y : windScratch.z;
                    float pull = axis == 0 ? gravityScratch.x : axis == 1 ? gravityScratch.y : gravityScratch.z;
                    float across = axis == (sail ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z) ? wave : 0f;
                    float push = (wind - speed) * VehicleSetting.VEHICLE_CLOTH_WIND_DRAG * exposure;

                    points[base + axis] = point + (point - previous[base + axis]) * VehicleSetting.VEHICLE_CLOTH_DAMPING
                            + (push + pull * VehicleSetting.VEHICLE_CLOTH_WEIGHT + across) * stepSquared;
                    previous[base + axis] = point;
                }
            }

        float acrossLink = resolveAcrossLength(vehiclePartStruct) / (VehicleSetting.VEHICLE_CLOTH_COLUMNS - 1);
        float downLink = resolveDownLength(vehiclePartStruct) * gather / (VehicleSetting.VEHICLE_CLOTH_ROWS - 1);

        for (int iteration = 0; iteration < VehicleSetting.VEHICLE_CLOTH_ITERATIONS; iteration++) {

            pinEdge(vehicleInstance, clothIndex, vehiclePartStruct, gather);

            if (sail)
                drawClews(vehicleInstance, clothIndex, vehiclePartStruct, gather);

            holdLinks(points, clothIndex, acrossLink, downLink);
        }
    }

    private void pinEdge(
            VehicleInstance vehicleInstance,
            int clothIndex,
            VehiclePartStruct vehiclePartStruct,
            float gather) {

        float[] points = vehicleInstance.getClothPoints();
        float[] previous = vehicleInstance.getClothPrevious();

        for (int column = 0; column < VehicleSetting.VEHICLE_CLOTH_COLUMNS; column++) {

            int base = toBase(clothIndex, column, 0);

            resolveRest(vehiclePartStruct, column, 0, gather, restScratch);
            points[base] = restScratch.x;
            points[base + 1] = restScratch.y;
            points[base + EngineSetting.AXIS_Z] = restScratch.z;
            previous[base] = restScratch.x;
            previous[base + 1] = restScratch.y;
            previous[base + EngineSetting.AXIS_Z] = restScratch.z;
        }
    }

    private void drawClews(
            VehicleInstance vehicleInstance,
            int clothIndex,
            VehiclePartStruct vehiclePartStruct,
            float gather) {

        float[] points = vehicleInstance.getClothPoints();
        int foot = VehicleSetting.VEHICLE_CLOTH_ROWS - 1;
        float share = VehicleSetting.VEHICLE_CLOTH_CLEW_PULL;

        for (int side = 0; side < VehicleSetting.VEHICLE_CLOTH_CLEW_COUNT; side++) {

            int column = side == 0 ? 0 : VehicleSetting.VEHICLE_CLOTH_COLUMNS - 1;
            int base = toBase(clothIndex, column, foot);

            resolveRest(vehiclePartStruct, column, foot, gather, restScratch);
            points[base] += (restScratch.x - points[base]) * share;
            points[base + 1] += (restScratch.y - points[base + 1]) * share;
            points[base + EngineSetting.AXIS_Z] += (restScratch.z - points[base + EngineSetting.AXIS_Z]) * share;
        }
    }

    private void holdLinks(float[] points, int clothIndex, float acrossLink, float downLink) {
        for (int row = 0; row < VehicleSetting.VEHICLE_CLOTH_ROWS; row++)
            for (int column = 0; column < VehicleSetting.VEHICLE_CLOTH_COLUMNS; column++) {

                int base = toBase(clothIndex, column, row);

                if (column + 1 < VehicleSetting.VEHICLE_CLOTH_COLUMNS)
                    VehicleVerletUtility.holdLink(points, base, toBase(clothIndex, column + 1, row), acrossLink,
                            row == 0, row == 0);

                if (row + 1 < VehicleSetting.VEHICLE_CLOTH_ROWS)
                    VehicleVerletUtility.holdLink(points, base, toBase(clothIndex, column, row + 1), downLink,
                            row == 0, false);
            }
    }

    // Rest \\

    private void resolveFrame(VehicleInstance vehicleInstance, VehiclePartStruct vehiclePartStruct) {
        if (vehiclePartStruct.getRole() == VehiclePartRole.SAIL)
            VehicleSpaceUtility.composeBrace(vehicleInstance, vehiclePartStruct.getMastIndex(), turnScratch, turnMatrix,
                    braceMatrix);
        else
            braceMatrix.set(1f);
    }

    private void resolveRest(VehiclePartStruct vehiclePartStruct, int column, int row, float gather, Vector3 out) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float across = (float) column / (VehicleSetting.VEHICLE_CLOTH_COLUMNS - 1);
        float down = (float) row / (VehicleSetting.VEHICLE_CLOTH_ROWS - 1);
        float x;
        float y;
        float z;

        if (vehiclePartStruct.getRole() == VehiclePartRole.SAIL) {
            x = (vehiclePartStruct.getMinX() + vehiclePartStruct.getMaxX()) * EngineSetting.HALF * scale;
            y = vehiclePartStruct.getMaxY() * scale - down * resolveDownLength(vehiclePartStruct) * gather;
            z = vehiclePartStruct.getMinZ() * scale + across * resolveAcrossLength(vehiclePartStruct);
        } else {
            x = vehiclePartStruct.getMaxX() * scale - down * resolveDownLength(vehiclePartStruct);
            y = vehiclePartStruct.getMaxY() * scale - across * resolveAcrossLength(vehiclePartStruct);
            z = (vehiclePartStruct.getMinZ() + vehiclePartStruct.getMaxZ()) * EngineSetting.HALF * scale;
        }

        Matrix4 matrix4 = braceMatrix;

        out.set(
                matrix4.getM00() * x + matrix4.getM01() * y + matrix4.getM02() * z + matrix4.getM03(),
                matrix4.getM10() * x + matrix4.getM11() * y + matrix4.getM12() * z + matrix4.getM13(),
                matrix4.getM20() * x + matrix4.getM21() * y + matrix4.getM22() * z + matrix4.getM23());
    }

    private static float resolveAcrossLength(VehiclePartStruct vehiclePartStruct) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return vehiclePartStruct.getRole() == VehiclePartRole.SAIL
                ? (vehiclePartStruct.getMaxZ() - vehiclePartStruct.getMinZ()) * scale
                : (vehiclePartStruct.getMaxY() - vehiclePartStruct.getMinY()) * scale;
    }

    private static float resolveDownLength(VehiclePartStruct vehiclePartStruct) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return vehiclePartStruct.getRole() == VehiclePartRole.SAIL
                ? (vehiclePartStruct.getMaxY() - vehiclePartStruct.getMinY()) * scale
                : (vehiclePartStruct.getMaxX() - vehiclePartStruct.getMinX()) * scale;
    }

    private static float resolveGather(VehicleInstance vehicleInstance, VehiclePartStruct vehiclePartStruct) {

        if (vehiclePartStruct.getRole() != VehiclePartRole.SAIL)
            return 1f;

        return VehicleSetting.VEHICLE_SAIL_FURLED_SCALE
                + (1f - VehicleSetting.VEHICLE_SAIL_FURLED_SCALE)
                        * vehicleInstance.getSailHoist(vehiclePartStruct.getSailIndex());
    }

    // Utility \\

    public static int toBase(int clothIndex, int column, int row) {
        return ((clothIndex * VehicleSetting.VEHICLE_CLOTH_ROWS + row) * VehicleSetting.VEHICLE_CLOTH_COLUMNS + column)
                * EngineSetting.AXIS_COUNT;
    }
}
