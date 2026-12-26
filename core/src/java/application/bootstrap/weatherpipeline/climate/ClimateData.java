package application.bootstrap.weatherpipeline.climate;

import engine.root.DataPackage;

public class ClimateData extends DataPackage {

    /*
     * One planet's climate, worked out once: how many wind belts lie between
     * its equator and a pole, how wet every part of it is against the rest,
     * and how its weather is spread, so any reading of the air can be told as
     * a share of all the air the planet has. The wetness lies on a picture
     * one lap wide and pole to pole high.
     */

    // Identity
    private final int landRevision;

    // Circulation
    private final int beltCount;

    // Wetness
    private final byte[] wetness;

    // Distribution
    private final float[] liftQuantiles;
    private final float[] breezeQuantiles;

    // Constructor \\

    public ClimateData(
            int landRevision,
            int beltCount,
            byte[] wetness,
            float[] liftQuantiles,
            float[] breezeQuantiles) {

        // Identity
        this.landRevision = landRevision;

        // Circulation
        this.beltCount = beltCount;

        // Wetness
        this.wetness = wetness;

        // Distribution
        this.liftQuantiles = liftQuantiles;
        this.breezeQuantiles = breezeQuantiles;
    }

    // Accessible \\

    public int getLandRevision() {
        return landRevision;
    }

    public int getBeltCount() {
        return beltCount;
    }

    public byte[] getWetness() {
        return wetness;
    }

    public float[] getLiftQuantiles() {
        return liftQuantiles;
    }

    public float[] getBreezeQuantiles() {
        return breezeQuantiles;
    }
}
