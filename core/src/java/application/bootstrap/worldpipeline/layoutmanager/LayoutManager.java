package application.bootstrap.worldpipeline.layoutmanager;

import java.util.Comparator;

import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceStruct;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.FrameTransformStruct;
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
     * Owns the layout palette, every shape a place can take, each of a kind
     * naming the formula that plans it, and is the one home of pathed
     * layouts, the arrangement of roads, walls and constructs on lots that
     * settlements, the roads between them, and any later pathed content such
     * as dungeons are planned as. Every layout is resolved in awake(), before
     * any chunk generates; one edited live keeps its handle and ID and takes
     * the new data. A planner grows a LayoutDraftStruct, fitting each lot
     * through here so lots always face and keep clear of their roads alike,
     * and seals it into an immutable LayoutPlanStruct. From then on the
     * layout is laid into chunks, sampled for distant terrain and the map,
     * and asked what ground it claims only through here, whatever planned
     * it. Layout IDs are assigned in registration order.
     */

    // Internal
    private LayoutLotBranch layoutLotBranch;
    private LayoutStampBranch layoutStampBranch;
    private LayoutSurfaceBranch layoutSurfaceBranch;

    // Palette
    private Object2IntOpenHashMap<String> layoutName2LayoutID;
    private ObjectArrayList<LayoutHandle> layoutID2LayoutHandle;
    private ObjectArrayList<LayoutHandle> layoutHandles;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.layoutName2LayoutID = RegistryUtility.createNameIndex();
        this.layoutID2LayoutHandle = RegistryUtility.createPalette();
        this.layoutHandles = new ObjectArrayList<>();

        create(LayoutLoader.class);
        this.layoutLotBranch = create(LayoutLotBranch.class);
        this.layoutStampBranch = create(LayoutStampBranch.class);
        this.layoutSurfaceBranch = create(LayoutSurfaceBranch.class);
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

    // Live Edit \\

    // A loaded layout rebuilt in place from an edit; throws a catchable InternalException, leaving the layout as it
    // was, when the edit cannot go live
    public void rebuildLayout(String layoutName, ArpgObjectStruct layoutArpg) {

        LayoutHandle layoutHandle = RegistryUtility.getHandle(layoutName2LayoutID, layoutID2LayoutHandle, layoutName);

        if (layoutHandle == null)
            throw new InternalException("Layout \"" + layoutName
                    + "\" is not a loaded layout — only a layout the game started with can be edited live.");

        layoutHandle.constructor(LayoutArpgUtility.parse(layoutName, layoutHandle.getLayoutID(), layoutArpg));
    }

    // On-Demand \\

    public void request(String layoutName) {
        ((LayoutLoader) internalLoader).request(layoutName);
    }

    // Draft \\

    // Worker — a construct beside a road point on one side of it, its front turned to face the road; null when it
    // cannot stand there
    public LayoutLotStruct placeLotFacing(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            double pointX,
            double pointZ,
            float roadY,
            double headingX,
            double headingZ,
            int side,
            double frontDistance) {
        return layoutLotBranch.placeFacing(
                draft, constructHandle, pointX, pointZ, roadY, headingX, headingZ, side, frontDistance);
    }

    // Worker — a construct standing over a road point, running along it; null when it cannot stand there
    public LayoutLotStruct placeLotSpanning(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            double pointX,
            double pointZ,
            float roadY,
            double headingX,
            double headingZ) {
        return layoutLotBranch.placeSpanning(draft, constructHandle, pointX, pointZ, roadY, headingX, headingZ);
    }

    // Worker — a construct stood exactly where asked, kept only clear of other lots; null when one is in the way
    public LayoutLotStruct placeLotAt(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float floorY) {
        return layoutLotBranch.placeAt(draft, constructHandle, quarterTurns, planX, planZ, floorY);
    }

    // Worker — a piece stood with its origin exactly where its connectors put it, kept only out of other lots'
    // volumes; null when one is in the way
    public LayoutLotStruct placeLotJoined(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            int originY,
            long planZ) {
        return layoutLotBranch.placeJoined(draft, constructHandle, quarterTurns, planX, originY, planZ);
    }

    // Worker — the ground's top block at a column of a layout, LAYOUT_GROUND_FLOODED where water stands over it
    public int probeGround(WorldHandle worldHandle, double planX, double planZ) {
        return layoutLotBranch.probeGround(worldHandle, planX, planZ);
    }

    public LayoutPlanStruct seal(LayoutDraftStruct draft) {
        return layoutLotBranch.seal(draft);
    }

    // Stamp \\

    // Worker — a layout's share of a chunk, the chunk's columns carried into the layout's frame by the transform
    public void stampLayout(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            LayoutPlanStruct plan,
            FrameTransformStruct chunkToLayout) {
        layoutStampBranch.stamp(worldHandle, chunkCoordinate, subChunks, plan, chunkToLayout);
    }

    // Surface \\

    // Worker — what the layouts show at a world point seen from afar, everything widened by a tolerance
    public void sampleSurface(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldZ,
            double toleranceBlocks,
            LayoutSurfaceStruct out) {
        layoutSurfaceBranch.sampleSurface(worldHandle, plans, worldX, worldZ, toleranceBlocks, out);
    }

    // Worker — true when any of the layouts claims ground within a margin of a world point
    public boolean isClaimed(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldZ,
            double marginBlocks) {
        return layoutSurfaceBranch.isClaimed(worldHandle, plans, worldX, worldZ, marginBlocks);
    }

    // Any thread — the lot of the planned layouts whose construct holds a world point, written to out
    public void findVisit(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldY,
            double worldZ,
            LayoutVisitStruct out) {
        layoutSurfaceBranch.findVisit(worldHandle, plans, worldX, worldY, worldZ, out);
    }

    // Accessible \\

    public boolean hasLayout(String layoutName) {
        return RegistryUtility.getHandle(layoutName2LayoutID, layoutID2LayoutHandle, layoutName) != null;
    }

    public LayoutHandle getLayoutHandleFromLayoutName(String layoutName) {

        LayoutHandle handle = RegistryUtility.getHandle(layoutName2LayoutID, layoutID2LayoutHandle, layoutName);

        if (handle == null) {
            request(layoutName);
            handle = RegistryUtility.getHandle(layoutName2LayoutID, layoutID2LayoutHandle, layoutName);
        }

        if (handle == null)
            throwException("Layout \"" + layoutName + "\" was not registered after its on-demand load completed — "
                    + "check for a resource-name/path mismatch in the layout directory.");

        return handle;
    }

    public short getLayoutIDFromLayoutName(String layoutName) {
        return getLayoutHandleFromLayoutName(layoutName).getLayoutID();
    }

    public ObjectArrayList<LayoutHandle> getLayoutHandles() {
        return layoutHandles;
    }
}
