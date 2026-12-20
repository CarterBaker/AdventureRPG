package application.bootstrap.progressionpipeline.skillmanager;

import java.io.File;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.skill.SkillData;
import application.bootstrap.progressionpipeline.skill.SkillHandle;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SkillBuilder extends BuilderPackage {

    /*
     * Parses skill ARPG files and builds SkillHandle instances. Each file
     * lists its skills under a "skills" array, each named by its "name" field:
     * the "min" and "max" its value lies between, its "learn_rate", whether it
     * "decays", the share of each practice fed to the trades under "trades",
     * and the fraction each whole step adds while held to the stats under
     * "stats". Bootstrap-only.
     */

    // Internal
    private SkillManager skillManager;
    private TradeManager tradeManager;
    private StatManager statManager;

    // Internal \\

    @Override
    protected void get() {

        this.skillManager = get(SkillManager.class);
        this.tradeManager = get(TradeManager.class);
        this.statManager = get(StatManager.class);
    }

    // Build \\

    ObjectArrayList<SkillHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct skillArray = ArpgUtility.validateArray(rootArpg, ProgressionSetting.SKILL_KEY_SKILLS);
        ObjectArrayList<SkillHandle> skills = new ObjectArrayList<>();

        for (int i = 0; i < skillArray.size(); i++)
            skills.add(parseSkill(skillArray.get(i).getAsObject(), arpgFile));

        return skills;
    }

    // Parse \\

    private SkillHandle parseSkill(ArpgObjectStruct skillArpg, File arpgFile) {

        String skillName = ArpgUtility.validateString(skillArpg, ProgressionSetting.SKILL_KEY_NAME);
        String owner = "Skill '" + skillName + "' in " + arpgFile.getPath();
        short skillID = skillManager.registerSkillName(skillName);
        float min = ArpgUtility.getFloat(skillArpg, ProgressionSetting.SKILL_KEY_MIN,
                ProgressionSetting.PROFICIENCY_DEFAULT_MIN);
        float max = ArpgUtility.getFloat(skillArpg, ProgressionSetting.SKILL_KEY_MAX,
                ProgressionSetting.PROFICIENCY_DEFAULT_MAX);
        float learnRate = ArpgUtility.getFloat(skillArpg, ProgressionSetting.SKILL_KEY_LEARN_RATE,
                ProgressionSetting.PROFICIENCY_DEFAULT_LEARN_RATE);

        if (min > 0f || max < 0f || learnRate < 0f)
            throwException(owner + " needs a \"min\" of at most 0, a \"max\" of at least 0, "
                    + "and a \"learn_rate\" of at least 0.");

        SkillData skillData = new SkillData(
                skillName,
                skillID,
                ArpgUtility.getString(skillArpg, ProgressionSetting.SKILL_KEY_DISPLAY_NAME, skillName),
                ArpgUtility.getString(skillArpg, ProgressionSetting.SKILL_KEY_DESCRIPTION,
                ProgressionSetting.PROGRESSION_TEXT_NONE),
                min,
                max,
                learnRate,
                ArpgUtility.getBoolean(skillArpg, ProgressionSetting.SKILL_KEY_DECAYS, true),
                ProgressionArpgUtility.parseValueMap(
                        skillArpg, ProgressionSetting.SKILL_KEY_TRADES, tradeManager::getTradeIDFromTradeName, owner),
                ProgressionArpgUtility.parseValueMap(
                        skillArpg, ProgressionSetting.SKILL_KEY_STATS, statManager::getStatIDFromStatName, owner));

        SkillHandle skillHandle = create(SkillHandle.class);

        skillHandle.constructor(skillData);

        return skillHandle;
    }
}
