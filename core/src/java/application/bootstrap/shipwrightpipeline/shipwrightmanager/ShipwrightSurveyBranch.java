package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipSurveyStruct;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleLiftUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHullStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipwrightSurveyBranch extends BranchPackage {

    /*
     * Measures a compiled ship the way the game will sail it. Its triangles are counted through the vehicle mesher
     * itself, so the count is what it will draw. Its hull is worked out exactly as VehicleManager will float it. Its
     * speed is where a wind's push on every sail set square, as VehicleRigBranch pushes a sail, comes level with the
     * water's drag along the length on everything under the waterline, as VehicleHullBranch drags it — so a finer bow
     * below the waterline is a faster ship here and at sea alike — worked out for a fair breeze and for a gale. Its
     * reserve is how much more sea its hull displaces sunk to its sill than it weighs. Its stability is how far it can
     * be heeled, a few degrees at a time, and still be pushed back upright by the very lumps the sea lifts it by, so a
     * ship too tall or too narrow for what it carries capsizes here as surely as it will once launched. A ship with an
     * envelope or thrusters is surveyed for what lifts it instead: the gas it holds, the weight its thrusters could
     * bear alone, and whether its hull is closed all round.
     */

    // Internal
    private VehicleManager vehicleManager;

    // Scratch
    private int[] extent;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.extent = new int[EngineSetting.RANGE_ENDS];
    }

    @Override
    protected void get() {
        this.vehicleManager = get(VehicleManager.class);
    }

    // Survey \\

    void survey(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            ShipSurveyStruct shipSurveyStruct) {

        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();
        int triangles = parts.isEmpty() ? 0 : vehicleManager.countTriangles(parts);
        float length = resolveLength(shipBlueprintStruct);
        float beam = resolveBeam(shipBlueprintStruct);

        if (shipBlueprintStruct.hasLift()) {
            shipSurveyStruct.set(
                    triangles, 0f, 0f, shipLayoutStruct.getMass(), 0f, length, beam, 0f, 0f, 0f, 0f,
                    shipLayoutStruct.getSailCount(), 0f);
            shipSurveyStruct.setFlight(
                    resolveGasLift(parts), resolveThrustLift(parts),
                    vehicleManager.isAirtight(parts, shipLayoutStruct.getCargoBoxes()));
            return;
        }

        if (!shipLayoutStruct.isAfloat()) {
            shipSurveyStruct.set(triangles, 0f, 0f, shipLayoutStruct.getMass(), shipLayoutStruct.getBallastMass(),
                    length, beam, 0f, 0f, 0f, 0f,
                    shipLayoutStruct.getSailCount(), 0f);
            return;
        }

        String name = shipBlueprintStruct.getDisplayName();
        float mass = shipLayoutStruct.getMass();
        VehicleHullStruct vehicleHullStruct = vehicleManager.surveyHull(name, parts, shipLayoutStruct.getDraft(),
                shipLayoutStruct.getCenterOfMassHeight());
        float sailArea = resolveSailArea(parts);
        float drag = vehicleHullStruct.getSurgeDrag() * mass / VehicleSetting.VEHICLE_WATER_DENSITY;
        float capacity = vehicleManager.resolveDisplacement(name, parts, shipLayoutStruct.getSillHeight());

        shipSurveyStruct.set(
                triangles,
                resolveSpeed(sailArea, drag, ShipwrightSetting.SHIPWRIGHT_BREEZE_WIND),
                resolveSpeed(sailArea, drag, ShipwrightSetting.SHIPWRIGHT_GALE_WIND),
                mass,
                shipLayoutStruct.getBallastMass(),
                length,
                beam,
                shipLayoutStruct.getDraft(),
                shipLayoutStruct.getSillHeight() - shipLayoutStruct.getDraft(),
                Math.max(0f, capacity - mass) / Math.max(mass, EngineSetting.DIVISION_EPSILON),
                resolveStableDegrees(vehicleHullStruct),
                shipLayoutStruct.getSailCount(),
                (float) Math.toDegrees(vehicleHullStruct.getEntryAngle()));
    }

    // Lift \\

    boolean isLifted(ShipLayoutStruct shipLayoutStruct) {
        return resolveGasLift(shipLayoutStruct.getParts()) + resolveThrustLift(shipLayoutStruct.getParts())
                > shipLayoutStruct.getMass();
    }

    private static float resolveGasLift(ObjectArrayList<VehiclePartStruct> parts) {
        return VehicleLiftUtility.resolveGasVolume(parts) * ShipwrightSetting.DEFAULT_VEHICLE_ENVELOPE_LIFT;
    }

    private static float resolveThrustLift(ObjectArrayList<VehiclePartStruct> parts) {
        return VehicleLiftUtility.resolveThrust(parts) / PhysicsSetting.GRAVITY_FORCE;
    }

    // Stability \\

    private float resolveStableDegrees(VehicleHullStruct vehicleHullStruct) {

        float step = ShipwrightSetting.SHIPWRIGHT_STABILITY_STEP_DEGREES;
        float stable = 0f;

        for (float heel = step; heel <= ShipwrightSetting.SHIPWRIGHT_STABILITY_MAX_DEGREES; heel += step) {

            if (vehicleManager.resolveRightingArm(vehicleHullStruct, (float) Math.toRadians(heel)) <= 0f)
                return stable;

            stable = heel;
        }

        return stable;
    }

    // Speed \\

    private float resolveSailArea(ObjectArrayList<VehiclePartStruct> parts) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float area = 0f;

        for (int i = 0; i < parts.size(); i++) {

            VehiclePartStruct vehiclePartStruct = parts.get(i);

            if (vehiclePartStruct.getRole() == VehiclePartRole.SAIL)
                area += (vehiclePartStruct.getMaxY() - vehiclePartStruct.getMinY()) * scale
                        * (vehiclePartStruct.getMaxZ() - vehiclePartStruct.getMinZ()) * scale;
        }

        return area;
    }

    private float resolveSpeed(float sailArea, float drag, float wind) {

        float push = EngineSetting.HALF * VehicleSetting.VEHICLE_AIR_DENSITY * sailArea
                * ShipwrightSetting.DEFAULT_VEHICLE_SAIL_FORCE;
        float linear = VehicleSetting.VEHICLE_DRAG_LINEAR_SPEED;

        if (push <= 0f)
            return 0f;

        if (drag <= 0f)
            return wind;

        float a = push - drag;
        float b = -(EngineSetting.QUADRATIC_CROSS_TERM * push * wind + drag * linear);
        float c = push * wind * wind;

        if (Math.abs(a) < EngineSetting.DIVISION_EPSILON)
            return Math.max(0f, Math.min(wind, -c / b));

        float root = (float) Math.sqrt(Math.max(0f, b * b - EngineSetting.QUADRATIC_DISCRIMINANT_FACTOR * a * c));
        float low = (-b - root) / (EngineSetting.QUADRATIC_ROOT_DIVISOR * a);
        float high = (-b + root) / (EngineSetting.QUADRATIC_ROOT_DIVISOR * a);

        return Math.max(0f, Math.min(wind, low >= 0f && low <= wind ? low : high));
    }

    // Dimensions \\

    private float resolveLength(ShipBlueprintStruct shipBlueprintStruct) {

        if (!shipBlueprintStruct.resolveExtent(extent))
            return 0f;

        return (extent[1] - extent[0] + 1) * GeometrySetting.SUB_BLOCK_SIZE;
    }

    private float resolveBeam(ShipBlueprintStruct shipBlueprintStruct) {

        int widest = 0;

        for (int deck = 0; deck < shipBlueprintStruct.getDeckCount(); deck++)
            for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
                widest = Math.max(widest, shipBlueprintStruct.getOutline(deck, x));

        return widest * ShipwrightSetting.SHIP_SIDES * GeometrySetting.SUB_BLOCK_SIZE;
    }
}
