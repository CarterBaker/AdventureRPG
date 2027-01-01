package application.bootstrap.reputepipeline.repute;

import engine.root.StructPackage;

public class PortraitStruct extends StructPackage {

    /*
     * Somebody wanted, as a poster shows them: what each part of the picture is, by the name item patterns know it by,
     * and the silver offered. One is filled again for every poster asked about.
     */

    // Parts
    private final String[] partNames;

    // Reward
    private int silver;

    // Constructor \\

    public PortraitStruct() {

        // Parts
        this.partNames = new String[PortraitPart.VALUES.length];
    }

    // Management \\

    public PortraitStruct set(String faceName, String coverName, String hairName, String sumName, int silver) {

        // Parts
        this.partNames[PortraitPart.FACE.ordinal()] = faceName;
        this.partNames[PortraitPart.COVER.ordinal()] = coverName;
        this.partNames[PortraitPart.HAIR.ordinal()] = hairName;
        this.partNames[PortraitPart.SUM.ordinal()] = sumName;

        // Reward
        this.silver = silver;

        return this;
    }

    // Accessible \\

    public String getPartName(PortraitPart portraitPart) {
        return partNames[portraitPart.ordinal()];
    }

    public int getSilver() {
        return silver;
    }
}
