package application.bootstrap.worldpipeline.rivermanager;

import java.util.Arrays;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeRiverStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.river.RiverChangeStruct;
import application.bootstrap.worldpipeline.river.RiverNetworkStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import application.bootstrap.worldpipeline.util.WorldElevationUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.longs.LongHeapPriorityQueue;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class RiverNetworkBranch extends BranchPackage {

    /*
     * Async — builds and keeps each world's drainage. Every drainage cell
     * reads the biomes painted on its map pixels and the height layer under
     * them, shaped by the smooth macro fields at its heart and a gentle swell
     * that keeps even slopes from sheeting their water, and sheds its
     * biomes' runoff. A priority flood rises inland from the coast, so each
     * cell drains to the neighbour that reached it first, hollows fill to
     * their brim and every cell finds the sea; cells level with one another
     * are reached in an order drawn from a hash, so water crosses a flat
     * along branching paths rather than straight rays. Flow then gathers from
     * the highest cells down. A river's level is its cell's ground less its
     * biome's cut, lowered to the level of every river flowing into it so
     * water never climbs, and held at the highest tide or above. The first
     * network of a world is built on whichever thread first asks; a rebuild
     * after an edit runs in the background while the old network keeps
     * serving, and leaves behind the span of cells it changed. A globe drains
     * over whole cells of every cube face, each reading the globe's images
     * where its pixel-sized parts truly stand; a step past a face's edge folds
     * onto the cell it truly is, the direction back turned into that cell's
     * axes, and near a corner a diagonal that does not lead straight back is
     * never taken.
     */

    // Internal
    private BiomeManager biomeManager;
    private ThreadHandle rebuildThreadHandle;

    // Networks
    private volatile Object2ObjectOpenHashMap<WorldHandle, RiverNetworkStruct> worldHandle2Network;
    private volatile ObjectArrayList<RiverNetworkStruct> networks;

    // Rebuilds
    private ObjectOpenHashSet<WorldHandle> rebuildingWorlds;
    private ObjectOpenHashSet<WorldHandle> dirtyWorlds;
    private ObjectArrayList<RiverChangeStruct> pendingChanges;

    // Internal \\

    @Override
    protected void create() {

        // Networks
        this.worldHandle2Network = new Object2ObjectOpenHashMap<>();
        this.networks = new ObjectArrayList<>();

        // Rebuilds
        this.rebuildingWorlds = new ObjectOpenHashSet<>();
        this.dirtyWorlds = new ObjectOpenHashSet<>();
        this.pendingChanges = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.biomeManager = get(BiomeManager.class);
        this.rebuildThreadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);
    }

    // Build \\

    private RiverNetworkStruct build(WorldHandle worldHandle) {

        long startNanos = System.nanoTime();
        int biomeRevision = biomeManager.getRevision();

        Pixmap map = worldHandle.getWorld();
        int cellPixels = WorldSetting.RIVER_CELL_PIXELS;

        if (map.getWidth() % cellPixels != 0 || map.getHeight() % cellPixels != 0)
            throwException("World \"" + worldHandle.getWorldName() + "\" is " + map.getWidth() + " by "
                    + map.getHeight() + " pixels — rivers drain over cells of " + cellPixels
                    + " pixels a side, so both sides must divide by " + cellPixels + ".");

        boolean globe = worldHandle.isGlobe();
        int cellsPerFace = globe ? map.getHeight() / cellPixels : 0;
        int cellCountX = globe ? cellsPerFace : map.getWidth() / cellPixels;
        int cellCountZ = map.getHeight() / cellPixels;
        int cellCount = globe ? WorldSetting.GLOBE_FACE_COUNT * cellsPerFace * cellsPerFace : cellCountX * cellCountZ;
        double cellSizeBlocks = cellPixels * EngineSetting.CHUNKS_PER_PIXEL * (double) EngineSetting.CHUNK_SIZE;
        GlobeFrameStruct globeFrameStruct = new GlobeFrameStruct();

        int[] fillQuanta = new int[cellCount];
        float[] flow = new float[cellCount];
        short[] levelBlocks = new short[cellCount];
        byte[] downstream = new byte[cellCount];

        sampleCells(
                worldHandle, cellCountX, cellsPerFace, cellSizeBlocks, fillQuanta, flow, levelBlocks, downstream);

        int[] order = new int[cellCount];
        int orderCount = flood(
                worldHandle.getSeed(), cellCountX, cellCountZ, cellsPerFace, globeFrameStruct,
                fillQuanta, downstream, order);

        byte[] strength = gatherFlow(
                cellCountX, cellCountZ, cellsPerFace, globeFrameStruct, downstream, order, orderCount, flow);

        resolveLevels(
                cellCountX, cellCountZ, cellsPerFace, globeFrameStruct,
                fillQuanta, downstream, strength, order, orderCount, levelBlocks);

        RiverNetworkStruct riverNetworkStruct = new RiverNetworkStruct(
                worldHandle, biomeRevision, cellCountX, cellCountZ, cellsPerFace, cellSizeBlocks,
                downstream, strength, levelBlocks,
                resolveNear(cellCountX, cellCountZ, cellsPerFace, globeFrameStruct, downstream, strength));

        log("Rivers drained \"" + worldHandle.getWorldName() + "\": " + cellCountX + " x " + cellCountZ
                + " cells, " + countRivers(riverNetworkStruct) + " river cells, in "
                + (System.nanoTime() - startNanos) / EngineSetting.NANOS_PER_MILLI + " ms");

        return riverNetworkStruct;
    }

    private void sampleCells(
            WorldHandle worldHandle,
            int cellCountX,
            int cellsPerFace,
            double cellSizeBlocks,
            int[] fillQuanta,
            float[] flow,
            short[] levelBlocks,
            byte[] downstream) {

        long seed = worldHandle.getSeed();
        Pixmap heightLayer = worldHandle.getHeightLayer();
        SurfacePointStruct surfacePointStruct = new SurfacePointStruct();
        SurfacePointStruct partSurfacePointStruct = new SurfacePointStruct();
        int cellPixels = WorldSetting.RIVER_CELL_PIXELS;
        int pixelsPerCell = cellPixels * cellPixels;
        double blocksPerPixel = EngineSetting.CHUNKS_PER_PIXEL * (double) EngineSetting.CHUNK_SIZE;
        int faceTexels = worldHandle.getWorld().getHeight();

        for (int index = 0; index < downstream.length; index++) {

            int cellX = RiverNetworkStruct.toCellX(cellCountX, cellsPerFace, index);
            int cellZ = RiverNetworkStruct.toCellZ(cellCountX, cellsPerFace, index);
            double cornerX = cellX * cellSizeBlocks;
            double cornerZ = cellZ * cellSizeBlocks;

            surfacePointStruct.setCanonicalHome(worldHandle, cornerX + cellSizeBlocks * EngineSetting.HALF_DOUBLE,
                    cornerZ + cellSizeBlocks * EngineSetting.HALF_DOUBLE);
            surfacePointStruct.resolve(cornerX + cellSizeBlocks * EngineSetting.HALF_DOUBLE,
                    cornerZ + cellSizeBlocks * EngineSetting.HALF_DOUBLE);

            float continentalness = TerrainShapeUtility.sampleContinentalness(seed, surfacePointStruct);
            float erosion = TerrainShapeUtility.sampleErosion(seed, surfacePointStruct);
            float roughness = TerrainShapeUtility.sampleDrainageRoughness(seed, surfacePointStruct);

            int oceanPixels = 0;
            float heightSum = 0f;
            float runoffSum = 0f;
            int incisionSum = 0;

            for (int offsetZ = 0; offsetZ < cellPixels; offsetZ++) {
                for (int offsetX = 0; offsetX < cellPixels; offsetX++) {

                    int pixelX = cellX * cellPixels + offsetX;
                    int pixelZ = cellZ * cellPixels + offsetZ;

                    if (cellsPerFace != 0) {

                        double partX = cornerX + (offsetX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * blocksPerPixel;
                        double partZ = cornerZ + (offsetZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * blocksPerPixel;
                        GlobeTexelStruct globeTexelStruct = partSurfacePointStruct.getTexel();

                        partSurfacePointStruct.setCanonicalHome(worldHandle, partX, partZ);
                        partSurfacePointStruct.resolve(partX, partZ);
                        pixelX = globeTexelStruct.getFace() * faceTexels
                                + Math.max(0, Math.min(faceTexels - 1, (int) Math.floor(globeTexelStruct.getX())));
                        pixelZ = Math.max(0, Math.min(faceTexels - 1, (int) Math.floor(globeTexelStruct.getY())));
                    }

                    BiomeHandle biomeHandle = biomeManager.getPaintedBiome(worldHandle, pixelX, pixelZ);

                    if (biomeHandle.hasOceanWater()) {
                        oceanPixels++;
                        continue;
                    }

                    BiomeRiverStruct biomeRiverStruct = biomeHandle.getRiver();
                    float elevation = WorldElevationUtility.toElevation(
                            WorldElevationUtility.toLevel(heightLayer.getPixel(pixelX, pixelZ)));

                    heightSum += TerrainShapeUtility.computeDrainageHeightBlocks(
                            biomeHandle, continentalness, erosion, elevation);
                    runoffSum += biomeRiverStruct.getRunoff();
                    incisionSum += biomeRiverStruct.getIncisionBlocks();
                }
            }

            if (oceanPixels * EngineSetting.HALVES_PER_WHOLE > pixelsPerCell) {
                downstream[index] = WorldSetting.RIVER_NETWORK_DIRECTION_NONE;
                fillQuanta[index] = WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS
                        * WorldSetting.RIVER_FILL_QUANTA_PER_BLOCK;
                levelBlocks[index] = (short) WorldSetting.RIVER_LEVEL_NONE;
                continue;
            }

            int landPixels = pixelsPerCell - oceanPixels;
            float heightBlocks = heightSum / landPixels + roughness * WorldSetting.RIVER_ROUGHNESS_BLOCKS;

            downstream[index] = WorldSetting.RIVER_NETWORK_UNVISITED;
            fillQuanta[index] = Math.max(0, Math.round(heightBlocks * WorldSetting.RIVER_FILL_QUANTA_PER_BLOCK));
            flow[index] = runoffSum / landPixels;
            levelBlocks[index] = (short) ((int) Math.floor(heightBlocks) - incisionSum / landPixels);
        }
    }

    private int flood(
            long seed,
            int cellCountX,
            int cellCountZ,
            int cellsPerFace,
            GlobeFrameStruct globeFrameStruct,
            int[] fillQuanta,
            byte[] downstream,
            int[] order) {

        LongHeapPriorityQueue queue = new LongHeapPriorityQueue();
        int directions = RiverNetworkStruct.getDirectionCount();
        int lowestLand = EngineSetting.INDEX_NOT_FOUND;

        for (int index = 0; index < downstream.length; index++) {

            if (downstream[index] == WorldSetting.RIVER_NETWORK_UNVISITED) {

                if (lowestLand == EngineSetting.INDEX_NOT_FOUND || fillQuanta[index] < fillQuanta[lowestLand])
                    lowestLand = index;

                continue;
            }

            if (bordersLand(cellCountX, cellCountZ, cellsPerFace, globeFrameStruct, downstream, index))
                queue.enqueue(packEntry(seed, cellCountX, cellsPerFace, fillQuanta[index], index));
        }

        if (queue.isEmpty() && lowestLand != EngineSetting.INDEX_NOT_FOUND) {
            downstream[lowestLand] = WorldSetting.RIVER_NETWORK_DIRECTION_NONE;
            queue.enqueue(packEntry(seed, cellCountX, cellsPerFace, fillQuanta[lowestLand], lowestLand));
        }

        int orderCount = 0;

        while (!queue.isEmpty()) {

            long entry = queue.dequeueLong();
            int index = (int) entry;
            int quanta = fillQuanta[index];
            int cellX = RiverNetworkStruct.toCellX(cellCountX, cellsPerFace, index);
            int cellZ = RiverNetworkStruct.toCellZ(cellCountX, cellsPerFace, index);

            if (!isSeaSeed(downstream, index, lowestLand))
                order[orderCount++] = index;

            for (int direction = 0; direction < directions; direction++) {

                int neighbour = RiverNetworkStruct.toIndex(
                        cellCountX, cellCountZ, cellsPerFace,
                        cellX + RiverNetworkStruct.getDirectionX(direction),
                        cellZ + RiverNetworkStruct.getDirectionZ(direction),
                        globeFrameStruct);

                if (downstream[neighbour] != WorldSetting.RIVER_NETWORK_UNVISITED)
                    continue;

                int back = resolveBackDirection(
                        cellCountX, cellCountZ, cellsPerFace, globeFrameStruct, direction, neighbour, index);

                if (back == WorldSetting.RIVER_NETWORK_DIRECTION_NONE)
                    continue;

                downstream[neighbour] = (byte) back;
                fillQuanta[neighbour] = Math.max(fillQuanta[neighbour], quanta);
                queue.enqueue(packEntry(seed, cellCountX, cellsPerFace, fillQuanta[neighbour], neighbour));
            }
        }

        return orderCount;
    }

    private int resolveBackDirection(
            int cellCountX,
            int cellCountZ,
            int cellsPerFace,
            GlobeFrameStruct globeFrameStruct,
            int direction,
            int neighbour,
            int index) {

        int directions = RiverNetworkStruct.getDirectionCount();
        int turns = cellsPerFace == 0 ? 0 : globeFrameStruct.getTurns();
        int back = Math.floorMod(direction + directions / EngineSetting.HALVES_PER_WHOLE
                + turns * (directions / EngineSetting.QUARTERS_PER_TURN), directions);

        if (cellsPerFace == 0)
            return back;

        int returned = RiverNetworkStruct.toIndex(
                cellCountX, cellCountZ, cellsPerFace,
                RiverNetworkStruct.toCellX(cellCountX, cellsPerFace, neighbour)
                + RiverNetworkStruct.getDirectionX(back),
                RiverNetworkStruct.toCellZ(cellCountX, cellsPerFace, neighbour)
                + RiverNetworkStruct.getDirectionZ(back),
                globeFrameStruct);

        return returned == index ? back : WorldSetting.RIVER_NETWORK_DIRECTION_NONE;
    }

    private byte[] gatherFlow(
            int cellCountX,
            int cellCountZ,
            int cellsPerFace,
            GlobeFrameStruct globeFrameStruct,
            byte[] downstream,
            int[] order,
            int orderCount,
            float[] flow) {

        byte[] strength = new byte[downstream.length];
        float threshold = WorldSetting.RIVER_DISCHARGE_THRESHOLD;
        int maxStrength = EngineSetting.UNSIGNED_BYTE_MAX;

        for (int i = orderCount - 1; i >= 0; i--) {

            int index = order[i];
            int target = resolveDownstream(cellCountX, cellCountZ, cellsPerFace, globeFrameStruct, downstream, index);

            if (flow[index] >= threshold) {

                double doublings = Math.log(flow[index] / threshold) / Math.log(EngineSetting.HALVES_PER_WHOLE_DOUBLE);
                int steps = 1 + (int) Math.round(doublings * WorldSetting.RIVER_STRENGTH_STEPS_PER_DOUBLING);

                strength[index] = (byte) Math.min(maxStrength, steps);
            }

            if (target != EngineSetting.INDEX_NOT_FOUND)
                flow[target] += flow[index];
        }

        return strength;
    }

    private void resolveLevels(
            int cellCountX,
            int cellCountZ,
            int cellsPerFace,
            GlobeFrameStruct globeFrameStruct,
            int[] inflowLevels,
            byte[] downstream,
            byte[] strength,
            int[] order,
            int orderCount,
            short[] levelBlocks) {

        int capBlocks = OceanSetting.OCEAN_TIDE_BAND_MAX_Y;

        Arrays.fill(inflowLevels, Integer.MAX_VALUE);

        for (int i = orderCount - 1; i >= 0; i--) {

            int index = order[i];

            if (strength[index] == 0) {
                levelBlocks[index] = (short) WorldSetting.RIVER_LEVEL_NONE;
                continue;
            }

            int level = Math.max(capBlocks, Math.min(levelBlocks[index], inflowLevels[index]));
            int target = resolveDownstream(cellCountX, cellCountZ, cellsPerFace, globeFrameStruct, downstream, index);

            levelBlocks[index] = (short) level;

            if (target != EngineSetting.INDEX_NOT_FOUND)
                inflowLevels[target] = Math.min(inflowLevels[target], level);
        }
    }

    private long[] resolveNear(
            int cellCountX,
            int cellCountZ,
            int cellsPerFace,
            GlobeFrameStruct globeFrameStruct,
            byte[] downstream,
            byte[] strength) {

        long[] nearWords = new long[(downstream.length + Long.SIZE - 1) / Long.SIZE];
        int radius = WorldSetting.RIVER_NETWORK_NEAR_RADIUS_CELLS;

        for (int index = 0; index < downstream.length; index++) {

            if (strength[index] == 0 || downstream[index] == WorldSetting.RIVER_NETWORK_DIRECTION_NONE)
                continue;

            int cellX = RiverNetworkStruct.toCellX(cellCountX, cellsPerFace, index);
            int cellZ = RiverNetworkStruct.toCellZ(cellCountX, cellsPerFace, index);

            for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
                for (int offsetX = -radius; offsetX <= radius; offsetX++) {

                    int near = RiverNetworkStruct.toIndex(
                            cellCountX, cellCountZ, cellsPerFace, cellX + offsetX, cellZ + offsetZ, globeFrameStruct);
                    long bit = 1L << (near & EngineSetting.BIT_SET_BIT_MASK);

                    nearWords[near >>> EngineSetting.BIT_SET_WORD_SHIFT] |= bit;
                }
            }
        }

        return nearWords;
    }

    // Network \\

    // Any thread
    RiverNetworkStruct getNetwork(WorldHandle worldHandle) {

        RiverNetworkStruct riverNetworkStruct = worldHandle2Network.get(worldHandle);

        if (riverNetworkStruct != null)
            return riverNetworkStruct;

        synchronized (this) {

            riverNetworkStruct = worldHandle2Network.get(worldHandle);

            if (riverNetworkStruct == null) {
                riverNetworkStruct = build(worldHandle);
                publish(worldHandle, riverNetworkStruct);
            }

            return riverNetworkStruct;
        }
    }

    synchronized void requestRebuild(WorldHandle worldHandle) {

        if (!worldHandle2Network.containsKey(worldHandle))
            return;

        if (rebuildingWorlds.contains(worldHandle)) {
            dirtyWorlds.add(worldHandle);
            return;
        }

        rebuildingWorlds.add(worldHandle);
        executeAsync(rebuildThreadHandle, () -> rebuild(worldHandle));
    }

    synchronized void refreshStale() {

        int biomeRevision = biomeManager.getRevision();

        for (int i = 0; i < networks.size(); i++) {

            RiverNetworkStruct riverNetworkStruct = networks.get(i);

            if (riverNetworkStruct.getBiomeRevision() != biomeRevision
                    && !rebuildingWorlds.contains(riverNetworkStruct.getWorldHandle()))
                requestRebuild(riverNetworkStruct.getWorldHandle());
        }
    }

    synchronized RiverChangeStruct pollChange() {
        return pendingChanges.isEmpty() ? null : pendingChanges.remove(pendingChanges.size() - 1);
    }

    private void rebuild(WorldHandle worldHandle) {

        RiverNetworkStruct riverNetworkStruct = build(worldHandle);

        synchronized (this) {

            RiverNetworkStruct previousRiverNetworkStruct = worldHandle2Network.get(worldHandle);
            RiverChangeStruct riverChangeStruct = resolveChange(previousRiverNetworkStruct, riverNetworkStruct);

            publish(worldHandle, riverNetworkStruct);

            if (riverChangeStruct != null)
                pendingChanges.add(riverChangeStruct);

            rebuildingWorlds.remove(worldHandle);

            if (dirtyWorlds.remove(worldHandle)) {
                rebuildingWorlds.add(worldHandle);
                executeAsync(rebuildThreadHandle, () -> rebuild(worldHandle));
            }
        }
    }

    private void publish(WorldHandle worldHandle, RiverNetworkStruct riverNetworkStruct) {

        Object2ObjectOpenHashMap<WorldHandle, RiverNetworkStruct> next = new Object2ObjectOpenHashMap<>(
                worldHandle2Network);

        next.put(worldHandle, riverNetworkStruct);
        worldHandle2Network = next;
        networks = new ObjectArrayList<>(next.values());
    }

    // Change \\

    private RiverChangeStruct resolveChange(
            RiverNetworkStruct previousRiverNetworkStruct,
            RiverNetworkStruct nextRiverNetworkStruct) {

        if (previousRiverNetworkStruct == null)
            return null;

        GlobeFrameStruct globeFrameStruct = new GlobeFrameStruct();
        int minCellX = Integer.MAX_VALUE;
        int minCellZ = Integer.MAX_VALUE;
        int maxCellX = Integer.MIN_VALUE;
        int maxCellZ = Integer.MIN_VALUE;

        for (int index = 0; index < nextRiverNetworkStruct.getCellCount(); index++) {

            if (previousRiverNetworkStruct.getDownstreamIndex(index, globeFrameStruct)
                    == nextRiverNetworkStruct.getDownstreamIndex(index, globeFrameStruct)
                    && previousRiverNetworkStruct.getStrength(index) == nextRiverNetworkStruct.getStrength(index)
                    && previousRiverNetworkStruct.getLevelBlocks(index) == nextRiverNetworkStruct.getLevelBlocks(index))
                continue;

            int cellX = nextRiverNetworkStruct.getCellX(index);
            int cellZ = nextRiverNetworkStruct.getCellZ(index);

            minCellX = Math.min(minCellX, cellX);
            minCellZ = Math.min(minCellZ, cellZ);
            maxCellX = Math.max(maxCellX, cellX);
            maxCellZ = Math.max(maxCellZ, cellZ);
        }

        if (minCellX == Integer.MAX_VALUE)
            return null;

        int radius = WorldSetting.RIVER_NETWORK_NEAR_RADIUS_CELLS;

        return new RiverChangeStruct(
                nextRiverNetworkStruct.getWorldHandle(), minCellX - radius, minCellZ - radius, maxCellX + radius,
                maxCellZ + radius);
    }

    // Utility \\

    private int countRivers(RiverNetworkStruct riverNetworkStruct) {

        int count = 0;

        for (int index = 0; index < riverNetworkStruct.getCellCount(); index++)
            if (riverNetworkStruct.isRiver(index))
                count++;

        return count;
    }

    private boolean bordersLand(
            int cellCountX,
            int cellCountZ,
            int cellsPerFace,
            GlobeFrameStruct globeFrameStruct,
            byte[] downstream,
            int index) {

        int cellX = RiverNetworkStruct.toCellX(cellCountX, cellsPerFace, index);
        int cellZ = RiverNetworkStruct.toCellZ(cellCountX, cellsPerFace, index);

        for (int direction = 0; direction < RiverNetworkStruct.getDirectionCount(); direction++) {

            int neighbour = RiverNetworkStruct.toIndex(
                    cellCountX, cellCountZ, cellsPerFace,
                    cellX + RiverNetworkStruct.getDirectionX(direction),
                    cellZ + RiverNetworkStruct.getDirectionZ(direction),
                    globeFrameStruct);

            if (downstream[neighbour] == WorldSetting.RIVER_NETWORK_UNVISITED)
                return true;
        }

        return false;
    }

    private boolean isSeaSeed(byte[] downstream, int index, int lowestLand) {
        return downstream[index] == WorldSetting.RIVER_NETWORK_DIRECTION_NONE && index != lowestLand;
    }

    private int resolveDownstream(
            int cellCountX,
            int cellCountZ,
            int cellsPerFace,
            GlobeFrameStruct globeFrameStruct,
            byte[] downstream,
            int index) {

        int direction = downstream[index];

        if (direction == WorldSetting.RIVER_NETWORK_DIRECTION_NONE)
            return EngineSetting.INDEX_NOT_FOUND;

        return RiverNetworkStruct.toIndex(
                cellCountX, cellCountZ, cellsPerFace,
                RiverNetworkStruct.toCellX(cellCountX, cellsPerFace, index)
                + RiverNetworkStruct.getDirectionX(direction),
                RiverNetworkStruct.toCellZ(cellCountX, cellsPerFace, index)
                + RiverNetworkStruct.getDirectionZ(direction),
                globeFrameStruct);
    }

    private long packEntry(long seed, int cellCountX, int cellsPerFace, int quanta, int index) {

        long hash = BiomeFieldUtility.hashCell(seed ^ WorldSetting.RIVER_FLAT_SALT,
                RiverNetworkStruct.toCellX(cellCountX, cellsPerFace, index),
                RiverNetworkStruct.toCellZ(cellCountX, cellsPerFace, index));
        long tie = (long) (BiomeFieldUtility.hash01(hash) * (1 << WorldSetting.RIVER_FLAT_TIE_BITS));

        return ((long) quanta << (Integer.SIZE + WorldSetting.RIVER_FLAT_TIE_BITS)) | (tie << Integer.SIZE) | index;
    }
}
