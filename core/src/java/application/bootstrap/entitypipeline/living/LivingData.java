package application.bootstrap.entitypipeline.living;

import engine.root.DataPackage;

public class LivingData extends DataPackage {

    /*
     * Immutable living built from ARPG by LivingBuilder: one way a being that
     * has left the home it was born in may live for a while — the place it
     * takes it to, how likely it is against the others open to it, the
     * traits a being must hold and must not hold to take it up, the ages it
     * is open at, in calendar years, and how many years one stay of it lasts
     * at least and at most before the being takes stock again.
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

    // Stay
    private final float stayMinYears;
    private final float stayMaxYears;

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
            float stayMinYears,
            float stayMaxYears) {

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

        // Stay
        this.stayMinYears = stayMinYears;
        this.stayMaxYears = stayMaxYears;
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

    public float getStayMinYears() {
        return stayMinYears;
    }

    public float getStayMaxYears() {
        return stayMaxYears;
    }
}
