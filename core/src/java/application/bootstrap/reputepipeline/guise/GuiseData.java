package application.bootstrap.reputepipeline.guise;

import engine.root.DataPackage;

public class GuiseData extends DataPackage {

    /*
     * One kind of person somebody may be taken for by what they wear: the things any one of which says so, the
     * profession whose title they are then called by, the professions that have a right to it, the crime it is
     * without one, and how likely it is believed. An NPC may be dressed up as one too: which, how likely, and in what.
     */

    // Identity
    private final String guiseName;
    private final short guiseID;

    // Look
    private final int[] wornItemIDs;
    private final short professionID;
    private final short[] rightfulProfessionIDs;

    // Belief
    private final short crimeID;
    private final float trust;

    // Impostors
    private final String[] impostorNpcNames;
    private final float impostorChance;
    private final short[] outfitTableIDs;

    // Constructor \\

    public GuiseData(
            String guiseName,
            short guiseID,
            int[] wornItemIDs,
            short professionID,
            short[] rightfulProfessionIDs,
            short crimeID,
            float trust,
            String[] impostorNpcNames,
            float impostorChance,
            short[] outfitTableIDs) {

        // Identity
        this.guiseName = guiseName;
        this.guiseID = guiseID;

        // Look
        this.wornItemIDs = wornItemIDs;
        this.professionID = professionID;
        this.rightfulProfessionIDs = rightfulProfessionIDs;

        // Belief
        this.crimeID = crimeID;
        this.trust = trust;

        // Impostors
        this.impostorNpcNames = impostorNpcNames;
        this.impostorChance = impostorChance;
        this.outfitTableIDs = outfitTableIDs;
    }

    // Accessible \\

    String getGuiseName() {
        return guiseName;
    }

    short getGuiseID() {
        return guiseID;
    }

    int[] getWornItemIDs() {
        return wornItemIDs;
    }

    short getProfessionID() {
        return professionID;
    }

    short[] getRightfulProfessionIDs() {
        return rightfulProfessionIDs;
    }

    short getCrimeID() {
        return crimeID;
    }

    float getTrust() {
        return trust;
    }

    String[] getImpostorNpcNames() {
        return impostorNpcNames;
    }

    float getImpostorChance() {
        return impostorChance;
    }

    short[] getOutfitTableIDs() {
        return outfitTableIDs;
    }
}
