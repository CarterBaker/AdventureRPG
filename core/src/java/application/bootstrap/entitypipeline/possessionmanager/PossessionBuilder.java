package application.bootstrap.entitypipeline.possessionmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.possession.PossessionData;
import application.bootstrap.entitypipeline.possession.PossessionHandle;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;

class PossessionBuilder extends BuilderPackage {

    /*
     * Parses one possession ARPG file into a PossessionData and wraps it in a
     * PossessionHandle. "furnishing" names the table it is drawn from, "tags"
     * the names activities ask for it by, "rest_blocks" how high above its
     * base a being rests on it (its top when none), "loot" the table one
     * found is filled from, "roles" the household roles it serves (the
     * family's when none are named), "traits" those a member it serves holds
     * one of and "not_traits" those it holds none of, "age_min" and "age_max"
     * the ages, "serves" how many members one serves, "chance" the
     * chance a household gets one each time the need arises, "delay_days" the
     * least and most days after, and "lasts_years" how long one lasts (none
     * for good). Every table and trait is resolved here, so a possession
     * naming an unknown one fails at boot.
     */

    // Internal
    private PossessionManager possessionManager;
    private FurnishingManager furnishingManager;
    private LootTableManager lootTableManager;
    private TraitManager traitManager;

    // Base \\

    @Override
    protected void get() {
        this.possessionManager = get(PossessionManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.traitManager = get(TraitManager.class);
    }

    // Build \\

    PossessionHandle build(File file, String possessionName) {

        short possessionID = possessionManager.registerPossessionName(possessionName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        String lootTableName = ArpgUtility.getString(arpg, "loot", EngineSetting.LOOT_TABLE_NAME_NONE);
        float ageMinYears = ArpgUtility.getFloat(arpg, "age_min", 0f);
        float ageMaxYears = ArpgUtility.getFloat(arpg, "age_max", EngineSetting.DEFAULT_POSSESSION_AGE_MAX_YEARS);
        int serves = ArpgUtility.getInt(arpg, "serves", EngineSetting.DEFAULT_POSSESSION_SERVES);
        float chance = ArpgUtility.getFloat(arpg, "chance", EngineSetting.DEFAULT_POSSESSION_CHANCE);
        float lastsYears = ArpgUtility.getFloat(arpg, "lasts_years", 0f);
        ArpgArrayStruct delayArpg = ArpgUtility.validateArray(arpg, "delay_days");

        if (ageMaxYears < ageMinYears)
            throwException("Possession \"" + possessionName + "\" serves from age " + ageMinYears + " to "
                    + ageMaxYears + " — age_max must be at least age_min. File: " + file.getName());

        if (serves < 1)
            throwException("Possession \"" + possessionName + "\" serves " + serves
                    + " — one serves at least one member. File: " + file.getName());

        if (chance < 0f || chance > 1f)
            throwException("Possession \"" + possessionName + "\" has chance " + chance
                    + " — it must be between 0 and 1. File: " + file.getName());

        if (lastsYears < 0f)
            throwException("Possession \"" + possessionName + "\" lasts " + lastsYears
                    + " years — none for good, never fewer. File: " + file.getName());

        if (delayArpg.size() != 2)
            throwException("Possession \"" + possessionName + "\" delay_days must hold the least and the most days. "
                    + "File: " + file.getName());

        float delayMinDays = delayArpg.get(0).getAsFloat();
        float delayMaxDays = delayArpg.get(1).getAsFloat();

        if (delayMinDays < 0f || delayMaxDays < delayMinDays)
            throwException("Possession \"" + possessionName + "\" comes " + delayMinDays + " to " + delayMaxDays
                    + " days after the need — the least must be 0 or more and the most at least the least. File: "
                    + file.getName());

        PossessionData possessionData = new PossessionData(
                possessionName,
                possessionID,
                RegistryUtility.toNameSeed(possessionName),
                furnishingManager.getFurnishingIDFromFurnishingName(ArpgUtility.validateString(arpg, "furnishing")),
                lootTableName.isEmpty()
                        ? EngineSetting.LOOT_TABLE_NONE
                        : lootTableManager.getLootTableIDFromLootTableName(lootTableName),
                parseTags(arpg),
                ArpgUtility.getFloat(arpg, "rest_blocks", EngineSetting.POSSESSION_REST_TOP),
                parseRoles(arpg),
                ProgressionArpgUtility.parseNames(arpg, "traits", traitManager::getTraitIDFromTraitName),
                ProgressionArpgUtility.parseNames(arpg, "not_traits", traitManager::getTraitIDFromTraitName),
                ageMinYears,
                ageMaxYears,
                serves,
                chance,
                delayMinDays,
                delayMaxDays,
                lastsYears);

        PossessionHandle possessionHandle = create(PossessionHandle.class);
        possessionHandle.constructor(possessionData);

        return possessionHandle;
    }

    // Parse \\

    private short[] parseTags(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, "tags"))
            return new short[0];

        ArpgArrayStruct tagsArpg = arpg.getAsArray("tags");
        short[] tagIDs = new short[tagsArpg.size()];

        for (int i = 0; i < tagIDs.length; i++)
            tagIDs[i] = possessionManager.registerTagName(tagsArpg.get(i).getAsString());

        return tagIDs;
    }

    // The roles it serves, one bit to each, the family's when none are named
    private static int parseRoles(ArpgObjectStruct arpg) {

        String[] roleNames = EngineSetting.DEFAULT_POSSESSION_ROLES;
        ArpgArrayStruct rolesArpg = ArpgUtility.hasArray(arpg, "roles") && arpg.getAsArray("roles").size() > 0
                ? arpg.getAsArray("roles")
                : null;
        int count = rolesArpg != null ? rolesArpg.size() : roleNames.length;
        int roleMask = 0;

        for (int i = 0; i < count; i++)
            roleMask |= 1 << ArpgUtility.toEnum(
                    rolesArpg != null ? rolesArpg.get(i).getAsString() : roleNames[i],
                    NpcHouseholdRole.class).ordinal();

        return roleMask;
    }
}
