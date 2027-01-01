package application.bootstrap.kingdompipeline.governmentmanager;

import java.io.File;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.economymanager.EconomyManager;
import application.bootstrap.kingdompipeline.government.GovernmentData;
import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class GovernmentBuilder extends BuilderPackage {

    /*
     * Parses government ARPG files and builds GovernmentHandle instances. Each file lists its governments under a
     * "governments" array, each named by its "name": its "weight", whether it is "free", how land no kingdom holds
     * looks after itself, the "naming" its kingdoms are called by, which one that is free needs none of, the "ruler" in
     * its capital and the "vassal" on every other throne, who decides under "told" and how power passes on under
     * "succession", "tax_min" and "tax_max", its "might" in war, the "ease" people live at under it, the economies it
     * "leans" its land to and its "fines" as so many times the usual for each crime. Bootstrap-only.
     */

    // Internal
    private EconomyManager economyManager;
    private CrimeManager crimeManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.economyManager = get(EconomyManager.class);
        this.crimeManager = get(CrimeManager.class);
    }

    // Build \\

    ObjectArrayList<GovernmentHandle> build(File arpgFile) {

        ArpgArrayStruct governmentArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), KingdomSetting.GOVERNMENT_KEY_GOVERNMENTS);
        ObjectArrayList<GovernmentHandle> governments = new ObjectArrayList<>(governmentArray.size());

        for (int i = 0; i < governmentArray.size(); i++)
            governments.add(parseGovernment(governmentArray.get(i).getAsObject(), arpgFile));

        return governments;
    }

    // Parse \\

    private GovernmentHandle parseGovernment(ArpgObjectStruct governmentArpg, File arpgFile) {

        String governmentName = ArpgUtility.validateString(governmentArpg, KingdomSetting.GOVERNMENT_KEY_NAME);
        String owner = "Government '" + governmentName + "' in " + arpgFile.getPath();
        boolean free = ArpgUtility.getBoolean(governmentArpg, KingdomSetting.GOVERNMENT_KEY_FREE, false);
        float taxMin = ArpgUtility.validateFloat(governmentArpg, KingdomSetting.GOVERNMENT_KEY_TAX_MIN);
        float taxMax = ArpgUtility.validateFloat(governmentArpg, KingdomSetting.GOVERNMENT_KEY_TAX_MAX);

        if (taxMin < 0f || taxMax < taxMin || taxMax >= 1f)
            throwException(owner + " takes from " + taxMin + " to " + taxMax
                    + " of what is sold — a tax is a share below 1 and its span never falls.");

        if (!free && !ArpgUtility.hasString(governmentArpg, KingdomSetting.GOVERNMENT_KEY_NAMING))
            throwException(owner + " rules kingdoms but has no \"naming\" to call them by.");

        GovernmentHandle governmentHandle = create(GovernmentHandle.class);

        governmentHandle.constructor(new GovernmentData(
                governmentName,
                ArpgUtility.getString(governmentArpg, KingdomSetting.GOVERNMENT_KEY_DISPLAY_NAME, governmentName),
                ArpgUtility.getFloat(
                        governmentArpg, KingdomSetting.GOVERNMENT_KEY_WEIGHT, KingdomSetting.GOVERNMENT_WEIGHT_DEFAULT),
                free,
                free ? null : ArpgUtility.validateString(governmentArpg, KingdomSetting.GOVERNMENT_KEY_NAMING),
                free ? null : ArpgUtility.validateString(governmentArpg, KingdomSetting.GOVERNMENT_KEY_RULER),
                ArpgUtility.validateString(governmentArpg, KingdomSetting.GOVERNMENT_KEY_VASSAL),
                ArpgUtility.validateString(governmentArpg, KingdomSetting.GOVERNMENT_KEY_TOLD),
                ArpgUtility.validateString(governmentArpg, KingdomSetting.GOVERNMENT_KEY_SUCCESSION),
                taxMin,
                taxMax,
                ArpgUtility.getFloat(governmentArpg, KingdomSetting.GOVERNMENT_KEY_MIGHT, 0f),
                ArpgUtility.getFloat(governmentArpg, KingdomSetting.GOVERNMENT_KEY_EASE, 0f),
                ProgressionArpgUtility.parseValueMap(
                        governmentArpg, KingdomSetting.GOVERNMENT_KEY_LEANS,
                        economyManager::getEconomyIDFromEconomyName, owner),
                ProgressionArpgUtility.parseValueMap(
                        governmentArpg, KingdomSetting.GOVERNMENT_KEY_FINES, crimeManager::getCrimeIDFromCrimeName,
                        owner)));

        return governmentHandle;
    }
}
