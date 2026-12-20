package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandlingStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleSailStruct;
import application.bootstrap.weatherpipeline.wind.WindHandle;
import application.bootstrap.weatherpipeline.wind.WindInstance;
import application.bootstrap.weatherpipeline.windmanager.WindManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

class VehicleRigBranch extends BranchPackage {

    /*
     * A vehicle's drives and rudder. Every drive it carries adds to one
     * propulsion: sails set and drawing, motors running and an envelope
     * holding gas. Once a step the wheel or the console swings the rudder
     * while the helm is held over, but only while someone stands at the
     * helm, every anchor is aboard and something drives the vehicle;
     * otherwise the rudder swings free with the sea running across the hull,
     * so a vehicle under way with no hand at the helm wanders where the wind
     * and waves turn it. The motors run only while a hand stands at the helm
     * with the anchors aboard, starting at full ahead as the helm is taken,
     * the throttle opened ahead or closed astern by the helmsman's input, and
     * their blades turn as fast as they run; the envelope's gas is let in or
     * out toward what the helmsman asks and is held where it stands once the
     * helm is left. Every sail is set or taken in at its hoist rate, and every
     * mast's yards brace toward the angle that draws the most drive from the
     * wind across the deck, within their limit. Every sub-step each sail is
     * pushed along its face by the wind it meets, the wind over the grid less
     * the sail's own motion, at the pressure that wind has across the face,
     * scaled by how far the sail is set, through its centre high above the
     * hull, so a press of canvas heels the hull over and canvas taken aback
     * drives it astern; each motor thrusts along the length, swung with the
     * rudder so it steers the vehicle in the air as on the water, by the disc
     * its blades sweep; the envelope lifts through its centre by the gas it
     * holds, less as the air thins with height, and drags through the air;
     * and the rudder under the stern pushes across the hull by the water
     * streaming past it, which only bites while the hull makes way.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private WindManager windManager;
    private TideManager tideManager;

    // Scratch
    private Vector3 windScratch;
    private Vector3 pointScratch;
    private Vector3 normalScratch;
    private Vector3 bodyScratch;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.windScratch = new Vector3();
        this.pointScratch = new Vector3();
        this.normalScratch = new Vector3();
        this.bodyScratch = new Vector3();
    }

    @Override
    protected void get() {
        this.worldStreamManager = get(WorldStreamManager.class);
        this.windManager = get(WindManager.class);
        this.tideManager = get(TideManager.class);
    }

    // Trim \\

    void trim(VehicleInstance vehicle, float timeStep) {

        VehicleHandlingStruct handling = vehicle.getVehicleHandle().getHandling();
        float rudderStep = handling.getRudderRate() * timeStep;
        float rudder = vehicle.getRudderAngle();

        if (isSteered(vehicle))
            rudder += vehicle.getWheelInput() * rudderStep;
        else
            rudder += clamp(resolveFreeRudder(vehicle, handling) - rudder, -rudderStep, rudderStep);

        vehicle.setRudderAngle(clamp(rudder, -handling.getRudderLimit(), handling.getRudderLimit()));

        hoistSails(vehicle, handling.getHoistRate() * timeStep);
        braceYards(vehicle, handling, timeStep);
        runMotors(vehicle, timeStep);
        inflateEnvelope(vehicle, timeStep);
    }

    // Steering \\

    // True while the helm answers: someone stands at it, the anchors are aboard and the vehicle is driven
    private boolean isSteered(VehicleInstance vehicle) {
        return vehicle.getHelmsman() != null && !vehicle.isMoored() && isPropelled(vehicle);
    }

    // True while anything drives the vehicle: a sail drawing, the motors running or the envelope holding gas
    boolean isPropelled(VehicleInstance vehicle) {

        for (int sailIndex = 0; sailIndex < vehicle.getVehicleHandle().getSailCount(); sailIndex++)
            if (vehicle.getSailHoist(sailIndex) > EngineSetting.VEHICLE_PROPELLED_HOIST)
                return true;

        return isMotorRunning(vehicle) || vehicle.getInflation() > EngineSetting.VEHICLE_PROPELLED_INFLATION;
    }

    // True while the motors drive: the vehicle has any, a hand stands at the helm and the anchors are aboard
    private boolean isMotorRunning(VehicleInstance vehicle) {
        return vehicle.getVehicleHandle().getMotorCount() > 0 && vehicle.getHelmsman() != null
                && !vehicle.isMoored();
    }

        // The angle a free rudder swings toward: pushed over by the sea running across the hull, on average over every
    // column, so it wanders as the waves pass under it
    private float resolveFreeRudder(VehicleInstance vehicle, VehicleHandlingStruct handling) {

        float[] motion = vehicle.getColumnMotion();
        int columns = motion.length / EngineSetting.AXIS_COUNT;

        if (columns == 0)
            return 0f;

        float seaX = 0f;
        float seaY = 0f;
        float seaZ = 0f;

        for (int i = 0; i < columns; i++) {
            seaX += motion[i * EngineSetting.AXIS_COUNT];
            seaY += motion[i * EngineSetting.AXIS_COUNT + 1];
            seaZ += motion[i * EngineSetting.AXIS_COUNT + 2];
        }

        VehicleSpaceUtility.toModelDirection(vehicle, seaX / columns, seaY / columns, seaZ / columns, bodyScratch);

        return clamp(bodyScratch.z * EngineSetting.VEHICLE_FREE_RUDDER_GAIN,
                -handling.getRudderLimit(), handling.getRudderLimit());
    }

    private void hoistSails(VehicleInstance vehicle, float hoistStep) {

        for (int sailIndex = 0; sailIndex < vehicle.getVehicleHandle().getSailCount(); sailIndex++) {

            float target = vehicle.isSailSet(sailIndex) ? 1f : 0f;
            float hoist = vehicle.getSailHoist(sailIndex);

            vehicle.setSailHoist(sailIndex, hoist + clamp(target - hoist, -hoistStep, hoistStep));
        }
    }

    // Drive \\

    // The throttle opened ahead or closed astern by the helmsman's input, the motors stopped with no hand at the
    // helm, and every motor's blades turned as fast as it runs
    private void runMotors(VehicleInstance vehicle, float timeStep) {

        if (!isMotorRunning(vehicle)) {
            vehicle.setThrottle(0f);
            return;
        }

        float throttle = vehicle.getThrottle() + vehicle.getThrottleInput() * EngineSetting.VEHICLE_THROTTLE_RATE
                * timeStep;

        vehicle.setThrottle(clamp(throttle, -EngineSetting.VEHICLE_MOTOR_ASTERN_SHARE, 1f));
        vehicle.setMotorTurn((vehicle.getMotorTurn() + vehicle.getThrottle()
                * EngineSetting.VEHICLE_MOTOR_SPIN_RATE * timeStep) % EngineSetting.VEHICLE_FULL_TURN);
    }

    // The envelope's gas let in or out toward what the helmsman asks, held where it stands with no hand at the helm
    private void inflateEnvelope(VehicleInstance vehicle, float timeStep) {

        if (!vehicle.getVehicleHandle().hasEnvelope())
            return;

        float target = clamp(vehicle.getInflationTarget()
                + vehicle.getLiftInput() * EngineSetting.VEHICLE_INFLATION_RATE * timeStep, 0f, 1f);
        float step = EngineSetting.VEHICLE_INFLATION_RATE * timeStep;

        vehicle.setInflationTarget(target);
        vehicle.setInflation(vehicle.getInflation() + clamp(target - vehicle.getInflation(), -step, step));
    }

    // Sails \\

    // Each mast's yards swing toward the brace that turns the most of the wind across the deck into drive
    private void braceYards(VehicleInstance vehicle, VehicleHandlingStruct handling, float timeStep) {

        resolveWind(vehicle, windScratch);

        Vector3 velocity = vehicle.getVelocity();
        VehicleSpaceUtility.toModelDirection(
                vehicle,
                windScratch.x - velocity.x,
                0f,
                windScratch.z - velocity.z,
                bodyScratch);

        float target = resolveBestBrace(bodyScratch.x, bodyScratch.z, handling.getBraceLimit());
        float braceStep = handling.getBraceRate() * timeStep;

        for (int mastIndex = 0; mastIndex < vehicle.getVehicleHandle().getMastCount(); mastIndex++) {

            float brace = vehicle.getBraceAngle(mastIndex);

            vehicle.setBraceAngle(mastIndex, brace + clamp(target - brace, -braceStep, braceStep));
        }
    }

    // The brace whose face draws the most forward drive from a wind given in model axes
    private float resolveBestBrace(float windX, float windZ, float braceLimit) {

        int samples = EngineSetting.VEHICLE_BRACE_SAMPLES;
        float best = 0f;
        float bestDrive = -Float.MAX_VALUE;

        for (int sample = 0; sample < samples; sample++) {

            float brace = -braceLimit + 2f * braceLimit * sample / (samples - 1);
            float normalX = (float) Math.cos(brace);
            float normalZ = (float) -Math.sin(brace);
            float across = windX * normalX + windZ * normalZ;
            float drive = across * Math.abs(across) * normalX;

            if (drive <= bestDrive)
                continue;

            best = brace;
            bestDrive = drive;
        }

        return best;
    }

    // Forces \\

    void applyForces(VehicleInstance vehicle) {

        resolveWind(vehicle, windScratch);

        VehicleHandle vehicleHandle = vehicle.getVehicleHandle();

        for (int sailIndex = 0; sailIndex < vehicleHandle.getSailCount(); sailIndex++)
            applySail(vehicle, vehicleHandle.getSail(sailIndex), vehicle.getSailHoist(sailIndex));

        if (isMotorRunning(vehicle))
            for (int motorIndex = 0; motorIndex < vehicleHandle.getMotorCount(); motorIndex++)
                applyMotor(vehicle, vehicleHandle.getMotor(motorIndex));

        if (vehicleHandle.hasEnvelope())
            applyEnvelope(vehicle, vehicleHandle.getEnvelope());

        if (vehicleHandle.hasRudder())
            applyRudder(vehicle, vehicleHandle.getRudder());
    }

    // Thrust along the length at the motor's pivot by the disc its blades sweep across their axle and the throttle,
    // swung with the rudder
    private void applyMotor(VehicleInstance vehicle, VehiclePartStruct motor) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float spanY = (motor.getMaxY() - motor.getMinY()) * scale;
        float spanZ = (motor.getMaxZ() - motor.getMinZ()) * scale;
        float disc = (float) Math.PI * 0.25f * spanY * spanZ;
        float thrust = disc * vehicle.getThrottle() * vehicle.getVehicleHandle().getHandling().getMotorForce();
        float rudder = vehicle.getRudderAngle();
        Vector3 pivot = motor.getPivot();

        VehicleSpaceUtility.modelToOffset(vehicle, pivot.x, pivot.y, pivot.z, pointScratch);
        VehicleSpaceUtility.toWorldDirection(vehicle, (float) Math.cos(rudder), 0f, (float) Math.sin(rudder),
                normalScratch);
        vehicle.applyForce(
                normalScratch.x * thrust, normalScratch.y * thrust, normalScratch.z * thrust,
                pointScratch.x, pointScratch.y, pointScratch.z);
    }

    // Lift straight up through the envelope's centre by the gas it holds and the air's thinning with height above
    // the sea, and the air's drag on it against its motion
    private void applyEnvelope(VehicleInstance vehicle, VehiclePartStruct envelope) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float sizeX = (envelope.getMaxX() - envelope.getMinX()) * scale;
        float sizeY = (envelope.getMaxY() - envelope.getMinY()) * scale;
        float sizeZ = (envelope.getMaxZ() - envelope.getMinZ()) * scale;
        float volume = (float) Math.PI / 6f * sizeX * sizeY * sizeZ;

        VehicleSpaceUtility.modelToOffset(
                vehicle,
                (envelope.getMinX() + envelope.getMaxX()) * 0.5f * scale,
                (envelope.getMinY() + envelope.getMaxY()) * 0.5f * scale,
                (envelope.getMinZ() + envelope.getMaxZ()) * 0.5f * scale,
                pointScratch);

        float height = vehicle.getWorldPositionStruct().getPosition().y + pointScratch.y
                - tideManager.getSurfaceHeightBlocks();
        float thinning = (float) Math.exp(-Math.max(0f, height) / EngineSetting.VEHICLE_AIR_SCALE_HEIGHT);
        float lift = volume * vehicle.getInflation() * thinning * PhysicsSetting.GRAVITY_FORCE
                * vehicle.getVehicleHandle().getHandling().getEnvelopeLift();
        Vector3 velocity = vehicle.getVelocity();
        float speed = velocity.length();
        float drag = 0.5f * EngineSetting.VEHICLE_AIR_DENSITY * speed * EngineSetting.VEHICLE_ENVELOPE_DRAG
                * (sizeY * sizeZ + sizeX * sizeY);

        vehicle.applyForce(
                -velocity.x * drag, lift - velocity.y * drag, -velocity.z * drag,
                pointScratch.x, pointScratch.y, pointScratch.z);
    }

    private void applySail(VehicleInstance vehicle, VehicleSailStruct sail, float hoist) {

        if (hoist <= 0f)
            return;

        Vector3 center = sail.getCenter();
        Vector3 velocity = vehicle.getVelocity();
        Vector3 spin = vehicle.getAngularVelocity();
        float brace = vehicle.getBraceAngle(sail.getMastIndex());

        VehicleSpaceUtility.modelToOffset(vehicle, center.x, center.y, center.z, pointScratch);
        VehicleSpaceUtility.toWorldDirection(vehicle, (float) Math.cos(brace), 0f, (float) -Math.sin(brace),
                normalScratch);

        float apparentX = windScratch.x - (velocity.x + spin.y * pointScratch.z - spin.z * pointScratch.y);
        float apparentY = windScratch.y - (velocity.y + spin.z * pointScratch.x - spin.x * pointScratch.z);
        float apparentZ = windScratch.z - (velocity.z + spin.x * pointScratch.y - spin.y * pointScratch.x);
        float across = apparentX * normalScratch.x + apparentY * normalScratch.y + apparentZ * normalScratch.z;
        float push = 0.5f * EngineSetting.VEHICLE_AIR_DENSITY * across * Math.abs(across) * sail.getArea() * hoist
                * vehicle.getVehicleHandle().getHandling().getSailForce();

        vehicle.applyForce(
                normalScratch.x * push, normalScratch.y * push, normalScratch.z * push,
                pointScratch.x, pointScratch.y, pointScratch.z);
    }

    // Lift across the blade from the water streaming past it, by the speed the hull makes along its length
    private void applyRudder(VehicleInstance vehicle, VehiclePartStruct rudder) {

        if (VehicleSpaceUtility.resolveUprightness(vehicle) <= 0f)
            return;

        Vector3 velocity = vehicle.getVelocity();
        Vector3 pivot = rudder.getPivot();
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float area = (rudder.getMaxX() - rudder.getMinX()) * (rudder.getMaxY() - rudder.getMinY()) * scale * scale;

        VehicleSpaceUtility.toModelDirection(vehicle, velocity.x, velocity.y, velocity.z, bodyScratch);

        float flow = bodyScratch.x;
        float lift = -0.5f * EngineSetting.VEHICLE_WATER_DENSITY * area * flow * Math.abs(flow)
                * (float) Math.sin(vehicle.getRudderAngle())
                * vehicle.getVehicleHandle().getHandling().getRudderForce();

        VehicleSpaceUtility.modelToOffset(vehicle, pivot.x, pivot.y, pivot.z, pointScratch);
        VehicleSpaceUtility.toWorldDirection(vehicle, 0f, 0f, lift, normalScratch);
        vehicle.applyForce(
                normalScratch.x, normalScratch.y, normalScratch.z,
                pointScratch.x, pointScratch.y, pointScratch.z);
    }

    // Wind \\

    // How fast the wind blows where the vehicle floats, in blocks a second
    float resolveWindSpeed(VehicleInstance vehicle) {
        return resolveWind(vehicle, windScratch).length();
    }

    // The wind the vehicle meets less its own way, in its model axes, blocks a second
    Vector3 resolveApparentWind(VehicleInstance vehicle, Vector3 out) {

        resolveWind(vehicle, out);

        Vector3 velocity = vehicle.getVelocity();

        return VehicleSpaceUtility.toModelDirection(
                vehicle, out.x - velocity.x, out.y - velocity.y, out.z - velocity.z, out);
    }

    // The wind over the grid streaming the vehicle, in blocks per second, or the prevailing wind where none does
    private Vector3 resolveWind(VehicleInstance vehicle, Vector3 out) {

        GridInstance grid = worldStreamManager.getGridForChunk(vehicle.getWorldPositionStruct().getChunkCoordinate());

        if (grid != null) {

            WindInstance wind = grid.getWindInstance();
            Vector3 direction = wind.getLocalWindDirection();

            return out.set(direction).multiply(wind.getLocalWindSpeed());
        }

        WindHandle wind = windManager.getWindHandle();

        return out.set(wind.getGlobalWindDirection()).multiply(wind.getGlobalWindSpeed());
    }

    // Utility \\

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
