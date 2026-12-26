package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftAssetWriter;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignManager;
import application.bootstrap.shipwrightpipeline.shipstylemanager.ShipStyleManager;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipClimb;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDesignTarget;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDraftStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMachine;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOctantGridStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOpening;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPreviewStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipWall;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTab;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTool;
import application.bootstrap.shipwrightpipeline.shipyardmanager.ShipyardManager;
import application.bootstrap.shipwrightpipeline.util.ShipBlueprintArpgUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipwrightManager extends ManagerPackage {

    /*
     * Owns the drafting table, the one shipwright the editor and the game share, and with it every vehicle there is: no
     * vehicle is written by hand. Every vehicle the editor drew into the assets is loaded at boot and every one the
     * player drew into their saves once the game is up, each compiled and registered as a vehicle, so any of them can
     * be built in a yard; a ship saved at a table is registered again at once. A drafting table in use is a session
     * opened here, writing to the assets or to the saves, and every change it makes is worked through
     * ShipwrightEditBranch, compiled through ShipwrightCompileBranch at once and drawn through ShipwrightDraftBranch;
     * what stands under the cursor, and why the thing in hand could not be set down there, is found through
     * ShipwrightInspectBranch whenever the table changes; measuring it through ShipwrightSurveyBranch meshes the whole
     * ship, so that waits until the drawing has rested a moment, keeping every stroke and press free of a hitch. A new
     * ship starts as a blank sheet, its bottom deck waiting to be drawn. A ship must be named, buildable, within the
     * triangle limit — at boot as at the table — and fitted with a helm to steer by and a capstan to weigh the anchors
     * it always carries to be saved, and saved to be launched; a ship that would capsize may still be saved, the table
     * having said so; a save says where the file was written, or why it was not. Whether unsaved work may be thrown
     * away is asked by the table before it starts or opens another ship. A table writing to the assets hands each ship
     * to the asset writer set on it, so the editor checks and records the write as it does every content file; with
     * none set the file is written directly.
     */

    // Internal
    private VehicleManager vehicleManager;
    private MeshManager meshManager;
    private FurnishingManager furnishingManager;
    private ShipStyleManager shipStyleManager;
    private ShipDesignManager shipDesignManager;
    private ShipyardManager shipyardManager;

    // Branches
    private ShipwrightCompileBranch shipwrightCompileBranch;
    private ShipwrightSurveyBranch shipwrightSurveyBranch;
    private ShipwrightDraftBranch shipwrightDraftBranch;
    private ShipwrightLibraryBranch shipwrightLibraryBranch;
    private ShipwrightEditBranch shipwrightEditBranch;
    private ShipwrightRigBranch shipwrightRigBranch;
    private ShipwrightInspectBranch shipwrightInspectBranch;
    private ShipwrightPreviewBranch shipwrightPreviewBranch;

    // Furnishing
    private ObjectArrayList<String> furnishingNames;
    private ObjectArrayList<String> furnishingSections;

    // Layout
    private ShipLayoutStruct contentShipLayoutStruct;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        create(ShipwrightHullBranch.class);
        this.shipwrightRigBranch = create(ShipwrightRigBranch.class);
        create(ShipwrightFittingBranch.class);
        create(ShipwrightDriveBranch.class);
        create(ShipwrightSpaceBranch.class);
        create(ShipwrightStyleBranch.class);
        this.shipwrightInspectBranch = create(ShipwrightInspectBranch.class);
        this.shipwrightCompileBranch = create(ShipwrightCompileBranch.class);
        this.shipwrightSurveyBranch = create(ShipwrightSurveyBranch.class);
        this.shipwrightDraftBranch = create(ShipwrightDraftBranch.class);
        this.shipwrightLibraryBranch = create(ShipwrightLibraryBranch.class);
        this.shipwrightEditBranch = create(ShipwrightEditBranch.class);
        this.shipwrightPreviewBranch = create(ShipwrightPreviewBranch.class);
        create(ShipwrightLoader.class);

        // Furnishings
        this.furnishingNames = new ObjectArrayList<>();
        this.furnishingSections = new ObjectArrayList<>();

        // Scratch
        this.contentShipLayoutStruct = new ShipLayoutStruct(new ShipOctantGridStruct());
    }

    @Override
    protected void get() {

        this.vehicleManager = get(VehicleManager.class);
        this.meshManager = get(MeshManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.shipStyleManager = get(ShipStyleManager.class);
        this.shipDesignManager = get(ShipDesignManager.class);
        this.shipyardManager = get(ShipyardManager.class);
    }

    @Override
    protected void awake() {

        collectFurnishings();
        shipwrightPreviewBranch.buildPreviews();
        internalLoader.requestAll();
        registerSavedShips();
    }

    private void collectFurnishings() {

        furnishingManager.collectFurnishingNames(ShipwrightSetting.SHIPWRIGHT_FURNISHING_FOLDER, furnishingNames);
        furnishingNames.sort((first, second) -> {
            int section = resolveSection(first).compareTo(resolveSection(second));
            return section != 0 ? section : resolveDisplayName(first).compareTo(resolveDisplayName(second));
        });

        for (int i = 0; i < furnishingNames.size(); i++)
            furnishingSections.add(resolveSection(furnishingNames.get(i)));
    }

    private static String resolveSection(String furnishingName) {

        int separator = furnishingName.indexOf(EngineSetting.PATH_SEPARATOR);

        if (separator <= 0)
            return ShipwrightSetting.SHIPWRIGHT_TEXT_OTHER_FURNITURE;

        return Character.toUpperCase(furnishingName.charAt(0)) + furnishingName.substring(1, separator);
    }

    private String resolveDisplayName(String furnishingName) {
        return furnishingManager.getFurnishingHandleFromFurnishingName(furnishingName).getItems()[0]
                .getDisplayName();
    }

    public void setAssetWriter(DraftAssetWriter assetWriter) {
        shipwrightLibraryBranch.setAssetWriter(assetWriter);
    }

    public void clearAssetWriter(DraftAssetWriter assetWriter) {
        shipwrightLibraryBranch.clearAssetWriter(assetWriter);
    }

    // Registration \\

    void addContentShip(ShipBlueprintStruct shipBlueprintStruct) {

        String problem = compileForRegistration(shipBlueprintStruct);

        if (!problem.isEmpty())
            throwException("Vehicle '" + shipBlueprintStruct.getShipName() + "' cannot be built: " + problem);

        registerVehicle(DraftStorage.ASSETS, shipBlueprintStruct, contentShipLayoutStruct);
    }

    private void registerSavedShips() {

        ObjectArrayList<String> shipNames = shipwrightLibraryBranch.listShips(DraftStorage.SAVES);

        for (int i = 0; i < shipNames.size(); i++) {

            ShipBlueprintStruct shipBlueprintStruct = shipwrightLibraryBranch.load(DraftStorage.SAVES,
                    shipNames.get(i));

            if (shipBlueprintStruct == null)
                continue;

            String problem = compileForRegistration(shipBlueprintStruct);

            if (!problem.isEmpty()) {
                errorLog("Saved vehicle '" + shipNames.get(i) + "' was skipped: " + problem);
                continue;
            }

            registerVehicle(DraftStorage.SAVES, shipBlueprintStruct, contentShipLayoutStruct);
        }
    }

    private String compileForRegistration(ShipBlueprintStruct shipBlueprintStruct) {

        shipwrightCompileBranch.compile(shipBlueprintStruct, contentShipLayoutStruct);

        if (contentShipLayoutStruct.hasProblem())
            return contentShipLayoutStruct.getProblem();

        if (vehicleManager.countTriangles(contentShipLayoutStruct.getParts()) > ShipwrightSetting.SHIP_TRIANGLE_LIMIT)
            return ShipwrightSetting.SHIPWRIGHT_REFUSAL_TRIANGLES + ShipwrightSetting.SHIP_TRIANGLE_LIMIT;

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    public VehicleHandle resolveVehicle(String vehicleName, ArpgObjectStruct drawingArpg) {

        VehicleHandle vehicleHandle = vehicleManager.hasVehicle(vehicleName)
                ? vehicleManager.getVehicleHandleFromVehicleName(vehicleName)
                : null;

        if (drawingArpg == null || vehicleHandle != null && drawingArpg.equals(vehicleHandle.getDrawing()))
            return vehicleHandle;

        if (!ShipBlueprintArpgUtility.findProblem(drawingArpg).isEmpty())
            return null;

        ShipBlueprintStruct shipBlueprintStruct = ShipBlueprintArpgUtility.parse(drawingArpg, vehicleName);

        if (!compileForRegistration(shipBlueprintStruct).isEmpty())
            return null;

        vehicleHandle = vehicleManager.assembleApart(shipwrightCompileBranch.toDesign(
                shipBlueprintStruct, contentShipLayoutStruct, vehicleName));
        vehicleHandle.setDrawing(drawingArpg);

        return vehicleHandle;
    }

    private void registerVehicle(
            DraftStorage storage,
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct) {

        VehicleHandle vehicleHandle = vehicleManager.registerVehicle(shipwrightCompileBranch.toDesign(
                shipBlueprintStruct,
                shipLayoutStruct,
                toVehicleName(storage, shipBlueprintStruct.getShipName())));

        if (storage == DraftStorage.SAVES)
            vehicleHandle.setDrawing(ShipBlueprintArpgUtility.write(shipBlueprintStruct));
    }

    public String toVehicleName(DraftStorage storage, String shipName) {
        return storage == DraftStorage.ASSETS ? shipName : ShipwrightSetting.VEHICLE_SAVED_PREFIX + shipName;
    }

    // Session \\

    public ShipwrightSessionInstance openSession(DraftStorage storage) {

        ShipwrightSessionInstance shipwrightSessionInstance = create(ShipwrightSessionInstance.class);

        shipwrightSessionInstance.constructor(storage, new ShipBlueprintStruct());
        compileSession(shipwrightSessionInstance);
        surveySession(shipwrightSessionInstance);

        return shipwrightSessionInstance;
    }

    void compileSession(ShipwrightSessionInstance shipwrightSessionInstance) {

        shipwrightCompileBranch.compile(shipwrightSessionInstance.getBlueprint(),
                shipwrightSessionInstance.getLayout());
        shipwrightDraftBranch.drawViews(shipwrightSessionInstance);
        shipwrightSessionInstance.scheduleSurvey(ShipwrightSetting.SHIPWRIGHT_SURVEY_DELAY);
        shipwrightSessionInstance.markChanged();
    }

    public void redress(ShipwrightSessionInstance shipwrightSessionInstance) {
        compileSession(shipwrightSessionInstance);
    }

    public void updateSurvey(ShipwrightSessionInstance shipwrightSessionInstance, float deltaTime) {
        if (shipwrightSessionInstance.tickSurvey(deltaTime))
            surveySession(shipwrightSessionInstance);
    }

    private void surveySession(ShipwrightSessionInstance shipwrightSessionInstance) {

        shipwrightSurveyBranch.survey(shipwrightSessionInstance.getBlueprint(), shipwrightSessionInstance.getLayout(),
                shipwrightSessionInstance.getSurvey());
        shipwrightSessionInstance.clearSurvey();

        if (shipwrightSessionInstance.getSurvey().getTriangles() > ShipwrightSetting.SHIP_TRIANGLE_LIMIT)
            shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_REFUSAL_TRIANGLES
                    + ShipwrightSetting.SHIP_TRIANGLE_LIMIT);

        shipwrightSessionInstance.markChanged();
    }

    public void drawSheet(ShipwrightSessionInstance shipwrightSessionInstance) {
        shipwrightDraftBranch.drawSheet(shipwrightSessionInstance);
    }

    public void inspect(ShipwrightSessionInstance shipwrightSessionInstance) {

        int x = ShipwrightEditBranch.toSheetX(shipwrightSessionInstance.getCursorU());
        int z = ShipwrightEditBranch.toSheetZ(shipwrightSessionInstance.getCursorV());

        shipwrightInspectBranch.pick(shipwrightSessionInstance, x, z, shipwrightSessionInstance.getHover());

        if (shipwrightEditBranch.isMounting(shipwrightSessionInstance, shipwrightSessionInstance.getHover())
                || shipwrightSessionInstance.getTool().isChosenAtOnce())
            shipwrightSessionInstance.getHover().clear();

        shipwrightSessionInstance.setPlacementProblem(shipwrightSessionInstance.getHover().isEmpty()
                ? shipwrightEditBranch.findPlacementProblem(shipwrightSessionInstance, x, z)
                : ShipwrightSetting.SHIP_PROBLEM_NONE);
    }

    public void resolveSheetSize(ShipwrightSessionInstance shipwrightSessionInstance) {
        shipwrightDraftBranch.resolveSheetSize(shipwrightSessionInstance);
    }

    // File \\

    public void newShip(ShipwrightSessionInstance shipwrightSessionInstance) {

        shipwrightSessionInstance.load(new ShipBlueprintStruct(), ShipwrightSetting.SHIP_NAME_NONE);
        compileSession(shipwrightSessionInstance);
        shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_STATUS_NEW);
    }

    public ObjectArrayList<String> listShips(ShipwrightSessionInstance shipwrightSessionInstance) {
        return shipwrightLibraryBranch.listShips(shipwrightSessionInstance.getStorage());
    }

    public void openShip(ShipwrightSessionInstance shipwrightSessionInstance, String shipName) {

        ShipBlueprintStruct shipBlueprintStruct =
                shipwrightLibraryBranch.hasShip(shipwrightSessionInstance.getStorage(), shipName)
                ? shipwrightLibraryBranch.load(shipwrightSessionInstance.getStorage(), shipName)
                : null;

        if (shipBlueprintStruct == null) {
            shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_STATUS_UNREADABLE + shipName);
            return;
        }

        shipwrightSessionInstance.load(shipBlueprintStruct, shipName);
        compileSession(shipwrightSessionInstance);
        shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_STATUS_OPENED
                + shipBlueprintStruct.getDisplayName());
    }

    public boolean saveShip(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        String shipName = DraftNameUtility.toResourceName(shipBlueprintStruct.getDisplayName());

        if (shipwrightSessionInstance.isSurveyDue())
            surveySession(shipwrightSessionInstance);

        String refusal = resolveSaveRefusal(shipwrightSessionInstance, shipName);

        if (!refusal.isEmpty()) {
            shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_STATUS_NOT_SAVED + refusal);
            return false;
        }

        shipBlueprintStruct.setShipName(shipName);

        String writeRefusal = shipwrightLibraryBranch.save(shipwrightSessionInstance.getStorage(), shipBlueprintStruct);

        if (!writeRefusal.isEmpty()) {
            shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_STATUS_NOT_SAVED + writeRefusal);
            return false;
        }

        registerVehicle(shipwrightSessionInstance.getStorage(), shipBlueprintStruct,
                shipwrightSessionInstance.getLayout());
        compileSession(shipwrightSessionInstance);
        surveySession(shipwrightSessionInstance);
        shipwrightSessionInstance.markSaved(shipName);
        shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_STATUS_SAVED
                + shipwrightLibraryBranch.describeFile(shipwrightSessionInstance.getStorage(), shipName));

        return true;
    }

    private String resolveSaveRefusal(ShipwrightSessionInstance shipwrightSessionInstance, String shipName) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();

        if (shipName.isEmpty())
            return ShipwrightSetting.SHIPWRIGHT_REFUSAL_NAME;

        if (!shipName.equals(shipwrightSessionInstance.getSavedName())
                && shipwrightLibraryBranch.hasShip(shipwrightSessionInstance.getStorage(), shipName))
            return ShipwrightSetting.SHIPWRIGHT_REFUSAL_NAME_TAKEN;

        if (shipwrightSessionInstance.getLayout().hasProblem())
            return shipwrightSessionInstance.getLayout().getProblem();

        if (shipwrightSessionInstance.getSurvey().getTriangles() > ShipwrightSetting.SHIP_TRIANGLE_LIMIT)
            return ShipwrightSetting.SHIPWRIGHT_REFUSAL_TRIANGLES + ShipwrightSetting.SHIP_TRIANGLE_LIMIT;

        if (!shipBlueprintStruct.isSteered())
            return ShipwrightSetting.SHIPWRIGHT_REFUSAL_HELM;

        if (shipBlueprintStruct.hasMachines() && !shipBlueprintStruct.hasConsole())
            return ShipwrightSetting.SHIPWRIGHT_REFUSAL_CONSOLE;

        if (!shipBlueprintStruct.getCategory().isOpenDecked()
                && !shipwrightSessionInstance.getSurvey().isLifted())
            return ShipwrightSetting.SHIPWRIGHT_REFUSAL_LIFT;

        if (!shipwrightSessionInstance.getLayout().isFlying() && !shipBlueprintStruct.hasCapstan())
            return ShipwrightSetting.SHIPWRIGHT_REFUSAL_CAPSTAN;

        return CraftingSetting.DRAFTING_STATUS_NONE;
    }

    public boolean layKeel(
            ShipwrightSessionInstance shipwrightSessionInstance,
            EntityInstance entityInstance,
            Vector3 direction) {

        String vehicleName = toVehicleName(shipwrightSessionInstance.getStorage(),
                shipwrightSessionInstance.getSavedName());

        if (!shipwrightSessionInstance.isSaved() || shipwrightSessionInstance.isDirty()
                || !vehicleManager.hasVehicle(vehicleName)) {
            shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_REFUSAL_LAUNCH);
            return false;
        }

        String refusal = shipyardManager.layKeel(
                vehicleManager.getVehicleHandleFromVehicleName(vehicleName), entityInstance, direction);

        if (!refusal.isEmpty()) {
            shipwrightSessionInstance.setStatus(refusal);
            return false;
        }

        shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_STATUS_KEEL
                + shipwrightSessionInstance.getBlueprint().getDisplayName());

        return true;
    }

    // Draft \\

    public void buildDraft(ShipwrightSessionInstance shipwrightSessionInstance, ShipDraftStruct shipDraftStruct) {

        releaseDraft(shipDraftStruct);
        shipwrightCompileBranch.compile(shipwrightSessionInstance.getBlueprint(), shipDraftStruct.getLayout());

        shipDraftStruct.getMeshes().addAll(vehicleManager.buildRestingMeshes(shipDraftStruct.getLayout().getParts()));
        shipDraftStruct.setIdentity(shipwrightSessionInstance.getBlueprint().getDisplayName(),
                shipwrightSessionInstance.getBlueprint().getDeckCount());
    }

    public void releaseDraft(ShipDraftStruct shipDraftStruct) {

        ObjectArrayList<MeshInstance> meshes = shipDraftStruct.getMeshes();

        for (int i = 0; i < meshes.size(); i++)
            meshManager.removeMesh(meshes.get(i));

        meshes.clear();
    }

    // Edit \\

    public void selectTab(ShipwrightSessionInstance shipwrightSessionInstance, ShipwrightTab tab) {
        shipwrightEditBranch.selectTab(shipwrightSessionInstance, tab);
    }

    public void beginStroke(ShipwrightSessionInstance shipwrightSessionInstance, boolean erasing) {
        shipwrightEditBranch.beginStroke(shipwrightSessionInstance, erasing);
    }

    public void strokeAt(ShipwrightSessionInstance shipwrightSessionInstance, int u, int v) {
        shipwrightEditBranch.strokeAt(shipwrightSessionInstance, u, v);
    }

    public void endStroke(ShipwrightSessionInstance shipwrightSessionInstance) {
        shipwrightEditBranch.endStroke(shipwrightSessionInstance);
    }

    public void stepDeck(ShipwrightSessionInstance shipwrightSessionInstance, int step) {
        shipwrightEditBranch.stepDeck(shipwrightSessionInstance, step);
    }

    public void addDeck(ShipwrightSessionInstance shipwrightSessionInstance) {
        shipwrightEditBranch.addDeck(shipwrightSessionInstance);
    }

    public void removeDeck(ShipwrightSessionInstance shipwrightSessionInstance) {
        shipwrightEditBranch.removeDeck(shipwrightSessionInstance);
    }

    public void turn(ShipwrightSessionInstance shipwrightSessionInstance, int step) {
        shipwrightEditBranch.turn(shipwrightSessionInstance, step);
    }

    public void stepOption(ShipwrightSessionInstance shipwrightSessionInstance, int step) {
        shipwrightEditBranch.stepOption(shipwrightSessionInstance, step);
    }

    public void pickOption(ShipwrightSessionInstance shipwrightSessionInstance, int index) {
        shipwrightEditBranch.pickOption(shipwrightSessionInstance, index);
    }

    public void layDesign(ShipwrightSessionInstance shipwrightSessionInstance, ShipDesignTarget target) {
        shipwrightEditBranch.layDesign(shipwrightSessionInstance, target);
    }

    public void nextTab(ShipwrightSessionInstance shipwrightSessionInstance) {
        shipwrightEditBranch.selectTab(shipwrightSessionInstance, shipwrightSessionInstance.getTab().next());
    }

    public void undo(ShipwrightSessionInstance shipwrightSessionInstance) {
        shipwrightEditBranch.undo(shipwrightSessionInstance);
    }

    public void redo(ShipwrightSessionInstance shipwrightSessionInstance) {
        shipwrightEditBranch.redo(shipwrightSessionInstance);
    }

    public void confirmName(ShipwrightSessionInstance shipwrightSessionInstance, String displayName) {
        shipwrightEditBranch.confirmName(shipwrightSessionInstance, displayName);
    }

    // Designs \\

    public int getStyleOptionCount() {
        return getDesignOptionOffset() + 1 + shipDesignManager.getDesignCount();
    }

    public int getDesignOptionOffset() {
        return 1 + shipStyleManager.getStyleCount();
    }

    public boolean isDesignOption(int option) {
        return option >= getDesignOptionOffset();
    }

    public String getOptionDesignName(int option) {
        return option == getDesignOptionOffset()
                ? VehicleSetting.VEHICLE_DESIGN_NONE
                : shipDesignManager.getDesignName(option - getDesignOptionOffset() - 1);
    }

    public int getDesignRevision() {
        return shipDesignManager.getRevision();
    }

    public String getMastName(ShipwrightSessionInstance shipwrightSessionInstance, int mastIndex) {
        return shipwrightRigBranch.resolveMastName(shipwrightSessionInstance.getBlueprint().getMasts().size(),
                mastIndex);
    }

    // Accessible \\

    public int getFurnishingCount() {
        return furnishingNames.size();
    }

    public int getOptionCount(ShipwrightSessionInstance shipwrightSessionInstance) {
        return shipwrightEditBranch.getOptionCount(shipwrightSessionInstance);
    }

    public int getOptionIndex(ShipwrightSessionInstance shipwrightSessionInstance) {
        return shipwrightEditBranch.getOptionIndex(shipwrightSessionInstance);
    }

    public boolean isPaintedHand(ShipwrightSessionInstance shipwrightSessionInstance) {
        return shipwrightEditBranch.isPaintedHand(shipwrightSessionInstance);
    }

    public int getHeldOption(ShipwrightSessionInstance shipwrightSessionInstance) {
        return shipwrightEditBranch.getHeldOption(shipwrightSessionInstance);
    }

    public ShipwrightTool getEntryTool(ShipwrightSessionInstance shipwrightSessionInstance, int entry) {
        return shipwrightEditBranch.getEntryTool(shipwrightSessionInstance, entry);
    }

    public int getEntryOption(ShipwrightSessionInstance shipwrightSessionInstance, int entry) {
        return shipwrightEditBranch.getEntryOption(shipwrightSessionInstance, entry);
    }

    public String getEntrySection(ShipwrightSessionInstance shipwrightSessionInstance, int entry) {

        ShipwrightTab tab = shipwrightSessionInstance.getTab();

        if (entry < tab.getEntryCount())
            return tab.getEntrySection(entry);

        if (tab.getFollowingTool() == ShipwrightTool.MASTS)
            return ShipwrightSetting.SHIPWRIGHT_SECTION_MASTS;

        if (tab.getFollowingTool() == ShipwrightTool.STYLES)
            return isDesignOption(getEntryOption(shipwrightSessionInstance, entry))
                    ? ShipwrightSetting.SHIPWRIGHT_SECTION_DESIGNS
                    : ShipwrightSetting.SHIPWRIGHT_SECTION_STYLES;

        return furnishingSections.get(getEntryOption(shipwrightSessionInstance, entry)
                - ShipwrightSetting.SHIPWRIGHT_ITEM_FURNISHINGS);
    }

    public String getOptionName(ShipwrightSessionInstance shipwrightSessionInstance, ShipwrightTool tool, int option) {

        if (option < 0)
            return tool == ShipwrightTool.FURNITURE ? ShipwrightSetting.SHIPWRIGHT_TEXT_UNKNOWN_ITEM : tool.getTitle();

        return switch (tool) {
            case WALLS -> ShipWall.VALUES[option].getTitle();
            case OPENINGS -> ShipOpening.VALUES[option].getTitle();
            case STAIRS -> ShipClimb.VALUES[option].getTitle();
            case FURNITURE -> getItemName(option);
            case MASTS -> getMastName(shipwrightSessionInstance, option);
            case STYLES -> getStyleName(option);
            default -> tool.getTitle(option);
        };
    }

    public String getItemName(int itemIndex) {

        int item = Math.floorMod(itemIndex, ShipwrightSetting.SHIPWRIGHT_ITEM_FURNISHINGS + furnishingNames.size());
        ShipMachine shipMachine = ShipMachine.ofItem(item);

        if (item == ShipwrightSetting.SHIPWRIGHT_ITEM_HELM)
            return ShipwrightSetting.SHIPWRIGHT_TEXT_HELM;

        if (item == ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN)
            return ShipwrightSetting.SHIPWRIGHT_TEXT_CAPSTAN;

        if (item == ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE)
            return ShipwrightSetting.SHIPWRIGHT_TEXT_CONSOLE;

        if (shipMachine != null)
            return shipMachine.getTitle();

        return resolveDisplayName(getItemFurnishingName(item));
    }

    public ShipPreviewStruct getOptionPreview(ShipwrightTool tool, int option) {
        return shipwrightPreviewBranch.getPreview(tool, option);
    }

    public ItemDefinitionHandle getOptionItem(ShipwrightTool tool, int option) {

        String furnishingName = tool == ShipwrightTool.FURNITURE
                && option >= ShipwrightSetting.SHIPWRIGHT_ITEM_FURNISHINGS
                ? getItemFurnishingName(option)
                : tool == ShipwrightTool.OPENINGS && option == ShipOpening.DOOR.ordinal()
                        ? ShipwrightSetting.SHIP_DOOR_FURNISHING
                        : null;

        if (furnishingName == null || !furnishingManager.hasFurnishing(furnishingName))
            return null;

        return furnishingManager.getFurnishingHandleFromFurnishingName(furnishingName).getItems()[0];
    }

    public String getItemFurnishingName(int itemIndex) {
        return furnishingNames.get(itemIndex - ShipwrightSetting.SHIPWRIGHT_ITEM_FURNISHINGS);
    }

    public int findItemIndex(String furnishingName) {

        int index = furnishingNames.indexOf(furnishingName);

        return index == EngineSetting.INDEX_NOT_FOUND ? index : ShipwrightSetting.SHIPWRIGHT_ITEM_FURNISHINGS + index;
    }

    public String getOptionUnlockName(ShipwrightTool tool, int option) {

        String optionName = switch (tool) {
            case DECK, WAIST, ROOF -> option == ShipwrightSetting.SHIPWRIGHT_OPTION_ONE_SIDE
                    ? ShipwrightSetting.SHIPWRIGHT_UNLOCK_ONE_SIDE
                    : ShipwrightSetting.SHIPWRIGHT_UNLOCK_MIRRORED;
            case WALLS -> ArpgUtility.toEnumName(ShipWall.VALUES[option]);
            case OPENINGS -> ArpgUtility.toEnumName(ShipOpening.VALUES[option]);
            case STAIRS -> ArpgUtility.toEnumName(ShipClimb.VALUES[option]);
            case FURNITURE -> resolveItemUnlockName(option);
            case STYLES -> isDesignOption(option)
                    ? ShipwrightSetting.SHIPWRIGHT_UNLOCK_DESIGN
                    : option <= 0 || option > shipStyleManager.getStyleCount()
                            ? ShipwrightSetting.SHIPWRIGHT_UNLOCK_AS_BUILT
                            : shipStyleManager.getStyle(option - 1).getStyleName();
            case MASTS -> ShipwrightSetting.SHIPWRIGHT_UNLOCK_MAST;
        };

        return ShipwrightSetting.SHIPWRIGHT_UNLOCK_PREFIX + ArpgUtility.toEnumName(tool)
                + EngineSetting.PATH_SEPARATOR + optionName;
    }

    private String resolveItemUnlockName(int item) {

        ShipMachine shipMachine = ShipMachine.ofItem(item);

        if (shipMachine != null)
            return ArpgUtility.toEnumName(shipMachine);

        return item == ShipwrightSetting.SHIPWRIGHT_ITEM_HELM ? ShipwrightSetting.SHIPWRIGHT_UNLOCK_HELM
                : item == ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN ? ShipwrightSetting.SHIPWRIGHT_UNLOCK_CAPSTAN
                        : item == ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE
                                ? ShipwrightSetting.SHIPWRIGHT_UNLOCK_CONSOLE
                                : getItemFurnishingName(item);
    }

    public String getStyleName(int option) {

        if (isDesignOption(option))
            return option == getDesignOptionOffset()
                    ? ShipwrightSetting.SHIPWRIGHT_TEXT_PLAIN_CLOTH
                    : shipDesignManager.getDisplayName(option - getDesignOptionOffset() - 1);

        return option <= 0 || option > shipStyleManager.getStyleCount()
                ? ShipwrightSetting.SHIPWRIGHT_TEXT_AS_BUILT
                : shipStyleManager.getStyle(option - 1).getDisplayName();
    }
}
