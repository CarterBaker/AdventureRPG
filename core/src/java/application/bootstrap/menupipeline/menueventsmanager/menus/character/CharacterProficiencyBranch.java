package application.bootstrap.menupipeline.menueventsmanager.menus.character;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.ProficiencyHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menueventsmanager.menus.ProgressionDisplayBranch;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.skill.SkillHandle;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.trade.TradeHandle;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProficiencyStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

public class CharacterProficiencyBranch extends BranchPackage {

    /*
     * Fills the sheet's Trades and Skills pages. Trades are listed under their
     * groups in the order they are defined, each at its whole step, with the
     * peak it once reached while it lies below it, so a craft gone rusty shows
     * how far it can quickly come back. Skills show their own step and the
     * effective step the trades they feed lift them to. Anything below zero —
     * ineptitude — is named in the warning colour.
     */

    // Internal
    private TradeManager tradeManager;
    private SkillManager skillManager;
    private ProgressionManager progressionManager;
    private ProgressionDisplayBranch progressionDisplayBranch;
    private CharacterBranch characterBranch;

    // Colors
    private MenuColorStruct ineptMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.ineptMenuColorStruct = new MenuColorStruct(MenuSetting.CHARACTER_INEPT_COLOR);
    }

    @Override
    protected void get() {

        this.tradeManager = get(TradeManager.class);
        this.skillManager = get(SkillManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.progressionDisplayBranch = get(ProgressionDisplayBranch.class);
        this.characterBranch = get(CharacterBranch.class);
    }

    // Trades \\

    void populateTrades(CharacterSessionInstance characterSessionInstance) {

        ProficiencyHandle proficiencyHandle = characterSessionInstance.getPlayer().getProficiencyHandle();
        String group = null;

        for (short tradeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                tradeID < tradeManager.getTradeIDCount();
                tradeID++) {

            TradeHandle tradeHandle = tradeManager.getTradeHandleFromTradeID(tradeID);
            ProficiencyStruct tradeProficiencyStruct = proficiencyHandle.getTrade(tradeID);

            if (!tradeHandle.getGroup().equals(group)) {
                group = tradeHandle.getGroup();
                characterBranch.injectSectionHeader(characterSessionInstance, group);
            }

            characterBranch.injectValueRow(
                    characterSessionInstance,
                    tradeHandle.getDisplayName(),
                    progressionDisplayBranch.formatStep(tradeProficiencyStruct.getValue()),
                    resolvePeakNote(tradeProficiencyStruct),
                    tradeProficiencyStruct.getValue() < 0f ? ineptMenuColorStruct : null);
        }
    }

    private String resolvePeakNote(ProficiencyStruct proficiencyStruct) {

        if (proficiencyStruct.getValue() >= proficiencyStruct.getPeak())
            return MenuSetting.CHARACTER_TEXT_NONE;

        return String.format(
                MenuSetting.CHARACTER_FORMAT_PEAK, progressionDisplayBranch.formatStep(proficiencyStruct.getPeak()));
    }

    // Skills \\

    void populateSkills(CharacterSessionInstance characterSessionInstance) {

        EntityInstance playerEntityInstance = characterSessionInstance.getPlayer();
        ProficiencyHandle proficiencyHandle = playerEntityInstance.getProficiencyHandle();

        characterBranch.injectSectionHeader(characterSessionInstance, MenuSetting.CHARACTER_SECTION_SKILLS);

        for (short skillID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                skillID < skillManager.getSkillIDCount();
                skillID++) {

            SkillHandle skillHandle = skillManager.getSkillHandleFromSkillID(skillID);
            ProficiencyStruct skillProficiencyStruct = proficiencyHandle.getSkill(skillID);

            characterBranch.injectValueRow(
                    characterSessionInstance, skillHandle.getDisplayName(),
                    progressionDisplayBranch.formatStep(skillProficiencyStruct.getValue()),
                    String.format(
                            MenuSetting.CHARACTER_FORMAT_EFFECTIVE,
                            progressionDisplayBranch.formatStep(
                                    progressionManager.getEffectiveSkill(playerEntityInstance, skillID))),
                    skillProficiencyStruct.getValue() < 0f ? ineptMenuColorStruct : null);
        }
    }
}
