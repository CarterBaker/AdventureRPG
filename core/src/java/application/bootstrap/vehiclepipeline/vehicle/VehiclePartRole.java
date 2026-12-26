package application.bootstrap.vehiclepipeline.vehicle;

public enum VehiclePartRole {

    /*
     * What one part of a vehicle is for, named in lower case by vehicle data. A role fixes everything about how the
     * part behaves: whether riders and cargo collide with it, whether it keeps the sea out of the hull, whether it can
     * be climbed, how it moves when it is drawn, what the activate binding does to it, and whether it is cloth the wind
     * blows. A mast needs a pivot, the vertical axis its yards brace about; a yard names its mast and a sail its yard;
     * a helm needs a pivot and an axle, and a rudder a pivot, the hinge it swings about. A console steers as a helm
     * does, powering the machines. An anchor hangs from the end of its cable, and a capstan turns about its drum as the
     * cables run. A motor's blades spin about their axle at its pivot and drive the vehicle forward while it runs, and
     * an envelope lifts it by the gas it holds. A thruster is a nozzle, pushing the vehicle by the area it opens
     * astern; its pivot is the middle of its mouth. A gravity drive gives everyone aboard their weight wherever it
     * flies, life support fills the shield with air, a shield generator raises the bubble round the vehicle, and
     * landing gear folds down about its pivot to stand on. A navigation table shows the heavens over it, and a laser
     * turns about its pivot to where it is aimed. A flag, like a sail, is cloth. A door, a hatch, a port lid or a ramp
     * needs a pivot and an axis, the hinge it swings open about, and a portcullis, such as a row of port lids, lifts
     * clear by its own height; a ramp and a portcullis seal the hull like its planking does, and all stop riders and
     * cargo only while they stand shut.
     */

    HULL(true, true, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    DECK(true, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    STRUCTURE(true, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    MAST(true, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    YARD(false, false, false, VehiclePartMotion.BRACE, VehiclePartControl.HOIST, false),
    SAIL(false, false, false, VehiclePartMotion.FURL, VehiclePartControl.HOIST, true),
    FLAG(false, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, true),
    RIGGING(false, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    LADDER(false, false, true, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    HELM(true, false, false, VehiclePartMotion.WHEEL, VehiclePartControl.STEER, false),
    CONSOLE(true, false, false, VehiclePartMotion.STATIC, VehiclePartControl.STEER, false),
    RUDDER(false, false, false, VehiclePartMotion.RUDDER, VehiclePartControl.NONE, false),
    MOTOR(false, false, false, VehiclePartMotion.SPIN, VehiclePartControl.NONE, false),
    ENVELOPE(false, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    THRUSTER(false, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    GRAVITY_DRIVE(true, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    LIFE_SUPPORT(true, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    SHIELD(true, false, false, VehiclePartMotion.STATIC, VehiclePartControl.NONE, false),
    BUBBLE(false, false, false, VehiclePartMotion.BUBBLE, VehiclePartControl.NONE, false),
    LANDING_GEAR(false, false, false, VehiclePartMotion.LEG, VehiclePartControl.NONE, false),
    NAVIGATION(true, false, false, VehiclePartMotion.STATIC, VehiclePartControl.CHART, false),
    LASER(false, false, false, VehiclePartMotion.AIM, VehiclePartControl.NONE, false),
    ANCHOR(false, false, false, VehiclePartMotion.HANG, VehiclePartControl.NONE, false),
    CAPSTAN(true, false, false, VehiclePartMotion.WINCH, VehiclePartControl.MOOR, false),
    DOOR(true, false, false, VehiclePartMotion.SWING, VehiclePartControl.OPEN, false),
    RAMP(true, true, false, VehiclePartMotion.SWING, VehiclePartControl.OPEN, false),
    PORTCULLIS(true, true, false, VehiclePartMotion.LIFT, VehiclePartControl.OPEN, false);

    // Values
    public static final VehiclePartRole[] VALUES = values();

    // Behaviour
    private final boolean solid;
    private final boolean watertight;
    private final boolean climbable;
    private final VehiclePartMotion motion;
    private final VehiclePartControl control;
    private final boolean cloth;

    // Constructor \\

    VehiclePartRole(
            boolean solid,
            boolean watertight,
            boolean climbable,
            VehiclePartMotion motion,
            VehiclePartControl control,
            boolean cloth) {

        // Behaviour
        this.solid = solid;
        this.watertight = watertight;
        this.climbable = climbable;
        this.motion = motion;
        this.control = control;
        this.cloth = cloth;
    }

    // Accessible \\

    public boolean isSolid() {
        return solid;
    }

    public boolean isWatertight() {
        return watertight;
    }

    public boolean isClimbable() {
        return climbable;
    }

    public VehiclePartMotion getMotion() {
        return motion;
    }

    public VehiclePartControl getControl() {
        return control;
    }

    public boolean isStatic() {
        return motion == VehiclePartMotion.STATIC && !cloth;
    }

    public boolean isCloth() {
        return cloth;
    }
}
