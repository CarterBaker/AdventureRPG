package application.bootstrap.entitypipeline.tripmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import application.bootstrap.entitypipeline.trip.TripData;
import application.bootstrap.entitypipeline.trip.TripDestination;
import application.bootstrap.entitypipeline.trip.TripHandle;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import application.bootstrap.shoppipeline.ShopSetting;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class TripBuilder extends BuilderPackage {

    /*
     * Parses one trip ARPG file into a TripData and wraps it in a TripHandle. "to" names where it leads and "weight"
     * how likely it is against the others; "roles", "professions", "traits", "not_traits", "age_min" and "age_max" say
     * who may go, "towns_max" how many towns away it leads at most, "nights_min" and "nights_max" how many nights it is
     * spent there, "lodgings" the kinds of place it stays at in a town, the first a town has, "schedule" the days kept
     * there and "shop" the shop carried in a pack. Every name is resolved here, so a trip naming an unknown one fails
     * at boot, and so does one too long to be made within the days NPC_TRIP_PERIOD_DAYS gives it.
     */

    // Internal
    private TripManager tripManager;
    private TraitManager traitManager;
    private ProfessionManager professionManager;
    private ScheduleManager scheduleManager;
    private ShopManager shopManager;

    // Internal \\

    @Override
    protected void get() {

        this.tripManager = get(TripManager.class);
        this.traitManager = get(TraitManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.scheduleManager = get(ScheduleManager.class);
        this.shopManager = get(ShopManager.class);
    }

    // Build \\

    TripHandle build(File file, String tripName) {

        short tripID = tripManager.registerTripName(tripName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        TripDestination destination = ArpgUtility.toEnum(
                ArpgUtility.validateString(arpg, EntitySetting.TRIP_KEY_TO), TripDestination.class);
        float weight = ArpgUtility.getFloat(arpg, EntitySetting.TRIP_KEY_WEIGHT, 1f);
        int townsMax = ArpgUtility.getInt(arpg, EntitySetting.TRIP_KEY_TOWNS_MAX, 1);
        int nightsMin = ArpgUtility.getInt(arpg, EntitySetting.TRIP_KEY_NIGHTS_MIN, 1);
        int nightsMax = ArpgUtility.getInt(arpg, EntitySetting.TRIP_KEY_NIGHTS_MAX, nightsMin);
        float ageMinYears = ArpgUtility.getFloat(arpg, EntitySetting.TRIP_KEY_AGE_MIN, 0f);
        float ageMaxYears = ArpgUtility.getFloat(arpg, EntitySetting.TRIP_KEY_AGE_MAX, Float.MAX_VALUE);
        int daysMax = EntitySetting.NPC_TRIP_PERIOD_DAYS
                - EntitySetting.NPC_TRIP_LEGS_PER_TOWN * EntitySetting.NPC_TRIP_MARGIN_DAYS;
        String shopName = ArpgUtility.getString(arpg, EntitySetting.TRIP_KEY_SHOP, ShopSetting.SHOP_NAME_NONE);

        if (weight <= 0f)
            throwException("Trip \"" + tripName + "\" has weight " + weight + " — it must be above 0.");

        if (ageMaxYears < ageMinYears)
            throwException("Trip \"" + tripName + "\" is open from age " + ageMinYears + " to " + ageMaxYears
                    + " — age_max must be at least age_min.");

        if (townsMax < 1 || townsMax > EntitySetting.NPC_ROUTE_TOWNS_MAX)
            throwException("Trip \"" + tripName + "\" leads " + townsMax + " towns away — it may lead from 1 to "
                    + EntitySetting.NPC_ROUTE_TOWNS_MAX + ".");

        if (nightsMin < 1 || nightsMax < nightsMin
                || EntitySetting.NPC_TRIP_LEGS_PER_TOWN * townsMax - 1 + nightsMax > daysMax)
            throwException("Trip \"" + tripName + "\" lasts from " + nightsMin + " to " + nightsMax
                    + " nights — it must last at least 1, and there and back no longer than " + daysMax + " days.");

        TripData tripData = new TripData(
                tripName,
                tripID,
                destination,
                weight,
                townsMax,
                nightsMin,
                nightsMax,
                parseRoles(arpg),
                ProgressionArpgUtility.parseNames(arpg, EntitySetting.TRIP_KEY_PROFESSIONS,
                        professionManager::getProfessionIDFromProfessionName),
                ProgressionArpgUtility.parseNames(arpg, EntitySetting.TRIP_KEY_TRAITS,
                        traitManager::getTraitIDFromTraitName),
                ProgressionArpgUtility.parseNames(arpg, EntitySetting.TRIP_KEY_NOT_TRAITS,
                        traitManager::getTraitIDFromTraitName),
                ageMinYears,
                ageMaxYears,
                parseLodgings(arpg),
                scheduleManager.getScheduleIDFromScheduleName(
                        ArpgUtility.validateString(arpg, EntitySetting.TRIP_KEY_SCHEDULE)),
                shopName.equals(ShopSetting.SHOP_NAME_NONE) ? ShopSetting.SHOP_NONE
                        : shopManager.getShopIDFromShopName(shopName));

        TripHandle tripHandle = create(TripHandle.class);

        tripHandle.constructor(tripData);

        return tripHandle;
    }

    private static int parseRoles(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, EntitySetting.TRIP_KEY_ROLES))
            return 0;

        ArpgArrayStruct rolesArpg = arpg.getAsArray(EntitySetting.TRIP_KEY_ROLES);
        int roleMask = 0;

        for (int i = 0; i < rolesArpg.size(); i++)
            roleMask |= 1 << ArpgUtility.toEnum(rolesArpg.get(i).getAsString(), NpcHouseholdRole.class).ordinal();

        return roleMask;
    }

    private static NpcPlaceKind[] parseLodgings(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, EntitySetting.TRIP_KEY_LODGINGS))
            return new NpcPlaceKind[0];

        ArpgArrayStruct lodgingsArpg = arpg.getAsArray(EntitySetting.TRIP_KEY_LODGINGS);
        NpcPlaceKind[] lodgings = new NpcPlaceKind[lodgingsArpg.size()];

        for (int i = 0; i < lodgings.length; i++)
            lodgings[i] = ArpgUtility.toEnum(lodgingsArpg.get(i).getAsString(), NpcPlaceKind.class);

        return lodgings;
    }
}
