package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.CareerHandle;
import application.bootstrap.entitypipeline.progression.ConductHandle;
import application.bootstrap.entitypipeline.progression.ProficiencyHandle;
import application.bootstrap.entitypipeline.progression.ProgressionHandle;
import application.bootstrap.progressionpipeline.attributemanager.AttributeManager;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProficiencyStruct;
import application.bootstrap.savepipeline.SaveSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ProgressionArpgBranch extends BranchPackage {

    /*
     * The one way what a character has become is kept in its save and taken on again, for PlayerSaveBranch and
     * PlayerRestoreBranch: its level, how far into it it is, the points it has yet to spend, its attributes, morality,
     * trades, skills, counted deeds, professions, those handed to it and the honors others gave it, each by name. A
     * trade, skill or deed still at nothing is left out. A trade and a skill keep their peak and the times they were
     * last used and settled, so the neglect of the time away is worked out from the clock. A save without its
     * progression is refused, and a name the game no longer has is dropped.
     */

    // Internal
    private ProgressionManager progressionManager;
    private AttributeManager attributeManager;
    private TradeManager tradeManager;
    private SkillManager skillManager;
    private DeedManager deedManager;
    private ProfessionManager professionManager;

    // Internal \\

    @Override
    protected void get() {

        this.progressionManager = get(ProgressionManager.class);
        this.attributeManager = get(AttributeManager.class);
        this.tradeManager = get(TradeManager.class);
        this.skillManager = get(SkillManager.class);
        this.deedManager = get(DeedManager.class);
        this.professionManager = get(ProfessionManager.class);
    }

    // Build \\

    ArpgObjectStruct build(EntityInstance entityInstance) {

        ArpgObjectStruct progressionArpg = new ArpgObjectStruct();
        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();
        ProficiencyHandle proficiencyHandle = entityInstance.getProficiencyHandle();

        progressionArpg.addProperty(SaveSetting.PROGRESSION_ARPG_KEY_LEVEL, progressionHandle.getLevel());
        progressionArpg.addProperty(SaveSetting.PROGRESSION_ARPG_KEY_PROGRESS, progressionHandle.getProgress());
        progressionArpg.addProperty(
                SaveSetting.PROGRESSION_ARPG_KEY_UNSPENT_POINTS, progressionHandle.getUnspentPoints());
        progressionArpg.addProperty(
                SaveSetting.PROGRESSION_ARPG_KEY_MORALITY,
                entityInstance.getConductHandle().getMorality().getValue());
        progressionArpg.add(SaveSetting.PROGRESSION_ARPG_KEY_ATTRIBUTES, buildAttributes(progressionHandle));
        progressionArpg.add(SaveSetting.PROGRESSION_ARPG_KEY_TRADES, buildTrades(proficiencyHandle));
        progressionArpg.add(SaveSetting.PROGRESSION_ARPG_KEY_SKILLS, buildSkills(proficiencyHandle));
        progressionArpg.add(SaveSetting.PROGRESSION_ARPG_KEY_DEEDS, buildDeeds(entityInstance.getConductHandle()));
        writeProfessions(progressionArpg, entityInstance.getCareerHandle());

        return progressionArpg;
    }

    private ArpgObjectStruct buildAttributes(ProgressionHandle progressionHandle) {

        ArpgObjectStruct attributesArpg = new ArpgObjectStruct();

        for (short attributeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                attributeID < progressionHandle.getAttributeCount();
                attributeID++)
            attributesArpg.addProperty(
                    attributeManager.getAttributeHandleFromAttributeID(attributeID).getAttributeName(),
                    progressionHandle.getAttribute(attributeID));

        return attributesArpg;
    }

    private ArpgObjectStruct buildTrades(ProficiencyHandle proficiencyHandle) {

        ArpgObjectStruct tradesArpg = new ArpgObjectStruct();

        for (short tradeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                tradeID < proficiencyHandle.getTradeCount();
                tradeID++)
            writeProficiency(
                    tradesArpg,
                    tradeManager.getTradeHandleFromTradeID(tradeID).getTradeName(),
                    proficiencyHandle.getTrade(tradeID));

        return tradesArpg;
    }

    private ArpgObjectStruct buildSkills(ProficiencyHandle proficiencyHandle) {

        ArpgObjectStruct skillsArpg = new ArpgObjectStruct();

        for (short skillID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                skillID < proficiencyHandle.getSkillCount();
                skillID++)
            writeProficiency(
                    skillsArpg,
                    skillManager.getSkillHandleFromSkillID(skillID).getSkillName(),
                    proficiencyHandle.getSkill(skillID));

        return skillsArpg;
    }

    private void writeProficiency(
            ArpgObjectStruct proficienciesArpg,
            String proficiencyName,
            ProficiencyStruct proficiencyStruct) {

        if (proficiencyStruct.getValue() == 0f && proficiencyStruct.getPeak() == 0f)
            return;

        ArpgObjectStruct proficiencyArpg = new ArpgObjectStruct();

        proficiencyArpg.addProperty(SaveSetting.PROGRESSION_ARPG_KEY_VALUE, proficiencyStruct.getValue());
        proficiencyArpg.addProperty(SaveSetting.PROGRESSION_ARPG_KEY_PEAK, proficiencyStruct.getPeak());
        proficiencyArpg.addProperty(SaveSetting.PROGRESSION_ARPG_KEY_USED, proficiencyStruct.getLastUsedTime());
        proficiencyArpg.addProperty(SaveSetting.PROGRESSION_ARPG_KEY_SETTLED, proficiencyStruct.getSettledTime());
        proficienciesArpg.add(proficiencyName, proficiencyArpg);
    }

    private ArpgObjectStruct buildDeeds(ConductHandle conductHandle) {

        ArpgObjectStruct deedsArpg = new ArpgObjectStruct();

        for (short deedID = EngineSetting.REGISTRY_RESERVED_ID + 1; deedID < deedManager.getDeedIDCount(); deedID++)
            if (conductHandle.getDeedCount(deedID) != 0)
                deedsArpg.addProperty(
                        deedManager.getDeedHandleFromDeedID(deedID).getDeedName(),
                        conductHandle.getDeedCount(deedID));

        return deedsArpg;
    }

    private void writeProfessions(ArpgObjectStruct progressionArpg, CareerHandle careerHandle) {

        ArpgArrayStruct professionsArpg = new ArpgArrayStruct();
        ArpgArrayStruct grantedArpg = new ArpgArrayStruct();
        ArpgArrayStruct honorsArpg = new ArpgArrayStruct();

        for (short professionID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                professionID < careerHandle.getProfessionCount();
                professionID++) {

            if (careerHandle.isUnlocked(professionID))
                professionsArpg.add(resolveProfessionName(professionID));

            if (careerHandle.isGranted(professionID))
                grantedArpg.add(resolveProfessionName(professionID));
        }

        for (long honor : careerHandle.getHonors())
            honorsArpg.add(honor);

        progressionArpg.add(SaveSetting.PROGRESSION_ARPG_KEY_PROFESSIONS, professionsArpg);
        progressionArpg.add(SaveSetting.PROGRESSION_ARPG_KEY_GRANTED, grantedArpg);
        progressionArpg.add(SaveSetting.PROGRESSION_ARPG_KEY_HONORS, honorsArpg);

        if (careerHandle.hasActiveProfession())
            progressionArpg.addProperty(
                    SaveSetting.PROGRESSION_ARPG_KEY_PROFESSION,
                    resolveProfessionName(careerHandle.getActiveProfessionID()));
    }

    private String resolveProfessionName(short professionID) {
        return professionManager.getProfessionHandleFromProfessionID(professionID).getProfessionName();
    }

    // Validation \\

    boolean isValid(ArpgObjectStruct playerArpg) {

        if (!ArpgUtility.hasObject(playerArpg, SaveSetting.PLAYER_SAVE_KEY_PROGRESSION))
            return false;

        ArpgObjectStruct progressionArpg = playerArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_PROGRESSION);

        return ArpgUtility.hasNumber(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_LEVEL)
                && ArpgUtility.hasNumber(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_PROGRESS)
                && ArpgUtility.hasNumber(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_UNSPENT_POINTS)
                && ArpgUtility.hasNumber(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_MORALITY)
                && areNumbersValid(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_ATTRIBUTES)
                && areNumbersValid(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_DEEDS)
                && areProficienciesValid(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_TRADES)
                && areProficienciesValid(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_SKILLS)
                && areValuesValid(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_PROFESSIONS)
                && areValuesValid(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_GRANTED)
                && areValuesValid(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_HONORS);
    }

    private boolean areNumbersValid(ArpgObjectStruct progressionArpg, String key) {

        if (!ArpgUtility.hasObject(progressionArpg, key))
            return false;

        ArpgObjectStruct numbersArpg = progressionArpg.getAsObject(key);

        for (String name : numbersArpg.keySet())
            if (!ArpgUtility.hasNumber(numbersArpg, name))
                return false;

        return true;
    }

    private boolean areProficienciesValid(ArpgObjectStruct progressionArpg, String key) {

        if (!ArpgUtility.hasObject(progressionArpg, key))
            return false;

        ArpgObjectStruct proficienciesArpg = progressionArpg.getAsObject(key);

        for (String name : proficienciesArpg.keySet())
            if (!ArpgUtility.hasObject(proficienciesArpg, name)
                    || !isProficiencyValid(proficienciesArpg.getAsObject(name)))
                return false;

        return true;
    }

    private boolean isProficiencyValid(ArpgObjectStruct proficiencyArpg) {
        return ArpgUtility.hasNumber(proficiencyArpg, SaveSetting.PROGRESSION_ARPG_KEY_VALUE)
                && ArpgUtility.hasNumber(proficiencyArpg, SaveSetting.PROGRESSION_ARPG_KEY_PEAK)
                && ArpgUtility.hasNumber(proficiencyArpg, SaveSetting.PROGRESSION_ARPG_KEY_USED)
                && ArpgUtility.hasNumber(proficiencyArpg, SaveSetting.PROGRESSION_ARPG_KEY_SETTLED);
    }

    private boolean areValuesValid(ArpgObjectStruct progressionArpg, String key) {

        if (!ArpgUtility.hasArray(progressionArpg, key))
            return false;

        ArpgArrayStruct valuesArpg = progressionArpg.getAsArray(key);

        for (int i = 0; i < valuesArpg.size(); i++)
            if (!valuesArpg.get(i).isValue())
                return false;

        return true;
    }

    // Restore \\

    void restore(ArpgObjectStruct playerArpg, EntityInstance entityInstance) {

        ArpgObjectStruct progressionArpg = playerArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_PROGRESSION);

        progressionManager.restoreLevel(
                entityInstance,
                ArpgUtility.validateInt(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_LEVEL),
                progressionArpg.get(SaveSetting.PROGRESSION_ARPG_KEY_PROGRESS).getAsDouble(),
                ArpgUtility.validateInt(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_UNSPENT_POINTS));
        progressionManager.restoreMorality(
                entityInstance, ArpgUtility.validateFloat(progressionArpg, SaveSetting.PROGRESSION_ARPG_KEY_MORALITY));
        restoreAttributes(
                progressionArpg.getAsObject(SaveSetting.PROGRESSION_ARPG_KEY_ATTRIBUTES), entityInstance);
        restoreTrades(progressionArpg.getAsObject(SaveSetting.PROGRESSION_ARPG_KEY_TRADES), entityInstance);
        restoreSkills(progressionArpg.getAsObject(SaveSetting.PROGRESSION_ARPG_KEY_SKILLS), entityInstance);
        restoreDeeds(progressionArpg.getAsObject(SaveSetting.PROGRESSION_ARPG_KEY_DEEDS), entityInstance);
        restoreProfessions(progressionArpg, entityInstance);
    }

    private void restoreAttributes(ArpgObjectStruct attributesArpg, EntityInstance entityInstance) {
        for (String attributeName : attributesArpg.keySet())
            if (attributeManager.hasAttribute(attributeName))
                progressionManager.restoreAttribute(
                        entityInstance,
                        attributeManager.getAttributeIDFromAttributeName(attributeName),
                        attributesArpg.get(attributeName).getAsInt());
    }

    private void restoreTrades(ArpgObjectStruct tradesArpg, EntityInstance entityInstance) {
        for (String tradeName : tradesArpg.keySet()) {

            if (!tradeManager.hasTrade(tradeName))
                continue;

            ArpgObjectStruct tradeArpg = tradesArpg.getAsObject(tradeName);

            progressionManager.restoreTrade(
                    entityInstance,
                    tradeManager.getTradeIDFromTradeName(tradeName),
                    ArpgUtility.validateFloat(tradeArpg, SaveSetting.PROGRESSION_ARPG_KEY_VALUE),
                    ArpgUtility.validateFloat(tradeArpg, SaveSetting.PROGRESSION_ARPG_KEY_PEAK),
                    tradeArpg.get(SaveSetting.PROGRESSION_ARPG_KEY_USED).getAsDouble(),
                    tradeArpg.get(SaveSetting.PROGRESSION_ARPG_KEY_SETTLED).getAsDouble());
        }
    }

    private void restoreSkills(ArpgObjectStruct skillsArpg, EntityInstance entityInstance) {
        for (String skillName : skillsArpg.keySet()) {

            if (!skillManager.hasSkill(skillName))
                continue;

            ArpgObjectStruct skillArpg = skillsArpg.getAsObject(skillName);

            progressionManager.restoreSkill(
                    entityInstance,
                    skillManager.getSkillIDFromSkillName(skillName),
                    ArpgUtility.validateFloat(skillArpg, SaveSetting.PROGRESSION_ARPG_KEY_VALUE),
                    ArpgUtility.validateFloat(skillArpg, SaveSetting.PROGRESSION_ARPG_KEY_PEAK),
                    skillArpg.get(SaveSetting.PROGRESSION_ARPG_KEY_USED).getAsDouble(),
                    skillArpg.get(SaveSetting.PROGRESSION_ARPG_KEY_SETTLED).getAsDouble());
        }
    }

    private void restoreDeeds(ArpgObjectStruct deedsArpg, EntityInstance entityInstance) {
        for (String deedName : deedsArpg.keySet())
            if (deedManager.hasDeed(deedName))
                progressionManager.restoreDeed(
                        entityInstance,
                        deedManager.getDeedIDFromDeedName(deedName),
                        deedsArpg.get(deedName).getAsInt());
    }

    private void restoreProfessions(ArpgObjectStruct progressionArpg, EntityInstance entityInstance) {

        ArpgArrayStruct professionsArpg = progressionArpg.getAsArray(SaveSetting.PROGRESSION_ARPG_KEY_PROFESSIONS);
        ArpgElementStruct activeArpg = progressionArpg.get(SaveSetting.PROGRESSION_ARPG_KEY_PROFESSION);

        for (int i = 0; i < professionsArpg.size(); i++) {

            String professionName = professionsArpg.get(i).getAsString();

            if (professionManager.hasProfession(professionName))
                progressionManager.restoreProfession(
                        entityInstance,
                        professionManager.getProfessionIDFromProfessionName(professionName),
                        activeArpg != null && professionName.equals(activeArpg.getAsString()));
        }

        restoreGranted(progressionArpg.getAsArray(SaveSetting.PROGRESSION_ARPG_KEY_GRANTED), entityInstance);
        restoreHonors(
                progressionArpg.getAsArray(SaveSetting.PROGRESSION_ARPG_KEY_HONORS), entityInstance.getCareerHandle());
    }

    private void restoreGranted(ArpgArrayStruct grantedArpg, EntityInstance entityInstance) {
        for (int i = 0; i < grantedArpg.size(); i++)
            if (professionManager.hasProfession(grantedArpg.get(i).getAsString()))
                progressionManager.grantProfession(
                        entityInstance,
                        professionManager.getProfessionIDFromProfessionName(grantedArpg.get(i).getAsString()));
    }

    private static void restoreHonors(ArpgArrayStruct honorsArpg, CareerHandle careerHandle) {
        for (int i = 0; i < honorsArpg.size(); i++)
            careerHandle.addHonor(honorsArpg.get(i).getAsLong());
    }
}
