package application.bootstrap.questpipeline.landmark;

import engine.root.HandlePackage;

public class LandmarkHandle extends HandlePackage {

    /*
     * Runtime reference to a loaded landmark, delegating to its LandmarkData.
     */

    // Internal
    private LandmarkData landmarkData;

    // Constructor \\

    public void constructor(LandmarkData landmarkData) {
        this.landmarkData = landmarkData;
    }

    // Accessible \\

    public String getLandmarkName() {
        return landmarkData.getLandmarkName();
    }

    public short getLandmarkID() {
        return landmarkData.getLandmarkID();
    }

    public String getCalled() {
        return landmarkData.getCalled();
    }
}
