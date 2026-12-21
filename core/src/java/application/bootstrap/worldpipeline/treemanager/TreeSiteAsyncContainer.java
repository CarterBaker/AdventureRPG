package application.bootstrap.worldpipeline.treemanager;

import java.util.Arrays;

import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.tree.TreeSiteStruct;
import application.bootstrap.worldpipeline.world.PlacementLatticeStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.AsyncContainerPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TreeSiteAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for finding the wild trees of one block region:
     * the region widened by a full clearance on every side, the biomes found
     * around it and the placement cells one kind of tree covers, every site
     * rolled so far with the keys already taken, and the buckets that sort
     * those sites by place so each is judged only against its neighbours,
     * each site's place and clearance copied flat beside them so that judging
     * reads plain arrays. The
     * sites are pooled and kept warm between searches, so a search allocates
     * nothing once its pool has grown. The region is given in a home chunk's
     * coordinates, its point resolving where any of them truly stands and its
     * lattice laying the placement cells that place takes.
     */

    // Region
    WorldHandle worldHandle;
    long minX;
    long minZ;
    int spanX;
    int spanZ;

    // Biomes
    IntOpenHashSet biomeIDs;
    ObjectArrayList<BiomeHandle> biomes;
    BiomeBlendStruct biomeBlendStruct;

    // Placement Cells
    IntArrayList cellsX;
    IntArrayList cellsZ;
    PlacementLatticeStruct placementLatticeStruct;

    // Surface
    SurfacePointStruct surfacePointStruct;

    // Sites
    ObjectArrayList<TreeSiteStruct> sites;
    int siteCount;
    LongOpenHashSet siteKeys;

    // Buckets
    int bucketSize;
    int bucketsX;
    int bucketsZ;
    int[] bucketHeads;
    int[] bucketNext;
    int[] bucketRelativeX;
    int[] bucketRelativeZ;
    float[] bucketClearanceBlocks;

    @Override
    protected void create() {

        // Biomes
        this.biomeIDs = new IntOpenHashSet();
        this.biomes = new ObjectArrayList<>();
        this.biomeBlendStruct = new BiomeBlendStruct();

        // Placement Cells
        this.cellsX = new IntArrayList();
        this.cellsZ = new IntArrayList();
        this.placementLatticeStruct = new PlacementLatticeStruct();

        // Surface
        this.surfacePointStruct = new SurfacePointStruct();

        // Sites
        this.sites = new ObjectArrayList<>();
        this.siteKeys = new LongOpenHashSet();

        // Buckets
        this.bucketHeads = new int[0];
        this.bucketNext = new int[0];
        this.bucketRelativeX = new int[0];
        this.bucketRelativeZ = new int[0];
        this.bucketClearanceBlocks = new float[0];
    }

    @Override
    public void reset() {

        biomeIDs.clear();
        biomes.clear();
        siteKeys.clear();
        this.siteCount = 0;
    }

    // Sites \\

    TreeSiteStruct nextSite() {

        if (siteCount == sites.size())
            sites.add(new TreeSiteStruct());

        return sites.get(siteCount++);
    }

    // Buckets \\

    void prepareBuckets(int bucketSize) {

        this.bucketSize = bucketSize;
        this.bucketsX = (spanX + bucketSize - 1) / bucketSize;
        this.bucketsZ = (spanZ + bucketSize - 1) / bucketSize;

        int bucketCount = bucketsX * bucketsZ;

        if (bucketHeads.length < bucketCount)
            this.bucketHeads = new int[bucketCount];

        if (bucketNext.length < siteCount) {
            this.bucketNext = new int[sites.size()];
            this.bucketRelativeX = new int[sites.size()];
            this.bucketRelativeZ = new int[sites.size()];
            this.bucketClearanceBlocks = new float[sites.size()];
        }

        Arrays.fill(bucketHeads, 0, bucketCount, EngineSetting.INDEX_NOT_FOUND);
    }
}
