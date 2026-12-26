package application.bootstrap.lawpipeline.crime;

import engine.root.DataPackage;

public class CrimeData extends DataPackage {

    /*
     * Immutable kind of wrong loaded from ARPG: what people call it when they charge somebody with it, what it costs to
     * make good, how far word of it travels and how long it is remembered where it happened, and what whoever sees it
     * thinks the less of the one who did it. The fine is a fixed sum and a share of the worth of whatever was taken.
     */

    // Identity
    private final String crimeName;
    private final short crimeID;
    private final String charge;

    // Fine
    private final int fine;
    private final float worthShare;

    // News
    private final double reachBlocks;
    private final double rememberedDays;

    // Regard
    private final float regard;

    // Constructor \\

    public CrimeData(
            String crimeName,
            short crimeID,
            String charge,
            int fine,
            float worthShare,
            double reachBlocks,
            double rememberedDays,
            float regard) {

        // Identity
        this.crimeName = crimeName;
        this.crimeID = crimeID;
        this.charge = charge;

        // Fine
        this.fine = fine;
        this.worthShare = worthShare;

        // News
        this.reachBlocks = reachBlocks;
        this.rememberedDays = rememberedDays;

        // Regard
        this.regard = regard;
    }

    // Accessible \\

    public String getCrimeName() {
        return crimeName;
    }

    public short getCrimeID() {
        return crimeID;
    }

    public String getCharge() {
        return charge;
    }

    public int getFine() {
        return fine;
    }

    public float getWorthShare() {
        return worthShare;
    }

    public double getReachBlocks() {
        return reachBlocks;
    }

    public double getRememberedDays() {
        return rememberedDays;
    }

    public float getRegard() {
        return regard;
    }
}
