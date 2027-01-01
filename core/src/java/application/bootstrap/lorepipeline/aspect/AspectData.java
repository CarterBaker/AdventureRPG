package application.bootstrap.lorepipeline.aspect;

import engine.root.DataPackage;

public class AspectData extends DataPackage {

    /*
     * Immutable aspect loaded from ARPG: one thing that can be asked of anything, such as how it is made.
     */

    // Identity
    private final String aspectName;
    private final short aspectID;

    // Constructor \\

    public AspectData(String aspectName, short aspectID) {

        // Identity
        this.aspectName = aspectName;
        this.aspectID = aspectID;
    }

    // Accessible \\

    public String getAspectName() {
        return aspectName;
    }

    public short getAspectID() {
        return aspectID;
    }
}
