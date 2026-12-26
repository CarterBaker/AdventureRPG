package application.bootstrap.questpipeline.landmark;

import engine.root.DataPackage;

public class LandmarkData extends DataPackage {

    /*
     * Immutable landmark loaded from ARPG: a kind of building people give directions by, and what they call it.
     */

    // Identity
    private final String landmarkName;
    private final short landmarkID;
    private final String called;

    // Constructor \\

    public LandmarkData(
            String landmarkName,
            short landmarkID,
            String called) {

        // Identity
        this.landmarkName = landmarkName;
        this.landmarkID = landmarkID;
        this.called = called;
    }

    // Accessible \\

    public String getLandmarkName() {
        return landmarkName;
    }

    public short getLandmarkID() {
        return landmarkID;
    }

    public String getCalled() {
        return called;
    }
}
