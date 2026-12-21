package application.bootstrap.menupipeline.menueventsmanager.menus.settings;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.settingspipeline.settingssystem.SettingsSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.input.Input;
import engine.input.Keys;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettingsMenuBranch extends BranchPackage {

    /*
     * Runs the settings menu a main menu's, the pause menu's or the
     * launcher's Options opens. Opening hides that menu; Back or Escape
     * applies any pending world change through SettingsSystem, saves the
     * settings file, and shows that menu again. The option list shows one
     * SettingsTab at a time — this branch owns the tabs and clears the list,
     * and the section branches fill it. Display settings move the game's own
     * window, so an editor preview shows a note instead; the launcher's
     * window keeps its frame, so there they wait for the game. The Talk tab
     * belongs to SettingsQuickReplyBranch, which hands itself over as it
     * wakes wherever the game's talk exists; the launcher, which has none,
     * shows a note there.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private WindowManager windowManager;
    private SettingsSystem settingsSystem;
    private SettingsOptionBranch settingsOptionBranch;
    private SettingsBindingBranch settingsBindingBranch;
    private SettingsQuickReplyBranch settingsQuickReplyBranch;

    // Colors
    private MenuColorStruct activeTabMenuColorStruct;
    private MenuColorStruct activeTabLabelMenuColorStruct;

    // Per-window
    private Int2ObjectOpenHashMap<SettingsSessionInstance> windowID2Session;

    // Scratch
    private ObjectArrayList<SettingsSessionInstance> pendingCloses;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.activeTabMenuColorStruct = new MenuColorStruct(MenuSetting.SETTINGS_TAB_ACTIVE_COLOR);
        this.activeTabLabelMenuColorStruct = new MenuColorStruct(MenuSetting.SETTINGS_TAB_ACTIVE_LABEL_COLOR);

        // Per-window
        this.windowID2Session = new Int2ObjectOpenHashMap<>();

        // Scratch
        this.pendingCloses = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.settingsSystem = get(SettingsSystem.class);
        this.settingsOptionBranch = get(SettingsOptionBranch.class);
        this.settingsBindingBranch = get(SettingsBindingBranch.class);
    }

    @Override
    protected void update() {

        if (windowID2Session.isEmpty())
            return;

        for (SettingsSessionInstance settingsSessionInstance : windowID2Session.values())
            updateKeyboard(settingsSessionInstance);

        for (int i = 0; i < pendingCloses.size(); i++)
            closeMenu(pendingCloses.get(i).getWindow());

        pendingCloses.clear();
    }

    // Open / Close \\

    public void openMenu(MenuInstance parentMenuInstance, WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();

        if (windowID2Session.containsKey(windowID))
            return;

        parentMenuInstance.hide();

        SettingsSessionInstance settingsSessionInstance = create(SettingsSessionInstance.class);

        settingsSessionInstance.constructor(
                menuManager.openMenu(MenuSetting.MENU_SETTINGS, windowInstance),
                parentMenuInstance);

        windowID2Session.put(windowID, settingsSessionInstance);

        showTab(settingsSessionInstance, SettingsTab.VALUES[0]);
    }

    public void closeMenu(WindowInstance windowInstance) {

        SettingsSessionInstance settingsSessionInstance = windowID2Session.remove(windowInstance.getWindowID());

        if (settingsSessionInstance == null)
            return;

        if (settingsQuickReplyBranch != null)
            settingsQuickReplyBranch.endWriting();

        if (settingsSessionInstance.isRenderSettingsChanged())
            settingsSystem.onRenderSettingsChanged();

        settingsSystem.saveSettings();

        menuManager.closeMenu(settingsSessionInstance.getSettingsMenu());
        settingsSessionInstance.getParentMenu().show();
    }

    // Tabs \\

    public void selectTab(String tabName, WindowInstance windowInstance) {

        SettingsSessionInstance settingsSessionInstance = getSession(windowInstance);
        SettingsTab tab = SettingsTab.valueOf(tabName);

        if (settingsSessionInstance == null || settingsSessionInstance.getActiveTab() == tab)
            return;

        showTab(settingsSessionInstance, tab);
    }

    private void showTab(SettingsSessionInstance settingsSessionInstance, SettingsTab tab) {

        settingsSessionInstance.setActiveTab(tab);
        settingsSessionInstance.setCapturingBinding(null);

        if (settingsQuickReplyBranch != null)
            settingsQuickReplyBranch.endWriting();

        populateTabs(settingsSessionInstance);
        refreshOptions(settingsSessionInstance);

        settingsSessionInstance.getSettingsMenu().getEntryPoint(MenuSetting.ENTRY_SETTINGS_OPTIONS).setScrollY(0f);
    }

    private void populateTabs(SettingsSessionInstance settingsSessionInstance) {

        clearEntryPoint(settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_TABS);

        for (SettingsTab tab : SettingsTab.VALUES)
            menuManager.inject(settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_TABS,
                    MenuSetting.MENU_SETTINGS_TAB, button -> {
                        ElementInstance labelElementInstance =
                                button.findChildById(MenuSetting.ELEMENT_SETTINGS_TAB_LABEL);

                        button.setActionArgOverride(tab.name());
                        labelElementInstance.setFontText(tab.getTitle());

                        if (tab != settingsSessionInstance.getActiveTab())
                            return;

                        button.setColorOverride(activeTabMenuColorStruct);
                        labelElementInstance.setColorOverride(activeTabLabelMenuColorStruct);
                    });
    }

    // Options \\

    void refreshOptions(SettingsSessionInstance settingsSessionInstance) {

        clearEntryPoint(settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS);

        SettingsTab tab = settingsSessionInstance.getActiveTab();

        switch (tab) {
            case DISPLAY -> populateDisplay(settingsSessionInstance);
            case GRAPHICS -> settingsOptionBranch.populateGraphics(settingsSessionInstance);
            case MAIN_MENU -> settingsOptionBranch.populateMainMenu(settingsSessionInstance);
            case CONTROLS -> {
                settingsOptionBranch.populateMouse(settingsSessionInstance);
                settingsBindingBranch.populateBindings(settingsSessionInstance);
            }
            case GAMEPLAY -> settingsOptionBranch.populateGameplay(settingsSessionInstance);
            case TALK -> populateTalk(settingsSessionInstance);
            case AUDIO -> settingsOptionBranch.populateAudio(settingsSessionInstance);
            case ACCESSIBILITY -> injectPlaceholder(
                    settingsSessionInstance,
                    tab.getTitle(),
                    MenuSetting.SETTINGS_PLACEHOLDER_COMING_SOON,
                    tab.getPlaceholderText());
        }
    }

    private void populateDisplay(SettingsSessionInstance settingsSessionInstance) {

        if (settingsSessionInstance.getWindow() != windowManager.getMainWindow()) {
            injectPlaceholder(
                    settingsSessionInstance,
                    SettingsTab.DISPLAY.getTitle(),
                    MenuSetting.SETTINGS_PLACEHOLDER_GAME_WINDOW_ONLY,
                    MenuSetting.SETTINGS_PLACEHOLDER_DISPLAY_UNAVAILABLE);
            return;
        }

        settingsOptionBranch.populateDisplay(settingsSessionInstance);
    }

    private void populateTalk(SettingsSessionInstance settingsSessionInstance) {

        if (settingsQuickReplyBranch == null) {
            injectPlaceholder(
                    settingsSessionInstance,
                    SettingsTab.TALK.getTitle(),
                    MenuSetting.SETTINGS_PLACEHOLDER_GAME_ONLY,
                    MenuSetting.SETTINGS_PLACEHOLDER_TALK_UNAVAILABLE);
            return;
        }

        settingsQuickReplyBranch.populateQuickReplies(settingsSessionInstance);
    }

    void injectSectionHeader(SettingsSessionInstance settingsSessionInstance, String title) {
        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_SECTION_HEADER,
                header -> header.setFontText(title));
    }

    void injectNote(SettingsSessionInstance settingsSessionInstance, String text) {
        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_NOTE, note -> note.setFontText(text));
    }

    private void injectPlaceholder(
            SettingsSessionInstance settingsSessionInstance,
            String title,
            String subtitle,
            String text) {
        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_PLACEHOLDER,
                note -> {
                    note.findChildById(MenuSetting.ELEMENT_SETTINGS_PLACEHOLDER_TITLE).setFontText(title);
                    note.findChildById(MenuSetting.ELEMENT_SETTINGS_PLACEHOLDER_SUBTITLE).setFontText(subtitle);
                    note.findChildById(MenuSetting.ELEMENT_SETTINGS_PLACEHOLDER_TEXT).setFontText(text);
                });
    }

    private void clearEntryPoint(MenuInstance menuInstance, int entryPoint) {

        ElementInstance containerElementInstance = menuInstance.getEntryPoint(entryPoint);

        while (!containerElementInstance.getChildren().isEmpty())
            menuManager.eject(menuInstance, entryPoint, containerElementInstance.getChildren().get(0));
    }

    // Keyboard \\

    private void updateKeyboard(SettingsSessionInstance settingsSessionInstance) {

        Input rawInput = inputManager.getRawInput(settingsSessionInstance.getWindow());

        if (settingsSessionInstance.isCapturing()) {
            settingsBindingBranch.updateCapture(settingsSessionInstance, rawInput);
            return;
        }

        if (settingsQuickReplyBranch != null && settingsQuickReplyBranch.isWriting(settingsSessionInstance)) {
            settingsQuickReplyBranch.updateWriting(settingsSessionInstance, rawInput);
            return;
        }

        if (rawInput.isKeyClicked(Keys.ESCAPE))
            pendingCloses.add(settingsSessionInstance);
    }

    // Talk \\

    void setQuickReplyBranch(SettingsQuickReplyBranch settingsQuickReplyBranch) {
        this.settingsQuickReplyBranch = settingsQuickReplyBranch;
    }

    // Accessible \\

    public SettingsSessionInstance getSession(WindowInstance windowInstance) {
        return windowID2Session.get(windowInstance.getWindowID());
    }
}
