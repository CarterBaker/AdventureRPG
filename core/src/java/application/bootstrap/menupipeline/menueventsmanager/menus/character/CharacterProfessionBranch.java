package application.bootstrap.menupipeline.menueventsmanager.menus.character;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.CareerHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.progressionpipeline.profession.ProfessionHandle;
import application.bootstrap.progressionpipeline.profession.RequirementGroupStruct;
import application.bootstrap.progressionpipeline.profession.RequirementStruct;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.socialclassmanager.SocialClassManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

public class CharacterProfessionBranch extends BranchPackage {

    /*
     * Fills the sheet's Profession page, headed by the class the player is of. Every profession is listed by the
     * title the player's gender gives it, marked active, unlocked or locked,
     * with what it is about. A locked one lists what unlocks it — each way
     * when there is more than one — every requirement beside where the player
     * stands on it, in the met or unmet colour, read through
     * ProgressionManager so the page shows exactly what the check uses.
     * Choosing an unlocked profession takes it up.
     */

    // Internal
    private MenuManager menuManager;
    private ProfessionManager professionManager;
    private SocialClassManager socialClassManager;
    private ProgressionManager progressionManager;
    private CharacterBranch characterBranch;

    // Colors
    private MenuColorStruct metMenuColorStruct;
    private MenuColorStruct unmetMenuColorStruct;
    private MenuColorStruct activeMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.metMenuColorStruct = new MenuColorStruct(MenuSetting.CHARACTER_MET_COLOR);
        this.unmetMenuColorStruct = new MenuColorStruct(MenuSetting.CHARACTER_INEPT_COLOR);
        this.activeMenuColorStruct = new MenuColorStruct(MenuSetting.CHARACTER_TAB_ACTIVE_LABEL_COLOR);
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.socialClassManager = get(SocialClassManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.characterBranch = get(CharacterBranch.class);
    }

    // Populate \\

    void populate(CharacterSessionInstance characterSessionInstance) {

        populateSocialClass(characterSessionInstance);

        for (short professionID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                professionID < professionManager.getProfessionIDCount();
                professionID++) {

            ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionID(professionID);

            injectProfessionRow(characterSessionInstance, professionHandle);

            if (!characterSessionInstance.getPlayer().getCareerHandle().isUnlocked(professionID))
                populateRequirements(characterSessionInstance, professionHandle);
        }
    }

    private void populateSocialClass(CharacterSessionInstance characterSessionInstance) {

        short socialClassID = socialClassManager.resolveSocialClassID(characterSessionInstance.getPlayer());

        if (socialClassID != EngineSetting.REGISTRY_RESERVED_ID)
            characterBranch.injectValueRow(
                    characterSessionInstance,
                    MenuSetting.CHARACTER_TEXT_CLASS,
                    socialClassManager.getSocialClassHandleFromSocialClassID(socialClassID).getDisplayName(),
                    MenuSetting.CHARACTER_TEXT_NONE,
                    activeMenuColorStruct);
    }

    private void injectProfessionRow(
            CharacterSessionInstance characterSessionInstance,
            ProfessionHandle professionHandle) {

        EntityInstance playerEntityInstance = characterSessionInstance.getPlayer();
        CareerHandle careerHandle = playerEntityInstance.getCareerHandle();
        short professionID = professionHandle.getProfessionID();
        boolean active = careerHandle.getActiveProfessionID() == professionID;
        String state = active
                ? MenuSetting.CHARACTER_PROFESSION_ACTIVE
                : careerHandle.isUnlocked(professionID)
                        ? MenuSetting.CHARACTER_PROFESSION_UNLOCKED
                        : MenuSetting.CHARACTER_PROFESSION_LOCKED;

        menuManager.inject(
                characterSessionInstance.getSheetMenu(), MenuSetting.ENTRY_CHARACTER_OPTIONS,
                MenuSetting.MENU_CHARACTER_PROFESSION_ROW,
                row -> {
                    row.setActionArgOverride(professionHandle.getProfessionName());
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_NAME)
                            .setFontText(professionHandle.getTitle(playerEntityInstance.getGenderID()));
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_VALUE).setFontText(state);
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_NOTE)
                            .setFontText(professionHandle.getDescription());

                    if (active)
                        row.findChildById(
                                MenuSetting.ELEMENT_CHARACTER_ROW_VALUE).setColorOverride(activeMenuColorStruct);
                });
    }

    // Requirements \\

    private void populateRequirements(
            CharacterSessionInstance characterSessionInstance,
            ProfessionHandle professionHandle) {

        int groupCount = professionHandle.getRequirementGroupCount();

        for (int i = 0; i < groupCount; i++) {

            RequirementGroupStruct requirementGroupStruct = professionHandle.getRequirementGroup(i);

            if (groupCount > 1)
                characterBranch.injectValueRow(
                        characterSessionInstance,
                        String.format(MenuSetting.CHARACTER_FORMAT_WAY, i + 1),
                        MenuSetting.CHARACTER_TEXT_NONE,
                        MenuSetting.CHARACTER_TEXT_NONE,
                        null);

            for (int j = 0; j < requirementGroupStruct.size(); j++)
                injectRequirement(
                        characterSessionInstance, professionHandle.getProfessionID(), requirementGroupStruct.get(j));
        }
    }

    private void injectRequirement(
            CharacterSessionInstance characterSessionInstance,
            short professionID,
            RequirementStruct requirementStruct) {

        EntityInstance playerEntityInstance = characterSessionInstance.getPlayer();
        boolean met = progressionManager.isRequirementMet(playerEntityInstance, professionID, requirementStruct);

        characterBranch.injectValueRow(
                characterSessionInstance,
                progressionManager.describeRequirement(requirementStruct),
                toStandingText(playerEntityInstance, professionID, requirementStruct),
                MenuSetting.CHARACTER_TEXT_NONE,
                met ? metMenuColorStruct : unmetMenuColorStruct);
    }

    private String toStandingText(
            EntityInstance playerEntityInstance,
            short professionID,
            RequirementStruct requirementStruct) {
        return switch (requirementStruct.getKind()) {
            case PROFESSION, GRANTED ->
                    progressionManager.isRequirementMet(playerEntityInstance, professionID, requirementStruct)
                            ? MenuSetting.CHARACTER_TEXT_YES
                            : MenuSetting.CHARACTER_TEXT_NO;
            default -> String.valueOf(
                    (int) Math.floor(progressionManager.getRequirementValue(playerEntityInstance, requirementStruct)));
        };
    }

    // Switch \\

    public void switchProfession(String professionName, WindowInstance windowInstance) {

        CharacterSessionInstance characterSessionInstance = characterBranch.getSession(windowInstance);

        if (characterSessionInstance == null)
            return;

        EntityInstance playerEntityInstance = characterSessionInstance.getPlayer();
        ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionName(professionName);

        if (!progressionManager.switchProfession(playerEntityInstance, professionHandle.getProfessionID()))
            return;

        characterBranch.refresh(characterSessionInstance);
        characterBranch.setNotice(
                characterSessionInstance,
                String.format(
                        MenuSetting.CHARACTER_FORMAT_SWITCHED,
                        professionHandle.getTitle(playerEntityInstance.getGenderID())));
    }
}
