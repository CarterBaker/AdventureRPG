package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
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
     * propulsion: sails set and drawing, motors running, an envelope holding
     * gas and a star drive. Once a step the wheel or the console swings the
     * rudder while the helm is held over, but only while someone stands at the
     * helm, every anchor is aboard and something drives the vehicle; otherwise
     * the rudder swings free with the sea running across the hull, so a
     * vehicle under way with no hand at the helm wanders where the wind and
     * waves turn it. The motors run only while a hand stands at the helm with
     * the anchors aboard, starting at full ahead as the helm is taken, the
     * throttle opened ahead or closed astern by the helmsman's input, and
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
     * holds, less as the air thins with height, and drags through the air; and
     * the rudder under the stern pushes across the hull by the water streaming
     * past it, which only bites while the hull makes way.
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

    // Internal \\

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

    void trim(VehicleInstance vehicleInstance, float timeStep) {

        VehicleHandlingStruct vehicleHandlingStruct = vehicleInstance.getVehicleHandle().getHandling();
        float rudderStep = vehicleHandlingStruct.getRudderRate() * timeStep;
        float rudder = vehicleInstance.getRudderAngle();

        if (isSteered(vehicleInstance))
            rudder += vehicleInstance.getWheelInput() * rudderStep;
        else
            rudder += Math.clamp(resolveFreeRudder(vehicleInstance, vehicleHandlingStruct) - rudder, -rudderStep,
                    rudderStep);

        vehicleInstance.setRudderAngle(Math.clamp(rudder, -vehicleHandlingStruct.getRudderLimit(),
                vehicleHandlingStruct.getRudderLimit()));

        hoistSails(vehicleInstance, vehicleHandlingStruct.getHoistRate() * timeStep);
        braceYards(vehicleInstance, vehicleHandlingStruct, timeStep);
        runMotors(vehicleInstance, timeStep);
        inflateEnvelope(vehicleInstance, timeStep);
    }

    // Steering \\

    private boolean isSteered(VehicleInstance vehicleInstance) {
        return vehicleInstance.getHelmsman() != null && !vehicleInstance.isMoored() && isPropelled(vehicleInstance);
    }

    boolean isPropelled(VehicleInstance vehicleInstance) {

        for (int sailIndex = 0; sailIndex < vehicleInstance.getVehicleHandle().getSailCount(); sailIndex++)
            if (vehicleInstance.getSailHoist(sailIndex) > VehicleSetting.VEHICLE_PROPELLED_HOIST)
                return true;

        return isMotorRunning(vehicleInstance)
                || vehicleInstance.getInflation() > VehicleSetting.VEHICLE_PROPELLED_INFLATION;
    }

    private boolean isMotorRunning(VehicleInstance vehicleInstance) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

        return (vehicleHandle.getMotorCount() > 0 || vehicleHandle.hasStarDrive())
                && vehicleInstance.getHelmsman() != null
                && !vehicleInstance.isMoored();
    }

    private float resolveFreeRudder(VehicleInstance vehicleInstance, VehicleHandlingStruct vehicleHandlingStruct) {

        float[] motion = vehicleInstance.getColumnMotion();
        int columns = motion.length / EngineSetting.AXIS_COUNT;

        if (columns == 0)
            return 0f;

        float seaX = 0f;
        float seaY = 0f;
        float seaZ = 0f;

        for (int i = 0; i < columns; i++) {
            seaX += motion[i * EngineSetting.AXIS_COUNT];
            seaY += motion[i * EngineSetting.AXIS_COUNT + 1];
            seaZ += motion[i * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z];
        }

        VehicleSpaceUtility.toModelDirection(vehicleInstance, seaX / columns, seaY / columns, seaZ / columns,
                bodyScratch);

        return Math.clamp(bodyScratch.z * VehicleSetting.VEHICLE_FREE_RUDDER_GAIN,
                -vehicleHandlingStruct.getRudderLimit(), vehicleHandlingStruct.getRudderLimit());
    }

    private void hoistSails(VehicleInstance vehicleInstance, float hoistStep) {
        for (int sailIndex = 0; sailIndex < vehicleInstance.getVehicleHandle().getSailCount(); sailIndex++) {

            float target = vehicleInstance.isSailSet(sailIndex) ? 1f : 0f;
            float hoist = vehicleInstance.getSailHoist(sailIndex);

            vehicleInstance.setSailHoist(sailIndex, hoist + Math.clamp(target - hoist, -hoistStep, hoistStep));
        }
    }

    // Drive \\

    private void runMotors(VehicleInstance vehicleInstance, float timeStep) {

        if (!isMotorRunning(vehicleInstance)) {
            vehicleInstance.setThrottle(0f);
            return;
        }

        float throttle = vehicleInstance.getThrottle()
                + vehicleInstance.getThrottleInput() * VehicleSetting.VEHICLE_THROTTLE_RATE
                * timeStep;

        vehicleInstance.setThrottle(Math.clamp(throttle, -VehicleSetting.VEHICLE_MOTOR_ASTERN_SHARE, 1f));
        vehicleInstance.setMotorTurn((vehicleInstance.getMotorTurn() + vehicleInstance.getThrottle()
                * VehicleSetting.VEHICLE_MOTOR_SPIN_RATE * timeStep) % VehicleSetting.VEHICLE_FULL_TURN);
    }

    private void inflateEnvelope(VehicleInstance vehicleInstance, float timeStep) {

        if (!vehicleInstance.getVehicleHandle().hasEnvelope())
            return;

        float target = Math.clamp(vehicleInstance.getInflationTarget()
                + vehicleInstance.getLiftInput() * VehicleSetting.VEHICLE_INFLATION_RATE * timeStep, 0f, 1f);
        float step = VehicleSetting.VEHICLE_INFLATION_RATE * timeStep;

        vehicleInstance.setInflationTarget(target);
        vehicleInstance.setInflation(vehicleInstance.getInflation()
                + Math.clamp(target - vehicleInstance.getInflation(), -step, step));
    }

    // Sails \\

    private void braceYards(
            VehicleInstance vehicleInstance,
            VehicleHandlingStruct vehicleHandlingStruct,
            float timeStep) {

        resolveWind(vehicleInstance, windScratch);

        Vector3 velocity = vehicleInstance.getVelocity();

        VehicleSpaceUtility.toModelDirection(
                vehicleInstance,
                windScratch.x - velocity.x,
                0f,
                windScratch.z - velocity.z,
                bodyScratch);

        float target = resolveBestBrace(bodyScratch.x, bodyScratch.z, vehicleHandlingStruct.getBraceLimit());
        float braceStep = vehicleHandlingStruct.getBraceRate() * timeStep;

        for (int mastIndex = 0; mastIndex < vehicleInstance.getVehicleHandle().getMastCount(); mastIndex++) {

            float brace = vehicleInstance.getBraceAngle(mastIndex);

            vehicleInstance.setBraceAngle(mastIndex, brace + Math.clamp(target - brace, -braceStep, braceStep));
        }
    }

    private float resolveBestBrace(float windX, float windZ, float braceLimit) {

        int samples = VehicleSetting.VEHICLE_BRACE_SAMPLES;
        float best = 0f;
        float bestDrive = -Float.MAX_VALUE;

        for (int sample = 0; sample < samples; sample++) {

            float brace = -braceLimit + EngineSetting.SIGNED_UNIT_SPAN * braceLimit * sample / (samples - 1);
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

    void applyForces(VehicleInstance vehicleInstance) {

        resolveWind(vehicleInstance, windScratch);

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

        for (int sailIndex = 0; sailIndex < vehicleHandle.getSailCount(); sailIndex++)
            applySail(vehicleInstance, vehicleHandle.getSail(sailIndex), vehicleInstance.getSailHoist(sailIndex));

        if (isMotorRunning(vehicleInstance))
            for (int motorIndex = 0; motorIndex < vehicleHandle.getMotorCount(); motorIndex++)
                applyMotor(vehicleInstance, vehicleHandle.getMotor(motorIndex));

        if (vehicleHandle.hasEnvelope())
            applyEnvelope(vehicleInstance, vehicleHandle.getEnvelope());

        if (vehicleHandle.hasRudder())
            applyRudder(vehicleInstance, vehicleHandle.getRudder());
    }

    private void applyMotor(VehicleInstance vehicleInstance, VehiclePartStruct motorVehiclePartStruct) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float spanY = (motorVehiclePartStruct.getMaxY() - motorVehiclePartStruct.getMinY()) * scale;
        float spanZ = (motorVehiclePartStruct.getMaxZ() - motorVehiclePartStruct.getMinZ()) * scale;
        float disc = EngineSetting.ELLIPSE_AREA_PER_DIAMETERS * spanY * spanZ;
        float thrust = disc * vehicleInstance.getThrottle()
                * vehicleInstance.getVehicleHandle().getHandling().getMotorForce();
        float rudder = vehicleInstance.getRudderAngle();
        Vector3 pivot = motorVehiclePartStruct.getPivot();

        VehicleSpaceUtility.modelToOffset(vehicleInstance, pivot.x, pivot.y, pivot.z, pointScratch);
        VehicleSpaceUtility.toWorldDirection(vehicleInstance, (float) Math.cos(rudder), 0f, (float) Math.sin(rudder),
                normalScratch);
        vehicleInstance.applyForce(
                normalScratch.x * thrust, normalScratch.y * thrust, normalScratch.z * thrust,
                pointScratch.x, pointScratch.y, pointScratch.z);
    }

    private void applyEnvelope(VehicleInstance vehicleInstance, VehiclePartStruct envelopeVehiclePartStruct) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float sizeX = (envelopeVehiclePartStruct.getMaxX() - envelopeVehiclePartStruct.getMinX()) * scale;
        float sizeY = (envelopeVehiclePartStruct.getMaxY() - envelopeVehiclePartStruct.getMinY()) * scale;
        float sizeZ = (envelopeVehiclePartStruct.getMaxZ() - envelopeVehiclePartStruct.getMinZ()) * scale;
        float volume = EngineSetting.ELLIPSOID_VOLUME_PER_DIAMETERS * sizeX * sizeY * sizeZ;

        VehicleSpaceUtility.modelToOffset(
                vehicleInstance,
                (envelopeVehiclePartStruct.getMinX() + envelopeVehiclePartStruct.getMaxX()) * EngineSetting.HALF
                * scale,
                (envelopeVehiclePartStruct.getMinY() + envelopeVehiclePartStruct.getMaxY()) * EngineSetting.HALF
                * scale,
                (envelopeVehiclePartStruct.getMinZ() + envelopeVehiclePartStruct.getMaxZ()) * EngineSetting.HALF
                * scale,
                pointScratch);

        float height = vehicleInstance.getWorldPositionStruct().getPosition().y + pointScratch.y
                - tideManager.getSurfaceHeightBlocks();
        float thinning = (float) Math.exp(-Math.max(0f, height) / VehicleSetting.VEHICLE_AIR_SCALE_HEIGHT);
        float lift = volume * vehicleInstance.getInflation() * thinning * PhysicsSetting.GRAVITY_FORCE
                * vehicleInstance.getVehicleHandle().getHandling().getEnvelopeLift();
        Vector3 velocity = vehicleInstance.getVelocity();
        float speed = velocity.length();
        float drag = EngineSetting.HALF * VehicleSetting.VEHICLE_AIR_DENSITY * speed
                * VehicleSetting.VEHICLE_ENVELOPE_DRAG
                * (sizeY * sizeZ + sizeX * sizeY);

        vehicleInstance.applyForce(
                -velocity.x * drag, lift - velocity.y * drag, -velocity.z * drag,
                pointScratch.x, pointScratch.y, pointScratch.z);
    }

    private void applySail(VehicleInstance vehicleInstance, VehicleSailStruct vehicleSailStruct, float hoist) {

        if (hoist <= 0f)
            return;

        Vector3 center = vehicleSailStruct.getCenter();
        Vector3 velocity = vehicleInstance.getVelocity();
        Vector3 spin = vehicleInstance.getAngularVelocity();
        float brace = vehicleInstance.getBraceAngle(vehicleSailStruct.getMastIndex());

        VehicleSpaceUtility.modelToOffset(vehicleInstance, center.x, center.y, center.z, pointScratch);
        VehicleSpaceUtility.toWorldDirection(vehicleInstance, (float) Math.cos(brace), 0f, (float) -Math.sin(brace),
                normalScratch);

        float apparentX = windScratch.x - (velocity.x + spin.y * pointScratch.z - spin.z * pointScratch.y);
        float apparentY = windScratch.y - (velocity.y + spin.z * pointScratch.x - spin.x * pointScratch.z);
        float apparentZ = windScratch.z - (velocity.z + spin.x * pointScratch.y - spin.y * pointScratch.x);
        float across = apparentX * normalScratch.x + apparentY * normalScratch.y + apparentZ * normalScratch.z;
        float push = EngineSetting.HALF * VehicleSetting.VEHICLE_AIR_DENSITY * across * Math.abs(across)
                * vehicleSailStruct.getArea() * hoist
                * vehicleInstance.getVehicleHandle().getHandling().getSailForce();

        vehicleInstance.applyForce(
                normalScratch.x * push, normalScratch.y * push, normalScratch.z * push,
                pointScratch.x, pointScratch.y, pointScratch.z);
    }

    private void applyRudder(VehicleInstance vehicleInstance, VehiclePartStruct rudderVehiclePartStruct) {

        if (VehicleSpaceUtility.resolveUprightness(vehicleInstance) <= 0f)
            return;

        Vector3 velocity = vehicleInstance.getVelocity();
        Vector3 pivot = rudderVehiclePartStruct.getPivot();
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float area = (rudderVehiclePartStruct.getMaxX() - rudderVehiclePartStruct.getMinX())
                * (rudderVehiclePartStruct.getMaxY() - rudderVehiclePartStruct.getMinY()) * scale * scale;

        VehicleSpaceUtility.toModelDirection(vehicleInstance, velocity.x, velocity.y, velocity.z, bodyScratch);

        float flow = bodyScratch.x;
        float lift = -EngineSetting.HALF * VehicleSetting.VEHICLE_WATER_DENSITY * area * flow * Math.abs(flow)
                * (float) Math.sin(vehicleInstance.getRudderAngle())
                * vehicleInstance.getVehicleHandle().getHandling().getRudderForce();

        VehicleSpaceUtility.modelToOffset(vehicleInstance, pivot.x, pivot.y, pivot.z, pointScratch);
        VehicleSpaceUtility.toWorldDirection(vehicleInstance, 0f, 0f, lift, normalScratch);
        vehicleInstance.applyForce(
                normalScratch.x, normalScratch.y, normalScratch.z,
                pointScratch.x, pointScratch.y, pointScratch.z);
    }

    // Wind \\

    float resolveWindSpeed(VehicleInstance vehicleInstance) {
        return resolveWind(vehicleInstance, windScratch).length();
    }

    Vector3 resolveApparentWind(VehicleInstance vehicleInstance, Vector3 out) {

        resolveWind(vehicleInstance, out);

        Vector3 velocity = vehicleInstance.getVelocity();

        return VehicleSpaceUtility.toModelDirection(
                vehicleInstance, out.x - velocity.x, out.y - velocity.y, out.z - velocity.z, out);
    }

    private Vector3 resolveWind(VehicleInstance vehicleInstance, Vector3 out) {

        GridInstance gridInstance =
                worldStreamManager.getGridForChunk(vehicleInstance.getWorldPositionStruct().getChunkCoordinate());

        if (gridInstance != null) {

            WindInstance windInstance = gridInstance.getWindInstance();
            Vector3 direction = windInstance.getLocalWindDirection();

            return out.set(direction).multiply(windInstance.getLocalWindSpeed());
        }

        WindHandle windHandle = windManager.getWindHandle();

        return out.set(windHandle.getGlobalWindDirection()).multiply(windHandle.getGlobalWindSpeed());
    }
}
