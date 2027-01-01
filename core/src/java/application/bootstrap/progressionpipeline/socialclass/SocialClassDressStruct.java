package application.bootstrap.progressionpipeline.socialclass;

import engine.root.StructPackage;

public class SocialClassDressStruct extends StructPackage {

    /*
     * One way the people of a class dress: the gear tables their clothes are drawn from and how well off somebody must
     * at least be, from nothing to one, to go about in them. Immutable.
     */

    // Dress
    private final float meansMin;
    private final String[] gearTableNames;

    // Constructor \\

    public SocialClassDressStruct(float meansMin, String[] gearTableNames) {

        // Dress
        this.meansMin = meansMin;
        this.gearTableNames = gearTableNames;
    }

    // Accessible \\

    public float getMeansMin() {
        return meansMin;
    }

    public String[] getGearTableNames() {
        return gearTableNames;
    }
}
