package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.combatpipeline.combat.BlowOutcome;
import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeRasterUtility;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeCarveStruct;
import application.bootstrap.worldpipeline.tree.TreeCastStruct;
import application.bootstrap.worldpipeline.tree.TreeGrowthStruct;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeNodeStruct;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.tree.TreeWoodStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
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
    private SoundSurfaceStruct leafSoundSurfaceStruct;

    // Settings
    private int resolution;
    private int center;

    // Scratch
    private SubVoxelGridStruct subVoxelGridStruct;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.center = EngineSetting.SUB_VOXEL_RESOLUTION / EngineSetting.HALVES_PER_WHOLE;

        // Scratch
        this.subVoxelGridStruct = new SubVoxelGridStruct();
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
        this.leafSoundSurfaceStruct = soundCueManager.getSurfaceStruct(WorldSetting.SOUND_SURFACE_LEAVES);
        this.chopCueID = soundCueManager.getCueIDFromCueName(WorldSetting.SOUND_CUE_CHOP);
        this.turnedCueID = soundCueManager.getCueIDFromCueName(SoundSetting.SOUND_CUE_TURNED);
    }

    // Strike \\

    BlowOutcome strike(BlowStruct blowStruct, TreeCastStruct treeCastStruct) {

        if (!treeCastStruct.isWood()) {
            playAt(leafSoundSurfaceStruct.getDigCueID(), blowStruct.getSource(), treeCastStruct);
            knockLeaf(blowStruct.getSource(), treeCastStruct);
            return BlowOutcome.WORKED;
        }

        TreeInstance treeInstance = treeCastStruct.getTree();

        if (!canCut(blowStruct.getItem(), treeInstance.getTreeHandle().getWood())) {
            playAt(turnedCueID, blowStruct.getSource(), treeCastStruct);
            return BlowOutcome.TURNED;
        }

        playAt(chopCueID, blowStruct.getSource(), treeCastStruct);

        return notch(blowStruct, treeInstance, treeCastStruct) ? BlowOutcome.BROKEN : BlowOutcome.WORKED;
    }

    private void playAt(int cueID, EntityInstance strikerEntityInstance, TreeCastStruct treeCastStruct) {
        soundCueManager.playCueAt(
                cueID,
                1f,
                strikerEntityInstance.getWorldHandle(),
                strikerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                treeCastStruct.getPointX(),
                treeCastStruct.getPointY(),
                treeCastStruct.getPointZ());
    }

    private boolean canCut(ItemInstance itemInstance, TreeWoodStruct treeWoodStruct) {

        if (itemInstance == null)
            return false;

        ItemDefinitionHandle toolItemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        return toolItemDefinitionHandle.getToolTypeID() == treeWoodStruct.getToolTypeID()
                && toolItemDefinitionHandle.getToolTier() >= treeWoodStruct.getToolTier();
    }

    // Leaves \\

    private void knockLeaf(EntityInstance entityInstance, TreeCastStruct treeCastStruct) {

        TreeInstance treeInstance = treeCastStruct.getTree();
        TreeShapeStruct treeShapeStruct = treeInstance.getShape();
        int leaf = treeCastStruct.getLeaf();
        int source = treeShapeStruct.getLeafSource(leaf);
        float centerX = treeShapeStruct.getLeafX(leaf);
        float centerY = treeShapeStruct.getLeafY(leaf);
        float centerZ = treeShapeStruct.getLeafZ(leaf);
        TreeGrowthStruct treeGrowthStruct = treeInstance.getTreeHandle().getGrowth();

        float reachH = treeShapeStruct.getLeafRadiusH(leaf);

        treeInstance.breakLeaf(source, treeManager.getCurrentDay());

        if (treeGrowthStruct.hasSeed() && BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                treeShapeStruct.getSeed() ^ WorldSetting.TREE_SEED_DROP_SALT, source, 0))
                < treeGrowthStruct.getSeedChance())
            treeFallBranch.throwDrop(treeInstance, entityInstance, treeGrowthStruct.getSeedItemName(), centerX, centerY,
                    centerZ, source);

        treeRebuildBranch.rebuildAround(
                treeInstance, centerX - reachH, centerZ - reachH, centerX + reachH, centerZ + reachH, false);
    }

    // Wood \\

    private boolean notch(BlowStruct blowStruct, TreeInstance treeInstance, TreeCastStruct treeCastStruct) {

        TreeShapeStruct treeShapeStruct = treeInstance.getShape();
        TreeNodeStruct treeNodeStruct = treeShapeStruct.getNodes();
        int node = treeCastStruct.getNode();
        int radius = node != EngineSetting.INDEX_NOT_FOUND ? treeNodeStruct.getRadius(node)
                : WorldSetting.TREE_MIN_NODE_RADIUS;
        float[] heading = resolveHeading(treeCastStruct, blowStruct.getDirection());
        int tier = blowStruct.getItem().getItemDefinitionHandle().getToolTier();
        float depth = (WorldSetting.TREE_CHOP_BITE_SUB_VOXELS + tier * WorldSetting.TREE_CHOP_TIER_BITE_SUB_VOXELS)
                * blowStruct.getWork();

        float mouthX = treeCastStruct.getCellX() + EngineSetting.CELL_CENTER_OFFSET - center
                - heading[0] * WorldSetting.TREE_CHOP_MOUTH_SUB_VOXELS;
        float mouthY = treeCastStruct.getCellY() + EngineSetting.CELL_CENTER_OFFSET;
        float mouthZ = treeCastStruct.getCellZ() + EngineSetting.CELL_CENTER_OFFSET - center
                - heading[1] * WorldSetting.TREE_CHOP_MOUTH_SUB_VOXELS;

        TreeCarveStruct treeCarveStruct = new TreeCarveStruct(
                mouthX, mouthY, mouthZ, heading[0], heading[1],
                radius + WorldSetting.TREE_CHOP_WIDTH_MARGIN_SUB_VOXELS,
                WorldSetting.TREE_CHOP_HALF_HEIGHT_SUB_VOXELS,
                depth);

        treeInstance.addCarve(treeCarveStruct, treeManager.getCurrentDay());

        if (node != EngineSetting.INDEX_NOT_FOUND && isCutThrough(treeInstance, node, treeCarveStruct)) {
            sever(blowStruct.getSource(), treeInstance, treeShapeStruct, treeNodeStruct.getSegment(node),
                    treeCarveStruct, heading);
            return true;
        }

        float reach = (radius + WorldSetting.TREE_CHOP_WIDTH_MARGIN_SUB_VOXELS + depth
                + WorldSetting.TREE_CHOP_MOUTH_SUB_VOXELS) / resolution;
        float notchX = mouthX / resolution;
        float notchZ = mouthZ / resolution;

        treeRebuildBranch.rebuildAround(treeInstance, notchX - reach, notchZ - reach, notchX + reach, notchZ + reach,
                false);

        return false;
    }

    private float[] resolveHeading(TreeCastStruct treeCastStruct, Vector3 direction) {

        float length = (float) Math.sqrt(direction.x * direction.x + direction.z * direction.z);

        if (length > WorldSetting.TREE_CHOP_LEVEL_EPSILON)
            return new float[] { direction.x / length, direction.z / length };

        float inward = treeCastStruct.isFacePositive() ? -1f : 1f;

        if (treeCastStruct.getFaceAxis() == EngineSetting.AXIS_X)
            return new float[] { inward, 0f };

        if (treeCastStruct.getFaceAxis() == EngineSetting.AXIS_Z)
            return new float[] { 0f, inward };

        return new float[] { 1f, 0f };
    }

    // Cut Through \\

    private boolean isCutThrough(TreeInstance treeInstance, int node, TreeCarveStruct treeCarveStruct) {

        TreeShapeStruct treeShapeStruct = treeInstance.getShape();
        int segment = treeShapeStruct.getNodes().getSegment(node);
        int axis = resolveMainAxis(treeShapeStruct, segment);
        float[] mouth = { treeCarveStruct.getCenterX() + center, treeCarveStruct.getCenterY(),
                treeCarveStruct.getCenterZ() + center };
        int plane = (int) Math.floor(mouth[axis]);

        int standing = countSlice(treeShapeStruct, node, axis, plane);
        int whole = countSlice(treeShapeStruct.withCarves(new TreeCarveStruct[0]), node, axis, plane);

        return whole > 0 && standing <= whole * WorldSetting.TREE_SEVER_REMAINING_SHARE;
    }

    private int countSlice(TreeShapeStruct treeShapeStruct, int node, int axis, int plane) {

        TreeNodeStruct treeNodeStruct = treeShapeStruct.getNodes();
        int reach = (treeNodeStruct.getRadius(node) + resolution - 1) / resolution + 1;
        int[] nodeBlock = { treeNodeStruct.getX(node), treeNodeStruct.getY(node), treeNodeStruct.getZ(node) };
        int[] minBlock = new int[EngineSetting.AXIS_COUNT];

        for (int other = 0; other < EngineSetting.AXIS_COUNT; other++)
            minBlock[other] = other == axis ? Math.floorDiv(plane, resolution) : nodeBlock[other] - reach;

        int span = (reach * EngineSetting.HALVES_PER_WHOLE + 1) * resolution;
        int[] size = { span, span, span };

        size[axis] = resolution;

        subVoxelGridStruct.clear();
        TreeRasterUtility.rasterize(
                treeShapeStruct, -minBlock[EngineSetting.AXIS_X], -minBlock[EngineSetting.AXIS_Y],
                -minBlock[EngineSetting.AXIS_Z], 0, 0, 0, size[EngineSetting.AXIS_X], size[EngineSetting.AXIS_Y],
                size[EngineSetting.AXIS_Z], 0, subVoxelGridStruct);

        int slice = plane - minBlock[axis] * resolution;
        int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;
        int[] cell = new int[EngineSetting.AXIS_COUNT];
        int count = 0;

        cell[axis] = slice;

        for (int u = 0; u < size[uAxis]; u++)
            for (int v = 0; v < size[vAxis]; v++) {

                cell[uAxis] = u;
                cell[vAxis] = v;

                if (subVoxelGridStruct.isFilled(cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                        cell[EngineSetting.AXIS_Z]))
                    count++;
            }

        return count;
    }

    private int resolveMainAxis(TreeShapeStruct treeShapeStruct, int segment) {

        float dx = Math.abs(treeShapeStruct.getEndX(segment) - treeShapeStruct.getStartX(segment));
        float dy = Math.abs(treeShapeStruct.getEndY(segment) - treeShapeStruct.getStartY(segment));
        float dz = Math.abs(treeShapeStruct.getEndZ(segment) - treeShapeStruct.getStartZ(segment));

        if (dy >= dx && dy >= dz)
            return EngineSetting.AXIS_Y;

        return dx >= dz ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;
    }

    // Sever \\

    // Everything beyond the notch let go
    private void sever(
            EntityInstance entityInstance,
            TreeInstance treeInstance,
            TreeShapeStruct beforeTreeShapeStruct,
            int segment,
            TreeCarveStruct treeCarveStruct,
            float[] heading) {

        float startX = beforeTreeShapeStruct.getStartX(segment);
        float startY = beforeTreeShapeStruct.getStartY(segment);
        float startZ = beforeTreeShapeStruct.getStartZ(segment);
        float axisX = beforeTreeShapeStruct.getEndX(segment) - startX;
        float axisY = beforeTreeShapeStruct.getEndY(segment) - startY;
        float axisZ = beforeTreeShapeStruct.getEndZ(segment) - startZ;
        float lengthSquared = axisX * axisX + axisY * axisY + axisZ * axisZ;
        float cutX = treeCarveStruct.getCenterX() / resolution;
        float cutY = treeCarveStruct.getCenterY() / resolution;
        float cutZ = treeCarveStruct.getCenterZ() / resolution;
        float along = lengthSquared > 0f
                ? Math.max(0f, Math.min(1f,
                        ((cutX - startX) * axisX + (cutY - startY) * axisY + (cutZ - startZ) * axisZ) / lengthSquared))
                : 0f;
        float share = beforeTreeShapeStruct.getSourceStart(segment)
                + (beforeTreeShapeStruct.getSourceEnd(segment) - beforeTreeShapeStruct.getSourceStart(segment)) * along;
        boolean toppling = resolveMainAxis(beforeTreeShapeStruct, segment) == EngineSetting.AXIS_Y;

        TreeShapeStruct pieceTreeShapeStruct =
                treeInstance.sever(beforeTreeShapeStruct.getSourceSegment(segment), share, treeManager.getCurrentDay());

        treeFallBranch.fell(treeInstance, pieceTreeShapeStruct, entityInstance, cutX, cutY, cutZ, heading[0],
                heading[1], toppling);
    }
}
