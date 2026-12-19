package application.bootstrap.geometrypipeline.subvoxelmanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import engine.root.AsyncContainerPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SubVoxelMeshAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for one sub-voxel mesh pass: the blocks of each layer along the axis being swept, each
     * block's cells as bit planes with the shared full and empty planes a block wholly one part or wholly empty reads,
     * the masks of the plane being merged, one per block it crosses, the walls of each plane, and spare masks, planes
     * and lists to reuse. Any thread may mesh at once, and once warm a pass allocates nothing.
     */

    // Layers
    Int2ObjectOpenHashMap<LongArrayList> layer2Blocks;
    IntArrayList layerOrder;
    ObjectArrayList<LongArrayList> spareBlockLists;

    // Occupancy
    Long2ObjectOpenHashMap<long[]> block2Planes;
    ObjectArrayList<long[]> sparePlanes;
    long[] exposedScratch;
    long[] fullPlanes;
    long[] emptyPlanes;

    // Plane
    Long2ObjectOpenHashMap<int[]> planeMasks;
    LongArrayList planeOrder;
    ObjectArrayList<int[]> spareMasks;
    long lastMaskKey;
    int[] lastMask;

    // Walls
    Long2ObjectOpenHashMap<IntArrayList> wallPlane2Cells;
    LongArrayList wallPlaneOrder;
    ObjectArrayList<IntArrayList> spareWallLists;

    // Region
    int[] regionMin;
    int[] regionMax;

    // Scratch
    int[] blockScratch;
    int[] cellScratch;

    // Internal \\

    @Override
    protected void create() {

        // Layers
        this.layer2Blocks = new Int2ObjectOpenHashMap<>();
        this.layerOrder = new IntArrayList();
        this.spareBlockLists = new ObjectArrayList<>();

        // Occupancy
        this.block2Planes = new Long2ObjectOpenHashMap<>();
        this.sparePlanes = new ObjectArrayList<>();
        this.exposedScratch = new long[GeometrySetting.SUB_VOXEL_PLANE_WORDS];
        this.fullPlanes = new long[GeometrySetting.SUB_VOXEL_BLOCK_PLANE_WORDS];
        this.emptyPlanes = new long[GeometrySetting.SUB_VOXEL_BLOCK_PLANE_WORDS];
        Arrays.fill(fullPlanes, -1L);

        // Plane
        this.planeMasks = new Long2ObjectOpenHashMap<>();
        this.planeOrder = new LongArrayList();
        this.spareMasks = new ObjectArrayList<>();

        // Walls
        this.wallPlane2Cells = new Long2ObjectOpenHashMap<>();
        this.wallPlaneOrder = new LongArrayList();
        this.spareWallLists = new ObjectArrayList<>();

        // Region
        this.regionMin = new int[EngineSetting.AXIS_COUNT];
        this.regionMax = new int[EngineSetting.AXIS_COUNT];

        // Scratch
        this.blockScratch = new int[EngineSetting.AXIS_COUNT];
        this.cellScratch = new int[EngineSetting.AXIS_COUNT];
    }
}
