package application.bootstrap.worldpipeline.macrostreammanager;

import java.util.Arrays;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroChunkInstance;
import application.bootstrap.worldpipeline.util.MacroTerrainUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

public class MacroRingBranch extends BranchPackage {

    /*
     * Resolves the macro tiles a grid wants and what each should be built as.
     * Tile offsets around the active macro tile are sorted by distance once.
     * The world is flat, so the ring reaches the grid's macro reach in every
     * direction and is rebuilt only when the active chunk moves; every
     * candidate is measured against the chunk grid's settled footprint and
     * that reach, a tile admitted only when it starts strictly inside it, so
     * a reach of zero admits none. The survivors, wrapped around the world,
     * become the grid's macro coordinates in near-to-far load order. A tile
     * is left out only when it lies wholly inside the settled footprint, so
     * the grid's streaming rim is always backed by macro terrain, and a
     * tile's target is its lattice resolution by distance.
     */

    // Settings
    private int macroChunkSize;
    private int chunkSize;
    private float tileSizeBlocks;

    // Candidates
    private long[] candidateOffsets;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.macroChunkSize = EngineSetting.MACRO_CHUNK_SIZE;
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.tileSizeBlocks = WorldSetting.MACRO_TILE_SIZE_BLOCKS;

        // Candidates
        this.candidateOffsets = buildCandidateOffsets();
    }

    // Candidates \\

    private long[] buildCandidateOffsets() {

        int reach = WorldSetting.MACRO_RING_REACH_TILES;
        int side = reach * EngineSetting.RADIUS_SIDES + 1;
        long[] sortScratch = new long[side * side];
        int count = 0;

        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                int index = (x + reach) * side + (z + reach);

                sortScratch[count++] = Coordinate2Long.pack(x * x + z * z, index);
            }
        }

        Arrays.sort(sortScratch, 0, count);

        long[] offsets = new long[count];

        for (int i = 0; i < count; i++) {
            int index = Coordinate2Long.unpackY(sortScratch[i]);

            offsets[i] = Coordinate2Long.pack(index / side - reach, index % side - reach);
        }

        return offsets;
    }

    // Ring \\

    public boolean updateRing(GridInstance gridInstance) {

        long activeChunkCoordinate = gridInstance.getActiveChunkCoordinate();

        if (activeChunkCoordinate == gridInstance.getMacroAnchorCoordinate())
            return gridInstance.takeMacroTreeModelChange();

        rebuildRing(gridInstance, activeChunkCoordinate);
        gridInstance.anchorMacroRing(activeChunkCoordinate);

        return true;
    }

    private void rebuildRing(GridInstance gridInstance, long activeChunkCoordinate) {

        WorldHandle worldHandle = gridInstance.getWorldHandle();

        validateWorldScale(worldHandle);

        int activeX = Coordinate2Long.unpackX(activeChunkCoordinate);
        int activeZ = Coordinate2Long.unpackY(activeChunkCoordinate);
        int baseX = Math.floorDiv(activeX, macroChunkSize) * macroChunkSize;
        int baseZ = Math.floorDiv(activeZ, macroChunkSize) * macroChunkSize;

        int renderDistance = gridInstance.getRenderDistance();
        int settledHalf = MacroTerrainUtility.resolveSettledHalf(renderDistance);
        float settledRadiusSq = MacroTerrainUtility.resolveSettledRadiusSq(renderDistance);
        float reachChunks = gridInstance.getMacroReachBlocks() / chunkSize;

        LongArrayList macroLoadOrder = gridInstance.getMacroLoadOrder();
        LongOpenHashSet macroCoordinates = gridInstance.getMacroCoordinates();

        macroLoadOrder.clear();
        macroCoordinates.clear();

        for (long offset : candidateOffsets) {

            int relativeX = baseX + Coordinate2Long.unpackX(offset) * macroChunkSize - activeX;
            int relativeZ = baseZ + Coordinate2Long.unpackY(offset) * macroChunkSize - activeZ;

            if (MacroTerrainUtility.isCoveredByChunkGrid(
                    relativeX, relativeZ, macroChunkSize, settledHalf, settledRadiusSq))
                continue;

            if (MacroTerrainUtility.nearestDistanceChunks(relativeX, relativeZ, macroChunkSize) >= reachChunks)
                continue;

            long macroCoordinate = WorldWrapUtility.wrapAroundWorld(
                    worldHandle,
                    Coordinate2Long.pack(activeX + relativeX, activeZ + relativeZ));

            if (macroCoordinates.add(macroCoordinate))
                macroLoadOrder.add(macroCoordinate);
        }
    }

    private void validateWorldScale(WorldHandle worldHandle) {

        int worldWidthChunks = worldHandle.getWorldScale().x / EngineSetting.CHUNK_SIZE;
        int worldHeightChunks = worldHandle.getWorldScale().y / EngineSetting.CHUNK_SIZE;

        if (worldWidthChunks % macroChunkSize != 0 || worldHeightChunks % macroChunkSize != 0)
            throwException("World \"" + worldHandle.getWorldName() + "\" spans " + worldWidthChunks + "x"
                    + worldHeightChunks + " chunks, which MACRO_CHUNK_SIZE (" + macroChunkSize
                    + ") does not divide — macro tiles would straddle the world's wrap seam.");
    }

    // Target \\

    void resolveTarget(GridInstance gridInstance, MacroChunkInstance macroChunkInstance) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                gridInstance.getWorldHandle(),
                gridInstance.getActiveChunkCoordinate(),
                macroChunkInstance.getCoordinate());

        int relativeX = Coordinate2Long.unpackX(delta);
        int relativeZ = Coordinate2Long.unpackY(delta);
        float nearestDistanceBlocks = MacroTerrainUtility.nearestDistanceChunks(
                relativeX, relativeZ, macroChunkSize) * chunkSize;

        float modelReachBlocks = gridInstance.getRenderRadius() * chunkSize + gridInstance.getTreeModelBlocks();

        macroChunkInstance.setTarget(
                MacroTerrainUtility.resolveCellsPerSide(nearestDistanceBlocks, tileSizeBlocks),
                nearestDistanceBlocks <= modelReachBlocks);
    }
}
