package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.physicspipeline.PhysicsSetting;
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
     * Every sail and flag as cloth: a grid of points VEHICLE_CLOTH_COLUMNS
     * across and VEHICLE_CLOTH_ROWS down from the edge it is bent to, stepped
     * as Verlet cloth in the vehicle's model frame. A sail's head is held
     * along its yard, braced with it, and its two clews are drawn toward
     * where the sheets hold them, so the wind fills it into a belly between
     * them; its rows close up toward the head as it is taken in, so a furled
     * sail hangs gathered under its yard. A flag is held along its pole and
     * streams to leeward, fluttering as hard as the wind blows. The wind
     * each point meets is the wind over the grid less the vehicle's own way,
     * pressing the cloth by how fast it blows past the point, gravity pulls
     * every point down, and the links between neighbours keep the cloth its
     * size. The sails' drive is worked out by VehicleRigBranch from the wind
     * and the canvas set; the cloth is how that canvas is seen.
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

    // Base \\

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

    // Every piece of cloth laid at rest where its edge holds it, nothing moving
    void settle(VehicleInstance vehicle) {

        VehicleHandle vehicleHandle = vehicle.getVehicleHandle();
        float[] points = vehicle.getClothPoints();
        float[] previous = vehicle.getClothPrevious();

        for (int clothIndex = 0; clothIndex < vehicleHandle.getClothCount(); clothIndex++) {

            VehiclePartStruct part = vehicleHandle.getCloth(clothIndex);
            float gather = resolveGather(vehicle, part);

            resolveFrame(vehicle, part);

            for (int row = 0; row < EngineSetting.VEHICLE_CLOTH_ROWS; row++)
                for (int column = 0; column < EngineSetting.VEHICLE_CLOTH_COLUMNS; column++) {

                    int base = toBase(clothIndex, column, row);

                    resolveRest(part, column, row, gather, restScratch);
                    points[base] = restScratch.x;
                    points[base + 1] = restScratch.y;
                    points[base + 2] = restScratch.z;
                    previous[base] = restScratch.x;
                    previous[base + 1] = restScratch.y;
                    previous[base + 2] = restScratch.z;
                }
        }
    }

    // Step \\

    void step(VehicleInstance vehicle, float timeStep) {

        VehicleHandle vehicleHandle = vehicle.getVehicleHandle();

        if (vehicleHandle.getClothCount() == 0)
            return;

        vehicle.setClothClock(vehicle.getClothClock() + timeStep);
        vehicleRigBranch.resolveApparentWind(vehicle, windScratch);
        VehicleSpaceUtility.toModelDirection(vehicle, 0f, -PhysicsSetting.GRAVITY_FORCE, 0f, gravityScratch);

        for (int clothIndex = 0; clothIndex < vehicleHandle.getClothCount(); clothIndex++)
            stepCloth(vehicle, clothIndex, vehicleHandle.getCloth(clothIndex), timeStep);
    }

    // One piece of cloth: every free point carried on by its last motion, damped, pressed by the wind blowing past
    // it and pulled down; then its edge held, a sail's clews drawn toward their sheets, and every link kept to its
    // length
    private void stepCloth(VehicleInstance vehicle, int clothIndex, VehiclePartStruct part, float timeStep) {

        float[] points = vehicle.getClothPoints();
        float[] previous = vehicle.getClothPrevious();
        boolean sail = part.getRole() == VehiclePartRole.SAIL;
        float gather = resolveGather(vehicle, part);
        float exposure = sail ? Math.max(gather, EngineSetting.VEHICLE_SAIL_FURLED_SCALE) : 1f;
        float flutter = sail ? 0f : EngineSetting.VEHICLE_FLAG_FLUTTER * windScratch.length();
        float stepSquared = timeStep * timeStep;
        float clock = vehicle.getClothClock() * EngineSetting.VEHICLE_FLAG_FLUTTER_RATE;

        resolveFrame(vehicle, part);

        for (int row = 1; row < EngineSetting.VEHICLE_CLOTH_ROWS; row++)
            for (int column = 0; column < EngineSetting.VEHICLE_CLOTH_COLUMNS; column++) {

                int base = toBase(clothIndex, column, row);
                float wave = flutter * (float) Math.sin(clock + row * EngineSetting.VEHICLE_FLAG_FLUTTER_PHASE
                        + column * EngineSetting.VEHICLE_FLAG_FLUTTER_PHASE * 0.5f);

                for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

                    float point = points[base + axis];
                    float speed = (point - previous[base + axis]) / timeStep;
                    float wind = axis == 0 ? windScratch.x : axis == 1 ? windScratch.y : windScratch.z;
                    float pull = axis == 0 ? gravityScratch.x : axis == 1 ? gravityScratch.y : gravityScratch.z;
                    float across = axis == (sail ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z) ? wave : 0f;
                    float push = (wind - speed) * EngineSetting.VEHICLE_CLOTH_WIND_DRAG * exposure;

                    points[base + axis] = point + (point - previous[base + axis]) * EngineSetting.VEHICLE_CLOTH_DAMPING
                            + (push + pull * EngineSetting.VEHICLE_CLOTH_WEIGHT + across) * stepSquared;
                    previous[base + axis] = point;
                }
            }

        float acrossLink = resolveAcrossLength(part) / (EngineSetting.VEHICLE_CLOTH_COLUMNS - 1);
        float downLink = resolveDownLength(part) * gather / (EngineSetting.VEHICLE_CLOTH_ROWS - 1);

        for (int iteration = 0; iteration < EngineSetting.VEHICLE_CLOTH_ITERATIONS; iteration++) {

            pinEdge(vehicle, clothIndex, part, gather);

            if (sail)
                drawClews(vehicle, clothIndex, part, gather);

            holdLinks(points, clothIndex, acrossLink, downLink);
        }
    }

    // The edge the cloth is bent to held where it stands: a sail's head along its braced yard, a flag's along its
    // pole
    private void pinEdge(VehicleInstance vehicle, int clothIndex, VehiclePartStruct part, float gather) {

        float[] points = vehicle.getClothPoints();
        float[] previous = vehicle.getClothPrevious();

        for (int column = 0; column < EngineSetting.VEHICLE_CLOTH_COLUMNS; column++) {

            int base = toBase(clothIndex, column, 0);

            resolveRest(part, column, 0, gather, restScratch);
            points[base] = restScratch.x;
            points[base + 1] = restScratch.y;
            points[base + 2] = restScratch.z;
            previous[base] = restScratch.x;
            previous[base + 1] = restScratch.y;
            previous[base + 2] = restScratch.z;
        }
    }

    // A sail's two clews drawn a share of the way toward where their sheets hold them each pass
    private void drawClews(VehicleInstance vehicle, int clothIndex, VehiclePartStruct part, float gather) {

        float[] points = vehicle.getClothPoints();
        int foot = EngineSetting.VEHICLE_CLOTH_ROWS - 1;
        float share = EngineSetting.VEHICLE_CLOTH_CLEW_PULL;

        for (int side = 0; side < 2; side++) {

            int column = side == 0 ? 0 : EngineSetting.VEHICLE_CLOTH_COLUMNS - 1;
            int base = toBase(clothIndex, column, foot);

            resolveRest(part, column, foot, gather, restScratch);
            points[base] += (restScratch.x - points[base]) * share;
            points[base + 1] += (restScratch.y - points[base + 1]) * share;
            points[base + 2] += (restScratch.z - points[base + 2]) * share;
        }
    }

    // Every link across and down kept to its length, the edge row fixed
    private void holdLinks(float[] points, int clothIndex, float acrossLink, float downLink) {

        for (int row = 0; row < EngineSetting.VEHICLE_CLOTH_ROWS; row++)
            for (int column = 0; column < EngineSetting.VEHICLE_CLOTH_COLUMNS; column++) {

                int base = toBase(clothIndex, column, row);

                if (column + 1 < EngineSetting.VEHICLE_CLOTH_COLUMNS)
                    VehicleVerletUtility.holdLink(points, base, toBase(clothIndex, column + 1, row), acrossLink,
                            row == 0, row == 0);

                if (row + 1 < EngineSetting.VEHICLE_CLOTH_ROWS)
                    VehicleVerletUtility.holdLink(points, base, toBase(clothIndex, column, row + 1), downLink,
                            row == 0, false);
            }
    }

    // Rest \\

    // The turn the cloth's edge stands at: a sail braced with its mast's yards, a flag as it was built
    private void resolveFrame(VehicleInstance vehicle, VehiclePartStruct part) {

        if (part.getRole() == VehiclePartRole.SAIL)
            VehicleSpaceUtility.composeBrace(vehicle, part.getMastIndex(), turnScratch, turnMatrix, braceMatrix);
        else
            braceMatrix.set(1f);
    }

    // Where a point of the cloth hangs at rest, turned with its edge: a sail across its yard and down from its head,
    // its rows closed up by how far it is gathered; a flag down its pole and out aft from it
    private void resolveRest(VehiclePartStruct part, int column, int row, float gather, Vector3 out) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float across = (float) column / (EngineSetting.VEHICLE_CLOTH_COLUMNS - 1);
        float down = (float) row / (EngineSetting.VEHICLE_CLOTH_ROWS - 1);
        float x;
        float y;
        float z;

        if (part.getRole() == VehiclePartRole.SAIL) {
            x = (part.getMinX() + part.getMaxX()) * 0.5f * scale;
            y = part.getMaxY() * scale - down * resolveDownLength(part) * gather;
            z = part.getMinZ() * scale + across * resolveAcrossLength(part);
        } else {
            x = part.getMaxX() * scale - down * resolveDownLength(part);
            y = part.getMaxY() * scale - across * resolveAcrossLength(part);
            z = (part.getMinZ() + part.getMaxZ()) * 0.5f * scale;
        }

        float[] m = braceMatrix.val;

        out.set(
                m[0] * x + m[4] * y + m[8] * z + m[12],
                m[1] * x + m[5] * y + m[9] * z + m[13],
                m[2] * x + m[6] * y + m[10] * z + m[14]);
    }

    // How far the cloth reaches along its edge, in blocks: a sail across its yard, a flag down its pole
    private static float resolveAcrossLength(VehiclePartStruct part) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return part.getRole() == VehiclePartRole.SAIL
                ? (part.getMaxZ() - part.getMinZ()) * scale
                : (part.getMaxY() - part.getMinY()) * scale;
    }

    // How far the cloth reaches away from its edge, in blocks: a sail down from its head, a flag out from its pole
    private static float resolveDownLength(VehiclePartStruct part) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return part.getRole() == VehiclePartRole.SAIL
                ? (part.getMaxY() - part.getMinY()) * scale
                : (part.getMaxX() - part.getMinX()) * scale;
    }

    // How far the cloth's rows are spread, a sail by how far it is set and a flag always fully
    private static float resolveGather(VehicleInstance vehicle, VehiclePartStruct part) {

        if (part.getRole() != VehiclePartRole.SAIL)
            return 1f;

        return EngineSetting.VEHICLE_SAIL_FURLED_SCALE
                + (1f - EngineSetting.VEHICLE_SAIL_FURLED_SCALE) * vehicle.getSailHoist(part.getSailIndex());
    }

    // Utility \\

    // The first float of a point of a piece of cloth
    public static int toBase(int clothIndex, int column, int row) {
        return ((clothIndex * EngineSetting.VEHICLE_CLOTH_ROWS + row) * EngineSetting.VEHICLE_CLOTH_COLUMNS + column)
                * EngineSetting.AXIS_COUNT;
    }
}
