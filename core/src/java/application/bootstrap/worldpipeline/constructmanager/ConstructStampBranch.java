package application.bootstrap.worldpipeline.constructmanager;

import java.util.Arrays;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.possessionmanager.PossessionManager;
import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.furnishingpipeline.filling.FillingLayoutStruct;
import application.bootstrap.furnishingpipeline.fillingmanager.FillingManager;
import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructBuildPlanStruct;
import application.bootstrap.worldpipeline.construct.ConstructDamageStruct;
import application.bootstrap.worldpipeline.construct.ConstructDwellingStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructPartStruct;
import application.bootstrap.worldpipeline.construct.ConstructSpawnStruct;
import application.bootstrap.worldpipeline.construct.ConstructSurfaceType;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ChunkWriteUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.bootstrap.worldpipeline.worlditem.WorldItemStruct;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.Settings;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Coordinate4Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructStampBranch extends BranchPackage {

    /*
     * Async — the one way a construct is laid into a chunk, whether it placed
     * itself, was placed by hand or stands on a settlement's lot. Only the chunk's
     * own columns are written, so every chunk a construct reaches lays its share
     * independently. Its certain blocks, furnishings and spawns are laid by every
     * placement, those of a chanced part only where the placement drew it. A
     * construct that clears terrain first carves the ground
     * standing inside its footprint down to its lowest block, under an eave or an
     * arch only down to the ground it stands on, or underground only
     * the space it fills; its blocks are then laid turned, each
     * block slot taking the block of the architecture building it, if that fills
     * the slot, orientation and sub-block mask alike, a foundation is filled from
     * the lowest solid block of every column that reaches its ground layer down to
     * the ground, never under an eave or an arch, or underground down through any
     * open cave to the first solid block, and every place it comes furnished at
     * whose item corner falls in the chunk draws its furniture as a world item,
     * the architecture's own piece where it fills the table, carrying the loot
     * table a container found there is filled from — save the places a home leaves
     * to its household, the tables its NPC's possessions are drawn from, which
     * stand as the household comes by them. What the generated world lays on a
     * place marked with a filling is laid with it, each thing by the chunk its
     * own corner falls in, so a shelf across two chunks is filled by both;
     * nothing is laid in what a player built. Every spot it is lived at whose block
     * falls in the chunk records its NPC as a world spawn, and a place anyone
     * lives at — a home, an inn, a commons — is recorded as a world spawn of it
     * where its first floor cell falls, knowing the architecture it was built in.
     * A settlement's lot is weathered as ConstructWeatheringBranch says: every
     * block that storms or age have down now is taken out, its rubble lying at
     * its foot until somebody has picked it up. One a player still has going up is laid as far
     * as its plan has come, with pegs at its corners and nobody living there.
     * Every roll is salted by the world, the construct and its anchor, so a
     * construct furnishes and is lived in alike in every chunk and every session.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private BlockManager blockManager;
    private FurnishingManager furnishingManager;
    private FillingManager fillingManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ClockManager clockManager;
    private PossessionManager possessionManager;
    private NpcManager npcManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private ConstructStampAsyncContainer stampContainer;

    // Settings
    private int chunkSize;
    private int subVoxelResolution;
    private int chunkSubVoxels;
    private int worldHeightSubVoxels;

    // Pegs
    private short pegBlockID;
    private int pegMask;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.stampContainer = create(ConstructStampAsyncContainer.class);

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.subVoxelResolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.chunkSubVoxels = EngineSetting.CHUNK_SIZE * EngineSetting.SUB_VOXEL_RESOLUTION;
        this.worldHeightSubVoxels = EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE
                * EngineSetting.SUB_VOXEL_RESOLUTION;

        // Pegs
        this.pegMask = SubBlockUtility.getOctantBit(SubBlockUtility.getOctant(0, 0, 0))
                | SubBlockUtility.getOctantBit(SubBlockUtility.getOctant(0, 1, 0));
    }

    @Override
    protected void get() {

        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.blockManager = get(BlockManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.fillingManager = get(FillingManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.clockManager = get(ClockManager.class);
        this.possessionManager = get(PossessionManager.class);
        this.npcManager = get(NpcManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
    }

    @Override
    protected void awake() {
        this.pegBlockID = (short) blockManager.getBlockIDFromBlockName(WorldSetting.CONSTRUCT_BUILD_PEG_BLOCK);
    }

    // Stamp \\

    void stamp(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long anchorX,
            long anchorZ,
            int anchorY,
            int quarterTurns,
            ConstructDamageStruct constructDamageStruct,
            ConstructBuildPlanStruct constructBuildPlanStruct,
            int fittedCount,
            boolean filled) {

        long chunkOriginX = (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        long chunkOriginZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;
        long relativeX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, anchorX, chunkOriginX);
        long relativeZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, anchorZ, chunkOriginZ);

        if (constructHandle.isClearTerrain())
            clearFootprint(chunkCoordinate, subChunks, constructHandle, relativeX, relativeZ, anchorY, quarterTurns);

        long laidParts = drawParts(constructHandle, worldHandle.getSeed(), anchorX, anchorZ);

        layBlocks(
                chunkCoordinate, subChunks, constructHandle, architectureHandle,
                relativeX, relativeZ, anchorY, quarterTurns, laidParts, constructBuildPlanStruct, fittedCount);

        if (constructDamageStruct != null)
            weather(
                    subChunks, constructHandle, architectureHandle, relativeX, relativeZ, anchorY, quarterTurns,
                    constructDamageStruct);

        long placementSeed = resolvePlacementSeed(worldHandle, constructHandle, anchorX, anchorZ);

        furnish(
                subChunks, constructHandle, architectureHandle,
                relativeX, relativeZ, anchorY, quarterTurns, laidParts, placementSeed, constructBuildPlanStruct,
                fittedCount, filled);

        if (constructBuildPlanStruct != null) {
            layPegs(chunkCoordinate, subChunks, constructHandle, relativeX, relativeZ, quarterTurns);
            return;
        }

        populate(
                subChunks, constructHandle, architectureHandle,
                relativeX, relativeZ, anchorX, anchorZ, anchorY, quarterTurns, laidParts, placementSeed);
        house(
                subChunks, constructHandle, architectureHandle,
                relativeX, relativeZ, anchorX, anchorZ, anchorY, quarterTurns);
    }

    long resolvePlacementSeed(WorldHandle worldHandle, ConstructHandle constructHandle, long anchorX, long anchorZ) {
        return BiomeFieldUtility.hashCell(
                worldHandle.getSeed() ^ WorldSetting.CONSTRUCT_FURNISHING_SALT
                        ^ (constructHandle.getNameSeed() * WorldSetting.CONSTRUCT_NAME_SEED_MULTIPLIER),
                (int) anchorX, (int) anchorZ);
    }

    // Parts \\

    private long drawParts(ConstructHandle constructHandle, long seed, long anchorX, long anchorZ) {

        ConstructPartStruct[] parts = constructHandle.getParts();
        long laidParts = 0L;

        for (int part = 0; part < parts.length; part++)
            if (ConstructPlacementUtility.isPartLaid(constructHandle, part, seed, anchorX, anchorZ))
                laidParts |= 1L << part;

        return laidParts;
    }

    private boolean isLaid(long laidParts, int part) {
        return (laidParts >>> part & 1L) != 0L;
    }

    // Terrain \\

    private void clearFootprint(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            long relativeX,
            long relativeZ,
            int anchorY,
            int quarterTurns) {

        boolean[] footprint = constructHandle.getFootprint();
        boolean[] footprintGrounded = constructHandle.getFootprintGrounded();
        int minOffsetX = constructHandle.getMinOffsetX();
        int minOffsetZ = constructHandle.getMinOffsetZ();
        int width = constructHandle.getMaxOffsetX() - minOffsetX + 1;
        int floorY = anchorY + constructHandle.getMinOffsetY();
        int groundY = anchorY - 1 - constructHandle.getYOffsetBlocks();
        boolean underground = isUnderground(constructHandle);

        for (int column = 0; column < footprint.length; column++) {

            if (!footprint[column])
                continue;

            int offsetX = minOffsetX + column % width;
            int offsetZ = minOffsetZ + column / width;
            long localX = relativeX + ConstructPlacementUtility.rotateX(offsetX, offsetZ, quarterTurns);
            long localZ = relativeZ + ConstructPlacementUtility.rotateZ(offsetX, offsetZ, quarterTurns);

            if (localX < 0 || localX >= chunkSize || localZ < 0 || localZ >= chunkSize)
                continue;

            int bottomY = underground || footprintGrounded[column] ? floorY : Math.max(floorY, groundY + 1);
            int topY = underground
                    ? anchorY + constructHandle.getMaxOffsetY()
                    : Math.max(groundY, worldGenerationManager.getColumnSurfaceTopY(
                            chunkCoordinate, (int) localX, (int) localZ));

            ChunkWriteUtility.clearColumn(subChunks, (int) localX, bottomY, topY, (int) localZ);
        }
    }

    // Blocks \\

    private void layBlocks(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long relativeX,
            long relativeZ,
            int anchorY,
            int quarterTurns,
            long laidParts,
            ConstructBuildPlanStruct constructBuildPlanStruct,
            int fittedCount) {

        ConstructStampAsyncContainer scratch = stampContainer.getInstance();
        ConstructPartStruct[] parts = constructHandle.getParts();

        if (constructHandle.hasFoundation())
            Arrays.fill(scratch.columnFloorY, Integer.MAX_VALUE);

        layBlockRun(
                scratch, chunkCoordinate, subChunks, constructHandle, architectureHandle, relativeX, relativeZ,
                anchorY, quarterTurns, 0, constructHandle.getCertainBlockCount(), constructBuildPlanStruct,
                fittedCount);

        for (int part = 0; part < parts.length; part++)
            if (isLaid(laidParts, part))
                layBlockRun(
                        scratch, chunkCoordinate, subChunks, constructHandle, architectureHandle, relativeX,
                        relativeZ, anchorY, quarterTurns, parts[part].getFirstBlock(), parts[part].getEndBlock(),
                        constructBuildPlanStruct, fittedCount);

        if (constructHandle.hasFoundation())
            layFoundation(
                    scratch, chunkCoordinate, subChunks,
                    ConstructPlacementUtility.resolveBlockID(
                            architectureHandle, constructHandle.getFoundationSlotID(),
                            constructHandle.getFoundationBlockID()),
                    isUnderground(constructHandle));
    }

    private void layBlockRun(
            ConstructStampAsyncContainer scratch,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long relativeX,
            long relativeZ,
            int anchorY,
            int quarterTurns,
            int firstBlock,
            int endBlock,
            ConstructBuildPlanStruct constructBuildPlanStruct,
            int fittedCount) {

        int[] offsetX = constructHandle.getBlockOffsetX();
        int[] offsetY = constructHandle.getBlockOffsetY();
        int[] offsetZ = constructHandle.getBlockOffsetZ();
        short[] blockIDs = constructHandle.getBlockIDs();
        short[] blockOrientations = constructHandle.getBlockOrientations();
        byte[] blockMasks = constructHandle.getBlockMasks();
        short[] blockCoverages = constructHandle.getBlockCoverages();
        short[] blockContents = constructHandle.getBlockContents();
        DynamicGeometryType[] blockGeometry = constructHandle.getBlockGeometry();
        short[] blockSlotIDs = constructHandle.getBlockSlotIDs();

        boolean foundation = constructHandle.hasFoundation();

        for (int i = firstBlock; i < endBlock; i++) {

            if (constructBuildPlanStruct != null && constructBuildPlanStruct.getBlockCourse(i) >= fittedCount)
                continue;

            long localX = relativeX + ConstructPlacementUtility.rotateX(offsetX[i], offsetZ[i], quarterTurns);
            long localZ = relativeZ + ConstructPlacementUtility.rotateZ(offsetX[i], offsetZ[i], quarterTurns);

            if (localX < 0 || localX >= chunkSize || localZ < 0 || localZ >= chunkSize)
                continue;

            int worldY = anchorY + offsetY[i];
            DynamicGeometryType geometry = blockGeometry[i];

            ChunkWriteUtility.writeBlock(
                    subChunks, (int) localX, worldY, (int) localZ,
                    ConstructPlacementUtility.resolveBlockID(architectureHandle, blockSlotIDs[i], blockIDs[i]),
                    ConstructPlacementUtility.rotateOrientation(blockOrientations[i], quarterTurns),
                    ConstructPlacementUtility.rotateMask(blockMasks[i] & GeometrySetting.SUB_BLOCK_MASK_FULL,
                            quarterTurns),
                    geometry == DynamicGeometryType.LIQUID);
            ChunkWriteUtility.writeCoverage(subChunks, (int) localX, worldY, (int) localZ, blockCoverages[i]);
            ChunkWriteUtility.writeContent(subChunks, (int) localX, worldY, (int) localZ, blockContents[i]);

            if (foundation && offsetY[i] <= 0 && geometry != DynamicGeometryType.NONE
                    && geometry != DynamicGeometryType.LIQUID) {

                int columnIndex = (int) localZ * chunkSize + (int) localX;

                scratch.columnFloorY[columnIndex] = Math.min(scratch.columnFloorY[columnIndex], worldY);
            }
        }
    }

    private void layFoundation(
            ConstructStampAsyncContainer scratch,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            short foundationBlockID,
            boolean underground) {
        for (int localZ = 0; localZ < chunkSize; localZ++) {
            for (int localX = 0; localX < chunkSize; localX++) {

                int floorY = scratch.columnFloorY[localZ * chunkSize + localX];

                if (floorY == Integer.MAX_VALUE)
                    continue;

                int bottomY = underground
                        ? findSolidBelow(subChunks, localX, floorY, localZ)
                        : worldGenerationManager.getColumnGroundHeight(chunkCoordinate, localX, localZ);

                for (int worldY = floorY - 1; worldY > bottomY; worldY--)
                    ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ, foundationBlockID);
            }
        }
    }

    private int findSolidBelow(SubChunkInstance[] subChunks, int localX, int fromY, int localZ) {

        int lowestY = Math.max(fromY - WorldSetting.CONSTRUCT_CAVE_FOUNDATION_MAX_BLOCKS, 0);

        for (int worldY = fromY - 1; worldY > lowestY; worldY--) {

            SubChunkInstance subChunkInstance = subChunks[worldY / chunkSize];
            int packedXYZ = Coordinate3Int.pack(localX, worldY % chunkSize, localZ);

            if (blockManager.getGeometryFromBlockID(subChunkInstance.getBlock(packedXYZ)) == DynamicGeometryType.FULL
                    && subChunkInstance.getSubBlockMask(packedXYZ) == GeometrySetting.SUB_BLOCK_MASK_FULL)
                return worldY;
        }

        return lowestY;
    }

    private boolean isUnderground(ConstructHandle constructHandle) {
        return constructHandle.getRules().getSurfaceType() == ConstructSurfaceType.CAVE;
    }

    // Weather \\

    private void weather(
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long relativeX,
            long relativeZ,
            int anchorY,
            int quarterTurns,
            ConstructDamageStruct constructDamageStruct) {

        double today = clockManager.getCalendarDay();

        for (int entry = 0; entry < constructDamageStruct.getCount(); entry++) {

            if (!constructDamageStruct.isDown(entry, today))
                continue;

            int block = constructDamageStruct.getBlock(entry);
            int offsetX = constructHandle.getBlockOffsetX()[block];
            int offsetZ = constructHandle.getBlockOffsetZ()[block];
            long localX = relativeX + ConstructPlacementUtility.rotateX(offsetX, offsetZ, quarterTurns);
            long localZ = relativeZ + ConstructPlacementUtility.rotateZ(offsetX, offsetZ, quarterTurns);
            int worldY = anchorY + constructHandle.getBlockOffsetY()[block];

            if (localX < 0 || localX >= chunkSize || localZ < 0 || localZ >= chunkSize
                    || worldY < 1 || worldY + 1 >= EngineSetting.WORLD_HEIGHT_BLOCKS)
                continue;

            short blockID = ConstructPlacementUtility.resolveBlockID(
                    architectureHandle, constructHandle.getBlockSlotIDs()[block],
                    constructHandle.getBlockIDs()[block]);

            if (readBlock(subChunks, (int) localX, worldY, (int) localZ) != blockID
                    || ChunkWriteUtility.isFilled(subChunks, (int) localX, worldY + 1, (int) localZ))
                continue;

            ChunkWriteUtility.clearBlock(subChunks, (int) localX, worldY, (int) localZ);

            if (constructDamageStruct.isLittered(entry, today))
                layRubble(subChunks, blockID, (int) localX, worldY, (int) localZ);
        }
    }

    private void layRubble(SubChunkInstance[] subChunks, short blockID, int localX, int worldY, int localZ) {

        if (!blockManager.getBlockHandleFromBlockID(blockID).hasPiece())
            return;

        int restY = worldY;

        while (restY > 1 && !ChunkWriteUtility.isFilled(subChunks, localX, restY - 1, localZ))
            restY--;

        subChunks[restY / chunkSize].getWorldItemPaletteHandle().addItem(new WorldItemStruct(
                Coordinate4Long.pack(
                        localX * subVoxelResolution, restY * subVoxelResolution, localZ * subVoxelResolution,
                        WorldSetting.DEFAULT_BLOCK_ORIENTATION),
                itemDefinitionManager.getBlockPieceHandle(blockID).getItemID(),
                LootSetting.LOOT_TABLE_NONE,
                null));
    }

    private short readBlock(SubChunkInstance[] subChunks, int localX, int worldY, int localZ) {
        return subChunks[worldY / chunkSize].getBlock(localX, worldY % chunkSize, localZ);
    }

    // Pegs \\

    private void layPegs(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            long relativeX,
            long relativeZ,
            int quarterTurns) {
        for (int corner = 0; corner < WorldSetting.FOOTPRINT_CORNERS; corner++) {

            long localX = relativeX + ((corner & 1) == 0
                    ? ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns) - 1
                    : ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1);
            long localZ = relativeZ + (corner >> 1 == 0
                    ? ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns) - 1
                    : ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1);

            if (localX < 0 || localX >= chunkSize || localZ < 0 || localZ >= chunkSize)
                continue;

            int worldY = worldGenerationManager.getColumnSurfaceTopY(chunkCoordinate, (int) localX, (int) localZ) + 1;

            if (subChunks[worldY / chunkSize].isAir(
                    Coordinate3Int.pack((int) localX, worldY % chunkSize, (int) localZ)))
                ChunkWriteUtility.writeBlock(subChunks, (int) localX, worldY, (int) localZ, pegBlockID,
                        WorldSetting.DEFAULT_BLOCK_ORIENTATION, pegMask, false);
        }
    }

    // Furnishing \\

    private void furnish(
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long relativeX,
            long relativeZ,
            int anchorY,
            int quarterTurns,
            long laidParts,
            long placementSeed,
            ConstructBuildPlanStruct constructBuildPlanStruct,
            int fittedCount,
            boolean filled) {

        ConstructPartStruct[] parts = constructHandle.getParts();
        int certainEnd = parts.length > 0 ? parts[0].getFirstFurnishing() : constructHandle.getFurnishings().size();

        furnishRun(
                subChunks, constructHandle, architectureHandle, relativeX, relativeZ, anchorY, quarterTurns,
                placementSeed, 0, certainEnd, constructBuildPlanStruct, fittedCount, filled);

        for (int part = 0; part < parts.length; part++)
            if (isLaid(laidParts, part))
                furnishRun(
                        subChunks, constructHandle, architectureHandle, relativeX, relativeZ, anchorY, quarterTurns,
                        placementSeed, parts[part].getFirstFurnishing(), parts[part].getEndFurnishing(),
                        constructBuildPlanStruct, fittedCount, filled);
    }

    private void furnishRun(
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long relativeX,
            long relativeZ,
            int anchorY,
            int quarterTurns,
            long placementSeed,
            int firstSlot,
            int endSlot,
            ConstructBuildPlanStruct constructBuildPlanStruct,
            int fittedCount,
            boolean filled) {

        ObjectArrayList<FurnishingSlotStruct> slots = constructHandle.getFurnishings();
        int reach = (Math.max(itemDefinitionManager.getMaxReachBefore(), itemDefinitionManager.getMaxReachAfter()) + 1)
                * subVoxelResolution;

        for (int i = firstSlot; i < endSlot; i++) {

            FurnishingSlotStruct furnishingSlotStruct = slots.get(i);

            if (isKept(constructHandle, furnishingSlotStruct)
                    || constructBuildPlanStruct != null
                    && constructBuildPlanStruct.getFurnishingCourse(i) >= fittedCount)
                continue;

            long subX = relativeX * subVoxelResolution
                    + ConstructPlacementUtility.rotateX(furnishingSlotStruct.getCornerX(),
                    furnishingSlotStruct.getCornerZ(), quarterTurns);
            long subZ = relativeZ * subVoxelResolution
                    + ConstructPlacementUtility.rotateZ(furnishingSlotStruct.getCornerX(),
                    furnishingSlotStruct.getCornerZ(), quarterTurns);
            int subY = anchorY * subVoxelResolution + furnishingSlotStruct.getCornerY();

            boolean marked = filled && furnishingSlotStruct.getFillingID() != FurnishingSetting.FILLING_NONE;

            if (!isInChunk(subX, subY, subZ, marked ? reach : 0))
                continue;

            long slotSeed = resolveSlotSeed(placementSeed, i, furnishingSlotStruct);

            if (BiomeFieldUtility.hash01(slotSeed) >= furnishingSlotStruct.getChance())
                continue;

            ItemDefinitionHandle itemDefinitionHandle = furnishingManager.drawItem(
                    architectureHandle, furnishingSlotStruct.getFurnishingID(), resolveItemRoll(slotSeed));
            int orientation = itemRotationBufferSystem.turnOrientation(furnishingSlotStruct.getOrientation(),
                    quarterTurns);

            if (isInChunk(subX, subY, subZ, 0))
                addItem(subChunks, subY, new WorldItemStruct(
                        Coordinate4Long.pack((int) subX, subY, (int) subZ, orientation),
                        itemDefinitionHandle.getItemID(),
                        furnishingSlotStruct.getLootTableID(),
                        null));

            if (marked)
                fill(
                        subChunks, architectureHandle, itemDefinitionHandle, furnishingSlotStruct.getFillingID(),
                        (int) subX, subY, (int) subZ, orientation, slotSeed);
        }
    }

    boolean isKept(ConstructHandle constructHandle, FurnishingSlotStruct furnishingSlotStruct) {

        for (ConstructDwellingStruct constructDwellingStruct : constructHandle.getDwellings())
            if (constructDwellingStruct.isHome() && constructDwellingStruct.holds(furnishingSlotStruct))
                return possessionManager.isKept(
                        npcManager.getNpcHandleFromNpcID(constructDwellingStruct.getNpcID()).getPossessionIDs(),
                        furnishingSlotStruct.getFurnishingID());

        return false;
    }

    private boolean isInChunk(long subX, int subY, long subZ, int reach) {
        return subX >= -reach && subX < chunkSubVoxels + reach && subZ >= -reach && subZ < chunkSubVoxels + reach
                && subY >= 0 && subY < worldHeightSubVoxels;
    }

    private void addItem(SubChunkInstance[] subChunks, int subY, WorldItemStruct worldItemStruct) {
        subChunks[subY / subVoxelResolution / chunkSize].getWorldItemPaletteHandle().addItem(worldItemStruct);
    }

    // Filling \\

    private void fill(
            SubChunkInstance[] subChunks,
            ArchitectureHandle architectureHandle,
            ItemDefinitionHandle hostItemDefinitionHandle,
            short fillingID,
            int cornerX,
            int cornerY,
            int cornerZ,
            int orientation,
            long slotSeed) {

        ConstructStampAsyncContainer scratch = stampContainer.getInstance();
        FillingLayoutStruct fillingLayoutStruct = scratch.fillingLayoutStruct;

        fillingManager.layOut(
                fillingID, hostItemDefinitionHandle, architectureHandle, orientation, cornerX, cornerY, cornerZ,
                slotSeed, clockManager.getCalendarDay(), fillingLayoutStruct);

        for (int i = 0; i < fillingLayoutStruct.getCount(); i++) {

            int subX = fillingLayoutStruct.getCorner(i, EngineSetting.AXIS_X);
            int subY = fillingLayoutStruct.getCorner(i, EngineSetting.AXIS_Y);
            int subZ = fillingLayoutStruct.getCorner(i, EngineSetting.AXIS_Z);

            if (isInChunk(subX, subY, subZ, 0))
                addItem(subChunks, subY, new WorldItemStruct(
                        Coordinate4Long.pack(subX, subY, subZ, fillingLayoutStruct.getOrientation(i)),
                        fillingLayoutStruct.getItem(i).getItemID(),
                        fillingLayoutStruct.getRenewDay(i)));
        }
    }

    // Seeds \\

    long resolveSlotSeed(long placementSeed, int slot, FurnishingSlotStruct furnishingSlotStruct) {
        return BiomeFieldUtility.hashCell(placementSeed, slot, furnishingSlotStruct.getFurnishingID());
    }

    float resolveItemRoll(long slotSeed) {
        return BiomeFieldUtility.hash01(slotSeed ^ WorldSetting.CONSTRUCT_FURNISHING_ITEM_SALT);
    }

    // Residents \\

    private void populate(
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long relativeX,
            long relativeZ,
            long anchorX,
            long anchorZ,
            int anchorY,
            int quarterTurns,
            long laidParts,
            long placementSeed) {

        ConstructPartStruct[] parts = constructHandle.getParts();
        int certainEnd = parts.length > 0 ? parts[0].getFirstSpawn() : constructHandle.getSpawns().size();

        populateRun(
                subChunks, constructHandle, architectureHandle, relativeX, relativeZ, anchorX, anchorZ, anchorY,
                quarterTurns, placementSeed, 0, certainEnd);

        for (int part = 0; part < parts.length; part++)
            if (isLaid(laidParts, part))
                populateRun(
                        subChunks, constructHandle, architectureHandle, relativeX, relativeZ, anchorX, anchorZ,
                        anchorY, quarterTurns, placementSeed, parts[part].getFirstSpawn(),
                        parts[part].getEndSpawn());
    }

    private void populateRun(
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long relativeX,
            long relativeZ,
            long anchorX,
            long anchorZ,
            int anchorY,
            int quarterTurns,
            long placementSeed,
            int firstSpawn,
            int endSpawn) {

        ObjectArrayList<ConstructSpawnStruct> spawns = constructHandle.getSpawns();
        int worldHeightBlocks = EngineSetting.WORLD_HEIGHT * chunkSize;

        for (int i = firstSpawn; i < endSpawn; i++) {

            ConstructSpawnStruct constructSpawnStruct = spawns.get(i);

            long localX = relativeX
                    + ConstructPlacementUtility.rotateX(constructSpawnStruct.getOffsetX(),
                    constructSpawnStruct.getOffsetZ(), quarterTurns);
            long localZ = relativeZ
                    + ConstructPlacementUtility.rotateZ(constructSpawnStruct.getOffsetX(),
                    constructSpawnStruct.getOffsetZ(), quarterTurns);
            int worldY = anchorY + constructSpawnStruct.getOffsetY();

            if (localX < 0 || localX >= chunkSize || localZ < 0 || localZ >= chunkSize
                    || worldY < 0 || worldY >= worldHeightBlocks)
                continue;

            long spawnSeed = BiomeFieldUtility.hashCell(
                    placementSeed ^ WorldSetting.CONSTRUCT_SPAWN_SALT, i, constructSpawnStruct.getNameSeed());

            if (BiomeFieldUtility.hash01(spawnSeed) >= constructSpawnStruct.getChance())
                continue;

            subChunks[worldY / chunkSize].addWorldSpawn(new WorldSpawnStruct(
                    (int) localX,
                    worldY,
                    (int) localZ,
                    constructSpawnStruct.getNpcID(),
                    i,
                    constructHandle,
                    constructHandle.getMainDwelling(),
                    architectureHandle,
                    quarterTurns,
                    (int) relativeX,
                    (int) relativeZ,
                    anchorX,
                    anchorZ,
                    anchorY));
        }
    }

    private void house(
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long relativeX,
            long relativeZ,
            long anchorX,
            long anchorZ,
            int anchorY,
            int quarterTurns) {
        for (ConstructDwellingStruct constructDwellingStruct : constructHandle.getDwellings())
            if (constructDwellingStruct.isHome() || constructDwellingStruct.getStudents() > 0
                    || constructDwellingStruct.isMain()
                    && (constructHandle.getLodgingRooms() > 0 || constructHandle.isCommons()))
                houseDwelling(
                        subChunks, constructHandle, constructDwellingStruct, architectureHandle, relativeX, relativeZ,
                        anchorX, anchorZ, anchorY, quarterTurns);
    }

    private void houseDwelling(
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ConstructDwellingStruct constructDwellingStruct,
            ArchitectureHandle architectureHandle,
            long relativeX,
            long relativeZ,
            long anchorX,
            long anchorZ,
            int anchorY,
            int quarterTurns) {

        boolean floored = constructDwellingStruct.getFloorCellCount() > 0;
        int cell = constructDwellingStruct.getFirstFloorCell();
        int cellX = floored ? constructHandle.getFloorCellX(cell) : 0;
        int cellZ = floored ? constructHandle.getFloorCellZ(cell) : 0;
        long localX = relativeX + ConstructPlacementUtility.rotateX(cellX, cellZ, quarterTurns);
        long localZ = relativeZ + ConstructPlacementUtility.rotateZ(cellX, cellZ, quarterTurns);
        int worldY = anchorY + (floored ? constructHandle.getFloorCellY(cell) : 0);

        if (localX < 0 || localX >= chunkSize || localZ < 0 || localZ >= chunkSize
                || worldY < 0 || worldY >= EngineSetting.WORLD_HEIGHT * chunkSize)
            return;

        subChunks[worldY / chunkSize].addWorldSpawn(new WorldSpawnStruct(
                (int) localX,
                worldY,
                (int) localZ,
                constructDwellingStruct.getNpcID(),
                WorldSetting.WORLD_SPAWN_HOME,
                constructHandle,
                constructDwellingStruct,
                architectureHandle,
                quarterTurns,
                (int) relativeX,
                (int) relativeZ,
                anchorX,
                anchorZ,
                anchorY));
    }
}
