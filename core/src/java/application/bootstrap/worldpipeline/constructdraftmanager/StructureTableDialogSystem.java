package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.kernel.inputpipeline.inputmanager.InputManager;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StructureTableDialogSystem extends SystemPackage {

    /*
     * The structure drafting table's dialogs, one at a time over the table,
     * whose own menus are hidden and which takes no other input while one is
     * open. Open shows every structure kept where the table writes, one row
     * each, to pick from. Starting a new structure, opening another or
     * closing the table goes ahead at once over saved work; over unsaved work
     * it asks first: save it and go on, go on without saving, or stay. A save
     * that cannot be made says why in a notice, and the structure stays on
     * the sheet. The pause binding answers any dialog as staying. What
     * closing means is the table's to say: in the game it walks away, in the
     * editor the tab sets its own.
     */

    // Internal
    private StructureTableSystem structureTableSystem;
    private ConstructDraftManager constructDraftManager;
    private MenuManager menuManager;
    private InputManager inputManager;

    // Dialog
    private MenuInstance dialogMenuInstance;

    // Leave
    private DraftLeave pendingLeave;
    private String pendingConstructName;

    // Close
    private Runnable closeAction;

    // Internal \\

    @Override
    protected void create() {

        // Leave
        this.pendingConstructName = CraftingSetting.DRAFTING_NAME_NONE;
    }

    @Override
    protected void get() {

        this.structureTableSystem = get(StructureTableSystem.class);
        this.constructDraftManager = get(ConstructDraftManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void awake() {

        // Close
        this.closeAction = structureTableSystem::close;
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

    public void requestLeave(DraftLeave leave, String constructName) {

        if (!structureTableSystem.isOpen())
            return;

        if (!structureTableSystem.getSession().isDirty()) {
            leave(leave, constructName);
            return;
        }

        this.pendingLeave = leave;
        this.pendingConstructName = constructName;
        openConfirm();
    }

    public boolean allowClose() {

        if (!structureTableSystem.isOpen() || !structureTableSystem.getSession().isDirty())
            return true;

        requestLeave(DraftLeave.CLOSE, CraftingSetting.DRAFTING_NAME_NONE);

        return false;
    }

    private void leave(DraftLeave leave, String constructName) {

        ConstructDraftSessionInstance constructDraftSessionInstance = structureTableSystem.getSession();

        switch (leave) {
            case NEW -> constructDraftManager.newStructure(constructDraftSessionInstance);
            case OPEN -> constructDraftManager.openStructure(constructDraftSessionInstance, constructName);
            case CLOSE -> closeAction.run();
        }
    }

    // Save \\

    public boolean save() {

        ConstructDraftSessionInstance constructDraftSessionInstance = structureTableSystem.getSession();

        if (constructDraftManager.saveStructure(constructDraftSessionInstance))
            return true;

        openNotice(constructDraftSessionInstance.getStatus());

        return false;
    }

    // Answers \\

    public void confirmSave() {

        closeDialog();

        if (save())
            leave(pendingLeave, pendingConstructName);
    }

    public void confirmDiscard() {

        closeDialog();
        leave(pendingLeave, pendingConstructName);
    }

    // Structures \\

    public void openStructureList() {

        if (!openDialog(WorldSetting.STRUCTURE_TABLE_MENU_STRUCTURES))
            return;

        ObjectArrayList<String> constructNames = constructDraftManager.listStructures(
                structureTableSystem.getSession());

        if (constructNames.isEmpty()) {
            injectRow(WorldSetting.STRUCTURE_TABLE_STATUS_NONE_KEPT, CraftingSetting.DRAFTING_NAME_NONE);
            return;
        }

        for (int i = 0; i < constructNames.size(); i++)
            injectRow(constructNames.get(i), constructNames.get(i));
    }

    private void injectRow(String label, String constructName) {
        menuManager.inject(dialogMenuInstance, WorldSetting.STRUCTURE_TABLE_ENTRY_LIST,
                WorldSetting.STRUCTURE_TABLE_TEMPLATE_ROW, element -> {
                    element.setActionArgOverride(constructName);
                    element.findChildById(WorldSetting.STRUCTURE_TABLE_ELEMENT_ROW_LABEL).setFontText(label);
                });
    }

    public void pickStructure(String constructName) {

        closeDialog();

        if (!constructName.isEmpty())
            requestLeave(DraftLeave.OPEN, constructName);
    }

    // Dialogs \\

    private void openConfirm() {

        if (!openDialog(WorldSetting.STRUCTURE_TABLE_MENU_CONFIRM))
            return;

        String displayName = structureTableSystem.getSession().getBlueprint().getDisplayName();

        setMessage((displayName.isEmpty() ? WorldSetting.STRUCTURE_TABLE_NAME_UNNAMED_STRUCTURE : displayName)
                + ShipwrightSetting.SHIPWRIGHT_TEXT_UNSAVED_CHANGES);
    }

    private void openNotice(String message) {
        if (openDialog(WorldSetting.STRUCTURE_TABLE_MENU_NOTICE))
            setMessage(message);
    }

    private boolean openDialog(String menuName) {

        if (!structureTableSystem.isOpen())
            return false;

        closeDialog();
        structureTableSystem.setMenusShown(false);
        this.dialogMenuInstance = menuManager.openMenu(menuName, context.getWindow());

        return true;
    }

    private void setMessage(String message) {

        ElementInstance labelElementInstance =
                dialogMenuInstance.getEntryPoint(WorldSetting.STRUCTURE_TABLE_ENTRY_DIALOG_MESSAGE);

        if (labelElementInstance != null)
            labelElementInstance.setFontText(message);
    }

    public void closeDialog() {

        if (dialogMenuInstance == null)
            return;

        this.dialogMenuInstance = menuManager.closeMenu(dialogMenuInstance);
        structureTableSystem.setMenusShown(true);
    }

    // Accessible \\

    public boolean isOpen() {
        return dialogMenuInstance != null;
    }
}
