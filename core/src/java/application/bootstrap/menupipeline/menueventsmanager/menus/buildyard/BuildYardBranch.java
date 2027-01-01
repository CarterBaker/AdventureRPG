package application.bootstrap.menupipeline.menueventsmanager.menus.buildyard;

import application.bootstrap.craftingpipeline.build.BuildInstance;
import application.bootstrap.craftingpipeline.build.BuildPlanStruct;
import application.bootstrap.craftingpipeline.buildmanager.BuildManager;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;
import engine.util.mathematics.vectors.Vector3;

public class BuildYardBranch extends BranchPackage {

    /*
     * Runs the panel of whatever is being built, a ship in its yard or a house on its ground, the easy way to
     * everything a hammer does there. Activating one opens it: its stages with how far each has come, what is still
     * needed to finish and how much of it is at hand, and buttons that have the player's character add piece after
     * piece, send for whatever is lacking, take the work down again, or launch a vehicle once the last piece is on.
     * It looks around a few times a second and closes when activated again or walked away from.
     */

    // Internal
    private MenuManager menuManager;
    private PlayerManager playerManager;
    private InputManager inputManager;
    private BuildManager buildManager;
    private BuildMaterialManager buildMaterialManager;
    private ShopManager shopManager;

    // State
    private MenuInstance menuInstance;
    private EntityInstance playerEntityInstance;
    private BuildInstance buildInstance;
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
        this.buildManager = get(BuildManager.class);
        this.buildMaterialManager = get(BuildMaterialManager.class);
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

        if (activated || !buildManager.isStanding(buildInstance)
                || !buildManager.isBeside(playerEntityInstance, buildInstance)) {
            closeYard();
            return;
        }

        this.refreshSeconds += internal.getDeltaTime();

        if (refreshSeconds >= MenuSetting.WORKSHOP_REFRESH_SECONDS)
            refresh();
    }

    // Open / Close \\

    public BuildInstance findBuild(WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();
        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowID);

        return buildManager.findTarget(entityInstance, entityInstance.getEyePosition(eyeScratch),
                playerManager.getCameraForWindow(windowID).getDirection());
    }

    private void openYard(WindowInstance windowInstance) {

        this.buildInstance = findBuild(windowInstance);

        if (buildInstance == null)
            return;

        this.playerEntityInstance = playerManager.getPlayerForWindow(windowInstance.getWindowID());
        this.menuInstance = menuManager.openMenu(MenuSetting.MENU_BUILD_YARD, windowInstance);
        menuInstance.getEntryPoint(MenuSetting.ENTRY_BUILD_YARD_TITLE).setFontText(
                buildInstance.getPlan().getTitle());
        refresh();
    }

    public void closeYard() {

        if (menuInstance == null)
            return;

        menuManager.closeMenu(menuInstance);
        this.menuInstance = null;
        this.buildInstance = null;
    }

    // Refresh \\

    private void refresh() {

        this.refreshSeconds = 0f;
        buildManager.survey(playerEntityInstance, buildInstance);
        menuManager.ejectAll(menuInstance, MenuSetting.ENTRY_BUILD_YARD_LIST);
        injectStages();
        injectMaterials();
        writeButtons();
    }

    private void injectStages() {

        BuildPlanStruct buildPlanStruct = buildInstance.getPlan();
        int course = 1;

        for (int stage = 0; stage < buildPlanStruct.getStageCount(); stage++) {

            int first = course;

            while (course < buildPlanStruct.getCourseCount() && buildPlanStruct.getStageIndex(course) == stage)
                course++;

            if (course > first)
                injectRow(MenuSetting.MENU_BUILD_YARD_STAGE_ROW, buildPlanStruct.getStageTitle(stage),
                        String.format(MenuSetting.BUILD_YARD_FORMAT_STAGE,
                                Math.clamp(buildInstance.getFittedCount() - first, 0, course - first), course - first));
        }
    }

    private void injectMaterials() {

        if (buildInstance.isFinished())
            return;

        injectRow(MenuSetting.MENU_BUILD_YARD_STAGE_ROW, MenuSetting.BUILD_YARD_TEXT_NEEDED,
                MenuSetting.BUILD_YARD_TEXT_AT_HAND);

        for (short materialID = 1; materialID <= buildMaterialManager.getMaterialCount(); materialID++) {

            BuildMaterialHandle buildMaterialHandle = buildMaterialManager.getMaterialHandleFromMaterialID(materialID);
            float need = buildInstance.getPlan().resolveNeed(buildMaterialHandle, buildInstance.getFittedCount(),
                    buildInstance.getPlan().getCourseCount());

            if (need > 0f)
                injectRow(MenuSetting.MENU_BUILD_YARD_MATERIAL_ROW, buildMaterialHandle.getRecipeMaterial().getLabel(),
                        String.format(MenuSetting.WORKSHOP_FORMAT_KILOGRAMS,
                                buildManager.resolveAtHand(buildInstance, buildMaterialHandle), need));
        }
    }

    private void injectRow(String rowName, String name, String state) {

        ElementInstance rowElementInstance =
                menuManager.inject(menuInstance, MenuSetting.ENTRY_BUILD_YARD_LIST, rowName, row -> {
                });

        rowElementInstance.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_NAME).setFontText(name);
        rowElementInstance.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_STATE).setFontText(state);
    }

    private void writeButtons() {

        boolean working = buildInstance.getWorker() != null;

        write(MenuSetting.ENTRY_BUILD_YARD_MAIN_LABEL, working
                ? MenuSetting.WORKSHOP_ACTION_STOP
                : buildInstance.isFinished()
                        ? MenuSetting.BUILD_YARD_ACTION_LAUNCH
                        : MenuSetting.BUILD_YARD_ACTION_ADD);
        write(MenuSetting.ENTRY_BUILD_YARD_NOTE, buildManager.describe(playerEntityInstance, buildInstance));
        write(MenuSetting.ENTRY_BUILD_YARD_ORDER_LABEL, describeOrder());
        write(MenuSetting.ENTRY_BUILD_YARD_DOWN_LABEL, buildInstance.isBare()
                ? MenuSetting.BUILD_YARD_ACTION_CLEAR
                : MenuSetting.BUILD_YARD_ACTION_DOWN);
    }

    private String describeOrder() {

        if (!buildInstance.getStore().getOrderedItems().isEmpty())
            return MenuSetting.BUILD_YARD_TEXT_ORDERED;

        int price = buildManager.resolveOrderPrice(buildInstance);

        if (price == 0)
            return MenuSetting.BUILD_YARD_TEXT_SUPPLIED;

        stringBuilder.setLength(0);
        stringBuilder.append(MenuSetting.BUILD_YARD_ACTION_ORDER);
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

        if (buildInstance.isFinished() && buildInstance.getWorker() == null) {

            if (buildManager.finish(playerEntityInstance, buildInstance))
                closeYard();

            return;
        }

        buildManager.setWorking(buildInstance, playerEntityInstance, false);
        refresh();
    }

    public void pressOrder() {

        if (menuInstance == null)
            return;

        if (!buildManager.order(playerEntityInstance, buildInstance)
                && buildInstance.getStore().getOrderedItems().isEmpty()) {
            write(MenuSetting.ENTRY_BUILD_YARD_ORDER_LABEL, MenuSetting.BUILD_YARD_TEXT_POOR);
            this.refreshSeconds = -MenuSetting.BUILD_YARD_POOR_SECONDS;
            return;
        }

        refresh();
    }

    public void pressDown() {

        if (menuInstance == null)
            return;

        if (buildInstance.isBare()) {
            buildManager.clear(playerEntityInstance, buildInstance);
            closeYard();
            return;
        }

        buildManager.setWorking(buildInstance, playerEntityInstance, true);
        refresh();
    }
}
