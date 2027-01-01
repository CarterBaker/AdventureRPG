package application.bootstrap.reputepipeline.guisemanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.util.DialogueArpgUtility;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.guise.GuiseData;
import application.bootstrap.reputepipeline.guise.GuiseHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class GuiseBuilder extends BuilderPackage {

    /*
     * Parses guise ARPG files and builds GuiseHandle instances, one to a file. "worn" lists the items any one of which
     * says whoever wears it is such a person, "profession" the one whose title they are called by, "rightful" the
     * professions with a right to it, "crime" what it is without one and "trust" how likely anybody believes it. The
     * NPCs under "impostors" may pass themselves off as one with a chance of "impostor_chance", dressed by the loot
     * tables of "outfit". Bootstrap-only.
     */

    // Internal
    private GuiseManager guiseManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ProfessionManager professionManager;
    private CrimeManager crimeManager;
    private LootTableManager lootTableManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.guiseManager = get(GuiseManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.crimeManager = get(CrimeManager.class);
        this.lootTableManager = get(LootTableManager.class);
    }

    // Build \\

    GuiseHandle build(File arpgFile, String guiseName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(arpgFile);
        String owner = "Guise '" + guiseName + "' in " + arpgFile.getPath();
        String[] wornItemNames = DialogueArpgUtility.parseStrings(arpg, ReputeSetting.GUISE_KEY_WORN);
        float trust = ArpgUtility.validateFloat(arpg, ReputeSetting.GUISE_KEY_TRUST);
        float impostorChance = ArpgUtility.getFloat(arpg, ReputeSetting.GUISE_KEY_IMPOSTOR_CHANCE, 0f);

        if (wornItemNames.length == 0)
            throwException(owner + " is told by nothing anybody wears — name at least one item under \"worn\".");

        if (trust < 0f || trust > 1f || impostorChance < 0f || impostorChance > 1f)
            throwException(owner + " is believed with a chance of " + trust + " and taken with one of "
                    + impostorChance + " — both run from 0 to 1.");

        int[] wornItemIDs = new int[wornItemNames.length];

        for (int i = 0; i < wornItemIDs.length; i++)
            wornItemIDs[i] = itemDefinitionManager.getItemIDFromItemName(wornItemNames[i]);

        GuiseHandle guiseHandle = create(GuiseHandle.class);

        guiseHandle.constructor(new GuiseData(
                guiseName,
                guiseManager.registerGuiseName(guiseName),
                wornItemIDs,
                professionManager.getProfessionIDFromProfessionName(
                        ArpgUtility.validateString(arpg, ReputeSetting.GUISE_KEY_PROFESSION)),
                ProgressionArpgUtility.parseNames(
                        arpg, ReputeSetting.GUISE_KEY_RIGHTFUL, professionManager::getProfessionIDFromProfessionName),
                crimeManager.getCrimeIDFromCrimeName(
                        ArpgUtility.validateString(arpg, ReputeSetting.GUISE_KEY_CRIME)),
                trust,
                DialogueArpgUtility.parseStrings(arpg, ReputeSetting.GUISE_KEY_IMPOSTORS),
                impostorChance,
                ProgressionArpgUtility.parseNames(
                        arpg, ReputeSetting.GUISE_KEY_OUTFIT, lootTableManager::getLootTableIDFromLootTableName)));

        return guiseHandle;
    }
}
