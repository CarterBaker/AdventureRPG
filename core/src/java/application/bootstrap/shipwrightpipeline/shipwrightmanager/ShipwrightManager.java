package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignManager;
import application.bootstrap.shipwrightpipeline.shipstylemanager.ShipStyleManager;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipClimb;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDesignTarget;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDraftStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDrive;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOctantGridStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOpening;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPreviewStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipWall;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightStorage;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTab;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTool;
import application.bootstrap.shipwrightpipeline.util.ShipNameUtility;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipwrightManager extends ManagerPackage {

    /*
     * Owns the drafting table, the one shipwright the editor and the game
     * share, and with it every vehicle there is: no vehicle is written by
     * hand. Every vehicle the editor drew into the assets is loaded at boot
     * and every one the player drew into their saves once the game is up,
     * each compiled and registered as a vehicle, so any of them can be
     * launched; a ship saved at a table is
     * registered again at once. A drafting table in use is a session opened
     * here, writing to the assets or to the saves, and every change it makes
     * is worked through ShipwrightEditBranch, compiled through
     * ShipwrightCompileBranch at once and drawn through ShipwrightDraftBranch;
     * what stands under the cursor, and why the thing in hand could not be
     * set down there, is found through ShipwrightInspectBranch whenever the
     * table changes;
     * measuring it through ShipwrightSurveyBranch meshes the whole ship, so
     * that waits until the drawing has rested a moment, keeping every stroke
     * and press free of a hitch. A new ship starts as a blank sheet, its
     * bottom deck waiting to be drawn. A ship must be named, buildable, within the triangle
     * limit — at boot as at the table — and fitted with a helm to steer by and
     * a capstan to weigh the anchors it always carries to be saved,
     * and saved to be launched; a ship that would capsize may still be saved,
     * the table having said so; a save says where the file was written, or
     * why it was not. Whether unsaved work may be thrown away is asked by the
     * table before it starts or opens another ship. A table writing to the assets hands each ship to the
     * asset writer set on it, so the editor checks and records the write as it
     * does every content file; with none set the file is written directly.
     */

    @FunctionalInterface
    public interface ShipwrightAssetWriter {
        String write(String shipName, ArpgObjectStruct shipArpg);
    }

    // Internal
    private VehicleManager vehicleManager;
    private MeshManager meshManager;
    private FurnishingManager furnishingManager;
    private SoundCueManager soundCueManager;
    private ShipStyleManager shipStyleManager;
    private ShipDesignManager shipDesignManager;

    // Cues
    private int launchCueID;

    // Branches
    private ShipwrightCompileBranch shipwrightCompileBranch;
    private ShipwrightSurveyBranch shipwrightSurveyBranch;
    private ShipwrightDraftBranch shipwrightDraftBranch;
    private ShipwrightLibraryBranch shipwrightLibraryBranch;
    private ShipwrightEditBranch shipwrightEditBranch;
    private ShipwrightRigBranch shipwrightRigBranch;
    private ShipwrightInspectBranch shipwrightInspectBranch;
    private ShipwrightPreviewBranch shipwrightPreviewBranch;

    // Furnishings — every furnishing table in the game, by section then by the name of the item it furnishes, and the
    // section each is listed under
    private ObjectArrayList<String> furnishingNames;
    private ObjectArrayList<String> furnishingSections;

    // Scratch — main thread only
    private ShipLayoutStruct contentLayout;

    // Base \\

    @Override
    protected void create() {

        // Branches
        create(ShipwrightHullBranch.class);
        this.shipwrightRigBranch = create(ShipwrightRigBranch.class);
        create(ShipwrightFittingBranch.class);
        create(ShipwrightDriveBranch.class);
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
        this.contentLayout = new ShipLayoutStruct(new ShipOctantGridStruct());
    }

    @Override
    protected void get() {
        this.vehicleManager = get(VehicleManager.class);
        this.meshManager = get(MeshManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.shipStyleManager = get(ShipStyleManager.class);
        this.shipDesignManager = get(ShipDesignManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.launchCueID = soundCueManager.getCueIDFromCueName(EngineSetting.SOUND_CUE_SHIP_LAUNCH);

        collectFurnishings();
        shipwrightPreviewBranch.buildPreviews();
        internalLoader.requestAll();
        registerSavedShips();
    }

    // Every furnishing table in the game listed by the folder it is kept in, then by the name of the item it furnishes
    private void collectFurnishings() {

        furnishingManager.collectFurnishingNames(EngineSetting.SHIPWRIGHT_FURNISHING_FOLDER, furnishingNames);
        furnishingNames.sort((first, second) -> {
            int section = resolveSection(first).compareTo(resolveSection(second));
            return section != 0 ? section : resolveDisplayName(first).compareTo(resolveDisplayName(second));
        });

        for (int i = 0; i < furnishingNames.size(); i++)
            furnishingSections.add(resolveSection(furnishingNames.get(i)));
    }

    // The section a furnishing table is listed under: the folder it is kept in, capitalised
    private static String resolveSection(String furnishingName) {

        int separator = furnishingName.indexOf(EngineSetting.PATH_SEPARATOR);

        if (separator <= 0)
            return EngineSetting.SHIPWRIGHT_TEXT_OTHER_FURNITURE;

        return Character.toUpperCase(furnishingName.charAt(0)) + furnishingName.substring(1, separator);
    }

    private String resolveDisplayName(String furnishingName) {
        return furnishingManager.getFurnishingHandleFromFurnishingName(furnishingName).getItems()[0]
                .getDisplayName();
    }

    // Writes every ship a table keeps in the assets through the writer given, in place of writing its file directly
    public void setAssetWriter(ShipwrightAssetWriter assetWriter) {
        shipwrightLibraryBranch.setAssetWriter(assetWriter);
    }

    // The writer given stops being used, unless another has been set since
    public void clearAssetWriter(ShipwrightAssetWriter assetWriter) {
        shipwrightLibraryBranch.clearAssetWriter(assetWriter);
    }

    // Registration \\

    // A ship in the assets compiled and registered as a vehicle, stopping the game when it cannot be built
    void addContentShip(ShipBlueprintStruct blueprint) {

        String problem = compileForRegistration(blueprint);

        if (!problem.isEmpty())
            throwException("Vehicle '" + blueprint.getShipName() + "' cannot be built: " + problem);

        registerVehicle(ShipwrightStorage.ASSETS, blueprint, contentLayout);
    }

    // Every ship in the player's saves registered, those that cannot be read or built logged and passed over
    private void registerSavedShips() {

        ObjectArrayList<String> shipNames = shipwrightLibraryBranch.listShips(ShipwrightStorage.SAVES);

        for (int i = 0; i < shipNames.size(); i++) {

            ShipBlueprintStruct blueprint = shipwrightLibraryBranch.load(ShipwrightStorage.SAVES, shipNames.get(i));

            if (blueprint == null)
                continue;

            String problem = compileForRegistration(blueprint);

            if (!problem.isEmpty()) {
                errorLog("Saved vehicle '" + shipNames.get(i) + "' was skipped: " + problem);
                continue;
            }

            registerVehicle(ShipwrightStorage.SAVES, blueprint, contentLayout);
        }
    }

    // A ship compiled into the registration layout, the reason it cannot be registered or SHIP_PROBLEM_NONE
    private String compileForRegistration(ShipBlueprintStruct blueprint) {

        shipwrightCompileBranch.compile(blueprint, contentLayout);

        if (contentLayout.hasProblem())
            return contentLayout.getProblem();

        if (vehicleManager.countTriangles(contentLayout.getParts()) > EngineSetting.SHIP_TRIANGLE_LIMIT)
            return EngineSetting.SHIPWRIGHT_REFUSAL_TRIANGLES + EngineSetting.SHIP_TRIANGLE_LIMIT;

        return EngineSetting.SHIP_PROBLEM_NONE;
    }

    private void registerVehicle(ShipwrightStorage storage, ShipBlueprintStruct blueprint, ShipLayoutStruct layout) {
        vehicleManager.registerVehicle(shipwrightCompileBranch.toDesign(
                blueprint,
                layout,
                toVehicleName(storage, blueprint.getShipName())));
    }

    // The vehicle a design kept in a storage is registered as: the game's own by its path below the vehicle
    // directory, as every resource is named, the player's apart from them
    public String toVehicleName(ShipwrightStorage storage, String shipName) {
        return storage == ShipwrightStorage.ASSETS ? shipName : EngineSetting.VEHICLE_SAVED_PREFIX + shipName;
    }

    // Session \\

    // A drafting table writing to a storage, a new ship on its sheet
    public ShipwrightSessionInstance openSession(ShipwrightStorage storage) {

        ShipwrightSessionInstance session = create(ShipwrightSessionInstance.class);

        session.constructor(storage, new ShipBlueprintStruct());
        compileSession(session);
        surveySession(session);

        return session;
    }

    // The blueprint on a session's sheet compiled and its views drawn, its survey due once it rests
    void compileSession(ShipwrightSessionInstance session) {

        shipwrightCompileBranch.compile(session.getBlueprint(), session.getLayout());
        shipwrightDraftBranch.drawViews(session);
        session.scheduleSurvey(EngineSetting.SHIPWRIGHT_SURVEY_DELAY);
        session.markChanged();
    }

    // The ship on a session's sheet compiled again in the styles as they now stand, once a style was saved again while
    // the table is open
    public void redress(ShipwrightSessionInstance session) {
        compileSession(session);
    }

    // Surveys a session's ship once it has rested since it last compiled, meshing it as the game will
    public void updateSurvey(ShipwrightSessionInstance session, float deltaTime) {

        if (session.tickSurvey(deltaTime))
            surveySession(session);
    }

    private void surveySession(ShipwrightSessionInstance session) {

        shipwrightSurveyBranch.survey(session.getBlueprint(), session.getLayout(), session.getSurvey());
        session.clearSurvey();

        if (session.getSurvey().getTriangles() > EngineSetting.SHIP_TRIANGLE_LIMIT)
            session.setStatus(EngineSetting.SHIPWRIGHT_REFUSAL_TRIANGLES + EngineSetting.SHIP_TRIANGLE_LIMIT);

        session.markChanged();
    }

    public void drawSheet(ShipwrightSessionInstance session) {
        shipwrightDraftBranch.drawSheet(session);
    }

    // Whatever stands under the cursor, and why the thing in hand could not be set down there, written to the session;
    // nothing is found under a style in hand, as a style dresses the whole ship and is never set down on the sheet
    public void inspect(ShipwrightSessionInstance session) {

        int x = ShipwrightEditBranch.toSheetX(session.getCursorU());
        int z = ShipwrightEditBranch.toSheetZ(session.getCursorV());

        shipwrightInspectBranch.pick(session, x, z, session.getHover());

        if (shipwrightEditBranch.isMounting(session, session.getHover())
                || session.getTool() == ShipwrightTool.STYLES)
            session.getHover().clear();

        session.setPlacementProblem(session.getHover().isEmpty()
                ? shipwrightEditBranch.findPlacementProblem(session, x, z)
                : EngineSetting.SHIP_PROBLEM_NONE);
    }

    // The octants the sheet spans, written to the session
    public void resolveSheetSize(ShipwrightSessionInstance session) {
        shipwrightDraftBranch.resolveSheetSize(session);
    }

    // File \\

    public void newShip(ShipwrightSessionInstance session) {
        session.load(new ShipBlueprintStruct(), EngineSetting.SHIP_NAME_NONE);
        compileSession(session);
        session.setStatus(EngineSetting.SHIPWRIGHT_STATUS_NEW);
    }

    // Every ship kept in the session's storage, by resource name, sorted
    public ObjectArrayList<String> listShips(ShipwrightSessionInstance session) {
        return shipwrightLibraryBranch.listShips(session.getStorage());
    }

    // A ship kept in the session's storage put on the sheet by its resource name
    public void openShip(ShipwrightSessionInstance session, String shipName) {

        ShipBlueprintStruct blueprint = shipwrightLibraryBranch.hasShip(session.getStorage(), shipName)
                ? shipwrightLibraryBranch.load(session.getStorage(), shipName)
                : null;

        if (blueprint == null) {
            session.setStatus(EngineSetting.SHIPWRIGHT_STATUS_UNREADABLE + shipName);
            return;
        }

        session.load(blueprint, shipName);
        compileSession(session);
        session.setStatus(EngineSetting.SHIPWRIGHT_STATUS_OPENED + blueprint.getDisplayName());
    }

    // Writes the ship on the sheet to its storage and registers it, true once it is; otherwise the status says why
    // it was not saved
    public boolean saveShip(ShipwrightSessionInstance session) {

        ShipBlueprintStruct blueprint = session.getBlueprint();
        String shipName = ShipNameUtility.toResourceName(blueprint.getDisplayName());

        if (session.isSurveyDue())
            surveySession(session);

        String refusal = resolveSaveRefusal(session, shipName);

        if (!refusal.isEmpty()) {
            session.setStatus(EngineSetting.SHIPWRIGHT_STATUS_NOT_SAVED + refusal);
            return false;
        }

        blueprint.setShipName(shipName);

        String writeRefusal = shipwrightLibraryBranch.save(session.getStorage(), blueprint);

        if (!writeRefusal.isEmpty()) {
            session.setStatus(EngineSetting.SHIPWRIGHT_STATUS_NOT_SAVED + writeRefusal);
            return false;
        }

        registerVehicle(session.getStorage(), blueprint, session.getLayout());
        compileSession(session);
        surveySession(session);
        session.markSaved(shipName);
        session.setStatus(EngineSetting.SHIPWRIGHT_STATUS_SAVED
                + shipwrightLibraryBranch.describeFile(session.getStorage(), shipName));

        return true;
    }

    private String resolveSaveRefusal(ShipwrightSessionInstance session, String shipName) {

        ShipBlueprintStruct blueprint = session.getBlueprint();

        if (shipName.isEmpty())
            return EngineSetting.SHIPWRIGHT_REFUSAL_NAME;

        if (!shipName.equals(session.getSavedName())
                && shipwrightLibraryBranch.hasShip(session.getStorage(), shipName))
            return EngineSetting.SHIPWRIGHT_REFUSAL_NAME_TAKEN;

        if (session.getLayout().hasProblem())
            return session.getLayout().getProblem();

        if (session.getSurvey().getTriangles() > EngineSetting.SHIP_TRIANGLE_LIMIT)
            return EngineSetting.SHIPWRIGHT_REFUSAL_TRIANGLES + EngineSetting.SHIP_TRIANGLE_LIMIT;

        if (!blueprint.isSteered())
            return EngineSetting.SHIPWRIGHT_REFUSAL_HELM;

        if (blueprint.hasDrives() && !blueprint.hasConsole())
            return EngineSetting.SHIPWRIGHT_REFUSAL_CONSOLE;

        if (!blueprint.hasCapstan())
            return EngineSetting.SHIPWRIGHT_REFUSAL_CAPSTAN;

        return EngineSetting.SHIPWRIGHT_STATUS_NONE;
    }

    // Launches the ship on the sheet beside an entity once it is saved as it stands, true when it was launched
    public boolean launchShip(ShipwrightSessionInstance session, EntityInstance entity, Vector3 direction) {

        String vehicleName = toVehicleName(session.getStorage(), session.getSavedName());

        if (!session.isSaved() || session.isDirty() || !vehicleManager.hasVehicle(vehicleName)) {
            session.setStatus(EngineSetting.SHIPWRIGHT_REFUSAL_LAUNCH);
            return false;
        }

        VehicleInstance vehicle = vehicleManager.spawnBeside(
                vehicleManager.getVehicleHandleFromVehicleName(vehicleName), entity, direction);

        soundCueManager.playCueAt(launchCueID, vehicle.getWorldHandle(), vehicle.getWorldPositionStruct());
        session.setStatus(EngineSetting.SHIPWRIGHT_STATUS_LAUNCHED + session.getBlueprint().getDisplayName());

        return true;
    }

    // Draft \\

    // The ship on a session's sheet built into a draft for a viewer as a ship of it would be built, every part meshed
    // at rest, the meshes of the draft's last build freed first; called once the sheet has rested, as its survey is
    public void buildDraft(ShipwrightSessionInstance session, ShipDraftStruct draft) {

        releaseDraft(draft);
        shipwrightCompileBranch.compile(session.getBlueprint(), draft.getLayout());

        draft.getMeshes().addAll(vehicleManager.buildRestingMeshes(draft.getLayout().getParts()));
        draft.setIdentity(session.getBlueprint().getDisplayName(), session.getBlueprint().getDeckCount());
    }

    // Every mesh a draft was built with freed
    public void releaseDraft(ShipDraftStruct draft) {

        ObjectArrayList<MeshInstance> meshes = draft.getMeshes();

        for (int i = 0; i < meshes.size(); i++)
            meshManager.removeMesh(meshes.get(i));

        meshes.clear();
    }

    // Edit \\

    public void selectTab(ShipwrightSessionInstance session, ShipwrightTab tab) {
        shipwrightEditBranch.selectTab(session, tab);
    }

    public void beginStroke(ShipwrightSessionInstance session, boolean erasing) {
        shipwrightEditBranch.beginStroke(session, erasing);
    }

    public void strokeAt(ShipwrightSessionInstance session, int u, int v) {
        shipwrightEditBranch.strokeAt(session, u, v);
    }

    public void endStroke(ShipwrightSessionInstance session) {
        shipwrightEditBranch.endStroke(session);
    }

    public void stepDeck(ShipwrightSessionInstance session, int step) {
        shipwrightEditBranch.stepDeck(session, step);
    }

    public void addDeck(ShipwrightSessionInstance session) {
        shipwrightEditBranch.addDeck(session);
    }

    public void removeDeck(ShipwrightSessionInstance session) {
        shipwrightEditBranch.removeDeck(session);
    }

    public void turn(ShipwrightSessionInstance session, int step) {
        shipwrightEditBranch.turn(session, step);
    }

    public void stepOption(ShipwrightSessionInstance session, int step) {
        shipwrightEditBranch.stepOption(session, step);
    }

    public void pickOption(ShipwrightSessionInstance session, int index) {
        shipwrightEditBranch.pickOption(session, index);
    }

    // Lays the design in hand on the sails or the flag, as one change
    public void layDesign(ShipwrightSessionInstance session, ShipDesignTarget target) {
        shipwrightEditBranch.layDesign(session, target);
    }

    public void nextTab(ShipwrightSessionInstance session) {
        shipwrightEditBranch.selectTab(session, session.getTab().next());
    }

    public void undo(ShipwrightSessionInstance session) {
        shipwrightEditBranch.undo(session);
    }

    public void redo(ShipwrightSessionInstance session) {
        shipwrightEditBranch.redo(session);
    }

    public void confirmName(ShipwrightSessionInstance session, String displayName) {
        shipwrightEditBranch.confirmName(session, displayName);
    }

    // Accessible \\

    public int getFurnishingCount() {
        return furnishingNames.size();
    }

    // How many options the tab open lists in its catalogue
    public int getOptionCount(ShipwrightSessionInstance session) {
        return shipwrightEditBranch.getOptionCount(session);
    }

    // The entry of the tab open the option in hand is listed as, INDEX_NOT_FOUND when none is
    public int getOptionIndex(ShipwrightSessionInstance session) {
        return shipwrightEditBranch.getOptionIndex(session);
    }

    // True when the thing in hand is painted octant by octant as the cursor is dragged
    public boolean isPaintedHand(ShipwrightSessionInstance session) {
        return shipwrightEditBranch.isPaintedHand(session);
    }

    // The option of its tool in hand, INDEX_NOT_FOUND for no mast picked
    public int getHeldOption(ShipwrightSessionInstance session) {
        return shipwrightEditBranch.getHeldOption(session);
    }

    // The tool an entry of the tab open works
    public ShipwrightTool getEntryTool(ShipwrightSessionInstance session, int entry) {
        return shipwrightEditBranch.getEntryTool(session, entry);
    }

    // The option of its tool an entry of the tab open stands for
    public int getEntryOption(ShipwrightSessionInstance session, int entry) {
        return shipwrightEditBranch.getEntryOption(session, entry);
    }

    // The section of the tab open an entry is listed under: the tab's own for its fixed entries and masts, furniture
    // by the folder its table is kept in
    public String getEntrySection(ShipwrightSessionInstance session, int entry) {

        ShipwrightTab tab = session.getTab();

        if (entry < tab.getEntryCount())
            return tab.getEntrySection(entry);

        if (tab.getFollowingTool() == ShipwrightTool.MASTS)
            return EngineSetting.SHIPWRIGHT_SECTION_MASTS;

        if (tab.getFollowingTool() == ShipwrightTool.STYLES)
            return isDesignOption(getEntryOption(session, entry))
                    ? EngineSetting.SHIPWRIGHT_SECTION_DESIGNS
                    : EngineSetting.SHIPWRIGHT_SECTION_STYLES;

        return furnishingSections.get(getEntryOption(session, entry) - EngineSetting.SHIPWRIGHT_ITEM_FURNISHINGS);
    }

    // The name an option of a tool's catalogue is shown by
    public String getOptionName(ShipwrightSessionInstance session, ShipwrightTool tool, int option) {

        if (option < 0)
            return tool == ShipwrightTool.FURNITURE ? EngineSetting.SHIPWRIGHT_TEXT_UNKNOWN_ITEM : tool.getTitle();

        return switch (tool) {
            case WALLS -> ShipWall.VALUES[option].getTitle();
            case OPENINGS -> ShipOpening.VALUES[option].getTitle();
            case STAIRS -> ShipClimb.VALUES[option].getTitle();
            case FURNITURE -> getItemName(option);
            case MASTS -> getMastName(session, option);
            case STYLES -> getStyleName(option);
            default -> tool.getTitle(option);
        };
    }

    // The name of the furniture item at an index of the drafting table's list: the helm, the capstan, the console,
    // the drives, then every furnishing by the name of the item it furnishes
    public String getItemName(int itemIndex) {

        int item = Math.floorMod(itemIndex, EngineSetting.SHIPWRIGHT_ITEM_FURNISHINGS + furnishingNames.size());
        ShipDrive drive = ShipDrive.ofItem(item);

        if (item == EngineSetting.SHIPWRIGHT_ITEM_HELM)
            return EngineSetting.SHIPWRIGHT_TEXT_HELM;

        if (item == EngineSetting.SHIPWRIGHT_ITEM_CAPSTAN)
            return EngineSetting.SHIPWRIGHT_TEXT_CAPSTAN;

        if (item == EngineSetting.SHIPWRIGHT_ITEM_CONSOLE)
            return EngineSetting.SHIPWRIGHT_TEXT_CONSOLE;

        if (drive != null)
            return drive.getTitle();

        return resolveDisplayName(getItemFurnishingName(item));
    }

    // The little model an option of a tool's catalogue is pictured by where no item stands for it, null for one an
    // item pictures
    public ShipPreviewStruct getOptionPreview(ShipwrightTool tool, int option) {
        return shipwrightPreviewBranch.getPreview(tool, option);
    }

    // The item an option of a tool's catalogue is pictured by, null for one no item stands for
    public ItemDefinitionHandle getOptionItem(ShipwrightTool tool, int option) {

        String furnishingName = tool == ShipwrightTool.FURNITURE && option >= EngineSetting.SHIPWRIGHT_ITEM_FURNISHINGS
                ? getItemFurnishingName(option)
                : tool == ShipwrightTool.OPENINGS && option == ShipOpening.DOOR.ordinal()
                        ? EngineSetting.SHIP_DOOR_FURNISHING
                        : null;

        if (furnishingName == null || !furnishingManager.hasFurnishing(furnishingName))
            return null;

        return furnishingManager.getFurnishingHandleFromFurnishingName(furnishingName).getItems()[0];
    }

    // The furnishing table a furniture item past the fittings and the drives is drawn from
    public String getItemFurnishingName(int itemIndex) {
        return furnishingNames.get(itemIndex - EngineSetting.SHIPWRIGHT_ITEM_FURNISHINGS);
    }

    // The furniture item a furnishing table is listed as, INDEX_NOT_FOUND for one the drafting table does not offer
    public int findItemIndex(String furnishingName) {

        int index = furnishingNames.indexOf(furnishingName);

        return index == EngineSetting.INDEX_NOT_FOUND ? index : EngineSetting.SHIPWRIGHT_ITEM_FURNISHINGS + index;
    }

    // The name a recipe unlocks an option of a tool's catalogue by: shipwright/<tool>/<option>, the option its
    // enum's name, its item's, its furnishing table's or its style's, or every mast alike
    public String getOptionUnlockName(ShipwrightTool tool, int option) {

        String optionName = switch (tool) {
            case DECK, WAIST, ROOF -> option == EngineSetting.SHIPWRIGHT_OPTION_ONE_SIDE
                    ? EngineSetting.SHIPWRIGHT_UNLOCK_ONE_SIDE
                    : EngineSetting.SHIPWRIGHT_UNLOCK_MIRRORED;
            case WALLS -> ArpgUtility.toEnumName(ShipWall.VALUES[option]);
            case OPENINGS -> ArpgUtility.toEnumName(ShipOpening.VALUES[option]);
            case STAIRS -> ArpgUtility.toEnumName(ShipClimb.VALUES[option]);
            case FURNITURE -> resolveItemUnlockName(option);
            case STYLES -> isDesignOption(option)
                    ? EngineSetting.SHIPWRIGHT_UNLOCK_DESIGN
                    : option <= 0 || option > shipStyleManager.getStyleCount()
                            ? EngineSetting.SHIPWRIGHT_UNLOCK_AS_BUILT
                            : shipStyleManager.getStyle(option - 1).getStyleName();
            case MASTS -> EngineSetting.SHIPWRIGHT_UNLOCK_MAST;
        };

        return EngineSetting.SHIPWRIGHT_UNLOCK_PREFIX + ArpgUtility.toEnumName(tool)
                + EngineSetting.PATH_SEPARATOR + optionName;
    }

    // The helm, the capstan, the console, a drive or a furnishing table as named in an unlock
    private String resolveItemUnlockName(int item) {

        ShipDrive drive = ShipDrive.ofItem(item);

        if (drive != null)
            return ArpgUtility.toEnumName(drive);

        return item == EngineSetting.SHIPWRIGHT_ITEM_HELM ? EngineSetting.SHIPWRIGHT_UNLOCK_HELM
                : item == EngineSetting.SHIPWRIGHT_ITEM_CAPSTAN ? EngineSetting.SHIPWRIGHT_UNLOCK_CAPSTAN
                        : item == EngineSetting.SHIPWRIGHT_ITEM_CONSOLE ? EngineSetting.SHIPWRIGHT_UNLOCK_CONSOLE
                                : getItemFurnishingName(item);
    }

    // The name an option of the styles is shown by: as built first, then every style kept by its display name, then
    // plain cloth and every design by its own
    public String getStyleName(int option) {

        if (isDesignOption(option))
            return option == getDesignOptionOffset()
                    ? EngineSetting.SHIPWRIGHT_TEXT_PLAIN_CLOTH
                    : shipDesignManager.getDisplayName(option - getDesignOptionOffset() - 1);

        return option <= 0 || option > shipStyleManager.getStyleCount()
                ? EngineSetting.SHIPWRIGHT_TEXT_AS_BUILT
                : shipStyleManager.getStyle(option - 1).getDisplayName();
    }

    // Designs \\

    // How many options the styles list: as built, every style, plain cloth and every design
    public int getStyleOptionCount() {
        return getDesignOptionOffset() + 1 + shipDesignManager.getDesignCount();
    }

    // The option of the styles plain cloth is listed as, every design following it
    public int getDesignOptionOffset() {
        return 1 + shipStyleManager.getStyleCount();
    }

    // Whether an option of the styles lays a design, plain cloth among them, rather than dressing the ship
    public boolean isDesignOption(int option) {
        return option >= getDesignOptionOffset();
    }

    // The design an option of the styles lays, VEHICLE_DESIGN_NONE for plain cloth
    public String getOptionDesignName(int option) {
        return option == getDesignOptionOffset()
                ? EngineSetting.VEHICLE_DESIGN_NONE
                : shipDesignManager.getDesignName(option - getDesignOptionOffset() - 1);
    }

    public int getDesignRevision() {
        return shipDesignManager.getRevision();
    }

    public String getMastName(ShipwrightSessionInstance session, int mastIndex) {
        return shipwrightRigBranch.resolveMastName(session.getBlueprint().getMasts().size(), mastIndex);
    }
}
