package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.world.PlacementLatticeStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.AsyncContainerPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class ConstructPlacementAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for placing constructs into one chunk: the chunk
     * being generated, homed where its frame lays it, the placement cells
     * that can reach it, and the blend used to judge an anchor's biome.
     */

    // Chunk
    WorldHandle worldHandle;
    long chunkCoordinate;
    long chunkOriginX;
    long chunkOriginZ;
    SubChunkInstance[] subChunks;
    SurfacePointStruct surfacePointStruct;

    // Placement Cells
    IntArrayList cellsX;
    IntArrayList cellsZ;
    PlacementLatticeStruct placementLatticeStruct;

    // Rules
    BiomeBlendStruct biomeBlendStruct;

    // Internal \\

    @Override
    protected void create() {

        this.surfacePointStruct = new SurfacePointStruct();
        this.cellsX = new IntArrayList();
        this.cellsZ = new IntArrayList();
        this.placementLatticeStruct = new PlacementLatticeStruct();
        this.biomeBlendStruct = new BiomeBlendStruct();
    }
}
