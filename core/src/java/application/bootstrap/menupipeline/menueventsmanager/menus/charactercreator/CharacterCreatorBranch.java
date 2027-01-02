package application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator;

import application.bootstrap.entitypipeline.appearance.AppearanceViewStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.MainMenuBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;
import engine.input.Keys;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterCreatorBranch extends BranchPackage {

    /*
     * Runs the character creator a main menu's New Game opens. Opening hides
     * that menu, streams the play world through MainMenuBranch, rolls a fresh
     * character through SaveManager, and turns the window's player into the
     * creator's live preview; Back returns to the menu and its own world,
     * Create names the character, spends its staged creation points, takes up
     * its chosen profession and begins play; backing out lets the staging go.
     * The option list shows one tab at a time: who the character is, its
     * attributes, then the race's own look tabs, laid out by its appearance.
     * This branch owns the tabs and clears the list, and the section
     * branches fill it; a race changed lists its own tabs again. A tab opened
     * and a value changed move the preview's camera in on what they shape,
     * and the person drags the character round and over. Enter
     * creates and Escape backs out.
     */

    // Internal
    private MenuManager menuManager;
    private SaveManager saveManager;
    private PlayerManager playerManager;
    private InputManager inputManager;
    private CreatorNameBranch creatorNameBranch;
    private CreatorAppearanceBranch creatorAppearanceBranch;
    private CreatorBodyBranch creatorBodyBranch;
    private CreatorProgressionBranch creatorProgressionBranch;
    private CreatorOriginBranch creatorOriginBranch;
    private MainMenuBranch mainMenuBranch;

    // Colors
    private MenuColorStruct activeTabMenuColorStruct;
    private MenuColorStruct activeTabLabelMenuColorStruct;

    // Per-window
    private Int2ObjectOpenHashMap<CreatorSessionInstance> windowID2Session;

    // Scratch
    private ObjectArrayList<CreatorSessionInstance> pendingConfirms;
    private ObjectArrayList<CreatorSessionInstance> pendingCloses;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.activeTabMenuColorStruct = new MenuColorStruct(MenuSetting.CREATOR_TAB_ACTIVE_COLOR);
        this.activeTabLabelMenuColorStruct = new MenuColorStruct(MenuSetting.CREATOR_TAB_ACTIVE_LABEL_COLOR);

        // Per-window
        this.windowID2Session = new Int2ObjectOpenHashMap<>();

        // Scratch
        this.pendingConfirms = new ObjectArrayList<>();
        this.pendingCloses = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.saveManager = get(SaveManager.class);
        this.playerManager = get(PlayerManager.class);
        this.inputManager = get(InputManager.class);
        this.creatorNameBranch = get(CreatorNameBranch.class);
        this.creatorAppearanceBranch = get(CreatorAppearanceBranch.class);
        this.creatorBodyBranch = get(CreatorBodyBranch.class);
        this.creatorProgressionBranch = get(CreatorProgressionBranch.class);
        this.creatorOriginBranch = get(CreatorOriginBranch.class);
        this.mainMenuBranch = get(MainMenuBranch.class);
    }

    @Override
    protected void update() {

        if (windowID2Session.isEmpty())
            return;

        for (CreatorSessionInstance creatorSessionInstance : windowID2Session.values())
            updateKeyboard(creatorSessionInstance);

        for (int i = 0; i < pendingConfirms.size(); i++)
            confirmCharacter(pendingConfirms.get(i).getWindow());

        for (int i = 0; i < pendingCloses.size(); i++)
            closeMenu(pendingCloses.get(i).getWindow());

        pendingConfirms.clear();
        pendingCloses.clear();
    }

    // Open / Close \\

    public void openMenu(MenuInstance parentMenuInstance, WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();

        if (windowID2Session.containsKey(windowID))
            return;

        parentMenuInstance.hide();
        mainMenuBranch.streamPlayWorld();
        saveManager.newCharacter(windowInstance);
        playerManager.beginCharacterPreview(windowID);

        CreatorSessionInstance creatorSessionInstance = create(CreatorSessionInstance.class);

        creatorSessionInstance.constructor(
                menuManager.openMenu(MenuSetting.MENU_CREATOR, windowInstance),
                parentMenuInstance,
                playerManager.getPlayerForWindow(windowID),
                creatorProgressionBranch.resolveDefaultProfession(),
                saveManager.getDefaultCharacterName());

        windowID2Session.put(windowID, creatorSessionInstance);

        creatorOriginBranch.collectOrigins(creatorSessionInstance);
        creatorProgressionBranch.populateStats(creatorSessionInstance);
        creatorNameBranch.refreshName(creatorSessionInstance);
        showTab(creatorSessionInstance, CreatorTab.BACKGROUND, 0);
    }

    public void closeMenu(WindowInstance windowInstance) {

        CreatorSessionInstance creatorSessionInstance = windowID2Session.remove(windowInstance.getWindowID());

        if (creatorSessionInstance == null)
            return;

        creatorProgressionBranch.clear(creatorSessionInstance);
        menuManager.closeMenu(creatorSessionInstance.getCreatorMenu());
        playerManager.endCharacterPreview(windowInstance.getWindowID());
        mainMenuBranch.streamMenuWorld();
        creatorSessionInstance.getParentMenu().show();
    }

    // Create \\

    public void confirmCharacter(WindowInstance windowInstance) {

        CreatorSessionInstance creatorSessionInstance = getSession(windowInstance);

        if (creatorSessionInstance == null)
            return;

        String characterName = creatorNameBranch.resolveName(creatorSessionInstance);

        if (characterName.isEmpty()) {
            creatorNameBranch.showStatus(creatorSessionInstance, MenuSetting.CREATOR_STATUS_NAME_EMPTY);
            return;
        }

        if (!saveManager.createCharacter(windowInstance, characterName)) {
            creatorNameBranch.showStatus(creatorSessionInstance, MenuSetting.CREATOR_STATUS_NAME_TAKEN);
            return;
        }

        creatorProgressionBranch.apply(creatorSessionInstance);
        creatorOriginBranch.arrive(creatorSessionInstance);
        windowID2Session.remove(windowInstance.getWindowID());
        playerManager.endCharacterPreview(windowInstance.getWindowID());
        playerManager.holdFirstPerson(windowInstance.getWindowID());
        menuManager.closeMenu(creatorSessionInstance.getCreatorMenu());
        mainMenuBranch.closeMenu(creatorSessionInstance.getParentMenu());
    }

    public void randomizeCharacter(WindowInstance windowInstance) {

        CreatorSessionInstance creatorSessionInstance = getSession(windowInstance);

        if (creatorSessionInstance == null)
            return;

        creatorAppearanceBranch.randomizeAppearance(creatorSessionInstance.getPlayer());
        creatorBodyBranch.randomizeBody(creatorSessionInstance.getPlayer());
        refreshOptions(creatorSessionInstance);
        creatorProgressionBranch.populateStats(creatorSessionInstance);
    }

    // Preview \\

    public void rotatePreview(WindowInstance windowInstance) {

        if (getSession(windowInstance) == null)
            return;

        Input rawInput = inputManager.getRawInput(windowInstance);

        playerManager.rotateCharacterPreview(
                windowInstance.getWindowID(),
                rawInput.getDeltaX() * MenuSetting.CREATOR_ROTATE_DEGREES_PER_PIXEL,
                rawInput.getDeltaY() * MenuSetting.CREATOR_TILT_DEGREES_PER_PIXEL);
    }

    // Tabs \\

    public void selectTab(String argument, WindowInstance windowInstance) {

        CreatorSessionInstance creatorSessionInstance = getSession(windowInstance);
        String[] parts = argument.split(MenuSetting.CREATOR_ARGUMENT_SEPARATOR);
        CreatorTab tab = CreatorTab.valueOf(parts[0]);
        int lookTabIndex = Integer.parseInt(parts[1]);

        if (creatorSessionInstance == null
                || creatorSessionInstance.getActiveTab() == tab
                && creatorSessionInstance.getLookTabIndex() == lookTabIndex)
            return;

        showTab(creatorSessionInstance, tab, lookTabIndex);
    }

    public void refreshTabs(CreatorSessionInstance creatorSessionInstance) {
        showTab(creatorSessionInstance, creatorSessionInstance.getActiveTab(), Math.min(
                creatorSessionInstance.getLookTabIndex(),
                creatorAppearanceBranch.getLookTabCount(creatorSessionInstance.getPlayer()) - 1));
    }

    private void showTab(CreatorSessionInstance creatorSessionInstance, CreatorTab tab, int lookTabIndex) {

        creatorSessionInstance.setActiveTab(tab);
        creatorSessionInstance.setLookTabIndex(lookTabIndex);
        showView(creatorSessionInstance, tab == CreatorTab.LOOK
                ? creatorAppearanceBranch.getLookTabView(creatorSessionInstance.getPlayer(), lookTabIndex)
                : null);

        populateTabs(creatorSessionInstance);
        refreshOptions(creatorSessionInstance);

        creatorSessionInstance.getCreatorMenu().getEntryPoint(MenuSetting.ENTRY_CREATOR_OPTIONS).setScrollY(0f);
    }

    private void populateTabs(CreatorSessionInstance creatorSessionInstance) {

        clearEntryPoint(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_TABS);

        for (CreatorTab tab : CreatorTab.VALUES)
            if (tab != CreatorTab.LOOK)
                injectTab(creatorSessionInstance, tab, 0, tab.getTitle());

        for (int i = 0; i < creatorAppearanceBranch.getLookTabCount(creatorSessionInstance.getPlayer()); i++)
            injectTab(
                    creatorSessionInstance, CreatorTab.LOOK, i,
                    creatorAppearanceBranch.getLookTabTitle(creatorSessionInstance.getPlayer(), i));
    }

    private void injectTab(
            CreatorSessionInstance creatorSessionInstance,
            CreatorTab tab,
            int lookTabIndex,
            String title) {

        boolean active =
                tab == creatorSessionInstance.getActiveTab()
                && lookTabIndex == creatorSessionInstance.getLookTabIndex();

        menuManager.inject(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_TABS,
                MenuSetting.MENU_CREATOR_TAB, button -> {
                    ElementInstance labelElementInstance =
                            button.findChildById(MenuSetting.ELEMENT_CREATOR_TAB_LABEL);

                    button.setActionArgOverride(tab.name() + MenuSetting.CREATOR_ARGUMENT_SEPARATOR + lookTabIndex);
                    labelElementInstance.setFontText(title);

                    if (!active)
                        return;

                    button.setColorOverride(activeTabMenuColorStruct);
                    labelElementInstance.setColorOverride(activeTabLabelMenuColorStruct);
                });
    }

    // View \\

    private void showView(CreatorSessionInstance creatorSessionInstance, AppearanceViewStruct appearanceViewStruct) {

        int windowID = creatorSessionInstance.getWindow().getWindowID();

        creatorSessionInstance.changeView(appearanceViewStruct);
        playerManager.focusCharacterPreview(
                windowID, appearanceViewStruct != null ? appearanceViewStruct.getBones() : null);
        playerManager.faceCharacterPreview(
                windowID, appearanceViewStruct != null ? appearanceViewStruct.getSide() : 0f);
    }

    public void showChange(
            CreatorSessionInstance creatorSessionInstance,
            AppearanceViewStruct appearanceViewStruct) {

        if (appearanceViewStruct == null)
            return;

        int windowID = creatorSessionInstance.getWindow().getWindowID();

        playerManager.focusCharacterPreview(windowID, appearanceViewStruct.getBones());

        if (appearanceViewStruct.isTurned() && creatorSessionInstance.changeView(appearanceViewStruct))
            playerManager.faceCharacterPreview(windowID, appearanceViewStruct.getSide());
    }

    // Options \\

    public void refreshOptions(CreatorSessionInstance creatorSessionInstance) {

        clearEntryPoint(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS);

        switch (creatorSessionInstance.getActiveTab()) {
            case BACKGROUND -> populateBackground(creatorSessionInstance);
            case ATTRIBUTES -> creatorProgressionBranch.populateAttributes(creatorSessionInstance);
            case LOOK -> creatorAppearanceBranch.populateLook(creatorSessionInstance);
        }
    }

    private void populateBackground(CreatorSessionInstance creatorSessionInstance) {

        injectSectionHeader(creatorSessionInstance, MenuSetting.CREATOR_SECTION_BEING);
        creatorBodyBranch.injectGenderRow(creatorSessionInstance);
        creatorBodyBranch.injectRaceRow(creatorSessionInstance);
        creatorOriginBranch.populateOrigin(creatorSessionInstance);
        creatorProgressionBranch.populateProfessions(creatorSessionInstance);
    }

    public void injectSectionHeader(CreatorSessionInstance creatorSessionInstance, String title) {
        menuManager.inject(
                creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_SECTION_HEADER,
                header -> header.setFontText(title));
    }

    public void injectDetail(CreatorSessionInstance creatorSessionInstance, String text) {
        menuManager.inject(
                creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_DETAIL_LINE, line -> line.setFontText(text));
    }

    private void clearEntryPoint(MenuInstance menuInstance, int entryPoint) {

        ElementInstance containerElementInstance = menuInstance.getEntryPoint(entryPoint);

        while (!containerElementInstance.getChildren().isEmpty())
            menuManager.eject(menuInstance, entryPoint, containerElementInstance.getChildren().get(0));
    }

    // Keyboard \\

    private void updateKeyboard(CreatorSessionInstance creatorSessionInstance) {

        Input rawInput = inputManager.getRawInput(creatorSessionInstance.getWindow());

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            pendingConfirms.add(creatorSessionInstance);
            return;
        }

        if (rawInput.isKeyClicked(Keys.ESCAPE)) {
            pendingCloses.add(creatorSessionInstance);
            return;
        }

        creatorNameBranch.updateNameInput(creatorSessionInstance, rawInput);
    }

    // Accessible \\

    public CreatorSessionInstance getSession(WindowInstance windowInstance) {
        return windowID2Session.get(windowInstance.getWindowID());
    }
}
