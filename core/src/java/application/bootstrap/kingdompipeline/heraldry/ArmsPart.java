package application.bootstrap.kingdompipeline.heraldry;

public enum ArmsPart {

    /*
     * The parts a coat of arms is told apart by: the ground it is painted on, the second of its two colors, the shape
     * that second color divides the ground with, and the figure set in the middle with its own color.
     */

    FIELD,
    SECOND,
    DIVISION,
    CHARGE,
    CHARGE_COLOR;

    // Values
    public static final ArmsPart[] VALUES = values();
}
