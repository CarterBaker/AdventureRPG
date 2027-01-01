package application.bootstrap.worldpipeline.placemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

class PlaceSpreadBranch extends BranchPackage {

    /*
     * Any thread — counts out the pixels of a globe's map that join up with one, side by side and across the edges of
     * the cube: those painted with the same biome, or all the water it lies in. The counting stops as soon as it
     * passes a limit, so asking whether something is large costs no more however large it is. The pixels are left in
     * the scratch handed in.
     */

    // Internal
    private BiomeManager biomeManager;

    // Internal \\

    @Override
    protected void get() {
        this.biomeManager = get(BiomeManager.class);
    }

    // Spread \\

    boolean spreadsPast(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            BiomeHandle biomeHandle,
            long pixel,
            int pixelLimit,
            boolean allWater,
            LongArrayList outPixels,
            LongOpenHashSet countedPixels) {

        outPixels.clear();
        countedPixels.clear();
        outPixels.add(pixel);
        countedPixels.add(pixel);

        for (int i = 0; i < outPixels.size() && outPixels.size() <= pixelLimit; i++)
            countNeighbors(
                    placeAsyncContainer, worldHandle, biomeHandle, outPixels.getLong(i), allWater, outPixels,
                    countedPixels);

        return outPixels.size() > pixelLimit;
    }

    private void countNeighbors(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            BiomeHandle biomeHandle,
            long pixel,
            boolean allWater,
            LongArrayList outPixels,
            LongOpenHashSet countedPixels) {

        int faceTexels = worldHandle.getWorld().getHeight();
        int face = Coordinate2Long.unpackX(pixel) / faceTexels;
        int faceX = Coordinate2Long.unpackX(pixel) - face * faceTexels;

        for (int i = 0; i < WorldSetting.PLACE_SPREAD_SIDES; i++) {

            long neighborPixel = GlobeUtility.resolveImagePixel(
                    faceTexels, face,
                    faceX + WorldSetting.PLACE_SPREAD_STEP_X[i],
                    Coordinate2Long.unpackY(pixel) + WorldSetting.PLACE_SPREAD_STEP_Z[i],
                    placeAsyncContainer.globeTexelStruct);
            BiomeHandle neighborBiomeHandle = biomeManager.getPaintedBiome(
                    worldHandle, Coordinate2Long.unpackX(neighborPixel), Coordinate2Long.unpackY(neighborPixel));

            if ((neighborBiomeHandle == biomeHandle || allWater && neighborBiomeHandle.hasOceanWater())
                    && countedPixels.add(neighborPixel))
                outPixels.add(neighborPixel);
        }
    }
}
