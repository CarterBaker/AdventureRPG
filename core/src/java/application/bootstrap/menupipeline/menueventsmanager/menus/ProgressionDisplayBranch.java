package application.bootstrap.menupipeline.menueventsmanager.menus;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.CareerHandle;
import application.bootstrap.entitypipeline.progression.ProgressionHandle;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.stat.StatHandle;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.tiermanager.TierManager;
import application.bootstrap.progressionpipeline.util.PowerUtility;
import application.bootstrap.progressionpipeline.util.ProficiencyUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

public class ProgressionDisplayBranch extends BranchPackage {

    /*
     * The one place progression is written for the screen, shared by the
     * inventory, the character page and the character creator. A stat reads by
     * its own format, a scaled stat written absolute at the level it is read
     * for, so a high-level sword shows the growth of every level it was forged
     * at. Experience reads as banked against needed, a profession by the title
     * its holder's gender gives it, morality and condition by a word, and a
     * trade or skill by its whole step. Each gear tier keeps one colour its
     * names are tinted with. getDisplayRevision() changes whenever anything
     * shown here might have, so a view redraws only then.
     */

    // Internal
    private ProgressionManager progressionManager;
    private StatManager statManager;
    private TierManager tierManager;
    private ProfessionManager professionManager;

    // Colors
    private MenuColorStruct[] tierID2Color;

    // Internal \\

    @Override
    protected void get() {

        this.progressionManager = get(ProgressionManager.class);
        this.statManager = get(StatManager.class);
        this.tierManager = get(TierManager.class);
        this.professionManager = get(ProfessionManager.class);
    }

    @Override
    protected void awake() {

        // Colors
        this.tierID2Color = new MenuColorStruct[tierManager.getTierIDCount()];

        for (short tierID = EngineSetting.REGISTRY_RESERVED_ID + 1; tierID < tierID2Color.length; tierID++)
            tierID2Color[tierID] = new MenuColorStruct(tierManager.getTierHandleFromTierID(tierID).getColor());
    }

    // Revision \\

    public int getDisplayRevision(EntityInstance entityInstance) {
        return entityInstance.getInventoryHandle().getRevision()
                + entityInstance.getProgressionHandle().getRevision()
                + entityInstance.getProficiencyHandle().getRevision()
                + entityInstance.getCareerHandle().getRevision();
    }

    // Stats \\

    public String formatStat(EntityInstance entityInstance, short statID) {
        return formatStatValue(statID, entityInstance.getStat(statID), entityInstance.getLevel());
    }

    public String formatStatValue(short statID, float value, int level) {

        StatHandle statHandle = statManager.getStatHandleFromStatID(statID);

        return switch (statHandle.getFormat()) {
            case PERCENT -> String.format(MenuSetting.PROGRESSION_FORMAT_PERCENT, value * EngineSetting.PERCENT_MAX);
            case DECIMAL -> String.format(MenuSetting.PROGRESSION_FORMAT_DECIMAL, value);
            case WHOLE -> statHandle.isScaled()
                    ? PowerUtility.formatAbsolute(value, level, MenuSetting.PROGRESSION_FORMAT_WHOLE)
                    : String.format(MenuSetting.PROGRESSION_FORMAT_WHOLE, value);
        };
    }

    public String formatItemStat(ItemInstance itemInstance, short statID) {
        return formatStatValue(
                statID,
                progressionManager.getItemStat(itemInstance, statID, itemInstance.getLevel()),
                itemInstance.getLevel());
    }

    // Experience \\

    public String formatExperience(EntityInstance entityInstance) {

        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();

        return String.format(
                MenuSetting.PROGRESSION_FORMAT_EXPERIENCE,
                progressionManager.getExperienceIntoLevel(entityInstance),
                progressionManager.getLevelExperience(progressionHandle.getLevel()));
    }

    // Profession \\

    public String formatProfession(EntityInstance entityInstance) {

        CareerHandle careerHandle = entityInstance.getCareerHandle();

        if (!careerHandle.hasActiveProfession())
            return MenuSetting.PROGRESSION_TEXT_NO_PROFESSION;

        return professionManager.getProfessionHandleFromProfessionID(careerHandle.getActiveProfessionID())
                .getTitle(entityInstance.getGenderID());
    }

    // Words \\

    public String resolveMoralityWord(EntityInstance entityInstance) {

        float shade = progressionManager.getMoralityShade(entityInstance);

        for (int i = 0; i < MenuSetting.PROGRESSION_MORALITY_THRESHOLDS.length; i++)
            if (shade < MenuSetting.PROGRESSION_MORALITY_THRESHOLDS[i])
                return MenuSetting.PROGRESSION_MORALITY_WORDS[i];

        return MenuSetting.PROGRESSION_MORALITY_WORDS[MenuSetting.PROGRESSION_MORALITY_WORDS.length - 1];
    }

    public String resolveConditionWord(float condition) {

        for (int i = 0; i < MenuSetting.PROGRESSION_CONDITION_THRESHOLDS.length; i++)
            if (condition >= MenuSetting.PROGRESSION_CONDITION_THRESHOLDS[i])
                return MenuSetting.PROGRESSION_CONDITION_WORDS[i];

        return MenuSetting.PROGRESSION_CONDITION_WORDS[MenuSetting.PROGRESSION_CONDITION_WORDS.length - 1];
    }

    public String formatStep(float value) {
        return String.valueOf(ProficiencyUtility.step(value));
    }

    // Tiers \\

    public MenuColorStruct getTierColor(short tierID) {
        return tierID == ProgressionSetting.TIER_NONE ? null : tierID2Color[tierID];
    }
}
