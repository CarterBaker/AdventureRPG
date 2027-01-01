package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructBuildInstance;
import application.bootstrap.worldpipeline.construct.ConstructBuildPlanStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemOrigin;
import application.bootstrap.worldpipeline.worlditem.WorldItemPlacementStruct;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Coordinate4Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructBuildLayBranch extends BranchPackage {

    /*
     * Stands the courses of a structure in the loaded world as they are fitted, and takes them out as it comes down,
     * for ConstructBuildManager. Only the cells and furniture of that one course are touched, laid as generation would
     * lay them, a course at the ground filled down to it; a chunk loaded later is stamped as far as the building has
     * come. A cell a player has changed is left as it is, and so is furniture something was put into.
     */

    // Internal
    private BlockPlacementSystem blockPlacementSystem;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private FurnishingManager furnishingManager;
    private SaveManager saveManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private WorldStreamManager worldStreamManager;
    private ConstructStampBranch constructStampBranch;

    // Scratch
    private GlobeFrameStruct globeFrameStruct;
    private SurfacePointStruct surfacePointStruct;
    private WorldItemPlacementStruct worldItemPlacementStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.globeFrameStruct = new GlobeFrameStruct();
        this.surfacePointStruct = new SurfacePointStruct();
        this.worldItemPlacementStruct = new WorldItemPlacementStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.saveManager = get(SaveManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.constructStampBranch = get(ConstructStampBranch.class);
    }

    // Anchor \\

    void locate(ConstructBuildInstance constructBuildInstance, GridInstance gridInstance, long chunkCoordinate) {

        WorldPlacementStruct worldPlacementStruct = constructBuildInstance.getPlacement();

        gridInstance.resolveFrame(chunkCoordinate, globeFrameStruct);
        surfacePointStruct.setHome(
                gridInstance.getWorldHandle(), chunkCoordinate, globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns());

        long anchorX = surfacePointStruct.toChartBlockX(
                worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ());
        long anchorZ = surfacePointStruct.toChartBlockZ(
                worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ());

        constructBuildInstance.setAnchor(anchorX, anchorZ,
                worldPlacementStruct.getQuarterTurns() + surfacePointStruct.resolveBlock(anchorX, anchorZ).getTurns());
    }

    // Course \\

    void showCourse(ConstructBuildInstance constructBuildInstance, int course) {

        ConstructBuildPlanStruct constructBuildPlanStruct = constructBuildInstance.getPlan();
        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        boolean standing = course < constructBuildInstance.getFittedCount();

        for (int i = 0; i < grids.size(); i++) {

            if (grids.get(i).getWorldHandle() != constructBuildInstance.getWorldHandle())
                continue;

            locate(constructBuildInstance, grids.get(i), grids.get(i).getActiveChunkCoordinate());

            for (int block = 0; block < constructBuildPlanStruct.getBlockCount(); block++)
                if (constructBuildPlanStruct.getBlockCourse(block) == course)
                    layBlock(constructBuildInstance, block, standing);

            for (int slot = 0; slot < constructBuildPlanStruct.getFurnishingCount(); slot++)
                if (constructBuildPlanStruct.getFurnishingCourse(slot) == course)
                    layFurniture(constructBuildInstance, slot, standing);
        }
    }

    // Blocks \\

    private void layBlock(ConstructBuildInstance constructBuildInstance, int block, boolean standing) {

        ConstructHandle constructHandle = constructBuildInstance.getConstructHandle();
        int turns = constructBuildInstance.getQuarterTurns();
        int offsetX = constructHandle.getBlockOffsetX()[block];
        int offsetZ = constructHandle.getBlockOffsetZ()[block];
        long chartX = constructBuildInstance.getAnchorX()
                + ConstructPlacementUtility.rotateX(offsetX, offsetZ, turns);
        long chartZ = constructBuildInstance.getAnchorZ()
                + ConstructPlacementUtility.rotateZ(offsetX, offsetZ, turns);
        int worldY = constructBuildInstance.getAnchorY() + constructHandle.getBlockOffsetY()[block];
        ChunkInstance chunkInstance = findChunk(constructBuildInstance, chartX, chartZ);

        if (chunkInstance == null || worldY < 1 || worldY >= EngineSetting.WORLD_HEIGHT_BLOCKS)
            return;

        int localX = (int) Math.floorMod(chartX, (long) EngineSetting.CHUNK_SIZE);
        int localZ = (int) Math.floorMod(chartZ, (long) EngineSetting.CHUNK_SIZE);

        if (!standing) {
            layCell(chunkInstance, localX, worldY, localZ, EngineSetting.REGISTRY_RESERVED_ID,
                    GeometrySetting.SUB_BLOCK_MASK_EMPTY, WorldSetting.DEFAULT_BLOCK_ORIENTATION,
                    WorldSetting.COVERAGE_NONE);
            return;
        }

        layCell(chunkInstance, localX, worldY, localZ,
                ConstructPlacementUtility.resolveBlockID(
                        constructBuildInstance.getArchitectureHandle(), constructHandle.getBlockSlotIDs()[block],
                        constructHandle.getBlockIDs()[block]),
                ConstructPlacementUtility.rotateMask(
                        constructHandle.getBlockMasks()[block] & GeometrySetting.SUB_BLOCK_MASK_FULL, turns),
                ConstructPlacementUtility.rotateOrientation(constructHandle.getBlockOrientations()[block], turns),
                constructHandle.getBlockCoverages()[block]);

        if (constructHandle.hasFoundation() && constructHandle.getBlockOffsetY()[block] <= 0)
            layFoundation(constructBuildInstance, chunkInstance, localX, worldY - 1, localZ);
    }

    private void layFoundation(
            ConstructBuildInstance constructBuildInstance,
            ChunkInstance chunkInstance,
            int localX,
            int topY,
            int localZ) {

        ConstructHandle constructHandle = constructBuildInstance.getConstructHandle();
        short blockID = ConstructPlacementUtility.resolveBlockID(
                constructBuildInstance.getArchitectureHandle(), constructHandle.getFoundationSlotID(),
                constructHandle.getFoundationBlockID());

        for (int worldY = topY; worldY > 0 && chunkInstance.getSubChunk(worldY / EngineSetting.CHUNK_SIZE)
                .isAir(Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ)); worldY--)
            layCell(chunkInstance, localX, worldY, localZ, blockID, GeometrySetting.SUB_BLOCK_MASK_FULL,
                    WorldSetting.DEFAULT_BLOCK_ORIENTATION, WorldSetting.COVERAGE_NONE);
    }

    private void layCell(
            ChunkInstance chunkInstance,
            int localX,
            int worldY,
            int localZ,
            short blockID,
            int mask,
            short orientation,
            short coverage) {

        int subChunkY = worldY / EngineSetting.CHUNK_SIZE;
        int packedXYZ = Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ);

        if (!saveManager.isEdited(chunkInstance, subChunkY, packedXYZ))
            blockPlacementSystem.layCell(chunkInstance, subChunkY, packedXYZ, blockID, mask, orientation, coverage);
    }

    private ChunkInstance findChunk(ConstructBuildInstance constructBuildInstance, long chartX, long chartZ) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(WorldWrapUtility.wrapAroundWorld(
                constructBuildInstance.getWorldHandle(), Coordinate2Long.pack(
                        (int) Math.floorDiv(chartX, (long) EngineSetting.CHUNK_SIZE),
                        (int) Math.floorDiv(chartZ, (long) EngineSetting.CHUNK_SIZE))));

        return chunkInstance != null
                && chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.ITEM_STAND_DATA)
                        ? chunkInstance
                        : null;
    }

    // Furniture \\

    private void layFurniture(ConstructBuildInstance constructBuildInstance, int slot, boolean standing) {

        FurnishingSlotStruct furnishingSlotStruct =
                constructBuildInstance.getConstructHandle().getFurnishings().get(slot);
        int turns = constructBuildInstance.getQuarterTurns();
        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        long subX = constructBuildInstance.getAnchorX() * resolution + ConstructPlacementUtility.rotateX(
                furnishingSlotStruct.getCornerX(), furnishingSlotStruct.getCornerZ(), turns);
        long subZ = constructBuildInstance.getAnchorZ() * resolution + ConstructPlacementUtility.rotateZ(
                furnishingSlotStruct.getCornerX(), furnishingSlotStruct.getCornerZ(), turns);
        long chartX = Math.floorDiv(subX, (long) resolution);
        long chartZ = Math.floorDiv(subZ, (long) resolution);
        ChunkInstance chunkInstance = findChunk(constructBuildInstance, chartX, chartZ);

        if (chunkInstance == null)
            return;

        long placementSeed = constructStampBranch.resolvePlacementSeed(
                constructBuildInstance.getWorldHandle(), constructBuildInstance.getConstructHandle(),
                constructBuildInstance.getAnchorX(), constructBuildInstance.getAnchorZ());
        ItemDefinitionHandle itemDefinitionHandle = furnishingManager.drawItem(
                constructBuildInstance.getArchitectureHandle(), furnishingSlotStruct.getFurnishingID(),
                constructStampBranch.resolveItemRoll(
                        constructStampBranch.resolveSlotSeed(placementSeed, slot, furnishingSlotStruct)));
        long chunkSubVoxels = (long) EngineSetting.CHUNK_SIZE * resolution;
        long packedPosition = Coordinate4Long.pack(
                (int) Math.floorMod(subX, chunkSubVoxels),
                constructBuildInstance.getAnchorY() * resolution + furnishingSlotStruct.getCornerY(),
                (int) Math.floorMod(subZ, chunkSubVoxels),
                itemRotationBufferSystem.turnOrientation(furnishingSlotStruct.getOrientation(), turns));

        if (!standing) {
            takeFurniture(chunkInstance, itemDefinitionHandle, packedPosition);
            return;
        }

        worldItemPlacementStruct.set(chunkInstance.getCoordinate(), packedPosition);
        worldItemPlacementSystem.placeFurniture(
                worldItemPlacementStruct, itemDefinitionHandle, LootSetting.LOOT_TABLE_NONE);
    }

    private void takeFurniture(
            ChunkInstance chunkInstance,
            ItemDefinitionHandle itemDefinitionHandle,
            long packedPosition) {

        ObjectArrayList<WorldItemInstance> items = chunkInstance.getWorldItemInstancePaletteHandle().getItems();

        for (int i = 0; i < items.size(); i++) {

            WorldItemInstance worldItemInstance = items.get(i);

            if (worldItemInstance.getPackedPosition() == packedPosition
                    && worldItemInstance.getOrigin() != WorldItemOrigin.PLACED
                    && worldItemInstance.getItemDefinitionHandle() == itemDefinitionHandle) {
                worldItemPlacementSystem.removeItem(chunkInstance, worldItemInstance);
                return;
            }
        }
    }

    // Place \\

    void placeCourse(ConstructBuildInstance constructBuildInstance, int course, Vector3 out) {

        ConstructHandle constructHandle = constructBuildInstance.getConstructHandle();
        ConstructBuildPlanStruct constructBuildPlanStruct = constructBuildInstance.getPlan();
        int turns = constructBuildInstance.getQuarterTurns();

        for (int block = 0; block < constructBuildPlanStruct.getBlockCount(); block++) {

            if (constructBuildPlanStruct.getBlockCourse(block) != course)
                continue;

            int offsetX = constructHandle.getBlockOffsetX()[block];
            int offsetZ = constructHandle.getBlockOffsetZ()[block];

            out.add(ConstructPlacementUtility.rotateX(offsetX, offsetZ, turns),
                    constructHandle.getBlockOffsetY()[block],
                    ConstructPlacementUtility.rotateZ(offsetX, offsetZ, turns));
            return;
        }

        for (int slot = 0; slot < constructBuildPlanStruct.getFurnishingCount(); slot++) {

            if (constructBuildPlanStruct.getFurnishingCourse(slot) != course)
                continue;

            FurnishingSlotStruct furnishingSlotStruct = constructHandle.getFurnishings().get(slot);
            float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

            out.add(ConstructPlacementUtility.rotateX(
                            furnishingSlotStruct.getCornerX(), furnishingSlotStruct.getCornerZ(), turns) * scale,
                    furnishingSlotStruct.getCornerY() * scale,
                    ConstructPlacementUtility.rotateZ(
                            furnishingSlotStruct.getCornerX(), furnishingSlotStruct.getCornerZ(), turns) * scale);
            return;
        }
    }
}
