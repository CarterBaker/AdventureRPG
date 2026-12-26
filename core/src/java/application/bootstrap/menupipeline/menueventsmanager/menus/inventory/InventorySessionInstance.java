package application.bootstrap.menupipeline.menueventsmanager.menus.inventory;

import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector3;

public class InventorySessionInstance extends InstancePackage {

    /*
     * One window's open inventory — the character's own, or a container opened
     * where it lies, in the world, aboard a vehicle or on one of the dead.
     * Holds the player it belongs to, the scene menu whose surface lies under
     * every other inventory menu, the equipment menu and the slot element for
     * every equipment slot when the character is shown, a view for each
     * container that can be open, the world item or cargo opened if any, the
     * item carried under the cursor, the drop that item would make where the
     * cursor is, the item under the cursor, and the item whose details are on
     * show. The shown revisions say which state of the inventory and the
     * backpack's contents the slots show, and which state of the character and
     * how far through its level the statistics show, and the preview's zoom and
     * focus say how close and where the character is framed. The camera
     * direction the inventory opened with is handed back when it closes. At a
     * workshop station the container opened is the station, and moves with the
     * piece worked on; rubbing is how far the cursor has gone over the piece
     * since the last stroke and when that was, and whether the tool carried has
     * worked at all, so it goes back where it came from when let go.
     */

    // Window
    private WindowInstance windowInstance;
    private EntityInstance playerEntityInstance;
    private Vector3 cameraDirection;

    // Menus
    private MenuInstance sceneMenuInstance;
    private MenuInstance equipmentMenuInstance;

    // Equipment
    private ElementInstance[] slot2Element;
    private int shownRevision;
    private int shownContentRevision;
    private int shownStatRevision;
    private double shownProgress;

    // Containers
    private InventoryViewStruct[] views;
    private WorldItemInstance chestWorldItemInstance;
    private VehicleCargoInstance chestVehicleCargoInstance;
    private VehicleInstance chestVehicleInstance;
    private RemainsInstance chestRemainsInstance;

    // Drag
    private InventoryDragMode dragMode;
    private InventoryHeldStruct inventoryHeldStruct;

    // Drop
    private InventoryViewStruct dropInventoryViewStruct;
    private int dropX;
    private int dropY;
    private int dropZ;
    private boolean dropValid;

    // Details
    private ItemInstance hoveredItemInstance;
    private ItemInstance detailedItemInstance;
    private boolean detailsShown;

    // Preview
    private float previewZoom;
    private float previewFocus;

    // Cover
    private boolean covered;

    // Rubbing
    private float rubbedDistance;
    private float strokeSeconds;
    private boolean worked;

    // Close
    private boolean closeArmed;

    // Internal \\

    @Override
    protected void create() {

        // Window
        this.cameraDirection = new Vector3();

        // Equipment
        this.slot2Element = new ElementInstance[0];

        // Containers
        this.views = new InventoryViewStruct[InventoryContainer.VALUES.length];

        for (InventoryContainer inventoryContainer : InventoryContainer.VALUES)
            this.views[inventoryContainer.ordinal()] = new InventoryViewStruct(inventoryContainer);
    }

    // Constructor \\

    public void constructor(
            WindowInstance windowInstance,
            EntityInstance playerEntityInstance,
            Vector3 cameraDirection,
            MenuInstance sceneMenuInstance,
            MenuInstance equipmentMenuInstance,
            WorldItemInstance chestWorldItemInstance,
            VehicleCargoInstance chestVehicleCargoInstance,
            VehicleInstance chestVehicleInstance,
            RemainsInstance chestRemainsInstance) {

        // Window
        this.windowInstance = windowInstance;
        this.playerEntityInstance = playerEntityInstance;
        this.cameraDirection.set(cameraDirection);

        // Menus
        this.sceneMenuInstance = sceneMenuInstance;
        this.equipmentMenuInstance = equipmentMenuInstance;

        // Equipment
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownContentRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownStatRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownProgress = EngineSetting.INDEX_NOT_FOUND;

        // Containers
        this.chestWorldItemInstance = chestWorldItemInstance;
        this.chestVehicleCargoInstance = chestVehicleCargoInstance;
        this.chestVehicleInstance = chestVehicleInstance;
        this.chestRemainsInstance = chestRemainsInstance;

        // Drag
        this.dragMode = InventoryDragMode.NONE;

        // Preview
        this.previewZoom = ItemSetting.INVENTORY_PREVIEW_ZOOM_MIN;
        this.previewFocus = RenderSetting.CHARACTER_PREVIEW_CENTER_HEIGHT;
    }

    // Drop \\

    public void setDrop(
            InventoryViewStruct dropInventoryViewStruct,
            int dropX,
            int dropY,
            int dropZ,
            boolean dropValid) {

        this.dropInventoryViewStruct = dropInventoryViewStruct;
        this.dropX = dropX;
        this.dropY = dropY;
        this.dropZ = dropZ;
        this.dropValid = dropValid;
    }

    public void clearDrop() {

        this.dropInventoryViewStruct = null;
        this.dropValid = false;
    }

    // Station \\

    public void moveChest(StationStruct stationStruct) {

        this.chestWorldItemInstance = stationStruct.getWorldItem();
        this.chestVehicleCargoInstance = stationStruct.getCargo();
        this.chestVehicleInstance = stationStruct.getVehicle();
    }

    public void fillStation(StationStruct stationStruct) {
        if (isChestAboard())
            stationStruct.setCargo(chestVehicleInstance, chestVehicleCargoInstance);
        else
            stationStruct.setWorldItem(chestWorldItemInstance);
    }

    public void showStationNote(String text) {

        MenuInstance panelMenuInstance = getView(InventoryContainer.CHEST).getPanelMenu();

        if (panelMenuInstance != null)
            panelMenuInstance.getEntryPoint(MenuSetting.ENTRY_STATION_NOTE).setFontText(text);
    }

    public boolean isStation() {
        return hasChest() && getView(InventoryContainer.CHEST).isStation();
    }

    // Rubbing \\

    public void rub(float distance, float seconds) {

        this.rubbedDistance += distance;
        this.strokeSeconds += seconds;
    }

    public void restRubbing(boolean worked) {

        this.rubbedDistance = 0f;
        this.strokeSeconds = 0f;
        this.worked = worked;
    }

    // Accessible \\

    public WindowInstance getWindow() {
        return windowInstance;
    }

    public EntityInstance getPlayer() {
        return playerEntityInstance;
    }

    public InventoryHandle getInventory() {
        return playerEntityInstance.getInventoryHandle();
    }

    public Vector3 getCameraDirection() {
        return cameraDirection;
    }

    public MenuInstance getSceneMenu() {
        return sceneMenuInstance;
    }

    public boolean hasEquipment() {
        return equipmentMenuInstance != null;
    }

    public MenuInstance getEquipmentMenu() {
        return equipmentMenuInstance;
    }

    public void prepareSlotElements(int boxCount) {
        this.slot2Element = new ElementInstance[boxCount];
    }

    public ElementInstance getSlotElement(EquipmentBoxStruct equipmentBoxStruct) {

        int boxIndex = equipmentBoxStruct.getBoxIndex();

        return boxIndex < slot2Element.length ? slot2Element[boxIndex] : null;
    }

    public void setSlotElement(EquipmentBoxStruct equipmentBoxStruct, ElementInstance slotElementInstance) {
        slot2Element[equipmentBoxStruct.getBoxIndex()] = slotElementInstance;
    }

    public int getShownRevision() {
        return shownRevision;
    }

    public void setShownRevision(int shownRevision) {
        this.shownRevision = shownRevision;
    }

    public int getShownContentRevision() {
        return shownContentRevision;
    }

    public void setShownContentRevision(int shownContentRevision) {
        this.shownContentRevision = shownContentRevision;
    }

    public boolean isCovered() {
        return covered;
    }

    public void setCovered(boolean covered) {
        this.covered = covered;
    }

    public int getShownStatRevision() {
        return shownStatRevision;
    }

    public void setShownStatRevision(int shownStatRevision) {
        this.shownStatRevision = shownStatRevision;
    }

    public double getShownProgress() {
        return shownProgress;
    }

    public void setShownProgress(double shownProgress) {
        this.shownProgress = shownProgress;
    }

    public InventoryViewStruct getView(InventoryContainer inventoryContainer) {
        return views[inventoryContainer.ordinal()];
    }

    public InventoryViewStruct[] getViews() {
        return views;
    }

    public boolean hasChest() {
        return chestWorldItemInstance != null || chestVehicleCargoInstance != null || chestRemainsInstance != null;
    }

    public boolean isChestAboard() {
        return chestVehicleCargoInstance != null;
    }

    public WorldItemInstance getChestWorldItem() {
        return chestWorldItemInstance;
    }

    public VehicleCargoInstance getChestCargo() {
        return chestVehicleCargoInstance;
    }

    public VehicleInstance getChestVehicle() {
        return chestVehicleInstance;
    }

    public RemainsInstance getChestRemains() {
        return chestRemainsInstance;
    }

    public InventoryDragMode getDragMode() {
        return dragMode;
    }

    public void setDragMode(InventoryDragMode dragMode) {
        this.dragMode = dragMode;
    }

    public boolean isHolding() {
        return inventoryHeldStruct != null;
    }

    public InventoryHeldStruct getHeld() {
        return inventoryHeldStruct;
    }

    public void setHeld(InventoryHeldStruct inventoryHeldStruct) {
        this.inventoryHeldStruct = inventoryHeldStruct;
    }

    public boolean hasDrop() {
        return dropInventoryViewStruct != null;
    }

    public InventoryViewStruct getDropView() {
        return dropInventoryViewStruct;
    }

    public int getDropX() {
        return dropX;
    }

    public int getDropY() {
        return dropY;
    }

    public int getDropZ() {
        return dropZ;
    }

    public boolean isDropValid() {
        return dropValid;
    }

    public ItemInstance getHoveredItem() {
        return hoveredItemInstance;
    }

    public void setHoveredItem(ItemInstance hoveredItemInstance) {
        this.hoveredItemInstance = hoveredItemInstance;
    }

    public ItemInstance getDetailedItem() {
        return detailedItemInstance;
    }

    public boolean isDetailsShown() {
        return detailsShown;
    }

    public void setDetailedItem(ItemInstance detailedItemInstance) {

        this.detailedItemInstance = detailedItemInstance;
        this.detailsShown = true;
    }

    public void invalidateDetails() {
        this.detailsShown = false;
    }

    public float getPreviewZoom() {
        return previewZoom;
    }

    public void setPreviewZoom(float previewZoom) {
        this.previewZoom = previewZoom;
    }

    public float getPreviewFocus() {
        return previewFocus;
    }

    public void setPreviewFocus(float previewFocus) {
        this.previewFocus = previewFocus;
    }

    public float getRubbedDistance() {
        return rubbedDistance;
    }

    public float getStrokeSeconds() {
        return strokeSeconds;
    }

    public boolean hasWorked() {
        return worked;
    }

    public boolean isCloseArmed() {
        return closeArmed;
    }

    public void setCloseArmed(boolean closeArmed) {
        this.closeArmed = closeArmed;
    }
}
