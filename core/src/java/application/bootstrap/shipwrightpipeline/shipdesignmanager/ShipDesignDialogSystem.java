package application.bootstrap.shipwrightpipeline.shipdesignmanager;

import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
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

    // Dialog
    private MenuInstance dialogMenuInstance;

    // Leave
    private DraftLeave pendingLeave;
    private String pendingDesignName;

    // Close
    private Runnable closeAction;

    // Internal \\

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

    public boolean allowClose() {

        if (!shipDesignSystem.isOpen() || !shipDesignSystem.getSession().isDirty())
            return true;

        requestLeave(DraftLeave.CLOSE, ShipwrightSetting.SHIP_NAME_NONE);

        return false;
    }

    private void leave(DraftLeave leave, String designName) {

        ShipDesignSessionInstance shipDesignSessionInstance = shipDesignSystem.getSession();

        switch (leave) {
            case NEW -> shipDesignManager.newDesign(shipDesignSessionInstance);
            case OPEN -> shipDesignManager.openDesign(shipDesignSessionInstance, designName);
            case CLOSE -> closeAction.run();
        }
    }

    // Save \\

    public boolean save() {

        ShipDesignSessionInstance shipDesignSessionInstance = shipDesignSystem.getSession();

        if (shipDesignManager.saveDesign(shipDesignSessionInstance))
            return true;

        openNotice(shipDesignSessionInstance.getStatus());

        return false;
    }

    // Answers \\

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
        menuManager.inject(dialogMenuInstance, ShipwrightSetting.SHIP_DESIGN_ENTRY_DESIGN_LIST,
                ShipwrightSetting.SHIP_DESIGN_TEMPLATE_DESIGN_ROW, element -> {
                    element.setActionArgOverride(designName);
                    element.findChildById(ShipwrightSetting.SHIP_DESIGN_ELEMENT_DESIGN_ROW_LABEL).setFontText(label);
                });
    }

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

    private boolean openDialog(String menuName) {

        if (!shipDesignSystem.isOpen())
            return false;

        closeDialog();
        shipDesignSystem.setMenusShown(false);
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
        shipDesignSystem.setMenusShown(true);
    }

    // Accessible \\

    public boolean isOpen() {
        return dialogMenuInstance != null;
    }
}
