package application.bootstrap.worldpipeline.placemanager;

import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import application.bootstrap.worldpipeline.biome.BiomeSpotStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.place.PlaceHeartStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.place.PlaceSpotStruct;
import application.bootstrap.worldpipeline.place.PlaceStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.ManagerPackage;

public class PlaceManager extends ManagerPackage {

    /*
     * Knows what every spot of a globe is called. The biomes stay as they are: the manager only names them, every
     * patch of a probable biome and every stretch of a painted one, and every town that stands on them, and lays the
     * provinces beneath them, whose borders are their own. Everything is worked out from the world's seed and its
     * painted map when it is asked for, the same every time, and nothing is saved. Whoever asks has the world's map in
     * memory first.
     */

    // Internal
    private BiomeManager biomeManager;
    private NamingManager namingManager;
    private PlaceAsyncContainer placeAsyncContainer;
    private PlaceCacheBranch placeCacheBranch;
    private PlaceStretchBranch placeStretchBranch;
    private PlaceLegendBranch placeLegendBranch;
    private PlaceProvinceBranch placeProvinceBranch;
    private PlaceTownBranch placeTownBranch;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.placeAsyncContainer = create(PlaceAsyncContainer.class);
        this.placeCacheBranch = create(PlaceCacheBranch.class);
        create(PlaceHeartBranch.class);
        create(PlaceSpreadBranch.class);
        create(PlaceOceanBranch.class);
        this.placeStretchBranch = create(PlaceStretchBranch.class);
        this.placeLegendBranch = create(PlaceLegendBranch.class);
        this.placeProvinceBranch = create(PlaceProvinceBranch.class);
        this.placeTownBranch = create(PlaceTownBranch.class);
    }

    @Override
    protected void get() {

        this.biomeManager = get(BiomeManager.class);
        this.namingManager = get(NamingManager.class);
    }

    // Places \\

    // Any thread
    public void resolvePlaces(SurfacePointStruct surfacePointStruct, PlaceSpotStruct outPlaceSpotStruct) {

        PlaceAsyncContainer placeAsyncContainer = this.placeAsyncContainer.getInstance();
        WorldHandle worldHandle = surfacePointStruct.getWorldHandle();

        biomeManager.sampleBiomeSpot(surfacePointStruct, placeAsyncContainer.biomeSpotStruct);

        PlaceStruct stretchPlaceStruct = placeStretchBranch.resolveStretch(placeAsyncContainer, worldHandle);

        outPlaceSpotStruct.set(
                resolvePlace(placeAsyncContainer, worldHandle, stretchPlaceStruct),
                stretchPlaceStruct,
                placeProvinceBranch.resolveProvince(placeAsyncContainer, worldHandle));
    }

    // Any thread
    public PlaceStruct resolveProvince(WorldHandle worldHandle, double canonicalX, double canonicalZ) {

        PlaceAsyncContainer placeAsyncContainer = this.placeAsyncContainer.getInstance();

        placeAsyncContainer.surfacePointStruct.setCanonicalHome(worldHandle, canonicalX, canonicalZ);
        biomeManager.sampleBiomeSpot(
                placeAsyncContainer.surfacePointStruct.resolve(canonicalX, canonicalZ),
                placeAsyncContainer.biomeSpotStruct);

        return placeProvinceBranch.resolveProvince(placeAsyncContainer, worldHandle);
    }

    // Any thread
    public void locateProvinceHeart(
            WorldHandle worldHandle,
            long provinceID,
            PlaceHeartStruct outPlaceHeartStruct) {
        placeProvinceBranch.locateHeart(
                this.placeAsyncContainer.getInstance(), worldHandle, provinceID, outPlaceHeartStruct);
    }

    public int countProvincesPerFace(WorldHandle worldHandle) {
        return placeProvinceBranch.countProvincesPerFace(worldHandle);
    }

    // Any thread
    public PlaceStruct resolveTown(WorldHandle worldHandle, LayoutPlanStruct layoutPlanStruct) {
        return placeTownBranch.resolveTown(this.placeAsyncContainer.getInstance(), worldHandle, layoutPlanStruct);
    }

    private PlaceStruct resolvePlace(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            PlaceStruct stretchPlaceStruct) {

        if (placeAsyncContainer.biomeSpotStruct.hasPatch())
            return resolvePatch(placeAsyncContainer.biomeSpotStruct);

        PlaceStruct legendPlaceStruct = stretchPlaceStruct.isOpenSea()
                ? placeLegendBranch.findLegend(placeAsyncContainer, worldHandle)
                : null;

        return legendPlaceStruct != null ? legendPlaceStruct : stretchPlaceStruct;
    }

    private PlaceStruct resolvePatch(BiomeSpotStruct biomeSpotStruct) {

        long patchHash = biomeSpotStruct.getPatchHash();
        PlaceStruct placeStruct = placeCacheBranch.find(patchHash);

        if (placeStruct != null)
            return placeStruct;

        placeStruct = new PlaceStruct(patchHash, namingManager.drawName(
                namingManager.getNamingIDFromNamingName(biomeSpotStruct.getPatchBiome().getPlaceNamingName()),
                namingManager.getNamingIDFromNamingName(biomeSpotStruct.getMapBiome().getTongueName()),
                patchHash));
        placeCacheBranch.store(patchHash, placeStruct);

        return placeStruct;
    }
}
