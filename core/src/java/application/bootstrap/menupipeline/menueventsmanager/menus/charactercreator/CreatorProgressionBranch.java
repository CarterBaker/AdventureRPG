package application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.ProgressionHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.attribute.AttributeHandle;
import application.bootstrap.progressionpipeline.attributemanager.AttributeManager;
import application.bootstrap.progressionpipeline.profession.ProfessionHandle;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

public class CreatorProgressionBranch extends BranchPackage {

    /*
     * Fills the creator's Attributes and Profession tabs and the attribute
     * list beside the preview. The creation points are staged into the
     * attributes with a minus and a plus, none rising past the creation cap,
     * and the list beside the preview shows every attribute as it will stand.
     * The Profession tab lists every profession a character may start out in,
     * by the title the character's gender gives it, and shows what the chosen
     * one lends. Nothing is spent until the character is created: apply() then
     * spends the staged points for good and takes up the chosen profession;
     * points left unstaged stay to be spent later.
     */

    // Internal
    private MenuManager menuManager;
    private AttributeManager attributeManager;
    private ProfessionManager professionManager;
    private StatManager statManager;
    private TradeManager tradeManager;
    private ProgressionManager progressionManager;
    private CharacterCreatorBranch characterCreatorBranch;

    // Colors
    private MenuColorStruct selectedMenuColorStruct;
    private MenuColorStruct selectedLabelMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.selectedMenuColorStruct = new MenuColorStruct(MenuSetting.CREATOR_TAB_ACTIVE_COLOR);
        this.selectedLabelMenuColorStruct = new MenuColorStruct(MenuSetting.CREATOR_TAB_ACTIVE_LABEL_COLOR);
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.attributeManager = get(AttributeManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.statManager = get(StatManager.class);
        this.tradeManager = get(TradeManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.characterCreatorBranch = get(CharacterCreatorBranch.class);
    }

    // Stats \\

    void populateStats(CreatorSessionInstance creatorSessionInstance) {

        ProgressionHandle progressionHandle = creatorSessionInstance.getPlayer().getProgressionHandle();

        menuManager.ejectAll(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_STATS);

        for (short attributeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                attributeID < attributeManager.getAttributeIDCount();
                attributeID++) {

            AttributeHandle attributeHandle = attributeManager.getAttributeHandleFromAttributeID(attributeID);
            String value = String.valueOf(
                    progressionHandle.getAttribute(attributeID) + progressionHandle.getStaged(attributeID));

            menuManager.inject(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_STATS,
                    MenuSetting.MENU_CREATOR_STAT_ROW, row -> {
                        row.findChildById(MenuSetting.ELEMENT_CREATOR_STAT_NAME)
                                .setFontText(attributeHandle.getDisplayName());
                        row.findChildById(MenuSetting.ELEMENT_CREATOR_STAT_VALUE).setFontText(value);
                    });
        }
    }

    // Attributes \\

    void populateAttributes(CreatorSessionInstance creatorSessionInstance) {

        ProgressionHandle progressionHandle = creatorSessionInstance.getPlayer().getProgressionHandle();

        characterCreatorBranch.injectSectionHeader(creatorSessionInstance, String.format(
                MenuSetting.CREATOR_FORMAT_POINTS,
                progressionHandle.getUnspentPoints() - progressionHandle.getStagedTotal(),
                ProgressionSetting.ATTRIBUTE_CREATION_MAX));

        for (short attributeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                attributeID < attributeManager.getAttributeIDCount();
                attributeID++)
            injectAttributeRow(creatorSessionInstance, attributeManager.getAttributeHandleFromAttributeID(attributeID));
    }

    private void injectAttributeRow(CreatorSessionInstance creatorSessionInstance, AttributeHandle attributeHandle) {

        ProgressionHandle progressionHandle = creatorSessionInstance.getPlayer().getProgressionHandle();
        short attributeID = attributeHandle.getAttributeID();
        String value = String.valueOf(progressionHandle.getAttribute(attributeID)
                + progressionHandle.getStaged(attributeID));

        menuManager.inject(
                creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_ATTRIBUTE_ROW,
                row -> {
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_LABEL)
                            .setFontText(attributeHandle.getDisplayName());
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_VALUE).setFontText(value);
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_PREVIOUS)
                            .setActionArgOverride(attributeHandle.getAttributeName());
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_NEXT)
                            .setActionArgOverride(attributeHandle.getAttributeName());
                });
    }

    public void raiseAttribute(String attributeName, WindowInstance windowInstance) {
        stage(attributeName, 1, windowInstance);
    }

    public void lowerAttribute(String attributeName, WindowInstance windowInstance) {
        stage(attributeName, -1, windowInstance);
    }

    private void stage(String attributeName, int points, WindowInstance windowInstance) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null
                || !progressionManager.stageCreationAttribute(
                        creatorSessionInstance.getPlayer(),
                        attributeManager.getAttributeIDFromAttributeName(attributeName),
                        points))
            return;

        characterCreatorBranch.refreshOptions(creatorSessionInstance);
        populateStats(creatorSessionInstance);
    }

    // Professions \\

    void populateProfessions(CreatorSessionInstance creatorSessionInstance) {

        EntityInstance playerEntityInstance = creatorSessionInstance.getPlayer();

        characterCreatorBranch.injectSectionHeader(creatorSessionInstance, MenuSetting.CREATOR_SECTION_PROFESSION);

        for (short professionID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                professionID < professionManager.getProfessionIDCount();
                professionID++) {

            ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionID(professionID);

            if (professionHandle.isStarting())
                injectProfessionRow(creatorSessionInstance, professionHandle, playerEntityInstance.getGenderID());
        }

        populateProfessionDetails(creatorSessionInstance, professionManager.getProfessionHandleFromProfessionID(
                creatorSessionInstance.getProfessionID()));
    }

    private void injectProfessionRow(
            CreatorSessionInstance creatorSessionInstance,
            ProfessionHandle professionHandle,
            short genderID) {
        menuManager.inject(
                creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_PROFESSION_ROW,
                button -> {
                    ElementInstance labelElementInstance =
                            button.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_LABEL);

                    button.setActionArgOverride(professionHandle.getProfessionName());
                    labelElementInstance.setFontText(professionHandle.getTitle(genderID));

                    if (professionHandle.getProfessionID() != creatorSessionInstance.getProfessionID())
                        return;

                    button.setColorOverride(selectedMenuColorStruct);
                    labelElementInstance.setColorOverride(selectedLabelMenuColorStruct);
                });
    }

    private void populateProfessionDetails(
            CreatorSessionInstance creatorSessionInstance,
            ProfessionHandle professionHandle) {

        characterCreatorBranch.injectSectionHeader(
                creatorSessionInstance, professionHandle.getTitle(creatorSessionInstance.getPlayer().getGenderID()));

        if (!professionHandle.getDescription().isEmpty())
            injectDetail(creatorSessionInstance, professionHandle.getDescription());

        ValueMapStruct statBonusesValueMapStruct = professionHandle.getStatBonuses();

        for (int i = 0; i < statBonusesValueMapStruct.size(); i++)
            injectDetail(creatorSessionInstance, String.format(
                    MenuSetting.CREATOR_FORMAT_STAT_BONUS,
                    statManager.getStatHandleFromStatID(statBonusesValueMapStruct.getID(i)).getDisplayName(),
                    statBonusesValueMapStruct.getValue(i) * EngineSetting.PERCENT_MAX));

        ValueMapStruct tradeLearningValueMapStruct = professionHandle.getTradeLearning();

        for (int i = 0; i < tradeLearningValueMapStruct.size(); i++)
            injectDetail(creatorSessionInstance, String.format(
                    MenuSetting.CREATOR_FORMAT_TRADE_LEARNING,
                    tradeManager.getTradeHandleFromTradeID(tradeLearningValueMapStruct.getID(i)).getDisplayName(),
                    tradeLearningValueMapStruct.getValue(i)));

        ValueMapStruct startingTradesValueMapStruct = professionHandle.getStartingTrades();

        for (int i = 0; i < startingTradesValueMapStruct.size(); i++)
            injectDetail(creatorSessionInstance, String.format(
                    MenuSetting.CREATOR_FORMAT_STARTING_TRADE,
                    tradeManager.getTradeHandleFromTradeID(startingTradesValueMapStruct.getID(i)).getDisplayName(),
                    startingTradesValueMapStruct.getValue(i)));
    }

    private void injectDetail(CreatorSessionInstance creatorSessionInstance, String text) {
        menuManager.inject(
                creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_DETAIL_LINE, line -> line.setFontText(text));
    }

    public void selectProfession(String professionName, WindowInstance windowInstance) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null)
            return;

        creatorSessionInstance.setProfessionID(professionManager.getProfessionIDFromProfessionName(professionName));
        characterCreatorBranch.refreshOptions(creatorSessionInstance);
    }

    short resolveDefaultProfession() {

        for (short professionID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                professionID < professionManager.getProfessionIDCount();
                professionID++)
            if (professionManager.getProfessionHandleFromProfessionID(professionID).isStarting())
                return professionID;

        return throwException("No profession is marked \"starting\" — a character needs one to start out in.");
    }

    // Apply \\

    void apply(CreatorSessionInstance creatorSessionInstance) {

        EntityInstance playerEntityInstance = creatorSessionInstance.getPlayer();

        progressionManager.confirmAttributes(playerEntityInstance);
        progressionManager.chooseProfession(playerEntityInstance, creatorSessionInstance.getProfessionID());
    }

    void clear(CreatorSessionInstance creatorSessionInstance) {
        progressionManager.clearStagedAttributes(creatorSessionInstance.getPlayer());
    }
}
