package application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.InstancePackage;

public class CreatorSessionInstance extends InstancePackage {

    /*
     * One window's open character creator: the creator menu, the menu it was
     * opened from and returns to, the player being shaped, the tab on show
     * (for the look, which of the race's tabs),
     * the profession the character will start out in, and the name being typed
     * with its caret state.
     */

    // Menus
    private MenuInstance creatorMenuInstance;
    private MenuInstance parentMenuInstance;

    // Character
    private EntityInstance playerEntityInstance;

    // Tab
    private CreatorTab activeTab;
    private int lookTabIndex;

    // Profession
    private short professionID;

    // Name
    private StringBuilder nameBufferStringBuilder;
    private boolean caretVisible;

    // Internal \\

    @Override
    protected void create() {

        // Name
        this.nameBufferStringBuilder = new StringBuilder();
    }

    // Constructor \\

    public void constructor(
            MenuInstance creatorMenuInstance,
            MenuInstance parentMenuInstance,
            EntityInstance playerEntityInstance,
            short professionID,
            String defaultName) {

        // Menus
        this.creatorMenuInstance = creatorMenuInstance;
        this.parentMenuInstance = parentMenuInstance;

        // Character
        this.playerEntityInstance = playerEntityInstance;

        // Profession
        this.professionID = professionID;

        // Name
        nameBufferStringBuilder.append(defaultName);
    }

    // Accessible \\

    public MenuInstance getCreatorMenu() {
        return creatorMenuInstance;
    }

    public MenuInstance getParentMenu() {
        return parentMenuInstance;
    }

    public WindowInstance getWindow() {
        return creatorMenuInstance.getWindow();
    }

    public EntityInstance getPlayer() {
        return playerEntityInstance;
    }

    public CreatorTab getActiveTab() {
        return activeTab;
    }

    public void setActiveTab(CreatorTab activeTab) {
        this.activeTab = activeTab;
    }

    public int getLookTabIndex() {
        return lookTabIndex;
    }

    public void setLookTabIndex(int lookTabIndex) {
        this.lookTabIndex = lookTabIndex;
    }

    public short getProfessionID() {
        return professionID;
    }

    public void setProfessionID(short professionID) {
        this.professionID = professionID;
    }

    public StringBuilder getNameBuffer() {
        return nameBufferStringBuilder;
    }

    public boolean isCaretVisible() {
        return caretVisible;
    }

    public void setCaretVisible(boolean caretVisible) {
        this.caretVisible = caretVisible;
    }
}
