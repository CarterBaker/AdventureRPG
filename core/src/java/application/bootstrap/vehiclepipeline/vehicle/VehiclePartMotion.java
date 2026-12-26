package application.bootstrap.vehiclepipeline.vehicle;

public enum VehiclePartMotion {

    /*
     * How a vehicle part moves when it is drawn. STATIC parts are merged into the vehicle's shared hull meshes; every
     * other part keeps meshes of its own and is drawn through its own transform: BRACE turns about its mast with the
     * yards, FURL turns with them and gathers up toward its yard as it is taken in (in the world its cloth is drawn in
     * its place), WHEEL spins about its axle with the rudder, RUDDER swings about its hinge, HANG follows the end of
     * its anchor's cable, WINCH turns about its drum as the cables are paid out and hove in, SPIN turns about its axle
     * as the motors run, SWING turns about its hinge as far as it opens, LIFT rises by its own height as it opens, LEG
     * folds down about its hinge as the landing gear is let out, AIM turns about its pivot to where the lasers point,
     * and BUBBLE swells about its pivot as the shield is raised, drawn only while it is up.
     */

    STATIC,
    BRACE,
    FURL,
    WHEEL,
    RUDDER,
    HANG,
    WINCH,
    SPIN,
    SWING,
    LIFT,
    LEG,
    AIM,
    BUBBLE;

    // Values
    public static final VehiclePartMotion[] VALUES = values();
}
