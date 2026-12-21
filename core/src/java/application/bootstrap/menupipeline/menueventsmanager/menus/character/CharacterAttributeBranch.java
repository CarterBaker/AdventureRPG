package application.bootstrap.menupipeline.menueventsmanager.menus.character;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.ProgressionHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menueventsmanager.menus.ProgressionDisplayBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.progressionpipeline.attribute.AttributeHandle;
import application.bootstrap.progressionpipeline.attributemanager.AttributeManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.stat.StatHandle;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

public class CharacterAttributeBranch extends BranchPackage {

    /*
     * Fills the sheet's Attributes page and spends attribute points. Each
     * attribute shows its value with a minus and a plus beside it that stage a
     * point out of or into it; staged points count for nothing yet, and the
     * page previews every stat as it would stand once they are spent next to
     * where it stands now. Confirm warns the first time that spent points are
     * permanent and spends them the second; Clear lets a staging go. Any
     * staging change disarms the warning, so nothing is spent by accident.
     */

    // Internal
    private MenuManager menuManager;
    private AttributeManager attributeManager;
    private StatManager statManager;
    private ProgressionManager progressionManager;
    private ProgressionDisplayBranch progressionDisplayBranch;
    private CharacterBranch characterBranch;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.attributeManager = get(AttributeManager.class);
        this.statManager = get(StatManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.progressionDisplayBranch = get(ProgressionDisplayBranch.class);
        this.characterBranch = get(CharacterBranch.class);
    }

    // Populate \\

    void populate(CharacterSessionInstance characterSessionInstance) {

        EntityInstance playerEntityInstance = characterSessionInstance.getPlayer();
        ProgressionHandle progressionHandle = playerEntityInstance.getProgressionHandle();
        int staged = progressionHandle.getStagedTotal();

        characterBranch.injectSectionHeader(characterSessionInstance, String.format(
                MenuSetting.CHARACTER_FORMAT_POINTS, progressionHandle.getUnspentPoints() - staged, staged));

        for (short attributeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                attributeID < attributeManager.getAttributeIDCount();
                attributeID++)
            injectAttributeRow(
            characterSessionInstance, attributeManager.getAttributeHandleFromAttributeID(attributeID));

        populatePreview(characterSessionInstance, staged > 0);
    }

    private void injectAttributeRow(
            CharacterSessionInstance characterSessionInstance,
            AttributeHandle attributeHandle) {

        ProgressionHandle progressionHandle = characterSessionInstance.getPlayer().getProgressionHandle();
        short attributeID = attributeHandle.getAttributeID();
        int staged = progressionHandle.getStaged(attributeID);
        String value = staged > 0
                ? String.format(
                        MenuSetting.CHARACTER_FORMAT_STAGED,
                        progressionHandle.getAttribute(attributeID), staged)
                : String.valueOf(progressionHandle.getAttribute(attributeID));

        menuManager.inject(
                characterSessionInstance.getSheetMenu(), MenuSetting.ENTRY_CHARACTER_OPTIONS,
                MenuSetting.MENU_CHARACTER_ATTRIBUTE_ROW,
                row -> {
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_NAME)
                            .setFontText(attributeHandle.getDisplayName());
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_VALUE).setFontText(value);
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_NOTE)
                            .setFontText(attributeHandle.getDescription());
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_LOWER)
                            .setActionArgOverride(attributeHandle.getAttributeName());
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_RAISE)
                            .setActionArgOverride(attributeHandle.getAttributeName());
                });
    }

    private void populatePreview(CharacterSessionInstance characterSessionInstance, boolean staged) {

        EntityInstance playerEntityInstance = characterSessionInstance.getPlayer();
        float[] preview = characterSessionInstance.getPreview();

        characterBranch.injectSectionHeader(characterSessionInstance, MenuSetting.CHARACTER_SECTION_STATS);

        if (staged)
            progressionManager.previewStats(playerEntityInstance, preview);

        for (short statID = EngineSetting.REGISTRY_RESERVED_ID + 1; statID < statManager.getStatIDCount(); statID++) {

            StatHandle statHandle = statManager.getStatHandleFromStatID(statID);

            if (!statHandle.isShown())
                continue;

            String current = progressionDisplayBranch.formatStat(playerEntityInstance, statID);
            String value =
                    staged
                            ? String.format(
                                    MenuSetting.CHARACTER_FORMAT_PREVIEW, current,
                                    progressionDisplayBranch.formatStatValue(
                                            statID, preview[statID], playerEntityInstance.getLevel()))
                            : current;

            characterBranch.injectValueRow(
                    characterSessionInstance, statHandle.getDisplayName(), value, MenuSetting.CHARACTER_TEXT_NONE,
                    null);
        }
    }

    // Stage \\

    public void raiseAttribute(String attributeName, WindowInstance windowInstance) {
        stage(attributeName, 1, windowInstance);
    }

    public void lowerAttribute(String attributeName, WindowInstance windowInstance) {
        stage(attributeName, -1, windowInstance);
    }

    private void stage(String attributeName, int points, WindowInstance windowInstance) {

        CharacterSessionInstance characterSessionInstance = characterBranch.getSession(windowInstance);

        if (characterSessionInstance == null
                || !progressionManager.stageAttribute(
                        characterSessionInstance.getPlayer(),
                        attributeManager.getAttributeIDFromAttributeName(attributeName),
                        points))
            return;

        characterSessionInstance.setConfirmArmed(false);
        characterBranch.refresh(characterSessionInstance);
    }

    // Confirm \\

    public void confirmAttributes(WindowInstance windowInstance) {

        CharacterSessionInstance characterSessionInstance = characterBranch.getSession(windowInstance);

        if (characterSessionInstance == null)
            return;

        if (characterSessionInstance.getPlayer().getProgressionHandle().getStagedTotal() == 0) {
            characterBranch.setNotice(characterSessionInstance, MenuSetting.CHARACTER_TEXT_NOTHING_STAGED);
            return;
        }

        if (!characterSessionInstance.isConfirmArmed()) {
            characterSessionInstance.setConfirmArmed(true);
            characterBranch.setNotice(characterSessionInstance, MenuSetting.CHARACTER_TEXT_CONFIRM_WARNING);
            return;
        }

        characterSessionInstance.setConfirmArmed(false);
        progressionManager.confirmAttributes(characterSessionInstance.getPlayer());
        characterBranch.refresh(characterSessionInstance);
        characterBranch.setNotice(characterSessionInstance, MenuSetting.CHARACTER_TEXT_CONFIRMED);
    }

    public void clearAttributes(WindowInstance windowInstance) {

        CharacterSessionInstance characterSessionInstance = characterBranch.getSession(windowInstance);

        if (characterSessionInstance == null)
            return;

        characterSessionInstance.setConfirmArmed(false);
        progressionManager.clearStagedAttributes(characterSessionInstance.getPlayer());
        characterBranch.refresh(characterSessionInstance);
    }
}
