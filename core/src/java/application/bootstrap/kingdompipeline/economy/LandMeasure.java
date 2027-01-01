package application.bootstrap.kingdompipeline.economy;

public enum LandMeasure {

    /*
     * What the ground of a province is measured by when it is asked what people there live by, each from nothing to
     * one: FERTILE how much of a living its biome gives, ROUGH how broken the ground is, WOODED how thick trees stand
     * on it, COASTAL how much of it is sea and COVETED what it is worth to a kingdom.
     */

    FERTILE,
    ROUGH,
    WOODED,
    COASTAL,
    COVETED;

    // Values
    public static final LandMeasure[] VALUES = values();
}
