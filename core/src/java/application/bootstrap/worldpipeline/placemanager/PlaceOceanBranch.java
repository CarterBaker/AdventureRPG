package application.bootstrap.worldpipeline.placemanager;

import java.util.BitSet;

import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.place.PlaceStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;
import it.unimi.dsi.fastutil.longs.LongArrayList;

class PlaceOceanBranch extends BranchPackage {

    /*
     * Any thread — names the ocean a stretch of sea is part of. A globe has one heart a cube face for its oceans, and a
     * stretch belongs whole to the nearest at sea, so an ocean is made of whole seas. Water that does not spread far
     * enough to be an ocean is a lake and part of none, and lies in its province as land does. Water found to spread is
     * remembered a bit to a pixel for the world last asked about, so a voyage counts it out once every so many miles;
     * painting the map or changing a biome forgets it.
     */

    // Internal
    private WorldManager worldManager;
    private BiomeManager biomeManager;
    private NamingManager namingManager;
    private PlaceCacheBranch placeCacheBranch;
    private PlaceHeartBranch placeHeartBranch;
    private PlaceSpreadBranch placeSpreadBranch;

    // Open Water
    private BitSet openWaterPixels;
    private WorldHandle countedWorldHandle;
    private long countedRevision;

    // Internal \\

    @Override
    protected void create() {
        this.openWaterPixels = new BitSet();
    }

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.namingManager = get(NamingManager.class);
        this.placeCacheBranch = get(PlaceCacheBranch.class);
        this.placeHeartBranch = get(PlaceHeartBranch.class);
        this.placeSpreadBranch = get(PlaceSpreadBranch.class);
    }

    // Ocean \\

    PlaceStruct resolveOcean(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            BiomeHandle biomeHandle,
            long spotPixel,
            long anchorPixel) {

        if (!biomeHandle.hasOceanWater() || !isOpenWater(placeAsyncContainer, worldHandle, biomeHandle, spotPixel))
            return null;

        long seed = worldHandle.getSeed() ^ WorldSetting.PLACE_OCEAN_SALT;
        long cell = placeHeartBranch.resolveNearestCell(
                placeAsyncContainer, worldHandle, biomeHandle, Coordinate2Long.unpackX(anchorPixel),
                Coordinate2Long.unpackY(anchorPixel), seed, WorldSetting.PLACE_OCEAN_CELL_BLOCKS, true);
        long oceanID = RandomUtility.mix64(BiomeFieldUtility.hashCell(
                seed, Coordinate2Long.unpackX(cell), Coordinate2Long.unpackY(cell)));
        PlaceStruct placeStruct = placeCacheBranch.find(oceanID);

        if (placeStruct != null)
            return placeStruct;

        placeStruct = new PlaceStruct(oceanID, namingManager.drawName(
                namingManager.getNamingIDFromNamingName(WorldSetting.PLACE_OCEAN_NAMING),
                namingManager.getNamingIDFromNamingName(placeAsyncContainer.nearestBiomeHandle.getTongueName()),
                oceanID));
        placeCacheBranch.store(oceanID, placeStruct);

        return placeStruct;
    }

    // Open Water \\

    private boolean isOpenWater(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            BiomeHandle biomeHandle,
            long pixel) {

        LongArrayList waterPixels = placeAsyncContainer.waterPixels;
        long revision = Coordinate2Long.pack(worldManager.getGenerationRevision(), biomeManager.getRevision());

        synchronized (openWaterPixels) {

            if (worldHandle != countedWorldHandle || revision != countedRevision) {
                openWaterPixels.clear();
                this.countedWorldHandle = worldHandle;
                this.countedRevision = revision;
            }

            if (openWaterPixels.get(toPixelIndex(worldHandle, pixel)))
                return true;
        }

        if (!placeSpreadBranch.spreadsPast(
                placeAsyncContainer, worldHandle, biomeHandle, pixel, WorldSetting.PLACE_OCEAN_LEAST_PIXELS, true,
                waterPixels, placeAsyncContainer.countedWaterPixels))
            return false;

        synchronized (openWaterPixels) {
            if (worldHandle == countedWorldHandle && revision == countedRevision)
                for (int i = 0; i < waterPixels.size(); i++)
                    openWaterPixels.set(toPixelIndex(worldHandle, waterPixels.getLong(i)));
        }

        return true;
    }

    private int toPixelIndex(WorldHandle worldHandle, long pixel) {
        return Coordinate2Long.unpackX(pixel) * worldHandle.getWorld().getHeight() + Coordinate2Long.unpackY(pixel);
    }
}
