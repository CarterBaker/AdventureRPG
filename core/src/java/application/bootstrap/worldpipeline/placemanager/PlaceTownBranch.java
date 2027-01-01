package application.bootstrap.worldpipeline.placemanager;

import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.place.PlaceStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;

class PlaceTownBranch extends BranchPackage {

    /*
     * Any thread — names a town, or whatever else a layout grew that has a name. The name is drawn from the word list
     * its layout names, in the tongue of the ground it stands on, by the seed and the settlement cell it stands in
     * alone, so a town keeps its name however much it grows while its layouts share a list. Nothing about one is saved.
     */

    // Internal
    private BiomeManager biomeManager;
    private NamingManager namingManager;
    private SettlementManager settlementManager;
    private PlaceCacheBranch placeCacheBranch;

    // Internal \\

    @Override
    protected void get() {

        this.biomeManager = get(BiomeManager.class);
        this.namingManager = get(NamingManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.placeCacheBranch = get(PlaceCacheBranch.class);
    }

    // Town \\

    PlaceStruct resolveTown(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            LayoutPlanStruct layoutPlanStruct) {

        if (!layoutPlanStruct.getLayoutHandle().hasNaming())
            return null;

        short namingID = namingManager.getNamingIDFromNamingName(layoutPlanStruct.getLayoutHandle().getNamingName());
        long cell = settlementManager.findTownCell(layoutPlanStruct);
        long townID = RandomUtility.mix64(BiomeFieldUtility.hashCell(
                worldHandle.getSeed() ^ WorldSetting.PLACE_TOWN_SALT, Coordinate2Long.unpackX(cell),
                Coordinate2Long.unpackY(cell)));
        PlaceStruct placeStruct = placeCacheBranch.find(townID + namingID);

        if (placeStruct != null)
            return placeStruct;

        double centerX = layoutPlanStruct.getReferenceX();
        double centerZ = layoutPlanStruct.getReferenceZ();

        placeAsyncContainer.surfacePointStruct.setCanonicalHome(worldHandle, centerX, centerZ);
        biomeManager.sampleBiomeSpot(
                placeAsyncContainer.surfacePointStruct.resolve(centerX, centerZ), placeAsyncContainer.biomeSpotStruct);

        placeStruct = new PlaceStruct(townID, namingManager.drawName(
                namingID,
                namingManager.getNamingIDFromNamingName(
                        placeAsyncContainer.biomeSpotStruct.getMapBiome().getTongueName()),
                townID));
        placeCacheBranch.store(townID + namingID, placeStruct);

        return placeStruct;
    }
}
