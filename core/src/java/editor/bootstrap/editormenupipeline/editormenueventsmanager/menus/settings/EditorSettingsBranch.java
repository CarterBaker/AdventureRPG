package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings;

import java.util.function.Consumer;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.settingspipeline.settingssystem.SettingsSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.NameDialogBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.search.SearchFieldStruct;
import editor.bootstrap.propertiespipeline.util.SliderUtility;
import engine.input.Buttons;
import engine.input.Input;
import engine.input.InputListener;
import engine.input.Keys;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EditorSettingsBranch extends BranchPackage implements InputListener {

    /*
     * The editor's settings dialog, opened from the toolbar over the whole
     * window. Its tabs list every page under the group it belongs to, and
     * the option list shows one page at a time — this branch owns the tabs,
     * the list, the shared rows and the footer's status, and each page's
     * branch fills it. Every change applies as it is made; the world
     * settings a Preview tab streams by apply once the dialog closes, which
     * also writes the editor's settings file. Escape, the close button or
     * Done closes it, unless a page is waiting for keys, which Escape then
     * cancels. The page last shown opens again next time. The search box in
     * its header, once clicked, takes the typing: while it holds a query the
     * list shows every page's rows whose name or value holds it, each page
     * under its own header, a section's rows kept whole when the section's
     * name or its page's holds it; Escape clears it and a click elsewhere
     * puts it down.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private SettingsSystem settingsSystem;
    private NameDialogBranch nameDialogBranch;
    private EditorSettingsOptionBranch editorSettingsOptionBranch;
    private EditorSettingsShortcutBranch editorSettingsShortcutBranch;
    private EditorSettingsColorBranch editorSettingsColorBranch;

    // Colors
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct activeTabMarkerColorMenuColorStruct;

    // Sliders
    private ElementInstance elementInstance;
    private int placedStep;

    // Search
    private SearchFieldStruct searchFieldStruct;
    private Input textInput;
    private ObjectArrayList<ElementInstance> unmatchedRows;

    // Dialog
    private MenuInstance menuInstance;
    private ElementInstance statusLabelElementInstance;
    private EditorSettingsTab activeTab;
    private boolean worldSettingsChanged;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, EditorMenuSetting.SETTINGS_TAB_ACTIVE_ALPHA);
        this.activeTabMarkerColorMenuColorStruct =
                new MenuColorStruct(ThemeColor.ACCENT, MenuSetting.MENU_THEME_ALPHA_DEFAULT);

        // Search
        this.searchFieldStruct = new SearchFieldStruct(EditorMenuSetting.SEARCH_SETTINGS_PLACEHOLDER);
        this.unmatchedRows = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.settingsSystem = get(SettingsSystem.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
        this.editorSettingsOptionBranch = get(EditorSettingsOptionBranch.class);
        this.editorSettingsShortcutBranch = get(EditorSettingsShortcutBranch.class);
        this.editorSettingsColorBranch = get(EditorSettingsColorBranch.class);
    }

    @Override
    protected void update() {

        if (menuInstance == null)
            return;

        WindowInstance windowInstance = menuInstance.getWindow();

        if (!windowInstance.hasCompositeTarget()) {
            close();
            return;
        }

        fitToWindow(windowInstance);

        if (!nameDialogBranch.isOpen())
            updateKeys(inputManager.getRawInput(windowInstance));
    }

    // Open / Close \\

    public void open(WindowInstance windowInstance) {

        if (menuInstance != null)
            return;

        this.menuInstance =
                menuManager.openMenuWindow(EditorMenuSetting.MENU_EDITOR_SETTINGS_DIALOG, windowInstance.getGLWindow());
        this.statusLabelElementInstance = requireEntryPoint(EditorMenuSetting.ENTRY_SETTINGS_DIALOG_STATUS);
        this.worldSettingsChanged = false;

        searchFieldStruct.bind(findElement(EditorMenuSetting.ELEMENT_SETTINGS_SEARCH_LABEL));
        this.textInput = inputManager.getRawInput(menuInstance.getWindow());
        textInput.addListener(this);

        showTab(activeTab != null ? activeTab : EditorSettingsTab.VALUES[0]);
    }

    public void close() {

        if (menuInstance == null)
            return;

        cancelCaptures();

        textInput.removeListener(this);
        this.textInput = null;
        searchFieldStruct.clear();
        searchFieldStruct.blur();
        searchFieldStruct.bind(null);

        if (worldSettingsChanged)
            settingsSystem.onRenderSettingsChanged();

        settingsSystem.saveSettings();

        menuManager.closeMenuWindow(menuInstance);
        this.menuInstance = null;
        this.statusLabelElementInstance = null;
        this.elementInstance = null;
        this.worldSettingsChanged = false;
    }

    public boolean isOpen() {
        return menuInstance != null;
    }

    private ElementInstance findElement(String id) {

        ObjectArrayList<ElementInstance> elements = menuInstance.getElements();

        for (int i = 0; i < elements.size(); i++) {

            ElementInstance elementInstance = elements.get(i).getElementData().getId().equals(id)
                    ? elements.get(i)
                    : elements.get(i).findChildById(id);

            if (elementInstance != null)
                return elementInstance;
        }

        return null;
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException("Settings dialog '" + EditorMenuSetting.MENU_EDITOR_SETTINGS_DIALOG + "' has no entry point "
                    + entryPoint + ".");

        return elementInstance;
    }

    // Tabs \\

    public void selectTab(String tabName) {

        EditorSettingsTab tab = EditorSettingsTab.valueOf(tabName);

        if (menuInstance == null || tab == activeTab && searchFieldStruct.isEmpty())
            return;

        searchFieldStruct.clear();
        showTab(tab);
    }

    private void showTab(EditorSettingsTab tab) {

        this.activeTab = tab;

        cancelCaptures();
        setStatus(EditorMenuSetting.SETTINGS_STATUS_NONE);
        populateTabs();
        refreshOptions();

        menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_SETTINGS_DIALOG_OPTIONS).setScrollY(0f);
    }

    private void populateTabs() {

        menuManager.ejectAll(menuInstance, EditorMenuSetting.ENTRY_SETTINGS_DIALOG_TABS);

        String group = null;

        for (EditorSettingsTab tab : EditorSettingsTab.VALUES) {

            if (!tab.getGroup().equals(group)) {
                group = tab.getGroup();
                injectTabGroup(group);
            }

            injectTab(tab);
        }
    }

    private void injectTabGroup(String group) {
        menuManager.inject(
                menuInstance, EditorMenuSetting.ENTRY_SETTINGS_DIALOG_TABS,
                EditorMenuSetting.MENU_EDITOR_SETTINGS_TAB_GROUP,
                header -> header.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_TAB_GROUP_LABEL).setFontText(group));
    }

    private void injectTab(EditorSettingsTab tab) {
        menuManager.inject(
                menuInstance, EditorMenuSetting.ENTRY_SETTINGS_DIALOG_TABS, EditorMenuSetting.MENU_EDITOR_SETTINGS_TAB,
                button -> {
                    button.setActionArgOverride(tab.name());
                    button.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_TAB_LABEL).setFontText(tab.getTitle());

                    if (tab != activeTab)
                        return;

                    button.setColorOverride(menuColorStruct);
                    button.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_TAB_MARKER)
                            .setColorOverride(activeTabMarkerColorMenuColorStruct);
                });
    }

    // Options \\

    void refreshOptions() {

        menuManager.ejectAll(menuInstance, EditorMenuSetting.ENTRY_SETTINGS_DIALOG_OPTIONS);
        this.elementInstance = null;

        if (searchFieldStruct.isEmpty()) {
            populate(activeTab);
            return;
        }

        int matched = 0;

        for (EditorSettingsTab tab : EditorSettingsTab.VALUES)
            matched += populateMatches(tab);

        setStatus(matched > 0
                ? matched + EditorMenuSetting.SETTINGS_STATUS_SEARCH_COUNT
                : EditorMenuSetting.SETTINGS_STATUS_SEARCH_NONE);
    }

    private void populate(EditorSettingsTab tab) {
        switch (tab) {
            case GENERAL -> editorSettingsOptionBranch.populateGeneral();
            case SHORTCUTS -> editorSettingsShortcutBranch.populateShortcuts();
            case COLORS -> editorSettingsColorBranch.populateColors();
            case GRAPHICS -> editorSettingsOptionBranch.populateGraphics();
            case EFFECTS -> editorSettingsOptionBranch.populateEffects();
            case GAMEPLAY -> editorSettingsOptionBranch.populateGameplay();
            case CONTROLS -> editorSettingsOptionBranch.populateControls();
        }
    }

    private int populateMatches(EditorSettingsTab tab) {

        ObjectArrayList<ElementInstance> rows =
                menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_SETTINGS_DIALOG_OPTIONS)
                .getChildren();
        int pageStart = rows.size();

        injectSectionHeader(tab.getTitle());
        populate(tab);

        boolean pageMatches = searchFieldStruct.matches(tab.getTitle());
        ElementInstance elementInstance = null;
        boolean headerMatches = false;
        boolean headerKept = false;
        int kept = 0;

        unmatchedRows.clear();

        for (int i = pageStart + 1; i < rows.size(); i++) {

            ElementInstance rowElementInstance = rows.get(i);

            if (isSectionHeader(rowElementInstance)) {

                if (elementInstance != null && !headerKept)
                    unmatchedRows.add(elementInstance);

                elementInstance = rowElementInstance;
                headerMatches = matchesRow(rowElementInstance);
                headerKept = false;
                continue;
            }

            if (pageMatches || headerMatches || matchesRow(rowElementInstance)) {
                headerKept = true;
                kept++;
            } else {
                unmatchedRows.add(rowElementInstance);
            }
        }

        if (elementInstance != null && !headerKept)
            unmatchedRows.add(elementInstance);

        if (kept == 0)
            unmatchedRows.add(rows.get(pageStart));

        for (int i = 0; i < unmatchedRows.size(); i++)
            menuManager.eject(menuInstance, EditorMenuSetting.ENTRY_SETTINGS_DIALOG_OPTIONS, unmatchedRows.get(i));

        unmatchedRows.clear();

        return kept;
    }

    private boolean isSectionHeader(ElementInstance elementInstance) {
        return elementInstance.getElementData().getId().equals(EditorMenuSetting.ELEMENT_SETTINGS_SECTION_HEADER);
    }

    private boolean matchesRow(ElementInstance elementInstance) {

        ElementInstance labelElementInstance =
                elementInstance.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL);
        ElementInstance valueElementInstance =
                elementInstance.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_VALUE);

        return labelElementInstance != null && searchFieldStruct.matches(labelElementInstance.getText())
                || valueElementInstance != null && searchFieldStruct.matches(valueElementInstance.getText());
    }

    // Search \\

    public void focusSearch() {

        if (menuInstance == null)
            return;

        cancelCaptures();
        searchFieldStruct.focus();
    }

    @Override
    public void onChar(char character) {
        if (menuInstance != null && !nameDialogBranch.isOpen() && searchFieldStruct.type(character))
            refreshOptions();
    }

    private boolean updateSearch(Input rawInput) {

        if (!searchFieldStruct.isFocused())
            return false;

        if (rawInput.isMouseClicked(Buttons.LEFT) && !isPointerOver(EditorMenuSetting.ELEMENT_SETTINGS_SEARCH)) {
            searchFieldStruct.blur();
            return false;
        }

        if (rawInput.isKeyClicked(Keys.ESCAPE)) {

            searchFieldStruct.blur();

            if (searchFieldStruct.clear())
                showTab(activeTab);

            return true;
        }

        if (rawInput.isKeyClicked(Keys.BACKSPACE) && searchFieldStruct.erase())
            refreshOptions();

        return true;
    }

    private boolean isPointerOver(String id) {

        ElementInstance elementInstance = findElement(id);
        WindowInstance windowInstance = menuInstance.getWindow();
        float x = inputManager.getHoverMouseX(windowInstance);
        float y = inputManager.getHoverMouseY(windowInstance);

        return elementInstance != null
                && x >= elementInstance.getComputedLeft()
                && x <= elementInstance.getComputedLeft() + elementInstance.getComputedW()
                && y >= elementInstance.getComputedTop()
                && y <= elementInstance.getComputedTop() + elementInstance.getComputedH();
    }

    ElementInstance injectRow(String masterKey, Consumer<ElementInstance> customizer) {
        return menuManager.inject(menuInstance, EditorMenuSetting.ENTRY_SETTINGS_DIALOG_OPTIONS, masterKey, customizer);
    }

    void injectSectionHeader(String title) {
        injectRow(
                EditorMenuSetting.MENU_EDITOR_SETTINGS_SECTION_HEADER,
                header -> header.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(title));
    }

    void injectNote(String text) {
        injectRow(
                EditorMenuSetting.MENU_EDITOR_SETTINGS_NOTE,
                note -> note.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(text));
    }

    void injectActionRow(EditorSettingsAction action, String label) {
        injectRow(
                EditorMenuSetting.MENU_EDITOR_SETTINGS_ACTION_ROW,
                row -> {
                    row.setActionArgOverride(action.name());
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(label);
                });
    }

    public void runAction(String actionName, WindowInstance windowInstance) {

        if (menuInstance == null)
            return;

        switch (EditorSettingsAction.valueOf(actionName)) {
            case RESET_CONTROLS -> editorSettingsOptionBranch.resetBindings();
            case ENTER_HEX -> editorSettingsColorBranch.openHexDialog(windowInstance);
            case RESET_COLOR -> editorSettingsColorBranch.resetSelectedColor();
            case RESET_COLORS -> editorSettingsColorBranch.resetColors();
        }
    }

    void markWorldSettingsChanged() {
        this.worldSettingsChanged = true;
    }

    // Sliders \\

    float resolveTrackFraction(WindowInstance windowInstance, ElementInstance elementInstance) {
        return SliderUtility.resolveFraction(inputManager.getHoverMouseX(windowInstance), elementInstance);
    }

    boolean placeKnob(ElementInstance trackElementInstance, float fraction) {

        int step = SliderUtility.resolveStep(fraction);

        if (trackElementInstance == elementInstance && step == placedStep)
            return false;

        this.elementInstance = trackElementInstance;
        this.placedStep = step;
        SliderUtility.placeKnob(trackElementInstance, EditorMenuSetting.ELEMENT_SETTINGS_SLIDER_KNOB, step);

        return true;
    }

    // Keys \\

    private void updateKeys(Input rawInput) {

        if (editorSettingsShortcutBranch.updateCapture(rawInput)
                || editorSettingsOptionBranch.updateCapture(rawInput)
                || updateSearch(rawInput))
            return;

        if (rawInput.isKeyClicked(Keys.ESCAPE))
            close();
    }

    private void cancelCaptures() {

        editorSettingsOptionBranch.cancelCapture();
        editorSettingsShortcutBranch.cancelCapture();
    }

    // Update \\

    private void fitToWindow(WindowInstance windowInstance) {

        WindowInstance osWindowInstance = windowInstance.getGLWindow();

        if (!windowInstance.isPlacedAt(0f, 0f, osWindowInstance.getWidth(), osWindowInstance.getHeight()))
            windowInstance.place(0f, 0f, osWindowInstance.getWidth(), osWindowInstance.getHeight());
    }

    // Accessible \\

    void setStatus(String text) {
        statusLabelElementInstance.setFontText(text);
    }
}
