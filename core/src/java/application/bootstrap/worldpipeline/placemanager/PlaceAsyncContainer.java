package application.bootstrap.worldpipeline.placemanager;

import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeSpotStruct;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.ScatterLatticeStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import engine.root.AsyncContainerPackage;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

class PlaceAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for naming one spot: what the ground there belongs to, the lattice of cells the hearts about
     * it stand in, the directions of the spot and of the heart being measured, where that heart stands, the ground and
     * the pixel the nearest one stands on and how far off it counts as, the pixels a stretch is counted out over, and
     * those of the water it is part of.
     */

    // Spot
    SurfacePointStruct surfacePointStruct;
    BiomeSpotStruct biomeSpotStruct;

    // Hearts
    ScatterLatticeStruct scatterLatticeStruct;
    Vector3Double spotDirection;
    Vector3Double heartDirection;
    double heartBlockX;
    double heartBlockZ;
    long heartPixel;
    GlobeTexelStruct globeTexelStruct;
    BiomeHandle nearestBiomeHandle;
    double nearestBlocks;
    long nearestPixel;

    // Stretch
    LongArrayList stretchPixels;
    LongOpenHashSet countedPixels;

    // Ocean
    LongArrayList waterPixels;
    LongOpenHashSet countedWaterPixels;

    // Internal \\

    @Override
    protected void create() {

        // Spot
        this.surfacePointStruct = new SurfacePointStruct();
        this.biomeSpotStruct = new BiomeSpotStruct();

        // Hearts
        this.scatterLatticeStruct = new ScatterLatticeStruct();
        this.spotDirection = new Vector3Double();
        this.heartDirection = new Vector3Double();
        this.globeTexelStruct = new GlobeTexelStruct();

        // Stretch
        this.stretchPixels = new LongArrayList();
        this.countedPixels = new LongOpenHashSet();

        // Ocean
        this.waterPixels = new LongArrayList();
        this.countedWaterPixels = new LongOpenHashSet();
    }
}
