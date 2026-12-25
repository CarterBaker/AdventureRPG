package application.bootstrap.geometrypipeline.mesh;

import engine.root.StructPackage;

public class MeshStampStruct extends StructPackage {

    /*
     * One body part a rigged mesh is made of: the rig record it belongs to ("Hand"), the side it sits on, empty for a
     * part on the centre line, and the stamp file it was placed from or cut into, empty when it has none.
     */

    // Identity
    private final String recordName;
    private final String side;
    private final String stampName;

    // Constructor \\

    public MeshStampStruct(String recordName, String side, String stampName) {

        // Identity
        this.recordName = recordName;
        this.side = side;
        this.stampName = stampName;
    }

    // Accessible \\

    public String getRecordName() {
        return recordName;
    }

    public String getSide() {
        return side;
    }

    public String getStampName() {
        return stampName;
    }
}
