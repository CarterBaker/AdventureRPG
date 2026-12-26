package application.bootstrap.menupipeline.menueventsmanager.menus.shipyard;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shipwrightpipeline.shipmaterial.ShipMaterialHandle;
import application.bootstrap.shipwrightpipeline.shipmaterialmanager.ShipMaterialManager;
import application.bootstrap.shipwrightpipeline.shipyard.YardInstance;
import application.bootstrap.shipwrightpipeline.shipyard.YardPlanStruct;
import application.bootstrap.shipwrightpipeline.shipyardmanager.ShipyardManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;
import engine.util.mathematics.vectors.Vector3;

public class ShipyardBranch extends BranchPackage {

    /*
     * Runs the panel of a building yard, the easy way to everything a hammer does there. Activating a yard opens it:
     * its stages with how far each has come, what is still needed to finish and how much of it is at hand, and buttons
     * that have the player's character add piece after piece, send for whatever is lacking, take the work down again,
     * or launch the vehicle once the last piece is on. It looks around a few times a second and closes when activated
     * again or walked away from.
     */

    // Internal
    private MenuManager menuManager;
    private PlayerManager playerManager;
    private InputManager inputManager;
    private ShipyardManager shipyardManager;
    private ShipMaterialManager shipMaterialManager;
    private ShopManager shopManager;

    // State
    private MenuInstance menuInstance;
    private EntityInstance playerEntityInstance;
    private YardInstance yardInstance;
    private float refreshSeconds;

    // Scratch
    private Vector3 eyeScratch;
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.eyeScratch = new Vector3();
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.playerManager = get(PlayerManager.class);
        this.inputManager = get(InputManager.class);
        this.shipyardManager = get(ShipyardManager.class);
        this.shipMaterialManager = get(ShipMaterialManager.class);
        this.shopManager = get(ShopManager.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        boolean activated = inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance);

        if (menuInstance == null) {

            if (activated && playerManager.isPlayingForWindow(windowInstance.getWindowID()))
                openYard(windowInstance);

            return;
        }

        if (activated || !shipyardManager.getYards().contains(yardInstance)
                || !shipyardManager.isBeside(playerEntityInstance, yardInstance)) {
            closeYard();
            return;
        }

        this.refreshSeconds += internal.getDeltaTime();

        if (refreshSeconds >= MenuSetting.WORKSHOP_REFRESH_SECONDS)
            refresh();
    }

    // Open / Close \\

    public YardInstance findYard(WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();
        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowID);

        return shipyardManager.findTarget(entityInstance, entityInstance.getEyePosition(eyeScratch),
                playerManager.getCameraForWindow(windowID).getDirection());
    }

    private void openYard(WindowInstance windowInstance) {

        this.yardInstance = findYard(windowInstance);

        if (yardInstance == null)
            return;

        this.playerEntityInstance = playerManager.getPlayerForWindow(windowInstance.getWindowID());
        this.menuInstance = menuManager.openMenu(MenuSetting.MENU_SHIPYARD, windowInstance);
        menuInstance.getEntryPoint(MenuSetting.ENTRY_SHIPYARD_TITLE).setFontText(
                yardInstance.getPlan().getFinishedVehicle().getDisplayName());
        refresh();
    }

    public void closeYard() {

        if (menuInstance == null)
            return;

        menuManager.closeMenu(menuInstance);
        this.menuInstance = null;
        this.yardInstance = null;
    }

    // Refresh \\

    private void refresh() {

        this.refreshSeconds = 0f;
        shipyardManager.survey(playerEntityInstance, yardInstance);
        menuManager.ejectAll(menuInstance, MenuSetting.ENTRY_SHIPYARD_LIST);
        injectStages();
        injectMaterials();
        writeButtons();
    }

    private void injectStages() {

        YardPlanStruct yardPlanStruct = yardInstance.getPlan();
        int course = 1;

        for (int stage = 0; stage < yardPlanStruct.getShipyard().getStageCount(); stage++) {

            int first = course;

            while (course < yardPlanStruct.getCourseCount() && yardPlanStruct.getStageIndex(course) == stage)
                course++;

            if (course > first)
                injectRow(MenuSetting.MENU_SHIPYARD_STAGE_ROW, yardPlanStruct.getShipyard().getStage(stage).getTitle(),
                        String.format(MenuSetting.SHIPYARD_FORMAT_STAGE,
                                Math.clamp(yardInstance.getFittedCount() - first, 0, course - first), course - first));
        }
    }

    private void injectMaterials() {

        if (yardInstance.isFinished())
            return;

        injectRow(MenuSetting.MENU_SHIPYARD_STAGE_ROW, MenuSetting.SHIPYARD_TEXT_NEEDED,
                MenuSetting.SHIPYARD_TEXT_AT_HAND);

        for (short materialID = 1; materialID <= shipMaterialManager.getMaterialCount(); materialID++) {

            ShipMaterialHandle shipMaterialHandle = shipMaterialManager.getMaterialHandleFromMaterialID(materialID);
            float need = yardInstance.resolveNeed(shipMaterialHandle, yardInstance.getFittedCount(),
                    yardInstance.getPlan().getCourseCount());

            if (need > 0f)
                injectRow(MenuSetting.MENU_SHIPYARD_MATERIAL_ROW, shipMaterialHandle.getRecipeMaterial().getLabel(),
                        String.format(MenuSetting.WORKSHOP_FORMAT_KILOGRAMS,
                                shipyardManager.resolveAtHand(yardInstance, shipMaterialHandle), need));
        }
    }

    private void injectRow(String rowName, String name, String state) {

        ElementInstance rowElementInstance =
                menuManager.inject(menuInstance, MenuSetting.ENTRY_SHIPYARD_LIST, rowName, row -> {
                });

        rowElementInstance.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_NAME).setFontText(name);
        rowElementInstance.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_STATE).setFontText(state);
    }

    private void writeButtons() {

        boolean working = yardInstance.getWorker() != null;

        write(MenuSetting.ENTRY_SHIPYARD_MAIN_LABEL, working
                ? MenuSetting.WORKSHOP_ACTION_STOP
                : yardInstance.isFinished() ? MenuSetting.SHIPYARD_ACTION_LAUNCH : MenuSetting.SHIPYARD_ACTION_ADD);
        write(MenuSetting.ENTRY_SHIPYARD_NOTE, shipyardManager.describe(playerEntityInstance, yardInstance));
        write(MenuSetting.ENTRY_SHIPYARD_ORDER_LABEL, describeOrder());
        write(MenuSetting.ENTRY_SHIPYARD_DOWN_LABEL, yardInstance.isBare()
                ? MenuSetting.SHIPYARD_ACTION_CLEAR
                : MenuSetting.SHIPYARD_ACTION_DOWN);
    }

    private String describeOrder() {

        if (!yardInstance.getOrderedItems().isEmpty())
            return MenuSetting.SHIPYARD_TEXT_ORDERED;

        int price = shipyardManager.resolveOrderPrice(yardInstance);

        if (price == 0)
            return MenuSetting.SHIPYARD_TEXT_SUPPLIED;

        stringBuilder.setLength(0);
        stringBuilder.append(MenuSetting.SHIPYARD_ACTION_ORDER);
        shopManager.appendMoney(price, stringBuilder);

        return stringBuilder.toString();
    }

    private void write(int entry, String text) {
        menuInstance.getEntryPoint(entry).setFontText(text);
    }

    // Actions \\

    public void pressMain() {

        if (menuInstance == null)
            return;

        if (yardInstance.isFinished() && yardInstance.getWorker() == null) {

            if (shipyardManager.launch(playerEntityInstance, yardInstance))
                closeYard();

            return;
        }

        shipyardManager.setWorking(yardInstance, playerEntityInstance, false);
        refresh();
    }

    public void pressOrder() {

        if (menuInstance == null)
            return;

        if (!shipyardManager.order(playerEntityInstance, yardInstance)
                && yardInstance.getOrderedItems().isEmpty()) {
            write(MenuSetting.ENTRY_SHIPYARD_ORDER_LABEL, MenuSetting.SHIPYARD_TEXT_POOR);
            this.refreshSeconds = -MenuSetting.SHIPYARD_POOR_SECONDS;
            return;
        }

        refresh();
    }

    public void pressDown() {

        if (menuInstance == null)
            return;

        if (yardInstance.isBare()) {
            shipyardManager.clear(playerEntityInstance, yardInstance);
            closeYard();
            return;
        }

        shipyardManager.setWorking(yardInstance, playerEntityInstance, true);
        refresh();
    }
}
