package application.runtime.shipdesign;

import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipDesignDialogSystem extends SystemPackage {

    /*
     * The easel's dialogs, one at a time over the easel, whose own menu is
     * hidden and which takes no other input while one is open, as the
     * drafting table's are. Open shows every design kept in the player's
     * saves, one row each, to pick from. Starting a new design, opening
     * another or walking away goes ahead at once over saved work; over unsaved
     * work it asks first: save it and go on, go on without saving, or stay. A
     * save that cannot be made says why in a notice, and the design stays on
     * the easel. The pause binding answers any dialog as staying. What
     * walking away means is the easel's to say: in the game it closes, in
     * the editor the tab sets its own.
     */

    // Internal
    private ShipDesignSystem shipDesignSystem;
    private ShipDesignManager shipDesignManager;
    private MenuManager menuManager;
    private InputManager inputManager;

    // Dialog — the one open, null while none is
    private MenuInstance dialogMenu;

    // Leave — what the open question would go on to do
    private DraftLeave pendingLeave;
    private String pendingDesignName;

    // Close — what walking away from the easel does
    private Runnable closeAction;

    // Base \\

    @Override
    protected void create() {

        // Leave
        this.pendingDesignName = ShipwrightSetting.SHIP_NAME_NONE;
    }

    @Override
    protected void get() {
        this.shipDesignSystem = get(ShipDesignSystem.class);
        this.shipDesignManager = get(ShipDesignManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void awake() {

        // Close
        this.closeAction = shipDesignSystem::close;
    }

    // Sets what walking away from the easel does, in place of closing it
    public void setCloseAction(Runnable closeAction) {
        this.closeAction = closeAction;
    }

    // Update \\

    @Override
    protected void update() {
        if (isOpen() && inputManager.bindingClicked(KeyBindings.PAUSE, context.getWindow()))
            closeDialog();
    }

    // Leave \\

    // Starts a new design, opens a kept one or walks away, asking first over unsaved work
    public void requestLeave(DraftLeave leave, String designName) {

        if (!shipDesignSystem.isOpen())
            return;

        if (!shipDesignSystem.getSession().isDirty()) {
            leave(leave, designName);
            return;
        }

        this.pendingLeave = leave;
        this.pendingDesignName = designName;
        openConfirm();
    }

    // Whether the easel may close now; over unsaved work it asks instead, and closes itself once answered
    public boolean allowClose() {

        if (!shipDesignSystem.isOpen() || !shipDesignSystem.getSession().isDirty())
            return true;

        requestLeave(DraftLeave.CLOSE, ShipwrightSetting.SHIP_NAME_NONE);

        return false;
    }

    private void leave(DraftLeave leave, String designName) {

        ShipDesignSessionInstance session = shipDesignSystem.getSession();

        switch (leave) {
            case NEW -> shipDesignManager.newDesign(session);
            case OPEN -> shipDesignManager.openDesign(session, designName);
            case CLOSE -> closeAction.run();
        }
    }

    // Save \\

    // Saves the design on the easel, showing why in a notice when it cannot be saved; true once it is saved
    public boolean save() {

        ShipDesignSessionInstance session = shipDesignSystem.getSession();

        if (shipDesignManager.saveDesign(session))
            return true;

        openNotice(session.getStatus());

        return false;
    }

    // Answers \\

    // Saves, then goes on with what was asked once the save is made
    public void confirmSave() {

        closeDialog();

        if (save())
            leave(pendingLeave, pendingDesignName);
    }

    public void confirmDiscard() {
        closeDialog();
        leave(pendingLeave, pendingDesignName);
    }

    // Designs \\

    // Every design kept in the player's saves, one row each
    public void openDesignList() {

        if (!openDialog(ShipwrightSetting.SHIP_DESIGN_MENU_DESIGNS))
            return;

        ObjectArrayList<String> designNames = shipDesignManager.listKeptDesigns(shipDesignSystem.getSession());

        if (designNames.isEmpty()) {
            injectDesignRow(ShipwrightSetting.SHIP_DESIGN_TEXT_NONE_KEPT, ShipwrightSetting.SHIP_NAME_NONE);
            return;
        }

        for (int i = 0; i < designNames.size(); i++)
            injectDesignRow(DraftNameUtility.toWords(designNames.get(i)), designNames.get(i));
    }

    private void injectDesignRow(String label, String designName) {
        menuManager.inject(dialogMenu, ShipwrightSetting.SHIP_DESIGN_ENTRY_DESIGN_LIST,
                ShipwrightSetting.SHIP_DESIGN_TEMPLATE_DESIGN_ROW, element -> {
                    element.setActionArgOverride(designName);
                    element.findChildById(ShipwrightSetting.SHIP_DESIGN_ELEMENT_DESIGN_ROW_LABEL).setFontText(label);
                });
    }

    // Opens a design picked from the list, asking first over unsaved work
    public void pickDesign(String designName) {

        closeDialog();

        if (!designName.isEmpty())
            requestLeave(DraftLeave.OPEN, designName);
    }

    // Dialogs \\

    private void openConfirm() {

        if (!openDialog(ShipwrightSetting.SHIP_DESIGN_MENU_CONFIRM))
            return;

        String designName = shipDesignSystem.getSession().getDesignName();

        setMessage((designName.isEmpty()
                ? ShipwrightSetting.SHIP_DESIGN_NAME_UNNAMED
                : DraftNameUtility.toWords(designName)) + ShipwrightSetting.SHIP_DESIGN_TEXT_UNSAVED_CHANGES);
    }

    private void openNotice(String message) {

        if (openDialog(ShipwrightSetting.SHIP_DESIGN_MENU_NOTICE))
            setMessage(message);
    }

    // Opens a dialog over the easel in place of any open one, false when no easel is open
    private boolean openDialog(String menuName) {

        if (!shipDesignSystem.isOpen())
            return false;

        closeDialog();
        shipDesignSystem.setMenusShown(false);
        this.dialogMenu = menuManager.openMenu(menuName, context.getWindow());

        return true;
    }

    private void setMessage(String message) {

        ElementInstance label = dialogMenu.getEntryPoint(ShipwrightSetting.SHIPWRIGHT_ENTRY_DIALOG_MESSAGE);

        if (label != null)
            label.setFontText(message);
    }

    // Closes the open dialog, answering a question as staying
    public void closeDialog() {

        if (dialogMenu == null)
            return;

        this.dialogMenu = menuManager.closeMenu(dialogMenu);
        shipDesignSystem.setMenusShown(true);
    }

    // Accessible \\

    public boolean isOpen() {
        return dialogMenu != null;
    }
}
