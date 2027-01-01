package application.bootstrap.worldpipeline.biomemanager;

import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeSpotStruct;
import application.bootstrap.worldpipeline.biome.ProbableBiomeStruct;
import application.bootstrap.worldpipeline.biome.ProbablePatchStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.assets.image.Pixmap;
import engine.graphics.color.PackedColorUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BiomeManager extends ManagerPackage {

    /*
     * Owns the biome palette and the biome field, the continuous function giving each biome's share at any world
     * position. The world map is reconstructed through a kernel, warped where the world allows it, so painted borders
     * blend, probable biomes scatter as shaped patches or sit at the center of their parent's patches, chaining their
     * own probable biomes to any depth, and land meets ocean through its declared beach. Every biome's weight is also
     * credited to the ground it stands on, its own or, for a relative biome, that of the absolute biome above it, and a
     * biome holding still water relative to its host is scattered exclusively and tagged with the lake its chain
     * belongs to. A spot is the same field asked without the blending: the one painted biome and the one patch a place
     * lies in, for whatever is named rather than built. Biome IDs are assigned in registration order. Reads are
     * lock-free: registries are copy-on-write snapshots and each worker memoizes map colors in its own scratch. Biomes
     * can be rebuilt or retired live from an edited ARPG tree; the revision moves on every such change, so whatever
     * derives from the field knows to refresh.
     */

    // Palette
    private ConcurrentHashMap<String, BiomeHandle> biomeName2BiomeHandle;
    private Object2IntOpenHashMap<String> biomeName2BiomeID;
    private volatile ObjectArrayList<BiomeHandle> biomeID2BiomeHandle;
    private ConcurrentHashMap<String, String> variantName2ParentName;

    // Map Color Index
    private volatile ColorIndex colorIndex;

    // Internal
    private DynamicGeometryManager dynamicGeometryManager;
    private BiomeFieldAsyncContainer biomeFieldAsyncContainer;
    private BiomeRebuildBranch biomeRebuildBranch;

    // Revision
    private volatile int revision;

    private static final class ColorIndex {

        static final ColorIndex EMPTY = new ColorIndex(new int[0], new String[0]);

        final int[] colors;
        final String[] names;

        ColorIndex(int[] colors, String[] names) {

            this.colors = colors;
            this.names = names;
        }
    }

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.biomeName2BiomeHandle = new ConcurrentHashMap<>();
        this.biomeName2BiomeID = RegistryUtility.createNameIndex();
        this.biomeID2BiomeHandle = RegistryUtility.createPalette();
        this.variantName2ParentName = new ConcurrentHashMap<>();

        // Map Color Index
        this.colorIndex = ColorIndex.EMPTY;

        create(BiomeLoader.class);
        this.biomeFieldAsyncContainer = create(BiomeFieldAsyncContainer.class);
        this.biomeRebuildBranch = create(BiomeRebuildBranch.class);
    }

    @Override
    protected void get() {
        this.dynamicGeometryManager = get(DynamicGeometryManager.class);
    }

    @Override
    protected void awake() {
        dynamicGeometryManager.bindBiomeManager(this);
    }

    // Management \\

    synchronized short registerBiomeName(String biomeName) {

        int biomeID = biomeName2BiomeID.getInt(biomeName);

        if (biomeID != EngineSetting.REGISTRY_ID_NONE)
            return (short) biomeID;

        ObjectArrayList<BiomeHandle> nextID2BiomeHandle = new ObjectArrayList<>(biomeID2BiomeHandle);
        biomeID = RegistryUtility.registerID(
                biomeName2BiomeID, nextID2BiomeHandle, biomeName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
        biomeID2BiomeHandle = nextID2BiomeHandle;

        return (short) biomeID;
    }

    synchronized void addBiome(BiomeHandle biomeHandle) {

        ObjectArrayList<BiomeHandle> nextID2BiomeHandle = new ObjectArrayList<>(biomeID2BiomeHandle);
        nextID2BiomeHandle.set(biomeHandle.getBiomeID(), biomeHandle);

        biomeName2BiomeHandle.put(biomeHandle.getBiomeName(), biomeHandle);
        biomeID2BiomeHandle = nextID2BiomeHandle;

        for (ProbableBiomeStruct probableBiomeStruct : biomeHandle.getProbableBiomes())
            linkVariant(probableBiomeStruct.getBiomeName(), biomeHandle.getBiomeName());
    }

    private void linkVariant(String variantName, String parentName) {

        if (isChainedBeneath(parentName, variantName))
            throwException("Biome \"" + parentName + "\" lists \"" + variantName + "\" in \"probable_biomes\", "
                    + "but \"" + parentName + "\" is already chained beneath \"" + variantName
                    + "\" — a probable biome chain cannot loop back on itself.");

        String existingParentName = variantName2ParentName.putIfAbsent(variantName, parentName);

        if (existingParentName != null && !existingParentName.equals(parentName))
            throwException("Biome \"" + variantName + "\" is listed in \"probable_biomes\" by both \""
                    + existingParentName + "\" and \"" + parentName
                    + "\" — every variant belongs to exactly one parent biome.");
    }

    synchronized void registerMapColor(String biomeName, int mapColor) {

        ColorIndex current = colorIndex;
        int index = indexOfMapColor(current, biomeName);

        if (index != EngineSetting.INDEX_NOT_FOUND) {

            int[] colors = current.colors.clone();
            colors[index] = mapColor;
            colorIndex = new ColorIndex(colors, current.names);
            return;
        }

        int size = current.colors.length;
        int[] colors = Arrays.copyOf(current.colors, size + 1);
        String[] names = Arrays.copyOf(current.names, size + 1);

        colors[size] = mapColor;
        names[size] = biomeName;

        colorIndex = new ColorIndex(colors, names);
    }

    private synchronized void unregisterMapColor(String biomeName) {

        ColorIndex current = colorIndex;
        int index = indexOfMapColor(current, biomeName);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return;

        int size = current.colors.length - 1;
        int[] colors = new int[size];
        String[] names = new String[size];

        System.arraycopy(current.colors, 0, colors, 0, index);
        System.arraycopy(current.names, 0, names, 0, index);
        System.arraycopy(current.colors, index + 1, colors, index, size - index);
        System.arraycopy(current.names, index + 1, names, index, size - index);

        colorIndex = new ColorIndex(colors, names);
    }

    private int indexOfMapColor(ColorIndex index, String biomeName) {

        for (int i = 0; i < index.names.length; i++)
            if (index.names[i].equals(biomeName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public synchronized void rebuildBiome(String biomeName, ArpgObjectStruct biomeArpg) {

        BiomeHandle biomeHandle = biomeRebuildBranch.build(biomeName, biomeArpg);
        BiomeHandle previousBiomeHandle = biomeName2BiomeHandle.get(biomeName);

        if (previousBiomeHandle != null)
            for (ProbableBiomeStruct probableBiomeStruct : previousBiomeHandle.getProbableBiomes())
                variantName2ParentName.remove(probableBiomeStruct.getBiomeName(), biomeName);

        addBiome(biomeHandle);

        if (biomeHandle.hasMapColor())
            registerMapColor(biomeName, biomeHandle.getMapColor());
        else
            unregisterMapColor(biomeName);

        revision++;
    }

    public synchronized void retireBiome(String biomeName) {

        if (indexOfMapColor(colorIndex, biomeName) == EngineSetting.INDEX_NOT_FOUND)
            return;

        if (colorIndex.names.length == 1)
            throw new InternalException("Biome \"" + biomeName
                    + "\" is the last biome painted on the world map and cannot be retired.");

        unregisterMapColor(biomeName);
        revision++;
    }

    boolean isLastPaintedBiome(String biomeName) {

        ColorIndex index = colorIndex;

        return index.names.length == 1 && index.names[0].equals(biomeName);
    }

    String getVariantParentName(String variantName) {
        return variantName2ParentName.get(variantName);
    }

    boolean isChainedBeneath(String descendantName, String biomeName) {

        String currentName = descendantName;

        while (currentName != null) {

            if (currentName.equals(biomeName))
                return true;

            currentName = variantName2ParentName.get(currentName);
        }

        return false;
    }

    // On-Demand \\

    public void request(String biomeName) {
        ((BiomeLoader) internalLoader).request(biomeName);
    }

    // Biome Field \\

    // Any thread
    public void sampleBiomeField(
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            BiomeBlendStruct outBiomeBlendStruct) {

        BiomeFieldAsyncContainer scratch = biomeFieldAsyncContainer.getInstance();
        SurfacePointStruct surfacePointStruct = scratch.canonicalSurfacePointStruct;

        surfacePointStruct.setCanonicalHome(worldHandle, worldX, worldZ);
        sampleBiomeField(surfacePointStruct.resolve(worldX, worldZ), outBiomeBlendStruct);
    }

    // Any thread
    public void sampleBiomeField(SurfacePointStruct surfacePointStruct, BiomeBlendStruct outBiomeBlendStruct) {

        outBiomeBlendStruct.reset();

        BiomeFieldAsyncContainer scratch = biomeFieldAsyncContainer.getInstance();
        int mapBiomeCount = sampleMap(scratch, surfacePointStruct);

        for (int i = 0; i < mapBiomeCount; i++) {
            resolveChainLink(scratch, 0).resetRoot(scratch.mapBiomes[i]);
            accumulateChain(scratch, scratch.mapBiomes[i], scratch.mapBiomeWeights[i], 0, outBiomeBlendStruct);
        }

        outBiomeBlendStruct.normalize();
        resolveShoreBuffers(outBiomeBlendStruct);
    }

    private int sampleMap(BiomeFieldAsyncContainer scratch, SurfacePointStruct surfacePointStruct) {

        WorldHandle worldHandle = surfacePointStruct.getWorldHandle();
        Pixmap map = worldHandle.getWorld();
        long seed = worldHandle.getSeed();

        if (surfacePointStruct.isGlobe())
            sampleGlobeMap(scratch, surfacePointStruct, map, seed);
        else
            sampleTorusMap(scratch, surfacePointStruct, map, seed);

        scratch.probableSeed = seed ^ WorldSetting.BIOME_PROBABLE_SEED;

        return collectMapBiomes(scratch, map);
    }

    private void sampleTorusMap(
            BiomeFieldAsyncContainer scratch,
            SurfacePointStruct surfacePointStruct,
            Pixmap map,
            long seed) {

        WorldHandle worldHandle = surfacePointStruct.getWorldHandle();
        double blocksPerPixel = worldHandle.getBlocksPerPixel();
        double pixelX = surfacePointStruct.getX() / blocksPerPixel;
        double pixelZ = surfacePointStruct.getZ() / blocksPerPixel;

        double borderPixelX = pixelX;
        double borderPixelZ = pixelZ;

        if (worldHandle.hasWarpedBorders()) {

            borderPixelX += BiomeFieldUtility.computeBorderWarpOffset(
                    seed ^ WorldSetting.BIOME_BORDER_WARP_SEED, pixelX, pixelZ);

            borderPixelZ += BiomeFieldUtility.computeBorderWarpOffset(
                    seed ^ WorldSetting.BIOME_BORDER_WARP_SEED ^ EngineSetting.HASH_FINALIZER_MULTIPLIER_1,
                    pixelX, pixelZ);
        }

        BiomeFieldUtility.computeMapSamples(
                borderPixelX, borderPixelZ, map.getWidth(), map.getHeight(),
                scratch.mapPixelX, scratch.mapPixelZ, scratch.mapWeights);

        scratch.scatterLatticeStruct.setTorusQuery(
                surfacePointStruct.getX(), surfacePointStruct.getZ(), worldHandle.getWorldScale().x,
                worldHandle.getWorldScale().y);
    }

    private void sampleGlobeMap(
            BiomeFieldAsyncContainer scratch,
            SurfacePointStruct surfacePointStruct,
            Pixmap map,
            long seed) {

        WorldHandle worldHandle = surfacePointStruct.getWorldHandle();
        int faceTexels = map.getHeight();
        GlobeTexelStruct globeTexelStruct = surfacePointStruct.getTexel();

        if (worldHandle.hasWarpedBorders()) {

            Vector3Double warped = scratch.warpedDirection;

            BiomeFieldUtility.warpGlobeDirection(
                    seed ^ WorldSetting.BIOME_BORDER_WARP_SEED,
                    surfacePointStruct.getDirection(),
                    GlobeUtility.getRadiusBlocks(worldHandle) / worldHandle.getBlocksPerPixel(),
                    warped);
            GlobeUtility.locateTexel(warped.x, warped.y, warped.z, faceTexels, scratch.warpedGlobeTexelStruct);
            globeTexelStruct = scratch.warpedGlobeTexelStruct;
        }

        BiomeFieldUtility.computeGlobeMapSamples(
                globeTexelStruct, faceTexels, surfacePointStruct.getTexelScratch(),
                scratch.mapPixelX, scratch.mapPixelZ, scratch.mapWeights);

        scratch.scatterLatticeStruct.setGlobeQuery(
                GlobeUtility.getFaceBlocks(worldHandle), surfacePointStruct.getFace(), surfacePointStruct.getFaceU(),
                surfacePointStruct.getFaceV());
    }

    private int collectMapBiomes(BiomeFieldAsyncContainer scratch, Pixmap map) {

        int count = 0;

        for (int i = 0; i < WorldSetting.BIOME_MAP_SAMPLE_COUNT; i++) {

            float mapWeight = scratch.mapWeights[i];

            if (mapWeight <= 0f)
                continue;

            BiomeHandle mapBiomeHandle = getBiomeHandleForColor(
                    scratch,
                    map.getPixelRGB(scratch.mapPixelX[i], scratch.mapPixelZ[i]));

            int index = 0;

            while (index < count && scratch.mapBiomes[index] != mapBiomeHandle)
                index++;

            if (index == count) {
                scratch.mapBiomes[count] = mapBiomeHandle;
                scratch.mapBiomeWeights[count] = 0f;
                count++;
            }

            scratch.mapBiomeWeights[index] += mapWeight;
        }

        return count;
    }

    private void accumulateChain(
            BiomeFieldAsyncContainer scratch,
            BiomeHandle biomeHandle,
            float weight,
            int depth,
            BiomeBlendStruct outBiomeBlendStruct) {

        BiomeChainStruct linkBiomeChainStruct = scratch.chain.get(depth);
        ObjectArrayList<ProbableBiomeStruct> probableBiomes = biomeHandle.getProbableBiomes();
        float remaining = 1f;

        for (int i = 0; i < probableBiomes.size() && remaining > 0f; i++) {

            ProbableBiomeStruct probableBiomeStruct = probableBiomes.get(i);
            BiomeChainStruct childLinkBiomeChainStruct = resolveChainLink(scratch, depth + 1);

            BiomeHandle variantBiomeHandle = layVariant(
                    scratch, biomeHandle, probableBiomeStruct, linkBiomeChainStruct, childLinkBiomeChainStruct);

            if (variantBiomeHandle == null)
                continue;

            float share = remaining * childLinkBiomeChainStruct.probablePatchStruct.getCoverage();

            remaining -= share;

            accumulateChain(scratch, variantBiomeHandle, weight * share, depth + 1, outBiomeBlendStruct);
        }

        float ownWeight = weight * remaining;
        int index =
                outBiomeBlendStruct.accumulate(
                biomeHandle, ownWeight, linkBiomeChainStruct.probablePatchStruct.getCrest());

        outBiomeBlendStruct.accumulateBase(linkBiomeChainStruct.baseBiomeHandle, ownWeight);

        if (index != EngineSetting.INDEX_NOT_FOUND && linkBiomeChainStruct.lake && biomeHandle.hasRelativeStillWater())
            outBiomeBlendStruct.setLake(index, linkBiomeChainStruct.lakeHash, linkBiomeChainStruct.lakeCenterX,
                    linkBiomeChainStruct.lakeCenterZ, linkBiomeChainStruct.lakeOffsetBlocks);
    }

    private BiomeHandle layVariant(
            BiomeFieldAsyncContainer scratch,
            BiomeHandle biomeHandle,
            ProbableBiomeStruct probableBiomeStruct,
            BiomeChainStruct linkBiomeChainStruct,
            BiomeChainStruct childLinkBiomeChainStruct) {

        ProbablePatchStruct probablePatchStruct = childLinkBiomeChainStruct.probablePatchStruct;

        if (probableBiomeStruct.isCentered())
            BiomeFieldUtility.computeCenterCoverage(
                    probableBiomeStruct, linkBiomeChainStruct.probablePatchStruct, probablePatchStruct);
        else
            computeScatterCoverage(scratch, probableBiomeStruct, false, probablePatchStruct);

        if (probablePatchStruct.getCoverage() <= 0f)
            return null;

        BiomeHandle variantBiomeHandle = getBiomeHandleFromBiomeName(probableBiomeStruct.getBiomeName());

        if (!linkBiomeChainStruct.lake && variantBiomeHandle.hasRelativeStillWater()) {

            if (!probableBiomeStruct.isCentered())
                computeScatterCoverage(scratch, probableBiomeStruct, true, probablePatchStruct);

            if (probablePatchStruct.getCoverage() <= 0f)
                return null;

            if (!probablePatchStruct.hasPatch())
                throwException("Biome \"" + variantBiomeHandle.getBiomeName() + "\" holds still water relative to "
                        + "its host, but \"" + biomeHandle.getBiomeName() + "\" lists it to cover more than "
                        + WorldSetting.BIOME_PROBABLE_INVERTED_COVERAGE + " of what its earlier entries leave, "
                        + "which makes it the ground with pockets rather than patches — a lake reads its level "
                        + "at the heart of its patch, so lower its chance or chain it beneath a lake of its own.");
        }

        childLinkBiomeChainStruct.linkBeneath(linkBiomeChainStruct, variantBiomeHandle);

        return variantBiomeHandle;
    }

    private void computeScatterCoverage(
            BiomeFieldAsyncContainer scratch,
            ProbableBiomeStruct probableBiomeStruct,
            boolean exclusive,
            ProbablePatchStruct outProbablePatchStruct) {
        BiomeFieldUtility.computeScatterCoverage(
                scratch.probableSeed, probableBiomeStruct, scratch.scatterLatticeStruct, exclusive,
                outProbablePatchStruct);
    }

    private BiomeChainStruct resolveChainLink(BiomeFieldAsyncContainer scratch, int depth) {

        ObjectArrayList<BiomeChainStruct> chain = scratch.chain;

        while (chain.size() <= depth)
            chain.add(new BiomeChainStruct());

        return chain.get(depth);
    }

    private void resolveShoreBuffers(BiomeBlendStruct biomeBlendStruct) {

        float oceanWeight = biomeBlendStruct.getOceanWeight();

        if (oceanWeight <= 0f || oceanWeight >= 1f)
            return;

        float fraction = BiomeFieldUtility.computeShoreBufferFraction(oceanWeight);
        int count = biomeBlendStruct.getCount();

        for (int i = 0; i < count; i++) {

            BiomeHandle biomeHandle = biomeBlendStruct.getBiome(i);

            if (biomeHandle.hasOceanWater() || !biomeHandle.hasBeachBiome())
                continue;

            biomeBlendStruct.convertToBuffer(i, getBiomeHandleFromBiomeName(biomeHandle.getBeachBiomeName()), fraction);
        }

        int baseCount = biomeBlendStruct.getBaseCount();

        for (int i = 0; i < baseCount; i++) {

            BiomeHandle baseBiomeHandle = biomeBlendStruct.getBaseBiome(i);

            if (baseBiomeHandle.hasOceanWater() || !baseBiomeHandle.hasBeachBiome())
                continue;

            biomeBlendStruct.convertBaseToBuffer(i, getBiomeHandleFromBiomeName(baseBiomeHandle.getBeachBiomeName()),
                    fraction);
        }

        biomeBlendStruct.normalize();
    }

    // Biome Spot \\

    // Any thread
    public void sampleBiomeSpot(SurfacePointStruct surfacePointStruct, BiomeSpotStruct outBiomeSpotStruct) {

        BiomeFieldAsyncContainer scratch = biomeFieldAsyncContainer.getInstance();
        int mapBiomeCount = sampleMap(scratch, surfacePointStruct);
        int strongest = 0;

        for (int i = 1; i < mapBiomeCount; i++)
            if (scratch.mapBiomeWeights[i] > scratch.mapBiomeWeights[strongest])
                strongest = i;

        BiomeHandle mapBiomeHandle = scratch.mapBiomes[strongest];

        resolveSpotPixel(scratch, surfacePointStruct.getWorldHandle(), mapBiomeHandle, outBiomeSpotStruct);
        resolveChainLink(scratch, 0).resetRoot(mapBiomeHandle);
        resolveSpotPatch(scratch, mapBiomeHandle, outBiomeSpotStruct);
    }

    private void resolveSpotPixel(
            BiomeFieldAsyncContainer scratch,
            WorldHandle worldHandle,
            BiomeHandle mapBiomeHandle,
            BiomeSpotStruct outBiomeSpotStruct) {

        int nearest = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < WorldSetting.BIOME_MAP_SAMPLE_COUNT; i++)
            if ((nearest == EngineSetting.INDEX_NOT_FOUND || scratch.mapWeights[i] > scratch.mapWeights[nearest])
                    && getPaintedBiome(worldHandle, scratch.mapPixelX[i], scratch.mapPixelZ[i]) == mapBiomeHandle)
                nearest = i;

        outBiomeSpotStruct.setMap(mapBiomeHandle, scratch.mapPixelX[nearest], scratch.mapPixelZ[nearest]);
    }

    private void resolveSpotPatch(
            BiomeFieldAsyncContainer scratch,
            BiomeHandle mapBiomeHandle,
            BiomeSpotStruct outBiomeSpotStruct) {

        BiomeHandle biomeHandle = mapBiomeHandle;

        for (int depth = 0; biomeHandle != null; depth++) {

            biomeHandle = resolveFillingVariant(scratch, biomeHandle, depth);

            if (biomeHandle == null || !biomeHandle.hasPlaceNaming())
                continue;

            ProbablePatchStruct probablePatchStruct = scratch.chain.get(depth + 1).probablePatchStruct;

            if (probablePatchStruct.hasPatch())
                outBiomeSpotStruct.setPatch(biomeHandle, probablePatchStruct.getPatchHash());
        }
    }

    private BiomeHandle resolveFillingVariant(BiomeFieldAsyncContainer scratch, BiomeHandle biomeHandle, int depth) {

        ObjectArrayList<ProbableBiomeStruct> probableBiomes = biomeHandle.getProbableBiomes();
        float remaining = 1f;

        for (int i = 0; i < probableBiomes.size() && remaining > EngineSetting.HALF; i++) {

            BiomeChainStruct childLinkBiomeChainStruct = resolveChainLink(scratch, depth + 1);
            BiomeHandle variantBiomeHandle = layVariant(
                    scratch, biomeHandle, probableBiomes.get(i), scratch.chain.get(depth), childLinkBiomeChainStruct);

            if (variantBiomeHandle == null)
                continue;

            float share = remaining * childLinkBiomeChainStruct.probablePatchStruct.getCoverage();

            if (share > EngineSetting.HALF)
                return variantBiomeHandle;

            remaining -= share;
        }

        return null;
    }

    // World Map Resolution \\

    public BiomeHandle getBiome(WorldHandle worldHandle, long chunkCoordinate) {

        int chunkX = Coordinate2Long.unpackX(chunkCoordinate);
        int chunkZ = Coordinate2Long.unpackY(chunkCoordinate);

        BiomeFieldAsyncContainer scratch = biomeFieldAsyncContainer.getInstance();

        double centerWorldX = (double) chunkX * EngineSetting.CHUNK_SIZE
                + EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE;
        double centerWorldZ = (double) chunkZ * EngineSetting.CHUNK_SIZE
                + EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE;

        sampleBiomeField(worldHandle, centerWorldX, centerWorldZ, scratch.queryBiomeBlendStruct);

        return scratch.queryBiomeBlendStruct.getDominantBiome();
    }

    public BiomeHandle getPaintedBiome(WorldHandle worldHandle, int pixelX, int pixelZ) {

        Pixmap map = worldHandle.getWorld();

        return getBiomeHandleForColor(
                biomeFieldAsyncContainer.getInstance(),
                map.getPixelRGB(Math.floorMod(pixelX, map.getWidth()), Math.floorMod(pixelZ, map.getHeight())));
    }

    private BiomeHandle getBiomeHandleForColor(BiomeFieldAsyncContainer scratch, int color) {

        ColorIndex index = colorIndex;

        if (scratch.colorIndexStamp != index) {
            scratch.color2BiomeHandle.clear();
            scratch.colorIndexStamp = index;
        }

        BiomeHandle biomeHandle = scratch.color2BiomeHandle.get(color);

        if (biomeHandle == null) {
            biomeHandle = getBiomeHandleFromBiomeName(getNearestBiomeNameForColor(index, color));
            scratch.color2BiomeHandle.put(color, biomeHandle);
        }

        return biomeHandle;
    }

    private String getNearestBiomeNameForColor(ColorIndex index, int color) {

        if (index.colors.length == 0)
            throwException(
                    "No biomes define a \"map_color\" — world generation cannot resolve a biome from the world map.");

        int targetR = PackedColorUtility.red(color);
        int targetG = PackedColorUtility.green(color);
        int targetB = PackedColorUtility.blue(color);

        String nearestName = null;
        int nearestDistanceSq = Integer.MAX_VALUE;

        for (int i = 0; i < index.colors.length; i++) {

            int candidate = index.colors[i];
            int dr = PackedColorUtility.red(candidate) - targetR;
            int dg = PackedColorUtility.green(candidate) - targetG;
            int db = PackedColorUtility.blue(candidate) - targetB;
            int distanceSq = dr * dr + dg * dg + db * db;

            if (distanceSq < nearestDistanceSq) {
                nearestDistanceSq = distanceSq;
                nearestName = index.names[i];
            }
        }

        return nearestName;
    }

    // Accessible \\

    public int getRevision() {
        return revision;
    }

    public void collectPaintedBiomes(ObjectArrayList<String> outNames, IntArrayList outColors) {

        ColorIndex index = colorIndex;

        outNames.clear();
        outColors.clear();

        for (int i = 0; i < index.names.length; i++) {
            outNames.add(index.names[i]);
            outColors.add(index.colors[i]);
        }
    }

    // Every registered biome copied out

    public boolean hasBiome(String biomeName) {
        return biomeName2BiomeHandle.containsKey(biomeName);
    }

    public BiomeHandle getBiomeHandleFromBiomeName(String biomeName) {

        BiomeHandle biomeHandle = biomeName2BiomeHandle.get(biomeName);

        if (biomeHandle == null) {
            request(biomeName);
            biomeHandle = biomeName2BiomeHandle.get(biomeName);
        }

        if (biomeHandle == null)
            throwException("Biome \"" + biomeName + "\" was not registered after its on-demand load completed — "
                    + "the loaded file must declare a different biome name than the one requested. "
                    + "Check for a resource-name/path mismatch between the biome directory and its declared name.");

        return biomeHandle;
    }

    public String getDisplayName(BiomeHandle biomeHandle) {

        if (biomeHandle.hasDisplayName())
            return biomeHandle.getDisplayName();

        String parentName = variantName2ParentName.get(biomeHandle.getBiomeName());

        if (parentName == null)
            throwException("Biome \"" + biomeHandle.getBiomeName() + "\" declares no \"display_name\" and no "
                    + "registered biome lists it in \"probable_biomes\" — "
                    + "an unnamed biome must be a linked variant.");

        return getDisplayName(getBiomeHandleFromBiomeName(parentName));
    }

    public int getMapColor(BiomeHandle biomeHandle) {

        if (biomeHandle.hasMapColor())
            return biomeHandle.getMapColor();

        String parentName = variantName2ParentName.get(biomeHandle.getBiomeName());

        if (parentName == null)
            return WorldSetting.BIOME_MAP_COLOR_UNDEFINED;

        return getMapColor(getBiomeHandleFromBiomeName(parentName));
    }

    public short getBiomeIDFromBiomeName(String biomeName) {
        return getBiomeHandleFromBiomeName(biomeName).getBiomeID();
    }

    public BiomeHandle getBiomeHandleFromBiomeID(short biomeID) {

        if (biomeID == EngineSetting.REGISTRY_RESERVED_ID)
            throwException("Biome ID 0 was queried — this is the reserved \"not yet generated\" sentinel a "
                    + "subchunk's biome palette holds until world generation actually runs on it. The caller "
                    + "read biome data before ChunkData.GENERATION_DATA was set for this chunk.");

        BiomeHandle biomeHandle = RegistryUtility.getHandle(biomeID2BiomeHandle, biomeID);

        if (biomeHandle == null)
            throwException("No handle registered for biome ID: " + biomeID);

        return biomeHandle;
    }
}
