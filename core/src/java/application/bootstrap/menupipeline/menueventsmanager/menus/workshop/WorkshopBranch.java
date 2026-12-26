package application.bootstrap.menupipeline.menueventsmanager.menus.workshop;

import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventorySessionInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorkshopBranch extends BranchPackage {

    /*
     * Runs the crafting panel beside a workshop station opened from the inventory, the easy way to everything the
     * station can do: a list of what can be made, mended or taken apart there, what the chosen thing takes and which
     * of it is at hand, and a button that has the player's character do every step of it, or one that only lays it out
     * for the player's own hands. While something is on the station the same buttons put it down or hand it over
     * between the two. The panel looks around a few times a second, says over the station what comes next, and follows
     * the piece as it moves from one station to the next. The rows are WorkshopListBranch's and the details
     * WorkshopDetailBranch's.
     */

    // Internal
    private MenuManager menuManager;
    private InventoryBranch inventoryBranch;
    private WorkshopManager workshopManager;
    private WorkshopListBranch workshopListBranch;
    private WorkshopDetailBranch workshopDetailBranch;

    // State
    private WorkshopSessionInstance workshopSessionInstance;
    private float refreshSeconds;

    // Values
    private MenuColorStruct activeTabMenuColorStruct;
    private MenuColorStruct activeTabLabelMenuColorStruct;
    private MenuColorStruct idleMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Values
        this.activeTabMenuColorStruct = new MenuColorStruct(MenuSetting.WORKSHOP_TAB_ACTIVE_COLOR);
        this.activeTabLabelMenuColorStruct = new MenuColorStruct(MenuSetting.WORKSHOP_TAB_ACTIVE_LABEL_COLOR);
        this.idleMenuColorStruct = new MenuColorStruct(MenuSetting.WORKSHOP_IDLE_COLOR);
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.inventoryBranch = get(InventoryBranch.class);
        this.workshopManager = get(WorkshopManager.class);
        this.workshopListBranch = get(WorkshopListBranch.class);
        this.workshopDetailBranch = get(WorkshopDetailBranch.class);
    }

    @Override
    protected void update() {

        InventorySessionInstance inventorySessionInstance = inventoryBranch.getSession();

        if (inventorySessionInstance == null || !inventorySessionInstance.isStation()) {
            closeMenu();
            return;
        }

        if (workshopSessionInstance == null)
            openMenu(inventorySessionInstance);

        inventorySessionInstance.fillStation(workshopSessionInstance.getStation());

        if (!workshopManager.place(workshopSessionInstance.getPlayer(), workshopSessionInstance.getStation()))
            return;

        cover(inventorySessionInstance.isCovered());
        follow();
        this.refreshSeconds += internal.getDeltaTime();

        if (refreshSeconds < MenuSetting.WORKSHOP_REFRESH_SECONDS)
            return;

        this.refreshSeconds = 0f;
        refresh(inventorySessionInstance);
    }

    // Open / Close \\

    private void openMenu(InventorySessionInstance inventorySessionInstance) {

        this.workshopSessionInstance = create(WorkshopSessionInstance.class);
        workshopSessionInstance.constructor(
                inventorySessionInstance.getWindow(),
                inventorySessionInstance.getPlayer(),
                menuManager.openMenu(MenuSetting.MENU_WORKSHOP, inventorySessionInstance.getWindow()));
        this.refreshSeconds = MenuSetting.WORKSHOP_REFRESH_SECONDS;
        populateTabs();
    }

    private void closeMenu() {

        if (workshopSessionInstance == null)
            return;

        menuManager.closeMenu(workshopSessionInstance.getMenu());
        this.workshopSessionInstance = null;
    }

    private void cover(boolean covered) {

        MenuInstance menuInstance = workshopSessionInstance.getMenu();

        if (menuInstance.isVisible() != covered)
            return;

        if (covered)
            menuInstance.hide();
        else
            menuInstance.show();
    }

    // Follow \\

    private void follow() {

        StationStruct stationStruct = workshopSessionInstance.getStation();
        WorkInstance workInstance = workshopManager.findWork(stationStruct);
        WorkInstance followedWorkInstance = workshopSessionInstance.getFollowedWork();

        if (workInstance != null || followedWorkInstance == null) {
            workshopSessionInstance.setFollowedWork(workInstance);
            return;
        }

        ObjectArrayList<StationStruct> stations = workshopManager.getStations();

        for (int i = 0; i < stations.size(); i++)
            if (workshopManager.findWork(stations.get(i)) == followedWorkInstance) {
                inventoryBranch.moveTo(stations.get(i));
                workshopSessionInstance.invalidate();
                return;
            }

        workshopSessionInstance.setFollowedWork(null);
    }

    // Refresh \\

    private void refresh(InventorySessionInstance inventorySessionInstance) {

        StationStruct stationStruct = workshopSessionInstance.getStation();

        inventorySessionInstance.showStationNote(
                workshopManager.describe(workshopSessionInstance.getPlayer(), stationStruct, true));
        workshopManager.survey(workshopSessionInstance.getPlayer(), stationStruct);
        workshopListBranch.refresh(workshopSessionInstance);

        if (workshopDetailBranch.refresh(workshopSessionInstance))
            refreshButtons();
    }

    private void refreshButtons() {

        WorkInstance workInstance = workshopManager.findWork(workshopSessionInstance.getStation());
        boolean ready = workInstance != null || workshopDetailBranch.isReady(workshopSessionInstance);

        write(MenuSetting.ENTRY_WORKSHOP_MAIN_BUTTON, MenuSetting.ENTRY_WORKSHOP_MAIN_LABEL,
                workInstance != null
                        ? MenuSetting.WORKSHOP_ACTION_STOP
                        : workshopSessionInstance.getTab().getAction(),
                ready);
        write(MenuSetting.ENTRY_WORKSHOP_HAND_BUTTON, MenuSetting.ENTRY_WORKSHOP_HAND_LABEL,
                workInstance != null && !workInstance.isAutomatic()
                        ? MenuSetting.WORKSHOP_ACTION_FOR_ME
                        : MenuSetting.WORKSHOP_ACTION_BY_HAND,
                ready);
    }

    private void write(int buttonEntry, int labelEntry, String text, boolean ready) {

        workshopSessionInstance.getMenu().getEntryPoint(buttonEntry)
                .setColorOverride(ready ? null : idleMenuColorStruct);
        workshopSessionInstance.getMenu().getEntryPoint(labelEntry).setFontText(text);
    }

    // Tabs \\

    public void selectTab(String tabName) {

        if (workshopSessionInstance == null)
            return;

        workshopSessionInstance.showTab(WorkshopTab.valueOf(tabName));
        workshopSessionInstance.getMenu().getEntryPoint(MenuSetting.ENTRY_WORKSHOP_LIST).setScrollY(0f);
        populateTabs();
        refreshSoon();
    }

    private void populateTabs() {

        menuManager.ejectAll(workshopSessionInstance.getMenu(), MenuSetting.ENTRY_WORKSHOP_TABS);

        for (WorkshopTab workshopTab : WorkshopTab.VALUES)
            menuManager.inject(workshopSessionInstance.getMenu(), MenuSetting.ENTRY_WORKSHOP_TABS,
                    MenuSetting.MENU_WORKSHOP_TAB, button -> {
                        ElementInstance labelElementInstance =
                                button.findChildById(MenuSetting.ELEMENT_WORKSHOP_TAB_LABEL);

                        button.setActionArgOverride(workshopTab.name());
                        labelElementInstance.setFontText(workshopTab.getTitle());

                        if (workshopTab != workshopSessionInstance.getTab())
                            return;

                        button.setColorOverride(activeTabMenuColorStruct);
                        labelElementInstance.setColorOverride(activeTabLabelMenuColorStruct);
                    });
    }

    // Choices \\

    public void chooseRecipe(String recipeID) {

        if (workshopSessionInstance == null)
            return;

        workshopListBranch.chooseRecipe(workshopSessionInstance, Integer.parseInt(recipeID));
        refreshSoon();
    }

    public void chooseItem(String index) {

        if (workshopSessionInstance == null)
            return;

        workshopListBranch.chooseItem(workshopSessionInstance, Integer.parseInt(index));
        refreshSoon();
    }

    public void stepLook(String argument) {

        if (workshopSessionInstance == null)
            return;

        workshopDetailBranch.stepLook(workshopSessionInstance, argument);
        refreshSoon();
    }

    public void stepCount(String step) {

        if (workshopSessionInstance == null)
            return;

        workshopDetailBranch.stepCount(workshopSessionInstance, Integer.parseInt(step));
        refreshSoon();
    }

    // Actions \\

    public void pressMain() {

        if (workshopSessionInstance == null)
            return;

        if (workshopManager.findWork(workshopSessionInstance.getStation()) != null)
            workshopManager.giveUp(workshopSessionInstance.getPlayer(), workshopSessionInstance.getStation());
        else
            order(true);

        workshopSessionInstance.invalidate();
        refreshSoon();
    }

    public void pressHand() {

        if (workshopSessionInstance == null)
            return;

        WorkInstance workInstance = workshopManager.findWork(workshopSessionInstance.getStation());

        if (workInstance != null)
            workshopManager.handOver(
                    workshopSessionInstance.getPlayer(), workshopSessionInstance.getStation(),
                    !workInstance.isAutomatic());
        else
            order(false);

        workshopSessionInstance.invalidate();
        refreshSoon();
    }

    private void order(boolean automatic) {

        if (workshopSessionInstance.getRecipeHandle() == null)
            return;

        StationStruct startStationStruct = workshopSessionInstance.getTab() == WorkshopTab.MAKE
                ? workshopManager.order(
                        workshopSessionInstance.getPlayer(), workshopSessionInstance.getStation(),
                        workshopSessionInstance.getRecipeHandle(), workshopSessionInstance.getBatchCount(),
                        workshopSessionInstance.getLook(), automatic)
                : workshopManager.orderTending(
                        workshopSessionInstance.getPlayer(), workshopSessionInstance.getStation(),
                        workshopSessionInstance.getTab().getWorkKind(), workshopSessionInstance.getItemInstance(),
                        automatic);

        if (startStationStruct == null)
            return;

        workshopSessionInstance.setFollowedWork(workshopManager.findWork(startStationStruct));

        if (workshopSessionInstance.getTab() != WorkshopTab.MAKE)
            workshopSessionInstance.choose(null, null);
    }

    private void refreshSoon() {
        this.refreshSeconds = MenuSetting.WORKSHOP_REFRESH_SECONDS;
    }

    // Accessible \\

    public WorkshopSessionInstance getSession() {
        return workshopSessionInstance;
    }
}
