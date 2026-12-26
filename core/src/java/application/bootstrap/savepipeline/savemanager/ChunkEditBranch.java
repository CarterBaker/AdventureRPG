package application.bootstrap.savepipeline.savemanager;

import java.io.File;
import java.util.Arrays;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.itempipeline.tooltypemanager.ToolTypeManager;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.chunkedit.ChunkEditRegionStruct;
import application.bootstrap.savepipeline.chunkedit.ChunkEditStruct;
import application.bootstrap.savepipeline.util.ChunkEditCellUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgBufferStruct;
import engine.util.arpg.ArpgBufferType;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

class ChunkEditBranch extends BranchPackage {

    /*
     * The world's edits, for SaveManager: every cell changed after it was
     * generated, kept once per world and shared by every character in it. An edit
     * is recorded as the cell now stands, its block, shape, facing and covering,
     * in its chunk's canonical axes, so a globe's turned charts and a torus's
     * wrapped grid all find it again, and every chunk generated afterwards has its
     * edits laid back over what generation stood, through the same cell write a
     * live edit takes. What generation stood in each cell is kept as it is
     * overwritten, so a cell can be given back as it was built, and a cell brought
     * back to it is forgotten. Every edit keeps the day it was made, and a cell a
     * player broke in a settlement's building is mended by formula a drawn while
     * later as its chunk generates, or by its villagers as they work at it, either
     * way forgotten, its settlement's tally of the material it took raised in the
     * world's memory. Edits are grouped into square regions of chunks, one file to
     * each under the world's saves, read on the first chunk a region holds and
     * written back when the game saves, every block and covering kept by name.
     * Recording runs on the main thread and laying back on the streaming threads,
     * both under the chunk's own lock and then this branch's.
     */

    // Internal
    private SaveManager saveManager;
    private BlockManager blockManager;
    private CoveringManager coveringManager;
    private BlockPlacementSystem blockPlacementSystem;
    private ClockManager clockManager;
    private SettlementManager settlementManager;
    private ToolTypeManager toolTypeManager;

    // Regions
    private Reference2ObjectOpenHashMap<WorldHandle, Long2ObjectOpenHashMap<ChunkEditRegionStruct>> world2Regions;

    // Internal \\

    @Override
    protected void create() {
        this.world2Regions = new Reference2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.saveManager = get(SaveManager.class);
        this.blockManager = get(BlockManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.clockManager = get(ClockManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.toolTypeManager = get(ToolTypeManager.class);
    }

    // Record \\

    void recordCell(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            short priorBlockID,
            int priorMask,
            short priorOrientation,
            short priorCoverage) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        GlobeFrameStruct globeFrameStruct = chunkInstance.getFrame();
        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, globeFrameStruct.getCanonicalCoordinate());
        int turns = globeFrameStruct.getTurns();

        synchronized (world2Regions) {

            ChunkEditRegionStruct chunkEditRegionStruct = resolveRegion(worldHandle, chunkCoordinate);

            chunkEditRegionStruct.resolveEdits(chunkCoordinate).record(
                    toCanonicalCell(subChunkY, packedXYZ, turns),
                    priorBlockID,
                    ConstructPlacementUtility.rotateMask(priorMask, -turns),
                    ConstructPlacementUtility.rotateOrientation(priorOrientation, -turns),
                    priorCoverage,
                    subChunkInstance.getBlock(packedXYZ),
                    ConstructPlacementUtility.rotateMask(subChunkInstance.getSubBlockMask(packedXYZ), -turns),
                    ConstructPlacementUtility.rotateOrientation(
                            subChunkInstance.getBlockRotationPaletteHandle().getBlock(packedXYZ), -turns),
                    subChunkInstance.getCoverage(packedXYZ),
                    clockManager.getCalendarDay());
            chunkEditRegionStruct.markDirty();
        }
    }

    // Lay Back \\

    void applyEdits(WorldHandle worldHandle, GlobeFrameStruct globeFrameStruct, SubChunkInstance[] subChunks) {

        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, globeFrameStruct.getCanonicalCoordinate());
        int turns = globeFrameStruct.getTurns();
        double today = clockManager.getCalendarDay();

        synchronized (world2Regions) {

            ChunkEditRegionStruct chunkEditRegionStruct = resolveRegion(worldHandle, chunkCoordinate);
            ChunkEditStruct chunkEditStruct = chunkEditRegionStruct.getEdits(chunkCoordinate);

            if (chunkEditStruct == null)
                return;

            for (int i = chunkEditStruct.size() - 1; i >= 0; i--) {

                int cell = chunkEditStruct.getCell(i);
                SubChunkInstance subChunkInstance =
                        subChunks[ChunkEditCellUtility.getY(cell) / EngineSetting.CHUNK_SIZE];
                int packedXYZ = toLocalPacked(cell, turns);

                chunkEditStruct.setOriginal(
                        i,
                        subChunkInstance.getBlock(packedXYZ),
                        ConstructPlacementUtility.rotateMask(subChunkInstance.getSubBlockMask(packedXYZ), -turns),
                        ConstructPlacementUtility.rotateOrientation(
                                subChunkInstance.getBlockRotationPaletteHandle().getBlock(packedXYZ), -turns),
                        subChunkInstance.getCoverage(packedXYZ));

                if (chunkEditStruct.isOriginal(i) || settle(worldHandle, chunkCoordinate, chunkEditStruct, i, today)) {
                    chunkEditStruct.remove(i);
                    chunkEditRegionStruct.markDirty();
                    continue;
                }

                writeCell(subChunkInstance, packedXYZ, chunkEditStruct.getBlock(i), chunkEditStruct.getMask(i),
                        chunkEditStruct.getOrientation(i), chunkEditStruct.getCoverage(i), turns);
            }
        }
    }

    // Settle \\

    private boolean settle(
            WorldHandle worldHandle,
            long chunkCoordinate,
            ChunkEditStruct chunkEditStruct,
            int index,
            double today) {

        if (chunkEditStruct.getOriginalBlock(index) == EngineSetting.REGISTRY_RESERVED_ID)
            return false;

        int cell = chunkEditStruct.getCell(index);
        float roll = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                chunkCoordinate ^ WorldSetting.SETTLE_MEND_SALT, cell,
                (int) Math.floor(chunkEditStruct.getDay(index))));
        double mendDay = chunkEditStruct.getDay(index) + WorldSetting.SETTLE_MEND_MIN_DAYS
                + roll * (WorldSetting.SETTLE_MEND_MAX_DAYS - WorldSetting.SETTLE_MEND_MIN_DAYS);

        return today >= mendDay && tallyMend(worldHandle, chunkCoordinate, chunkEditStruct, index);
    }

    private boolean tallyMend(
            WorldHandle worldHandle,
            long chunkCoordinate,
            ChunkEditStruct chunkEditStruct,
            int index) {

        int cell = chunkEditStruct.getCell(index);
        long settlement = settlementManager.findMender(
                worldHandle,
                (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                        + ChunkEditCellUtility.getX(cell) + WorldSetting.BLOCK_CENTER_OFFSET,
                ChunkEditCellUtility.getY(cell) + WorldSetting.BLOCK_CENTER_OFFSET,
                (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                        + ChunkEditCellUtility.getZ(cell) + WorldSetting.BLOCK_CENTER_OFFSET);

        if (settlement == WorldSetting.SETTLEMENT_NONE)
            return false;

        saveManager.tallyMaterial(worldHandle, settlement, resolveSource(chunkEditStruct.getOriginalBlock(index)), 1);

        return true;
    }

    private MaterialSource resolveSource(short blockID) {

        short toolTypeID = blockManager.getBlockHandleFromBlockID(blockID).getRequiredToolTypeID();

        return toolTypeID == EngineSetting.REGISTRY_RESERVED_ID
                ? MaterialSource.BOUGHT
                : toolTypeManager.getToolTypeHandleFromToolTypeID(toolTypeID).getMaterialSource();
    }

    // Restore \\

    boolean restoreCell(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        GlobeFrameStruct globeFrameStruct = chunkInstance.getFrame();
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, globeFrameStruct.getCanonicalCoordinate());
        int turns = globeFrameStruct.getTurns();

        synchronized (world2Regions) {

            ChunkEditRegionStruct chunkEditRegionStruct = resolveRegion(worldHandle, chunkCoordinate);
            ChunkEditStruct chunkEditStruct = chunkEditRegionStruct.getEdits(chunkCoordinate);

            if (chunkEditStruct == null)
                return false;

            int index = chunkEditStruct.indexOf(toCanonicalCell(subChunkY, packedXYZ, turns));

            if (index == EngineSetting.INDEX_NOT_FOUND || !chunkEditStruct.isKnown(index))
                return false;

            writeCell(
                    chunkInstance.getSubChunk(subChunkY),
                    packedXYZ,
                    chunkEditStruct.getOriginalBlock(index),
                    chunkEditStruct.getOriginalMask(index),
                    chunkEditStruct.getOriginalOrientation(index),
                    chunkEditStruct.getOriginalCoverage(index),
                    turns);
            tallyMend(worldHandle, chunkCoordinate, chunkEditStruct, index);
            chunkEditStruct.remove(index);
            chunkEditRegionStruct.markDirty();
            return true;
        }
    }

    void collectRestorable(ChunkInstance chunkInstance, IntArrayList out) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        GlobeFrameStruct globeFrameStruct = chunkInstance.getFrame();
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, globeFrameStruct.getCanonicalCoordinate());
        int turns = globeFrameStruct.getTurns();

        out.clear();

        synchronized (world2Regions) {

            ChunkEditStruct chunkEditStruct = resolveRegion(worldHandle, chunkCoordinate).getEdits(chunkCoordinate);

            if (chunkEditStruct == null)
                return;

            for (int i = 0; i < chunkEditStruct.size(); i++) {

                if (!chunkEditStruct.isKnown(i))
                    continue;

                int cell = chunkEditStruct.getCell(i);
                int x = ChunkEditCellUtility.getX(cell);
                int z = ChunkEditCellUtility.getZ(cell);

                out.add(ChunkEditCellUtility.pack(
                        turnCell(x, z, -turns, true),
                        ChunkEditCellUtility.getY(cell),
                        turnCell(x, z, -turns, false)));
            }
        }
    }

    boolean isEdited(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        GlobeFrameStruct globeFrameStruct = chunkInstance.getFrame();
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, globeFrameStruct.getCanonicalCoordinate());

        synchronized (world2Regions) {

            ChunkEditStruct chunkEditStruct = resolveRegion(worldHandle, chunkCoordinate).getEdits(chunkCoordinate);

            return chunkEditStruct != null && chunkEditStruct.indexOf(toCanonicalCell(
                    subChunkY, packedXYZ, globeFrameStruct.getTurns())) != EngineSetting.INDEX_NOT_FOUND;
        }
    }

    double getEditDay(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        GlobeFrameStruct globeFrameStruct = chunkInstance.getFrame();
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, globeFrameStruct.getCanonicalCoordinate());

        synchronized (world2Regions) {

            ChunkEditStruct chunkEditStruct = resolveRegion(worldHandle, chunkCoordinate).getEdits(chunkCoordinate);

            if (chunkEditStruct == null)
                return clockManager.getCalendarDay();

            int index = chunkEditStruct.indexOf(toCanonicalCell(subChunkY, packedXYZ, globeFrameStruct.getTurns()));

            return index == EngineSetting.INDEX_NOT_FOUND
                    ? clockManager.getCalendarDay()
                    : chunkEditStruct.getDay(index);
        }
    }

    private void writeCell(
            SubChunkInstance subChunkInstance,
            int packedXYZ,
            short blockID,
            int mask,
            short orientation,
            short coverage,
            int turns) {

        blockPlacementSystem.writeCell(subChunkInstance, packedXYZ, blockID,
                ConstructPlacementUtility.rotateMask(mask, turns),
                ConstructPlacementUtility.rotateOrientation(orientation, turns));
        subChunkInstance.setCoverage(packedXYZ, coverage);
    }

    // Cells \\

    private static int turnCell(int x, int z, int turns, boolean across) {
        return across
                ? GlobeUtility.turnCellX(x, z, turns, EngineSetting.CHUNK_SIZE)
                : GlobeUtility.turnCellZ(x, z, turns, EngineSetting.CHUNK_SIZE);
    }

    private static int toCanonicalCell(int subChunkY, int packedXYZ, int turns) {

        int x = Coordinate3Int.unpackX(packedXYZ);
        int z = Coordinate3Int.unpackZ(packedXYZ);

        return ChunkEditCellUtility.pack(
                turnCell(x, z, turns, true),
                subChunkY * EngineSetting.CHUNK_SIZE + Coordinate3Int.unpackY(packedXYZ),
                turnCell(x, z, turns, false));
    }

    private static int toLocalPacked(int cell, int turns) {

        int x = ChunkEditCellUtility.getX(cell);
        int z = ChunkEditCellUtility.getZ(cell);

        return Coordinate3Int.pack(
                turnCell(x, z, -turns, true),
                ChunkEditCellUtility.getY(cell) % EngineSetting.CHUNK_SIZE,
                turnCell(x, z, -turns, false));
    }

    // Regions \\

    private ChunkEditRegionStruct resolveRegion(WorldHandle worldHandle, long chunkCoordinate) {

        Long2ObjectOpenHashMap<ChunkEditRegionStruct> regions = world2Regions.get(worldHandle);

        if (regions == null) {
            regions = new Long2ObjectOpenHashMap<>();
            world2Regions.put(worldHandle, regions);
        }

        long regionCoordinate = toRegion(chunkCoordinate);
        ChunkEditRegionStruct chunkEditRegionStruct = regions.get(regionCoordinate);

        if (chunkEditRegionStruct == null) {
            chunkEditRegionStruct = readRegion(worldHandle, regionCoordinate);
            regions.put(regionCoordinate, chunkEditRegionStruct);
        }

        return chunkEditRegionStruct;
    }

    private static long toRegion(long chunkCoordinate) {
        return Coordinate2Long.pack(
                Math.floorDiv(Coordinate2Long.unpackX(chunkCoordinate), SaveSetting.CHUNK_EDIT_REGION_CHUNKS),
                Math.floorDiv(Coordinate2Long.unpackY(chunkCoordinate), SaveSetting.CHUNK_EDIT_REGION_CHUNKS));
    }

    private File resolveRegionFile(WorldHandle worldHandle, long regionCoordinate) {
        return ArpgUtility.resolveFile(
                new File(saveManager.resolveWorldDirectory(worldHandle), EngineSetting.WORLD_SAVE_EDITS_DIRECTORY),
                Coordinate2Long.unpackX(regionCoordinate) + SaveSetting.CHUNK_EDIT_REGION_SEPARATOR
                        + Coordinate2Long.unpackY(regionCoordinate));
    }

    // Read \\

    private ChunkEditRegionStruct readRegion(WorldHandle worldHandle, long regionCoordinate) {

        ChunkEditRegionStruct chunkEditRegionStruct = new ChunkEditRegionStruct();
        File file = resolveRegionFile(worldHandle, regionCoordinate);

        if (!file.isFile())
            return chunkEditRegionStruct;

        ArpgObjectStruct regionArpg = ArpgUtility.tryLoadObject(file);

        if (regionArpg == null)
            return chunkEditRegionStruct;

        short[] blockIDs = readBlockIDs(ArpgUtility.validateArray(regionArpg, SaveSetting.CHUNK_EDIT_KEY_BLOCKS));
        int[] coveringIDs = readCoveringIDs(
                ArpgUtility.validateArray(regionArpg, SaveSetting.CHUNK_EDIT_KEY_COVERINGS));

        ArpgArrayStruct chunksArpg = ArpgUtility.validateArray(regionArpg, SaveSetting.CHUNK_EDIT_KEY_CHUNKS);

        for (ArpgElementStruct chunkElement : chunksArpg)
            readChunk(chunkElement.getAsObject(), blockIDs, coveringIDs, chunkEditRegionStruct);

        return chunkEditRegionStruct;
    }

    private short[] readBlockIDs(ArpgArrayStruct namesArpg) {

        short[] blockIDs = new short[namesArpg.size()];

        for (int i = 0; i < blockIDs.length; i++)
            blockIDs[i] = (short) blockManager.getBlockIDFromBlockName(namesArpg.get(i).getAsString());

        return blockIDs;
    }

    private int[] readCoveringIDs(ArpgArrayStruct namesArpg) {

        int[] coveringIDs = new int[namesArpg.size()];

        for (int i = 0; i < coveringIDs.length; i++)
            coveringIDs[i] = coveringManager.getCoveringHandleFromCoveringName(
                    namesArpg.get(i).getAsString()).getCoveringID();

        return coveringIDs;
    }

    private void readChunk(
            ArpgObjectStruct chunkArpg,
            short[] blockIDs,
            int[] coveringIDs,
            ChunkEditRegionStruct chunkEditRegionStruct) {

        long chunkCoordinate = Coordinate2Long.pack(
                ArpgUtility.validateInt(chunkArpg, SaveSetting.CHUNK_EDIT_KEY_X),
                ArpgUtility.validateInt(chunkArpg, SaveSetting.CHUNK_EDIT_KEY_Z));
        ArpgBufferStruct cells = ArpgUtility.validateBuffer(
                chunkArpg, SaveSetting.CHUNK_EDIT_KEY_CELLS, ArpgBufferType.INT32);
        ArpgBufferStruct blocks = ArpgUtility.validateBuffer(
                chunkArpg, SaveSetting.CHUNK_EDIT_KEY_BLOCKS, ArpgBufferType.UINT16);
        ArpgBufferStruct masks = ArpgUtility.validateBuffer(
                chunkArpg, SaveSetting.CHUNK_EDIT_KEY_MASKS, ArpgBufferType.UINT8);
        ArpgBufferStruct orientations = ArpgUtility.validateBuffer(
                chunkArpg, SaveSetting.CHUNK_EDIT_KEY_ORIENTATIONS, ArpgBufferType.UINT8);
        ArpgBufferStruct coverings = ArpgUtility.validateBuffer(
                chunkArpg, SaveSetting.CHUNK_EDIT_KEY_COVERINGS, ArpgBufferType.UINT16);
        ArpgBufferStruct levels = ArpgUtility.validateBuffer(
                chunkArpg, SaveSetting.CHUNK_EDIT_KEY_LEVELS, ArpgBufferType.UINT8);
        ArpgBufferStruct hours = ArpgUtility.getBuffer(chunkArpg, SaveSetting.CHUNK_EDIT_KEY_HOURS);
        ChunkEditStruct chunkEditStruct = chunkEditRegionStruct.resolveEdits(chunkCoordinate);
        double readDay = clockManager.getCalendarDay();

        for (int i = 0; i < cells.size(); i++) {

            int covering = coverings.getInt(i);

            chunkEditStruct.add(
                    cells.getInt(i),
                    blockIDs[blocks.getInt(i)],
                    masks.getInt(i),
                    (short) orientations.getInt(i),
                    covering == 0
                            ? WorldSetting.COVERAGE_NONE
                            : CoverageUtility.pack(coveringIDs[covering - 1], levels.getInt(i)),
                    hours != null ? (double) hours.getInt(i) / SaveSetting.CHUNK_EDIT_HOURS_PER_DAY : readDay);
        }
    }

    // Write \\

    boolean flush() {

        boolean written = true;

        synchronized (world2Regions) {

            for (Reference2ObjectOpenHashMap.Entry<WorldHandle, Long2ObjectOpenHashMap<ChunkEditRegionStruct>> world
                    : world2Regions.reference2ObjectEntrySet()) {

                for (Long2ObjectOpenHashMap.Entry<ChunkEditRegionStruct> entry
                        : world.getValue().long2ObjectEntrySet()) {

                    ChunkEditRegionStruct chunkEditRegionStruct = entry.getValue();

                    if (!chunkEditRegionStruct.isDirty())
                        continue;

                    if (writeRegion(world.getKey(), entry.getLongKey(), chunkEditRegionStruct))
                        chunkEditRegionStruct.clearDirty();
                    else
                        written = false;
                }
            }
        }

        return written;
    }

    private boolean writeRegion(
            WorldHandle worldHandle,
            long regionCoordinate,
            ChunkEditRegionStruct chunkEditRegionStruct) {

        Object2IntOpenHashMap<String> blockName2Index = new Object2IntOpenHashMap<>();
        Object2IntOpenHashMap<String> coveringName2Index = new Object2IntOpenHashMap<>();
        ObjectArrayList<String> blockNames = new ObjectArrayList<>();
        ObjectArrayList<String> coveringNames = new ObjectArrayList<>();
        ArpgArrayStruct chunksArpg = new ArpgArrayStruct();
        long[] chunkCoordinates = chunkEditRegionStruct.getChunk2Edits().keySet().toLongArray();

        Arrays.sort(chunkCoordinates);

        for (int i = 0; i < chunkCoordinates.length; i++)
            if (chunkEditRegionStruct.getEdits(chunkCoordinates[i]).size() > 0)
                chunksArpg.add(writeChunk(
                        chunkCoordinates[i],
                        chunkEditRegionStruct.getEdits(chunkCoordinates[i]),
                        blockName2Index, blockNames,
                        coveringName2Index, coveringNames));

        ArpgObjectStruct regionArpg = new ArpgObjectStruct();

        regionArpg.add(SaveSetting.CHUNK_EDIT_KEY_BLOCKS, toNameArray(blockNames));
        regionArpg.add(SaveSetting.CHUNK_EDIT_KEY_COVERINGS, toNameArray(coveringNames));
        regionArpg.add(SaveSetting.CHUNK_EDIT_KEY_CHUNKS, chunksArpg);

        File file = resolveRegionFile(worldHandle, regionCoordinate);

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, regionArpg);
    }

    private ArpgObjectStruct writeChunk(
            long chunkCoordinate,
            ChunkEditStruct chunkEditStruct,
            Object2IntOpenHashMap<String> blockName2Index,
            ObjectArrayList<String> blockNames,
            Object2IntOpenHashMap<String> coveringName2Index,
            ObjectArrayList<String> coveringNames) {

        int count = chunkEditStruct.size();
        int[] cells = new int[count];
        int[] blocks = new int[count];
        int[] masks = new int[count];
        int[] orientations = new int[count];
        int[] coverings = new int[count];
        int[] levels = new int[count];
        int[] hours = new int[count];

        for (int i = 0; i < count; i++) {

            short coverage = chunkEditStruct.getCoverage(i);

            cells[i] = chunkEditStruct.getCell(i);
            blocks[i] = indexName(
                    blockManager.getBlockHandleFromBlockID(chunkEditStruct.getBlock(i)).getBlockName(),
                    blockName2Index, blockNames);
            masks[i] = chunkEditStruct.getMask(i);
            orientations[i] = chunkEditStruct.getOrientation(i);
            hours[i] = (int) Math.floor(chunkEditStruct.getDay(i) * SaveSetting.CHUNK_EDIT_HOURS_PER_DAY);

            if (coverage == WorldSetting.COVERAGE_NONE)
                continue;

            coverings[i] = 1 + indexName(
                    coveringManager.getCoveringHandleFromCoveringID(
                            CoverageUtility.getCoveringID(coverage)).getCoveringName(),
                    coveringName2Index, coveringNames);
            levels[i] = CoverageUtility.getLevel(coverage);
        }

        ArpgObjectStruct chunkArpg = new ArpgObjectStruct();

        chunkArpg.addProperty(SaveSetting.CHUNK_EDIT_KEY_X, Coordinate2Long.unpackX(chunkCoordinate));
        chunkArpg.addProperty(SaveSetting.CHUNK_EDIT_KEY_Z, Coordinate2Long.unpackY(chunkCoordinate));
        chunkArpg.add(SaveSetting.CHUNK_EDIT_KEY_CELLS, ArpgUtility.toBuffer(ArpgBufferType.INT32, cells, count));
        chunkArpg.add(SaveSetting.CHUNK_EDIT_KEY_BLOCKS, ArpgUtility.toBuffer(ArpgBufferType.UINT16, blocks, count));
        chunkArpg.add(SaveSetting.CHUNK_EDIT_KEY_MASKS, ArpgUtility.toBuffer(ArpgBufferType.UINT8, masks, count));
        chunkArpg.add(SaveSetting.CHUNK_EDIT_KEY_ORIENTATIONS,
                ArpgUtility.toBuffer(ArpgBufferType.UINT8, orientations, count));
        chunkArpg.add(
                SaveSetting.CHUNK_EDIT_KEY_COVERINGS, ArpgUtility.toBuffer(ArpgBufferType.UINT16, coverings, count));
        chunkArpg.add(SaveSetting.CHUNK_EDIT_KEY_LEVELS, ArpgUtility.toBuffer(ArpgBufferType.UINT8, levels, count));
        chunkArpg.add(SaveSetting.CHUNK_EDIT_KEY_HOURS, ArpgUtility.toBuffer(ArpgBufferType.INT32, hours, count));

        return chunkArpg;
    }

    private static int indexName(String name, Object2IntOpenHashMap<String> name2Index, ObjectArrayList<String> names) {

        if (!name2Index.containsKey(name)) {
            name2Index.put(name, names.size());
            names.add(name);
        }

        return name2Index.getInt(name);
    }

    private static ArpgArrayStruct toNameArray(ObjectArrayList<String> names) {

        ArpgArrayStruct namesArpg = new ArpgArrayStruct();

        for (int i = 0; i < names.size(); i++)
            namesArpg.add(names.get(i));

        return namesArpg;
    }
}
