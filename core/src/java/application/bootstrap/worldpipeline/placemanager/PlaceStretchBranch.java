package application.bootstrap.worldpipeline.placemanager;

import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeSpotStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.place.PlaceStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.longs.LongArrayList;

class PlaceStretchBranch extends BranchPackage {

    /*
     * Any thread — names the stretch of painted biome a spot lies in. A biome that names no places is one place
     * wherever it is painted, called as the biome is. A stretch no larger than a place is one place, known by its first
     * pixel, and a larger one is divided among hearts of its own biome, land into places of about a day's walk and
     * water into whole seas. Counting a stretch out touches each of its pixels once and remembers the answer for all of
     * them, so the pixels beside a spot cost nothing when it is their turn.
     */

    // Internal
    private BiomeManager biomeManager;
    private NamingManager namingManager;
    private PlaceCacheBranch placeCacheBranch;
    private PlaceHeartBranch placeHeartBranch;
    private PlaceSpreadBranch placeSpreadBranch;
    private PlaceOceanBranch placeOceanBranch;

    // Divided
    private PlaceStruct dividedPlaceStruct;

    // Internal \\

    @Override
    protected void create() {
        this.dividedPlaceStruct = new PlaceStruct(0L, WorldSetting.PLACE_UNNAMED);
    }

    @Override
    protected void get() {

        this.biomeManager = get(BiomeManager.class);
        this.namingManager = get(NamingManager.class);
        this.placeCacheBranch = get(PlaceCacheBranch.class);
        this.placeHeartBranch = get(PlaceHeartBranch.class);
        this.placeSpreadBranch = get(PlaceSpreadBranch.class);
        this.placeOceanBranch = get(PlaceOceanBranch.class);
    }

    // Stretch \\

    PlaceStruct resolveStretch(PlaceAsyncContainer placeAsyncContainer, WorldHandle worldHandle) {

        BiomeSpotStruct biomeSpotStruct = placeAsyncContainer.biomeSpotStruct;
        long pixel = Coordinate2Long.pack(biomeSpotStruct.getMapPixelX(), biomeSpotStruct.getMapPixelZ());
        long pixelKey = toPixelKey(worldHandle, pixel);
        PlaceStruct placeStruct = placeCacheBranch.find(pixelKey);

        if (placeStruct != null && placeStruct != dividedPlaceStruct)
            return placeStruct;

        BiomeHandle biomeHandle = biomeSpotStruct.getMapBiome();
        long biomeSeed = RandomUtility.mix64(worldHandle.getSeed() ^ WorldSetting.PLACE_STRETCH_SALT
                ^ RegistryUtility.toNameSeed(biomeHandle.getBiomeName()));

        if (!biomeHandle.hasPlaceNaming())
            placeStruct = new PlaceStruct(
                    biomeSeed, biomeManager.getDisplayName(biomeHandle),
                    placeOceanBranch.resolveOcean(placeAsyncContainer, worldHandle, biomeHandle, pixel, pixel));
        else if (placeStruct == null)
            placeStruct = countStretch(placeAsyncContainer, worldHandle, biomeHandle, pixel, biomeSeed);

        if (placeStruct == dividedPlaceStruct)
            placeStruct = resolvePart(placeAsyncContainer, worldHandle, biomeHandle, pixel, biomeSeed);

        placeCacheBranch.store(pixelKey, placeStruct);

        return placeStruct;
    }

    private PlaceStruct countStretch(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            BiomeHandle biomeHandle,
            long pixel,
            long biomeSeed) {

        LongArrayList stretchPixels = placeAsyncContainer.stretchPixels;
        boolean divided = placeSpreadBranch.spreadsPast(
                placeAsyncContainer, worldHandle, biomeHandle, pixel, resolvePixelLimit(worldHandle), false,
                stretchPixels, placeAsyncContainer.countedPixels);
        long firstPixel = pixel;

        for (int i = 0; i < stretchPixels.size(); i++)
            firstPixel = Math.min(firstPixel, stretchPixels.getLong(i));

        PlaceStruct placeStruct = divided
                ? dividedPlaceStruct
                : resolvePlace(
                        placeAsyncContainer, worldHandle, biomeHandle, pixel, firstPixel, firstPixel, biomeSeed);

        for (int i = 0; i < stretchPixels.size(); i++)
            placeCacheBranch.store(toPixelKey(worldHandle, stretchPixels.getLong(i)), placeStruct);

        return placeStruct;
    }

    private PlaceStruct resolvePart(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            BiomeHandle biomeHandle,
            long pixel,
            long biomeSeed) {

        long seed = worldHandle.getSeed() ^ WorldSetting.PLACE_STRETCH_SALT;
        double cellBlocks = biomeHandle.hasOceanWater()
                ? WorldSetting.PLACE_STRETCH_SEA_CELL_BLOCKS
                : WorldSetting.PLACE_STRETCH_CELL_BLOCKS;
        long cell = placeHeartBranch.resolveNearestCell(
                placeAsyncContainer, worldHandle, biomeHandle, Coordinate2Long.unpackX(pixel),
                Coordinate2Long.unpackY(pixel), seed, cellBlocks, false);

        return resolvePlace(
                placeAsyncContainer, worldHandle, biomeHandle, pixel, placeAsyncContainer.nearestPixel, cell,
                RandomUtility.mix64(biomeSeed));
    }

    private PlaceStruct resolvePlace(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            BiomeHandle biomeHandle,
            long pixel,
            long anchorPixel,
            long position,
            long positionSeed) {

        PlaceStruct oceanPlaceStruct = placeOceanBranch.resolveOcean(
                placeAsyncContainer, worldHandle, biomeHandle, pixel, anchorPixel);
        long placeID = RandomUtility.mix64(BiomeFieldUtility.hashCell(
                oceanPlaceStruct != null ? ~positionSeed : positionSeed, Coordinate2Long.unpackX(position),
                Coordinate2Long.unpackY(position)));
        PlaceStruct placeStruct = placeCacheBranch.find(placeID);

        if (placeStruct != null)
            return placeStruct;

        placeStruct = new PlaceStruct(
                placeID,
                namingManager.drawName(
                        namingManager.getNamingIDFromNamingName(biomeHandle.getPlaceNamingName()),
                        namingManager.getNamingIDFromNamingName(biomeHandle.getTongueName()),
                        placeID),
                oceanPlaceStruct);
        placeCacheBranch.store(placeID, placeStruct);

        return placeStruct;
    }

    // Utility \\

    private int resolvePixelLimit(WorldHandle worldHandle) {

        double cellPixels = WorldSetting.PLACE_STRETCH_CELL_BLOCKS / worldHandle.getBlocksPerPixel();

        return Math.max(WorldSetting.PLACE_STRETCH_MIN_PIXELS, (int) (cellPixels * cellPixels));
    }

    private long toPixelKey(WorldHandle worldHandle, long pixel) {
        return BiomeFieldUtility.hashCell(
                worldHandle.getSeed() ^ WorldSetting.PLACE_PIXEL_SALT, Coordinate2Long.unpackX(pixel),
                Coordinate2Long.unpackY(pixel));
    }
}
