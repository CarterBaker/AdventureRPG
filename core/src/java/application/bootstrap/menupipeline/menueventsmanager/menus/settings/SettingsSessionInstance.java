package application.bootstrap.menupipeline.menueventsmanager.menus.settings;

import application.bootstrap.menupipeline.menu.MenuInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class SettingsSessionInstance extends InstancePackage {

    /*
     * One window's open settings menu: the settings menu, the menu it was
     * opened from and returns to, the tab on show, the binding waiting for a
     * key if one is, the Talk tab's occasions folded open, and whether a world
     * setting changed and still needs applying when the menu closes.
     */

    // Menus
    private MenuInstance settingsMenuInstance;
    private MenuInstance parentMenuInstance;

    // Tab
    private SettingsTab activeTab;

    // Capture
    private SettingsBinding capturingBinding;

    // Talk
    private ObjectOpenHashSet<String> openOccasions;

    // Render
    private boolean renderSettingsChanged;

    // Internal \\

    @Override
    protected void create() {

        // Talk
        this.openOccasions = new ObjectOpenHashSet<>();
    }

    // Constructor \\

    public void constructor(MenuInstance settingsMenuInstance, MenuInstance parentMenuInstance) {

        // Menus
        this.settingsMenuInstance = settingsMenuInstance;
        this.parentMenuInstance = parentMenuInstance;
    }

    // Accessible \\

    public MenuInstance getSettingsMenu() {
        return settingsMenuInstance;
    }

    public MenuInstance getParentMenu() {
        return parentMenuInstance;
    }

    public WindowInstance getWindow() {
        return settingsMenuInstance.getWindow();
    }

    public SettingsTab getActiveTab() {
        return activeTab;
    }

    public void setActiveTab(SettingsTab activeTab) {
        this.activeTab = activeTab;
    }

    public SettingsBinding getCapturingBinding() {
        return capturingBinding;
    }

    public void setCapturingBinding(SettingsBinding capturingBinding) {
        this.capturingBinding = capturingBinding;
    }

    public boolean isCapturing() {
        return capturingBinding != null;
    }

    public boolean isOccasionOpen(String occasion) {
        return openOccasions.contains(occasion);
    }

    public void toggleOccasion(String occasion) {
        if (!openOccasions.remove(occasion))
            openOccasions.add(occasion);
    }

    public boolean isRenderSettingsChanged() {
        return renderSettingsChanged;
    }

    public void markRenderSettingsChanged() {
        this.renderSettingsChanged = true;
    }
}
