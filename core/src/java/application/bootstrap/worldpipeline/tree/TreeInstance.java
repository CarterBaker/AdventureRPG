package application.bootstrap.worldpipeline.tree;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.TreeShapeUtility;
import application.bootstrap.worldpipeline.util.TreeSkeletonUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Long;

public class TreeInstance extends InstancePackage {

    /*
     * One tree standing in the world: its species, the block column its root
     * grows from and the block its trunk rises out of, the seed it grew from,
     * the game day it was planted, and whether a hand planted it or the world
     * did. Like a subchunk's palettes, its skeleton and shape stay virtual
     * until something needs them: a tree only seen from afar is known by its
     * mature height and age alone, and the first getShape() grows it, on any
     * thread. A shape nothing has asked for in a while is let go again by
     * idle(), since it can always be grown back from the seed; a tree an axe
     * or a hand has altered keeps its own for good. What stands of a tree is
     * rebuilt whenever it grows a stage, an axe notches it, a cut severs part
     * of it or a cluster of its leaves is knocked off, and published whole,
     * so chunk builds on any thread read it without a lock. The first wound
     * freezes its age, so it grows no further and every notch stays where it
     * was struck. It is drawn at the LOD its root's distance from a player
     * calls for, in full only within the tree detail distance, the level set
     * when it is first grown and kept current by TreeDetailBranch. Every chunk its
     * reach overlaps holds it, and the registry keeps the count.
     */

    // Identity
    private TreeHandle treeHandle;
    private WorldHandle worldHandle;
    private long anchorX;
    private long anchorZ;
    private int baseY;
    private long seed;
    private boolean planted;
    private float matureHeight;
    private long rootChunkCoordinate;

    // Growth
    private double plantedDay;
    private float age;
    private float frozenAge;
    private int growthStage;
    private boolean altered;

    // Realized
    private TreeSkeletonStruct treeSkeletonStruct;
    private float[] severs;
    private boolean[] brokenLeaves;
    private TreeCarveStruct[] carves;

    // Shape
    private volatile TreeShapeStruct treeShapeStruct;

    // Detail
    private volatile int lod;

    // Lifetime
    private volatile boolean used;
    private float idleSeconds;

    // Registry
    private long registryKey;
    private int references;

    // Query
    private int queryStamp;

    // Constructor \\

    public void constructor(
            TreeHandle treeHandle,
            WorldHandle worldHandle,
            long anchorX,
            long anchorZ,
            int baseY,
            long seed,
            double plantedDay,
            boolean planted,
            double currentDay) {

        // Identity
        this.treeHandle = treeHandle;
        this.worldHandle = worldHandle;
        this.anchorX = anchorX;
        this.anchorZ = anchorZ;
        this.baseY = baseY;
        this.seed = seed;
        this.planted = planted;
        this.matureHeight = TreeSkeletonUtility.resolveMatureHeight(treeHandle, seed);
        this.rootChunkCoordinate = Coordinate2Long.pack(
                (int) Math.floorDiv(anchorX, EngineSetting.CHUNK_SIZE),
                (int) Math.floorDiv(anchorZ, EngineSetting.CHUNK_SIZE));
        this.registryKey = toRegistryKey(anchorX, anchorZ, treeHandle.getTreeID());

        // Growth
        this.plantedDay = plantedDay;
        this.frozenAge = Float.NaN;
        this.age = resolveAge(currentDay);
        this.growthStage = toStage(age);
    }

    // Registry \\

    public static long toRegistryKey(long anchorX, long anchorZ, short treeID) {
        return Coordinate3Long.pack((int) anchorX, treeID, (int) anchorZ);
    }

    // Realization \\

    private synchronized TreeShapeStruct realize() {

        if (treeShapeStruct != null)
            return treeShapeStruct;

        this.treeSkeletonStruct = TreeSkeletonUtility.grow(treeHandle, seed);
        this.severs = TreeShapeUtility.createSevers(treeSkeletonStruct);
        this.brokenLeaves = TreeShapeUtility.createBrokenLeaves(treeSkeletonStruct);
        this.carves = new TreeCarveStruct[0];
        this.treeShapeStruct =
                TreeShapeUtility.evaluate(treeHandle, seed, treeSkeletonStruct, age, severs, brokenLeaves, carves);

        return treeShapeStruct;
    }

    private synchronized void release() {

        if (altered)
            return;

        this.treeSkeletonStruct = null;
        this.severs = null;
        this.brokenLeaves = null;
        this.carves = null;
        this.treeShapeStruct = null;
    }

    public boolean isRealized() {
        return treeShapeStruct != null;
    }

    // Lifetime \\

    // Main thread
    public void idle(float elapsedSeconds) {

        if (used) {
            used = false;
            idleSeconds = 0f;
            return;
        }

        if (treeShapeStruct == null || altered)
            return;

        idleSeconds += elapsedSeconds;

        if (idleSeconds < WorldSetting.TREE_SHAPE_IDLE_SECONDS)
            return;

        idleSeconds = 0f;
        release();
    }

    // Growth \\

    public float resolveAge(double currentDay) {

        if (!Float.isNaN(frozenAge))
            return frozenAge;

        double grownDays = currentDay - plantedDay;

        return (float) Math.max(0.0, Math.min(1.0, grownDays / treeHandle.getGrowth().getDays()));
    }

    public static int toStage(float age) {
        return Math.min(WorldSetting.TREE_GROWTH_STAGES, (int) (age * WorldSetting.TREE_GROWTH_STAGES));
    }

    // Main thread
    public synchronized void regrow(float age) {

        this.age = age;
        this.growthStage = toStage(age);

        if (treeSkeletonStruct != null)
            this.treeShapeStruct =
                    TreeShapeUtility.evaluate(treeHandle, seed, treeSkeletonStruct, age, severs, brokenLeaves, carves);
    }

    // Main thread
    public synchronized void regrowSpecies(double currentDay) {

        this.matureHeight = TreeSkeletonUtility.resolveMatureHeight(treeHandle, seed);
        this.frozenAge = Float.NaN;
        this.altered = false;
        this.age = resolveAge(currentDay);
        this.growthStage = toStage(age);

        this.treeSkeletonStruct = null;
        this.severs = null;
        this.brokenLeaves = null;
        this.carves = null;
        this.treeShapeStruct = null;
    }

    // Wounds \\

    // Main thread
    public synchronized void addCarve(TreeCarveStruct treeCarveStruct, double currentDay) {

        realize();
        freeze(currentDay);

        TreeCarveStruct[] grown = new TreeCarveStruct[carves.length + 1];

        System.arraycopy(carves, 0, grown, 0, carves.length);
        grown[carves.length] = treeCarveStruct;

        this.carves = grown;
        this.altered = true;
        this.treeShapeStruct = treeShapeStruct.withCarves(grown);
    }

    // Main thread
    public synchronized TreeShapeStruct sever(int segment, float share, double currentDay) {

        realize();
        freeze(currentDay);

        TreeShapeStruct pieceTreeShapeStruct = TreeShapeUtility.extract(
                treeHandle, seed, treeSkeletonStruct, frozenAge, severs, brokenLeaves, segment, share, carves);
        float[] cut = severs.clone();

        cut[segment] = Math.min(cut[segment], share);

        this.severs = cut;
        this.altered = true;
        this.treeShapeStruct =
                TreeShapeUtility.evaluate(treeHandle, seed, treeSkeletonStruct, frozenAge, cut, brokenLeaves, carves);

        return pieceTreeShapeStruct;
    }

    // Main thread
    public synchronized void breakLeaf(int leaf, double currentDay) {

        realize();

        boolean[] broken = brokenLeaves.clone();

        broken[leaf] = true;

        this.brokenLeaves = broken;
        this.altered = true;
        this.age = resolveAge(currentDay);
        this.treeShapeStruct =
                TreeShapeUtility.evaluate(treeHandle, seed, treeSkeletonStruct, age, severs, broken, carves);
    }

    private void freeze(double currentDay) {
        if (Float.isNaN(frozenAge))
            this.frozenAge = resolveAge(currentDay);
    }

    public boolean isWounded() {
        return !Float.isNaN(frozenAge);
    }

    public boolean isAltered() {
        return altered;
    }

    // Accessible \\

    public TreeHandle getTreeHandle() {
        return treeHandle;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public long getAnchorX() {
        return anchorX;
    }

    public long getAnchorZ() {
        return anchorZ;
    }

    public int getBaseY() {
        return baseY;
    }

    public long getSeed() {
        return seed;
    }

    public boolean isPlanted() {
        return planted;
    }

    // The chunk its root stands in
    public long getRootChunkCoordinate() {
        return rootChunkCoordinate;
    }

    public float getMatureHeight() {
        return matureHeight;
    }

    public boolean isDetailed() {
        return lod == WorldSetting.TREE_LOD_FULL;
    }

    public int getLod() {
        return lod;
    }

    public void setLod(int lod) {
        this.lod = lod;
    }

    public float getAge() {
        return age;
    }

    public int getGrowthStage() {
        return growthStage;
    }

    public TreeShapeStruct getShape() {

        TreeShapeStruct currentTreeShapeStruct = treeShapeStruct;

        if (currentTreeShapeStruct == null)
            currentTreeShapeStruct = realize();

        used = true;

        return currentTreeShapeStruct;
    }

    public long getRegistryKey() {
        return registryKey;
    }

    public int getReferences() {
        return references;
    }

    public void setReferences(int references) {
        this.references = references;
    }

    public boolean visit(int stamp) {

        if (queryStamp == stamp)
            return false;

        queryStamp = stamp;

        return true;
    }
}
