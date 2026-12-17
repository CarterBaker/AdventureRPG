package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.combatpipeline.combat.BlowOutcome;
import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.tree.TreeCarveStruct;
import application.bootstrap.worldpipeline.tree.TreeCastStruct;
import application.bootstrap.worldpipeline.tree.TreeGrowthStruct;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeNodeStruct;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.tree.TreeWoodStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeRasterUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

class TreeChopBranch extends BranchPackage {

    /*
     * Main thread — a blow landing on a tree, swung or thrown alike. Anything
     * knocks a leaf cluster off, now and then shaking a seed loose. Wood only
     * gives to the tool its species names, at its tier or better, and the
     * stroke is level: each one bites a wedge flat into the wood where it
     * struck, along the blow's heading, as wide as the wood is there and as
     * deep as the tool's tier and the blow's work drive it, so strokes landing
     * on one spot cut one notch ever deeper, sub-voxel by sub-voxel. When the notch
     * leaves less than a share of the wood's cross-section standing, the wood
     * there is cut through: everything beyond the cut falls free — an upright
     * trunk toppling away from the one who cut it, a limb dropping straight
     * down — and the stump stays behind with the notch's lower half in its
     * top. A stroke is worked like a block: only the chunks about the notch or
     * the cluster it struck draw their trees again, off the main thread, so a
     * great tree costs a stroke no more than a sapling does.
     */

    // Internal
    private TreeManager treeManager;
    private TreeRebuildBranch treeRebuildBranch;
    private TreeFallBranch treeFallBranch;
    private SoundCueManager soundCueManager;

    // Cues
    private int chopCueID;
    private int turnedCueID;
    private SoundSurfaceStruct leafSurface;

    // Settings
    private int resolution;
    private int center;

    // Scratch
    private SubVoxelGridStruct grid;

    // Base \\

    @Override
    protected void create() {

        // Settings
        this.resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.center = EngineSetting.SUB_VOXEL_RESOLUTION / 2;

        // Scratch
        this.grid = new SubVoxelGridStruct();
    }

    @Override
    protected void get() {
        this.treeManager = get(TreeManager.class);
        this.treeRebuildBranch = get(TreeRebuildBranch.class);
        this.treeFallBranch = get(TreeFallBranch.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.leafSurface = soundCueManager.getSurfaceStruct(EngineSetting.SOUND_SURFACE_LEAVES);
        this.chopCueID = soundCueManager.getCueIDFromCueName(EngineSetting.SOUND_CUE_CHOP);
        this.turnedCueID = soundCueManager.getCueIDFromCueName(EngineSetting.SOUND_CUE_TURNED);
    }

    // Strike \\

    // Wood the blow's item cannot cut turns it aside, a leaf always gives, and wood cut through breaks
    BlowOutcome strike(BlowStruct blow, TreeCastStruct cast) {

        if (!cast.isWood()) {
            playAt(leafSurface.getDigCueID(), blow.getSource(), cast);
            knockLeaf(blow.getSource(), cast);
            return BlowOutcome.WORKED;
        }

        TreeInstance tree = cast.getTree();

        if (!canCut(blow.getItem(), tree.getTreeHandle().getWood())) {
            playAt(turnedCueID, blow.getSource(), cast);
            return BlowOutcome.TURNED;
        }

        playAt(chopCueID, blow.getSource(), cast);

        return notch(blow, tree, cast) ? BlowOutcome.BROKEN : BlowOutcome.WORKED;
    }

    // Where the blow met the tree, in the frame of the chunk its striker stands in
    private void playAt(int cueID, EntityInstance striker, TreeCastStruct cast) {
        soundCueManager.playCueAt(
                cueID,
                1f,
                striker.getWorldHandle(),
                striker.getWorldPositionStruct().getChunkCoordinate(),
                cast.getPointX(),
                cast.getPointY(),
                cast.getPointZ());
    }

    private boolean canCut(ItemInstance itemInstance, TreeWoodStruct wood) {

        if (itemInstance == null)
            return false;

        ItemDefinitionHandle tool = itemInstance.getItemDefinitionHandle();

        return tool.getToolTypeID() == wood.getToolTypeID() && tool.getToolTier() >= wood.getToolTier();
    }

    // Leaves \\

    // The struck cluster knocked off for good, sometimes letting a seed fall
    private void knockLeaf(EntityInstance entity, TreeCastStruct cast) {

        TreeInstance tree = cast.getTree();
        TreeShapeStruct shape = tree.getShape();
        int leaf = cast.getLeaf();
        int source = shape.getLeafSource(leaf);
        float centerX = shape.getLeafX(leaf);
        float centerY = shape.getLeafY(leaf);
        float centerZ = shape.getLeafZ(leaf);
        TreeGrowthStruct growth = tree.getTreeHandle().getGrowth();

        float reachH = shape.getLeafRadiusH(leaf);

        tree.breakLeaf(source, treeManager.getCurrentDay());

        if (growth.hasSeed() && BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                shape.getSeed() ^ EngineSetting.TREE_SEED_DROP_SALT, source, 0)) < growth.getSeedChance())
            treeFallBranch.throwDrop(tree, entity, growth.getSeedItemName(), centerX, centerY, centerZ, source);

        treeRebuildBranch.rebuildAround(
                tree, centerX - reachH, centerZ - reachH, centerX + reachH, centerZ + reachH, false);
    }

    // Wood \\

    // One stroke's wedge struck in, and the wood cut through when too little of it is left — true when it was
    private boolean notch(BlowStruct blow, TreeInstance tree, TreeCastStruct cast) {

        TreeShapeStruct shape = tree.getShape();
        TreeNodeStruct nodes = shape.getNodes();
        int node = cast.getNode();
        int radius = node != EngineSetting.INDEX_NOT_FOUND ? nodes.getRadius(node) : EngineSetting.TREE_MIN_NODE_RADIUS;
        float[] heading = resolveHeading(cast, blow.getDirection());
        int tier = blow.getItem().getItemDefinitionHandle().getToolTier();
        float depth = (EngineSetting.TREE_CHOP_BITE_SUB_VOXELS + tier * EngineSetting.TREE_CHOP_TIER_BITE_SUB_VOXELS)
                * blow.getWork();

        // Sub-voxels from the centre of the root: the struck cell's middle, drawn back to the wood's surface
        float mouthX = cast.getCellX() + 0.5f - center - heading[0] * EngineSetting.TREE_CHOP_MOUTH_SUB_VOXELS;
        float mouthY = cast.getCellY() + 0.5f;
        float mouthZ = cast.getCellZ() + 0.5f - center - heading[1] * EngineSetting.TREE_CHOP_MOUTH_SUB_VOXELS;

        TreeCarveStruct carve = new TreeCarveStruct(
                mouthX, mouthY, mouthZ, heading[0], heading[1],
                radius + EngineSetting.TREE_CHOP_WIDTH_MARGIN_SUB_VOXELS,
                EngineSetting.TREE_CHOP_HALF_HEIGHT_SUB_VOXELS,
                depth);

        tree.addCarve(carve, treeManager.getCurrentDay());

        if (node != EngineSetting.INDEX_NOT_FOUND && isCutThrough(tree, node, carve)) {
            sever(blow.getSource(), tree, shape, nodes.getSegment(node), carve, heading);
            return true;
        }

        float reach = (radius + EngineSetting.TREE_CHOP_WIDTH_MARGIN_SUB_VOXELS + depth
                + EngineSetting.TREE_CHOP_MOUTH_SUB_VOXELS) / resolution;
        float notchX = mouthX / resolution;
        float notchZ = mouthZ / resolution;

        treeRebuildBranch.rebuildAround(tree, notchX - reach, notchZ - reach, notchX + reach, notchZ + reach, false);
        return false;
    }

    // Level and unit length: the swing's own heading, or straight into the face struck when it swings plumb
    private float[] resolveHeading(TreeCastStruct cast, Vector3 direction) {

        float length = (float) Math.sqrt(direction.x * direction.x + direction.z * direction.z);

        if (length > EngineSetting.TREE_CHOP_LEVEL_EPSILON)
            return new float[] { direction.x / length, direction.z / length };

        float inward = cast.isFacePositive() ? -1f : 1f;

        if (cast.getFaceAxis() == EngineSetting.AXIS_X)
            return new float[] { inward, 0f };

        if (cast.getFaceAxis() == EngineSetting.AXIS_Z)
            return new float[] { 0f, inward };

        return new float[] { 1f, 0f };
    }

    // Cut Through \\

    // True when, across the wood's main axis through the notch's middle, less than a share of what the node held
    // still stands
    private boolean isCutThrough(TreeInstance tree, int node, TreeCarveStruct carve) {

        TreeShapeStruct shape = tree.getShape();
        int segment = shape.getNodes().getSegment(node);
        int axis = resolveMainAxis(shape, segment);
        float[] mouth = { carve.getCenterX() + center, carve.getCenterY(), carve.getCenterZ() + center };
        int plane = (int) Math.floor(mouth[axis]);

        int standing = countSlice(shape, node, axis, plane);
        int whole = countSlice(shape.withCarves(new TreeCarveStruct[0]), node, axis, plane);

        return whole > 0 && standing <= whole * EngineSetting.TREE_SEVER_REMAINING_SHARE;
    }

    // The filled sub-voxels in one plane across an axis, around the node, in sub-voxels from the root block's corner
    private int countSlice(TreeShapeStruct shape, int node, int axis, int plane) {

        TreeNodeStruct nodes = shape.getNodes();
        int reach = (nodes.getRadius(node) + resolution - 1) / resolution + 1;
        int[] nodeBlock = { nodes.getX(node), nodes.getY(node), nodes.getZ(node) };
        int[] minBlock = new int[EngineSetting.AXIS_COUNT];

        for (int other = 0; other < EngineSetting.AXIS_COUNT; other++)
            minBlock[other] = other == axis ? Math.floorDiv(plane, resolution) : nodeBlock[other] - reach;

        int span = (reach * 2 + 1) * resolution;
        int[] size = { span, span, span };

        size[axis] = resolution;

        grid.clear();
        TreeRasterUtility.rasterize(
                shape, -minBlock[0], -minBlock[1], -minBlock[2], 0, 0, 0, size[0], size[1], size[2], 0, grid);

        int slice = plane - minBlock[axis] * resolution;
        int uAxis = (axis + 1) % EngineSetting.AXIS_COUNT;
        int vAxis = (axis + 2) % EngineSetting.AXIS_COUNT;
        int[] cell = new int[EngineSetting.AXIS_COUNT];
        int count = 0;

        cell[axis] = slice;

        for (int u = 0; u < size[uAxis]; u++)
            for (int v = 0; v < size[vAxis]; v++) {

                cell[uAxis] = u;
                cell[vAxis] = v;

                if (grid.isFilled(cell[0], cell[1], cell[2]))
                    count++;
            }

        return count;
    }

    private int resolveMainAxis(TreeShapeStruct shape, int segment) {

        float dx = Math.abs(shape.getEndX(segment) - shape.getStartX(segment));
        float dy = Math.abs(shape.getEndY(segment) - shape.getStartY(segment));
        float dz = Math.abs(shape.getEndZ(segment) - shape.getStartZ(segment));

        if (dy >= dx && dy >= dz)
            return EngineSetting.AXIS_Y;

        return dx >= dz ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;
    }

    // Sever \\

    // Everything beyond the notch let go — the cut lies where the notch's middle meets the segment's axis
    private void sever(
            EntityInstance entity,
            TreeInstance tree,
            TreeShapeStruct before,
            int segment,
            TreeCarveStruct carve,
            float[] heading) {

        float startX = before.getStartX(segment);
        float startY = before.getStartY(segment);
        float startZ = before.getStartZ(segment);
        float axisX = before.getEndX(segment) - startX;
        float axisY = before.getEndY(segment) - startY;
        float axisZ = before.getEndZ(segment) - startZ;
        float lengthSquared = axisX * axisX + axisY * axisY + axisZ * axisZ;
        float cutX = carve.getCenterX() / resolution;
        float cutY = carve.getCenterY() / resolution;
        float cutZ = carve.getCenterZ() / resolution;
        float along = lengthSquared > 0f
                ? Math.max(0f, Math.min(1f,
                        ((cutX - startX) * axisX + (cutY - startY) * axisY + (cutZ - startZ) * axisZ) / lengthSquared))
                : 0f;
        float share = before.getSourceStart(segment)
                + (before.getSourceEnd(segment) - before.getSourceStart(segment)) * along;
        boolean toppling = resolveMainAxis(before, segment) == EngineSetting.AXIS_Y;

        TreeShapeStruct piece = tree.sever(before.getSourceSegment(segment), share, treeManager.getCurrentDay());

        treeFallBranch.fell(tree, piece, entity, cutX, cutY, cutZ, heading[0], heading[1], toppling);
    }
}
