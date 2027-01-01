package application.bootstrap.entitypipeline.living;

import engine.root.DataPackage;

public class LivingData extends DataPackage {

    /*
     * Immutable living built from ARPG by LivingBuilder: one way a being that
     * has left the home it was born in may live for a while — the place it
     * takes it to, how likely it is against the others open to it, the
     * traits a being must hold and must not hold to take it up, and the ages it
     * is open at, in calendar years. A living that roams also names the NPC
     * those roaming it are made as and how they spread and move across the
     * world: the blocks between neighbours, the blocks a day all of them
     * drift, how far and how slowly each sways about that drift, the hours of
     * the local day they walk between, and the schedule kept while they rest.
     */

    // Identity
    private final String livingName;
    private final short livingID;

    // Place
    private final LivingPlace place;
    private final float weight;

    // Conditions
    private final short[] traitIDs;
    private final short[] notTraitIDs;
    private final float ageMinYears;
    private final float ageMaxYears;

    // Roam
    private final String roamNpcName;
    private final float roamSpacingBlocks;
    private final float roamDriftBlocks;
    private final float roamSwayBlocks;
    private final float roamSwayDays;
    private final float roamFromHour;
    private final float roamToHour;
    private final short roamScheduleID;

    // Constructor \\

    public LivingData(
            String livingName,
            short livingID,
            LivingPlace place,
            float weight,
            short[] traitIDs,
            short[] notTraitIDs,
            float ageMinYears,
            float ageMaxYears,
            String roamNpcName,
            float roamSpacingBlocks,
            float roamDriftBlocks,
            float roamSwayBlocks,
            float roamSwayDays,
            float roamFromHour,
            float roamToHour,
            short roamScheduleID) {

        // Identity
        this.livingName = livingName;
        this.livingID = livingID;

        // Place
        this.place = place;
        this.weight = weight;

        // Conditions
        this.traitIDs = traitIDs;
        this.notTraitIDs = notTraitIDs;
        this.ageMinYears = ageMinYears;
        this.ageMaxYears = ageMaxYears;

        // Roam
        this.roamNpcName = roamNpcName;
        this.roamSpacingBlocks = roamSpacingBlocks;
        this.roamDriftBlocks = roamDriftBlocks;
        this.roamSwayBlocks = roamSwayBlocks;
        this.roamSwayDays = roamSwayDays;
        this.roamFromHour = roamFromHour;
        this.roamToHour = roamToHour;
        this.roamScheduleID = roamScheduleID;
    }

    // Accessible \\

    public String getLivingName() {
        return livingName;
    }

    public short getLivingID() {
        return livingID;
    }

    public LivingPlace getPlace() {
        return place;
    }

    public float getWeight() {
        return weight;
    }

    public short[] getTraitIDs() {
        return traitIDs;
    }

    public short[] getNotTraitIDs() {
        return notTraitIDs;
    }

    public float getAgeMinYears() {
        return ageMinYears;
    }

    public float getAgeMaxYears() {
        return ageMaxYears;
    }

    public String getRoamNpcName() {
        return roamNpcName;
    }

    public float getRoamSpacingBlocks() {
        return roamSpacingBlocks;
    }

    public float getRoamDriftBlocks() {
        return roamDriftBlocks;
    }

    public float getRoamSwayBlocks() {
        return roamSwayBlocks;
    }

    public float getRoamSwayDays() {
        return roamSwayDays;
    }

    public float getRoamFromHour() {
        return roamFromHour;
    }

    public float getRoamToHour() {
        return roamToHour;
    }

    public short getRoamScheduleID() {
        return roamScheduleID;
    }
}
