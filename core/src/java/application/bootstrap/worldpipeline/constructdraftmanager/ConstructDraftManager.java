package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.craftingpipeline.drafting.DraftAssetWriter;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructBlueprintStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftStoreyStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftTool;
import application.bootstrap.worldpipeline.constructdraft.ConstructSiteInstance;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructDraftManager extends ManagerPackage {

    /*
     * The structure drafting table, on the drafting core every table shares
     * (craftingpipeline's drafting package and CraftingManager): the engine
     * side the game's table and the editor's both work through, so the
     * runtime only shows the sheet and hands on input. It opens sessions,
     * makes, opens and saves structures (ConstructDraftLibraryBranch: drawn
     * constructs in the game's constructs for the editor, in the player's
     * saves in the game), works every stroke, storey and option
     * (ConstructDraftEditBranch) and keeps the sheet's extent and view and
     * draws it (ConstructDraftSheetBranch). The furniture it offers is every
     * furnishing table in the game, sorted by name. Every structure the
     * player keeps is registered as a construct under the saved folder as the
     * game starts and again whenever it is saved, so it can be placed; the
     * builder's bench surveys the ground about the player and places
     * structures there (ConstructSiteBranch).
     */

    // Internal
    private FurnishingManager furnishingManager;
    private ConstructDraftEditBranch constructDraftEditBranch;
    private ConstructDraftSheetBranch constructDraftSheetBranch;
    private ConstructDraftLibraryBranch constructDraftLibraryBranch;
    private ConstructSiteBranch constructSiteBranch;
    private ConstructManager constructManager;

    // Furniture
    private ObjectArrayList<String> furnishingNames;

    // Base \\

    @Override
    protected void create() {

        // Furniture
        this.furnishingNames = new ObjectArrayList<>();

        // Branches
        this.constructDraftSheetBranch = create(ConstructDraftSheetBranch.class);
        this.constructDraftEditBranch = create(ConstructDraftEditBranch.class);
        this.constructDraftLibraryBranch = create(ConstructDraftLibraryBranch.class);
        this.constructSiteBranch = create(ConstructSiteBranch.class);
    }

    @Override
    protected void get() {
        this.furnishingManager = get(FurnishingManager.class);
        this.constructManager = get(ConstructManager.class);
    }

    @Override
    protected void awake() {

        furnishingManager.collectFurnishingNames(WorldSetting.CONSTRUCT_DRAFT_FURNITURE_FOLDER, furnishingNames);
        furnishingNames.sort(null);

        ObjectArrayList<String> savedNames = constructDraftLibraryBranch.listStructures(DraftStorage.SAVES);

        for (int i = 0; i < savedNames.size(); i++)
            registerSaved(savedNames.get(i));
    }

    // A structure the player keeps made a construct under the saved folder, or passed over with the reason
    private void registerSaved(String constructName) {

        ArpgObjectStruct constructArpg = constructDraftLibraryBranch.read(DraftStorage.SAVES, constructName);

        if (constructArpg == null)
            return;

        try {
            constructManager.addSavedConstruct(WorldSetting.CONSTRUCT_SAVED_FOLDER + constructName, constructArpg);
        } catch (InternalException exception) {
            errorLog("Kept structure '" + constructName + "' could not be built: " + exception.getMessage());
        }
    }

    // Session \\

    // A drafting table writing to a storage, a new structure on its sheet
    public ConstructDraftSessionInstance openSession(DraftStorage storage) {

        ConstructDraftSessionInstance session = create(ConstructDraftSessionInstance.class);

        session.constructor(storage, new ConstructBlueprintStruct());
        constructDraftSheetBranch.refresh(session);

        return session;
    }

    // What the tool in hand would meet under the cursor, worked out again after the cursor or the hand changed
    public void inspect(ConstructDraftSessionInstance session) {
        session.setPlacementProblem(constructDraftEditBranch.findProblem(session,
                ConstructDraftStoreyStruct.packCell(session.getCursorU(), session.getCursorV())));
    }

    public void drawSheet(ConstructDraftSessionInstance session) {
        constructDraftSheetBranch.draw(session);
    }

    // File \\

    public void newStructure(ConstructDraftSessionInstance session) {
        session.load(new ConstructBlueprintStruct(), EngineSetting.DRAFTING_NAME_NONE);
        constructDraftSheetBranch.refresh(session);
        session.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_NEW);
    }

    // Every structure kept in the session's storage, by resource name, sorted
    public ObjectArrayList<String> listStructures(ConstructDraftSessionInstance session) {
        return constructDraftLibraryBranch.listStructures(session.getStorage());
    }

    // A structure kept in the session's storage put on the sheet by its resource name
    public void openStructure(ConstructDraftSessionInstance session, String constructName) {

        ConstructBlueprintStruct blueprint = constructDraftLibraryBranch.hasStructure(
                session.getStorage(), constructName)
                ? constructDraftLibraryBranch.load(session.getStorage(), constructName)
                : null;

        if (blueprint == null) {
            session.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_UNREADABLE + constructName);
            return;
        }

        session.load(blueprint, constructName);
        constructDraftSheetBranch.refresh(session);
        session.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_OPENED + blueprint.getDisplayName());
    }

    // Writes the structure on the sheet to its storage, true once it is; otherwise the status says why it was not
    public boolean saveStructure(ConstructDraftSessionInstance session) {

        ConstructBlueprintStruct blueprint = session.getBlueprint();
        String constructName = DraftNameUtility.toResourceName(blueprint.getDisplayName());
        String refusal = resolveSaveRefusal(session, constructName);

        if (!refusal.isEmpty()) {
            session.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_NOT_SAVED + refusal);
            return false;
        }

        blueprint.setConstructName(constructName);

        String writeRefusal = constructDraftLibraryBranch.save(session.getStorage(), blueprint);

        if (!writeRefusal.isEmpty()) {
            session.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_NOT_SAVED + writeRefusal);
            return false;
        }

        session.markSaved(constructName);

        if (session.getStorage() == DraftStorage.SAVES)
            registerSaved(constructName);
        session.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_SAVED
                + constructDraftLibraryBranch.describeFile(session.getStorage(), constructName));

        return true;
    }

    // Sets what writes the game's constructs in place of the table writing them itself, the editor's table's
    public void setAssetWriter(DraftAssetWriter assetWriter) {
        constructDraftLibraryBranch.setAssetWriter(assetWriter);
    }

    // The writer given stops being used, unless another has been set since
    public void clearAssetWriter(DraftAssetWriter assetWriter) {
        constructDraftLibraryBranch.clearAssetWriter(assetWriter);
    }

    // A structure needs only a name no other structure kept there holds, and something drawn to build
    private String resolveSaveRefusal(ConstructDraftSessionInstance session, String constructName) {

        if (constructName.isEmpty())
            return WorldSetting.CONSTRUCT_DRAFT_REFUSAL_NAME;

        if (!constructName.equals(session.getSavedName())
                && constructDraftLibraryBranch.hasStructure(session.getStorage(), constructName))
            return WorldSetting.CONSTRUCT_DRAFT_REFUSAL_NAME_TAKEN;

        if (session.getBlueprint().isEmpty())
            return WorldSetting.CONSTRUCT_DRAFT_REFUSAL_EMPTY;

        return EngineSetting.DRAFTING_STATUS_NONE;
    }

    // Edit \\

    public void beginStroke(ConstructDraftSessionInstance session, boolean erasing) {
        constructDraftEditBranch.beginStroke(session, erasing);
    }

    public void strokeAt(ConstructDraftSessionInstance session, int u, int v) {
        constructDraftEditBranch.strokeAt(session, u, v);
    }

    public void endStroke(ConstructDraftSessionInstance session) {
        constructDraftEditBranch.endStroke(session);
    }

    public void moveCursor(ConstructDraftSessionInstance session, int u, int v) {
        constructDraftSheetBranch.moveCursor(session, u, v);
    }

    // Zooms in toward the cursor, down to a single room, or back out toward the whole sheet
    public void zoom(ConstructDraftSessionInstance session, int step) {
        constructDraftSheetBranch.zoom(session, step);
    }

    public void selectTool(ConstructDraftSessionInstance session, ConstructDraftTool tool) {
        constructDraftEditBranch.selectTool(session, tool);
    }

    public void stepTool(ConstructDraftSessionInstance session, int step) {
        constructDraftEditBranch.stepTool(session, step);
    }

    public boolean isToolOffered(ConstructDraftSessionInstance session, ConstructDraftTool tool) {
        return constructDraftEditBranch.isToolOffered(session, tool);
    }

    public void stepStorey(ConstructDraftSessionInstance session, int step) {
        constructDraftEditBranch.stepStorey(session, step);
    }

    public void addStorey(ConstructDraftSessionInstance session) {
        constructDraftEditBranch.addStorey(session);
    }

    public void removeStorey(ConstructDraftSessionInstance session) {
        constructDraftEditBranch.removeStorey(session);
    }

    public void turn(ConstructDraftSessionInstance session, int step) {
        constructDraftEditBranch.turn(session, step);
    }

    public void stepOption(ConstructDraftSessionInstance session, int step) {
        constructDraftEditBranch.stepOption(session, step);
    }

    public void stepRoofKind(ConstructDraftSessionInstance session, int step) {
        constructDraftEditBranch.stepRoofKind(session, step);
    }

    public void stepRoofPitch(ConstructDraftSessionInstance session, int step) {
        constructDraftEditBranch.stepRoofPitch(session, step);
    }

    public void stepWear(ConstructDraftSessionInstance session, int step) {
        constructDraftEditBranch.stepWear(session, step);
    }

    public void stepFurniture(ConstructDraftSessionInstance session, int step) {
        constructDraftEditBranch.stepFurniture(session, step);
    }

    public void confirmName(ConstructDraftSessionInstance session, String displayName) {
        constructDraftEditBranch.confirmName(session, displayName);
    }

    public void undo(ConstructDraftSessionInstance session) {
        constructDraftEditBranch.undo(session);
    }

    public void redo(ConstructDraftSessionInstance session) {
        constructDraftEditBranch.redo(session);
    }

    // Site \\

    public ConstructSiteInstance createSite() {
        return create(ConstructSiteInstance.class);
    }

    // The builder's bench opened about a being, false while its last survey still runs or it stands nowhere streamed
    public boolean openSite(ConstructSiteInstance site, EntityInstance entity) {
        return constructSiteBranch.open(site, entity);
    }

    public void updateSite(ConstructSiteInstance site) {
        constructSiteBranch.update(site);
    }

    public void stepSite(ConstructSiteInstance site, int step) {
        constructSiteBranch.step(site, step);
    }

    public void chooseSite(ConstructSiteInstance site, String constructName) {
        constructSiteBranch.choose(site, constructName);
    }

    public void turnSite(ConstructSiteInstance site, int step) {
        constructSiteBranch.turn(site, step);
    }

    // The storey of one of the player's structures the one chosen is set on, up or down
    public void stepSiteLevel(ConstructSiteInstance site, int step) {
        constructSiteBranch.stepLevel(site, step);
    }

    public void placeSite(ConstructSiteInstance site) {
        constructSiteBranch.place(site);
    }

    // A structure's name as the builder's bench lists it
    public String toSiteLabel(String constructName) {
        return ConstructSiteBranch.toLabel(constructName);
    }

    // The player's structure under the cursor taken down and chosen to be placed again
    public void pickUpSite(ConstructSiteInstance site) {
        constructSiteBranch.pickUp(site);
    }

    // The player's structure under the cursor taken down
    public void removeSite(ConstructSiteInstance site) {
        constructSiteBranch.remove(site);
    }

    // The map and the world streamed again as far as a structure stood or taken down reaches
    public void restreamPlacement(WorldHandle worldHandle, WorldPlacementStruct placement) {
        constructSiteBranch.restream(worldHandle, placement);
    }

    // Main thread — the world and its map about a world column built again, out to a reach in blocks
    public void restreamAround(WorldHandle worldHandle, double worldX, double worldZ, double reachBlocks) {
        constructSiteBranch.restreamAround(worldHandle, worldX, worldZ, reachBlocks);
    }

    // Accessible \\

    public int getFurnitureCount() {
        return furnishingNames.size();
    }

    public String getFurnishingName(int index) {
        return furnishingNames.get(index);
    }
}
