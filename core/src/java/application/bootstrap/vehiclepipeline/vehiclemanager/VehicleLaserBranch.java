package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.progressionpipeline.damagetypemanager.DamageTypeManager;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCastStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class VehicleLaserBranch extends BranchPackage {

    /*
     * A vehicle's lasers. Every one of them turns to where whoever holds the helm looks, as far as its mount lets it,
     * and all fire together, then gather their charge again. A beam runs straight until it meets the ground, a
     * creature or another vehicle: it burns the creature, bursts on a raised shield, and hurts a hull that
     * has none. Beams
     * are drawn as light for the short while they last.
     */

    // Internal
    private RaycastManager raycastManager;
    private CombatManager combatManager;
    private DamageTypeManager damageTypeManager;
    private VehicleCastSystem vehicleCastSystem;
    private VehicleShieldBranch vehicleShieldBranch;

    // Cast
    private BlockCastStruct blockCastStruct;
    private VehicleCastStruct vehicleCastStruct;

    // Scratch
    private Vector3 aimScratch;
    private Vector3 strikeScratch;

    // Internal \\

    @Override
    protected void create() {

        // Cast
        this.blockCastStruct = new BlockCastStruct();
        this.vehicleCastStruct = new VehicleCastStruct();

        // Scratch
        this.aimScratch = new Vector3();
        this.strikeScratch = new Vector3();
    }

    @Override
    protected void get() {

        this.raycastManager = get(RaycastManager.class);
        this.combatManager = get(CombatManager.class);
        this.damageTypeManager = get(DamageTypeManager.class);
        this.vehicleCastSystem = get(VehicleCastSystem.class);
        this.vehicleShieldBranch = get(VehicleShieldBranch.class);
    }

    // Update \\

    void step(VehicleInstance vehicleInstance, float timeStep) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        vehicleFlightInstance.setLaserClock(
                Math.min(VehicleSetting.LASER_RELOAD_SECONDS, vehicleFlightInstance.getLaserClock() + timeStep));
    }

    // Aim \\

    void aim(VehicleInstance vehicleInstance, Vector3 direction) {

        VehicleSpaceUtility.toModelDirection(vehicleInstance, direction.x, direction.y, direction.z, aimScratch);
        vehicleInstance.getFlight().aimLasers(
                (float) Math.atan2(-aimScratch.z, aimScratch.x),
                Math.clamp((float) Math.asin(Math.clamp(aimScratch.y, -1f, 1f)),
                        VehicleSetting.LASER_LEAST_PITCH, VehicleSetting.LASER_MOST_PITCH),
                vehicleInstance.getFlight().getLaserReach());
    }

    // Fire \\

    void fire(VehicleInstance vehicleInstance, EntityInstance entityInstance, Vector3 origin, Vector3 direction) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        if (vehicleFlightInstance.getLaserClock() < VehicleSetting.LASER_RELOAD_SECONDS)
            return;

        float reach = vehicleInstance.getVoyage().isUnderway()
                ? VehicleSetting.LASER_RANGE
                : strike(vehicleInstance, entityInstance, origin, direction);

        vehicleFlightInstance.setLaserClock(0f);
        vehicleFlightInstance.aimLasers(
                vehicleFlightInstance.getLaserYaw(), vehicleFlightInstance.getLaserPitch(), reach);
    }

    private float strike(
            VehicleInstance vehicleInstance,
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction) {

        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        float blow = VehicleSetting.LASER_BLOW * vehicleInstance.getVehicleHandle().getFlight().getLasers().size();

        raycastManager.castSolidBlock(chunkCoordinate, origin, direction, VehicleSetting.LASER_RANGE, blockCastStruct);

        float reach = blockCastStruct.isHit() ? blockCastStruct.getDistance() : VehicleSetting.LASER_RANGE;

        vehicleCastSystem.castBeyond(vehicleInstance, chunkCoordinate, origin, direction, reach, vehicleCastStruct);
        reach = vehicleCastStruct.getDistance();

        EntityInstance targetEntityInstance =
                combatManager.findTarget(entityInstance, chunkCoordinate, origin, direction, reach);

        if (targetEntityInstance != null) {
            combatManager.damage(entityInstance, targetEntityInstance, blow, damageTypeManager.getHeatDamageTypeID(),
                    direction);
            return combatManager.getTargetDistance();
        }

        if (vehicleCastStruct.isShieldHit())
            vehicleShieldBranch.strikeShield(vehicleCastStruct.getVehicleInstance(), chunkCoordinate,
                    strikeScratch.set(direction).multiply(reach).add(origin), blow);
        else if (vehicleCastStruct.isHit())
            vehicleShieldBranch.strike(vehicleCastStruct.getVehicleInstance(), blow);

        return reach;
    }

    // Glow \\

    void shine(VehicleInstance vehicleInstance) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        if (vehicleFlightInstance.getLaserClock() >= VehicleSetting.LASER_BEAM_SECONDS)
            return;

        ObjectArrayList<Vector3> lasers = vehicleInstance.getVehicleHandle().getFlight().getLasers();
        float pitch = vehicleFlightInstance.getLaserPitch();
        float level = (float) Math.cos(pitch);
        float aheadX = level * (float) Math.cos(vehicleFlightInstance.getLaserYaw());
        float aheadY = (float) Math.sin(pitch);
        float aheadZ = -level * (float) Math.sin(vehicleFlightInstance.getLaserYaw());
        float muzzle = VehicleSetting.LASER_MUZZLE_LENGTH;
        float reach = Math.max(muzzle, vehicleFlightInstance.getLaserReach());

        for (int i = 0; i < lasers.size(); i++) {

            Vector3 laser = lasers.get(i);

            vehicleFlightInstance.addGlow(
                    laser.x + aheadX * muzzle, laser.y + aheadY * muzzle, laser.z + aheadZ * muzzle,
                    laser.x + aheadX * reach, laser.y + aheadY * reach, laser.z + aheadZ * reach,
                    VehicleSetting.LASER_BEAM_HALF_WIDTH, VehicleSetting.GLOW_HOT);
        }
    }
}
