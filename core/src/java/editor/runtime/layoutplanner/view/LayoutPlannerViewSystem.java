package editor.runtime.layoutplanner.view;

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
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import editor.bootstrap.layoutplannerpipeline.layoutplanner.LayoutPlannerNode;
import editor.bootstrap.layoutplannerpipeline.layoutplannermanager.LayoutPlannerManager;
import editor.runtime.layoutplanner.LayoutPlannerSetting;
import editor.runtime.voxelpreview.VoxelPreviewSystem;
import editor.runtime.voxelpreview.VoxelPreviewUtility;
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
     * width and every curtain wall at its height and thickness, gates left
     * open, is laid into the window's VoxelPreviewSystem. A stage whose eye
     * is shut in the Layers tab is left out. Positions are blocks from the
     * plan's low corner, so nothing lies below zero.
     */

    // Internal
    private LayoutPlannerManager layoutPlannerManager;
    private SettlementManager settlementManager;
    private LayoutManager layoutManager;
    private ConstructManager constructManager;
    private ArchitectureManager architectureManager;
    private WorldManager worldManager;
    private BlockManager blockManager;
    private SubVoxelManager subVoxelManager;
    private VoxelPreviewSystem voxelPreviewSystem;

    // Tiles — each block's tile, resolved the first time it is laid
    private Int2IntOpenHashMap blockID2Tile;

    // Plan — what was asked for last, and how long it has rested
    private int askedRevision;
    private int askedSettlementRevision;
    private int askedConstructRevision;
    private WorldHandle askedWorld;
    private int restFrames;

    // Shown — the low corner the plan is laid from and what the plan holds
    private double originX;
    private double originZ;
    private int originY;
    private boolean planned;
    private int lotCount;
    private int roadCount;
    private int revision;

    // Base \\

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
        this.worldManager = get(WorldManager.class);
        this.blockManager = get(BlockManager.class);
        this.subVoxelManager = get(SubVoxelManager.class);
        this.voxelPreviewSystem = get(VoxelPreviewSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        WorldHandle world = worldManager.getActiveWorld();
        int asked = layoutPlannerManager.getRevision();
        int settlements = settlementManager.getRevision();
        int constructs = constructManager.getRevision();

        if (asked != askedRevision || settlements != askedSettlementRevision || constructs != askedConstructRevision
                || world != askedWorld) {
            this.askedRevision = asked;
            this.askedSettlementRevision = settlements;
            this.askedConstructRevision = constructs;
            this.askedWorld = world;
            this.restFrames = LayoutPlannerSetting.PLAN_REST_FRAMES;
            return;
        }

        if (restFrames < 0)
            return;

        if (restFrames-- == 0)
            replan(world);
    }

    // The design planned afresh and laid out, or nothing shown when there is nothing to plan
    private void replan(WorldHandle world) {

        voxelPreviewSystem.begin();
        this.planned = false;
        this.lotCount = 0;
        this.roadCount = 0;
        this.revision++;

        String layoutName = layoutPlannerManager.getLayoutName();
        String architectureName = layoutPlannerManager.getArchitectureName();

        if (world == null || layoutName == null || !layoutManager.hasLayout(layoutName)
                || (!architectureName.isEmpty() && !architectureManager.hasArchitecture(architectureName)))
            return;

        WorldPlacementStruct placement = layoutPlannerManager.resolvePlacement(world.getPlacements());
        LayoutPlanStruct plan = settlementManager.planPlacement(world, placement).getLayout();

        layoutPlannerManager.setPlannedArchitecture(plan.getArchitectureHandle());
        layOut(plan);
        voxelPreviewSystem.finish();
        this.planned = true;
        this.lotCount = plan.getLots().length;
        this.roadCount = plan.getPaths().length;
    }

    private void layOut(LayoutPlanStruct plan) {

        int margin = LayoutPlannerSetting.MARGIN_BLOCKS;

        this.originX = Math.floor(plan.getMinX()) - margin;
        this.originZ = Math.floor(plan.getMinZ()) - margin;
        this.originY = resolveLowestY(plan) - margin;

        if (!layoutPlannerManager.isHidden(LayoutPlannerNode.STREETS))
            for (int i = 0; i < plan.getPaths().length; i++)
                layRoad(plan.getPaths()[i]);

        if (!layoutPlannerManager.isHidden(LayoutPlannerNode.WALL))
            for (int i = 0; i < plan.getWalls().length; i++)
                layWall(plan.getWalls()[i]);

        if (!layoutPlannerManager.isHidden(LayoutPlannerNode.LOTS))
            for (int i = 0; i < plan.getLots().length; i++)
                layLot(plan.getLots()[i], plan.getArchitectureHandle());
    }

    // The lowest height anything the plan lays reaches
    private int resolveLowestY(LayoutPlanStruct plan) {

        int lowest = Integer.MAX_VALUE;

        for (int i = 0; i < plan.getLots().length; i++) {
            LayoutLotStruct lot = plan.getLots()[i];
            lowest = Math.min(lowest, lot.getAnchorY() + lot.getConstructHandle().getMinOffsetY());
        }

        for (int i = 0; i < plan.getPaths().length; i++)
            for (int point = 0; point < plan.getPaths()[i].getPointCount(); point++)
                lowest = Math.min(lowest, (int) Math.floor(plan.getPaths()[i].getPointY(point)));

        for (int i = 0; i < plan.getWalls().length; i++)
            for (int point = 0; point < plan.getWalls()[i].getCenterline().getPointCount(); point++)
                lowest = Math.min(lowest, (int) Math.floor(plan.getWalls()[i].getCenterline().getPointY(point)));

        return lowest == Integer.MAX_VALUE ? 0 : lowest;
    }

    // Every block a lot's construct lays, built in the plan's architecture and turned as it stands
    private void layLot(LayoutLotStruct lot, ArchitectureHandle architectureHandle) {

        ConstructHandle construct = lot.getConstructHandle();
        int[] offsetX = construct.getBlockOffsetX();
        int[] offsetY = construct.getBlockOffsetY();
        int[] offsetZ = construct.getBlockOffsetZ();
        short[] blockIDs = construct.getBlockIDs();
        short[] blockSlotIDs = construct.getBlockSlotIDs();
        byte[] blockMasks = construct.getBlockMasks();
        int turns = lot.getQuarterTurns();
        long baseX = (long) Math.floor(lot.getPlanX() - originX);
        long baseZ = (long) Math.floor(lot.getPlanZ() - originZ);

        for (int i = 0; i < blockIDs.length; i++) {

            short blockID = architectureHandle != null && blockSlotIDs[i] != EngineSetting.REGISTRY_RESERVED_ID
                    ? architectureHandle.resolveBlockID(blockSlotIDs[i], blockIDs[i])
                    : blockIDs[i];

            layBlock(
                    (int) (baseX + ConstructPlacementUtility.rotateX(offsetX[i], offsetZ[i], turns)),
                    lot.getAnchorY() + offsetY[i] - originY,
                    (int) (baseZ + ConstructPlacementUtility.rotateZ(offsetX[i], offsetZ[i], turns)),
                    blockID,
                    ConstructPlacementUtility.rotateMask(blockMasks[i] & GeometrySetting.SUB_BLOCK_MASK_FULL, turns));
        }
    }

    // A road's surface laid a block thick along its centreline, as wide as the road, in the architecture building it
    private void layRoad(RoadPathStruct path) {

        ConstructRoadStruct road = path.getRoad();
        short surface = ConstructPlacementUtility.resolveBlockID(
                path.getArchitectureHandle(), road.getSurfaceSlotIDs()[0], road.getSurfaceBlockIDs()[0]);
        int half = (int) Math.floor(road.getHalfWidthBlocks());

        walk(path, half, 1, surface, null);
    }

    // A curtain wall raised along its centreline, as thick and high as the architecture builds it, gates left open
    private void layWall(LayoutWallStruct wall) {

        int half = (int) Math.floor(wall.getWall().getHalfThicknessBlocks());

        walk(wall.getCenterline(), half, wall.getWall().getHeightBlocks(), wall.getWall().getWallBlockID(), wall);
    }

    // A square column swept a block at a time along a centreline, skipping a wall's gates
    private void walk(RoadPathStruct path, int half, int height, short blockID, LayoutWallStruct wall) {

        for (int point = 1; point < path.getPointCount(); point++) {

            double fromX = path.getPointX(point - 1);
            double fromZ = path.getPointZ(point - 1);
            double length = Math.hypot(path.getPointX(point) - fromX, path.getPointZ(point) - fromZ);
            int samples = Math.max(1, (int) Math.ceil(length));

            for (int sample = 0; sample < samples; sample++) {

                float share = (float) sample / samples;
                float along = path.getPointDistance(point - 1)
                        + share * (path.getPointDistance(point) - path.getPointDistance(point - 1));

                if (wall != null && wall.isGate(along))
                    continue;

                int x = (int) Math.floor(fromX + (path.getPointX(point) - fromX) * share - originX);
                int z = (int) Math.floor(fromZ + (path.getPointZ(point) - fromZ) * share - originZ);
                int y = (int) Math.floor(path.getPointY(point - 1)
                        + (path.getPointY(point) - path.getPointY(point - 1)) * share) - originY;

                for (int dz = -half; dz <= half; dz++)
                    for (int dx = -half; dx <= half; dx++)
                        for (int dy = 0; dy < height; dy++)
                            layBlock(x + dx, y + dy, z + dz, blockID, SubBlockUtility.MASK_FULL);
            }
        }
    }

    // One block laid by its tile, air left out
    private void layBlock(int x, int y, int z, short blockID, int mask) {
        voxelPreviewSystem.layBlock(x, y, z, resolveTile(blockID), mask);
    }

    // A block's tile, INDEX_NOT_FOUND for air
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

    // Whether the last plan stood the layout up, and what it holds
    public boolean isPlanned() {
        return planned;
    }

    public int getLotCount() {
        return lotCount;
    }

    public int getRoadCount() {
        return roadCount;
    }

    // Moves whenever the preview is planned again
    public int getRevision() {
        return revision;
    }
}
