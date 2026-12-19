package application.bootstrap.savepipeline.savemanager;

import java.io.File;
import java.util.Arrays;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.itempipeline.tooltypemanager.ToolTypeManager;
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
     * generated, kept once per world and shared by every character in it. An
     * edit is recorded as the cell now stands, in its chunk's canonical axes,
     * so a globe's turned charts and a torus's wrapped grid all find it again,
     * and every chunk generated afterwards has its edits laid back over what
     * generation stood, through the same cell write a live edit takes. What
     * generation stood in each cell is kept as it is overwritten, so a cell
     * can be given back as it was built, and a cell brought back to it is
     * forgotten. Every edit keeps the day it was made, and a cell a player
     * broke in a settlement's building is mended by formula a drawn while
     * later as its chunk generates, or by its villagers as they work at it,
     * either way forgotten, its settlement's tally of the material it took
     * raised in the world's memory. Edits
     * are grouped into square regions of chunks, one file to each under the
     * world's saves, read on the first chunk a region holds and written back
     * when the game saves, every block and covering kept by name. Recording
     * runs on the main thread and laying back on the streaming threads, both
     * under the chunk's own lock and then this branch's.
     */

    // Internal
    private SaveManager saveManager;
    private BlockManager blockManager;
    private CoveringManager coveringManager;
    private BlockPlacementSystem blockPlacementSystem;
    private ClockManager clockManager;
    private SettlementManager settlementManager;
    private ToolTypeManager toolTypeManager;

    // Regions — every world's regions read or edited so far, guarded by world2Regions
    private Reference2ObjectOpenHashMap<WorldHandle, Long2ObjectOpenHashMap<ChunkEditRegionStruct>> world2Regions;

    // Base \\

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

    // A cell of a loaded chunk kept as it now stands, its block, sub-block mask and coverage, what stood there before
    // it first changed kept as what generation stood
    void recordCell(
            ChunkInstance chunk,
            int subChunkY,
            int packedXYZ,
            short priorBlockID,
            int priorMask,
            short priorCoverage) {

        WorldHandle worldHandle = chunk.getWorldHandle();
        GlobeFrameStruct frame = chunk.getFrame();
        SubChunkInstance subChunk = chunk.getSubChunk(subChunkY);
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, frame.getCanonicalCoordinate());
        int turns = frame.getTurns();

        synchronized (world2Regions) {

            ChunkEditRegionStruct region = resolveRegion(worldHandle, chunkCoordinate);

            region.resolveEdits(chunkCoordinate).record(
                    toCanonicalCell(subChunkY, packedXYZ, turns),
                    priorBlockID,
                    ConstructPlacementUtility.rotateMask(priorMask, -turns),
                    priorCoverage,
                    subChunk.getBlock(packedXYZ),
                    ConstructPlacementUtility.rotateMask(subChunk.getSubBlockMask(packedXYZ), -turns),
                    subChunk.getCoverage(packedXYZ),
                    clockManager.getCalendarDay());
            region.markDirty();
        }
    }

    // Lay Back \\

    // Any thread, under the chunk's lock — every edit of a chunk just generated laid back over it, what generation
    // stood in each cell kept as its original, and a cell generation now stands as kept forgotten
    void applyEdits(WorldHandle worldHandle, GlobeFrameStruct frame, SubChunkInstance[] subChunks) {

        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, frame.getCanonicalCoordinate());
        int turns = frame.getTurns();
        double today = clockManager.getCalendarDay();

        synchronized (world2Regions) {

            ChunkEditRegionStruct region = resolveRegion(worldHandle, chunkCoordinate);
            ChunkEditStruct edits = region.getEdits(chunkCoordinate);

            if (edits == null)
                return;

            for (int i = edits.size() - 1; i >= 0; i--) {

                int cell = edits.getCell(i);
                SubChunkInstance subChunk = subChunks[ChunkEditCellUtility.getY(cell) / EngineSetting.CHUNK_SIZE];
                int packedXYZ = toLocalPacked(cell, turns);

                edits.setOriginal(
                        i,
                        subChunk.getBlock(packedXYZ),
                        ConstructPlacementUtility.rotateMask(subChunk.getSubBlockMask(packedXYZ), -turns),
                        subChunk.getCoverage(packedXYZ));

                if (edits.isOriginal(i) || settle(worldHandle, chunkCoordinate, edits, i, today)) {
                    edits.remove(i);
                    region.markDirty();
                    continue;
                }

                writeCell(subChunk, packedXYZ, edits.getBlock(i), edits.getMask(i), edits.getCoverage(i), turns);
            }
        }
    }

    // Settle \\

    // True when a cell a player broke in a settlement's building has been mended by now, as the formulas say: a drawn
    // while after it was broken, its settlement mending it with material from wherever that block's comes from
    private boolean settle(
            WorldHandle worldHandle,
            long chunkCoordinate,
            ChunkEditStruct edits,
            int index,
            double today) {

        if (edits.getOriginalBlock(index) == EngineSetting.REGISTRY_RESERVED_ID)
            return false;

        int cell = edits.getCell(index);
        float roll = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                chunkCoordinate ^ WorldSetting.SETTLE_MEND_SALT, cell, (int) Math.floor(edits.getDay(index))));
        double mendDay = edits.getDay(index) + WorldSetting.SETTLE_MEND_MIN_DAYS
                + roll * (WorldSetting.SETTLE_MEND_MAX_DAYS - WorldSetting.SETTLE_MEND_MIN_DAYS);

        return today >= mendDay && tallyMend(worldHandle, chunkCoordinate, edits, index);
    }

    // True, its settlement's tally of the material the block takes raised, when a cell lies in a building of a
    // settlement, which mends it
    private boolean tallyMend(WorldHandle worldHandle, long chunkCoordinate, ChunkEditStruct edits, int index) {

        int cell = edits.getCell(index);
        long settlement = settlementManager.findMender(
                worldHandle,
                (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                        + ChunkEditCellUtility.getX(cell) + WorldSetting.BLOCK_CENTER_OFFSET,
                ChunkEditCellUtility.getY(cell) + WorldSetting.BLOCK_CENTER_OFFSET,
                (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                        + ChunkEditCellUtility.getZ(cell) + WorldSetting.BLOCK_CENTER_OFFSET);

        if (settlement == WorldSetting.SETTLEMENT_NONE)
            return false;

        saveManager.tallyMaterial(worldHandle, settlement, resolveSource(edits.getOriginalBlock(index)), 1);

        return true;
    }

    // Where a settlement gets what a block is made of: the source the tool it needs names, bought when it needs none
    private MaterialSource resolveSource(short blockID) {

        short toolTypeID = blockManager.getBlockHandleFromBlockID(blockID).getRequiredToolTypeID();

        return toolTypeID == EngineSetting.REGISTRY_RESERVED_ID
                ? MaterialSource.BOUGHT
                : toolTypeManager.getToolTypeHandleFromToolTypeID(toolTypeID).getMaterialSource();
    }

    // Restore \\

    // Under the chunk's lock — a changed cell of a loaded chunk given back as generation stood it and forgotten; false
    // when it is not changed or what stood there is not known
    boolean restoreCell(ChunkInstance chunk, int subChunkY, int packedXYZ) {

        WorldHandle worldHandle = chunk.getWorldHandle();
        GlobeFrameStruct frame = chunk.getFrame();
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, frame.getCanonicalCoordinate());
        int turns = frame.getTurns();

        synchronized (world2Regions) {

            ChunkEditRegionStruct region = resolveRegion(worldHandle, chunkCoordinate);
            ChunkEditStruct edits = region.getEdits(chunkCoordinate);

            if (edits == null)
                return false;

            int index = edits.indexOf(toCanonicalCell(subChunkY, packedXYZ, turns));

            if (index == EngineSetting.INDEX_NOT_FOUND || !edits.isKnown(index))
                return false;

            writeCell(
                    chunk.getSubChunk(subChunkY),
                    packedXYZ,
                    edits.getOriginalBlock(index),
                    edits.getOriginalMask(index),
                    edits.getOriginalCoverage(index),
                    turns);
            tallyMend(worldHandle, chunkCoordinate, edits, index);
            edits.remove(index);
            region.markDirty();

            return true;
        }
    }

    // Every changed cell of a loaded chunk that can be given back, packed in the chunk's own axes with its height in
    // the world
    void collectRestorable(ChunkInstance chunk, IntArrayList out) {

        WorldHandle worldHandle = chunk.getWorldHandle();
        GlobeFrameStruct frame = chunk.getFrame();
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, frame.getCanonicalCoordinate());
        int turns = frame.getTurns();

        out.clear();

        synchronized (world2Regions) {

            ChunkEditStruct edits = resolveRegion(worldHandle, chunkCoordinate).getEdits(chunkCoordinate);

            if (edits == null)
                return;

            for (int i = 0; i < edits.size(); i++) {

                if (!edits.isKnown(i))
                    continue;

                int cell = edits.getCell(i);
                int x = ChunkEditCellUtility.getX(cell);
                int z = ChunkEditCellUtility.getZ(cell);

                out.add(ChunkEditCellUtility.pack(
                        turnCell(x, z, -turns, true),
                        ChunkEditCellUtility.getY(cell),
                        turnCell(x, z, -turns, false)));
            }
        }
    }

    // A cell kept in canonical axes written into a chunk in its own, through the one cell write every edit takes
    private void writeCell(
            SubChunkInstance subChunk,
            int packedXYZ,
            short blockID,
            int mask,
            short coverage,
            int turns) {
        blockPlacementSystem.writeCell(subChunk, packedXYZ, blockID, ConstructPlacementUtility.rotateMask(mask, turns));
        subChunk.setCoverage(packedXYZ, coverage);
    }

    // Cells \\

    // A cell's place across or along its chunk turned about the chunk's middle, as the chart turns onto its face
    private static int turnCell(int x, int z, int turns, boolean across) {
        return across
                ? GlobeUtility.turnCellX(x, z, turns, EngineSetting.CHUNK_SIZE)
                : GlobeUtility.turnCellZ(x, z, turns, EngineSetting.CHUNK_SIZE);
    }

    // A cell of a chunk, by its subchunk and place in it, packed in the chunk's canonical axes
    private static int toCanonicalCell(int subChunkY, int packedXYZ, int turns) {

        int x = Coordinate3Int.unpackX(packedXYZ);
        int z = Coordinate3Int.unpackZ(packedXYZ);

        return ChunkEditCellUtility.pack(
                turnCell(x, z, turns, true),
                subChunkY * EngineSetting.CHUNK_SIZE + Coordinate3Int.unpackY(packedXYZ),
                turnCell(x, z, turns, false));
    }

    // A cell kept in canonical axes as its place in its subchunk in the chunk's own
    private static int toLocalPacked(int cell, int turns) {

        int x = ChunkEditCellUtility.getX(cell);
        int z = ChunkEditCellUtility.getZ(cell);

        return Coordinate3Int.pack(
                turnCell(x, z, -turns, true),
                ChunkEditCellUtility.getY(cell) % EngineSetting.CHUNK_SIZE,
                turnCell(x, z, -turns, false));
    }

    // Regions \\

    // The region holding a chunk, read from the world's saves the first time any of its chunks is asked for
    private ChunkEditRegionStruct resolveRegion(WorldHandle worldHandle, long chunkCoordinate) {

        Long2ObjectOpenHashMap<ChunkEditRegionStruct> regions = world2Regions.get(worldHandle);

        if (regions == null) {
            regions = new Long2ObjectOpenHashMap<>();
            world2Regions.put(worldHandle, regions);
        }

        long regionCoordinate = toRegion(chunkCoordinate);
        ChunkEditRegionStruct region = regions.get(regionCoordinate);

        if (region == null) {
            region = readRegion(worldHandle, regionCoordinate);
            regions.put(regionCoordinate, region);
        }

        return region;
    }

    private static long toRegion(long chunkCoordinate) {
        return Coordinate2Long.pack(
                Math.floorDiv(Coordinate2Long.unpackX(chunkCoordinate), EngineSetting.CHUNK_EDIT_REGION_CHUNKS),
                Math.floorDiv(Coordinate2Long.unpackY(chunkCoordinate), EngineSetting.CHUNK_EDIT_REGION_CHUNKS));
    }

    private File resolveRegionFile(WorldHandle worldHandle, long regionCoordinate) {
        return ArpgUtility.resolveFile(
                new File(saveManager.resolveWorldDirectory(worldHandle), EngineSetting.WORLD_SAVE_EDITS_DIRECTORY),
                Coordinate2Long.unpackX(regionCoordinate) + EngineSetting.CHUNK_EDIT_REGION_SEPARATOR
                        + Coordinate2Long.unpackY(regionCoordinate));
    }

    // Read \\

    // A region's edits as its file keeps them, none when it has no file or it cannot be read
    private ChunkEditRegionStruct readRegion(WorldHandle worldHandle, long regionCoordinate) {

        ChunkEditRegionStruct region = new ChunkEditRegionStruct();
        File file = resolveRegionFile(worldHandle, regionCoordinate);

        if (!file.isFile())
            return region;

        ArpgObjectStruct regionArpg = ArpgUtility.tryLoadObject(file);

        if (regionArpg == null)
            return region;

        short[] blockIDs = readBlockIDs(ArpgUtility.validateArray(regionArpg, EngineSetting.CHUNK_EDIT_KEY_BLOCKS));
        int[] coveringIDs = readCoveringIDs(
                ArpgUtility.validateArray(regionArpg, EngineSetting.CHUNK_EDIT_KEY_COVERINGS));

        ArpgArrayStruct chunksArpg = ArpgUtility.validateArray(regionArpg, EngineSetting.CHUNK_EDIT_KEY_CHUNKS);

        for (ArpgElementStruct chunkElement : chunksArpg)
            readChunk(chunkElement.getAsObject(), blockIDs, coveringIDs, region);

        return region;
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

    // One chunk's cells, each block named by its place in the region's block names and each covering by one past
    // its place in the covering names, none for a bare cell
    private void readChunk(
            ArpgObjectStruct chunkArpg,
            short[] blockIDs,
            int[] coveringIDs,
            ChunkEditRegionStruct region) {

        long chunkCoordinate = Coordinate2Long.pack(
                ArpgUtility.validateInt(chunkArpg, EngineSetting.CHUNK_EDIT_KEY_X),
                ArpgUtility.validateInt(chunkArpg, EngineSetting.CHUNK_EDIT_KEY_Z));
        ArpgBufferStruct cells = ArpgUtility.validateBuffer(
                chunkArpg, EngineSetting.CHUNK_EDIT_KEY_CELLS, ArpgBufferType.INT32);
        ArpgBufferStruct blocks = ArpgUtility.validateBuffer(
                chunkArpg, EngineSetting.CHUNK_EDIT_KEY_BLOCKS, ArpgBufferType.UINT16);
        ArpgBufferStruct masks = ArpgUtility.validateBuffer(
                chunkArpg, EngineSetting.CHUNK_EDIT_KEY_MASKS, ArpgBufferType.UINT8);
        ArpgBufferStruct coverings = ArpgUtility.validateBuffer(
                chunkArpg, EngineSetting.CHUNK_EDIT_KEY_COVERINGS, ArpgBufferType.UINT16);
        ArpgBufferStruct levels = ArpgUtility.validateBuffer(
                chunkArpg, EngineSetting.CHUNK_EDIT_KEY_LEVELS, ArpgBufferType.UINT8);
        ArpgBufferStruct hours = ArpgUtility.getBuffer(chunkArpg, EngineSetting.CHUNK_EDIT_KEY_HOURS);
        ChunkEditStruct edits = region.resolveEdits(chunkCoordinate);
        double readDay = clockManager.getCalendarDay();

        for (int i = 0; i < cells.size(); i++) {

            int covering = coverings.getInt(i);

            edits.add(
                    cells.getInt(i),
                    blockIDs[blocks.getInt(i)],
                    masks.getInt(i),
                    covering == 0
                            ? WorldSetting.COVERAGE_NONE
                            : CoverageUtility.pack(coveringIDs[covering - 1], levels.getInt(i)),
                    hours != null ? (double) hours.getInt(i) / EngineSetting.CHUNK_EDIT_HOURS_PER_DAY : readDay);
        }
    }

    // Write \\

    // Every region changed since it was last written kept in its world's saves; false when any could not be
    boolean flush() {

        boolean written = true;

        synchronized (world2Regions) {

            for (Reference2ObjectOpenHashMap.Entry<WorldHandle, Long2ObjectOpenHashMap<ChunkEditRegionStruct>> world
                    : world2Regions.reference2ObjectEntrySet()) {

                for (Long2ObjectOpenHashMap.Entry<ChunkEditRegionStruct> entry
                        : world.getValue().long2ObjectEntrySet()) {

                    ChunkEditRegionStruct region = entry.getValue();

                    if (!region.isDirty())
                        continue;

                    if (writeRegion(world.getKey(), entry.getLongKey(), region))
                        region.clearDirty();
                    else
                        written = false;
                }
            }
        }

        return written;
    }

    private boolean writeRegion(WorldHandle worldHandle, long regionCoordinate, ChunkEditRegionStruct region) {

        Object2IntOpenHashMap<String> blockName2Index = new Object2IntOpenHashMap<>();
        Object2IntOpenHashMap<String> coveringName2Index = new Object2IntOpenHashMap<>();
        ObjectArrayList<String> blockNames = new ObjectArrayList<>();
        ObjectArrayList<String> coveringNames = new ObjectArrayList<>();
        ArpgArrayStruct chunksArpg = new ArpgArrayStruct();
        long[] chunkCoordinates = region.getChunk2Edits().keySet().toLongArray();

        Arrays.sort(chunkCoordinates);

        for (int i = 0; i < chunkCoordinates.length; i++)
            if (region.getEdits(chunkCoordinates[i]).size() > 0)
                chunksArpg.add(writeChunk(
                        chunkCoordinates[i],
                        region.getEdits(chunkCoordinates[i]),
                        blockName2Index, blockNames,
                        coveringName2Index, coveringNames));

        ArpgObjectStruct regionArpg = new ArpgObjectStruct();
        regionArpg.add(EngineSetting.CHUNK_EDIT_KEY_BLOCKS, toNameArray(blockNames));
        regionArpg.add(EngineSetting.CHUNK_EDIT_KEY_COVERINGS, toNameArray(coveringNames));
        regionArpg.add(EngineSetting.CHUNK_EDIT_KEY_CHUNKS, chunksArpg);

        File file = resolveRegionFile(worldHandle, regionCoordinate);
        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, regionArpg);
    }

    private ArpgObjectStruct writeChunk(
            long chunkCoordinate,
            ChunkEditStruct edits,
            Object2IntOpenHashMap<String> blockName2Index,
            ObjectArrayList<String> blockNames,
            Object2IntOpenHashMap<String> coveringName2Index,
            ObjectArrayList<String> coveringNames) {

        int count = edits.size();
        int[] cells = new int[count];
        int[] blocks = new int[count];
        int[] masks = new int[count];
        int[] coverings = new int[count];
        int[] levels = new int[count];
        int[] hours = new int[count];

        for (int i = 0; i < count; i++) {

            short coverage = edits.getCoverage(i);

            cells[i] = edits.getCell(i);
            blocks[i] = indexName(
                    blockManager.getBlockHandleFromBlockID(edits.getBlock(i)).getBlockName(),
                    blockName2Index, blockNames);
            masks[i] = edits.getMask(i);
            hours[i] = (int) Math.floor(edits.getDay(i) * EngineSetting.CHUNK_EDIT_HOURS_PER_DAY);

            if (coverage == WorldSetting.COVERAGE_NONE)
                continue;

            coverings[i] = 1 + indexName(
                    coveringManager.getCoveringHandleFromCoveringID(
                            CoverageUtility.getCoveringID(coverage)).getCoveringName(),
                    coveringName2Index, coveringNames);
            levels[i] = CoverageUtility.getLevel(coverage);
        }

        ArpgObjectStruct chunkArpg = new ArpgObjectStruct();
        chunkArpg.addProperty(EngineSetting.CHUNK_EDIT_KEY_X, Coordinate2Long.unpackX(chunkCoordinate));
        chunkArpg.addProperty(EngineSetting.CHUNK_EDIT_KEY_Z, Coordinate2Long.unpackY(chunkCoordinate));
        chunkArpg.add(EngineSetting.CHUNK_EDIT_KEY_CELLS, ArpgUtility.toBuffer(ArpgBufferType.INT32, cells, count));
        chunkArpg.add(EngineSetting.CHUNK_EDIT_KEY_BLOCKS, ArpgUtility.toBuffer(ArpgBufferType.UINT16, blocks, count));
        chunkArpg.add(EngineSetting.CHUNK_EDIT_KEY_MASKS, ArpgUtility.toBuffer(ArpgBufferType.UINT8, masks, count));
        chunkArpg.add(
                EngineSetting.CHUNK_EDIT_KEY_COVERINGS, ArpgUtility.toBuffer(ArpgBufferType.UINT16, coverings, count));
        chunkArpg.add(EngineSetting.CHUNK_EDIT_KEY_LEVELS, ArpgUtility.toBuffer(ArpgBufferType.UINT8, levels, count));
        chunkArpg.add(EngineSetting.CHUNK_EDIT_KEY_HOURS, ArpgUtility.toBuffer(ArpgBufferType.INT32, hours, count));

        return chunkArpg;
    }

    // A name's place in a region's list of names, added at the end the first time it is met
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
