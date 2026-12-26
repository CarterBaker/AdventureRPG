package application.bootstrap.vehiclepipeline.vehicle;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VehicleFlightStruct extends StructPackage {

    /*
     * Everything one vehicle type flies, breathes, finds its way and fights with, worked out once as it is assembled:
     * the gas its envelopes hold, in cubic metres, and the push of its thrusters and of its fans, in kilonewtons;
     * where each thruster's mouth, each navigation table and each laser stands; whether it carries a gravity drive,
     * life support and a shield generator, and the middle and the reach of the shield laid round all of it, null
     * without a generator; the walls that hold its air; where the feet of its landing gear stand once
     * let down, and the treads of every ramp once it is down. Feet are three floats each and treads six, model blocks.
     */

    // Lift
    private final float gasVolume;
    private final float thrust;
    private final float fanThrust;
    private final ObjectArrayList<Vector3> thrusters;

    // Machines
    private final boolean gravityDrive;
    private final boolean lifeSupport;
    private final Vector3 shieldMiddle;
    private final Vector3 shieldReach;
    private final ObjectArrayList<Vector3> navigationTables;
    private final ObjectArrayList<Vector3> lasers;

    // Air
    private final VehicleAirStruct vehicleAirStruct;

    // Landing
    private final FloatArrayList feet;
    private final IntArrayList rampDoors;
    private final FloatArrayList treads;

    // Constructor \\

    public VehicleFlightStruct(
            float gasVolume,
            float thrust,
            float fanThrust,
            ObjectArrayList<Vector3> thrusters,
            boolean gravityDrive,
            boolean lifeSupport,
            Vector3 shieldMiddle,
            Vector3 shieldReach,
            ObjectArrayList<Vector3> navigationTables,
            ObjectArrayList<Vector3> lasers,
            VehicleAirStruct vehicleAirStruct,
            FloatArrayList feet,
            IntArrayList rampDoors,
            FloatArrayList treads) {

        // Lift
        this.gasVolume = gasVolume;
        this.thrust = thrust;
        this.fanThrust = fanThrust;
        this.thrusters = thrusters;

        // Machines
        this.gravityDrive = gravityDrive;
        this.lifeSupport = lifeSupport;
        this.shieldMiddle = shieldMiddle;
        this.shieldReach = shieldReach;
        this.navigationTables = navigationTables;
        this.lasers = lasers;

        // Air
        this.vehicleAirStruct = vehicleAirStruct;

        // Landing
        this.feet = feet;
        this.rampDoors = rampDoors;
        this.treads = treads;
    }

    // Accessible \\

    public float getGasVolume() {
        return gasVolume;
    }

    public float getThrust() {
        return thrust;
    }

    public float getFanThrust() {
        return fanThrust;
    }

    public ObjectArrayList<Vector3> getThrusters() {
        return thrusters;
    }

    public boolean hasGravityDrive() {
        return gravityDrive;
    }

    public boolean hasLifeSupport() {
        return lifeSupport;
    }

    public boolean hasShield() {
        return shieldReach != null;
    }

    public Vector3 getShieldMiddle() {
        return shieldMiddle;
    }

    public Vector3 getShieldReach() {
        return shieldReach;
    }

    public ObjectArrayList<Vector3> getNavigationTables() {
        return navigationTables;
    }

    public ObjectArrayList<Vector3> getLasers() {
        return lasers;
    }

    public VehicleAirStruct getAir() {
        return vehicleAirStruct;
    }

    public FloatArrayList getFeet() {
        return feet;
    }

    public boolean hasFeet() {
        return !feet.isEmpty();
    }

    public IntArrayList getRampDoors() {
        return rampDoors;
    }

    public FloatArrayList getTreads() {
        return treads;
    }
}
