package application.bootstrap.geometrypipeline.dynamicgeometrymanager.util;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeModelStruct;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.util.TreeImpostorUtility;
import application.bootstrap.worldpipeline.util.TreeLodUtility;
import application.bootstrap.worldpipeline.util.TreeShapeUtility;
import application.bootstrap.worldpipeline.util.TreeSkeletonUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public final class TreeModelUtility extends EngineUtility {

    /*
     * Draws a tree at a coarse level of the LOD ladder, in the very bark and
     * leaf layouts and materials the grown tree uses, so it keeps its place,
     * its lean and its crown as it passes from one level to the next. A level
     * of its own reads what stands of the tree: its own shape when an axe or
     * a hand altered it, so a stump stands as a stump, or else the skeleton
     * its seed grows, evaluated at its age in a thread's scratch and never
     * kept. Its leaf clusters merge by the cells of a lattice laid over the
     * crown, coarser each level, each cell drawn as one cluster reaching over
     * the clusters it holds. Its wood is judged against the same cells: a
     * limb is drawn while it is as thick as its level's girth or while any
     * cluster it carries lies past half a cell from where it sets out, and
     * the limb it sets out from is drawn whenever it is, so every cluster
     * drawn lies within the reach of drawn wood and none ever floats, on a
     * sapling and a giant alike. The trunk is laid as boxes of bark, one box
     * running on up the trunk while the trunk keeps within its width and
     * girth, and every limb drawn as short boxes stepping along it. From the
     * shared level on a tree nothing has altered whose species has an
     * impostor is drawn by TreeImpostorRenderSystem instead, so nothing is
     * laid for it here. Positions are in blocks of the caller's frame.
     */

    // Emit \\

    public static void emit(
            TreeInstance treeInstance,
            float rootX,
            float rootZ,
            int lod,
            TreeModelStruct treeModelStruct,
            FloatArrayList bark,
            FloatArrayList leaves) {

        if (TreeLodUtility.isImpostor(treeInstance.getTreeHandle(), lod, treeInstance.isAltered()))
            return;

        int level = TreeLodUtility.toLevel(lod);

        treeModelStruct.clear();

        if (treeInstance.isAltered())
            gatherShape(treeInstance.getShape(), treeModelStruct);
        else
            gatherSeed(treeInstance.getTreeHandle(), treeInstance.getSeed(), treeInstance.getAge(), treeModelStruct);

        emitLevel(treeInstance.getTreeHandle(), treeModelStruct, rootX, treeInstance.getBaseY(), rootZ, level, bark,
                leaves);
    }

    public static void emitSite(
            TreeHandle treeHandle,
            long seed,
            float age,
            float rootX,
            float rootY,
            float rootZ,
            int lod,
            TreeModelStruct treeModelStruct,
            FloatArrayList bark,
            FloatArrayList leaves) {

        if (TreeLodUtility.isImpostor(treeHandle, lod, false))
            return;

        treeModelStruct.clear();
        gatherSeed(treeHandle, seed, age, treeModelStruct);
        emitLevel(treeHandle, treeModelStruct, rootX, rootY, rootZ, TreeLodUtility.toLevel(lod), bark, leaves);
    }

    public static void emitShape(
            TreeShapeStruct treeShapeStruct,
            float rootX,
            float rootY,
            float rootZ,
            TreeModelStruct treeModelStruct,
            FloatArrayList bark,
            FloatArrayList leaves) {

        treeModelStruct.clear();
        gatherShape(treeShapeStruct, treeModelStruct);
        emitLevel(treeShapeStruct.getTreeHandle(), treeModelStruct, rootX, rootY, rootZ,
                WorldSetting.TREE_LOD_FULL + 1, bark, leaves);
    }

    private static void emitLevel(
            TreeHandle treeHandle,
            TreeModelStruct treeModelStruct,
            float rootX,
            float rootY,
            float rootZ,
            int level,
            FloatArrayList bark,
            FloatArrayList leaves) {

        float cellSize = resolveCellSize(treeModelStruct, level);

        judgeWood(treeModelStruct, level, cellSize);
        emitTrunk(treeHandle, treeModelStruct, rootX, rootY, rootZ, bark);
        emitLimbs(treeHandle, treeModelStruct, rootX, rootY, rootZ, bark);
        emitCrown(treeHandle, treeModelStruct, rootX, rootY, rootZ, level, cellSize, leaves);
    }

    // Gather \\

    private static void gatherSeed(TreeHandle treeHandle, long seed, float age, TreeModelStruct treeModelStruct) {

        TreeSkeletonUtility.grow(treeHandle, seed, treeModelStruct.getSkeleton());
        TreeShapeUtility.evaluateModel(treeHandle, seed, treeModelStruct.getSkeleton(), age, treeModelStruct);
    }

    private static void gatherShape(TreeShapeStruct treeShapeStruct, TreeModelStruct treeModelStruct) {

        TreeSkeletonUtility.grow(treeShapeStruct.getTreeHandle(), treeShapeStruct.getSeed(),
                treeModelStruct.getSkeleton());

        for (int segment = 0; segment < treeShapeStruct.getSegmentCount(); segment++) {

            int source = treeShapeStruct.getSourceSegment(segment);
            int previous = treeModelStruct.getSegmentOfSource(source);
            int parent = previous != EngineSetting.INDEX_NOT_FOUND
                    ? previous
                    : treeModelStruct.getSegmentOfSource(treeModelStruct.getSkeleton().getParent(source));

            treeModelStruct.setSegmentOfSource(source, treeModelStruct.getSegmentCount());
            treeModelStruct.addSegment(
                    treeShapeStruct.getStartX(segment), treeShapeStruct.getStartY(segment),
                    treeShapeStruct.getStartZ(segment),
                    treeShapeStruct.getEndX(segment), treeShapeStruct.getEndY(segment),
                    treeShapeStruct.getEndZ(segment),
                    treeShapeStruct.getStartRadius(segment), treeShapeStruct.getEndRadius(segment),
                    treeShapeStruct.getDepth(segment), parent);
        }

        for (int leaf = 0; leaf < treeShapeStruct.getLeafCount(); leaf++) {

            int leafSegment = treeModelStruct.getSkeleton().getLeafSegment(treeShapeStruct.getLeafSource(leaf));

            treeModelStruct.addLeaf(
                    treeShapeStruct.getLeafX(leaf), treeShapeStruct.getLeafY(leaf), treeShapeStruct.getLeafZ(leaf),
                    treeShapeStruct.getLeafRadiusH(leaf), treeShapeStruct.getLeafRadiusV(leaf),
                    treeShapeStruct.getLeafSeed(leaf), treeShapeStruct.isLeafAccent(leaf),
                    treeModelStruct.getSegmentOfSource(leafSegment));
        }
    }

    // Wood \\

    private static void judgeWood(TreeModelStruct treeModelStruct, int level, float cellSize) {

        treeModelStruct.resetCarry();

        for (int leaf = 0; leaf < treeModelStruct.getLeafCount(); leaf++)
            carryLeaf(treeModelStruct, leaf);

        float girth = TreeLodUtility.resolveGirth(level);
        float cover = cellSize * WorldSetting.TREE_LOD_COVER_SHARE;

        for (int segment = 0; segment < treeModelStruct.getSegmentCount(); segment++)
            treeModelStruct.setKept(segment, treeModelStruct.getDepth(segment) == 0
                    || treeModelStruct.getStartRadius(segment) >= girth
                    || treeModelStruct.getReach(segment) > cover);

        for (int segment = treeModelStruct.getSegmentCount() - 1; segment >= 0; segment--) {

            int parent = treeModelStruct.getParent(segment);

            if (treeModelStruct.isKept(segment) && parent != EngineSetting.INDEX_NOT_FOUND)
                treeModelStruct.setKept(parent, true);
        }
    }

    private static void carryLeaf(TreeModelStruct treeModelStruct, int leaf) {

        float leafX = treeModelStruct.getLeafX(leaf);
        float leafY = treeModelStruct.getLeafY(leaf);
        float leafZ = treeModelStruct.getLeafZ(leaf);
        float rim = treeModelStruct.getLeafRadiusH(leaf);

        for (int segment = treeModelStruct.getLeafSegment(leaf); segment != EngineSetting.INDEX_NOT_FOUND;
                segment = treeModelStruct.getParent(segment)) {

            float dx = leafX - treeModelStruct.getStartX(segment);
            float dy = leafY - treeModelStruct.getStartY(segment);
            float dz = leafZ - treeModelStruct.getStartZ(segment);
            float reach = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) - rim;

            if (reach > treeModelStruct.getReach(segment))
                treeModelStruct.setReach(segment, reach);
        }
    }

    // Trunk \\

    private static void emitTrunk(
            TreeHandle treeHandle,
            TreeModelStruct treeModelStruct,
            float rootX,
            float rootY,
            float rootZ,
            FloatArrayList bark) {

        int first = EngineSetting.INDEX_NOT_FOUND;
        int last = EngineSetting.INDEX_NOT_FOUND;

        for (int segment = 0; segment < treeModelStruct.getSegmentCount(); segment++) {

            if (treeModelStruct.getDepth(segment) != 0)
                continue;

            if (first != EngineSetting.INDEX_NOT_FOUND) {

                boolean joins = joins(treeModelStruct, last, segment);

                if (joins && keepsRun(treeModelStruct, first, segment)) {
                    last = segment;
                    continue;
                }

                emitRun(treeHandle, treeModelStruct, first, last, rootX, rootY, rootZ, !joins, bark);
            }

            first = segment;
            last = segment;
        }

        if (first != EngineSetting.INDEX_NOT_FOUND)
            emitRun(treeHandle, treeModelStruct, first, last, rootX, rootY, rootZ, true, bark);
    }

    private static boolean joins(TreeModelStruct treeModelStruct, int segment, int next) {

        float dx = treeModelStruct.getStartX(next) - treeModelStruct.getEndX(segment);
        float dy = treeModelStruct.getStartY(next) - treeModelStruct.getEndY(segment);
        float dz = treeModelStruct.getStartZ(next) - treeModelStruct.getEndZ(segment);
        float reach = WorldSetting.TREE_MODEL_JOIN_BLOCKS;

        return dx * dx + dy * dy + dz * dz <= reach * reach;
    }

    private static boolean keepsRun(TreeModelStruct treeModelStruct, int first, int segment) {

        float radius = treeModelStruct.getStartRadius(first);
        float driftX = treeModelStruct.getEndX(segment) - treeModelStruct.getStartX(first);
        float driftZ = treeModelStruct.getEndZ(segment) - treeModelStruct.getStartZ(first);
        float drift = radius * WorldSetting.TREE_MODEL_RUN_DRIFT_SHARE;

        return driftX * driftX + driftZ * driftZ <= drift * drift
                && treeModelStruct.getEndRadius(segment) >= radius * WorldSetting.TREE_MODEL_RUN_GIRTH_SHARE;
    }

    private static void emitRun(
            TreeHandle treeHandle,
            TreeModelStruct treeModelStruct,
            int first,
            int last,
            float rootX,
            float rootY,
            float rootZ,
            boolean capped,
            FloatArrayList bark) {

        float centerX = rootX + (treeModelStruct.getStartX(first) + treeModelStruct.getEndX(last)) * EngineSetting.HALF;
        float centerZ = rootZ + (treeModelStruct.getStartZ(first) + treeModelStruct.getEndZ(last)) * EngineSetting.HALF;
        float halfWidth = TreeImpostorUtility.resolveHalfWidth(
                (treeModelStruct.getStartRadius(first) + treeModelStruct.getEndRadius(last)) * EngineSetting.HALF);
        float bottom = treeModelStruct.getStartY(first) <= WorldSetting.TREE_SHARE_EPSILON
                ? -WorldSetting.TREE_TRUNK_SINK_BLOCKS
                : Math.min(treeModelStruct.getStartY(first), treeModelStruct.getEndY(last));
        float top = Math.max(treeModelStruct.getStartY(first), treeModelStruct.getEndY(last));

        emitBarkBox(
                treeHandle,
                treeModelStruct,
                centerX - halfWidth, rootY + bottom, centerZ - halfWidth,
                centerX + halfWidth, rootY + top, centerZ + halfWidth,
                capped, bark);
    }

    // Limbs \\

    private static void emitLimbs(
            TreeHandle treeHandle,
            TreeModelStruct treeModelStruct,
            float rootX,
            float rootY,
            float rootZ,
            FloatArrayList bark) {
        for (int segment = 0; segment < treeModelStruct.getSegmentCount(); segment++)
            if (treeModelStruct.getDepth(segment) != 0 && treeModelStruct.isKept(segment))
                emitLimbSegment(treeHandle, treeModelStruct, segment, rootX, rootY, rootZ, bark);
    }

    private static void emitLimbSegment(
            TreeHandle treeHandle,
            TreeModelStruct treeModelStruct,
            int segment,
            float rootX,
            float rootY,
            float rootZ,
            FloatArrayList bark) {

        float radius = TreeImpostorUtility.resolveHalfWidth(
                (treeModelStruct.getStartRadius(segment) + treeModelStruct.getEndRadius(segment)) * EngineSetting.HALF);
        float dx = treeModelStruct.getEndX(segment) - treeModelStruct.getStartX(segment);
        float dy = treeModelStruct.getEndY(segment) - treeModelStruct.getStartY(segment);
        float dz = treeModelStruct.getEndZ(segment) - treeModelStruct.getStartZ(segment);
        float reach = (float) Math.sqrt(dx * dx + dz * dz);
        int pieces = Math.clamp((int) Math.ceil(reach / (radius * EngineSetting.RADIUS_SIDES)), 1,
                WorldSetting.TREE_MODEL_LIMB_PIECES);

        for (int piece = 0; piece < pieces; piece++) {

            float from = (float) piece / pieces;
            float to = (float) (piece + 1) / pieces;
            float fromX = rootX + treeModelStruct.getStartX(segment) + dx * from;
            float fromY = rootY + treeModelStruct.getStartY(segment) + dy * from;
            float fromZ = rootZ + treeModelStruct.getStartZ(segment) + dz * from;
            float toX = rootX + treeModelStruct.getStartX(segment) + dx * to;
            float toY = rootY + treeModelStruct.getStartY(segment) + dy * to;
            float toZ = rootZ + treeModelStruct.getStartZ(segment) + dz * to;

            emitBarkBox(
                    treeHandle,
                    treeModelStruct,
                    Math.min(fromX, toX) - radius, Math.min(fromY, toY) - radius, Math.min(fromZ, toZ) - radius,
                    Math.max(fromX, toX) + radius, Math.max(fromY, toY) + radius, Math.max(fromZ, toZ) + radius,
                    true, bark);
        }
    }

    private static void emitBarkBox(
            TreeHandle treeHandle,
            TreeModelStruct treeModelStruct,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            boolean capped,
            FloatArrayList bark) {

        int[] tiles = treeHandle.getPartTiles();

        TreeMeshUtility.emitWoodBox(
                minX, minY, minZ, maxX, maxY, maxZ,
                tiles[WorldSetting.TREE_PART_BARK],
                treeHandle.getPartColors()[WorldSetting.TREE_PART_BARK],
                capped, treeModelStruct.getBox(), bark);
    }

    // Crown \\

    private static float resolveCellSize(TreeModelStruct treeModelStruct, int level) {

        int count = treeModelStruct.getLeafCount();

        if (count == 0)
            return 0f;

        float[] bounds = treeModelStruct.getBounds();

        Arrays.fill(bounds, 0, EngineSetting.AXIS_COUNT, Float.MAX_VALUE);
        Arrays.fill(bounds, EngineSetting.AXIS_COUNT, EngineSetting.BOX_INT_STRIDE, -Float.MAX_VALUE);

        for (int leaf = 0; leaf < count; leaf++) {
            bounds[EngineSetting.AXIS_X] = Math.min(bounds[EngineSetting.AXIS_X], treeModelStruct.getLeafX(leaf));
            bounds[EngineSetting.AXIS_Y] = Math.min(bounds[EngineSetting.AXIS_Y], treeModelStruct.getLeafY(leaf));
            bounds[EngineSetting.AXIS_Z] = Math.min(bounds[EngineSetting.AXIS_Z], treeModelStruct.getLeafZ(leaf));
            bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_X] = Math.max(
                    bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_X], treeModelStruct.getLeafX(leaf));
            bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y] = Math.max(
                    bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y], treeModelStruct.getLeafY(leaf));
            bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z] = Math.max(
                    bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z], treeModelStruct.getLeafZ(leaf));
        }

        float spanX = bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_X] - bounds[EngineSetting.AXIS_X];
        float spanY = bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y] - bounds[EngineSetting.AXIS_Y];
        float spanZ = bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z] - bounds[EngineSetting.AXIS_Z];

        return Math.max(
                Math.max(
                        Math.max(spanX, spanZ) / WorldSetting.TREE_LOD_CELLS_PER_AXIS[level],
                        spanY / WorldSetting.TREE_LOD_MAX_TIERS[level]),
                WorldSetting.TREE_MODEL_MIN_CELL_BLOCKS);
    }

    private static void emitCrown(
            TreeHandle treeHandle,
            TreeModelStruct treeModelStruct,
            float rootX,
            float rootY,
            float rootZ,
            int level,
            float cellSize,
            FloatArrayList leaves) {

        int count = treeModelStruct.getLeafCount();

        if (count == 0)
            return;

        float[] bounds = treeModelStruct.getBounds();
        float minX = bounds[EngineSetting.AXIS_X];
        float minY = bounds[EngineSetting.AXIS_Y];
        float minZ = bounds[EngineSetting.AXIS_Z];
        int cellsX = resolveCells(bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_X] - minX, cellSize,
                WorldSetting.TREE_LOD_CELLS_PER_AXIS[level]);
        int cellsY = resolveCells(bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y] - minY, cellSize,
                WorldSetting.TREE_LOD_MAX_TIERS[level]);
        int cellsZ = resolveCells(bounds[EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z] - minZ, cellSize,
                WorldSetting.TREE_LOD_CELLS_PER_AXIS[level]);
        int cellCount = cellsX * cellsY * cellsZ;
        float[] cells = treeModelStruct.getCells();

        Arrays.fill(cells, 0, cellCount * WorldSetting.TREE_MODEL_CELL_FLOATS, 0f);

        for (int leaf = 0; leaf < count; leaf++) {

            int cellX = Math.min((int) ((treeModelStruct.getLeafX(leaf) - minX) / cellSize), cellsX - 1);
            int cellY = Math.min((int) ((treeModelStruct.getLeafY(leaf) - minY) / cellSize), cellsY - 1);
            int cellZ = Math.min((int) ((treeModelStruct.getLeafZ(leaf) - minZ) / cellSize), cellsZ - 1);

            addToCell(treeModelStruct, leaf,
                    ((cellY * cellsZ + cellZ) * cellsX + cellX) * WorldSetting.TREE_MODEL_CELL_FLOATS);
        }

        for (int cell = 0; cell < cellCount; cell++)
            emitCell(treeHandle, cells, cell * WorldSetting.TREE_MODEL_CELL_FLOATS, rootX, rootY, rootZ, leaves);
    }

    private static int resolveCells(float span, float cellSize, int most) {
        return Math.clamp((int) Math.ceil(span / cellSize), 1, most);
    }

    private static void addToCell(TreeModelStruct treeModelStruct, int leaf, int cell) {

        float[] cells = treeModelStruct.getCells();
        float radiusH = treeModelStruct.getLeafRadiusH(leaf);
        float radiusV = treeModelStruct.getLeafRadiusV(leaf);
        float lowX = treeModelStruct.getLeafX(leaf) - radiusH;
        float lowY = treeModelStruct.getLeafY(leaf) - radiusV;
        float lowZ = treeModelStruct.getLeafZ(leaf) - radiusH;
        float highX = treeModelStruct.getLeafX(leaf) + radiusH;
        float highY = treeModelStruct.getLeafY(leaf) + radiusV;
        float highZ = treeModelStruct.getLeafZ(leaf) + radiusH;
        boolean empty = cells[cell + WorldSetting.TREE_MODEL_CELL_COUNT] == 0f;

        cells[cell + WorldSetting.TREE_MODEL_CELL_MIN_X] = empty
                ? lowX : Math.min(cells[cell + WorldSetting.TREE_MODEL_CELL_MIN_X], lowX);
        cells[cell + WorldSetting.TREE_MODEL_CELL_MIN_Y] = empty
                ? lowY : Math.min(cells[cell + WorldSetting.TREE_MODEL_CELL_MIN_Y], lowY);
        cells[cell + WorldSetting.TREE_MODEL_CELL_MIN_Z] = empty
                ? lowZ : Math.min(cells[cell + WorldSetting.TREE_MODEL_CELL_MIN_Z], lowZ);
        cells[cell + WorldSetting.TREE_MODEL_CELL_MAX_X] = empty
                ? highX : Math.max(cells[cell + WorldSetting.TREE_MODEL_CELL_MAX_X], highX);
        cells[cell + WorldSetting.TREE_MODEL_CELL_MAX_Y] = empty
                ? highY : Math.max(cells[cell + WorldSetting.TREE_MODEL_CELL_MAX_Y], highY);
        cells[cell + WorldSetting.TREE_MODEL_CELL_MAX_Z] = empty
                ? highZ : Math.max(cells[cell + WorldSetting.TREE_MODEL_CELL_MAX_Z], highZ);

        if (empty)
            cells[cell + WorldSetting.TREE_MODEL_CELL_SEED] = treeModelStruct.getLeafSeed(leaf);

        if (treeModelStruct.isLeafAccent(leaf))
            cells[cell + WorldSetting.TREE_MODEL_CELL_ACCENTS]++;

        cells[cell + WorldSetting.TREE_MODEL_CELL_COUNT]++;
    }

    private static void emitCell(
            TreeHandle treeHandle,
            float[] cells,
            int cell,
            float rootX,
            float rootY,
            float rootZ,
            FloatArrayList leaves) {

        float count = cells[cell + WorldSetting.TREE_MODEL_CELL_COUNT];

        if (count == 0f)
            return;

        float minX = cells[cell + WorldSetting.TREE_MODEL_CELL_MIN_X];
        float minY = cells[cell + WorldSetting.TREE_MODEL_CELL_MIN_Y];
        float minZ = cells[cell + WorldSetting.TREE_MODEL_CELL_MIN_Z];
        float maxX = cells[cell + WorldSetting.TREE_MODEL_CELL_MAX_X];
        float maxY = cells[cell + WorldSetting.TREE_MODEL_CELL_MAX_Y];
        float maxZ = cells[cell + WorldSetting.TREE_MODEL_CELL_MAX_Z];
        float reach = count > 1f ? WorldSetting.TREE_MODEL_MERGE_REACH_SHARE : 1f;
        int part = cells[cell + WorldSetting.TREE_MODEL_CELL_ACCENTS] > count * EngineSetting.HALF
                ? WorldSetting.TREE_PART_ACCENT
                : WorldSetting.TREE_PART_LEAF;
        int[] tiles = treeHandle.getPartTiles();

        TreeMeshUtility.emitCluster(
                rootX + (minX + maxX) * EngineSetting.HALF,
                rootY + (minY + maxY) * EngineSetting.HALF,
                rootZ + (minZ + maxZ) * EngineSetting.HALF,
                Math.max(maxX - minX, maxZ - minZ) * EngineSetting.HALF * reach,
                (maxY - minY) * EngineSetting.HALF * reach,
                tiles[part],
                treeHandle.getPartColors()[part],
                cells[cell + WorldSetting.TREE_MODEL_CELL_SEED],
                leaves);
    }

    // Cover \\

    public static void markCover(FloatArrayList vertices, int start, float cover) {
        for (int i = start + WorldSetting.TREE_VERTEX_COVER_OFFSET; i < vertices.size();
                i += GeometrySetting.CHUNK_VERTEX_FLOAT_COUNT)
            vertices.set(i, cover);
    }
}
