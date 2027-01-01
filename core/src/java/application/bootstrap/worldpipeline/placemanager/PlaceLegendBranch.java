package application.bootstrap.worldpipeline.placemanager;

import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeSpotStruct;
import application.bootstrap.worldpipeline.place.PlaceStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;

class PlaceLegendBranch extends BranchPackage {

    /*
     * Any thread — finds the few waters of a globe that sailors tell of. A heart stands in every wide cell, and some of
     * those at sea have a reputation that reaches so far about them, over whatever seas lie there. A reputation is a
     * name and a border and nothing more. What a pixel answers is remembered, and so is that it has none.
     */

    // Internal
    private NamingManager namingManager;
    private PlaceCacheBranch placeCacheBranch;
    private PlaceHeartBranch placeHeartBranch;

    // Untold
    private PlaceStruct untoldPlaceStruct;

    // Internal \\

    @Override
    protected void create() {
        this.untoldPlaceStruct = new PlaceStruct(0L, WorldSetting.PLACE_UNNAMED);
    }

    @Override
    protected void get() {

        this.namingManager = get(NamingManager.class);
        this.placeCacheBranch = get(PlaceCacheBranch.class);
        this.placeHeartBranch = get(PlaceHeartBranch.class);
    }

    // Legend \\

    PlaceStruct findLegend(PlaceAsyncContainer placeAsyncContainer, WorldHandle worldHandle) {

        BiomeSpotStruct biomeSpotStruct = placeAsyncContainer.biomeSpotStruct;
        long seed = worldHandle.getSeed() ^ WorldSetting.PLACE_LEGEND_SALT;
        long pixelKey = BiomeFieldUtility.hashCell(
                seed, biomeSpotStruct.getMapPixelX(), biomeSpotStruct.getMapPixelZ());
        PlaceStruct placeStruct = placeCacheBranch.find(pixelKey);

        if (placeStruct == null) {
            placeStruct = resolveLegend(placeAsyncContainer, worldHandle, seed);
            placeCacheBranch.store(pixelKey, placeStruct);
        }

        return placeStruct != untoldPlaceStruct ? placeStruct : null;
    }

    private PlaceStruct resolveLegend(PlaceAsyncContainer placeAsyncContainer, WorldHandle worldHandle, long seed) {

        BiomeSpotStruct biomeSpotStruct = placeAsyncContainer.biomeSpotStruct;
        long cell = placeHeartBranch.resolveNearestCell(
                placeAsyncContainer, worldHandle, biomeSpotStruct.getMapBiome(), biomeSpotStruct.getMapPixelX(),
                biomeSpotStruct.getMapPixelZ(), seed, WorldSetting.PLACE_LEGEND_CELL_BLOCKS, true);
        long legendID = RandomUtility.mix64(BiomeFieldUtility.hashCell(
                ~seed, Coordinate2Long.unpackX(cell), Coordinate2Long.unpackY(cell)));
        long reachDraw = RandomUtility.mix64(legendID);
        double radiusBlocks = WorldSetting.PLACE_LEGEND_MIN_RADIUS_BLOCKS + RandomUtility.toUnitFloat(reachDraw)
                * (WorldSetting.PLACE_LEGEND_MAX_RADIUS_BLOCKS - WorldSetting.PLACE_LEGEND_MIN_RADIUS_BLOCKS);

        if (placeAsyncContainer.nearestBlocks > radiusBlocks
                || RandomUtility.toUnitFloat(RandomUtility.mix64(reachDraw)) >= WorldSetting.PLACE_LEGEND_CHANCE)
            return untoldPlaceStruct;

        PlaceStruct placeStruct = placeCacheBranch.find(legendID);

        if (placeStruct != null)
            return placeStruct;

        placeStruct = new PlaceStruct(legendID, namingManager.drawName(
                namingManager.getNamingIDFromNamingName(WorldSetting.PLACE_LEGEND_NAMING),
                namingManager.getNamingIDFromNamingName(placeAsyncContainer.nearestBiomeHandle.getTongueName()),
                legendID));
        placeCacheBranch.store(legendID, placeStruct);

        return placeStruct;
    }
}
