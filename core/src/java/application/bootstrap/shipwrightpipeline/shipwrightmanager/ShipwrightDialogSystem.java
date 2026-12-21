package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDesignTarget;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.kernel.inputpipeline.inputmanager.InputManager;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipwrightDialogSystem extends SystemPackage {

    /*
     * The drafting table's dialogs, one at a time over the table, whose own
     * menus are hidden and which takes no other input while one is open. Open shows every ship kept where the
     * table writes, one row each, to pick from. Starting a new ship, opening
     * another or closing the table — walking away in the game, closing the
     * tab in the editor — goes ahead at once over saved work; over unsaved
     * work it asks first: save it and go on, go on without saving, or stay.
     * A save that cannot be made says why in a notice, and the ship stays on
     * the sheet. A design taken up from the styles asks whether it goes on
     * the sails or the flag. The pause binding answers any dialog as staying. What closing
     * means is the table's to say: in the game it walks away, in the editor
     * the tab sets its own.
     */

    // Internal
    private ShipwrightSystem shipwrightSystem;
    private ShipwrightManager shipwrightManager;
    private MenuManager menuManager;
    private InputManager inputManager;

    // Dialog
    private MenuInstance dialogMenuInstance;

    // Leave
    private DraftLeave pendingLeave;
    private String pendingShipName;

    // Close
    private Runnable closeAction;

    // Internal \\

    @Override
    protected void create() {

        // Leave
        this.pendingShipName = ShipwrightSetting.SHIP_NAME_NONE;
    }

    @Override
    protected void get() {

        this.shipwrightSystem = get(ShipwrightSystem.class);
        this.shipwrightManager = get(ShipwrightManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void awake() {

        // Close
        this.closeAction = shipwrightSystem::close;
    }

    public void setCloseAction(Runnable closeAction) {
        this.closeAction = closeAction;
    }

    // Update \\

    @Override
    protected void update() {

        if (isOpen() && inputManager.bindingClicked(KeyBindings.PAUSE, context.getWindow()))
            closeDialog();

        if (!isOpen() && shipwrightSystem.isOpen() && shipwrightSystem.getSession().takeDesignQuestion())
            openDesign();
    }

    // Leave \\

    public void requestLeave(DraftLeave leave, String shipName) {

        if (!shipwrightSystem.isOpen())
            return;

        if (!shipwrightSystem.getSession().isDirty()) {
            leave(leave, shipName);
            return;
        }

        this.pendingLeave = leave;
        this.pendingShipName = shipName;
        openConfirm();
    }

    public boolean allowClose() {

        if (!shipwrightSystem.isOpen() || !shipwrightSystem.getSession().isDirty())
            return true;

        requestLeave(DraftLeave.CLOSE, ShipwrightSetting.SHIP_NAME_NONE);

        return false;
    }

    private void leave(DraftLeave leave, String shipName) {

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();

        switch (leave) {
            case NEW -> shipwrightManager.newShip(shipwrightSessionInstance);
            case OPEN -> shipwrightManager.openShip(shipwrightSessionInstance, shipName);
            case CLOSE -> closeAction.run();
        }
    }

    // Save \\

    public boolean save() {

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();

        if (shipwrightManager.saveShip(shipwrightSessionInstance))
            return true;

        openNotice(shipwrightSessionInstance.getStatus());

        return false;
    }

    // Answers \\

    public void confirmSave() {

        closeDialog();

        if (save())
            leave(pendingLeave, pendingShipName);
    }

    public void confirmDiscard() {

        closeDialog();
        leave(pendingLeave, pendingShipName);
    }

    // Ships \\

    public void openShipList() {

        if (!openDialog(ShipwrightSetting.SHIPWRIGHT_MENU_SHIPS))
            return;

        ObjectArrayList<String> shipNames = shipwrightManager.listShips(shipwrightSystem.getSession());

        if (shipNames.isEmpty()) {
            injectShipRow(ShipwrightSetting.SHIPWRIGHT_STATUS_NONE_KEPT, ShipwrightSetting.SHIP_NAME_NONE);
            return;
        }

        for (int i = 0; i < shipNames.size(); i++)
            injectShipRow(shipNames.get(i), shipNames.get(i));
    }

    private void injectShipRow(String label, String shipName) {
        menuManager.inject(dialogMenuInstance, ShipwrightSetting.SHIPWRIGHT_ENTRY_SHIP_LIST,
                ShipwrightSetting.SHIPWRIGHT_TEMPLATE_SHIP_ROW, element -> {
                    element.setActionArgOverride(shipName);
                    element.findChildById(ShipwrightSetting.SHIPWRIGHT_ELEMENT_SHIP_ROW_LABEL).setFontText(label);
                });
    }

    public void pickShip(String shipName) {

        closeDialog();

        if (!shipName.isEmpty())
            requestLeave(DraftLeave.OPEN, shipName);
    }

    // Designs \\

    public void layDesign(ShipDesignTarget target) {

        closeDialog();
        shipwrightManager.layDesign(shipwrightSystem.getSession(), target);
    }

    // Dialogs \\

    private void openDesign() {

        if (!openDialog(ShipwrightSetting.SHIPWRIGHT_MENU_DESIGN))
            return;

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();

        setMessage(
                ShipwrightSetting.SHIPWRIGHT_TEXT_LAY
                        + shipwrightManager.getStyleName(shipwrightSessionInstance.getDesignOption())
                        + ShipwrightSetting.SHIPWRIGHT_TEXT_ON_CLOTH);
    }

    private void openConfirm() {

        if (!openDialog(ShipwrightSetting.SHIPWRIGHT_MENU_CONFIRM))
            return;

        String displayName = shipwrightSystem.getSession().getBlueprint().getDisplayName();

        setMessage((displayName.isEmpty() ? ShipwrightSetting.SHIPWRIGHT_NAME_UNNAMED_SHIP : displayName)
                + ShipwrightSetting.SHIPWRIGHT_TEXT_UNSAVED_CHANGES);
    }

    private void openNotice(String message) {
        if (openDialog(ShipwrightSetting.SHIPWRIGHT_MENU_NOTICE))
            setMessage(message);
    }

    private boolean openDialog(String menuName) {

        if (!shipwrightSystem.isOpen())
            return false;

        closeDialog();
        shipwrightSystem.setMenusShown(false);
        this.dialogMenuInstance = menuManager.openMenu(menuName, context.getWindow());

        return true;
    }

    private void setMessage(String message) {

        ElementInstance labelElementInstance =
                dialogMenuInstance.getEntryPoint(ShipwrightSetting.SHIPWRIGHT_ENTRY_DIALOG_MESSAGE);

        if (labelElementInstance != null)
            labelElementInstance.setFontText(message);
    }

    public void closeDialog() {

        if (dialogMenuInstance == null)
            return;

        this.dialogMenuInstance = menuManager.closeMenu(dialogMenuInstance);
        shipwrightSystem.setMenusShown(true);
    }

    // Accessible \\

    public boolean isOpen() {
        return dialogMenuInstance != null;
    }
}
