package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeTreeStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeSiteStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.TreeDistributionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.PlacementLatticeStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TreeSiteBranch extends BranchPackage {

    /*
     * Async — where the world roots its wild trees, the one answer chunk
     * placement and distant terrain both read, on whichever thread asks. The
     * biomes around a region are sampled first, so only the kinds of tree
     * they grow are walked. Each kind lays its placement cells over the
     * region: a scattered kind rolls one tree per cell, a clustered kind one
     * grove per cell spread inside its cluster radius, and a field kind a
     * tree in nearly every cell, thinned by a slow patch noise into woods and
     * clearings; a site stands only where its own biome holds its root and no
     * settlement or road claims the ground around it. Every tree then keeps a
     * clearance around its root, and of two sites closer than their
     * clearances together only the one that outranks the other stands, so no
     * two trees ever root inside one another however their kinds and groves
     * overlap. A site is judged against every site within a full clearance of
     * it, rolled past the region asked for, and every roll is a pure function
     * of the world seed, the tree and the place, so every caller asking about
     * one site finds the same answer on its own. Sites are handed back from
     * the thread's own scratch, read before its next search. The region is
     * given in a home chunk's coordinates and every site comes back in them;
     * on a globe each cell is the face cell it truly is (PlacementLatticeStruct)
     * and every biome, claim and seed is read where the site truly stands.
     */

    // Internal
    private TreeManager treeManager;
    private BiomeManager biomeManager;
    private SettlementManager settlementManager;
    private TreeSiteAsyncContainer treeSiteAsyncContainer;

    // Internal \\

    @Override
    protected void create() {
        this.treeSiteAsyncContainer = create(TreeSiteAsyncContainer.class);
    }

    @Override
    protected void get() {

        this.treeManager = get(TreeManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.settlementManager = get(SettlementManager.class);
    }

    // Sites \\

    void collectSites(
            SurfacePointStruct homeSurfacePointStruct,
            long minX,
            long minZ,
            long maxX,
            long maxZ,
            ObjectArrayList<TreeSiteStruct> out) {

        TreeSiteAsyncContainer scratch = treeSiteAsyncContainer.getInstance();
        int margin = (int) Math.ceil(treeManager.getMaxClearanceBlocks() * EngineSetting.HALVES_PER_WHOLE_FLOAT);

        scratch.reset();
        scratch.worldHandle = homeSurfacePointStruct.getWorldHandle();
        scratch.surfacePointStruct.copyHome(homeSurfacePointStruct);
        scratch.placementLatticeStruct.setHome(homeSurfacePointStruct);
        scratch.minX = minX - margin;
        scratch.minZ = minZ - margin;
        scratch.spanX = (int) (maxX - minX + 1) + margin * EngineSetting.HALVES_PER_WHOLE;
        scratch.spanZ = (int) (maxZ - minZ + 1) + margin * EngineSetting.HALVES_PER_WHOLE;

        out.clear();
        gatherBiomes(scratch);

        for (int i = 0; i < scratch.biomes.size(); i++) {

            BiomeHandle biomeHandle = scratch.biomes.get(i);
            ObjectArrayList<BiomeTreeStruct> kinds = biomeHandle.getTrees();

            for (int k = 0; k < kinds.size(); k++)
                placeKind(scratch, biomeHandle, kinds.get(k));
        }

        bucketSites(scratch, Math.max(margin, 1));

        for (int i = 0; i < scratch.siteCount; i++) {

            TreeSiteStruct treeSiteStruct = scratch.sites.get(i);

            if (!isInside(treeSiteStruct, margin, scratch.spanX - margin, scratch.spanZ - margin)
                    || !stands(scratch, i))
                continue;

            treeSiteStruct.setAge(resolveWildAge(treeSiteStruct));
            out.add(treeSiteStruct);
        }
    }

    private void gatherBiomes(TreeSiteAsyncContainer scratch) {

        int spread = WorldSetting.BIOME_MAX_TREE_CLUSTER_RADIUS_BLOCKS;
        int spacing = WorldSetting.TREE_BIOME_SAMPLE_SPACING_BLOCKS;
        long firstX = Math.floorDiv(scratch.minX - spread, spacing) * spacing;
        long firstZ = Math.floorDiv(scratch.minZ - spread, spacing) * spacing;
        long lastX = scratch.minX + scratch.spanX + spread;
        long lastZ = scratch.minZ + scratch.spanZ + spread;

        for (long z = firstZ; z <= lastZ; z += spacing)
            for (long x = firstX; x <= lastX; x += spacing) {

                biomeManager.sampleBiomeField(
                        scratch.surfacePointStruct.resolve(
                                WorldWrapUtility.wrapBlockX(scratch.worldHandle, x),
                                WorldWrapUtility.wrapBlockZ(scratch.worldHandle, z)),
                        scratch.biomeBlendStruct);

                BiomeHandle biomeHandle = scratch.biomeBlendStruct.getDominantBiome();

                if (biomeHandle != null && !biomeHandle.getTrees().isEmpty()
                        && scratch.biomeIDs.add(biomeHandle.getBiomeID()))
                    scratch.biomes.add(biomeHandle);
            }
    }

    // Kind \\

    private void placeKind(TreeSiteAsyncContainer scratch, BiomeHandle biomeHandle, BiomeTreeStruct biomeTreeStruct) {

        TreeHandle treeHandle = treeManager.findTreeHandle(biomeTreeStruct.getTreeName());

        if (treeHandle == null)
            return;

        int spread = (int) Math.ceil(biomeTreeStruct.getSpreadBlocks());
        int spacing = biomeTreeStruct.getSpacingBlocks();
        float clearance = TreeDistributionUtility.resolveClearance(treeHandle);

        scratch.placementLatticeStruct.configure(spacing);
        scratch.placementLatticeStruct.collectCells(
                scratch.minX - spread, scratch.minZ - spread,
                scratch.minX + scratch.spanX - 1 + spread, scratch.minZ + scratch.spanZ - 1 + spread,
                scratch.cellsX, scratch.cellsZ);

        for (int indexZ = 0; indexZ < scratch.cellsZ.size(); indexZ++)
            for (int indexX = 0; indexX < scratch.cellsX.size(); indexX++)
                placeCell(scratch, biomeHandle, biomeTreeStruct, treeHandle, clearance, scratch.cellsX.getInt(indexX),
                        scratch.cellsZ.getInt(indexZ));
    }

    private void placeCell(
            TreeSiteAsyncContainer scratch,
            BiomeHandle biomeHandle,
            BiomeTreeStruct biomeTreeStruct,
            TreeHandle treeHandle,
            float clearance,
            int latticeX,
            int latticeZ) {

        PlacementLatticeStruct placementLatticeStruct = scratch.placementLatticeStruct;

        placementLatticeStruct.resolveCell(latticeX, latticeZ);

        int cellX = placementLatticeStruct.getKeyX();
        int cellZ = placementLatticeStruct.getKeyZ();
        float offsetRollX = roll(scratch, biomeTreeStruct, cellX, cellZ, WorldSetting.TREE_OFFSET_X_SALT);
        float offsetRollZ = roll(scratch, biomeTreeStruct, cellX, cellZ, WorldSetting.TREE_OFFSET_Z_SALT);
        long anchorX = placementLatticeStruct.anchorX(offsetRollX, offsetRollZ, 0);
        long anchorZ = placementLatticeStruct.anchorZ(offsetRollX, offsetRollZ, 0);
        float chanceRoll = roll(scratch, biomeTreeStruct, cellX, cellZ, WorldSetting.TREE_CHANCE_SALT);

        switch (biomeTreeStruct.getDistribution()) {
            case SCATTERED -> {
                if (chanceRoll < biomeTreeStruct.getChance())
                    placeSite(scratch, biomeHandle, treeHandle, clearance, anchorX, anchorZ);
            }
            case FIELD -> {
                if (chanceRoll < biomeTreeStruct.getChance()
                        && TreeDistributionUtility.isInPatch(
                                scratch.worldHandle.getSeed(), biomeTreeStruct,
                                scratch.surfacePointStruct.resolve(anchorX, anchorZ)))
                    placeSite(scratch, biomeHandle, treeHandle, clearance, anchorX, anchorZ);
            }
            case CLUSTERED -> {
                if (chanceRoll < biomeTreeStruct.getChance())
                    placeCluster(scratch, biomeHandle, biomeTreeStruct, treeHandle, clearance, cellX, cellZ, anchorX,
                            anchorZ);
            }
        }
    }

    private void placeCluster(
            TreeSiteAsyncContainer scratch,
            BiomeHandle biomeHandle,
            BiomeTreeStruct biomeTreeStruct,
            TreeHandle treeHandle,
            float clearance,
            int cellX,
            int cellZ,
            long centerX,
            long centerZ) {

        int range = biomeTreeStruct.getMaxClusterTrees() - biomeTreeStruct.getMinClusterTrees() + 1;
        int count = biomeTreeStruct.getMinClusterTrees() + Math.min(range - 1,
                (int) (roll(scratch, biomeTreeStruct, cellX, cellZ, WorldSetting.TREE_CLUSTER_COUNT_SALT) * range));

        for (int i = 0; i < count; i++) {

            long salt = WorldSetting.TREE_CLUSTER_SPREAD_SALT * (i + 1);
            float distance = biomeTreeStruct.getClusterRadiusBlocks()
                    * (float) Math.sqrt(roll(scratch, biomeTreeStruct, cellX, cellZ, salt));
            double angle = roll(scratch, biomeTreeStruct, cellX, cellZ, salt ^ WorldSetting.TREE_CLUSTER_ANGLE_SALT)
                    * Math.PI * EngineSetting.HALVES_PER_WHOLE_DOUBLE;

            double spreadX = Math.cos(angle) * distance;
            double spreadZ = Math.sin(angle) * distance;

            placeSite(scratch, biomeHandle, treeHandle, clearance,
                    centerX + Math.round(scratch.placementLatticeStruct.turnToChartX(spreadX, spreadZ)),
                    centerZ + Math.round(scratch.placementLatticeStruct.turnToChartZ(spreadX, spreadZ)));
        }
    }

    // Site \\

    private void placeSite(
            TreeSiteAsyncContainer scratch,
            BiomeHandle biomeHandle,
            TreeHandle treeHandle,
            float clearance,
            long rawAnchorX,
            long rawAnchorZ) {

        WorldHandle worldHandle = scratch.worldHandle;
        long anchorX = WorldWrapUtility.wrapBlockX(worldHandle, rawAnchorX);
        long anchorZ = WorldWrapUtility.wrapBlockZ(worldHandle, rawAnchorZ);
        int relativeX = (int) WorldWrapUtility.wrappedBlockDeltaX(worldHandle, anchorX, scratch.minX);
        int relativeZ = (int) WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, anchorZ, scratch.minZ);

        if (relativeX < 0 || relativeX >= scratch.spanX || relativeZ < 0 || relativeZ >= scratch.spanZ)
            return;

        if (scratch.siteKeys.contains(TreeInstance.toRegistryKey(anchorX, anchorZ, treeHandle.getTreeID())))
            return;

        SurfacePointStruct surfacePointStruct = scratch.surfacePointStruct.resolve(
                anchorX + WorldSetting.BLOCK_CENTER_OFFSET, anchorZ + WorldSetting.BLOCK_CENTER_OFFSET);

        biomeManager.sampleBiomeField(surfacePointStruct, scratch.biomeBlendStruct);

        BiomeHandle anchorBiomeHandle = scratch.biomeBlendStruct.getDominantBiome();

        if (anchorBiomeHandle == null || anchorBiomeHandle.getBiomeID() != biomeHandle.getBiomeID())
            return;

        if (settlementManager.isClaimedOrFelled(
                worldHandle,
                surfacePointStruct.getCanonicalX(),
                surfacePointStruct.getCanonicalZ(),
                WorldSetting.SETTLEMENT_TREE_CLEARANCE_BLOCKS))
            return;

        TreeSiteStruct treeSiteStruct = scratch.nextSite();

        treeSiteStruct.set(treeHandle, anchorX, anchorZ, relativeX, relativeZ, clearance,
                resolveWildSeed(
                        worldHandle, treeHandle,
                        (long) Math.floor(surfacePointStruct.getCanonicalX()),
                        (long) Math.floor(surfacePointStruct.getCanonicalZ())));
        scratch.siteKeys.add(treeSiteStruct.getRegistryKey());
    }

    private boolean isInside(TreeSiteStruct treeSiteStruct, int min, int maxX, int maxZ) {
        return treeSiteStruct.getRelativeX() >= min && treeSiteStruct.getRelativeX() < maxX
                && treeSiteStruct.getRelativeZ() >= min && treeSiteStruct.getRelativeZ() < maxZ;
    }

    // Room \\

    private void bucketSites(TreeSiteAsyncContainer scratch, int bucketSize) {

        scratch.prepareBuckets(bucketSize);

        for (int i = 0; i < scratch.siteCount; i++) {

            TreeSiteStruct treeSiteStruct = scratch.sites.get(i);
            int relativeX = treeSiteStruct.getRelativeX();
            int relativeZ = treeSiteStruct.getRelativeZ();
            int bucket = relativeZ / bucketSize * scratch.bucketsX + relativeX / bucketSize;

            scratch.bucketRelativeX[i] = relativeX;
            scratch.bucketRelativeZ[i] = relativeZ;
            scratch.bucketClearanceBlocks[i] = treeSiteStruct.getClearanceBlocks();
            scratch.bucketNext[i] = scratch.bucketHeads[bucket];
            scratch.bucketHeads[bucket] = i;
        }
    }

    private boolean stands(TreeSiteAsyncContainer scratch, int index) {

        int relativeX = scratch.bucketRelativeX[index];
        int relativeZ = scratch.bucketRelativeZ[index];
        float clearanceBlocks = scratch.bucketClearanceBlocks[index];
        int bucketX = relativeX / scratch.bucketSize;
        int bucketZ = relativeZ / scratch.bucketSize;
        int lastX = Math.min(bucketX + 1, scratch.bucketsX - 1);
        int lastZ = Math.min(bucketZ + 1, scratch.bucketsZ - 1);

        for (int z = Math.max(bucketZ - 1, 0); z <= lastZ; z++)
            for (int x = Math.max(bucketX - 1, 0); x <= lastX; x++)
                for (int other = scratch.bucketHeads[z * scratch.bucketsX + x];
                        other != EngineSetting.INDEX_NOT_FOUND;
                        other = scratch.bucketNext[other])
                    if (other != index && crowds(scratch, other, relativeX, relativeZ, clearanceBlocks)
                            && scratch.sites.get(other).outranks(scratch.sites.get(index)))
                        return false;

        return true;
    }

    private boolean crowds(
            TreeSiteAsyncContainer scratch,
            int other,
            int relativeX,
            int relativeZ,
            float clearanceBlocks) {

        int deltaX = scratch.bucketRelativeX[other] - relativeX;
        int deltaZ = scratch.bucketRelativeZ[other] - relativeZ;
        float room = scratch.bucketClearanceBlocks[other] + clearanceBlocks;

        return deltaX * deltaX + deltaZ * deltaZ < room * room;
    }

    // Growth \\

    private long resolveWildSeed(WorldHandle worldHandle, TreeHandle treeHandle, long anchorX, long anchorZ) {
        return BiomeFieldUtility.hashCell(
                worldHandle.getSeed() ^ WorldSetting.TREE_SEED_SALT
                        ^ (treeHandle.getNameSeed() * WorldSetting.CONSTRUCT_NAME_SEED_MULTIPLIER),
                (int) anchorX, (int) anchorZ);
    }

    private float resolveWildAge(TreeSiteStruct treeSiteStruct) {

        TreeHandle treeHandle = treeSiteStruct.getTreeHandle();
        float ageRoll = BiomeFieldUtility.hash01(treeSiteStruct.getSeed() ^ WorldSetting.TREE_AGE_SALT);

        return treeHandle.getGrowth().getWildMinAge()
                + (treeHandle.getGrowth().getWildMaxAge() - treeHandle.getGrowth().getWildMinAge()) * ageRoll;
    }

    // Utility \\

    private float roll(
            TreeSiteAsyncContainer scratch,
            BiomeTreeStruct biomeTreeStruct,
            int cellX,
            int cellZ,
            long salt) {
        return ConstructPlacementUtility.rollCell(
                scratch.worldHandle.getSeed() ^ WorldSetting.TREE_PLACEMENT_SALT, biomeTreeStruct.getNameSeed(),
                cellX, cellZ, salt);
    }
}
