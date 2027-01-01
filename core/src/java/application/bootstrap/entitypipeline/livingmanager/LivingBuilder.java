package application.bootstrap.entitypipeline.livingmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.living.LivingData;
import application.bootstrap.entitypipeline.living.LivingHandle;
import application.bootstrap.entitypipeline.living.LivingPlace;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class LivingBuilder extends BuilderPackage {

    /*
     * Parses one living ARPG file into a LivingData and wraps it in a
     * LivingHandle. "place" names where it takes a being, "weight" how likely
     * it is against the others open to it, "traits" those a being must hold
     * and "not_traits" those it must not, "age_min" and "age_max" the ages
     * it is open at, and "roam", when it roams the world, the NPC its beings
     * are made as ("npc"), the blocks between neighbours ("spacing_blocks"),
     * the blocks a day all drift ("drift_blocks"), how far and over how many
     * days each sways about it ("sway_blocks", "sway_days"), the hours of the
     * local day they walk between ("walks_from", "walks_to") and the
     * "schedule" they keep in the hours they rest. Every trait and schedule is
     * resolved here, so a living naming an unknown one fails at boot.
     */

    // Internal
    private LivingManager livingManager;
    private TraitManager traitManager;
    private ScheduleManager scheduleManager;

    // Internal \\

    @Override
    protected void get() {

        this.livingManager = get(LivingManager.class);
        this.traitManager = get(TraitManager.class);
        this.scheduleManager = get(ScheduleManager.class);
    }

    // Build \\

    LivingHandle build(File file, String livingName) {

        short livingID = livingManager.registerLivingName(livingName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        LivingPlace place = ArpgUtility.toEnum(ArpgUtility.validateString(arpg, EntitySetting.LIVING_KEY_PLACE),
                LivingPlace.class);
        float weight = ArpgUtility.getFloat(arpg, EntitySetting.LIVING_KEY_WEIGHT, 1f);
        float ageMinYears = ArpgUtility.getFloat(arpg, EntitySetting.LIVING_KEY_AGE_MIN, 0f);
        float ageMaxYears = ArpgUtility.getFloat(arpg, EntitySetting.LIVING_KEY_AGE_MAX, Float.MAX_VALUE);

        if (weight <= 0f)
            throwException("Living \"" + livingName + "\" has weight " + weight + " — it must be above 0.");

        if (ageMaxYears < ageMinYears)
            throwException("Living \"" + livingName + "\" is open from age " + ageMinYears + " to " + ageMaxYears
                    + " — age_max must be at least age_min.");

        ArpgObjectStruct roamArpg = ArpgUtility.hasObject(arpg, EntitySetting.LIVING_KEY_ROAM)
                ? arpg.getAsObject(EntitySetting.LIVING_KEY_ROAM) : null;
        String roamNpcName = roamArpg != null
                ? ArpgUtility.validateString(roamArpg, EntitySetting.LIVING_KEY_NPC)
                : EntitySetting.LIVING_ROAM_NONE;
        float roamSpacingBlocks = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, EntitySetting.LIVING_KEY_SPACING_BLOCKS,
                EntitySetting.DEFAULT_ROAM_SPACING_BLOCKS)
                : EntitySetting.DEFAULT_ROAM_SPACING_BLOCKS;
        float roamDriftBlocks = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, EntitySetting.LIVING_KEY_DRIFT_BLOCKS,
                EntitySetting.DEFAULT_ROAM_DRIFT_BLOCKS)
                : EntitySetting.DEFAULT_ROAM_DRIFT_BLOCKS;
        float roamSwayBlocks = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, EntitySetting.LIVING_KEY_SWAY_BLOCKS,
                EntitySetting.DEFAULT_ROAM_SWAY_BLOCKS)
                : EntitySetting.DEFAULT_ROAM_SWAY_BLOCKS;
        float roamSwayDays = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, EntitySetting.LIVING_KEY_SWAY_DAYS,
                EntitySetting.DEFAULT_ROAM_SWAY_DAYS)
                : EntitySetting.DEFAULT_ROAM_SWAY_DAYS;
        float roamFromHour = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, EntitySetting.LIVING_KEY_WALKS_FROM,
                EntitySetting.DEFAULT_ROAM_WALKS_FROM_HOUR)
                : EntitySetting.DEFAULT_ROAM_WALKS_FROM_HOUR;
        float roamToHour = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, EntitySetting.LIVING_KEY_WALKS_TO,
                EntitySetting.DEFAULT_ROAM_WALKS_TO_HOUR)
                : EntitySetting.DEFAULT_ROAM_WALKS_TO_HOUR;
        short roamScheduleID = roamArpg != null
                ? scheduleManager.getScheduleIDFromScheduleName(
                        ArpgUtility.validateString(roamArpg, EntitySetting.LIVING_KEY_SCHEDULE))
                : EngineSetting.REGISTRY_RESERVED_ID;

        if (roamSpacingBlocks <= 0f || roamDriftBlocks < 0f || roamSwayBlocks <= 0f || roamSwayDays <= 0f)
            throwException("Living \"" + livingName + "\" roams with spacing " + roamSpacingBlocks + ", drift "
                    + roamDriftBlocks + ", sway " + roamSwayBlocks + " over " + roamSwayDays
                    + " days — spacing, sway and its days must be above 0 and the drift at least 0.");

        if (roamFromHour < 0f || roamToHour < 0f || roamFromHour == roamToHour)
            throwException("Living \"" + livingName + "\" walks from hour " + roamFromHour + " to " + roamToHour
                    + " — both must be at least 0 and they must differ.");

        LivingData livingData = new LivingData(
                livingName,
                livingID,
                place,
                weight,
                parseTraits(arpg, EntitySetting.LIVING_KEY_TRAITS),
                parseTraits(arpg, EntitySetting.LIVING_KEY_NOT_TRAITS),
                ageMinYears,
                ageMaxYears,
                roamNpcName,
                roamSpacingBlocks,
                roamDriftBlocks,
                roamSwayBlocks,
                roamSwayDays,
                roamFromHour,
                roamToHour,
                roamScheduleID);

        LivingHandle livingHandle = create(LivingHandle.class);

        livingHandle.constructor(livingData);

        return livingHandle;
    }

    private short[] parseTraits(ArpgObjectStruct arpg, String key) {

        if (!ArpgUtility.hasArray(arpg, key))
            return new short[0];

        ArpgArrayStruct traitsArpg = arpg.getAsArray(key);
        short[] traitIDs = new short[traitsArpg.size()];

        for (int i = 0; i < traitIDs.length; i++)
            traitIDs[i] = traitManager.getTraitIDFromTraitName(traitsArpg.get(i).getAsString());

        return traitIDs;
    }
}
