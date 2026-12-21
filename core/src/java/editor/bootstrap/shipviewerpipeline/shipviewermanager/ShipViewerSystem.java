package editor.bootstrap.shipviewerpipeline.shipviewermanager;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDraftStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import editor.bootstrap.shipviewerpipeline.ShipViewerSetting;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipViewerSystem extends SystemPackage implements ViewCameraSubject {

    /*
     * Finds the ship the Ship Viewer shows and lays out what is drawn of it:
     * a vehicle in the palette, looked up again whenever the choice or the
     * palette changes, as a ship saved again replaces its type and frees the
     * old one's meshes; or the ship on the Shipwright's table, built afresh
     * into a draft of the viewer's own whenever its sheet rests, so every
     * change shows without saving. Either way it keeps the meshes drawn at
     * rest, every part but the anchor cables, the cargo standing in the ship,
     * its bounds and how many decks it has; the
     * draft's meshes are freed once a vehicle is chosen instead. The
     * deck shown is kept here too: every deck, or one and those under it,
     * the rest cut away. Nothing is looked up while the choice rests.
     */

    // Internal
    private VehicleManager vehicleManager;
    private ShipViewerManager shipViewerManager;
    private ShipwrightManager shipwrightManager;

    // Draft
    private ShipDraftStruct shipDraftStruct;
    private int draftSurveyRevision;

    // Shown
    private ObjectArrayList<MeshInstance> meshes;
    private ObjectArrayList<FurnishingSlotStruct> cargo;
    private String displayName;
    private int partCount;
    private boolean shown;
    private int minX;
    private int minY;
    private int minZ;
    private int maxX;
    private int maxY;
    private int maxZ;
    private int deckCount;
    private int chosenRevision;
    private int paletteRevision;
    private int revision;

    // Cutaway
    private int deck;

    // Internal \\

    @Override
    protected void create() {

        // Draft
        this.shipDraftStruct = new ShipDraftStruct();
        this.draftSurveyRevision = EngineSetting.INDEX_NOT_FOUND;

        // Shown
        this.meshes = new ObjectArrayList<>();
        this.cargo = new ObjectArrayList<>();
        this.chosenRevision = EngineSetting.INDEX_NOT_FOUND;
        this.paletteRevision = EngineSetting.INDEX_NOT_FOUND;

        // Cutaway
        this.deck = ShipViewerSetting.DECK_ALL;
    }

    @Override
    protected void get() {

        this.vehicleManager = get(VehicleManager.class);
        this.shipViewerManager = get(ShipViewerManager.class);
        this.shipwrightManager = get(ShipwrightManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        ShipwrightSessionInstance shipwrightSessionInstance = shipViewerManager.getSession();

        if (shipwrightSessionInstance != null) {
            updateDraft(shipwrightSessionInstance);
            return;
        }

        int chosen = shipViewerManager.getRevision();
        int palette = vehicleManager.getPaletteRevision();

        if (chosen == chosenRevision && palette == paletteRevision)
            return;

        this.chosenRevision = chosen;
        this.paletteRevision = palette;
        this.draftSurveyRevision = EngineSetting.INDEX_NOT_FOUND;

        shipwrightManager.releaseDraft(shipDraftStruct);

        String vehicleName = shipViewerManager.getVehicleName();

        if (vehicleName != null && vehicleManager.hasVehicle(vehicleName))
            showVehicle(vehicleManager.getVehicleHandleFromVehicleName(vehicleName));
        else
            clearShown();

        this.revision++;
    }

    private void updateDraft(ShipwrightSessionInstance shipwrightSessionInstance) {

        int chosen = shipViewerManager.getRevision();

        if (chosen == chosenRevision && shipwrightSessionInstance.getSurveyRevision() == draftSurveyRevision)
            return;

        this.chosenRevision = chosen;
        this.paletteRevision = EngineSetting.INDEX_NOT_FOUND;
        this.draftSurveyRevision = shipwrightSessionInstance.getSurveyRevision();

        shipwrightManager.buildDraft(shipwrightSessionInstance, shipDraftStruct);
        showDraft();
        this.revision++;
    }

    // Shown \\

    private void showVehicle(VehicleHandle vehicleHandle) {

        clearShown();
        meshes.addAll(vehicleHandle.getHullMeshes());

        for (int partIndex = 0; partIndex < vehicleHandle.getPartCount(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = vehicleHandle.getPart(partIndex);

            if (!vehiclePartStruct.getRole().isStatic())
                meshes.addAll(vehiclePartStruct.getMeshes());

            includeDeck(vehiclePartStruct);
        }

        for (int slot = 0; slot < vehicleHandle.getCargoSlotCount(); slot++)
            cargo.add(vehicleHandle.getCargoSlot(slot));

        this.displayName = vehicleHandle.getDisplayName();
        this.partCount = vehicleHandle.getPartCount();
        this.minX = vehicleHandle.getMinX();
        this.minY = vehicleHandle.getMinY();
        this.minZ = vehicleHandle.getMinZ();
        this.maxX = vehicleHandle.getMaxX();
        this.maxY = vehicleHandle.getMaxY();
        this.maxZ = vehicleHandle.getMaxZ();
        this.shown = true;
        clampDeck();
    }

    private void showDraft() {

        clearShown();

        ShipLayoutStruct shipLayoutStruct = shipDraftStruct.getLayout();
        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();

        if (parts.isEmpty())
            return;

        meshes.addAll(shipDraftStruct.getMeshes());
        cargo.addAll(shipLayoutStruct.getCargoSlots());
        this.minX = Integer.MAX_VALUE;
        this.minY = Integer.MAX_VALUE;
        this.minZ = Integer.MAX_VALUE;
        this.maxX = Integer.MIN_VALUE;
        this.maxY = Integer.MIN_VALUE;
        this.maxZ = Integer.MIN_VALUE;

        for (int i = 0; i < parts.size(); i++) {

            VehiclePartStruct vehiclePartStruct = parts.get(i);

            this.minX = Math.min(minX, vehiclePartStruct.getMinX());
            this.minY = Math.min(minY, vehiclePartStruct.getMinY());
            this.minZ = Math.min(minZ, vehiclePartStruct.getMinZ());
            this.maxX = Math.max(maxX, vehiclePartStruct.getMaxX());
            this.maxY = Math.max(maxY, vehiclePartStruct.getMaxY());
            this.maxZ = Math.max(maxZ, vehiclePartStruct.getMaxZ());
        }

        this.displayName = shipDraftStruct.getDisplayName().isEmpty()
                ? ShipViewerSetting.STATUS_UNNAMED
                : shipDraftStruct.getDisplayName();
        this.partCount = parts.size();
        this.deckCount = shipDraftStruct.getDeckCount();
        this.shown = true;
        clampDeck();
    }

    private void clearShown() {

        meshes.clear();
        cargo.clear();
        this.shown = false;
        this.partCount = 0;
        this.deckCount = 0;
    }

    private void includeDeck(VehiclePartStruct vehiclePartStruct) {

        if (vehiclePartStruct.getRole() != VehiclePartRole.HULL)
            return;

        int layers = vehiclePartStruct.getMaxY() / ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;

        this.deckCount = Math.max(deckCount, (Math.max(1, layers) - 1) / ShipwrightSetting.SHIP_DECK_HEIGHT + 1);
    }

    // Cutaway \\

    public void stepDeck(int step) {

        if (!shown)
            return;

        int top = deckCount - 1;
        int current = deck == ShipViewerSetting.DECK_ALL ? deckCount : deck;

        this.deck = Math.clamp(current + step, 0, deckCount);

        if (deck > top)
            this.deck = ShipViewerSetting.DECK_ALL;

        this.revision++;
    }

    private void clampDeck() {
        if (deck >= deckCount)
            this.deck = ShipViewerSetting.DECK_ALL;
    }

    // Accessible \\

    @Override
    public boolean isShown() {
        return shown;
    }

    public String getVehicleName() {
        return shipViewerManager.getSession() != null ? null : shipViewerManager.getVehicleName();
    }

    public boolean isDraft() {
        return shipViewerManager.getSession() != null;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getPartCount() {
        return partCount;
    }

    public ObjectArrayList<MeshInstance> getMeshes() {
        return meshes;
    }

    public ObjectArrayList<FurnishingSlotStruct> getCargo() {
        return cargo;
    }

    @Override
    public float getCenter(int axis) {

        float scale = EngineSetting.HALF / EngineSetting.SUB_VOXEL_RESOLUTION;

        return switch (axis) {
            case EngineSetting.AXIS_X -> (minX + maxX) * scale;
            case EngineSetting.AXIS_Y -> (minY + maxY) * scale;
            default -> (minZ + maxZ) * scale;
        };
    }

    @Override
    public float getBoundingRadius() {

        float scale = EngineSetting.HALF / EngineSetting.SUB_VOXEL_RESOLUTION;
        float x = (maxX - minX) * scale;
        float y = (maxY - minY) * scale;
        float z = (maxZ - minZ) * scale;

        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    public int getDeckCount() {
        return deckCount;
    }

    public int getDeck() {
        return deck;
    }

    public float getCutawayHeight() {

        if (deck == ShipViewerSetting.DECK_ALL)
            return EditorSetting.ITEM_VIEWER_CUTAWAY_NONE;

        return (deck + 1) * ShipwrightSetting.SHIP_DECK_HEIGHT * GeometrySetting.SUB_BLOCK_SIZE
                - ShipViewerSetting.CUTAWAY_EPSILON;
    }

    public int getRevision() {
        return revision;
    }
}
