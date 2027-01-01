package application.bootstrap.worldpipeline.placemanager;

import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeSpotStruct;
import application.bootstrap.worldpipeline.place.PlaceHeartStruct;
import application.bootstrap.worldpipeline.place.PlaceStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;

class PlaceProvinceBranch extends BranchPackage {

    /*
     * Any thread — names the province a spot lies in, the fixed piece of the globe whoever rules the land will one day
     * hold. One heart stands in each cell and a spot belongs to the nearest, land to hearts on land and water to hearts
     * at sea wherever one is near enough, so a province's edge follows the coast. A province is known by the cell its
     * heart stands in, its cube face counted along x, and takes its name in the tongue of the ground its heart stands
     * on; one whose heart is at sea is named for the isles in it, since the water itself goes by its ocean. Nothing
     * about one is ever saved, and none ever moves while its map stays as it is painted.
     */

    // Internal
    private NamingManager namingManager;
    private PlaceCacheBranch placeCacheBranch;
    private PlaceHeartBranch placeHeartBranch;

    // Internal \\

    @Override
    protected void get() {

        this.namingManager = get(NamingManager.class);
        this.placeCacheBranch = get(PlaceCacheBranch.class);
        this.placeHeartBranch = get(PlaceHeartBranch.class);
    }

    // Province \\

    PlaceStruct resolveProvince(PlaceAsyncContainer placeAsyncContainer, WorldHandle worldHandle) {

        BiomeSpotStruct biomeSpotStruct = placeAsyncContainer.biomeSpotStruct;
        long seed = worldHandle.getSeed() ^ WorldSetting.PLACE_PROVINCE_SALT;
        long provinceID = placeHeartBranch.resolveNearestCell(
                placeAsyncContainer, worldHandle, biomeSpotStruct.getMapBiome(), biomeSpotStruct.getMapPixelX(),
                biomeSpotStruct.getMapPixelZ(), seed, WorldSetting.PLACE_PROVINCE_CELL_BLOCKS, true);
        long provinceKey = BiomeFieldUtility.hashCell(
                seed, Coordinate2Long.unpackX(provinceID), Coordinate2Long.unpackY(provinceID));
        PlaceStruct placeStruct = placeCacheBranch.find(provinceKey);

        if (placeStruct != null)
            return placeStruct;

        BiomeHandle heartBiomeHandle = placeAsyncContainer.nearestBiomeHandle;

        placeStruct = new PlaceStruct(provinceID, namingManager.drawName(
                namingManager.getNamingIDFromNamingName(heartBiomeHandle.hasOceanWater()
                        ? WorldSetting.PLACE_PROVINCE_ISLES_NAMING
                        : WorldSetting.PLACE_PROVINCE_LAND_NAMING),
                namingManager.getNamingIDFromNamingName(heartBiomeHandle.getTongueName()),
                RandomUtility.mix64(provinceKey)));
        placeCacheBranch.store(provinceKey, placeStruct);

        return placeStruct;
    }

    // Hearts \\

    void locateHeart(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            long provinceID,
            PlaceHeartStruct outPlaceHeartStruct) {
        placeHeartBranch.locateHeart(
                placeAsyncContainer, worldHandle, provinceID, worldHandle.getSeed() ^ WorldSetting.PLACE_PROVINCE_SALT,
                WorldSetting.PLACE_PROVINCE_CELL_BLOCKS, outPlaceHeartStruct);
    }

    int countProvincesPerFace(WorldHandle worldHandle) {
        return placeHeartBranch.countCellsPerFace(worldHandle, WorldSetting.PLACE_PROVINCE_CELL_BLOCKS);
    }
}
