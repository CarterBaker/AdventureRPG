package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.AsyncContainerPackage;

public class StillWaterAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for resolving the level of lakes that stand
     * relative to their host: the biome field at a lake's heart and a small
     * ring of memos holding each lake's level, since every macro sample and
     * every point the surface is read at around one lake asks for the same
     * level, with the point the heart is read at. Every memo carries the
     * world and biome revision it was read under.
     */

    // Heart
    BiomeBlendStruct biomeBlendStruct;
    SurfacePointStruct surfacePointStruct;

    // Lake Levels
    long[] lakeHashes;
    WorldHandle[] lakeWorlds;
    int[] lakeRevisions;
    int[] lakeLevels;
    int lakeNext;

    // Internal \\

    @Override
    protected void create() {

        this.biomeBlendStruct = new BiomeBlendStruct();
        this.surfacePointStruct = new SurfacePointStruct();

        this.lakeHashes = new long[WorldSetting.LAKE_LEVEL_CACHE_SIZE];
        this.lakeWorlds = new WorldHandle[WorldSetting.LAKE_LEVEL_CACHE_SIZE];
        this.lakeRevisions = new int[WorldSetting.LAKE_LEVEL_CACHE_SIZE];
        this.lakeLevels = new int[WorldSetting.LAKE_LEVEL_CACHE_SIZE];
    }
}
