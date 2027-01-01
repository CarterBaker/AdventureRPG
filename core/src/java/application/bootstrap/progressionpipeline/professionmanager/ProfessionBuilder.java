package application.bootstrap.progressionpipeline.professionmanager;

import java.io.File;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.attributemanager.AttributeManager;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.progressionpipeline.profession.ProfessionData;
import application.bootstrap.progressionpipeline.profession.ProfessionHandle;
import application.bootstrap.progressionpipeline.profession.RequirementGroupStruct;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.socialclassmanager.SocialClassManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ProfessionBuilder extends BuilderPackage {

    /*
     * Parses profession ARPG files and builds ProfessionHandle instances. Each
     * file lists its professions under a "professions" array, each named by
     * its "name" field: its "titles" by gender, the "class" of people who
     * follow it, whether it is "starting", its
     * "requirements" as groups whose "all" list must hold at once, and its
     * effects — the "stats" it adds, the "learning" multipliers of trades, the
     * "trades" a newcomer starts with, and the "attributes" an NPC spends its
     * points by. A requirement names its "kind", the "name" it reads when it
     * reads one, and its "min" and "max"; a deed requirement gives its "count"
     * as its min. A profession named by another is given its ID when first
     * named, so professions may require one another in any order;
     * ProfessionManager checks every such name was defined once all are
     * loaded. Bootstrap-only.
     */

    // Internal
    private ProfessionManager professionManager;
    private GenderManager genderManager;
    private SocialClassManager socialClassManager;
    private StatManager statManager;
    private TradeManager tradeManager;
    private SkillManager skillManager;
    private DeedManager deedManager;
    private AttributeManager attributeManager;

    // Internal \\

    @Override
    protected void get() {

        this.professionManager = get(ProfessionManager.class);
        this.genderManager = get(GenderManager.class);
        this.socialClassManager = get(SocialClassManager.class);
        this.statManager = get(StatManager.class);
        this.tradeManager = get(TradeManager.class);
        this.skillManager = get(SkillManager.class);
        this.deedManager = get(DeedManager.class);
        this.attributeManager = get(AttributeManager.class);
    }

    // Build \\

    ObjectArrayList<ProfessionHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct professionArray = ArpgUtility.validateArray(rootArpg,
                ProgressionSetting.PROFESSION_KEY_PROFESSIONS);
        ObjectArrayList<ProfessionHandle> professions = new ObjectArrayList<>();

        for (int i = 0; i < professionArray.size(); i++)
            professions.add(parseProfession(professionArray.get(i).getAsObject(), arpgFile));

        return professions;
    }

    // Parse \\

    private ProfessionHandle parseProfession(ArpgObjectStruct professionArpg, File arpgFile) {

        String professionName = ArpgUtility.validateString(professionArpg, ProgressionSetting.PROFESSION_KEY_NAME);
        String owner = "Profession '" + professionName + "' in " + arpgFile.getPath();
        short professionID = professionManager.registerProfessionName(professionName);
        boolean starting = ArpgUtility.getBoolean(professionArpg, ProgressionSetting.PROFESSION_KEY_STARTING, false);
        RequirementGroupStruct[] requirementGroups = ProgressionArpgUtility.parseRequirementGroups(
                professionArpg,
                owner,
                tradeManager::getTradeIDFromTradeName,
                skillManager::getSkillIDFromSkillName,
                deedManager::getDeedIDFromDeedName,
                professionManager::registerProfessionName);

        if (!starting && requirementGroups.length == 0)
            throwException(owner + " can never be held — it needs \"requirements\" unless it is \"starting\".");

        ArpgObjectStruct titlesArpg = ArpgUtility.hasObject(professionArpg, ProgressionSetting.PROFESSION_KEY_TITLES)
                ? professionArpg.getAsObject(ProgressionSetting.PROFESSION_KEY_TITLES)
                : new ArpgObjectStruct();
        short[] titleGenderIDs = new short[titlesArpg.size()];
        String[] titles = new String[titlesArpg.size()];
        int titleIndex = 0;

        for (String genderName : titlesArpg.keySet()) {
            titleGenderIDs[titleIndex] = genderManager.getGenderIDFromGenderName(genderName);
            titles[titleIndex] = titlesArpg.get(genderName).getAsString();
            titleIndex++;
        }

        ProfessionData professionData = new ProfessionData(
                professionName,
                professionID,
                ArpgUtility.getString(professionArpg, ProgressionSetting.PROFESSION_KEY_DISPLAY_NAME, professionName),
                ArpgUtility.getString(professionArpg, ProgressionSetting.PROFESSION_KEY_DESCRIPTION,
                ProgressionSetting.PROGRESSION_TEXT_NONE),
                titleGenderIDs,
                titles,
                socialClassManager.getSocialClassIDFromSocialClassName(
                        ArpgUtility.validateString(professionArpg, ProgressionSetting.PROFESSION_KEY_CLASS)),
                starting,
                requirementGroups,
                ProgressionArpgUtility.parseValueMap(
                        professionArpg, ProgressionSetting.PROFESSION_KEY_STATS, statManager::getStatIDFromStatName,
                        owner),
                ProgressionArpgUtility.parseValueMap(
                        professionArpg, ProgressionSetting.PROFESSION_KEY_LEARNING,
                        tradeManager::getTradeIDFromTradeName, owner),
                ProgressionArpgUtility.parseValueMap(
                        professionArpg, ProgressionSetting.PROFESSION_KEY_TRADES, tradeManager::getTradeIDFromTradeName,
                        owner),
                ProgressionArpgUtility.parseValueMap(
                        professionArpg, ProgressionSetting.PROFESSION_KEY_ATTRIBUTES,
                        attributeManager::getAttributeIDFromAttributeName, owner));

        ProfessionHandle professionHandle = create(ProfessionHandle.class);

        professionHandle.constructor(professionData);

        return professionHandle;
    }
}
