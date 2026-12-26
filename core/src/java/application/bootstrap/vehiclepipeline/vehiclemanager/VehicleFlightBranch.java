package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.universe.StarSystemStruct;
import application.bootstrap.universepipeline.util.SpaceFrameUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VoyageStruct;
import application.bootstrap.weatherpipeline.climatemanager.ClimateManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class VehicleFlightBranch extends BranchPackage {

    /*
     * Flies every vehicle made to fly. One rests on the ground or the water until whoever is at the helm asks for
     * height; then it lifts off if its gas and its thrusters can carry it and its anchors are weighed, and from there
     * it hangs level and still wherever it is let be. Its gas bears it first, as much as the air it floats in will
     * carry and never more than it needs, and its thrusters bear the rest; what thrust is left drives it ahead along
     * its bow, and a vehicle without thrusters is driven by its fans instead. The wheel turns it and the lift input
     * raises or sinks it, faster the higher it flies. Sinking slows of itself as the ground comes up, and reaching the
     * ground or the water sets it down as soon as it has slowed enough, standing level on its landing gear or lying
     * however its hull comes to rest without any, and once it stands still on the ground it stays exactly where it is
     * until it is flown again or the ground under it goes. With its anchors down it only breaks its fall. A vehicle may
     * leave a planet's sky only with thrusters that carry its whole weight and with air that holds; any other is kept
     * under the top of the sky. Beyond it the vehicle goes on a voyage: it stays where it is on its grid, and its deck
     * moves among the planets instead, held in a SpaceFrameStruct. Its speed out there grows with how far the nearest
     * planet or star lies, so a crossing takes minutes and an arrival slows by itself. Halfway to another star, with
     * the player aboard, it is handed over to that star system, high over the first of its planets. Near a planet the
     * deck levels over its ground, turning with it, and the lift input raises and sinks it still; far out it pitches
     * the bow instead. A planet's map is read as the vehicle nears it, and when the vehicle sinks into its sky it comes
     * down on the very spot it stood over, turned the way it was heading, everyone aboard with it.
     */

    // Internal
    private SpaceManager spaceManager;
    private WorldManager worldManager;
    private ClimateManager climateManager;
    private VehicleGroundBranch vehicleGroundBranch;
    private VehicleMotionBranch vehicleMotionBranch;
    private VehicleRiderSystem vehicleRiderSystem;
    private VehicleAirBranch vehicleAirBranch;
    private VehicleNavigationBranch vehicleNavigationBranch;

    // Scratch
    private WorldPositionStruct landingWorldPositionStruct;
    private Matrix3Double basisScratch;
    private Vector3Double offsetScratch;
    private Vector3Double axisScratch;
    private Vector3Double aheadScratch;
    private Vector3 bowScratch;
    private Quaternion turnScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.landingWorldPositionStruct = new WorldPositionStruct();
        this.basisScratch = new Matrix3Double();
        this.offsetScratch = new Vector3Double();
        this.axisScratch = new Vector3Double();
        this.aheadScratch = new Vector3Double();
        this.bowScratch = new Vector3();
        this.turnScratch = new Quaternion();
    }

    @Override
    protected void get() {

        this.spaceManager = get(SpaceManager.class);
        this.worldManager = get(WorldManager.class);
        this.climateManager = get(ClimateManager.class);
        this.vehicleGroundBranch = get(VehicleGroundBranch.class);
        this.vehicleMotionBranch = get(VehicleMotionBranch.class);
        this.vehicleRiderSystem = get(VehicleRiderSystem.class);
        this.vehicleAirBranch = get(VehicleAirBranch.class);
        this.vehicleNavigationBranch = get(VehicleNavigationBranch.class);
    }

    // Status \\

    boolean isAirborne(VehicleInstance vehicleInstance) {
        return vehicleInstance.getVehicleHandle().isFlying() && !vehicleInstance.getFlight().isLanded();
    }

    private boolean isHeld(VehicleInstance vehicleInstance) {
        return vehicleInstance.isAnchored() && vehicleInstance.getVehicleHandle().getAnchorCount() > 0;
    }

    boolean isHovering(VehicleInstance vehicleInstance) {
        return isAirborne(vehicleInstance) && !isHeld(vehicleInstance);
    }

    boolean isHigh(VehicleInstance vehicleInstance) {
        return isAirborne(vehicleInstance)
                && vehicleInstance.getWorldPositionStruct().getPosition().y > EngineSetting.WORLD_HEIGHT_BLOCKS;
    }

    float resolveSpeedLimit(VehicleInstance vehicleInstance) {
        return isHovering(vehicleInstance) && vehicleInstance.getVehicleHandle().getFlight().getThrust() > 0f
                ? VehicleSetting.FLIGHT_HIGH_SPEED
                : VehicleSetting.VEHICLE_MAX_SPEED;
    }

    private float resolveAltitude(VehicleInstance vehicleInstance) {
        return vehicleInstance.getWorldPositionStruct().getPosition().y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;
    }

    // Lift \\

    private float resolveWeight(VehicleInstance vehicleInstance) {
        return vehicleInstance.getVehicleHandle().getHull().getMass() * PhysicsSetting.GRAVITY_FORCE
                * vehicleInstance.getWorldHandle().getGravityMultiplier();
    }

    private float resolveSoundness(VehicleInstance vehicleInstance) {
        return 1f - vehicleInstance.getFlight().getDamage() * VehicleSetting.FLIGHT_DAMAGE_SHARE;
    }

    private float resolveGasLift(VehicleInstance vehicleInstance) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        WorldHandle worldHandle = vehicleInstance.getWorldHandle();
        float thickness = worldHandle.getAtmosphere().resolvePressure(resolveAltitude(vehicleInstance))
                / UniverseSetting.REFERENCE_PRESSURE_PASCALS;

        return vehicleHandle.getFlight().getGasVolume() * vehicleHandle.getHandling().getEnvelopeLift() * thickness
                * PhysicsSetting.GRAVITY_FORCE * worldHandle.getGravityMultiplier()
                * resolveSoundness(vehicleInstance);
    }

    private float resolveThrust(VehicleInstance vehicleInstance) {
        return vehicleInstance.getVehicleHandle().getFlight().getThrust() * resolveSoundness(vehicleInstance);
    }

    private boolean canLift(VehicleInstance vehicleInstance) {
        return resolveGasLift(vehicleInstance) + resolveThrust(vehicleInstance)
                > resolveWeight(vehicleInstance) * VehicleSetting.FLIGHT_LEAST_LIFT;
    }

    // Settle \\

    void settle(VehicleInstance vehicleInstance, float timeStep) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        boolean raising = vehicleInstance.getLiftInput() > 0f;

        if (vehicleFlightInstance.isLanded() && raising)
            takeOff(vehicleInstance, vehicleFlightInstance);
        else if (vehicleFlightInstance.isLanded() && isFalling(vehicleInstance))
            vehicleFlightInstance.setLanded(false);
        else if (!vehicleFlightInstance.isLanded() && !raising
                && (vehicleInstance.getLiftInput() < 0f || isHeld(vehicleInstance))
                && (vehicleFlightInstance.isTouching() || isAfloat(vehicleInstance)))
            setDown(vehicleInstance, vehicleFlightInstance);

        if (vehicleInstance.getLiftInput() < 0f && isHovering(vehicleInstance))
            approach(vehicleInstance, vehicleFlightInstance);

        float effort = isHovering(vehicleInstance)
                ? VehicleSetting.FLIGHT_IDLE_EFFORT
                        + (1f - VehicleSetting.FLIGHT_IDLE_EFFORT) * Math.abs(vehicleInstance.getThrottle())
                : 0f;

        vehicleFlightInstance.setEffort(vehicleFlightInstance.getEffort()
                + (effort - vehicleFlightInstance.getEffort())
                        * Math.min(1f, timeStep * VehicleSetting.FLIGHT_EFFORT_EASE));
        inflate(vehicleInstance, timeStep);
    }

    private void takeOff(VehicleInstance vehicleInstance, VehicleFlightInstance vehicleFlightInstance) {

        if (isHeld(vehicleInstance)) {
            vehicleFlightInstance.tell(VehicleSetting.NOTICE_ANCHORED);
            return;
        }

        if (!canLift(vehicleInstance)) {
            vehicleFlightInstance.tell(VehicleSetting.NOTICE_TOO_HEAVY);
            return;
        }

        IntArrayList rampDoors = vehicleInstance.getVehicleHandle().getFlight().getRampDoors();

        for (int i = 0; i < rampDoors.size(); i++)
            vehicleInstance.setDoorOpen(rampDoors.getInt(i), false);

        vehicleFlightInstance.setAirStale(true);
        vehicleFlightInstance.setLanded(false);
        vehicleInstance.setThrottle(0f);
    }

    private void approach(VehicleInstance vehicleInstance, VehicleFlightInstance vehicleFlightInstance) {

        float clearance = isHigh(vehicleInstance)
                ? VehicleSetting.FLIGHT_APPROACH_REACH
                : vehicleGroundBranch.resolveClearance(vehicleInstance, VehicleSetting.FLIGHT_APPROACH_REACH);

        vehicleFlightInstance.setSinkSpeed(clearance < VehicleSetting.FLIGHT_APPROACH_REACH
                ? VehicleSetting.FLIGHT_SETTLE_SPEED + clearance * VehicleSetting.FLIGHT_APPROACH_RATE
                : VehicleSetting.FLIGHT_HIGH_CLIMB);
    }

    private boolean isFalling(VehicleInstance vehicleInstance) {
        return vehicleInstance.getLiftInput() < 0f && !vehicleInstance.getFlight().isTouching()
                && !isHeld(vehicleInstance) && !isAfloat(vehicleInstance) && canLift(vehicleInstance);
    }

    private void setDown(VehicleInstance vehicleInstance, VehicleFlightInstance vehicleFlightInstance) {

        vehicleInstance.setThrottle(0f);
        vehicleFlightInstance.setLanded(isHeld(vehicleInstance)
                || vehicleInstance.getVelocity().length() < VehicleSetting.FLIGHT_LANDING_SPEED);
    }

    private boolean isAfloat(VehicleInstance vehicleInstance) {

        float[] surfaces = vehicleInstance.getColumnSurfaces();
        float keel = vehicleInstance.getWorldPositionStruct().getPosition().y
                - vehicleInstance.getVehicleHandle().getHull().getCenterOfMass().y;

        for (int i = 0; i < surfaces.length; i++)
            if (surfaces[i] > keel)
                return true;

        return false;
    }

    private void inflate(VehicleInstance vehicleInstance, float timeStep) {

        if (vehicleInstance.getVehicleHandle().getFlight().getGasVolume() <= 0f)
            return;

        float target = isHovering(vehicleInstance)
                ? Math.clamp(resolveBearing(vehicleInstance, resolveFlight(vehicleInstance).y)
                        / Math.max(resolveGasLift(vehicleInstance), 1f), 0f, 1f)
                : 0f;
        float step = VehicleSetting.FLIGHT_INFLATION_RATE * timeStep;

        vehicleInstance.setInflation(vehicleInstance.getInflation()
                + Math.clamp(target - vehicleInstance.getInflation(), -step, step));
    }

    // Rest \\

    boolean isAtRest(VehicleInstance vehicleInstance) {
        return vehicleInstance.getFlight().getRestSeconds() >= VehicleSetting.FLIGHT_REST_SECONDS;
    }

    void rest(VehicleInstance vehicleInstance, float timeStep) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        boolean still = vehicleInstance.getVehicleHandle().isFlying()
                && vehicleFlightInstance.isLanded() && vehicleFlightInstance.isTouching()
                && vehicleInstance.getVelocity().length() < VehicleSetting.FLIGHT_REST_SPEED
                && vehicleInstance.getAngularVelocity().length() < VehicleSetting.FLIGHT_REST_SPIN;

        vehicleFlightInstance.setRestSeconds(still ? vehicleFlightInstance.getRestSeconds() + timeStep : 0f);

        if (!isAtRest(vehicleInstance))
            return;

        vehicleInstance.getVelocity().set(0f, 0f, 0f);
        vehicleInstance.getAngularVelocity().set(0f, 0f, 0f);
    }

    // Turn \\

    void turn(VehicleInstance vehicleInstance, float timeStep) {

        boolean standing = vehicleInstance.getFlight().isLanded()
                && vehicleInstance.getFlight().getGearOpening() >= 1f;

        if (!isHovering(vehicleInstance) && !standing)
            return;

        Matrix4 rotation = vehicleInstance.getRotation();
        Vector3 spin = vehicleInstance.getAngularVelocity();
        float share = Math.min(1f, timeStep * VehicleSetting.FLIGHT_TURN_EASE);
        float yaw = standing ? 0f : -resolveWheel(vehicleInstance)
                * (vehicleInstance.getVehicleHandle().getFlight().getThrust() > 0f
                        ? VehicleSetting.FLIGHT_TURN_RATE : VehicleSetting.FLIGHT_FAN_TURN_RATE);

        spin.add(
                (-rotation.getM21() * VehicleSetting.FLIGHT_LEVEL_RATE - spin.x) * share,
                (yaw - spin.y) * share,
                (rotation.getM01() * VehicleSetting.FLIGHT_LEVEL_RATE - spin.z) * share);
    }

    private float resolveWheel(VehicleInstance vehicleInstance) {
        return Math.clamp(vehicleInstance.getWheelInput() + vehicleInstance.getFlight().getGuideWheel(), -1f, 1f);
    }

    private float resolveLift(VehicleInstance vehicleInstance) {
        return Math.clamp(vehicleInstance.getLiftInput() + vehicleInstance.getFlight().getGuideLift(), -1f, 1f);
    }

    private Vector3 resolveBow(VehicleInstance vehicleInstance) {

        Matrix4 rotation = vehicleInstance.getRotation();

        return bowScratch.set(rotation.getM00(), 0f, rotation.getM20()).normalize();
    }

    // Fly \\

    void applyForces(VehicleInstance vehicleInstance) {

        float mass = vehicleInstance.getVehicleHandle().getHull().getMass();
        float weight = resolveWeight(vehicleInstance);
        float thrust = resolveThrust(vehicleInstance);
        float gas = vehicleInstance.getInflation() * resolveGasLift(vehicleInstance);
        Vector3 flight = resolveFlight(vehicleInstance);
        float raised = Math.clamp(resolveBearing(vehicleInstance, flight.y) - gas, -thrust, thrust);
        float spare = (float) Math.sqrt(thrust * thrust - raised * raised)
                + vehicleInstance.getVehicleHandle().getFlight().getFanThrust()
                + mass * VehicleSetting.FLIGHT_AIR_HOLD;
        Vector3 push = flight.set(flight.x, 0f, flight.z)
                .subtract(vehicleInstance.getVelocity().x, 0f, vehicleInstance.getVelocity().z)
                .multiply(VehicleSetting.FLIGHT_RESPONSE * mass);
        float strength = push.length();
        float limit = Math.min(spare, mass * VehicleSetting.FLIGHT_MAX_ACCELERATION);

        if (strength > limit)
            push.multiply(limit / strength);

        vehicleInstance.applyForce(push.x, raised + gas - weight, push.z, 0f, 0f, 0f);
    }

    private float resolveBearing(VehicleInstance vehicleInstance, float climb) {
        return resolveWeight(vehicleInstance) + vehicleInstance.getVehicleHandle().getHull().getMass()
                * Math.clamp((climb - vehicleInstance.getVelocity().y) * VehicleSetting.FLIGHT_RESPONSE,
                        -VehicleSetting.FLIGHT_MAX_ACCELERATION, VehicleSetting.FLIGHT_MAX_ACCELERATION);
    }

    void burn(VehicleInstance vehicleInstance) {

        float effort = vehicleInstance.getFlight().getEffort();

        if (effort <= VehicleSetting.FLIGHT_LEAST_FLAME)
            return;

        ObjectArrayList<Vector3> thrusters = vehicleInstance.getVehicleHandle().getFlight().getThrusters();
        float length = effort * VehicleSetting.FLIGHT_FLAME_LENGTH;

        for (int i = 0; i < thrusters.size(); i++) {

            Vector3 thruster = thrusters.get(i);

            for (int core = 0; core < VehicleSetting.FLIGHT_FLAME_CORES; core++)
                vehicleInstance.getFlight().addGlow(
                        thruster.x, thruster.y, thruster.z,
                        thruster.x - length / (core + 1), thruster.y, thruster.z,
                        VehicleSetting.FLIGHT_FLAME_HALF_WIDTH * (core + 1) / VehicleSetting.FLIGHT_FLAME_CORES,
                        VehicleSetting.GLOW_WARM);
        }
    }

    void breakFall(VehicleInstance vehicleInstance) {

        float excess = -VehicleSetting.FLIGHT_SETTLE_SPEED - vehicleInstance.getVelocity().y;

        if (excess <= 0f || !vehicleInstance.getVehicleHandle().isFlying())
            return;

        vehicleInstance.applyForce(
                0f,
                excess * VehicleSetting.FLIGHT_SETTLE_RESPONSE
                * vehicleInstance.getVehicleHandle().getHull().getMass(),
                0f, 0f, 0f, 0f);
    }

    private Vector3 resolveFlight(VehicleInstance vehicleInstance) {

        Vector3 bow = resolveBow(vehicleInstance);
        VehicleFlightStruct vehicleFlightStruct = vehicleInstance.getVehicleHandle().getFlight();
        boolean thrusting = vehicleFlightStruct.getThrust() > 0f;
        float ahead = vehicleInstance.getThrottle() * (thrusting
                ? resolveSpeed(vehicleInstance, VehicleSetting.FLIGHT_LOW_SPEED, VehicleSetting.FLIGHT_HIGH_SPEED)
                : vehicleFlightStruct.getFanThrust() > 0f ? VehicleSetting.FLIGHT_FAN_SPEED : 0f);
        float climb = vehicleInstance.getLiftInput() * (thrusting
                ? resolveSpeed(vehicleInstance, VehicleSetting.FLIGHT_LOW_CLIMB, VehicleSetting.FLIGHT_HIGH_CLIMB)
                : VehicleSetting.FLIGHT_GAS_CLIMB);

        if (climb > 0f && !mayClimb(vehicleInstance))
            climb = 0f;

        if (climb < 0f)
            climb = Math.max(climb, -vehicleInstance.getFlight().getSinkSpeed());

        return bow.set(bow.x * ahead, climb, bow.z * ahead);
    }

    private boolean mayClimb(VehicleInstance vehicleInstance) {

        SpaceBodyStruct spaceBodyStruct = spaceManager.getBody(vehicleInstance.getWorldHandle());

        if (!canLift(vehicleInstance)) {
            vehicleInstance.getFlight().tell(VehicleSetting.NOTICE_THIN_AIR);
            return false;
        }

        if (spaceBodyStruct == null || resolveAltitude(vehicleInstance)
                < spaceBodyStruct.getCeiling() * VehicleSetting.FLIGHT_CEILING_SHARE)
            return true;

        return mayLeaveSky(vehicleInstance);
    }

    private boolean mayLeaveSky(VehicleInstance vehicleInstance) {

        if (resolveThrust(vehicleInstance) <= resolveWeight(vehicleInstance)) {
            vehicleInstance.getFlight().tell(VehicleSetting.NOTICE_NEEDS_THRUST);
            return false;
        }

        if (!vehicleAirBranch.holdsAir(vehicleInstance)) {
            vehicleInstance.getFlight().tell(VehicleSetting.NOTICE_NEEDS_AIR);
            return false;
        }

        return true;
    }

    private float resolveSpeed(VehicleInstance vehicleInstance, float lowSpeed, float highSpeed) {

        SpaceBodyStruct spaceBodyStruct = spaceManager.getBody(vehicleInstance.getWorldHandle());

        if (spaceBodyStruct == null)
            return lowSpeed;

        return lowSpeed + (highSpeed - lowSpeed)
                * (float) Math.clamp(resolveAltitude(vehicleInstance) / spaceBodyStruct.getCeiling(), 0.0, 1.0);
    }

    void leaveSky(VehicleInstance vehicleInstance) {

        WorldHandle worldHandle = vehicleInstance.getWorldHandle();
        SpaceBodyStruct spaceBodyStruct = spaceManager.getBody(worldHandle);

        if (!isHovering(vehicleInstance) || spaceBodyStruct == null
                || resolveAltitude(vehicleInstance) < spaceBodyStruct.getCeiling() || !mayLeaveSky(vehicleInstance))
            return;

        VoyageStruct voyageStruct = vehicleInstance.getVoyage();
        WorldPositionStruct worldPositionStruct = vehicleInstance.getWorldPositionStruct();

        spaceManager.resolveFrame(
                worldHandle, worldPositionStruct.getChunkCoordinate(), worldPositionStruct.getPosition(),
                voyageStruct.getSpaceFrame());
        voyageStruct.follow(spaceBodyStruct);
        voyageStruct.begin();
    }

    // Voyage \\

    void voyage(VehicleInstance vehicleInstance, float timeStep) {

        VoyageStruct voyageStruct = vehicleInstance.getVoyage();
        SpaceFrameStruct spaceFrameStruct = voyageStruct.getSpaceFrame();
        SpaceBodyStruct spaceBodyStruct = spaceManager.findNearest(spaceFrameStruct);
        double height = spaceManager.resolveHeight(spaceBodyStruct, spaceFrameStruct);
        double nearness = resolveNearness(spaceBodyStruct, height);

        voyageStruct.follow(spaceBodyStruct);
        vehicleNavigationBranch.guide(vehicleInstance, spaceBodyStruct, height, nearness);
        steer(vehicleInstance, spaceFrameStruct, spaceBodyStruct, height, nearness, timeStep);
        level(spaceFrameStruct, spaceBodyStruct, nearness, timeStep);
        vehicleInstance.clearForces();
        vehicleInstance.getVelocity().set(0f, 0f, 0f);
        vehicleMotionBranch.integrate(vehicleInstance, timeStep);

        if (spaceManager.resolveHeight(spaceBodyStruct, spaceFrameStruct) < spaceBodyStruct.getCeiling())
            enterSky(vehicleInstance, spaceBodyStruct);

        StarSystemStruct starSystemStruct = spaceManager.findNearestSystem(spaceFrameStruct);

        if (starSystemStruct != spaceManager.getStarSystem()
                && vehicleInstance.getWorldHandle() == worldManager.getActiveWorld())
            enterSystem(vehicleInstance, starSystemStruct);
    }

    private double resolveNearness(SpaceBodyStruct spaceBodyStruct, double height) {
        return 1.0 - CurveUtility.smoothstep(
                VehicleSetting.FLIGHT_NEAR_RADII, VehicleSetting.FLIGHT_FAR_RADII,
                (float) Math.min(VehicleSetting.FLIGHT_FAR_RADII, height / spaceBodyStruct.getRadius()));
    }

    private void steer(
            VehicleInstance vehicleInstance,
            SpaceFrameStruct spaceFrameStruct,
            SpaceBodyStruct spaceBodyStruct,
            double height,
            double nearness,
            float timeStep) {

        Vector3 bow = resolveBow(vehicleInstance);
        Vector3Double place = spaceFrameStruct.getPlace();
        double nearestHeight = Math.min(height, spaceManager.resolveStarHeight(spaceFrameStruct));
        double pace = Math.max(0.0, nearestHeight) / VehicleSetting.FLIGHT_CLOSING_SECONDS;
        double ahead = vehicleInstance.getThrottle() * Math.max(VehicleSetting.FLIGHT_HIGH_SPEED, pace);
        double climb = resolveLift(vehicleInstance) * nearness * Math.max(VehicleSetting.FLIGHT_HIGH_CLIMB, pace);
        double pitch = resolveLift(vehicleInstance) * (1.0 - nearness) * VehicleSetting.FLIGHT_PITCH_RATE
                * timeStep;

        SpaceFrameUtility.turnOut(spaceFrameStruct.getBasis(), -bow.z, 0.0, bow.x, axisScratch);
        SpaceFrameUtility.rotate(spaceFrameStruct.getBasis(), axisScratch, pitch);
        SpaceFrameUtility.turnOut(
                spaceFrameStruct.getBasis(), bow.x * ahead, climb, bow.z * ahead, aheadScratch);
        place.add(aheadScratch.multiply(timeStep));

        double starReach = place.length();
        double starLimit = spaceManager.getStarRadius() * VehicleSetting.FLIGHT_STAR_CLEARANCE;

        if (starReach < starLimit)
            place.multiply(starLimit / starReach);

        double floor = spaceBodyStruct.getCeiling() * VehicleSetting.FLIGHT_SKY_FLOOR_SHARE;

        if (spaceManager.resolveHeight(spaceBodyStruct, spaceFrameStruct) < floor)
            holdAbove(spaceFrameStruct, spaceBodyStruct, floor);
    }

    private void holdAbove(SpaceFrameStruct spaceFrameStruct, SpaceBodyStruct spaceBodyStruct, double height) {

        offsetScratch.set(spaceFrameStruct.getPlace()).subtract(spaceBodyStruct.getPlace()).normalize()
                .multiply(spaceBodyStruct.getRadius() + height);
        spaceFrameStruct.getPlace().set(offsetScratch).add(spaceBodyStruct.getPlace());
    }

    private void level(
            SpaceFrameStruct spaceFrameStruct,
            SpaceBodyStruct spaceBodyStruct,
            double nearness,
            float timeStep) {

        Matrix3Double basis = spaceFrameStruct.getBasis();

        offsetScratch.set(spaceFrameStruct.getPlace()).subtract(spaceBodyStruct.getPlace()).normalize();
        axisScratch.set(
                basis.getM11() * offsetScratch.z - basis.getM21() * offsetScratch.y,
                basis.getM21() * offsetScratch.x - basis.getM01() * offsetScratch.z,
                basis.getM01() * offsetScratch.y - basis.getM11() * offsetScratch.x);

        double sine = axisScratch.length();
        double cosine = basis.getM01() * offsetScratch.x + basis.getM11() * offsetScratch.y
                + basis.getM21() * offsetScratch.z;

        if (sine > VehicleSetting.FLIGHT_LEVEL_LEAST_SINE)
            axisScratch.multiply(1.0 / sine);
        else
            axisScratch.set(basis.getM00(), basis.getM10(), basis.getM20());

        SpaceFrameUtility.rotate(
                basis, axisScratch,
                Math.atan2(sine, cosine) * Math.min(1.0, timeStep * nearness * VehicleSetting.FLIGHT_SPACE_LEVEL));
        SpaceFrameUtility.square(basis, axisScratch, aheadScratch);
    }

    void rideAlong(VehicleInstance vehicleInstance) {

        VoyageStruct voyageStruct = vehicleInstance.getVoyage();

        if (!voyageStruct.isUnderway())
            return;

        SpaceBodyStruct spaceBodyStruct = voyageStruct.getNearBody();
        SpaceFrameStruct spaceFrameStruct = voyageStruct.getSpaceFrame();
        Matrix3Double equator = spaceBodyStruct.getEquator();

        offsetScratch.set(spaceFrameStruct.getPlace()).subtract(voyageStruct.getNearPlace());

        double turned = Math.IEEEremainder(
                spaceBodyStruct.getSpin() - voyageStruct.getNearSpin(), EngineSetting.FULL_TURN_RADIANS_DOUBLE)
                * resolveNearness(spaceBodyStruct, offsetScratch.length() - spaceBodyStruct.getRadius());

        axisScratch.set(equator.getM02(), equator.getM12(), equator.getM22());
        SpaceFrameUtility.rotate(offsetScratch, axisScratch, turned);
        SpaceFrameUtility.rotate(spaceFrameStruct.getBasis(), axisScratch, turned);
        spaceFrameStruct.getPlace().set(offsetScratch).add(spaceBodyStruct.getPlace());
        voyageStruct.follow(spaceBodyStruct);
    }

    // Arrival \\

    private void enterSky(VehicleInstance vehicleInstance, SpaceBodyStruct spaceBodyStruct) {

        WorldHandle worldHandle = spaceBodyStruct.getWorldHandle();

        if (!worldManager.requestMap(worldHandle) || !climateManager.hasClimate(worldHandle))
            return;

        VoyageStruct voyageStruct = vehicleInstance.getVoyage();
        WorldPositionStruct worldPositionStruct = vehicleInstance.getWorldPositionStruct();
        float turn = spaceManager.resolveGroundPlace(
                spaceBodyStruct, voyageStruct.getSpaceFrame(), landingWorldPositionStruct, basisScratch);

        worldPositionStruct.setChunkCoordinate(landingWorldPositionStruct.getChunkCoordinate());
        worldPositionStruct.getPosition().set(landingWorldPositionStruct.getPosition());
        turnScratch.set(
                (float) Math.cos(turn * EngineSetting.HALF), 0f, (float) Math.sin(turn * EngineSetting.HALF), 0f)
                .multiply(vehicleInstance.getOrientation());
        vehicleInstance.getOrientation().set(turnScratch).normalize();
        vehicleInstance.refreshRotation();
        vehicleInstance.setWorldHandle(worldHandle);
        voyageStruct.end();
        vehicleInstance.getVelocity().set(resolveFlight(vehicleInstance));
        vehicleRiderSystem.crossTo(vehicleInstance, worldHandle);
    }

    private void enterSystem(VehicleInstance vehicleInstance, StarSystemStruct starSystemStruct) {

        WorldHandle worldHandle = worldManager.getWorldHandleFromWorldName(starSystemStruct.getFirstPlanetName());

        if (!worldManager.requestMap(worldHandle) || !climateManager.hasClimate(worldHandle))
            return;

        VoyageStruct voyageStruct = vehicleInstance.getVoyage();
        SpaceFrameStruct spaceFrameStruct = voyageStruct.getSpaceFrame();
        WorldPositionStruct worldPositionStruct = vehicleInstance.getWorldPositionStruct();

        spaceManager.enterSystem(starSystemStruct, spaceFrameStruct);
        spaceManager.resolveGroundPlace(
                spaceManager.getBody(worldHandle), spaceFrameStruct, landingWorldPositionStruct, basisScratch);
        voyageStruct.follow(spaceManager.findNearest(spaceFrameStruct));
        vehicleInstance.getFlight().setCourse(null);
        vehicleInstance.getFlight().setSightedBody(null);
        worldPositionStruct.setChunkCoordinate(landingWorldPositionStruct.getChunkCoordinate());
        worldPositionStruct.getPosition().x = landingWorldPositionStruct.getPosition().x;
        worldPositionStruct.getPosition().z = landingWorldPositionStruct.getPosition().z;
        vehicleInstance.setWorldHandle(worldHandle);
        vehicleRiderSystem.crossTo(vehicleInstance, worldHandle);
    }
}
