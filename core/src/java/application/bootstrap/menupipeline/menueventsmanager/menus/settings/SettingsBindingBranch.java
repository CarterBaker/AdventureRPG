package application.bootstrap.menupipeline.menueventsmanager.menus.settings;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.settingspipeline.settingssystem.SettingsSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;
import engine.input.InputCode;
import engine.input.InputNameUtility;
import engine.input.Keys;
import engine.root.BranchPackage;

public class SettingsBindingBranch extends BranchPackage {

    /*
     * Fills the Controls tab's binding rows and rebinds them. Clicking a row
     * waits for the next key or mouse button pressed on that window; Escape
     * cancels the wait and the menu's own click button is never taken. An
     * action given a key another listed action holds swaps keys with it, so
     * no action is ever left unbound. Reset Controls restores every default
     * binding. Bindings write through to Settings when the menu closes.
     */

    // Internal
    private MenuManager menuManager;
    private SettingsSystem settingsSystem;
    private SettingsMenuBranch settingsMenuBranch;

    // Colors
    private MenuColorStruct captureMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.captureMenuColorStruct = new MenuColorStruct(MenuSetting.SETTINGS_BINDING_CAPTURE_COLOR);
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.settingsSystem = get(SettingsSystem.class);
        this.settingsMenuBranch = get(SettingsMenuBranch.class);
    }

    // Populate \\

    void populateBindings(SettingsSessionInstance settingsSessionInstance) {

        String section = null;

        for (SettingsBinding settingsBinding : SettingsBinding.VALUES) {

            if (!settingsBinding.getSection().equals(section)) {
                section = settingsBinding.getSection();
                settingsMenuBranch.injectSectionHeader(settingsSessionInstance, section);
            }

            injectBindingRow(settingsSessionInstance, settingsBinding);
        }

        injectResetRow(settingsSessionInstance);
    }

    private void injectBindingRow(SettingsSessionInstance settingsSessionInstance, SettingsBinding settingsBinding) {

        boolean capturing = settingsSessionInstance.getCapturingBinding() == settingsBinding;

        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_BINDING_ROW,
                row -> {
                    row.setActionArgOverride(settingsBinding.name());
                    row.findChildById(MenuSetting.ELEMENT_SETTINGS_BINDING_LABEL)
                            .setFontText(settingsBinding.getLabel());
                    row.findChildById(MenuSetting.ELEMENT_SETTINGS_BINDING_VALUE).setFontText(capturing
                            ? MenuSetting.SETTINGS_BINDING_CAPTURE_PROMPT
                            : InputNameUtility.getName(settingsBinding.getBinding()));

                    if (capturing)
                        row.setColorOverride(captureMenuColorStruct);
                });
    }

    private void injectResetRow(SettingsSessionInstance settingsSessionInstance) {
        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_ACTION_ROW,
                row -> row.findChildById(MenuSetting.ELEMENT_SETTINGS_ACTION_LABEL)
                        .setFontText(MenuSetting.SETTINGS_ACTION_RESET_BINDINGS));
    }

    // Selection \\

    public void selectBinding(String bindingName, WindowInstance windowInstance) {

        SettingsSessionInstance settingsSessionInstance = settingsMenuBranch.getSession(windowInstance);

        if (settingsSessionInstance == null)
            return;

        settingsSessionInstance.setCapturingBinding(SettingsBinding.valueOf(bindingName));
        settingsMenuBranch.refreshOptions(settingsSessionInstance);
    }

    public void resetBindings(WindowInstance windowInstance) {

        SettingsSessionInstance settingsSessionInstance = settingsMenuBranch.getSession(windowInstance);

        if (settingsSessionInstance == null)
            return;

        settingsSystem.resetBindings();
        settingsSessionInstance.setCapturingBinding(null);
        settingsMenuBranch.refreshOptions(settingsSessionInstance);
    }

    // Capture \\

    void updateCapture(SettingsSessionInstance settingsSessionInstance, Input rawInput) {

        if (rawInput.isKeyClicked(Keys.ESCAPE)) {
            settingsSessionInstance.setCapturingBinding(null);
            settingsMenuBranch.refreshOptions(settingsSessionInstance);
            return;
        }

        InputCode pressed = SettingsValueUtility.resolvePressedCode(rawInput);

        if (pressed == null)
            return;

        SettingsValueUtility.rebind(settingsSessionInstance.getCapturingBinding(), pressed);
        settingsSessionInstance.setCapturingBinding(null);
        settingsMenuBranch.refreshOptions(settingsSessionInstance);
    }
}
