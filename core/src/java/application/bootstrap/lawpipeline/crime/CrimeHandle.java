package application.bootstrap.lawpipeline.crime;

import engine.root.HandlePackage;

public class CrimeHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded kind of crime. Registered and owned by CrimeManager. Delegates all accessors
     * through CrimeData.
     */

    // Internal
    private CrimeData crimeData;

    // Constructor \\

    public void constructor(CrimeData crimeData) {

        // Internal
        this.crimeData = crimeData;
    }

    // Accessible \\

    public String getCrimeName() {
        return crimeData.getCrimeName();
    }

    public short getCrimeID() {
        return crimeData.getCrimeID();
    }

    public String getCharge() {
        return crimeData.getCharge();
    }

    public int getFine() {
        return crimeData.getFine();
    }

    public float getWorthShare() {
        return crimeData.getWorthShare();
    }

    public double getReachBlocks() {
        return crimeData.getReachBlocks();
    }

    public double getRememberedDays() {
        return crimeData.getRememberedDays();
    }

    public float getRegard() {
        return crimeData.getRegard();
    }
}
