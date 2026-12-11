package application.bootstrap.entitypipeline.livingmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.entitypipeline.living.LivingData;
import application.bootstrap.entitypipeline.living.LivingHandle;
import application.bootstrap.entitypipeline.living.LivingPlace;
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
     * the blocks a day all drift ("drift_blocks") and how far and over how
     * many days each sways about it ("sway_blocks", "sway_days"). Every trait
     * is resolved here, so a living naming an unknown one fails at boot.
     */

    // Internal
    private LivingManager livingManager;
    private TraitManager traitManager;

    // Base \\

    @Override
    protected void get() {
        this.livingManager = get(LivingManager.class);
        this.traitManager = get(TraitManager.class);
    }

    // Build \\

    LivingHandle build(File file, String livingName) {

        short livingID = livingManager.registerLivingName(livingName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        LivingPlace place = ArpgUtility.toEnum(ArpgUtility.validateString(arpg, "place"), LivingPlace.class);
        float weight = ArpgUtility.getFloat(arpg, "weight", 1f);
        float ageMinYears = ArpgUtility.getFloat(arpg, "age_min", 0f);
        float ageMaxYears = ArpgUtility.getFloat(arpg, "age_max", Float.MAX_VALUE);

        if (weight <= 0f)
            throwException("Living \"" + livingName + "\" has weight " + weight + " — it must be above 0.");

        if (ageMaxYears < ageMinYears)
            throwException("Living \"" + livingName + "\" is open from age " + ageMinYears + " to " + ageMaxYears
                    + " — age_max must be at least age_min.");

        ArpgObjectStruct roamArpg = ArpgUtility.hasObject(arpg, "roam") ? arpg.getAsObject("roam") : null;
        String roamNpcName = roamArpg != null
                ? ArpgUtility.validateString(roamArpg, "npc")
                : EngineSetting.LIVING_ROAM_NONE;
        float roamSpacingBlocks = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, "spacing_blocks", EngineSetting.DEFAULT_ROAM_SPACING_BLOCKS)
                : EngineSetting.DEFAULT_ROAM_SPACING_BLOCKS;
        float roamDriftBlocks = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, "drift_blocks", EngineSetting.DEFAULT_ROAM_DRIFT_BLOCKS)
                : EngineSetting.DEFAULT_ROAM_DRIFT_BLOCKS;
        float roamSwayBlocks = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, "sway_blocks", EngineSetting.DEFAULT_ROAM_SWAY_BLOCKS)
                : EngineSetting.DEFAULT_ROAM_SWAY_BLOCKS;
        float roamSwayDays = roamArpg != null
                ? ArpgUtility.getFloat(roamArpg, "sway_days", EngineSetting.DEFAULT_ROAM_SWAY_DAYS)
                : EngineSetting.DEFAULT_ROAM_SWAY_DAYS;

        if (roamSpacingBlocks <= 0f || roamDriftBlocks < 0f || roamSwayBlocks <= 0f || roamSwayDays <= 0f)
            throwException("Living \"" + livingName + "\" roams with spacing " + roamSpacingBlocks + ", drift "
                    + roamDriftBlocks + ", sway " + roamSwayBlocks + " over " + roamSwayDays
                    + " days — spacing, sway and its days must be above 0 and the drift at least 0.");

        LivingData livingData = new LivingData(
                livingName,
                livingID,
                place,
                weight,
                parseTraits(arpg, "traits"),
                parseTraits(arpg, "not_traits"),
                ageMinYears,
                ageMaxYears,
                roamNpcName,
                roamSpacingBlocks,
                roamDriftBlocks,
                roamSwayBlocks,
                roamSwayDays);

        LivingHandle livingHandle = create(LivingHandle.class);
        livingHandle.constructor(livingData);

        return livingHandle;
    }

    // Every trait a list names, resolved, none when the list is absent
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
