package application.bootstrap.entitypipeline.trip;

import application.bootstrap.dialoguepipeline.util.TraitUtility;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import engine.root.HandlePackage;

public class TripHandle extends HandlePackage {

    /*
     * Persistent trip. Wraps TripData and delegates all access through it, and says whether one of a household may take
     * it.
     */

    // Internal
    private TripData tripData;

    // Constructor \\

    public void constructor(TripData tripData) {
        this.tripData = tripData;
    }

    // Accessible \\

    public String getTripName() {
        return tripData.getTripName();
    }

    public short getTripID() {
        return tripData.getTripID();
    }

    public TripDestination getDestination() {
        return tripData.getDestination();
    }

    public float getWeight() {
        return tripData.getWeight();
    }

    public int getTownsMax() {
        return tripData.getTownsMax();
    }

    public int getNightsMin() {
        return tripData.getNightsMin();
    }

    public int getNightsMax() {
        return tripData.getNightsMax();
    }

    public NpcPlaceKind[] getLodgings() {
        return tripData.getLodgings();
    }

    public short getScheduleID() {
        return tripData.getScheduleID();
    }

    public short getShopID() {
        return tripData.getShopID();
    }

    public boolean admits(
            NpcHouseholdRole npcHouseholdRole,
            short professionID,
            float ageYears,
            short[] traitIDs,
            int traitCount) {
        return tripData.admitsRole(npcHouseholdRole)
                && admitsProfession(professionID)
                && ageYears >= tripData.getAgeMinYears() && ageYears <= tripData.getAgeMaxYears()
                && TraitUtility.admits(tripData.getTraitIDs(), tripData.getNotTraitIDs(), traitIDs, traitCount);
    }

    private boolean admitsProfession(short professionID) {

        short[] professionIDs = tripData.getProfessionIDs();

        for (int i = 0; i < professionIDs.length; i++)
            if (professionIDs[i] == professionID)
                return true;

        return professionIDs.length == 0;
    }
}
