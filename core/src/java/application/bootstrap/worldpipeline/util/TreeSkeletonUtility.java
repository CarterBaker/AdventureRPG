package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeBranchStruct;
import application.bootstrap.worldpipeline.tree.TreeForm;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeLeafStruct;
import application.bootstrap.worldpipeline.tree.TreeRandomStruct;
import application.bootstrap.worldpipeline.tree.TreeSkeletonStruct;
import application.bootstrap.worldpipeline.tree.TreeTrunkStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public final class TreeSkeletonUtility extends EngineUtility {

    /*
     * Grows a tree species to maturity from one seed, as a pure function of
     * the two, so every chunk a tree reaches grows the same tree. Each stem
     * rises from the root as a chain of segments, swelling into a root flare,
     * leaning, meandering and narrowing as it climbs, and a palm's bends ever
     * further toward its lean. The form then sets out the crown: a broadleaf,
     * weeping or shrub sends limbs from the upper trunk that fork level by
     * level into twigs with leaves at their tips, a conifer rings its leader
     * with whorls of boughs that shorten toward the top, a columnar tree
     * spirals short upswept boughs all along it, and a palm arches fronds from
     * its crown. Every limb bends under the species' gravity and wanders a
     * little, and a weeping tree's twigs hang curtains of leaves. A segment is
     * born at the age it first appears, each fork after the one it grows
     * from, so a young tree is the grown one in miniature with its later twigs
     * still to come.
     */

    // Grow \\

    public static TreeSkeletonStruct grow(TreeHandle treeHandle, long seed) {

        TreeSkeletonStruct treeSkeletonStruct = new TreeSkeletonStruct();

        grow(treeHandle, seed, treeSkeletonStruct);

        return treeSkeletonStruct;
    }

    public static void grow(TreeHandle treeHandle, long seed, TreeSkeletonStruct treeSkeletonStruct) {

        TreeRandomStruct treeRandomStruct = new TreeRandomStruct(seed);
        TreeTrunkStruct treeTrunkStruct = treeHandle.getTrunk();
        float height = drawMatureHeight(treeTrunkStruct, treeRandomStruct);
        float baseAzimuth = treeRandomStruct.next() * EngineSetting.FULL_TURN_RADIANS;
        int stems = treeTrunkStruct.getStems();

        treeSkeletonStruct.clear();
        treeSkeletonStruct.setMatureHeight(height);

        for (int stem = 0; stem < stems; stem++)
            growStem(treeHandle, treeSkeletonStruct, treeRandomStruct, height,
                    baseAzimuth + stem * EngineSetting.FULL_TURN_RADIANS / stems, stems > 1);
    }

    public static float resolveMatureHeight(TreeHandle treeHandle, long seed) {
        return drawMatureHeight(treeHandle.getTrunk(), new TreeRandomStruct(seed));
    }

    private static float drawMatureHeight(TreeTrunkStruct treeTrunkStruct, TreeRandomStruct treeRandomStruct) {
        return treeRandomStruct.nextRange(treeTrunkStruct.getMinHeightBlocks(), treeTrunkStruct.getMaxHeightBlocks());
    }

    // Stem \\

    private static void growStem(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            float height,
            float stemAzimuth,
            boolean multiStem) {

        TreeTrunkStruct treeTrunkStruct = treeHandle.getTrunk();
        TreeLeafStruct leavesTreeLeafStruct = treeHandle.getLeaves();

        float spread = multiStem
                ? treeTrunkStruct.getStemSpreadBlocks()
                * treeRandomStruct.nextRange(WorldSetting.TREE_STEM_MIN_SPREAD_SHARE, 1f)
                : 0f;
        float leanAzimuth = multiStem ? stemAzimuth : treeRandomStruct.next() * EngineSetting.FULL_TURN_RADIANS;
        float lean = (float) Math.toRadians(treeTrunkStruct.getLeanDegrees())
                * treeRandomStruct.nextRange(WorldSetting.TREE_LEAN_MIN_SHARE, 1f);
        float stemHeight = multiStem
                ? height * treeRandomStruct.nextRange(WorldSetting.TREE_STEM_MIN_HEIGHT_SHARE, 1f)
                : height;
        float leaderHeight = stemHeight * treeTrunkStruct.getLeader();
        float radius = treeTrunkStruct.getRadiusBlocks();

        float[] position = {
                (float) Math.cos(stemAzimuth) * spread,
                -WorldSetting.TREE_TRUNK_SINK_BLOCKS,
                (float) Math.sin(stemAzimuth) * spread };
        float[] direction = {
                (float) (Math.sin(lean) * Math.cos(leanAzimuth)),
                (float) Math.cos(lean),
                (float) (Math.sin(lean) * Math.sin(leanAzimuth)) };

        IntArrayList trunkSegments = new IntArrayList();
        FloatArrayList trunkStarts = new FloatArrayList();

        float flareLength = Math.min(
                radius * WorldSetting.TREE_FLARE_HEIGHT_RADII + WorldSetting.TREE_TRUNK_SINK_BLOCKS,
                leaderHeight * WorldSetting.TREE_FLARE_MAX_SHARE);

        int segment = addAlong(
                treeSkeletonStruct, position, direction, flareLength,
                radius * (1f + treeTrunkStruct.getFlare()), radius,
                EngineSetting.INDEX_NOT_FOUND, 0f, 0, 0f);

        trunkSegments.add(segment);
        trunkStarts.add(0f);

        float travelled = flareLength;
        float remaining = Math.max(leaderHeight - flareLength, WorldSetting.TREE_MIN_SEGMENT_BLOCKS);
        int count = Math.max(
                WorldSetting.TREE_MIN_TRUNK_SEGMENTS,
                Math.min(WorldSetting.TREE_MAX_TRUNK_SEGMENTS,
                        (int) Math.ceil(remaining / WorldSetting.TREE_TRUNK_SEGMENT_BLOCKS)));
        float segmentLength = remaining / count;

        for (int k = 0; k < count && segment != EngineSetting.INDEX_NOT_FOUND; k++) {

            direction[0] += treeRandomStruct.nextSigned() * treeTrunkStruct.getWobble();
            direction[EngineSetting.AXIS_Z] += treeRandomStruct.nextSigned() * treeTrunkStruct.getWobble();

            if (treeHandle.getForm() == TreeForm.PALM) {
                direction[0] += (float) Math.cos(leanAzimuth) * WorldSetting.TREE_PALM_BEND;
                direction[EngineSetting.AXIS_Z] += (float) Math.sin(leanAzimuth) * WorldSetting.TREE_PALM_BEND;
            }

            normalize(direction);

            float fromShare = travelled / stemHeight;
            float toShare = (travelled + segmentLength) / stemHeight;

            trunkStarts.add(travelled);
            segment = addAlong(
                    treeSkeletonStruct, position, direction, segmentLength,
                    radius * lerp(1f, treeTrunkStruct.getTaper(), fromShare),
                    radius * lerp(1f, treeTrunkStruct.getTaper(), toShare),
                    segment, 1f, 0, 0f);
            trunkSegments.add(segment);
            travelled += segmentLength;
        }

        if (segment == EngineSetting.INDEX_NOT_FOUND)
            return;

        growCrown(treeHandle, treeSkeletonStruct, treeRandomStruct, stemHeight, travelled, trunkSegments, trunkStarts,
                position);

        float tuft = leavesTreeLeafStruct.getRadiusBlocks() * WorldSetting.TREE_TUFT_RADIUS_SHARE;

        treeSkeletonStruct.addLeaf(position[EngineSetting.AXIS_X], position[EngineSetting.AXIS_Y],
                position[EngineSetting.AXIS_Z], tuft, tuft * leavesTreeLeafStruct.getSquash(), segment);
    }

    // Crown \\

    private static void growCrown(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            float stemHeight,
            float crownTop,
            IntArrayList trunkSegments,
            FloatArrayList trunkStarts,
            float[] top) {

        TreeBranchStruct branchesTreeBranchStruct = treeHandle.getBranches();
        TreeForm form = treeHandle.getForm();
        float crownBottom = Math.min(stemHeight * branchesTreeBranchStruct.getCrownStart(), crownTop);
        float twist = (float) Math.toRadians(branchesTreeBranchStruct.getTwistDegrees());
        float azimuth = treeRandomStruct.next() * EngineSetting.FULL_TURN_RADIANS;
        int count = treeRandomStruct.nextInt(branchesTreeBranchStruct.getMinCount(),
                branchesTreeBranchStruct.getMaxCount());

        if (form == TreeForm.PALM) {
            growFronds(treeHandle, treeSkeletonStruct, treeRandomStruct, stemHeight, trunkSegments, top, count,
                    azimuth);
            return;
        }

        for (int j = 0; j < count; j++) {

            float share = (j + treeRandomStruct.nextRange(
                    WorldSetting.TREE_LIMB_JITTER_MIN, WorldSetting.TREE_LIMB_JITTER_MAX)) / count;

            if (form == TreeForm.CONIFER)
                growWhorl(treeHandle, treeSkeletonStruct, treeRandomStruct, stemHeight, share,
                        lerp(crownBottom, crownTop * WorldSetting.TREE_WHORL_TOP_SHARE, share),
                        trunkSegments, trunkStarts, azimuth + j * twist);
            else
                growLimb(treeHandle, treeSkeletonStruct, treeRandomStruct, stemHeight, share,
                        lerp(crownBottom, crownTop, share),
                        trunkSegments, trunkStarts, azimuth + j * twist);
        }
    }

    private static void growLimb(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            float stemHeight,
            float share,
            float along,
            IntArrayList trunkSegments,
            FloatArrayList trunkStarts,
            float azimuth) {

        TreeBranchStruct branchesTreeBranchStruct = treeHandle.getBranches();
        boolean columnar = treeHandle.getForm() == TreeForm.COLUMNAR;
        boolean steep = !columnar && share > 1f - WorldSetting.TREE_LIMB_TOP_SHARE;
        float angle = (float) Math.toRadians(branchesTreeBranchStruct.getAngleDegrees()
                * (steep ? WorldSetting.TREE_LIMB_TOP_ANGLE_SHARE : 1f)
                * treeRandomStruct.nextRange(WorldSetting.TREE_ANGLE_JITTER_MIN, WorldSetting.TREE_ANGLE_JITTER_MAX));
        float profile = columnar
                ? WorldSetting.TREE_SPINDLE_BASE_SHARE
                        + (1f - WorldSetting.TREE_SPINDLE_BASE_SHARE) * (float) Math.sin(Math.PI * share)
                : 1f - WorldSetting.TREE_LIMB_LENGTH_FALLOFF * share;
        float length = branchesTreeBranchStruct.getLength() * stemHeight * profile
                * treeRandomStruct.nextRange(WorldSetting.TREE_LENGTH_JITTER_MIN, WorldSetting.TREE_LENGTH_JITTER_MAX);

        setOut(treeHandle, treeSkeletonStruct, treeRandomStruct, along, trunkSegments, trunkStarts,
                azimuth + treeRandomStruct.nextSigned() * WorldSetting.TREE_LIMB_AZIMUTH_JITTER, angle, length);
    }

    private static void growWhorl(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            float stemHeight,
            float share,
            float along,
            IntArrayList trunkSegments,
            FloatArrayList trunkStarts,
            float azimuth) {

        TreeBranchStruct branchesTreeBranchStruct = treeHandle.getBranches();
        int boughs = treeRandomStruct.nextInt(WorldSetting.TREE_WHORL_MIN_BOUGHS, WorldSetting.TREE_WHORL_MAX_BOUGHS);
        float profile = WorldSetting.TREE_CONE_TIP_SHARE + (1f - WorldSetting.TREE_CONE_TIP_SHARE) * (1f - share);

        for (int b = 0; b < boughs; b++) {

            float angle = (float) Math.toRadians(branchesTreeBranchStruct.getAngleDegrees()
                    * treeRandomStruct.nextRange(WorldSetting.TREE_ANGLE_JITTER_MIN,
                    WorldSetting.TREE_ANGLE_JITTER_MAX));
            float length = branchesTreeBranchStruct.getLength() * stemHeight * profile
                    * treeRandomStruct.nextRange(WorldSetting.TREE_LENGTH_JITTER_MIN,
                    WorldSetting.TREE_LENGTH_JITTER_MAX);

            setOut(treeHandle, treeSkeletonStruct, treeRandomStruct, along, trunkSegments, trunkStarts,
                    azimuth + b * EngineSetting.FULL_TURN_RADIANS / boughs
                    + treeRandomStruct.nextSigned() * WorldSetting.TREE_LIMB_AZIMUTH_JITTER,
                    angle, length);
        }
    }

    private static void growFronds(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            float stemHeight,
            IntArrayList trunkSegments,
            float[] top,
            int count,
            float azimuth) {

        TreeBranchStruct branchesTreeBranchStruct = treeHandle.getBranches();
        int topSegment = trunkSegments.getInt(trunkSegments.size() - 1);
        float radius = treeSkeletonStruct.getEndRadius(topSegment) * branchesTreeBranchStruct.getRadiusRatio();

        for (int j = 0; j < count; j++) {

            float frondAzimuth = azimuth + j * EngineSetting.FULL_TURN_RADIANS / count
                    + treeRandomStruct.nextSigned() * WorldSetting.TREE_LIMB_AZIMUTH_JITTER;
            float angle = (float) Math.toRadians(branchesTreeBranchStruct.getAngleDegrees()
                    * treeRandomStruct.nextRange(WorldSetting.TREE_ANGLE_JITTER_MIN,
                    WorldSetting.TREE_ANGLE_JITTER_MAX));
            float length = branchesTreeBranchStruct.getLength() * stemHeight
                    * treeRandomStruct.nextRange(WorldSetting.TREE_LENGTH_JITTER_MIN,
                    WorldSetting.TREE_LENGTH_JITTER_MAX);

            growBranch(
                    treeHandle, treeSkeletonStruct, treeRandomStruct, branchesTreeBranchStruct.getLevels(),
                    top.clone(), toDirection(angle, frondAzimuth), length, radius, topSegment, 1f,
                    treeRandomStruct.nextRange(WorldSetting.TREE_LIMB_BIRTH_MIN, WorldSetting.TREE_LIMB_BIRTH_MAX));
        }
    }

    private static void setOut(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            float along,
            IntArrayList trunkSegments,
            FloatArrayList trunkStarts,
            float azimuth,
            float angle,
            float length) {

        int index = 0;

        while (index + 1 < trunkStarts.size() && trunkStarts.getFloat(index + 1) <= along)
            index++;

        int segment = trunkSegments.getInt(index);
        float segmentLength = Math.max(treeSkeletonStruct.getLength(segment), WorldSetting.TREE_MIN_SEGMENT_BLOCKS);
        float share = clamp01((along - trunkStarts.getFloat(index)) / segmentLength);
        float[] point = pointAlong(treeSkeletonStruct, segment, share);
        float radius = Math.max(
                WorldSetting.TREE_MIN_RADIUS_BLOCKS,
                lerp(treeSkeletonStruct.getStartRadius(segment), treeSkeletonStruct.getEndRadius(segment), share)
                        * treeHandle.getBranches().getRadiusRatio());

        growBranch(
                treeHandle, treeSkeletonStruct, treeRandomStruct, 1, point, toDirection(angle, azimuth), length, radius,
                segment, share,
                treeRandomStruct.nextRange(WorldSetting.TREE_LIMB_BIRTH_MIN, WorldSetting.TREE_LIMB_BIRTH_MAX));
    }

    // Branch \\

    private static void growBranch(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            int level,
            float[] position,
            float[] direction,
            float length,
            float radius,
            int parent,
            float attach,
            float birth) {

        TreeBranchStruct branchesTreeBranchStruct = treeHandle.getBranches();
        TreeLeafStruct leavesTreeLeafStruct = treeHandle.getLeaves();
        TreeForm form = treeHandle.getForm();
        int segments = branchesTreeBranchStruct.getSegments();
        float segmentLength = Math.max(length / segments, WorldSetting.TREE_MIN_SEGMENT_BLOCKS);
        float tipRadius = Math.max(WorldSetting.TREE_MIN_RADIUS_BLOCKS,
                radius * WorldSetting.TREE_BRANCH_TIP_RADIUS_SHARE);
        boolean terminal = level >= branchesTreeBranchStruct.getLevels() || branchesTreeBranchStruct.getChildren() == 0;
        float gravity = branchesTreeBranchStruct.getGravity()
                - (form == TreeForm.WEEPING && terminal ? WorldSetting.TREE_WEEPING_DROOP : 0f);
        IntArrayList chain = new IntArrayList(segments);
        int segment = parent;
        float share = attach;

        for (int i = 0; i < segments; i++) {

            direction[1] += gravity;
            direction[0] += treeRandomStruct.nextSigned() * WorldSetting.TREE_BRANCH_WANDER;
            direction[EngineSetting.AXIS_Z] += treeRandomStruct.nextSigned() * WorldSetting.TREE_BRANCH_WANDER;
            normalize(direction);

            segment = addAlong(
                    treeSkeletonStruct, position, direction, segmentLength,
                    lerp(radius, tipRadius, (float) i / segments),
                    lerp(radius, tipRadius, (float) (i + 1) / segments),
                    segment, share, level, birth + i * WorldSetting.TREE_BRANCH_GROW_SPAN / segments);

            if (segment == EngineSetting.INDEX_NOT_FOUND)
                return;

            share = 1f;
            chain.add(segment);

            if (leavesAlong(form)) {

                float remaining = 1f - (float) (i + 1) / segments;
                float leafRadius = leavesTreeLeafStruct.getRadiusBlocks()
                        * lerp(WorldSetting.TREE_ALONG_LEAF_TIP_SHARE, 1f, remaining);

                treeSkeletonStruct.addLeaf(position[EngineSetting.AXIS_X], position[EngineSetting.AXIS_Y],
                        position[EngineSetting.AXIS_Z],
                        leafRadius, leafRadius * leavesTreeLeafStruct.getSquash(), segment);
            }
        }

        if (!terminal)
            growChildren(treeHandle, treeSkeletonStruct, treeRandomStruct, level, chain, length, birth);

        if (terminal)
            growTipLeaves(treeHandle, treeSkeletonStruct, treeRandomStruct, chain, position);

        if (terminal && form == TreeForm.WEEPING && leavesTreeLeafStruct.getHangBlocks() > 0f)
            growStrand(treeHandle, treeSkeletonStruct, treeRandomStruct, position, segment, birth);
    }

    private static void growChildren(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            int level,
            IntArrayList chain,
            float length,
            float birth) {

        TreeBranchStruct branchesTreeBranchStruct = treeHandle.getBranches();
        boolean pinnate = treeHandle.getForm() == TreeForm.CONIFER || treeHandle.getForm() == TreeForm.COLUMNAR;
        float twist = (float) Math.toRadians(branchesTreeBranchStruct.getTwistDegrees());
        float firstShare = pinnate ? WorldSetting.TREE_PINNATE_FIRST_SHARE : WorldSetting.TREE_CHILD_FIRST_SHARE;
        int children = Math.max(1, branchesTreeBranchStruct.getChildren() + treeRandomStruct.nextInt(-1, 1));
        int segments = chain.size();

        for (int k = 0; k < children; k++) {

            float share = lerp(firstShare, 1f, (k + treeRandomStruct.nextRange(
                    WorldSetting.TREE_LIMB_JITTER_MIN, WorldSetting.TREE_LIMB_JITTER_MAX)) / children);
            int index = Math.min((int) (share * segments), segments - 1);
            float local = clamp01(share * segments - index);
            int segment = chain.getInt(index);
            float[] point = pointAlong(treeSkeletonStruct, segment, local);
            float[] axis = directionOf(treeSkeletonStruct, segment);
            float angle = (float) Math.toRadians(branchesTreeBranchStruct.getChildAngleDegrees()
                    * treeRandomStruct.nextRange(WorldSetting.TREE_ANGLE_JITTER_MIN,
                    WorldSetting.TREE_ANGLE_JITTER_MAX));
            float roll = pinnate
                    ? ((k & 1) == 0 ? 0f : (float) Math.PI)
                    : k * twist + treeRandomStruct.nextSigned() * WorldSetting.TREE_LIMB_AZIMUTH_JITTER;
            float childLength = length * branchesTreeBranchStruct.getChildLength()
                    * treeRandomStruct.nextRange(WorldSetting.TREE_LENGTH_JITTER_MIN,
                    WorldSetting.TREE_LENGTH_JITTER_MAX)
                    * (1f - WorldSetting.TREE_CHILD_LENGTH_FALLOFF * share);
            float childRadius = Math.max(
                    WorldSetting.TREE_MIN_RADIUS_BLOCKS,
                    lerp(treeSkeletonStruct.getStartRadius(segment), treeSkeletonStruct.getEndRadius(segment), local)
                            * branchesTreeBranchStruct.getRadiusRatio());
            float childBirth = Math.max(
                    treeSkeletonStruct.getBirth(segment) + WorldSetting.TREE_BRANCH_GROW_SPAN,
                    birth + WorldSetting.TREE_LEVEL_BIRTH_STEP * treeRandomStruct.nextRange(
                            WorldSetting.TREE_LENGTH_JITTER_MIN, WorldSetting.TREE_LENGTH_JITTER_MAX));

            growBranch(
                    treeHandle, treeSkeletonStruct, treeRandomStruct, level + 1, point,
                    turn(axis, angle, roll, pinnate), childLength, childRadius, segment, local, childBirth);
        }
    }

    // Leaves \\

    private static void growTipLeaves(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            IntArrayList chain,
            float[] tip) {

        TreeLeafStruct leavesTreeLeafStruct = treeHandle.getLeaves();
        int last = chain.getInt(chain.size() - 1);
        float radius = leavesTreeLeafStruct.getRadiusBlocks()
                * treeRandomStruct.nextRange(WorldSetting.TREE_LENGTH_JITTER_MIN, WorldSetting.TREE_LENGTH_JITTER_MAX);

        treeSkeletonStruct.addLeaf(tip[EngineSetting.AXIS_X], tip[EngineSetting.AXIS_Y], tip[EngineSetting.AXIS_Z],
                radius, radius * leavesTreeLeafStruct.getSquash(), last);

        if (chain.size() < WorldSetting.TREE_MID_LEAF_MIN_SEGMENTS)
            return;

        int middle = chain.getInt(chain.size() / EngineSetting.HALVES_PER_WHOLE);
        float midRadius = radius * WorldSetting.TREE_MID_LEAF_SHARE;

        treeSkeletonStruct.addLeaf(
                treeSkeletonStruct.getEndX(middle), treeSkeletonStruct.getEndY(middle),
                treeSkeletonStruct.getEndZ(middle),
                midRadius, midRadius * leavesTreeLeafStruct.getSquash(), middle);
    }

    private static void growStrand(
            TreeHandle treeHandle,
            TreeSkeletonStruct treeSkeletonStruct,
            TreeRandomStruct treeRandomStruct,
            float[] tip,
            int parent,
            float birth) {

        TreeLeafStruct leavesTreeLeafStruct = treeHandle.getLeaves();
        float[] position = tip.clone();
        float[] direction = {
                treeRandomStruct.nextSigned() * WorldSetting.TREE_STRAND_SWAY,
                -1f,
                treeRandomStruct.nextSigned() * WorldSetting.TREE_STRAND_SWAY };
        float length = leavesTreeLeafStruct.getHangBlocks()
                * treeRandomStruct.nextRange(WorldSetting.TREE_LENGTH_JITTER_MIN, WorldSetting.TREE_LENGTH_JITTER_MAX);
        float segmentLength = length / WorldSetting.TREE_STRAND_SEGMENTS;
        float leafRadius = leavesTreeLeafStruct.getRadiusBlocks() * WorldSetting.TREE_STRAND_LEAF_SHARE;
        int segment = parent;

        normalize(direction);

        for (int i = 0; i < WorldSetting.TREE_STRAND_SEGMENTS; i++) {

            segment = addAlong(
                    treeSkeletonStruct, position, direction, segmentLength,
                    WorldSetting.TREE_MIN_RADIUS_BLOCKS, WorldSetting.TREE_MIN_RADIUS_BLOCKS,
                    segment, 1f, WorldSetting.TREE_STRAND_DEPTH,
                    birth + WorldSetting.TREE_BRANCH_GROW_SPAN);

            if (segment == EngineSetting.INDEX_NOT_FOUND)
                return;

            treeSkeletonStruct.addLeaf(position[EngineSetting.AXIS_X], position[EngineSetting.AXIS_Y],
                    position[EngineSetting.AXIS_Z],
                    leafRadius, leafRadius * WorldSetting.TREE_STRAND_STRETCH, segment);
        }
    }

    private static boolean leavesAlong(TreeForm form) {
        return form == TreeForm.CONIFER || form == TreeForm.COLUMNAR || form == TreeForm.SHRUB
                || form == TreeForm.PALM;
    }

    // Geometry \\

    private static int addAlong(
            TreeSkeletonStruct treeSkeletonStruct,
            float[] position,
            float[] direction,
            float length,
            float fromRadius,
            float toRadius,
            int parent,
            float attach,
            int depth,
            float birth) {

        float toX = position[0] + direction[0] * length;
        float toY = position[1] + direction[1] * length;
        float toZ = position[EngineSetting.AXIS_Z] + direction[EngineSetting.AXIS_Z] * length;

        int segment = treeSkeletonStruct.addSegment(
                position[EngineSetting.AXIS_X], position[EngineSetting.AXIS_Y], position[EngineSetting.AXIS_Z], toX,
                toY, toZ,
                fromRadius, toRadius, parent, attach, depth, birth);

        position[0] = toX;
        position[1] = toY;
        position[EngineSetting.AXIS_Z] = toZ;

        return segment;
    }

    private static float[] pointAlong(TreeSkeletonStruct treeSkeletonStruct, int segment, float share) {
        return new float[] {
                lerp(treeSkeletonStruct.getStartX(segment), treeSkeletonStruct.getEndX(segment), share),
                lerp(treeSkeletonStruct.getStartY(segment), treeSkeletonStruct.getEndY(segment), share),
                lerp(treeSkeletonStruct.getStartZ(segment), treeSkeletonStruct.getEndZ(segment), share) };
    }

    private static float[] directionOf(TreeSkeletonStruct treeSkeletonStruct, int segment) {

        float[] direction = {
                treeSkeletonStruct.getEndX(segment) - treeSkeletonStruct.getStartX(segment),
                treeSkeletonStruct.getEndY(segment) - treeSkeletonStruct.getStartY(segment),
                treeSkeletonStruct.getEndZ(segment) - treeSkeletonStruct.getStartZ(segment) };

        normalize(direction);

        return direction;
    }

    private static float[] toDirection(float angle, float azimuth) {
        return new float[] {
                (float) (Math.sin(angle) * Math.cos(azimuth)),
                (float) Math.cos(angle),
                (float) (Math.sin(angle) * Math.sin(azimuth)) };
    }

    private static float[] turn(float[] axis, float angle, float roll, boolean pinnate) {

        float[] side = Math.abs(axis[1]) < WorldSetting.TREE_UPRIGHT_LIMIT
                ? cross(axis, 0f, 1f, 0f)
                : cross(axis, 1f, 0f, 0f);

        normalize(side);

        float[] up = cross(axis, side[EngineSetting.AXIS_X], side[EngineSetting.AXIS_Y], side[EngineSetting.AXIS_Z]);
        float rollCos = (float) Math.cos(roll);
        float rollSin = pinnate ? 0f : (float) Math.sin(roll);
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        float[] turned = {
                axis[0] * cos + (side[0] * rollCos + up[0] * rollSin) * sin,
                axis[1] * cos + (side[1] * rollCos + up[1] * rollSin) * sin,
                axis[EngineSetting.AXIS_Z] * cos
                + (side[EngineSetting.AXIS_Z] * rollCos + up[EngineSetting.AXIS_Z] * rollSin) * sin };

        normalize(turned);

        return turned;
    }

    private static float[] cross(float[] a, float bx, float by, float bz) {
        return new float[] {
                a[EngineSetting.AXIS_Y] * bz - a[EngineSetting.AXIS_Z] * by,
                a[EngineSetting.AXIS_Z] * bx - a[EngineSetting.AXIS_X] * bz,
                a[0] * by - a[1] * bx };
    }

    private static void normalize(float[] vector) {

        float length = (float) Math.sqrt(vector[EngineSetting.AXIS_X] * vector[EngineSetting.AXIS_X]
                + vector[EngineSetting.AXIS_Y] * vector[EngineSetting.AXIS_Y]
                + vector[EngineSetting.AXIS_Z] * vector[EngineSetting.AXIS_Z]);

        if (length <= 0f) {
            vector[0] = 0f;
            vector[1] = 1f;
            vector[EngineSetting.AXIS_Z] = 0f;
            return;
        }

        vector[0] /= length;
        vector[1] /= length;
        vector[EngineSetting.AXIS_Z] /= length;
    }

    private static float lerp(float from, float to, float share) {
        return from + (to - from) * share;
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
