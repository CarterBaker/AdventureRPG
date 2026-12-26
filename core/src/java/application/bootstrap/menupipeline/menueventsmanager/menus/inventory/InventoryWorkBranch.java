package application.bootstrap.menupipeline.menueventsmanager.menus.inventory;

import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.menupipeline.MenuSetting;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;
import engine.root.BranchPackage;

public class InventoryWorkBranch extends BranchPackage {

    /*
     * Works a piece by hand on a workshop station's open top: a tool carried over anything there it can work strikes
     * it each time the cursor has rubbed far enough, never faster than a hand could. The bare cursor held down on the
     * piece does the same with whichever tool at hand the work takes, or with none, as at a grindstone. A stroke is
     * WorkshopManager's, the same as one swung in the world. The piece being worked lies fast.
     */

    // Internal
    private InputManager inputManager;
    private WorkshopManager workshopManager;
    private InventoryContainerBranch inventoryContainerBranch;

    // State
    private StationStruct stationStruct;
    private boolean working;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.stationStruct = new StationStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.inputManager = get(InputManager.class);
        this.workshopManager = get(WorkshopManager.class);
        this.inventoryContainerBranch = get(InventoryContainerBranch.class);
    }

    // Update \\

    void update(InventorySessionInstance inventorySessionInstance) {

        this.working = findsWork(inventorySessionInstance);

        if (!working)
            return;

        WindowInstance windowInstance = inventorySessionInstance.getWindow();
        Input rawInput = inputManager.getRawInput(windowInstance);

        inventorySessionInstance.rub(
                (Math.abs(rawInput.getDeltaX()) + Math.abs(rawInput.getDeltaY())) / windowInstance.getHeight(),
                internal.getDeltaTime());

        if (inventorySessionInstance.getRubbedDistance() < MenuSetting.WORKSHOP_RUB_DISTANCE
                || inventorySessionInstance.getStrokeSeconds() < MenuSetting.WORKSHOP_RUB_SECONDS)
            return;

        boolean struck = workshopManager.strike(
                inventorySessionInstance.getPlayer(), stationStruct, getTool(inventorySessionInstance));

        inventorySessionInstance.restRubbing(struck || inventorySessionInstance.hasWorked());
    }

    private boolean findsWork(InventorySessionInstance inventorySessionInstance) {

        if (!inventorySessionInstance.isStation()
                || !inventorySessionInstance.isHolding()
                        && inventorySessionInstance.getDragMode() != InventoryDragMode.WORK)
            return false;

        inventorySessionInstance.fillStation(stationStruct);

        return workshopManager.place(inventorySessionInstance.getPlayer(), stationStruct)
                && workshopManager.takesStroke(stationStruct, getTool(inventorySessionInstance))
                && inventoryContainerBranch.pickSlot(
                        inventorySessionInstance, inventorySessionInstance.getView(InventoryContainer.CHEST),
                        inputManager.getHoverMouseX(inventorySessionInstance.getWindow()),
                        inputManager.getHoverMouseY(inventorySessionInstance.getWindow())) != null;
    }

    private ItemInstance getTool(InventorySessionInstance inventorySessionInstance) {
        return inventorySessionInstance.isHolding()
                ? inventorySessionInstance.getHeld().getItemInstance()
                : workshopManager.findTool(stationStruct);
    }

    // Accessible \\

    boolean isWorking(InventorySessionInstance inventorySessionInstance) {
        return working && inventorySessionInstance.isStation();
    }

    boolean isPiece(InventoryViewStruct inventoryViewStruct, ItemInstance itemInstance) {

        WorkInstance workInstance = inventoryViewStruct.getContainerItem().getWork();

        return workInstance != null && workInstance.getPiece() == itemInstance;
    }
}
