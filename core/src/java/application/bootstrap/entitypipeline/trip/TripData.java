package application.bootstrap.entitypipeline.trip;

import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import engine.root.DataPackage;

public class TripData extends DataPackage {

    /*
     * Immutable trip built from ARPG by TripBuilder: one reason a being that lives at home may be away from it for some
     * days — where it leads, how likely it is against the others, who may go (its roles in the household, one bit to a
     * role and none for any, the professions it keeps, the traits it must and must not hold and its ages in calendar
     * years), how many towns away it leads at most, the nights spent there, the kinds of place it stays at in a town,
     * the first a town has, the schedule it keeps while there and the shop it carries in a pack, if any.
     */

    // Identity
    private final String tripName;
    private final short tripID;

    // Way
    private final TripDestination destination;
    private final float weight;
    private final int townsMax;
    private final int nightsMin;
    private final int nightsMax;

    // Conditions
    private final int roleMask;
    private final short[] professionIDs;
    private final short[] traitIDs;
    private final short[] notTraitIDs;
    private final float ageMinYears;
    private final float ageMaxYears;

    // Stay
    private final NpcPlaceKind[] lodgings;
    private final short scheduleID;
    private final short shopID;

    // Constructor \\

    public TripData(
            String tripName,
            short tripID,
            TripDestination destination,
            float weight,
            int townsMax,
            int nightsMin,
            int nightsMax,
            int roleMask,
            short[] professionIDs,
            short[] traitIDs,
            short[] notTraitIDs,
            float ageMinYears,
            float ageMaxYears,
            NpcPlaceKind[] lodgings,
            short scheduleID,
            short shopID) {

        // Identity
        this.tripName = tripName;
        this.tripID = tripID;

        // Way
        this.destination = destination;
        this.weight = weight;
        this.townsMax = townsMax;
        this.nightsMin = nightsMin;
        this.nightsMax = nightsMax;

        // Conditions
        this.roleMask = roleMask;
        this.professionIDs = professionIDs;
        this.traitIDs = traitIDs;
        this.notTraitIDs = notTraitIDs;
        this.ageMinYears = ageMinYears;
        this.ageMaxYears = ageMaxYears;

        // Stay
        this.lodgings = lodgings;
        this.scheduleID = scheduleID;
        this.shopID = shopID;
    }

    // Accessible \\

    public String getTripName() {
        return tripName;
    }

    public short getTripID() {
        return tripID;
    }

    public TripDestination getDestination() {
        return destination;
    }

    public float getWeight() {
        return weight;
    }

    public int getTownsMax() {
        return townsMax;
    }

    public int getNightsMin() {
        return nightsMin;
    }

    public int getNightsMax() {
        return nightsMax;
    }

    public boolean admitsRole(NpcHouseholdRole npcHouseholdRole) {
        return roleMask == 0 || (roleMask & (1 << npcHouseholdRole.ordinal())) != 0;
    }

    public short[] getProfessionIDs() {
        return professionIDs;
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

    public NpcPlaceKind[] getLodgings() {
        return lodgings;
    }

    public short getScheduleID() {
        return scheduleID;
    }

    public short getShopID() {
        return shopID;
    }
}
