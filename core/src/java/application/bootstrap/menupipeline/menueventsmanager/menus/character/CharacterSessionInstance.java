package application.bootstrap.menupipeline.menueventsmanager.menus.character;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.InstancePackage;

public class CharacterSessionInstance extends InstancePackage {

    /*
     * One window's open character sheet: the sheet menu, the player it shows,
     * the tab on show, whether the next Confirm spends the staged points for
     * good, and which state of the character and how far through its level the
     * sheet shows, so it redraws only when either moves. The preview holds
     * every stat as it would stand with the staged points spent.
     */

    // Menu
    private MenuInstance sheetMenuInstance;

    // Character
    private EntityInstance playerEntityInstance;

    // Tab
    private CharacterTab activeTab;

    // Confirm
    private boolean confirmArmed;

    // Shown
    private int shownRevision;
    private double shownProgress;

    // Preview
    private float[] preview;

    // Constructor \\

    public void constructor(MenuInstance sheetMenuInstance, EntityInstance playerEntityInstance, int statCount) {

        // Menu
        this.sheetMenuInstance = sheetMenuInstance;

        // Character
        this.playerEntityInstance = playerEntityInstance;

        // Tab
        this.activeTab = CharacterTab.VALUES[0];

        // Shown
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownProgress = EngineSetting.INDEX_NOT_FOUND;

        // Preview
        this.preview = new float[statCount];
    }

    // Accessible \\

    public MenuInstance getSheetMenu() {
        return sheetMenuInstance;
    }

    public WindowInstance getWindow() {
        return sheetMenuInstance.getWindow();
    }

    public EntityInstance getPlayer() {
        return playerEntityInstance;
    }

    public CharacterTab getActiveTab() {
        return activeTab;
    }

    public void setActiveTab(CharacterTab activeTab) {
        this.activeTab = activeTab;
    }

    public boolean isConfirmArmed() {
        return confirmArmed;
    }

    public void setConfirmArmed(boolean confirmArmed) {
        this.confirmArmed = confirmArmed;
    }

    public int getShownRevision() {
        return shownRevision;
    }

    public void setShownRevision(int shownRevision) {
        this.shownRevision = shownRevision;
    }

    public double getShownProgress() {
        return shownProgress;
    }

    public void setShownProgress(double shownProgress) {
        this.shownProgress = shownProgress;
    }

    public float[] getPreview() {
        return preview;
    }
}
