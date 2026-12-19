package application.bootstrap.worldpipeline.util;

import java.util.Arrays;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeCarveStruct;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeLeafStruct;
import application.bootstrap.worldpipeline.tree.TreeModelStruct;
import application.bootstrap.worldpipeline.tree.TreeNodeStruct;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.tree.TreeSkeletonStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class TreeShapeUtility extends EngineUtility {

    /*
     * Turns a grown skeleton into the shape that stands at one age. A tree
     * grows as its mature self in miniature, scaled up from a sapling's
     * height, while every branch appears at its birth and lengthens over a
     * short span; a fork only sprouts once the stretch of its parent it sets
     * out from has grown. Severs, one share of each segment's length kept, cut
     * a segment short with a flat end and drop everything that set out beyond
     * the cut. extract() gives the piece one cut frees — the rest of the
     * severed segment and everything growing from it — so a felled trunk or a
     * lopped limb carries exactly the wood and leaves the tree just lost. The
     * standing segments are laid out as block nodes, and each leaf cluster is
     * kept by the species' density and given the accent by its chance, both
     * rolled from the tree's seed and the cluster, so a cluster keeps its
     * look as the tree grows and loses limbs. evaluateModel() reads the same
     * wood and leaves off a skeleton nothing has cut, without laying out its
     * nodes, each segment linked to the one it sets out from and each cluster
     * to the segment it hangs on, for a tree drawn coarser than in full.
     */

    // Build \\

    private static TreeShapeStruct buildShape(
            TreeHandle treeHandle,
            long seed,
            TreeSkeletonStruct treeSkeletonStruct,
            float[] grown,
            float scale,
            float[] severs,
            boolean[] brokenLeaves,
            int cutRoot,
            float cutShare,
            TreeCarveStruct[] carves) {

        int segmentCount = 0;
        int leafCount = 0;

        for (int segment = 0; segment < grown.length; segment++)
            if (grown[segment] > 0f)
                segmentCount++;

        for (int leaf = 0; leaf < treeSkeletonStruct.getLeafCount(); leaf++)
            if (isLeafAlive(treeHandle, seed, treeSkeletonStruct, grown, severs, brokenLeaves, leaf))
                leafCount++;

        float[] startX = new float[segmentCount];
        float[] startY = new float[segmentCount];
        float[] startZ = new float[segmentCount];
        float[] endX = new float[segmentCount];
        float[] endY = new float[segmentCount];
        float[] endZ = new float[segmentCount];
        float[] startRadius = new float[segmentCount];
        float[] endRadius = new float[segmentCount];
        int[] sourceSegment = new int[segmentCount];
        float[] sourceStart = new float[segmentCount];
        float[] sourceEnd = new float[segmentCount];
        int[] depth = new int[segmentCount];
        boolean[] cutStart = new boolean[segmentCount];
        boolean[] cutEnd = new boolean[segmentCount];
        int index = 0;

        for (int segment = 0; segment < grown.length; segment++) {

            float share = grown[segment];

            if (share <= 0f)
                continue;

            float from = segment == cutRoot ? cutShare : 0f;

            startX[index] = scale
                    * along(treeSkeletonStruct.getStartX(segment), treeSkeletonStruct.getEndX(segment), from);
            startY[index] = scale
                    * along(treeSkeletonStruct.getStartY(segment), treeSkeletonStruct.getEndY(segment), from);
            startZ[index] = scale
                    * along(treeSkeletonStruct.getStartZ(segment), treeSkeletonStruct.getEndZ(segment), from);
            endX[index] = scale
                    * along(treeSkeletonStruct.getStartX(segment), treeSkeletonStruct.getEndX(segment), share);
            endY[index] = scale
                    * along(treeSkeletonStruct.getStartY(segment), treeSkeletonStruct.getEndY(segment), share);
            endZ[index] = scale
                    * along(treeSkeletonStruct.getStartZ(segment), treeSkeletonStruct.getEndZ(segment), share);
            startRadius[index] = Math.max(WorldSetting.TREE_MIN_RADIUS_BLOCKS,
                    scale
                    * along(treeSkeletonStruct.getStartRadius(segment), treeSkeletonStruct.getEndRadius(segment),
                    from));
            endRadius[index] = Math.max(WorldSetting.TREE_MIN_RADIUS_BLOCKS,
                    scale
                    * along(treeSkeletonStruct.getStartRadius(segment), treeSkeletonStruct.getEndRadius(segment),
                    share));
            sourceSegment[index] = segment;
            sourceStart[index] = from;
            sourceEnd[index] = share;
            depth[index] = treeSkeletonStruct.getDepth(segment);
            cutStart[index] = segment == cutRoot;
            cutEnd[index] = severs[segment] < 1f && share >= severs[segment];
            index++;
        }

        float[] leafX = new float[leafCount];
        float[] leafY = new float[leafCount];
        float[] leafZ = new float[leafCount];
        float[] leafRadiusH = new float[leafCount];
        float[] leafRadiusV = new float[leafCount];
        boolean[] leafAccent = new boolean[leafCount];
        float[] leafSeed = new float[leafCount];
        int[] leafSource = new int[leafCount];
        TreeLeafStruct leavesTreeLeafStruct = treeHandle.getLeaves();
        float minLeafRadius = WorldSetting.TREE_MIN_LEAF_RADIUS_BLOCKS;

        index = 0;

        for (int leaf = 0; leaf < treeSkeletonStruct.getLeafCount(); leaf++) {

            if (!isLeafAlive(treeHandle, seed, treeSkeletonStruct, grown, severs, brokenLeaves, leaf))
                continue;

            leafX[index] = scale * treeSkeletonStruct.getLeafX(leaf);
            leafY[index] = scale * treeSkeletonStruct.getLeafY(leaf);
            leafZ[index] = scale * treeSkeletonStruct.getLeafZ(leaf);
            leafRadiusH[index] = Math.max(minLeafRadius, scale * treeSkeletonStruct.getLeafRadiusH(leaf));
            leafRadiusV[index] = Math.max(minLeafRadius, scale * treeSkeletonStruct.getLeafRadiusV(leaf));
            leafAccent[index] = rollLeaf(seed, WorldSetting.TREE_LEAF_ACCENT_SALT, leaf)
                    < leavesTreeLeafStruct.getAccentChance();
            leafSeed[index] = rollLeaf(seed, WorldSetting.TREE_LEAF_SEED_SALT, leaf);
            leafSource[index] = leaf;
            index++;
        }

        TreeNodeStruct treeNodeStruct = TreeNodeUtility.layOut(
                segmentCount, startX, startY, startZ, endX, endY, endZ, startRadius, endRadius, cutStart, cutEnd);

        return new TreeShapeStruct(
                treeHandle, seed,
                segmentCount, startX, startY, startZ, endX, endY, endZ, startRadius, endRadius,
                sourceSegment, sourceStart, sourceEnd, depth, cutStart, cutEnd, treeNodeStruct,
                leafCount, leafX, leafY, leafZ, leafRadiusH, leafRadiusV, leafAccent, leafSeed, leafSource,
                carves);
    }

    private static boolean isLeafAlive(
            TreeHandle treeHandle,
            long seed,
            TreeSkeletonStruct treeSkeletonStruct,
            float[] grown,
            float[] severs,
            boolean[] brokenLeaves,
            int leaf) {

        int segment = treeSkeletonStruct.getLeafSegment(leaf);

        return !brokenLeaves[leaf] && grown[segment] >= 1f - WorldSetting.TREE_SHARE_EPSILON && severs[segment] >= 1f
                && rollLeaf(seed, WorldSetting.TREE_LEAF_KEEP_SALT, leaf) < treeHandle.getLeaves().getDensity();
    }

    private static float rollLeaf(long seed, long salt, int leaf) {
        return BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(seed ^ salt, leaf, 0));
    }

    // Scale \\

    public static float resolveScale(TreeSkeletonStruct treeSkeletonStruct, float age) {
        return resolveScale(treeSkeletonStruct.getMatureHeight(), age);
    }

    public static float resolveScale(float matureHeight, float age) {

        float saplingShare = Math.min(1f, WorldSetting.TREE_SAPLING_HEIGHT_BLOCKS
                / Math.max(matureHeight, WorldSetting.TREE_MIN_SEGMENT_BLOCKS));
        float growth = (float) Math.pow(clamp01(age), WorldSetting.TREE_GROWTH_CURVE);

        return saplingShare + (1f - saplingShare) * growth;
    }

    public static float resolveCrownRadius(TreeHandle treeHandle, float matureHeight, float scale) {

        float heightShare = matureHeight / Math.max(treeHandle.getTrunk().getMaxHeightBlocks(),
                WorldSetting.TREE_MIN_SEGMENT_BLOCKS);
        float leafRadius = treeHandle.getLeaves().getRadiusBlocks() * scale;

        return Math.max(leafRadius,
                treeHandle.getReachBlocks() * heightShare * scale * WorldSetting.TREE_IMPOSTOR_CROWN_REACH_SHARE);
    }

    public static boolean[] createBrokenLeaves(TreeSkeletonStruct treeSkeletonStruct) {
        return new boolean[treeSkeletonStruct.getLeafCount()];
    }

    public static float[] createSevers(TreeSkeletonStruct treeSkeletonStruct) {

        float[] severs = new float[treeSkeletonStruct.getSegmentCount()];

        Arrays.fill(severs, 1f);

        return severs;
    }

    // Evaluate \\

    // Everything still standing at an age
    public static TreeShapeStruct evaluate(
            TreeHandle treeHandle,
            long seed,
            TreeSkeletonStruct treeSkeletonStruct,
            float age,
            float[] severs,
            boolean[] brokenLeaves,
            TreeCarveStruct[] carves) {

        float[] grown = computeGrowth(treeSkeletonStruct, age, severs);

        return buildShape(
                treeHandle, seed, treeSkeletonStruct, grown, resolveScale(treeSkeletonStruct, age), severs,
                brokenLeaves,
                EngineSetting.INDEX_NOT_FOUND, 0f, carves);
    }

    public static TreeShapeStruct extract(
            TreeHandle treeHandle,
            long seed,
            TreeSkeletonStruct treeSkeletonStruct,
            float age,
            float[] severs,
            boolean[] brokenLeaves,
            int root,
            float rootShare,
            TreeCarveStruct[] carves) {

        float[] grown = computeGrowth(treeSkeletonStruct, age, severs);

        for (int segment = 0; segment < grown.length; segment++)
            if (segment != root && !treeSkeletonStruct.isDescendant(segment, root))
                grown[segment] = -1f;

        if (grown[root] <= rootShare)
            grown[root] = -1f;

        return buildShape(
                treeHandle, seed, treeSkeletonStruct, grown, resolveScale(treeSkeletonStruct, age), severs,
                brokenLeaves,
                root, rootShare, carves);
    }

    public static void evaluateModel(
            TreeHandle treeHandle,
            long seed,
            TreeSkeletonStruct treeSkeletonStruct,
            float age,
            TreeModelStruct treeModelStruct) {

        float[] grown = treeModelStruct.getGrowth();
        float[] severs = treeModelStruct.getSevers();
        boolean[] brokenLeaves = treeModelStruct.getBrokenLeaves();
        float scale = resolveScale(treeSkeletonStruct, age);
        float minLeafRadius = WorldSetting.TREE_MIN_LEAF_RADIUS_BLOCKS;
        float accentChance = treeHandle.getLeaves().getAccentChance();

        computeGrowth(treeSkeletonStruct, age, severs, grown);

        for (int segment = 0; segment < treeSkeletonStruct.getSegmentCount(); segment++) {

            float share = grown[segment];

            if (share <= 0f)
                continue;

            treeModelStruct.setSegmentOfSource(segment, treeModelStruct.getSegmentCount());
            treeModelStruct.addSegment(
                    scale * treeSkeletonStruct.getStartX(segment),
                    scale * treeSkeletonStruct.getStartY(segment),
                    scale * treeSkeletonStruct.getStartZ(segment),
                    scale * along(treeSkeletonStruct.getStartX(segment), treeSkeletonStruct.getEndX(segment), share),
                    scale * along(treeSkeletonStruct.getStartY(segment), treeSkeletonStruct.getEndY(segment), share),
                    scale * along(treeSkeletonStruct.getStartZ(segment), treeSkeletonStruct.getEndZ(segment), share),
                    Math.max(WorldSetting.TREE_MIN_RADIUS_BLOCKS, scale * treeSkeletonStruct.getStartRadius(segment)),
                    Math.max(WorldSetting.TREE_MIN_RADIUS_BLOCKS, scale * along(
                            treeSkeletonStruct.getStartRadius(segment), treeSkeletonStruct.getEndRadius(segment),
                            share)),
                    treeSkeletonStruct.getDepth(segment),
                    treeModelStruct.getSegmentOfSource(treeSkeletonStruct.getParent(segment)));
        }

        for (int leaf = 0; leaf < treeSkeletonStruct.getLeafCount(); leaf++) {

            if (!isLeafAlive(treeHandle, seed, treeSkeletonStruct, grown, severs, brokenLeaves, leaf))
                continue;

            treeModelStruct.addLeaf(
                    scale * treeSkeletonStruct.getLeafX(leaf),
                    scale * treeSkeletonStruct.getLeafY(leaf),
                    scale * treeSkeletonStruct.getLeafZ(leaf),
                    Math.max(minLeafRadius, scale * treeSkeletonStruct.getLeafRadiusH(leaf)),
                    Math.max(minLeafRadius, scale * treeSkeletonStruct.getLeafRadiusV(leaf)),
                    rollLeaf(seed, WorldSetting.TREE_LEAF_SEED_SALT, leaf),
                    rollLeaf(seed, WorldSetting.TREE_LEAF_ACCENT_SALT, leaf) < accentChance,
                    treeModelStruct.getSegmentOfSource(treeSkeletonStruct.getLeafSegment(leaf)));
        }
    }

    // Growth \\

    private static float[] computeGrowth(TreeSkeletonStruct treeSkeletonStruct, float age, float[] severs) {

        float[] grown = new float[treeSkeletonStruct.getSegmentCount()];

        computeGrowth(treeSkeletonStruct, age, severs, grown);

        return grown;
    }

    private static void computeGrowth(TreeSkeletonStruct treeSkeletonStruct, float age, float[] severs, float[] grown) {

        int count = treeSkeletonStruct.getSegmentCount();

        for (int segment = 0; segment < count; segment++) {

            grown[segment] = -1f;

            if (treeSkeletonStruct.getBirth(segment) > age)
                continue;

            int parent = treeSkeletonStruct.getParent(segment);

            if (parent != EngineSetting.INDEX_NOT_FOUND && (grown[parent] < 0f
                    || treeSkeletonStruct.getAttach(segment) > grown[parent] + WorldSetting.TREE_SHARE_EPSILON))
                continue;

            float share = treeSkeletonStruct.getDepth(segment) == 0
                    ? 1f
                    : clamp01((age - treeSkeletonStruct.getBirth(segment)) / WorldSetting.TREE_BRANCH_GROW_SPAN);

            share = Math.min(share, severs[segment]);

            if (share > WorldSetting.TREE_SHARE_EPSILON)
                grown[segment] = share;
        }
    }

    // Utility \\

    private static float along(float from, float to, float share) {
        return from + (to - from) * share;
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
