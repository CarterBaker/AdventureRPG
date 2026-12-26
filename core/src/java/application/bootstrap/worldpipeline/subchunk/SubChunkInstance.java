package application.bootstrap.worldpipeline.subchunk;

import java.util.Arrays;

import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.contentpipeline.util.ContentUtility;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockPaletteHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemPaletteHandle;
import application.bootstrap.worldpipeline.worldrendermanager.RenderType;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderInstance;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnPaletteHandle;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Int;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

public class SubChunkInstance extends WorldRenderInstance {

    /*
     * One vertical slice of a chunk. Pure air and single-block regions stay
     * virtual; per-block palettes are only realized when an edit or a geometry
     * build needs them, and released again on reset() with the quad records,
     * so a pooled subchunk keeps no storage. Tracks the geometry
     * types its last build contained, and setSubBlocks() is the single write
     * path for sub-block cells. Coverage lives in a palette of its own, written
     * only through setCoverage(), and a cell loses its coverage the moment its
     * block or sub-block mask changes, so a covering never outlives the face it
     * grew over. Contents, each packed with its amount, live in a palette of
     * their own as well, made only when the first content is written through
     * setContent(), the single write path, and a cell loses its content the
     * moment its block or sub-block mask changes, so an ore never outlives the
     * rock that held it. The world spawn
     * palette is made only when a spot someone lives at is first recorded here,
     * so a subchunk nobody lives in carries none. One holding a block that
     * melts keeps the day each part of it was last melted, made as the first
     * such block is written. Writes happen under the chunk's lock.
     */

    // Internal
    private BlockPaletteHandle biomeBlockPaletteHandle;
    private BlockPaletteHandle blockPaletteHandle;
    private BlockPaletteHandle rotationBlockPaletteHandle;
    private BlockPaletteHandle coverageBlockPaletteHandle;
    private BlockPaletteHandle contentBlockPaletteHandle;
    private WorldItemPaletteHandle worldItemPaletteHandle;
    private WorldSpawnPaletteHandle worldSpawnPaletteHandle;
    private BlockManager blockManager;

    // Storage
    private boolean populated;
    private short airBlockId;
    private short columnBiomeID;

    // Coverage
    private boolean covered;

    // Content
    private boolean contained;

    // Melting
    private boolean melting;
    private double[] meltDays;

    // Block Type Composition
    private ReferenceOpenHashSet<DynamicGeometryType> containedBlockTypes;
    private int[] blockTypeCounts;

    // Liquid Flow
    private ShortOpenHashSet containedLiquidBlockIDs;
    private float liquidFlowAccumulator;

    // Liquid Falls
    private LiquidFallStruct liquidFallStruct;

    // Empty Fast Path
    private boolean knownEmpty;

    // Uniform Fill Fast Path
    private boolean uniformFill;
    private DynamicGeometryType uniformDynamicGeometryType;
    private short uniformBlockID;

    // Opaque Interior
    private boolean opaqueInterior;

    // Internal \\

    @Override
    protected void create() {

        super.create();

        this.biomeBlockPaletteHandle = create(BlockPaletteHandle.class);
        this.blockPaletteHandle = create(BlockPaletteHandle.class);
        this.rotationBlockPaletteHandle = create(BlockPaletteHandle.class);
        this.coverageBlockPaletteHandle = create(BlockPaletteHandle.class);
        this.contentBlockPaletteHandle = create(BlockPaletteHandle.class);
        this.worldItemPaletteHandle = create(WorldItemPaletteHandle.class);
        this.worldItemPaletteHandle.constructor();

        this.populated = false;

        this.containedBlockTypes = new ReferenceOpenHashSet<>(DynamicGeometryType.LENGTH);
        this.blockTypeCounts = new int[DynamicGeometryType.LENGTH];

        this.containedLiquidBlockIDs = new ShortOpenHashSet();
        this.liquidFlowAccumulator = 0f;
        this.liquidFallStruct = new LiquidFallStruct();

        this.knownEmpty = false;
        this.uniformFill = false;
    }

    // Constructor \\

    public void constructor(
            WorldRenderManager worldRenderManager,
            WorldHandle worldHandle,
            long coordinate,
            short airBlockId,
            BlockManager blockManager) {

        super.constructor(
                worldRenderManager,
                worldHandle,
                RenderType.INVALID,
                coordinate);

        this.airBlockId = airBlockId;
        this.blockManager = blockManager;
        this.columnBiomeID = EngineSetting.REGISTRY_RESERVED_ID;
        this.populated = false;
        this.knownEmpty = false;
        this.uniformFill = false;
    }

    // Reset \\

    public void reset() {

        releaseStorageIfPopulated();

        worldItemPaletteHandle.clear();
        clearWorldSpawns();
        getQuadPacket().release();
        containedBlockTypes.clear();
        Arrays.fill(blockTypeCounts, 0);
        containedLiquidBlockIDs.clear();
        liquidFlowAccumulator = 0f;
        liquidFallStruct.release();
        knownEmpty = false;
        uniformFill = false;
        opaqueInterior = false;
    }

    // Lazy Storage \\

    private void ensurePopulated() {

        if (populated)
            return;

        biomeBlockPaletteHandle.constructor(
                EngineSetting.CHUNK_SIZE / EngineSetting.BIOME_SIZE,
                EngineSetting.BLOCK_PALETTE_THRESHOLD / EngineSetting.BIOME_SIZE,
                EngineSetting.REGISTRY_RESERVED_ID,
                blockManager.getStoragePool());
        biomeBlockPaletteHandle.fill(columnBiomeID);

        blockPaletteHandle.constructor(
                EngineSetting.CHUNK_SIZE, EngineSetting.BLOCK_PALETTE_THRESHOLD, airBlockId, blockManager);
        rotationBlockPaletteHandle.constructor(
                EngineSetting.CHUNK_SIZE, EngineSetting.BLOCK_PALETTE_THRESHOLD,
                WorldSetting.DEFAULT_BLOCK_ORIENTATION, blockManager.getStoragePool());
        coverageBlockPaletteHandle.constructor(
                EngineSetting.CHUNK_SIZE, EngineSetting.BLOCK_PALETTE_THRESHOLD, WorldSetting.COVERAGE_NONE,
                blockManager.getStoragePool());

        if (uniformFill)
            blockPaletteHandle.fill(uniformBlockID);

        populated = true;
    }

    private void releaseStorageIfPopulated() {

        if (!populated)
            return;

        biomeBlockPaletteHandle.releaseStorage();
        blockPaletteHandle.releaseStorage();
        rotationBlockPaletteHandle.releaseStorage();
        coverageBlockPaletteHandle.releaseStorage();

        if (contained)
            contentBlockPaletteHandle.releaseStorage();

        populated = false;
        covered = false;
        melting = false;
        contained = false;
    }

    public boolean isPopulated() {
        return populated;
    }

    // Generation \\

    public void beginGeneration(short columnBiomeID) {

        releaseStorageIfPopulated();
        this.columnBiomeID = columnBiomeID;
        this.knownEmpty = false;
        this.uniformFill = false;
        this.opaqueInterior = false;
    }

    public void dumpInteriorToAir() {

        if (!populated)
            return;

        blockPaletteHandle.dumpInteriorBlocks(airBlockId);
        clearUniformFill();
        opaqueInterior = false;
    }

    // Block Type Composition \\

    public void beginBlockTypeTally() {

        Arrays.fill(blockTypeCounts, 0);
        containedLiquidBlockIDs.clear();
    }

    public void tallyBlockType(DynamicGeometryType dynamicGeometryType) {
        blockTypeCounts[dynamicGeometryType.ordinal()]++;
    }

    public void tallyBlockType(DynamicGeometryType dynamicGeometryType, int count) {
        blockTypeCounts[dynamicGeometryType.ordinal()] += count;
    }

    public void tallyLiquidBlock(short blockID) {
        containedLiquidBlockIDs.add(blockID);
    }

    public void finalizeBlockTypeTally() {

        containedBlockTypes.clear();

        for (DynamicGeometryType type : DynamicGeometryType.VALUES)
            if (blockTypeCounts[type.ordinal()] > 0)
                containedBlockTypes.add(type);
    }

    public ShortOpenHashSet getContainedLiquidBlockIDs() {
        return containedLiquidBlockIDs;
    }

    // Liquid Flow \\

    public void addLiquidFlowTime(float delta) {
        liquidFlowAccumulator += delta;
    }

    public float getLiquidFlowAccumulator() {
        return liquidFlowAccumulator;
    }

    public void resetLiquidFlowAccumulator() {
        liquidFlowAccumulator = 0f;
    }

    public boolean hasActiveLiquid() {
        return populated && blockPaletteHandle.getActiveLiquidCount() > 0;
    }

    public boolean isLiquidStable() {
        return !hasActiveLiquid();
    }

    // Liquid Falls \\

    public LiquidFallStruct getLiquidFalls() {
        return liquidFallStruct;
    }

    // Empty Fast Path \\

    public void markKnownEmpty() {
        knownEmpty = true;
    }

    public boolean isKnownEmpty() {
        return knownEmpty;
    }

    // Uniform Fill Fast Path \\

    public void markUniformFill(DynamicGeometryType dynamicGeometryType, short blockID) {

        this.uniformFill = true;
        this.uniformDynamicGeometryType = dynamicGeometryType;
        this.uniformBlockID = blockID;
    }

    public void clearUniformFill() {
        this.uniformFill = false;
    }

    public boolean isUniformFill() {
        return uniformFill;
    }

    public DynamicGeometryType getUniformGeometryType() {
        return uniformDynamicGeometryType;
    }

    public short getUniformBlockID() {
        return uniformBlockID;
    }

    public void collapseGeneratedUniform(short resultBlockID, DynamicGeometryType resultDynamicGeometryType) {

        if (resultBlockID == airBlockId)
            markKnownEmpty();
        else
            markUniformFill(resultDynamicGeometryType, resultBlockID);

        releaseStorageIfPopulated();
    }

    // Opaque Interior Fast Path \\

    public void markOpaqueInterior() {
        this.opaqueInterior = true;
    }

    public boolean isOpaqueInterior() {
        return opaqueInterior;
    }

    // Block Writes \\

    public void setBlock(int x, int y, int z, short blockID) {
        setBlock(Coordinate3Int.pack(x, y, z), blockID);
    }

    public void setBlock(int packedXYZ, short blockID) {

        ensurePopulated();

        if (blockPaletteHandle.getBlock(packedXYZ) != blockID
                || blockPaletteHandle.getSubBlockMask(packedXYZ) != GeometrySetting.SUB_BLOCK_MASK_FULL) {
            clearCoverage(packedXYZ);
            clearContent(packedXYZ);
        }

        blockPaletteHandle.setBlock(packedXYZ, blockID);
        knownEmpty = false;
        uniformFill = false;
        opaqueInterior = false;
    }

    public void setSubBlocks(int packedXYZ, short blockID, int mask) {

        if (mask == GeometrySetting.SUB_BLOCK_MASK_EMPTY) {
            setBlock(packedXYZ, airBlockId);
            return;
        }

        if (mask == GeometrySetting.SUB_BLOCK_MASK_FULL) {
            setBlock(packedXYZ, blockID);
            return;
        }

        ensurePopulated();

        if (blockPaletteHandle.getBlock(packedXYZ) != blockID
                || blockPaletteHandle.getSubBlockMask(packedXYZ) != mask) {
            clearCoverage(packedXYZ);
            clearContent(packedXYZ);
        }

        if (blockPaletteHandle.getBlock(packedXYZ) != blockID)
            blockPaletteHandle.setBlock(packedXYZ, blockID);

        blockPaletteHandle.setSubBlockMask(packedXYZ, mask);
        knownEmpty = false;
        uniformFill = false;
        opaqueInterior = false;
    }

    public void setLiquidLevel(int x, int y, int z, short level) {
        setLiquidLevel(Coordinate3Int.pack(x, y, z), level);
    }

    public void setLiquidLevel(int packedXYZ, short level) {

        ensurePopulated();
        blockPaletteHandle.setLiquidLevel(packedXYZ, level);
    }

    public void setLiquidPermanent(int packedXYZ, boolean permanent) {

        ensurePopulated();
        blockPaletteHandle.setLiquidPermanent(packedXYZ, permanent);
    }

    public void writeTidalLiquid(int packedXYZ, short liquidBlockID, short level) {

        ensurePopulated();

        if (blockPaletteHandle.getBlock(packedXYZ) != liquidBlockID)
            blockPaletteHandle.setBlock(packedXYZ, liquidBlockID);

        knownEmpty = false;
        uniformFill = false;
        opaqueInterior = false;

        blockPaletteHandle.setLiquidLevel(packedXYZ, level);
        blockPaletteHandle.setLiquidPermanent(packedXYZ, true);
        blockPaletteHandle.setLiquidTidal(packedXYZ, true);
    }

    public void writeStillLiquid(int packedXYZ, short liquidBlockID) {

        ensurePopulated();

        if (blockPaletteHandle.getBlock(packedXYZ) != liquidBlockID)
            blockPaletteHandle.setBlock(packedXYZ, liquidBlockID);

        knownEmpty = false;
        uniformFill = false;
        opaqueInterior = false;

        blockPaletteHandle.setLiquidLevel(packedXYZ, WorldSetting.LIQUID_LEVEL_MAX);
        blockPaletteHandle.setLiquidPermanent(packedXYZ, true);
        blockPaletteHandle.setLiquidTidal(packedXYZ, false);
    }

    // Coverage \\

    // The single write path for coverage
    public void setCoverage(int packedXYZ, short coverage) {

        if (!CoverageUtility.isCovered(coverage)) {
            clearCoverage(packedXYZ);
            return;
        }

        ensurePopulated();
        coverageBlockPaletteHandle.setBlock(packedXYZ, coverage);
        covered = true;
    }

    private void clearCoverage(int packedXYZ) {

        if (!covered)
            return;

        coverageBlockPaletteHandle.setBlock(packedXYZ, WorldSetting.COVERAGE_NONE);
    }

    public short getCoverage(int packedXYZ) {

        if (!covered)
            return WorldSetting.COVERAGE_NONE;

        return coverageBlockPaletteHandle.getBlock(packedXYZ);
    }

    public boolean hasCoverage() {
        return covered;
    }

    // Melting \\

    public void beginMelting() {

        if (melting)
            return;

        if (meltDays == null)
            meltDays = new double[WorldSetting.MELT_PHASES];

        Arrays.fill(meltDays, 0.0);
        melting = true;
    }

    public boolean isMelting() {
        return melting;
    }

    public double getMeltDay(int phase) {
        return meltDays[phase];
    }

    public void setMeltDay(int phase, double day) {
        meltDays[phase] = day;
    }

    // Content \\

    public void setContent(int packedXYZ, short content) {

        if (!ContentUtility.isContained(content)) {
            clearContent(packedXYZ);
            return;
        }

        ensurePopulated();

        if (!contained)
            contentBlockPaletteHandle.constructor(
                    EngineSetting.CHUNK_SIZE, EngineSetting.BLOCK_PALETTE_THRESHOLD, ContentSetting.CONTENT_NONE,
                    blockManager.getStoragePool());

        contentBlockPaletteHandle.setBlock(packedXYZ, content);
        contained = true;
    }

    private void clearContent(int packedXYZ) {

        if (!contained)
            return;

        contentBlockPaletteHandle.setBlock(packedXYZ, ContentSetting.CONTENT_NONE);
    }

    public short getContent(int packedXYZ) {

        if (!contained)
            return ContentSetting.CONTENT_NONE;

        return contentBlockPaletteHandle.getBlock(packedXYZ);
    }

    // Liquid Activity \\

    public void activateLiquid(int packedXYZ) {

        if (!isLiquid(getBlock(packedXYZ)))
            return;

        ensurePopulated();
        blockPaletteHandle.activateLiquid(packedXYZ);
    }

    public void deactivateLiquid(int packedXYZ) {

        if (!populated)
            return;

        blockPaletteHandle.deactivateLiquid(packedXYZ);
    }

    public int collectActiveLiquid(int[] target) {

        if (!populated)
            return 0;

        return blockPaletteHandle.collectActiveLiquid(target);
    }

    private boolean isLiquid(short blockID) {
        return blockManager.getGeometryFromBlockID(blockID) == DynamicGeometryType.LIQUID;
    }

    // Accessible \\

    public BlockPaletteHandle getBiomePaletteHandle() {

        ensurePopulated();

        return biomeBlockPaletteHandle;
    }

    public BlockPaletteHandle getBlockPaletteHandle() {

        ensurePopulated();

        return blockPaletteHandle;
    }

    public BlockPaletteHandle getBlockRotationPaletteHandle() {

        ensurePopulated();

        return rotationBlockPaletteHandle;
    }

    public WorldItemPaletteHandle getWorldItemPaletteHandle() {
        return worldItemPaletteHandle;
    }

    public WorldSpawnPaletteHandle getWorldSpawnPaletteHandle() {
        return worldSpawnPaletteHandle;
    }

    public boolean hasWorldSpawns() {
        return worldSpawnPaletteHandle != null && !worldSpawnPaletteHandle.isEmpty();
    }

    public void addWorldSpawn(WorldSpawnStruct worldSpawnStruct) {

        if (worldSpawnPaletteHandle == null) {
            worldSpawnPaletteHandle = create(WorldSpawnPaletteHandle.class);
            worldSpawnPaletteHandle.constructor();
        }

        worldSpawnPaletteHandle.addSpawn(worldSpawnStruct);
    }

    public void clearWorldSpawns() {
        if (worldSpawnPaletteHandle != null)
            worldSpawnPaletteHandle.clear();
    }

    public short getBlock(int x, int y, int z) {
        return getBlock(Coordinate3Int.pack(x, y, z));
    }

    public short getBlock(int packedXYZ) {

        if (!populated)
            return uniformFill ? uniformBlockID : airBlockId;

        return blockPaletteHandle.getBlock(packedXYZ);
    }

    public boolean isAir(int packedXYZ) {
        return getBlock(packedXYZ) == airBlockId;
    }

    public int getSubBlockMask(int x, int y, int z) {
        return getSubBlockMask(Coordinate3Int.pack(x, y, z));
    }

    public int getSubBlockMask(int packedXYZ) {

        if (!populated)
            return GeometrySetting.SUB_BLOCK_MASK_FULL;

        return blockPaletteHandle.getSubBlockMask(packedXYZ);
    }

    public short getLiquidLevel(int x, int y, int z) {
        return getLiquidLevel(Coordinate3Int.pack(x, y, z));
    }

    public short getLiquidLevel(int packedXYZ) {

        if (!populated)
            return isUniformLiquid()
                    ? WorldSetting.LIQUID_LEVEL_MAX
                    : WorldSetting.LIQUID_LEVEL_EMPTY;

        return blockPaletteHandle.getLiquidLevel(packedXYZ);
    }

    public boolean isLiquidPermanent(int packedXYZ) {

        if (!populated)
            return isUniformLiquid();

        return blockPaletteHandle.isLiquidPermanent(packedXYZ);
    }

    public boolean isLiquidTidal(int packedXYZ) {

        if (!populated)
            return isUniformLiquid();

        return blockPaletteHandle.isLiquidTidal(packedXYZ);
    }

    private boolean isUniformLiquid() {
        return uniformFill && uniformDynamicGeometryType == DynamicGeometryType.LIQUID;
    }
}