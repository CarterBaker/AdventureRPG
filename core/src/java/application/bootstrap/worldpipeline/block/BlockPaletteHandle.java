package application.bootstrap.worldpipeline.block;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.util.ChunkCoordinateUtility;
import engine.root.EngineSetting;
import engine.root.HandlePackage;
import engine.util.mathematics.extras.Coordinate3Int;
import it.unimi.dsi.fastutil.shorts.Short2IntOpenHashMap;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public final class BlockPaletteHandle extends HandlePackage {

    /*
     * Bit-packed indirect palette of block IDs for one subchunk with an O(1)
     * reverse index, switching to a direct array past its threshold. A
     * partitioned palette owns one child per geometry type, including the
     * partial child that holds sub-block octant masks. Every array and list
     * comes from the shared BlockStoragePoolStruct, and releaseStorage()
     * gives them back without losing configuration, so a subchunk that
     * collapses, unloads or generates again frees nothing to the collector.
     */

    // Palette Config
    private int chunkSize;
    private int blocksPerCell;
    private int paletteAxisSize;
    private int scaleBits;
    private int totalCells;
    private int maxPaletteSize;
    private short defaultBlockId;

    // Packed Storage
    private ShortArrayList palette;
    private Short2IntOpenHashMap paletteIndexLookup;
    private long[] packedData;
    private int bitsPerEntry;

    // Direct Storage
    private short[] directData;

    // Storage Pool
    private BlockStoragePoolStruct blockStoragePoolStruct;

    // Children
    private BlockManager blockManager;
    private BlockTypePaletteHandle fullBlockTypePaletteHandle;
    private SubBlockPaletteHandle subBlockPaletteHandle;
    private BlockTypePaletteHandle complexBlockTypePaletteHandle;
    private LiquidBlockPaletteHandle liquidBlockPaletteHandle;
    private BlockTypePaletteHandle[] geometryType2TypePalette;

    // Internal \\

    private void releaseOwnStorage() {

        if (blockStoragePoolStruct == null)
            return;

        blockStoragePoolStruct.givePaletteList(palette);
        blockStoragePoolStruct.givePaletteIndex(paletteIndexLookup);
        blockStoragePoolStruct.giveWords(packedData);
        blockStoragePoolStruct.giveShorts(directData);
        palette = null;
        paletteIndexLookup = null;
        packedData = null;
        directData = null;
    }

    private void takePalette() {

        this.palette = blockStoragePoolStruct.takePaletteList();
        this.paletteIndexLookup = blockStoragePoolStruct.takePaletteIndex();
        this.paletteIndexLookup.defaultReturnValue(-1);
    }

    private int addToPalette(short blockId) {

        int index = palette.size();

        palette.add(blockId);
        paletteIndexLookup.put(blockId, index);

        return index;
    }

    private void allocatePackedArray() {

        int longsNeeded = resolveWordCount(totalCells * bitsPerEntry);

        this.packedData = blockStoragePoolStruct.takeWords(longsNeeded);
    }

    private int resolveWordCount(int bitCount) {
        return (bitCount + WorldSetting.BLOCK_PALETTE_WORD_MASK) >>> WorldSetting.BLOCK_PALETTE_WORD_SHIFT;
    }

    private int calculateBitsNeeded(int paletteSize) {
        return Math.max(1, Integer.SIZE - Integer.numberOfLeadingZeros(paletteSize - 1));
    }

    private int readPackedValue(int index) {
        return readPackedValueFrom(packedData, bitsPerEntry, index);
    }

    private void writePackedValue(int index, int value) {

        int startBit = index * bitsPerEntry;
        int longIndex = startBit >>> WorldSetting.BLOCK_PALETTE_WORD_SHIFT;
        int bitOffset = startBit & WorldSetting.BLOCK_PALETTE_WORD_MASK;
        long mask = (1L << bitsPerEntry) - 1L;

        if (bitOffset + bitsPerEntry <= WorldSetting.BLOCK_PALETTE_WORD_BITS) {
            packedData[longIndex] = (packedData[longIndex] & ~(mask << bitOffset))
                    | ((long) value << bitOffset);
            return;
        }

        int lowBits = WorldSetting.BLOCK_PALETTE_WORD_BITS - bitOffset;
        long lowMask = (1L << lowBits) - 1L;
        long highMask = (1L << (bitsPerEntry - lowBits)) - 1L;

        packedData[longIndex] = (packedData[longIndex] & ~(lowMask << bitOffset))
                | (((long) value & lowMask) << bitOffset);
        packedData[longIndex + 1] = (packedData[longIndex + 1] & ~highMask)
                | ((long) value >>> lowBits);
    }

    private void expandBits(int newBits) {

        long[] oldData = packedData;
        int oldBits = bitsPerEntry;

        bitsPerEntry = newBits;
        allocatePackedArray();

        for (int i = 0; i < totalCells; i++) {
            int value = readPackedValueFrom(oldData, oldBits, i);

            writePackedValue(i, value);
        }

        blockStoragePoolStruct.giveWords(oldData);
    }

    private static int readPackedValueFrom(long[] data, int bits, int index) {

        int startBit = index * bits;
        int longIndex = startBit >>> WorldSetting.BLOCK_PALETTE_WORD_SHIFT;
        int bitOffset = startBit & WorldSetting.BLOCK_PALETTE_WORD_MASK;
        long mask = (1L << bits) - 1L;

        if (bitOffset + bits <= WorldSetting.BLOCK_PALETTE_WORD_BITS)
            return (int) ((data[longIndex] >>> bitOffset) & mask);

        int lowBits = WorldSetting.BLOCK_PALETTE_WORD_BITS - bitOffset;
        long low = data[longIndex] >>> bitOffset;
        long high = data[longIndex + 1] & ((1L << (bits - lowBits)) - 1L);

        return (int) ((high << lowBits) | low);
    }

    private int getCellIndex(int packedXYZ) {

        int x = (Coordinate3Int.unpackX(packedXYZ) & WorldSetting.CHUNK_COORDINATE_MASK) >> scaleBits;
        int y = (Coordinate3Int.unpackY(packedXYZ) & WorldSetting.CHUNK_COORDINATE_MASK) >> scaleBits;
        int z = (Coordinate3Int.unpackZ(packedXYZ) & WorldSetting.CHUNK_COORDINATE_MASK) >> scaleBits;

        return (y * paletteAxisSize + z) * paletteAxisSize + x;
    }

    private void convertToDirect() {

        directData = blockStoragePoolStruct.takeShorts(totalCells);

        for (int i = 0; i < totalCells; i++)
            directData[i] = palette.getShort(readPackedValue(i));

        blockStoragePoolStruct.givePaletteList(palette);
        blockStoragePoolStruct.givePaletteIndex(paletteIndexLookup);
        blockStoragePoolStruct.giveWords(packedData);
        palette = null;
        paletteIndexLookup = null;
        packedData = null;
    }

    private void setBlockByIndex(int index, short blockId) {

        int paletteIndex = paletteIndexLookup.get(blockId);

        if (paletteIndex == -1) {
            paletteIndex = addToPalette(blockId);

            int neededBits = calculateBitsNeeded(palette.size());

            if (neededBits > bitsPerEntry)
                expandBits(neededBits);
        }

        writePackedValue(index, paletteIndex);
    }

    private short readBlock(int index) {
        return directData != null ? directData[index] : palette.getShort(readPackedValue(index));
    }

    private void writeBlock(int index, short blockId) {

        if (directData != null) {
            directData[index] = blockId;
            return;
        }

        int paletteIndex = paletteIndexLookup.get(blockId);

        if (paletteIndex == -1) {

            if (palette.size() >= maxPaletteSize) {
                convertToDirect();
                directData[index] = blockId;
                return;
            }

            paletteIndex = addToPalette(blockId);

            int neededBits = calculateBitsNeeded(palette.size());

            if (neededBits > bitsPerEntry)
                expandBits(neededBits);
        }

        writePackedValue(index, paletteIndex);
    }

    private void collapse() {

        ShortArrayList oldPalette = directData != null ? null : palette;
        Short2IntOpenHashMap oldPaletteIndex = directData != null ? null : paletteIndexLookup;
        long[] oldData = directData != null ? null : packedData;
        int oldBits = bitsPerEntry;
        short[] oldDirect = directData;

        takePalette();
        addToPalette(defaultBlockId);
        bitsPerEntry = 1;
        allocatePackedArray();
        directData = null;

        for (int i = 0; i < totalCells; i++) {
            short block = oldDirect != null
                    ? oldDirect[i]
                    : oldPalette.getShort(readPackedValueFrom(oldData, oldBits, i));

            setBlockByIndex(i, block);
        }

        blockStoragePoolStruct.givePaletteList(oldPalette);
        blockStoragePoolStruct.givePaletteIndex(oldPaletteIndex);
        blockStoragePoolStruct.giveWords(oldData);
        blockStoragePoolStruct.giveShorts(oldDirect);
    }

    // Constructor \\

    public void constructor(
            int paletteAxisSize,
            int paletteThreshold,
            short defaultBlockId,
            BlockStoragePoolStruct blockStoragePoolStruct) {

        this.blockStoragePoolStruct = blockStoragePoolStruct;
        releaseOwnStorage();
        this.chunkSize = EngineSetting.CHUNK_SIZE;

        if (chunkSize % paletteAxisSize != 0)
            throwException("paletteAxisSize must evenly divide CHUNK_SIZE");

        this.blocksPerCell = chunkSize / paletteAxisSize;

        if ((blocksPerCell & (blocksPerCell - 1)) != 0)
            throwException("blocksPerCell must be power-of-two");

        this.paletteAxisSize = paletteAxisSize;
        this.scaleBits = Integer.numberOfTrailingZeros(blocksPerCell);
        this.totalCells = paletteAxisSize * paletteAxisSize * paletteAxisSize;
        this.maxPaletteSize = paletteThreshold;
        this.defaultBlockId = defaultBlockId;

        takePalette();
        addToPalette(defaultBlockId);
        this.bitsPerEntry = 1;

        allocatePackedArray();
    }

    public void constructor(
            int paletteAxisSize,
            int paletteThreshold,
            short defaultBlockId,
            BlockManager blockManager) {

        constructor(paletteAxisSize, paletteThreshold, defaultBlockId, blockManager.getStoragePool());

        if (blocksPerCell != 1)
            throwException("A partitioned block palette must store exactly one block per cell");

        this.blockManager = blockManager;

        if (geometryType2TypePalette == null)
            createTypePalettes();

        for (BlockTypePaletteHandle blockTypePaletteHandle : geometryType2TypePalette)
            if (blockTypePaletteHandle != null)
                blockTypePaletteHandle.constructor(totalCells, blockStoragePoolStruct);

        fillTypePalettes(defaultBlockId);
    }

    private void createTypePalettes() {

        this.fullBlockTypePaletteHandle = create(BlockTypePaletteHandle.class);
        this.subBlockPaletteHandle = create(SubBlockPaletteHandle.class);
        this.complexBlockTypePaletteHandle = create(BlockTypePaletteHandle.class);
        this.liquidBlockPaletteHandle = create(LiquidBlockPaletteHandle.class);

        this.geometryType2TypePalette = new BlockTypePaletteHandle[DynamicGeometryType.LENGTH];
        this.geometryType2TypePalette[DynamicGeometryType.FULL.ordinal()] = fullBlockTypePaletteHandle;
        this.geometryType2TypePalette[DynamicGeometryType.PARTIAL.ordinal()] = subBlockPaletteHandle;
        this.geometryType2TypePalette[DynamicGeometryType.COMPLEX.ordinal()] = complexBlockTypePaletteHandle;
        this.geometryType2TypePalette[DynamicGeometryType.LIQUID.ordinal()] = liquidBlockPaletteHandle;
    }

    public void clear() {
        fill(defaultBlockId);
    }

    public void fill(short blockId) {

        palette.clear();
        paletteIndexLookup.clear();
        addToPalette(blockId);
        bitsPerEntry = 1;

        int longsNeeded = resolveWordCount(totalCells);

        if (packedData != null && packedData.length == longsNeeded)
            Arrays.fill(packedData, 0L);
        else {
            blockStoragePoolStruct.giveWords(packedData);
            packedData = blockStoragePoolStruct.takeWords(longsNeeded);
        }

        blockStoragePoolStruct.giveShorts(directData);
        directData = null;

        if (isPartitioned())
            fillTypePalettes(blockId);
    }

    public void releaseStorage() {

        releaseOwnStorage();

        if (geometryType2TypePalette == null)
            return;

        for (BlockTypePaletteHandle blockTypePaletteHandle : geometryType2TypePalette)
            if (blockTypePaletteHandle != null)
                blockTypePaletteHandle.releaseStorage();
    }

    // Management \\

    public void dumpInteriorBlocks(short airBlockId) {

        int[] interiorCoordinates = ChunkCoordinateUtility.getInteriorBlockCoordinates();

        if (isPartitioned())
            for (int packedXYZ : interiorCoordinates) {
                int index = getCellIndex(packedXYZ);
                routeTypePalettes(index, readBlock(index), airBlockId);
            }

        if (directData != null) {
            for (int packedXYZ : interiorCoordinates)
                directData[getCellIndex(packedXYZ)] = airBlockId;
        } else {

            int airPaletteIndex = paletteIndexLookup.get(airBlockId);

            if (airPaletteIndex == -1)
                airPaletteIndex = addToPalette(airBlockId);

            for (int packedXYZ : interiorCoordinates)
                writePackedValue(getCellIndex(packedXYZ), airPaletteIndex);
        }

        collapse();
    }

    // Type Palettes \\

    private boolean isPartitioned() {
        return blockManager != null;
    }

    private BlockTypePaletteHandle resolveTypePalette(short blockId) {
        return geometryType2TypePalette[blockManager.getGeometryFromBlockID(blockId).ordinal()];
    }

    private BlockTypePaletteHandle resolveCellTypePalette(int index, short blockId) {

        if (subBlockPaletteHandle.contains(index))
            return subBlockPaletteHandle;

        return resolveTypePalette(blockId);
    }

    private void fillTypePalettes(short blockId) {

        for (BlockTypePaletteHandle blockTypePaletteHandle : geometryType2TypePalette)
            if (blockTypePaletteHandle != null)
                blockTypePaletteHandle.clear();

        BlockTypePaletteHandle blockTypePaletteHandle = resolveTypePalette(blockId);

        if (blockTypePaletteHandle != null)
            blockTypePaletteHandle.fillAll();
    }

    private void routeTypePalettes(int index, short oldBlockId, short newBlockId) {

        if (oldBlockId == newBlockId && !subBlockPaletteHandle.contains(index))
            return;

        BlockTypePaletteHandle oldBlockTypePaletteHandle = resolveCellTypePalette(index, oldBlockId);
        BlockTypePaletteHandle newBlockTypePaletteHandle = resolveTypePalette(newBlockId);

        if (oldBlockTypePaletteHandle != null)
            oldBlockTypePaletteHandle.remove(index);

        if (newBlockTypePaletteHandle != null)
            newBlockTypePaletteHandle.add(index);
    }

    private BlockTypePaletteHandle requireTypePalette(DynamicGeometryType dynamicGeometryType) {

        if (!isPartitioned())
            throwException("Block type queries require a palette constructed with a BlockManager");

        BlockTypePaletteHandle blockTypePaletteHandle = geometryType2TypePalette[dynamicGeometryType.ordinal()];

        if (blockTypePaletteHandle == null)
            throwException("Geometry type " + dynamicGeometryType + " has no child palette");

        return blockTypePaletteHandle;
    }

    private LiquidBlockPaletteHandle requireLiquidPalette() {

        if (!isPartitioned())
            throwException("Liquid queries require a palette constructed with a BlockManager");

        return liquidBlockPaletteHandle;
    }

    // Block Types \\

    public int getBlockTypeCount(DynamicGeometryType dynamicGeometryType) {
        return requireTypePalette(dynamicGeometryType).getCount();
    }

    public int nextBlockOfType(DynamicGeometryType dynamicGeometryType, int fromIndex) {
        return requireTypePalette(dynamicGeometryType).nextMember(fromIndex);
    }

    // Liquid \\

    public short getLiquidLevel(int packedXYZ) {
        return requireLiquidPalette().getLevel(getCellIndex(packedXYZ));
    }

    public void setLiquidLevel(int packedXYZ, short level) {
        requireLiquidPalette().setLevel(getCellIndex(packedXYZ), level);
    }

    public boolean isLiquidPermanent(int packedXYZ) {
        return requireLiquidPalette().isPermanent(getCellIndex(packedXYZ));
    }

    public void setLiquidPermanent(int packedXYZ, boolean permanent) {
        requireLiquidPalette().setPermanent(getCellIndex(packedXYZ), permanent);
    }

    public boolean isLiquidTidal(int packedXYZ) {
        return requireLiquidPalette().isTidal(getCellIndex(packedXYZ));
    }

    public void setLiquidTidal(int packedXYZ, boolean tidal) {
        requireLiquidPalette().setTidal(getCellIndex(packedXYZ), tidal);
    }

    public void activateLiquid(int packedXYZ) {
        requireLiquidPalette().activate(getCellIndex(packedXYZ));
    }

    public void deactivateLiquid(int packedXYZ) {
        requireLiquidPalette().deactivate(getCellIndex(packedXYZ));
    }

    public int getActiveLiquidCount() {
        return requireLiquidPalette().getActiveCount();
    }

    public int collectActiveLiquid(int[] target) {
        return requireLiquidPalette().collectActive(target);
    }

    // Sub-Blocks \\

    public int getSubBlockMask(int packedXYZ) {

        if (!isPartitioned())
            return GeometrySetting.SUB_BLOCK_MASK_FULL;

        return subBlockPaletteHandle.getMask(getCellIndex(packedXYZ));
    }

    public void setSubBlockMask(int packedXYZ, int mask) {

        if (!isPartitioned())
            throwException("Sub-block writes require a palette constructed with a BlockManager");

        if (mask == GeometrySetting.SUB_BLOCK_MASK_EMPTY)
            throwException("An empty sub-block mask is air — write the cell through setBlock() instead");

        int index = getCellIndex(packedXYZ);
        short blockId = readBlock(index);
        BlockTypePaletteHandle wholeBlockTypePaletteHandle = resolveTypePalette(blockId);

        if (mask == GeometrySetting.SUB_BLOCK_MASK_FULL) {

            if (!subBlockPaletteHandle.contains(index))
                return;

            subBlockPaletteHandle.remove(index);
            wholeBlockTypePaletteHandle.add(index);
            return;
        }

        if (blockManager.getGeometryFromBlockID(blockId) != DynamicGeometryType.FULL)
            throwException("Only a FULL-geometry block can be subdivided into sub-blocks, block ID: " + blockId);

        if (!subBlockPaletteHandle.contains(index)) {
            wholeBlockTypePaletteHandle.remove(index);
            subBlockPaletteHandle.add(index);
        }

        subBlockPaletteHandle.setMask(index, mask);
    }

    // Accessible \\

    public short getBlock(int packedXYZ) {
        return readBlock(getCellIndex(packedXYZ));
    }

    public void setBlock(int packedXYZ, short blockId) {

        int index = getCellIndex(packedXYZ);

        if (isPartitioned())
            routeTypePalettes(index, readBlock(index), blockId);

        writeBlock(index, blockId);
    }

    public short getBlock(int x, int y, int z) {
        return getBlock(Coordinate3Int.pack(x, y, z));
    }

    public void setBlock(int x, int y, int z, short blockId) {
        setBlock(Coordinate3Int.pack(x, y, z), blockId);
    }
}
