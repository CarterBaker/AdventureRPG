package application.bootstrap.worldpipeline.placemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.place.PlaceHeartStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.ScatterLatticeStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.mathematics.vectors.Vector3Double;

class PlaceHeartBranch extends BranchPackage {

    /*
     * Any thread — divides a globe among hearts, one to a cell, each standing somewhere of its own in its cell, and
     * answers which one a map pixel belongs to: the nearest, measured through the ball so nothing parts along a cube
     * edge. A heart on ground of another kind counts as standing further off, so borders keep to the edges of biomes,
     * or to the coast where only land and sea are told apart. The ground and the pixel the nearest heart stands on, and
     * how far off it counts as, are left in the scratch. Hearts come from the seed alone, and a pixel's answer never
     * depends on what was asked before. locateHeart() says where the heart of one cell stands.
     */

    // Internal
    private BiomeManager biomeManager;

    // Internal \\

    @Override
    protected void get() {
        this.biomeManager = get(BiomeManager.class);
    }

    // Nearest \\

    long resolveNearestCell(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            BiomeHandle biomeHandle,
            int pixelX,
            int pixelZ,
            long seed,
            double cellBlocks,
            boolean shoresOnly) {

        ScatterLatticeStruct scatterLatticeStruct = placeAsyncContainer.scatterLatticeStruct;
        double radiusBlocks = GlobeUtility.getRadiusBlocks(worldHandle);

        centerLattice(placeAsyncContainer, worldHandle, pixelX, pixelZ, cellBlocks);

        int centerCellX = (int) (scatterLatticeStruct.getQueryX() / scatterLatticeStruct.getCellWidthBlocks());
        int centerCellZ = (int) (scatterLatticeStruct.getQueryZ() / scatterLatticeStruct.getCellHeightBlocks());
        long nearestCell = 0L;

        placeAsyncContainer.nearestBlocks = Double.MAX_VALUE;

        for (int offsetZ = -WorldSetting.PLACE_HEART_REACH_CELLS; offsetZ <= WorldSetting.PLACE_HEART_REACH_CELLS;
                offsetZ++)
            for (int offsetX = -WorldSetting.PLACE_HEART_REACH_CELLS; offsetX <= WorldSetting.PLACE_HEART_REACH_CELLS;
                    offsetX++) {

                scatterLatticeStruct.resolveCell(centerCellX + offsetX, centerCellZ + offsetZ);

                BiomeHandle heartBiomeHandle = resolveHeart(placeAsyncContainer, worldHandle, seed);
                double blocks = placeAsyncContainer.spotDirection.distance(placeAsyncContainer.heartDirection)
                        * radiusBlocks;

                if (isApart(biomeHandle, heartBiomeHandle, shoresOnly))
                    blocks += cellBlocks;

                if (blocks >= placeAsyncContainer.nearestBlocks)
                    continue;

                placeAsyncContainer.nearestBlocks = blocks;
                placeAsyncContainer.nearestBiomeHandle = heartBiomeHandle;
                placeAsyncContainer.nearestPixel = placeAsyncContainer.heartPixel;
                nearestCell = Coordinate2Long.pack(
                        (int) scatterLatticeStruct.getCellKeyX(), scatterLatticeStruct.getCellKeyZ());
            }

        return nearestCell;
    }

    private void centerLattice(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            int pixelX,
            int pixelZ,
            double cellBlocks) {

        Vector3Double spotDirection = placeAsyncContainer.spotDirection;
        GlobeTexelStruct globeTexelStruct = placeAsyncContainer.globeTexelStruct;

        GlobeUtility.resolveImageDirection(
                worldHandle.getWorld().getHeight(),
                pixelX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE,
                pixelZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE,
                spotDirection);
        spotDirection.normalize();
        GlobeUtility.locateBlock(worldHandle, spotDirection.x, spotDirection.y, spotDirection.z, globeTexelStruct);

        placeAsyncContainer.scatterLatticeStruct.setGlobeQuery(
                GlobeUtility.getFaceBlocks(worldHandle), globeTexelStruct.getFace(), globeTexelStruct.getX(),
                globeTexelStruct.getY());
        placeAsyncContainer.scatterLatticeStruct.configure(cellBlocks);
    }

    private boolean isApart(BiomeHandle biomeHandle, BiomeHandle heartBiomeHandle, boolean shoresOnly) {
        return shoresOnly
                ? heartBiomeHandle.hasOceanWater() != biomeHandle.hasOceanWater()
                : heartBiomeHandle != biomeHandle;
    }

    // Heart \\

    void locateHeart(
            PlaceAsyncContainer placeAsyncContainer,
            WorldHandle worldHandle,
            long cell,
            long seed,
            double cellBlocks,
            PlaceHeartStruct outPlaceHeartStruct) {

        ScatterLatticeStruct scatterLatticeStruct = placeAsyncContainer.scatterLatticeStruct;
        int cellsPerFace = countCellsPerFace(worldHandle, cellBlocks);
        int cellX = Coordinate2Long.unpackX(cell);
        int face = cellX / cellsPerFace;

        scatterLatticeStruct.setGlobeQuery(GlobeUtility.getFaceBlocks(worldHandle), face, 0.0, 0.0);
        scatterLatticeStruct.configure(cellBlocks);
        scatterLatticeStruct.resolveCell(cellX - face * cellsPerFace, Coordinate2Long.unpackY(cell));

        BiomeHandle biomeHandle = resolveHeart(placeAsyncContainer, worldHandle, seed);

        outPlaceHeartStruct.set(
                biomeHandle, placeAsyncContainer.heartBlockX, placeAsyncContainer.heartBlockZ,
                placeAsyncContainer.heartDirection);
    }

    int countCellsPerFace(WorldHandle worldHandle, double cellBlocks) {
        return Math.max(1, (int) (GlobeUtility.getFaceBlocks(worldHandle) / cellBlocks));
    }

    private BiomeHandle resolveHeart(PlaceAsyncContainer placeAsyncContainer, WorldHandle worldHandle, long seed) {

        ScatterLatticeStruct scatterLatticeStruct = placeAsyncContainer.scatterLatticeStruct;
        Vector3Double heartDirection = placeAsyncContainer.heartDirection;
        GlobeTexelStruct globeTexelStruct = placeAsyncContainer.globeTexelStruct;
        int faceTexels = worldHandle.getWorld().getHeight();

        long draw = RandomUtility.mix64(BiomeFieldUtility.hashCell(
                seed, (int) scatterLatticeStruct.getCellKeyX(), scatterLatticeStruct.getCellKeyZ()));
        double fractionX = scatter(draw);
        double fractionZ = scatter(RandomUtility.mix64(draw));

        placeAsyncContainer.heartBlockX = scatterLatticeStruct.toCanonicalX(fractionX, fractionZ);
        placeAsyncContainer.heartBlockZ = scatterLatticeStruct.toCanonicalZ(fractionX, fractionZ);

        GlobeUtility.resolveDirection(
                worldHandle, placeAsyncContainer.heartBlockX, placeAsyncContainer.heartBlockZ, heartDirection);
        GlobeUtility.locateTexel(
                heartDirection.x, heartDirection.y, heartDirection.z, faceTexels, globeTexelStruct);

        int pixelX = globeTexelStruct.getFace() * faceTexels + Math.min(faceTexels - 1, (int) globeTexelStruct.getX());
        int pixelZ = Math.min(faceTexels - 1, (int) globeTexelStruct.getY());

        placeAsyncContainer.heartPixel = Coordinate2Long.pack(pixelX, pixelZ);

        return biomeManager.getPaintedBiome(worldHandle, pixelX, pixelZ);
    }

    private double scatter(long draw) {
        return EngineSetting.HALF_DOUBLE
                + (RandomUtility.toUnitFloat(draw) - EngineSetting.HALF_DOUBLE) * WorldSetting.PLACE_HEART_SCATTER;
    }
}
