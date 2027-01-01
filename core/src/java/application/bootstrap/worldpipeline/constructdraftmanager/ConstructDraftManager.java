package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftAssetWriter;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.furnishingpipeline.fillingmanager.FillingManager;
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
     * furnishing table in the game, and the fillings every filling, each
     * sorted by name. Every structure the
     * player keeps is registered as a construct under the saved folder as the
     * game starts and again whenever it is saved, so it can be placed; the
     * builder's bench surveys the ground about the player and places
     * structures there (ConstructSiteBranch).
     */

    // Internal
    private FurnishingManager furnishingManager;
    private FillingManager fillingManager;
    private ConstructDraftEditBranch constructDraftEditBranch;
    private ConstructDraftSheetBranch constructDraftSheetBranch;
    private ConstructDraftLibraryBranch constructDraftLibraryBranch;
    private ConstructSiteBranch constructSiteBranch;
    private ConstructManager constructManager;

    // Furniture
    private ObjectArrayList<String> furnishingNames;
    private ObjectArrayList<String> fillingNames;

    // Internal \\

    @Override
    protected void create() {

        // Furniture
        this.furnishingNames = new ObjectArrayList<>();
        this.fillingNames = new ObjectArrayList<>();

        // Branches
        this.constructDraftSheetBranch = create(ConstructDraftSheetBranch.class);
        this.constructDraftEditBranch = create(ConstructDraftEditBranch.class);
        this.constructDraftLibraryBranch = create(ConstructDraftLibraryBranch.class);
        this.constructSiteBranch = create(ConstructSiteBranch.class);
    }

    @Override
    protected void get() {

        this.furnishingManager = get(FurnishingManager.class);
        this.fillingManager = get(FillingManager.class);
        this.constructManager = get(ConstructManager.class);
    }

    @Override
    protected void awake() {

        furnishingManager.collectFurnishingNames(WorldSetting.CONSTRUCT_DRAFT_FURNITURE_FOLDER, furnishingNames);
        furnishingNames.sort(null);
        fillingManager.collectFillingNames(fillingNames);
        fillingNames.sort(null);

        ObjectArrayList<String> savedNames = constructDraftLibraryBranch.listStructures(DraftStorage.SAVES);

        for (int i = 0; i < savedNames.size(); i++)
            registerSaved(savedNames.get(i));
    }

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

    public ConstructDraftSessionInstance openSession(DraftStorage storage) {

        ConstructDraftSessionInstance constructDraftSessionInstance = create(ConstructDraftSessionInstance.class);

        constructDraftSessionInstance.constructor(storage, new ConstructBlueprintStruct());
        constructDraftSheetBranch.refresh(constructDraftSessionInstance);

        return constructDraftSessionInstance;
    }

    public void inspect(ConstructDraftSessionInstance constructDraftSessionInstance) {
        constructDraftSessionInstance.setPlacementProblem(constructDraftEditBranch.findProblem(
                constructDraftSessionInstance,
                ConstructDraftStoreyStruct.packCell(constructDraftSessionInstance.getCursorU(),
                constructDraftSessionInstance.getCursorV())));
    }

    public void drawSheet(ConstructDraftSessionInstance constructDraftSessionInstance) {
        constructDraftSheetBranch.draw(constructDraftSessionInstance);
    }

    // File \\

    public void newStructure(ConstructDraftSessionInstance constructDraftSessionInstance) {

        constructDraftSessionInstance.load(new ConstructBlueprintStruct(), CraftingSetting.DRAFTING_NAME_NONE);
        constructDraftSheetBranch.refresh(constructDraftSessionInstance);
        constructDraftSessionInstance.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_NEW);
    }

    public ObjectArrayList<String> listStructures(ConstructDraftSessionInstance constructDraftSessionInstance) {
        return constructDraftLibraryBranch.listStructures(constructDraftSessionInstance.getStorage());
    }

    public void openStructure(ConstructDraftSessionInstance constructDraftSessionInstance, String constructName) {

        ConstructBlueprintStruct constructBlueprintStruct = constructDraftLibraryBranch.hasStructure(
                constructDraftSessionInstance.getStorage(), constructName)
                ? constructDraftLibraryBranch.load(constructDraftSessionInstance.getStorage(), constructName)
                : null;

        if (constructBlueprintStruct == null) {
            constructDraftSessionInstance.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_UNREADABLE + constructName);
            return;
        }

        constructDraftSessionInstance.load(constructBlueprintStruct, constructName);
        constructDraftSheetBranch.refresh(constructDraftSessionInstance);
        constructDraftSessionInstance.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_OPENED
                + constructBlueprintStruct.getDisplayName());
    }

    public boolean saveStructure(ConstructDraftSessionInstance constructDraftSessionInstance) {

        ConstructBlueprintStruct constructBlueprintStruct = constructDraftSessionInstance.getBlueprint();
        String constructName = DraftNameUtility.toResourceName(constructBlueprintStruct.getDisplayName());
        String refusal = resolveSaveRefusal(constructDraftSessionInstance, constructName);

        if (!refusal.isEmpty()) {
            constructDraftSessionInstance.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_NOT_SAVED + refusal);
            return false;
        }

        constructBlueprintStruct.setConstructName(constructName);

        String writeRefusal = constructDraftLibraryBranch.save(constructDraftSessionInstance.getStorage(),
                constructBlueprintStruct);

        if (!writeRefusal.isEmpty()) {
            constructDraftSessionInstance.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_NOT_SAVED + writeRefusal);
            return false;
        }

        constructDraftSessionInstance.markSaved(constructName);

        if (constructDraftSessionInstance.getStorage() == DraftStorage.SAVES)
            registerSaved(constructName);

        constructDraftSessionInstance.setStatus(WorldSetting.CONSTRUCT_DRAFT_STATUS_SAVED
                + constructDraftLibraryBranch.describeFile(constructDraftSessionInstance.getStorage(), constructName));

        return true;
    }

    public void setAssetWriter(DraftAssetWriter assetWriter) {
        constructDraftLibraryBranch.setAssetWriter(assetWriter);
    }

    public void clearAssetWriter(DraftAssetWriter assetWriter) {
        constructDraftLibraryBranch.clearAssetWriter(assetWriter);
    }

    private String resolveSaveRefusal(
            ConstructDraftSessionInstance constructDraftSessionInstance,
            String constructName) {

        if (constructName.isEmpty())
            return WorldSetting.CONSTRUCT_DRAFT_REFUSAL_NAME;

        if (!constructName.equals(constructDraftSessionInstance.getSavedName())
                && constructDraftLibraryBranch.hasStructure(constructDraftSessionInstance.getStorage(), constructName))
            return WorldSetting.CONSTRUCT_DRAFT_REFUSAL_NAME_TAKEN;

        if (constructDraftSessionInstance.getBlueprint().isEmpty())
            return WorldSetting.CONSTRUCT_DRAFT_REFUSAL_EMPTY;

        return CraftingSetting.DRAFTING_STATUS_NONE;
    }

    // Edit \\

    public void beginStroke(ConstructDraftSessionInstance constructDraftSessionInstance, boolean erasing) {
        constructDraftEditBranch.beginStroke(constructDraftSessionInstance, erasing);
    }

    public void strokeAt(ConstructDraftSessionInstance constructDraftSessionInstance, int u, int v) {
        constructDraftEditBranch.strokeAt(constructDraftSessionInstance, u, v);
    }

    public void endStroke(ConstructDraftSessionInstance constructDraftSessionInstance) {
        constructDraftEditBranch.endStroke(constructDraftSessionInstance);
    }

    public void moveCursor(ConstructDraftSessionInstance constructDraftSessionInstance, int u, int v) {
        constructDraftSheetBranch.moveCursor(constructDraftSessionInstance, u, v);
    }

    public void zoom(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftSheetBranch.zoom(constructDraftSessionInstance, step);
    }

    public void selectTool(ConstructDraftSessionInstance constructDraftSessionInstance, ConstructDraftTool tool) {
        constructDraftEditBranch.selectTool(constructDraftSessionInstance, tool);
    }

    public void stepTool(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftEditBranch.stepTool(constructDraftSessionInstance, step);
    }

    public boolean isToolOffered(ConstructDraftSessionInstance constructDraftSessionInstance, ConstructDraftTool tool) {
        return constructDraftEditBranch.isToolOffered(constructDraftSessionInstance, tool);
    }

    public void stepStorey(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftEditBranch.stepStorey(constructDraftSessionInstance, step);
    }

    public void addStorey(ConstructDraftSessionInstance constructDraftSessionInstance) {
        constructDraftEditBranch.addStorey(constructDraftSessionInstance);
    }

    public void removeStorey(ConstructDraftSessionInstance constructDraftSessionInstance) {
        constructDraftEditBranch.removeStorey(constructDraftSessionInstance);
    }

    public void turn(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftEditBranch.turn(constructDraftSessionInstance, step);
    }

    public void stepOption(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftEditBranch.stepOption(constructDraftSessionInstance, step);
    }

    public void stepRoofKind(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftEditBranch.stepRoofKind(constructDraftSessionInstance, step);
    }

    public void stepRoofPitch(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftEditBranch.stepRoofPitch(constructDraftSessionInstance, step);
    }

    public void stepWear(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftEditBranch.stepWear(constructDraftSessionInstance, step);
    }

    public void stepFurniture(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftEditBranch.stepFurniture(constructDraftSessionInstance, step);
    }

    public void confirmName(ConstructDraftSessionInstance constructDraftSessionInstance, String displayName) {
        constructDraftEditBranch.confirmName(constructDraftSessionInstance, displayName);
    }

    public void undo(ConstructDraftSessionInstance constructDraftSessionInstance) {
        constructDraftEditBranch.undo(constructDraftSessionInstance);
    }

    public void redo(ConstructDraftSessionInstance constructDraftSessionInstance) {
        constructDraftEditBranch.redo(constructDraftSessionInstance);
    }

    // Site \\

    public ConstructSiteInstance createSite() {
        return create(ConstructSiteInstance.class);
    }

    public boolean openSite(ConstructSiteInstance constructSiteInstance, EntityInstance entityInstance) {
        return constructSiteBranch.open(constructSiteInstance, entityInstance);
    }

    public void updateSite(ConstructSiteInstance constructSiteInstance) {
        constructSiteBranch.update(constructSiteInstance);
    }

    public void stepSite(ConstructSiteInstance constructSiteInstance, int step) {
        constructSiteBranch.step(constructSiteInstance, step);
    }

    public void chooseSite(ConstructSiteInstance constructSiteInstance, String constructName) {
        constructSiteBranch.choose(constructSiteInstance, constructName);
    }

    public void turnSite(ConstructSiteInstance constructSiteInstance, int step) {
        constructSiteBranch.turn(constructSiteInstance, step);
    }

    public void stepSiteLevel(ConstructSiteInstance constructSiteInstance, int step) {
        constructSiteBranch.stepLevel(constructSiteInstance, step);
    }

    public void placeSite(ConstructSiteInstance constructSiteInstance) {
        constructSiteBranch.place(constructSiteInstance);
    }

    public String toSiteLabel(String constructName) {
        return ConstructSiteBranch.toLabel(constructName);
    }

    public void pickUpSite(ConstructSiteInstance constructSiteInstance) {
        constructSiteBranch.pickUp(constructSiteInstance);
    }

    public void removeSite(ConstructSiteInstance constructSiteInstance) {
        constructSiteBranch.remove(constructSiteInstance);
    }

    public void restreamPlacement(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {
        constructSiteBranch.restream(worldHandle, worldPlacementStruct);
    }

    // Accessible \\

    public int getFurnitureCount() {
        return furnishingNames.size();
    }

    public String getFurnishingName(int index) {
        return furnishingNames.get(index);
    }

    public int getFillingCount() {
        return fillingNames.size();
    }

    public String getFillingName(int index) {
        return fillingNames.get(index);
    }
}
