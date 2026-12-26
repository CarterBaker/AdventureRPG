package editor.bootstrap.layoutplannerpipeline.layoutplannermanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructRoadStruct;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutWallStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.passage.PassageRoofStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.VoxelPreviewSystem;
import editor.bootstrap.constructeditorpipeline.util.VoxelPreviewUtility;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerSetting;
import editor.bootstrap.layoutplannerpipeline.layoutplanner.LayoutPlannerLayer;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;

public class LayoutPlannerViewSystem extends SystemPackage {

    /*
     * Plans the layout the Layout Planner designs and lays out what the
     * preview shows of it. Once the design has rested a moment after any
     * change to it, its layout, its road constructs or the world, a layout
     * and architecture the game has registered are planned through
     * SettlementManager.planPlacement(), the same path generation takes, at
     * the site and numbered variant the planner names, in its architecture,
     * which the planner is told so its Roads node edits the roads it drew;
     * then every construct it stands on its lots, built in that architecture
     * and turned as it will stand, every road along its centreline at its
     * width, every passage by its floor and every curtain wall at its height
     * and thickness, gates left open, is laid into the window's VoxelPreviewSystem. A stage whose eye
     * is shut in the Layers tab is left out. Positions are blocks from the
     * plan's low corner, so nothing lies below zero.
     */

    // Internal
    private LayoutPlannerManager layoutPlannerManager;
    private SettlementManager settlementManager;
    private LayoutManager layoutManager;
    private ConstructManager constructManager;
    private ArchitectureManager architectureManager;
    private WorldEditorManager worldEditorManager;
    private BlockManager blockManager;
    private SubVoxelManager subVoxelManager;
    private VoxelPreviewSystem voxelPreviewSystem;

    // Tiles
    private Int2IntOpenHashMap blockID2Tile;

    // Plan
    private int askedRevision;
    private int askedSettlementRevision;
    private int askedConstructRevision;
    private WorldHandle worldHandle;
    private int restFrames;

    // Shown
    private double originX;
    private double originZ;
    private int originY;
    private int lotCount;
    private int roadCount;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Tiles
        this.blockID2Tile = new Int2IntOpenHashMap();
        this.blockID2Tile.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        // Plan
        this.askedRevision = EngineSetting.INDEX_NOT_FOUND;
        this.askedSettlementRevision = EngineSetting.INDEX_NOT_FOUND;
        this.askedConstructRevision = EngineSetting.INDEX_NOT_FOUND;
        this.restFrames = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.layoutPlannerManager = get(LayoutPlannerManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.constructManager = get(ConstructManager.class);
        this.architectureManager = get(ArchitectureManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.blockManager = get(BlockManager.class);
        this.subVoxelManager = get(SubVoxelManager.class);
        this.voxelPreviewSystem = get(VoxelPreviewSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        WorldHandle worldWorldHandle = worldEditorManager.getOpenWorldHandle();
        int asked = layoutPlannerManager.getRevision();
        int settlements = settlementManager.getRevision();
        int constructs = constructManager.getRevision();

        if (asked != askedRevision || settlements != askedSettlementRevision || constructs != askedConstructRevision
                || worldWorldHandle != worldHandle) {
            this.askedRevision = asked;
            this.askedSettlementRevision = settlements;
            this.askedConstructRevision = constructs;
            this.worldHandle = worldWorldHandle;
            this.restFrames = LayoutPlannerSetting.PLAN_REST_FRAMES;
            return;
        }

        if (restFrames < 0)
            return;

        if (restFrames-- == 0)
            replan(worldWorldHandle);
    }

    private void replan(WorldHandle worldHandle) {

        voxelPreviewSystem.begin();
        this.lotCount = 0;
        this.roadCount = 0;
        this.revision++;

        String layoutName = layoutPlannerManager.getLayoutName();
        String architectureName = layoutPlannerManager.getArchitectureName();

        if (worldHandle == null || layoutName == null || !layoutManager.hasLayout(layoutName)
                || (!architectureName.isEmpty() && !architectureManager.hasArchitecture(architectureName)))
            return;

        WorldPlacementStruct worldPlacementStruct = layoutPlannerManager.resolvePlacement(worldHandle.getPlacements());
        LayoutPlanStruct layoutPlanStruct =
                settlementManager.planPlacement(worldHandle, worldPlacementStruct).getLayout();

        layoutPlannerManager.setPlannedArchitecture(layoutPlanStruct.getArchitectureHandle());
        layOut(layoutPlanStruct);
        voxelPreviewSystem.finish();
        this.lotCount = layoutPlanStruct.getLots().length;
        this.roadCount = layoutPlanStruct.getPaths().length;
    }

    private void layOut(LayoutPlanStruct layoutPlanStruct) {

        int margin = LayoutPlannerSetting.MARGIN_BLOCKS;

        this.originX = Math.floor(layoutPlanStruct.getMinX()) - margin;
        this.originZ = Math.floor(layoutPlanStruct.getMinZ()) - margin;
        this.originY = resolveLowestY(layoutPlanStruct) - margin;

        if (!layoutPlannerManager.isHidden(LayoutPlannerLayer.STREETS))
            for (int i = 0; i < layoutPlanStruct.getPaths().length; i++)
                layRoad(layoutPlanStruct.getPaths()[i]);

        if (!layoutPlannerManager.isHidden(LayoutPlannerLayer.PASSAGES))
            for (int i = 0; i < layoutPlanStruct.getPassages().length; i++)
                layPassage(layoutPlanStruct.getPassages()[i]);

        if (!layoutPlannerManager.isHidden(LayoutPlannerLayer.WALL))
            for (int i = 0; i < layoutPlanStruct.getWalls().length; i++)
                layWall(layoutPlanStruct.getWalls()[i]);

        if (!layoutPlannerManager.isHidden(LayoutPlannerLayer.LOTS))
            for (int i = 0; i < layoutPlanStruct.getLots().length; i++)
                layLot(layoutPlanStruct.getLots()[i], layoutPlanStruct.getArchitectureHandle());
    }

    private int resolveLowestY(LayoutPlanStruct layoutPlanStruct) {

        int lowest = Integer.MAX_VALUE;

        for (int i = 0; i < layoutPlanStruct.getLots().length; i++) {
            LayoutLotStruct layoutLotStruct = layoutPlanStruct.getLots()[i];

            lowest =
                    Math.min(
                    lowest, layoutLotStruct.getAnchorY() + layoutLotStruct.getConstructHandle().getMinOffsetY());
        }

        for (int i = 0; i < layoutPlanStruct.getPaths().length; i++)
            lowest = Math.min(lowest, resolveLowestY(layoutPlanStruct.getPaths()[i]));

        for (int i = 0; i < layoutPlanStruct.getPassages().length; i++)
            lowest = Math.min(lowest, resolveLowestY(layoutPlanStruct.getPassages()[i].getCenterline()));

        for (int i = 0; i < layoutPlanStruct.getWalls().length; i++)
            lowest = Math.min(lowest, resolveLowestY(layoutPlanStruct.getWalls()[i].getCenterline()));

        return lowest == Integer.MAX_VALUE ? 0 : lowest;
    }

    private int resolveLowestY(RoadPathStruct roadPathStruct) {

        int lowest = Integer.MAX_VALUE;

        for (int point = 0; point < roadPathStruct.getPointCount(); point++)
            lowest = Math.min(lowest, (int) Math.floor(roadPathStruct.getPointY(point)));

        return lowest;
    }

    private void layLot(LayoutLotStruct layoutLotStruct, ArchitectureHandle architectureHandle) {

        ConstructHandle constructHandle = layoutLotStruct.getConstructHandle();
        int[] offsetX = constructHandle.getBlockOffsetX();
        int[] offsetY = constructHandle.getBlockOffsetY();
        int[] offsetZ = constructHandle.getBlockOffsetZ();
        short[] blockIDs = constructHandle.getBlockIDs();
        short[] blockSlotIDs = constructHandle.getBlockSlotIDs();
        byte[] blockMasks = constructHandle.getBlockMasks();
        int turns = layoutLotStruct.getQuarterTurns();
        long baseX = (long) Math.floor(layoutLotStruct.getPlanX() - originX);
        long baseZ = (long) Math.floor(layoutLotStruct.getPlanZ() - originZ);

        for (int i = 0; i < constructHandle.getCertainBlockCount(); i++) {

            short blockID = architectureHandle != null && blockSlotIDs[i] != EngineSetting.REGISTRY_RESERVED_ID
                    ? architectureHandle.resolveBlockID(blockSlotIDs[i], blockIDs[i])
                    : blockIDs[i];

            layBlock(
                    (int) (baseX + ConstructPlacementUtility.rotateX(offsetX[i], offsetZ[i], turns)),
                    layoutLotStruct.getAnchorY() + offsetY[i] - originY,
                    (int) (baseZ + ConstructPlacementUtility.rotateZ(offsetX[i], offsetZ[i], turns)),
                    blockID,
                    ConstructPlacementUtility.rotateMask(blockMasks[i] & GeometrySetting.SUB_BLOCK_MASK_FULL, turns));
        }
    }

    private void layRoad(RoadPathStruct roadPathStruct) {

        ConstructRoadStruct constructRoadStruct = roadPathStruct.getRoad();
        short surface = ConstructPlacementUtility.resolveBlockID(
                roadPathStruct.getArchitectureHandle(), constructRoadStruct.getSurfaceSlotIDs()[0],
                constructRoadStruct.getSurfaceBlockIDs()[0]);
        int half = (int) Math.floor(constructRoadStruct.getHalfWidthBlocks());

        walk(roadPathStruct, half, 1, surface, null);
    }

    private void layPassage(PassagePathStruct passagePathStruct) {

        RoadPathStruct centerlineRoadPathStruct = passagePathStruct.getCenterline();
        PassageRoofStruct passageRoofStruct = passagePathStruct.getPassage().getRoof();
        int floorBlockID = passageRoofStruct != null
                && passageRoofStruct.getLiningBlockID() != EngineSetting.REGISTRY_RESERVED_ID
                ? ConstructPlacementUtility.resolveBlockID(centerlineRoadPathStruct.getArchitectureHandle(),
                        passageRoofStruct.getLiningSlotID(), passageRoofStruct.getLiningBlockID())
                : blockManager.getBlockIDFromBlockName(LayoutPlannerSetting.LAYOUT_PLANNER_PASSAGE_BLOCK_NAME);

        walk(centerlineRoadPathStruct, (int) passagePathStruct.getHalfWidthBlocks()[0], 1,
                (short) floorBlockID, null);
    }

    private void layWall(LayoutWallStruct layoutWallStruct) {

        int half = (int) Math.floor(layoutWallStruct.getWall().getHalfThicknessBlocks());

        walk(
                layoutWallStruct.getCenterline(), half, layoutWallStruct.getWall().getHeightBlocks(),
                layoutWallStruct.getWall().getWallBlockID(), layoutWallStruct);
    }

    private void walk(
            RoadPathStruct roadPathStruct,
            int half,
            int height,
            short blockID,
            LayoutWallStruct layoutWallStruct) {
        for (int point = 1; point < roadPathStruct.getPointCount(); point++) {

            double fromX = roadPathStruct.getPointX(point - 1);
            double fromZ = roadPathStruct.getPointZ(point - 1);
            double length =
                    Math.hypot(roadPathStruct.getPointX(point) - fromX, roadPathStruct.getPointZ(point) - fromZ);
            int samples = Math.max(1, (int) Math.ceil(length));

            for (int sample = 0; sample < samples; sample++) {

                float share = (float) sample / samples;
                float along = roadPathStruct.getPointDistance(point - 1)
                        + share * (roadPathStruct.getPointDistance(point) - roadPathStruct.getPointDistance(point - 1));

                if (layoutWallStruct != null && layoutWallStruct.isGate(along))
                    continue;

                int x = (int) Math.floor(fromX + (roadPathStruct.getPointX(point) - fromX) * share - originX);
                int z = (int) Math.floor(fromZ + (roadPathStruct.getPointZ(point) - fromZ) * share - originZ);
                int y = (int) Math.floor(roadPathStruct.getPointY(point - 1)
                        + (roadPathStruct.getPointY(point) - roadPathStruct.getPointY(point - 1)) * share) - originY;

                for (int dz = -half; dz <= half; dz++)
                    for (int dx = -half; dx <= half; dx++)
                        for (int dy = 0; dy < height; dy++)
                            layBlock(x + dx, y + dy, z + dz, blockID, GeometrySetting.SUB_BLOCK_MASK_FULL);
            }
        }
    }

    private void layBlock(int x, int y, int z, short blockID, int mask) {
        voxelPreviewSystem.layBlock(x, y, z, resolveTile(blockID), mask);
    }

    private int resolveTile(short blockID) {

        int tile = blockID2Tile.get(blockID);

        if (tile != EngineSetting.INDEX_NOT_FOUND || blockID2Tile.containsKey(blockID))
            return tile;

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(blockID);

        tile = VoxelPreviewUtility.resolveLaidTile(subVoxelManager, blockHandle);
        blockID2Tile.put(blockID, tile);

        return tile;
    }

    // Accessible \\

    public int getLotCount() {
        return lotCount;
    }

    public int getRoadCount() {
        return roadCount;
    }

    public int getRevision() {
        return revision;
    }
}
