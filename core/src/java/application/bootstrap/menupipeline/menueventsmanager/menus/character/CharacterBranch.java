package application.bootstrap.menupipeline.menueventsmanager.menus.character;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.ProgressionDisplayBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;

public class CharacterBranch extends BranchPackage {

    /*
     * Runs the character sheet the inventory's Character button opens over it.
     * The sheet sums up who the player is — level, experience, profession,
     * gender, morality and the points it has to spend — and shows one
     * CharacterTab at a time; this branch owns the tabs and the summary and
     * clears the page, and the section branches fill it. The sheet redraws
     * only once the character or its progress through its level moves, or a
     * page asks for it. While open it covers the inventory, which neither
     * shows nor draws beneath it; Back, Pause or the inventory key close it
     * and uncover the inventory, and closing lets any staged points go
     * unspent.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private PlayerManager playerManager;
    private ProgressionManager progressionManager;
    private StatManager statManager;
    private GenderManager genderManager;
    private InventoryBranch inventoryBranch;
    private ProgressionDisplayBranch progressionDisplayBranch;
    private CharacterAttributeBranch characterAttributeBranch;
    private CharacterProficiencyBranch characterProficiencyBranch;
    private CharacterProfessionBranch characterProfessionBranch;

    // Colors
    private MenuColorStruct activeTabMenuColorStruct;
    private MenuColorStruct activeTabLabelMenuColorStruct;

    // State
    private CharacterSessionInstance characterSessionInstance;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.activeTabMenuColorStruct = new MenuColorStruct(MenuSetting.CHARACTER_TAB_ACTIVE_COLOR);
        this.activeTabLabelMenuColorStruct = new MenuColorStruct(MenuSetting.CHARACTER_TAB_ACTIVE_LABEL_COLOR);
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.statManager = get(StatManager.class);
        this.genderManager = get(GenderManager.class);
        this.inventoryBranch = get(InventoryBranch.class);
        this.progressionDisplayBranch = get(ProgressionDisplayBranch.class);
        this.characterAttributeBranch = get(CharacterAttributeBranch.class);
        this.characterProficiencyBranch = get(CharacterProficiencyBranch.class);
        this.characterProfessionBranch = get(CharacterProfessionBranch.class);
    }

    @Override
    protected void update() {

        if (characterSessionInstance == null)
            return;

        WindowInstance windowInstance = characterSessionInstance.getWindow();

        if (inventoryBranch.getSession() == null
                || inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)
                || inputManager.bindingClicked(KeyBindings.INVENTORY, windowInstance)) {
            closeMenu(windowInstance);
            return;
        }

        EntityInstance playerEntityInstance = characterSessionInstance.getPlayer();
        int revision = progressionDisplayBranch.getDisplayRevision(playerEntityInstance);
        double progress = playerEntityInstance.getProgressionHandle().getProgress();

        if (revision != characterSessionInstance.getShownRevision()
                || progress != characterSessionInstance.getShownProgress())
            refresh(characterSessionInstance);
    }

    // Open / Close \\

    public void openMenu(WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();

        if (characterSessionInstance != null || !playerManager.hasPlayerForWindow(windowID))
            return;

        inventoryBranch.setCovered(true);

        this.characterSessionInstance = create(CharacterSessionInstance.class);

        characterSessionInstance.constructor(
                menuManager.openMenu(MenuSetting.MENU_CHARACTER, windowInstance),
                playerManager.getPlayerForWindow(windowID),
                statManager.getStatIDCount());
    }

    public void closeMenu(WindowInstance windowInstance) {

        if (characterSessionInstance == null)
            return;

        progressionManager.clearStagedAttributes(characterSessionInstance.getPlayer());
        menuManager.closeMenu(characterSessionInstance.getSheetMenu());
        inventoryBranch.setCovered(false);

        this.characterSessionInstance = null;
    }

    // Tabs \\

    public void selectTab(String tabName, WindowInstance windowInstance) {

        CharacterTab tab = CharacterTab.valueOf(tabName);

        if (characterSessionInstance == null || characterSessionInstance.getActiveTab() == tab)
            return;

        characterSessionInstance.setActiveTab(tab);
        characterSessionInstance.setConfirmArmed(false);
        characterSessionInstance.getSheetMenu().getEntryPoint(MenuSetting.ENTRY_CHARACTER_OPTIONS).setScrollY(0f);
        refresh(characterSessionInstance);
    }

    private void populateTabs(CharacterSessionInstance characterSessionInstance) {

        menuManager.ejectAll(characterSessionInstance.getSheetMenu(), MenuSetting.ENTRY_CHARACTER_TABS);

        for (CharacterTab tab : CharacterTab.VALUES)
            menuManager.inject(characterSessionInstance.getSheetMenu(), MenuSetting.ENTRY_CHARACTER_TABS,
                    MenuSetting.MENU_CHARACTER_TAB, button -> {
                        ElementInstance labelElementInstance =
                                button.findChildById(MenuSetting.ELEMENT_CHARACTER_TAB_LABEL);

                        button.setActionArgOverride(tab.name());
                        labelElementInstance.setFontText(tab.getTitle());

                        if (tab != characterSessionInstance.getActiveTab())
                            return;

                        button.setColorOverride(activeTabMenuColorStruct);
                        labelElementInstance.setColorOverride(activeTabLabelMenuColorStruct);
                    });
    }

    // Refresh \\

    void refresh(CharacterSessionInstance characterSessionInstance) {

        MenuInstance menuInstance = characterSessionInstance.getSheetMenu();
        EntityInstance playerEntityInstance = characterSessionInstance.getPlayer();

        characterSessionInstance.setShownRevision(progressionDisplayBranch.getDisplayRevision(playerEntityInstance));
        characterSessionInstance.setShownProgress(playerEntityInstance.getProgressionHandle().getProgress());

        populateTabs(characterSessionInstance);
        populateSummary(characterSessionInstance);
        menuManager.ejectAll(menuInstance, MenuSetting.ENTRY_CHARACTER_OPTIONS);
        setNotice(characterSessionInstance, MenuSetting.CHARACTER_TEXT_NONE);

        switch (characterSessionInstance.getActiveTab()) {
            case ATTRIBUTES -> characterAttributeBranch.populate(characterSessionInstance);
            case TRADES -> characterProficiencyBranch.populateTrades(characterSessionInstance);
            case SKILLS -> characterProficiencyBranch.populateSkills(characterSessionInstance);
            case PROFESSION -> characterProfessionBranch.populate(characterSessionInstance);
        }
    }

    private void populateSummary(CharacterSessionInstance characterSessionInstance) {

        MenuInstance menuInstance = characterSessionInstance.getSheetMenu();
        EntityInstance playerEntityInstance = characterSessionInstance.getPlayer();

        menuManager.ejectAll(menuInstance, MenuSetting.ENTRY_CHARACTER_SUMMARY);

        injectSummaryRow(
                menuInstance, MenuSetting.CHARACTER_SUMMARY_LEVEL, String.valueOf(playerEntityInstance.getLevel()));
        injectSummaryRow(menuInstance, MenuSetting.CHARACTER_SUMMARY_EXPERIENCE,
                progressionDisplayBranch.formatExperience(playerEntityInstance));
        injectSummaryRow(menuInstance, MenuSetting.CHARACTER_SUMMARY_PROFESSION,
                progressionDisplayBranch.formatProfession(playerEntityInstance));
        injectSummaryRow(menuInstance, MenuSetting.CHARACTER_SUMMARY_GENDER,
                genderManager.getGenderHandleFromGenderID(playerEntityInstance.getGenderID()).getDisplayName());
        injectSummaryRow(menuInstance, MenuSetting.CHARACTER_SUMMARY_MORALITY,
                progressionDisplayBranch.resolveMoralityWord(playerEntityInstance));
        injectSummaryRow(menuInstance, MenuSetting.CHARACTER_SUMMARY_POINTS,
                String.valueOf(playerEntityInstance.getProgressionHandle().getUnspentPoints()));
    }

    private void injectSummaryRow(MenuInstance menuInstance, String name, String value) {
        menuManager.inject(
                menuInstance, MenuSetting.ENTRY_CHARACTER_SUMMARY, MenuSetting.MENU_CHARACTER_SUMMARY_ROW,
                row -> {
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_NAME).setFontText(name);
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_VALUE).setFontText(value);
                });
    }

    // Page \\

    void injectSectionHeader(CharacterSessionInstance characterSessionInstance, String title) {
        menuManager.inject(
                characterSessionInstance.getSheetMenu(), MenuSetting.ENTRY_CHARACTER_OPTIONS,
                MenuSetting.MENU_CHARACTER_SECTION_HEADER,
                header -> header.setFontText(title));
    }

    void injectValueRow(
            CharacterSessionInstance characterSessionInstance,
            String name,
            String value,
            String note,
            MenuColorStruct menuColorStruct) {
        menuManager.inject(characterSessionInstance.getSheetMenu(), MenuSetting.ENTRY_CHARACTER_OPTIONS,
                MenuSetting.MENU_CHARACTER_VALUE_ROW, row -> {
                    ElementInstance nameLabelElementInstance =
                            row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_NAME);

                    nameLabelElementInstance.setFontText(name);
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_VALUE).setFontText(value);
                    row.findChildById(MenuSetting.ELEMENT_CHARACTER_ROW_NOTE).setFontText(note);

                    if (menuColorStruct != null)
                        nameLabelElementInstance.setColorOverride(menuColorStruct);
                });
    }

    void setNotice(CharacterSessionInstance characterSessionInstance, String text) {
        characterSessionInstance.getSheetMenu().getEntryPoint(MenuSetting.ENTRY_CHARACTER_NOTICE).setFontText(text);
    }

    // Accessible \\

    public CharacterSessionInstance getSession(WindowInstance windowInstance) {
        return characterSessionInstance != null && characterSessionInstance.getWindow() == windowInstance
                ? characterSessionInstance
                : null;
    }
}
