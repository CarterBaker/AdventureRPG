package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.worldpipeline.particle.PuffStyleStruct;
import application.bootstrap.worldpipeline.particlemanager.PuffManager;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;

class VehicleShieldBranch extends BranchPackage {

    /*
     * Raises a vehicle's shield and takes the blows for it. The shield goes up as the vehicle leaves the ground and
     * comes down once it has landed where whoever steers it can breathe. A blow drains it before it reaches the hull,
     * and it fills again while it stands; what gets through hurts the vehicle, which lifts and drives the weaker for
     * it until those aboard have it mended. Whatever strikes the shield bursts where it met it, in fire and sparks, and
     * the shield, unseen until then, flares round the place.
     */

    // Internal
    private VehicleFlightBranch vehicleFlightBranch;
    private PuffManager puffManager;
    private SoundCueManager soundCueManager;

    // Burst
    private PuffStyleStruct[] burstPuffStyles;
    private int hitCueID;

    // Scratch
    private Vector3 impactScratch;

    // Internal \\

    @Override
    protected void create() {

        // Burst
        this.burstPuffStyles = new PuffStyleStruct[VehicleSetting.SHIELD_BURSTS.length];

        for (int i = 0; i < burstPuffStyles.length; i++) {

            float[] burst = VehicleSetting.SHIELD_BURSTS[i];

            burstPuffStyles[i] = new PuffStyleStruct(
                    new Color(burst[VehicleSetting.SHIELD_BURST_RED], burst[VehicleSetting.SHIELD_BURST_GREEN],
                            burst[VehicleSetting.SHIELD_BURST_BLUE]),
                    1f, 0f, burst[VehicleSetting.SHIELD_BURST_LIFE], burst[VehicleSetting.SHIELD_BURST_SIZE]);
        }

        // Scratch
        this.impactScratch = new Vector3();
    }

    @Override
    protected void get() {

        this.vehicleFlightBranch = get(VehicleFlightBranch.class);
        this.puffManager = get(PuffManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Burst
        this.hitCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_SHIELD_HIT);
    }

    // Update \\

    void step(VehicleInstance vehicleInstance, float timeStep) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        if (vehicleFlightInstance.getDamage() > 0f)
            vehicleFlightInstance.setDamage(Math.max(0f,
                    vehicleFlightInstance.getDamage() - timeStep / VehicleSetting.SHIELD_MEND_SECONDS));

        if (!vehicleInstance.getVehicleHandle().getFlight().hasShield())
            return;

        vehicleFlightInstance.ageShieldImpacts(timeStep / VehicleSetting.SHIELD_FLARE_SECONDS);

        float raiseStep = timeStep / VehicleSetting.SHIELD_RAISE_SECONDS;

        vehicleFlightInstance.setShieldUp(vehicleFlightBranch.isAirborne(vehicleInstance)
                || !vehicleFlightInstance.isOutsideBreathable());
        vehicleFlightInstance.setShieldRaise(Math.clamp(vehicleFlightInstance.getShieldRaise()
                + (vehicleFlightInstance.isShieldUp() ? raiseStep : -raiseStep), 0f, 1f));
        vehicleFlightInstance.setShieldCharge(Math.min(1f,
                vehicleFlightInstance.getShieldCharge() + timeStep / VehicleSetting.SHIELD_CHARGE_SECONDS));
    }

    // Strike \\

    void strikeShield(VehicleInstance vehicleInstance, long chunkCoordinate, Vector3 place, float blow) {

        VehicleFlightStruct vehicleFlightStruct = vehicleInstance.getVehicleHandle().getFlight();
        Vector3 middle = vehicleFlightStruct.getShieldMiddle();
        Vector3 reach = vehicleFlightStruct.getShieldReach();

        VehicleSpaceUtility.toModel(vehicleInstance, chunkCoordinate, place.x, place.y, place.z, impactScratch);
        vehicleInstance.getFlight().addShieldImpact(
                (impactScratch.x - middle.x) / reach.x,
                (impactScratch.y - middle.y) / reach.y,
                (impactScratch.z - middle.z) / reach.z);

        for (int i = 0; i < burstPuffStyles.length; i++)
            puffManager.puff(
                    vehicleInstance.getWorldHandle(), burstPuffStyles[i], chunkCoordinate,
                    place.x, place.y, place.z,
                    (int) VehicleSetting.SHIELD_BURSTS[i][VehicleSetting.SHIELD_BURST_FLAKES],
                    VehicleSetting.SHIELD_BURSTS[i][VehicleSetting.SHIELD_BURST_SPEED]);

        soundCueManager.playCueAt(hitCueID, 1f, vehicleInstance.getWorldHandle(), chunkCoordinate,
                place.x, place.y, place.z);
        strike(vehicleInstance, blow);
    }

    void strike(VehicleInstance vehicleInstance, float blow) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        float held = vehicleFlightInstance.isShielded()
                ? Math.min(vehicleFlightInstance.getShieldCharge(), blow / VehicleSetting.SHIELD_STRENGTH)
                : 0f;
        float through = blow - held * VehicleSetting.SHIELD_STRENGTH;

        vehicleFlightInstance.setShieldCharge(vehicleFlightInstance.getShieldCharge() - held);

        if (through <= 0f)
            return;

        vehicleFlightInstance.setDamage(Math.min(1f, vehicleFlightInstance.getDamage()
                + through / (vehicleInstance.getVehicleHandle().getHull().getMass()
                        * VehicleSetting.HULL_STRENGTH_PER_TONNE)));
        vehicleFlightInstance.tell(VehicleSetting.NOTICE_HULL_HIT);
    }
}
