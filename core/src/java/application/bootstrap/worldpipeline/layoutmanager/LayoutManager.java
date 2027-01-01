package application.bootstrap.worldpipeline.layoutmanager;

import java.util.Comparator;

import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutData;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceStruct;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayoutManager extends ManagerPackage {

    /*
     * Owns the layout palette, every shape a place can take, each of a kind naming the formula that plans it, and is
     * the one home of pathed layouts, the arrangement of roads, walls and constructs on lots that settlements, the
     * roads between them, and any later pathed content such as dungeons are planned as. Every layout is resolved in
     * awake(), before any chunk generates; one edited live keeps its handle and ID and takes the new data. A planner
     * grows a LayoutDraftStruct, fitting each lot through here so lots always face and keep clear of their roads alike,
     * and seals it into an immutable LayoutPlanStruct. From then on the layout has its yards levelled, is laid into
     * chunks, sampled for distant terrain and the map, and asked what ground it claims only through here, whatever
     * planned it. Layout IDs are assigned in registration order.
     */

    // Internal
    private NamingManager namingManager;
    private LayoutLotBranch layoutLotBranch;
    private LayoutYardBranch layoutYardBranch;
    private LayoutStampBranch layoutStampBranch;
    private LayoutSurfaceBranch layoutSurfaceBranch;

    // Palette
    private Object2IntOpenHashMap<String> layoutName2LayoutID;
    private ObjectArrayList<LayoutHandle> layoutID2LayoutHandle;
    private ObjectArrayList<LayoutHandle> layoutHandles;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.layoutName2LayoutID = RegistryUtility.createNameIndex();
        this.layoutID2LayoutHandle = RegistryUtility.createPalette();
        this.layoutHandles = new ObjectArrayList<>();

        create(LayoutLoader.class);
        this.layoutLotBranch = create(LayoutLotBranch.class);
        this.layoutYardBranch = create(LayoutYardBranch.class);
        this.layoutStampBranch = create(LayoutStampBranch.class);
        this.layoutSurfaceBranch = create(LayoutSurfaceBranch.class);
    }

    @Override
    protected void get() {
        this.namingManager = get(NamingManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();
        layoutHandles.sort(Comparator.comparing(LayoutHandle::getLayoutName));
    }

    // Management \\

    short registerLayoutName(String layoutName) {
        return (short) RegistryUtility.registerID(
                layoutName2LayoutID, layoutID2LayoutHandle, layoutName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addLayoutHandle(LayoutHandle layoutHandle) {

        short layoutID = layoutHandle.getLayoutID();

        if (layoutID2LayoutHandle.get(layoutID) != null)
            throwException("Duplicate layout name: '" + layoutHandle.getLayoutName()
                    + "' was registered more than once");

        layoutID2LayoutHandle.set(layoutID, layoutHandle);
        layoutHandles.add(layoutHandle);
    }

    void validateNaming(LayoutData layoutData) {
        namingManager.requireNaming(
                WorldSetting.LAYOUT_NAMING_OWNER + layoutData.getLayoutName(), layoutData.getNamingName(), false);
    }

    // On-Demand \\

    public void request(String layoutName) {
        ((LayoutLoader) internalLoader).request(layoutName);
    }

    // Live Edit \\

    public void rebuildLayout(String layoutName, ArpgObjectStruct layoutArpg) {

        LayoutHandle layoutHandle = RegistryUtility.getHandle(layoutName2LayoutID, layoutID2LayoutHandle, layoutName);

        if (layoutHandle == null)
            throw new InternalException("Layout \"" + layoutName
                    + "\" is not a loaded layout — only a layout the game started with can be edited live.");

        LayoutData layoutData = LayoutArpgUtility.parse(layoutName, layoutHandle.getLayoutID(), layoutArpg);

        validateNaming(layoutData);
        layoutHandle.constructor(layoutData);
    }

    // Draft \\

    public LayoutLotStruct placeLotFacing(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            double pointX,
            double pointZ,
            float roadY,
            double headingX,
            double headingZ,
            int side,
            double frontDistance,
            boolean terrace) {
        return layoutLotBranch.placeFacing(
                layoutDraftStruct, constructHandle, pointX, pointZ, roadY, headingX, headingZ, side, frontDistance,
                terrace);
    }

    public LayoutLotStruct placeLotSpanning(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            double pointX,
            double pointZ,
            float roadY,
            double headingX,
            double headingZ) {
        return layoutLotBranch.placeSpanning(layoutDraftStruct, constructHandle, pointX, pointZ, roadY, headingX,
                headingZ);
    }

    public LayoutLotStruct placeLotAt(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float floorY) {
        return layoutLotBranch.placeAt(layoutDraftStruct, constructHandle, quarterTurns, planX, planZ, floorY, false);
    }

    public LayoutLotStruct placeLotBuried(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float floorY) {
        return layoutLotBranch.placeAt(layoutDraftStruct, constructHandle, quarterTurns, planX, planZ, floorY, true);
    }

    public LayoutLotStruct placeLotJoined(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            int originY,
            long planZ) {
        return layoutLotBranch.placeJoined(layoutDraftStruct, constructHandle, quarterTurns, planX, originY, planZ);
    }

    public int probeGround(WorldHandle worldHandle, double planX, double planZ) {
        return layoutLotBranch.probeGround(worldHandle, planX, planZ);
    }

    public LayoutPlanStruct seal(LayoutDraftStruct layoutDraftStruct) {
        return layoutLotBranch.seal(layoutDraftStruct);
    }

    // Stamp \\

    public void levelYards(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            ObjectArrayList<LayoutPlanStruct> layouts,
            SurfacePointStruct surfacePointStruct) {
        layoutYardBranch.level(chunkCoordinate, subChunks, layouts, surfacePointStruct);
    }

    public void stampLayout(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            LayoutPlanStruct layoutPlanStruct,
            FrameTransformStruct frameTransformStruct) {
        layoutStampBranch.stamp(worldHandle, chunkCoordinate, subChunks, layoutPlanStruct, frameTransformStruct);
    }

    // Surface \\

    public void sampleSurface(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldZ,
            double toleranceBlocks,
            LayoutSurfaceStruct layoutSurfaceStruct) {
        layoutSurfaceBranch.sampleSurface(worldHandle, plans, worldX, worldZ, toleranceBlocks, layoutSurfaceStruct);
    }

    public boolean isClaimed(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldZ,
            double marginBlocks) {
        return layoutSurfaceBranch.isClaimed(worldHandle, plans, worldX, worldZ, marginBlocks);
    }

    public LayoutPlanStruct findTown(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldY,
            double worldZ) {
        return layoutSurfaceBranch.findTown(worldHandle, plans, worldX, worldY, worldZ);
    }

    public void findVisit(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldY,
            double worldZ,
            LayoutVisitStruct layoutVisitStruct) {
        layoutSurfaceBranch.findVisit(worldHandle, plans, worldX, worldY, worldZ, layoutVisitStruct);
    }

    // Accessible \\

    public boolean hasLayout(String layoutName) {
        return RegistryUtility.getHandle(layoutName2LayoutID, layoutID2LayoutHandle, layoutName) != null;
    }

    public LayoutHandle getLayoutHandleFromLayoutName(String layoutName) {

        LayoutHandle layoutHandle = RegistryUtility.getHandle(layoutName2LayoutID, layoutID2LayoutHandle, layoutName);

        if (layoutHandle == null) {
            request(layoutName);
            layoutHandle = RegistryUtility.getHandle(layoutName2LayoutID, layoutID2LayoutHandle, layoutName);
        }

        if (layoutHandle == null)
            throwException("Layout \"" + layoutName + "\" was not registered after its on-demand load completed — "
                    + "check for a resource-name/path mismatch in the layout directory.");

        return layoutHandle;
    }

    public short getLayoutIDFromLayoutName(String layoutName) {
        return getLayoutHandleFromLayoutName(layoutName).getLayoutID();
    }

    public ObjectArrayList<LayoutHandle> getLayoutHandles() {
        return layoutHandles;
    }
}
