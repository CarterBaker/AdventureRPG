package application.bootstrap.oceanpipeline.exposuremanager;

import java.util.Arrays;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.oceanpipeline.exposure.ExposureInstance;
import application.bootstrap.oceanpipeline.util.OceanWaveUtility;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

public class ExposureManager extends ManagerPackage {

    /*
     * Owns how exposed every body of water is, the measure that keeps a pond
     * glassy while the open sea builds whitecaps. The world is cut into
     * fixed cells, each probed once for its share of open water and cached,
     * nearest the grid first under a per-frame budget. A cell's exposure is
     * the open-water share across the cells around it, so a small pond, a
     * sheltered bay and the open ocean each read as the size of water they
     * are, shaped by OceanWaveUtility.resolveExposure() and eased into every
     * grid's ExposureInstance. Runs in LATE_UPDATE, once the grid's reference
     * chunk is final, since every window is placed relative to it. On a torus
     * a cell is the world's own, wrapped; on a globe it is the face cell
     * under the window cell's centre, read through the grid's chart, so the
     * cache is shared by every grid however its chart lies.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private ExposureProbeBranch exposureProbeBranch;

    // Palette
    private WorldHandle cacheWorldHandle;
    private Long2ByteOpenHashMap cellKey2OpenCount;

    // Window
    private int[] windowProbeOrder;
    private float[] fractionScratch;
    private GlobeFrameStruct globeFrameStruct;

    // Eviction
    private LongOpenHashSet keptKeys;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.cellKey2OpenCount = new Long2ByteOpenHashMap();
        this.cellKey2OpenCount.defaultReturnValue(OceanSetting.OCEAN_EXPOSURE_UNKNOWN);

        // Window
        int span = OceanSetting.OCEAN_EXPOSURE_WINDOW_SPAN;

        this.windowProbeOrder = buildProbeOrder();
        this.fractionScratch = new float[span * span];
        this.globeFrameStruct = new GlobeFrameStruct();

        // Eviction
        this.keptKeys = new LongOpenHashSet();

        this.exposureProbeBranch = create(ExposureProbeBranch.class);
    }

    @Override
    protected void get() {
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // On-Demand \\

    public float sampleExposure(GridInstance gridInstance, float relativeX, float relativeZ) {
        return gridInstance.getExposureInstance().sample(relativeX, relativeZ);
    }

    // Update \\

    @Override
    protected void lateUpdate() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();
        int budget = OceanSetting.OCEAN_EXPOSURE_PROBE_CELLS_PER_FRAME;
        float response = Math.min(1f, internal.getDeltaTime() * OceanSetting.OCEAN_EXPOSURE_RESPONSE_PER_SECOND);

        for (int i = 0; i < size; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];

            resolveCacheWorld(gridInstance.getWorldHandle());
            placeWindow(gridInstance);
            resolveWindowKeys(gridInstance);
            budget = probeWindow(gridInstance, budget);
            resolveExposure(gridInstance, response);
        }

        if (cellKey2OpenCount.size() > OceanSetting.OCEAN_EXPOSURE_CACHE_MAX_CELLS)
            evictDistantCells(grids);
    }

    private void resolveCacheWorld(WorldHandle worldHandle) {

        if (worldHandle == cacheWorldHandle)
            return;

        cellKey2OpenCount.clear();
        cacheWorldHandle = worldHandle;
    }

    // Window \\

    private void placeWindow(GridInstance gridInstance) {

        long reference = gridInstance.getActiveChunkCoordinate();
        int cellBlocks = OceanSetting.OCEAN_EXPOSURE_CELL_BLOCKS;
        int halfGrid = OceanSetting.OCEAN_EXPOSURE_HALF_GRID_SIZE;
        int halfChunk = EngineSetting.HALF_CHUNK_SIZE;

        int referenceX = Coordinate2Long.unpackX(reference) * EngineSetting.CHUNK_SIZE;
        int referenceZ = Coordinate2Long.unpackY(reference) * EngineSetting.CHUNK_SIZE;
        int originCellX = Math.floorDiv(referenceX + halfChunk, cellBlocks) - halfGrid;
        int originCellZ = Math.floorDiv(referenceZ + halfChunk, cellBlocks) - halfGrid;

        gridInstance.getExposureInstance().placeWindow(
                originCellX,
                originCellZ,
                originCellX * cellBlocks - referenceX,
                originCellZ * cellBlocks - referenceZ);
    }

    private int probeWindow(GridInstance gridInstance, int budget) {

        long[] cellKeys = gridInstance.getExposureInstance().getCellKeys();
        WorldHandle worldHandle = gridInstance.getWorldHandle();
        int size = OceanSetting.OCEAN_EXPOSURE_GRID_SIZE;
        int radius = OceanSetting.OCEAN_EXPOSURE_BLUR_RADIUS_CELLS;
        int span = OceanSetting.OCEAN_EXPOSURE_WINDOW_SPAN;

        for (int i = 0; i < windowProbeOrder.length; i++) {

            int index = windowProbeOrder[i];
            long cellKey = cellKeys[(index / size + radius) * span + index % size + radius];

            if (cellKey2OpenCount.get(cellKey) != OceanSetting.OCEAN_EXPOSURE_UNKNOWN)
                continue;

            if (budget <= 0)
                return 0;

            cellKey2OpenCount.put(cellKey, exposureProbeBranch.probeOpenWater(
                    worldHandle, Coordinate2Long.unpackX(cellKey), Coordinate2Long.unpackY(cellKey)));
            budget--;
        }

        return budget;
    }

    // Exposure \\

    private void resolveExposure(GridInstance gridInstance, float response) {

        ExposureInstance exposureInstance = gridInstance.getExposureInstance();
        int size = OceanSetting.OCEAN_EXPOSURE_GRID_SIZE;
        int radius = OceanSetting.OCEAN_EXPOSURE_BLUR_RADIUS_CELLS;
        int span = OceanSetting.OCEAN_EXPOSURE_WINDOW_SPAN;

        gatherFractions(gridInstance, exposureInstance, span, radius);

        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {

                float fractionSum = 0f;
                int knownCount = 0;

                for (int offsetZ = 0; offsetZ <= OceanSetting.OCEAN_EXPOSURE_BLUR_DIAMETER_CELLS; offsetZ++) {
                    for (int offsetX = 0; offsetX <= OceanSetting.OCEAN_EXPOSURE_BLUR_DIAMETER_CELLS; offsetX++) {

                        float fraction = fractionScratch[(z + offsetZ) * span + (x + offsetX)];

                        if (fraction < 0f)
                            continue;

                        fractionSum += fraction;
                        knownCount++;
                    }
                }

                if (knownCount == 0)
                    continue;

                exposureInstance.easeToward(
                        z * size + x,
                        OceanWaveUtility.resolveExposure(fractionSum / knownCount),
                        response);
            }
        }
    }

    private void gatherFractions(GridInstance gridInstance, ExposureInstance exposureInstance, int span, int radius) {

        long[] cellKeys = exposureInstance.getCellKeys();
        float probeCount = OceanSetting.OCEAN_EXPOSURE_PROBES_PER_AXIS * OceanSetting.OCEAN_EXPOSURE_PROBES_PER_AXIS;

        for (int z = 0; z < span; z++) {
            for (int x = 0; x < span; x++) {

                byte openCount = cellKey2OpenCount.get(cellKeys[z * span + x]);

                fractionScratch[z * span + x] = openCount == OceanSetting.OCEAN_EXPOSURE_UNKNOWN
                        ? -1f
                        : openCount / probeCount;
            }
        }
    }

    // Cache \\

    private void evictDistantCells(ObjectArrayList<GridInstance> grids) {

        keptKeys.clear();

        for (int i = 0; i < grids.size(); i++) {

            long[] cellKeys = grids.get(i).getExposureInstance().getCellKeys();

            for (int k = 0; k < cellKeys.length; k++)
                keptKeys.add(cellKeys[k]);
        }

        ObjectIterator<Long2ByteMap.Entry> iterator = cellKey2OpenCount.long2ByteEntrySet().fastIterator();

        while (iterator.hasNext())
            if (!keptKeys.contains(iterator.next().getLongKey()))
                iterator.remove();
    }

    // Keys \\

    private void resolveWindowKeys(GridInstance gridInstance) {

        ExposureInstance exposureInstance = gridInstance.getExposureInstance();
        long reference = gridInstance.getActiveChunkCoordinate();

        if (exposureInstance.isKeysCurrent(reference))
            return;

        long[] cellKeys = exposureInstance.getCellKeys();
        int radius = OceanSetting.OCEAN_EXPOSURE_BLUR_RADIUS_CELLS;
        int span = OceanSetting.OCEAN_EXPOSURE_WINDOW_SPAN;

        for (int z = 0; z < span; z++)
            for (int x = 0; x < span; x++)
                cellKeys[z * span + x] = resolveCellKey(
                        gridInstance, exposureInstance.getOriginCellX() + x - radius,
                        exposureInstance.getOriginCellZ() + z - radius);

        exposureInstance.markKeys(reference);
    }

    private long resolveCellKey(GridInstance gridInstance, int cellX, int cellZ) {

        WorldHandle worldHandle = gridInstance.getWorldHandle();

        if (!worldHandle.isGlobe())
            return Coordinate2Long.pack(wrapCellX(worldHandle, cellX), wrapCellZ(worldHandle, cellZ));

        int cellBlocks = OceanSetting.OCEAN_EXPOSURE_CELL_BLOCKS;
        int chunkSize = EngineSetting.CHUNK_SIZE;

        gridInstance.resolveFrame(
                Coordinate2Long.pack(
                        Math.floorDiv(cellX * cellBlocks + OceanSetting.OCEAN_EXPOSURE_HALF_CELL_BLOCKS, chunkSize),
                        Math.floorDiv(cellZ * cellBlocks + OceanSetting.OCEAN_EXPOSURE_HALF_CELL_BLOCKS, chunkSize)),
                globeFrameStruct);

        long canonical = globeFrameStruct.getCanonicalCoordinate();

        return Coordinate2Long.pack(
                Math.floorDiv(Coordinate2Long.unpackX(canonical) * chunkSize + EngineSetting.HALF_CHUNK_SIZE,
                cellBlocks),
                Math.floorDiv(Coordinate2Long.unpackY(canonical) * chunkSize + EngineSetting.HALF_CHUNK_SIZE,
                cellBlocks));
    }

    // Grid Factory \\

    public ExposureInstance createExposureInstance() {

        ExposureInstance exposureInstance = create(ExposureInstance.class);

        exposureInstance.constructor();

        return exposureInstance;
    }

    // Utility \\

    private int[] buildProbeOrder() {

        int size = OceanSetting.OCEAN_EXPOSURE_GRID_SIZE;
        float center = OceanSetting.OCEAN_EXPOSURE_GRID_CENTER;
        long[] keyed = new long[size * size];

        for (int index = 0; index < keyed.length; index++) {

            float dx = index % size - center;
            float dz = index / size - center;

            keyed[index] = Coordinate2Long.pack(Float.floatToRawIntBits(dx * dx + dz * dz), index);
        }

        Arrays.sort(keyed);

        int[] order = new int[keyed.length];

        for (int i = 0; i < keyed.length; i++)
            order[i] = (int) (keyed[i] & OceanSetting.OCEAN_NOISE_UINT_MASK);

        return order;
    }

    private int wrapCellX(WorldHandle worldHandle, int cellX) {
        return Math.floorMod(cellX, getWorldCellsX(worldHandle));
    }

    private int wrapCellZ(WorldHandle worldHandle, int cellZ) {
        return Math.floorMod(cellZ, getWorldCellsZ(worldHandle));
    }

    private int getWorldCellsX(WorldHandle worldHandle) {
        return Math.max(1, worldHandle.getWorldScale().x / OceanSetting.OCEAN_EXPOSURE_CELL_BLOCKS);
    }

    private int getWorldCellsZ(WorldHandle worldHandle) {
        return Math.max(1, worldHandle.getWorldScale().y / OceanSetting.OCEAN_EXPOSURE_CELL_BLOCKS);
    }
}
