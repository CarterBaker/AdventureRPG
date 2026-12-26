package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.util.SpaceFrameUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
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

class VehicleStarDriveBranch extends BranchPackage {

    /*
     * Flies a vehicle that carries a star drive. While its anchors are up the
     * drive bears the vehicle's whole weight and holds it level and still; at
     * the helm the wheel turns it, the throttle drives it ahead along its bow
     * and the lift input raises or sinks it, faster the higher it flies. With
     * its anchors down it only breaks the vehicle's fall. Once it has climbed
     * out of a planet's sky it goes on a voyage: the vehicle stays where it is
     * on its grid, and its deck moves among the planets instead, held in a
     * SpaceFrameStruct. Its speed out there grows with how far the nearest
     * planet or the star lies, so a crossing takes minutes and an arrival
     * slows by itself. Near a planet the deck levels over its ground, turning
     * with it, and the lift input raises and sinks it still; far out it
     * pitches the bow instead. A planet's map is read as the vehicle nears it,
     * and when the vehicle sinks into its sky it comes down on the very spot
     * it stood over, turned the way it was heading, everyone aboard with it.
     */

    // Internal
    private SpaceManager spaceManager;
    private WorldManager worldManager;
    private ClimateManager climateManager;
    private VehicleMotionBranch vehicleMotionBranch;
    private VehicleRiderSystem vehicleRiderSystem;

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
        this.vehicleMotionBranch = get(VehicleMotionBranch.class);
        this.vehicleRiderSystem = get(VehicleRiderSystem.class);
    }

    // Status \\

    boolean isRunning(VehicleInstance vehicleInstance) {
        return vehicleInstance.getVehicleHandle().hasStarDrive() && !vehicleInstance.isMoored();
    }

    boolean isFlying(VehicleInstance vehicleInstance) {
        return vehicleInstance.getVehicleHandle().hasStarDrive()
                && vehicleInstance.getWorldPositionStruct().getPosition().y > EngineSetting.WORLD_HEIGHT_BLOCKS;
    }

    float resolveSpeedLimit(VehicleInstance vehicleInstance) {
        return isRunning(vehicleInstance) ? VehicleSetting.STAR_DRIVE_HIGH_SPEED : VehicleSetting.VEHICLE_MAX_SPEED;
    }

    private float resolveAltitude(VehicleInstance vehicleInstance) {
        return vehicleInstance.getWorldPositionStruct().getPosition().y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;
    }

    // Turn \\

    void turn(VehicleInstance vehicleInstance, float timeStep) {

        if (!isRunning(vehicleInstance) && !vehicleInstance.getVoyage().isUnderway())
            return;

        Matrix4 rotation = vehicleInstance.getRotation();
        Vector3 spin = vehicleInstance.getAngularVelocity();
        float share = Math.min(1f, timeStep * VehicleSetting.STAR_DRIVE_TURN_EASE);
        float yaw = -vehicleInstance.getWheelInput() * VehicleSetting.STAR_DRIVE_TURN_RATE;

        spin.add(
                (-rotation.getM21() * VehicleSetting.STAR_DRIVE_LEVEL_RATE - spin.x) * share,
                (yaw - spin.y) * share,
                (rotation.getM01() * VehicleSetting.STAR_DRIVE_LEVEL_RATE - spin.z) * share);
    }

    private Vector3 resolveBow(VehicleInstance vehicleInstance) {

        Matrix4 rotation = vehicleInstance.getRotation();

        return bowScratch.set(rotation.getM00(), 0f, rotation.getM20()).normalize();
    }

    // Fly \\

    void applyForces(VehicleInstance vehicleInstance) {

        Vector3 pull = resolveFlight(vehicleInstance).subtract(vehicleInstance.getVelocity())
                .multiply(VehicleSetting.STAR_DRIVE_RESPONSE);
        float strength = pull.length();

        if (strength > VehicleSetting.STAR_DRIVE_MAX_ACCELERATION)
            pull.multiply(VehicleSetting.STAR_DRIVE_MAX_ACCELERATION / strength);

        pull.multiply(vehicleInstance.getVehicleHandle().getHull().getMass());
        vehicleInstance.applyForce(pull.x, pull.y, pull.z, 0f, 0f, 0f);
    }

    void breakFall(VehicleInstance vehicleInstance) {

        float excess = -VehicleSetting.STAR_DRIVE_SETTLE_SPEED - vehicleInstance.getVelocity().y;

        if (excess <= 0f || !vehicleInstance.getVehicleHandle().hasStarDrive())
            return;

        vehicleInstance.applyForce(
                0f,
                excess * VehicleSetting.STAR_DRIVE_SETTLE_RESPONSE
                * vehicleInstance.getVehicleHandle().getHull().getMass(),
                0f, 0f, 0f, 0f);
    }

    private Vector3 resolveFlight(VehicleInstance vehicleInstance) {

        Vector3 bow = resolveBow(vehicleInstance);
        float ahead = vehicleInstance.getThrottle() * resolveSpeed(
                vehicleInstance, VehicleSetting.STAR_DRIVE_LOW_SPEED, VehicleSetting.STAR_DRIVE_HIGH_SPEED);
        float climb = vehicleInstance.getLiftInput() * resolveSpeed(
                vehicleInstance, VehicleSetting.STAR_DRIVE_LOW_CLIMB, VehicleSetting.STAR_DRIVE_HIGH_CLIMB);

        return bow.set(bow.x * ahead, climb, bow.z * ahead);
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

        if (!isRunning(vehicleInstance) || spaceBodyStruct == null
                || resolveAltitude(vehicleInstance) < spaceBodyStruct.getCeiling())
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
        steer(vehicleInstance, spaceFrameStruct, spaceBodyStruct, height, nearness, timeStep);
        level(spaceFrameStruct, spaceBodyStruct, nearness, timeStep);
        vehicleInstance.clearForces();
        vehicleInstance.getVelocity().set(0f, 0f, 0f);
        vehicleMotionBranch.integrate(vehicleInstance, timeStep);

        if (spaceManager.resolveHeight(spaceBodyStruct, spaceFrameStruct) < spaceBodyStruct.getCeiling())
            enterSky(vehicleInstance, spaceBodyStruct);
    }

    private double resolveNearness(SpaceBodyStruct spaceBodyStruct, double height) {
        return 1.0 - CurveUtility.smoothstep(
                VehicleSetting.STAR_DRIVE_NEAR_RADII, VehicleSetting.STAR_DRIVE_FAR_RADII,
                (float) Math.min(VehicleSetting.STAR_DRIVE_FAR_RADII, height / spaceBodyStruct.getRadius()));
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
        double starHeight = place.length() - spaceManager.getStarRadius();
        double pace = Math.max(0.0, Math.min(height, starHeight)) / VehicleSetting.STAR_DRIVE_CLOSING_SECONDS;
        double ahead = vehicleInstance.getThrottle() * Math.max(VehicleSetting.STAR_DRIVE_HIGH_SPEED, pace);
        double climb = vehicleInstance.getLiftInput() * nearness * Math.max(VehicleSetting.STAR_DRIVE_HIGH_CLIMB, pace);
        double pitch = vehicleInstance.getLiftInput() * (1.0 - nearness) * VehicleSetting.STAR_DRIVE_PITCH_RATE
                * timeStep;

        SpaceFrameUtility.turnOut(spaceFrameStruct.getBasis(), -bow.z, 0.0, bow.x, axisScratch);
        SpaceFrameUtility.rotate(spaceFrameStruct.getBasis(), axisScratch, pitch);
        SpaceFrameUtility.turnOut(
                spaceFrameStruct.getBasis(), bow.x * ahead, climb, bow.z * ahead, aheadScratch);
        place.add(aheadScratch.multiply(timeStep));

        double starReach = place.length();
        double starLimit = spaceManager.getStarRadius() * VehicleSetting.STAR_DRIVE_STAR_CLEARANCE;

        if (starReach < starLimit)
            place.multiply(starLimit / starReach);

        double floor = spaceBodyStruct.getCeiling() * VehicleSetting.STAR_DRIVE_SKY_FLOOR_SHARE;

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

        if (sine > VehicleSetting.STAR_DRIVE_LEVEL_LEAST_SINE)
            axisScratch.multiply(1.0 / sine);
        else
            axisScratch.set(basis.getM00(), basis.getM10(), basis.getM20());

        SpaceFrameUtility.rotate(
                basis, axisScratch,
                Math.atan2(sine, cosine) * Math.min(1.0, timeStep * nearness * VehicleSetting.STAR_DRIVE_SPACE_LEVEL));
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
}
