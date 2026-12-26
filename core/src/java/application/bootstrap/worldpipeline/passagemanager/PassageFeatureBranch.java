package application.bootstrap.worldpipeline.passagemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructConnectorRole;
import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import application.bootstrap.worldpipeline.construct.ConstructPassageStruct;
import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import application.bootstrap.worldpipeline.passage.PassageArchStruct;
import application.bootstrap.worldpipeline.passage.PassageFeatureKind;
import application.bootstrap.worldpipeline.passage.PassageFeatureStruct;
import application.bootstrap.worldpipeline.passage.PassageLedgeStruct;
import application.bootstrap.worldpipeline.passage.PassageStandKind;
import application.bootstrap.worldpipeline.passage.PassageStandStruct;
import application.bootstrap.worldpipeline.passage.PassageStreamStruct;
import application.bootstrap.worldpipeline.passage.PassageTimberStruct;
import application.bootstrap.worldpipeline.util.PassageProfileUtility;
import application.bootstrap.worldpipeline.util.PlacementNoiseUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Direction3Vector;

class PassageFeatureBranch extends BranchPackage {

    /*
     * Async — works out all that stands along a passage once its line and walls are settled. Water comes first, led in
     * from a river or lake beside the passage where one stands near enough and high enough, or springing from the
     * wall, falling to the floor and winding down it to a pool. Then the natural arches, the timber bridges and
     * boardwalks, the exits further passages and rooms leave by, the alcoves, and the places a layout may stand a
     * construct. Whatever takes a stretch of the floor, the ledge or the rim is kept clear of whatever took it before.
     */

    // Internal
    private PassageSurveyBranch passageSurveyBranch;

    // Internal \\

    @Override
    protected void get() {
        this.passageSurveyBranch = get(PassageSurveyBranch.class);
    }

    // Features \\

    void planFeatures(PassagePlanAsyncContainer scratch) {

        ConstructPassageStruct constructPassageStruct = scratch.constructPassageStruct;

        if (constructPassageStruct.getStream() != null)
            planStream(scratch, constructPassageStruct.getStream());

        if (constructPassageStruct.getArches() != null)
            planArches(scratch, constructPassageStruct.getArches());

        if (hasLedge(scratch) && constructPassageStruct.getTimber() != null) {
            planBridges(scratch, constructPassageStruct.getTimber());
            planBoardwalks(scratch, constructPassageStruct.getTimber());
        }

        if (constructPassageStruct.getBranchSpacingBlocks() > 0)
            planBranches(scratch, constructPassageStruct.getBranchSpacingBlocks());

        if (hasLedge(scratch))
            planAlcoves(scratch, constructPassageStruct.getLedge());

        planEnd(scratch);

        if (constructPassageStruct.isOpenToSky() && scratch.fromLayoutExitStruct == null)
            planFloorStands(scratch);
    }

    // Stream \\

    private void planStream(PassagePlanAsyncContainer scratch, PassageStreamStruct passageStreamStruct) {

        int fallPoint = findSource(scratch, passageStreamStruct);
        boolean fed = fallPoint != EngineSetting.INDEX_NOT_FOUND;

        if (!fed) {
            fallPoint = findPoint(scratch, resolveDeepStart(scratch) + WorldSetting.PASSAGE_FALL_START_BLOCKS);
            scratch.streamSide = scratch.layoutRandomStruct.next() < EngineSetting.HALF ? -1 : 1;
        }

        float along = scratch.distances.getFloat(fallPoint);
        float half = WorldSetting.PASSAGE_FALL_HALF_LENGTH_BLOCKS;
        int floorY = readFloor(scratch, fallPoint);
        int rimY = (int) Math.floor(scratch.top.getFloat(fallPoint));
        int lipY = fed ? (int) Math.floor(scratch.feederRoadPathStruct.getPointY(0))
                : floorY + (int) ((rimY - floorY) * WorldSetting.PASSAGE_FALL_SPRING_SHARE);

        scratch.features.add(new PassageFeatureStruct(PassageFeatureKind.FALL, along - half, along + half,
                scratch.streamSide, floorY, lipY, fed ? 0f : WorldSetting.PASSAGE_SPRING_DEPTH_BLOCKS));

        for (int lane = 0; lane < WorldSetting.PASSAGE_LANES; lane++)
            take(scratch, lane, scratch.streamSide, along - half, along + half);

        layStream(scratch, passageStreamStruct, along);
    }

    private int findSource(PassagePlanAsyncContainer scratch, PassageStreamStruct passageStreamStruct) {

        if (scratch.surveySide == 0)
            return EngineSetting.INDEX_NOT_FOUND;

        int first = findPoint(scratch, resolveDeepStart(scratch) + WorldSetting.PASSAGE_FALL_START_BLOCKS);
        int last = first + (int) ((scratch.distances.size() - first) * WorldSetting.PASSAGE_SOURCE_LAST_SHARE);
        double step = WorldSetting.PASSAGE_SURVEY_STEP_BLOCKS;
        double origin = (scratch.surveySide - 1) * EngineSetting.HALF_DOUBLE * step;
        double reach = passageStreamStruct.getSourceReachBlocks();

        for (double ring = 0.0; ring < reach; ring += step) {

            int bestPoint = EngineSetting.INDEX_NOT_FOUND;

            for (int cell = 0; cell < scratch.surveyWet.size() && bestPoint == EngineSetting.INDEX_NOT_FOUND; cell++) {

                if (!scratch.surveyWet.getBoolean(cell))
                    continue;

                double x = scratch.centerX - origin + cell % scratch.surveySide * step;
                double z = scratch.centerZ - origin + (double) (cell / scratch.surveySide) * step;
                int point = findNearest(scratch, x, z, first, last);
                double distance = distanceTo(scratch, point, x, z) - WorldSetting.PASSAGE_SURVEY_SIDE_BLOCKS;

                if (distance >= ring && distance < ring + step
                        && leadSource(scratch, point, x, z, scratch.surveyLevel.getFloat(cell)))
                    bestPoint = point;
            }

            if (bestPoint != EngineSetting.INDEX_NOT_FOUND)
                return bestPoint;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean leadSource(PassagePlanAsyncContainer scratch, int point, double x, double z, float level) {

        double normalX = resolveNormalX(scratch, point);
        double normalZ = resolveNormalZ(scratch, point);
        double pointX = scratch.pointX.getDouble(point);
        double pointZ = scratch.pointZ.getDouble(point);
        int side = PassageProfileUtility.resolveSide((x - pointX) * normalX + (z - pointZ) * normalZ);
        double lip = scratch.halfWidth.getFloat(point) + WorldSetting.PASSAGE_FALL_WALL_BLOCKS;

        if (level < scratch.top.getFloat(point) - WorldSetting.PASSAGE_SOURCE_MAX_SINK_BLOCKS)
            return false;

        double brink = lip + WorldSetting.PASSAGE_BOUNDS_MARGIN_BLOCKS
                + resolveWall(scratch, side, (int) level, readFloor(scratch, point));

        RoadPathUtility.buildCurve(x, z, pointX + normalX * side * brink, pointZ + normalZ * side * brink,
                WorldSetting.PASSAGE_SOURCE_BEND, scratch.seed, scratch.feederX, scratch.feederZ);

        for (int i = 0; i < scratch.feederX.size(); i++) {

            if (distanceTo(scratch, point, scratch.feederX.getDouble(i), scratch.feederZ.getDouble(i)) < brink)
                continue;

            TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = passageSurveyBranch.sample(
                    scratch, scratch.feederX.getDouble(i), scratch.feederZ.getDouble(i));
            float ground = passageSurveyBranch.resolveGround(terrainSurfaceSampleStruct);

            if (passageSurveyBranch.isWet(terrainSurfaceSampleStruct)
                    ? terrainSurfaceSampleStruct.getWaterSurfaceBlocks() < level
                    : ground < level || ground > level + WorldSetting.PASSAGE_SOURCE_MAX_CUT_BLOCKS) {
                scratch.feederX.clear();
                scratch.feederZ.clear();
                return false;
            }
        }

        for (double reach = brink; reach >= lip; reach -= WorldSetting.ROAD_POINT_SPACING_BLOCKS) {
            scratch.feederX.add(pointX + normalX * side * reach);
            scratch.feederZ.add(pointZ + normalZ * side * reach);
        }

        float[] levels = new float[scratch.feederX.size()];
        float[] distances = new float[levels.length];

        for (int i = 0; i < levels.length; i++) {

            levels[i] = level;

            if (i > 0)
                distances[i] = distances[i - 1] + (float) Math.hypot(
                        scratch.feederX.getDouble(i) - scratch.feederX.getDouble(i - 1),
                        scratch.feederZ.getDouble(i) - scratch.feederZ.getDouble(i - 1));
        }

        scratch.streamSide = side;
        scratch.feederRoadPathStruct = PassagePlanBranch.toPath(scratch, scratch.feederX.toDoubleArray(),
                scratch.feederZ.toDoubleArray(), levels, distances);

        return true;
    }

    private void layStream(
            PassagePlanAsyncContainer scratch,
            PassageStreamStruct passageStreamStruct,
            float startBlocks) {

        float poolBlocks = PassageLineBranch.resolveLength(scratch) - WorldSetting.PASSAGE_POOL_FROM_END_BLOCKS;
        float half = passageStreamStruct.getWidthBlocks() * EngineSetting.HALF;

        scratch.streamStart = startBlocks;
        scratch.pool = poolBlocks;
        scratch.streamOffset = new float[scratch.distances.size()];

        for (int i = 0; i < scratch.streamOffset.length; i++) {

            float along = scratch.distances.getFloat(i);
            float room = Math.max(0f,
                    scratch.halfWidth.getFloat(i) - half - WorldSetting.PASSAGE_STREAM_BANK_BLOCKS);
            float wind = room * Math.clamp(PlacementNoiseUtility.sample2(
                    scratch.seed ^ WorldSetting.PASSAGE_STREAM_SALT,
                    along / WorldSetting.PASSAGE_STREAM_WAVELENGTH_BLOCKS, EngineSetting.HALF_DOUBLE), -1f, 1f);
            float fallen = CurveUtility.smoothstepClamped(
                    (along - startBlocks) / WorldSetting.PASSAGE_STREAM_BLEND_BLOCKS);
            float pooled = CurveUtility.smoothstepClamped(
                    1f - (poolBlocks - along) / WorldSetting.PASSAGE_STREAM_BLEND_BLOCKS);

            scratch.streamOffset[i] = (scratch.streamSide * scratch.halfWidth.getFloat(i) * (1f - fallen)
                    + wind * fallen) * (1f - pooled);
        }
    }

    // Arches \\

    private void planArches(PassagePlanAsyncContainer scratch, PassageArchStruct passageArchStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        float last = resolveDeepEnd(scratch);
        float along = resolveDeepStart(scratch)
                + PassageLineBranch.draw(layoutRandomStruct, passageArchStruct.getSpacingBlocks())
                * EngineSetting.HALF;

        while (along < last) {

            float half = PassageLineBranch.draw(layoutRandomStruct, passageArchStruct.getWidthBlocks())
                    * EngineSetting.HALF;
            int point = findPoint(scratch, along);
            int floorY = readFloor(scratch, point);
            int topY = (int) Math.floor(scratch.top.getFloat(point))
                    - (layoutRandomStruct.next() < EngineSetting.HALF ? 0
                            : layoutRandomStruct.nextInt(1, WorldSetting.PASSAGE_ARCH_MAX_DROP_BLOCKS));
            int underY = topY - PassageLineBranch.draw(layoutRandomStruct, passageArchStruct.getThicknessBlocks());
            int lowest = (hasLedge(scratch) ? scratch.ledgeY : floorY) + WorldSetting.PASSAGE_ARCH_CLEARANCE_BLOCKS;
            int rise = Math.min(WorldSetting.PASSAGE_ARCH_MAX_RISE_BLOCKS, underY - lowest);

            if (rise >= WorldSetting.PASSAGE_ARCH_MIN_RISE_BLOCKS
                    && isFree(scratch, WorldSetting.PASSAGE_LANE_RIM, 0, along - half, along + half)) {
                scratch.features.add(new PassageFeatureStruct(PassageFeatureKind.ARCH, along - half, along + half, 0,
                        underY, topY, rise));
                take(scratch, WorldSetting.PASSAGE_LANE_RIM, 0, along - half, along + half);
            }

            along += PassageLineBranch.draw(layoutRandomStruct, passageArchStruct.getSpacingBlocks());
        }
    }

    // Timber \\

    private void planBoardwalks(PassagePlanAsyncContainer scratch, PassageTimberStruct passageTimberStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        int count = PassageLineBranch.draw(layoutRandomStruct, passageTimberStruct.getBoardwalkCount());
        float first = resolveDeepStart(scratch);
        float last = resolveDeepEnd(scratch);

        for (int i = 0; i < count; i++)
            for (int attempt = 0; attempt < WorldSetting.PASSAGE_FEATURE_ATTEMPTS; attempt++) {

                int side = (i & 1) == 0 ? -scratch.streamSide : scratch.streamSide;
                float start = layoutRandomStruct.nextRange(first, last);
                int startY = readFloor(scratch, findPoint(scratch, start));
                float end = start + (scratch.ledgeY - startY) / WorldSetting.PASSAGE_BOARDWALK_GRADE;

                if (end > last || side == 0
                        || !isFree(scratch, WorldSetting.PASSAGE_LANE_FLOOR, side, start, end)
                        || !isFree(scratch, WorldSetting.PASSAGE_LANE_LEDGE, side, start, end))
                    continue;

                scratch.features.add(new PassageFeatureStruct(PassageFeatureKind.BOARDWALK, start, end, side, startY,
                        scratch.ledgeY, passageTimberStruct.getWidthBlocks()));
                take(scratch, WorldSetting.PASSAGE_LANE_FLOOR, side, start, end);
                take(scratch, WorldSetting.PASSAGE_LANE_LEDGE, side, start, end);
                break;
            }
    }

    private void planBridges(PassagePlanAsyncContainer scratch, PassageTimberStruct passageTimberStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        LayoutRangeStruct layoutRangeStruct = passageTimberStruct.getBridgeSpacingBlocks();
        float half = passageTimberStruct.getWidthBlocks() * EngineSetting.HALF;
        float last = resolveDeepEnd(scratch);

        float along = resolveDeepStart(scratch) + PassageLineBranch.draw(layoutRandomStruct, layoutRangeStruct)
                * EngineSetting.HALF;

        while (along < last) {

            if (!isFree(scratch, WorldSetting.PASSAGE_LANE_LEDGE, 0, along - half, along + half)) {
                along += WorldSetting.PASSAGE_BRIDGE_SHIFT_BLOCKS;
                continue;
            }

            scratch.features.add(new PassageFeatureStruct(PassageFeatureKind.BRIDGE, along - half, along + half, 0,
                    scratch.ledgeY, scratch.ledgeY, 0f));
            take(scratch, WorldSetting.PASSAGE_LANE_LEDGE, 0, along - half, along + half);
            along += PassageLineBranch.draw(layoutRandomStruct, layoutRangeStruct);
        }
    }

    // Branches \\

    private void planBranches(PassagePlanAsyncContainer scratch, int spacingBlocks) {

        float half = WorldSetting.PASSAGE_EXIT_HALF_LENGTH_BLOCKS;
        float last = resolveDeepEnd(scratch);
        int side = scratch.layoutRandomStruct.next() < EngineSetting.HALF ? -1 : 1;
        int planned = 0;

        for (float along = resolveDeepStart(scratch) + spacingBlocks * EngineSetting.HALF; along < last;
                along += spacingBlocks) {

            boolean ledge = hasLedge(scratch) && planned % WorldSetting.PASSAGE_LEDGE_EXIT_EVERY == 1;
            int lane = ledge ? WorldSetting.PASSAGE_LANE_LEDGE : WorldSetting.PASSAGE_LANE_FLOOR;

            side = -side;

            if (!isFree(scratch, lane, side, along - half, along + half))
                side = -side;

            if (!isFree(scratch, lane, side, along - half, along + half))
                continue;

            int point = findPoint(scratch, along);
            int floorY = ledge ? scratch.ledgeY : readFloor(scratch, point);
            double normalX = resolveNormalX(scratch, point) * side;
            double normalZ = resolveNormalZ(scratch, point) * side;
            double reach = scratch.halfWidth.getFloat(point) - WorldSetting.PASSAGE_EXIT_INSET_BLOCKS
                    + (ledge ? resolveWall(scratch, side, scratch.ledgeY + 1, readFloor(scratch, point)) : 0.0);

            scratch.exits.add(new LayoutExitStruct(
                    scratch.pointX.getDouble(point) + normalX * reach,
                    scratch.pointZ.getDouble(point) + normalZ * reach,
                    floorY, normalX, normalZ, null, 0L, 0, 0L, 0, false, scratch.depth));
            take(scratch, lane, side, along - half, along + half);
            planned++;
        }
    }

    private void planEnd(PassagePlanAsyncContainer scratch) {

        if (scratch.surfaced || scratch.toLayoutExitStruct != null)
            return;

        int last = scratch.pointX.size() - 1;
        double headingX = scratch.pointX.getDouble(last) - scratch.pointX.getDouble(last - 1);
        double headingZ = scratch.pointZ.getDouble(last) - scratch.pointZ.getDouble(last - 1);
        boolean eastWest = Math.abs(headingX) > Math.abs(headingZ);
        Direction3Vector facing = Direction3Vector.getDirection(
                eastWest ? (int) Math.signum(headingX) : 0, 0, eastWest ? 0 : (int) Math.signum(headingZ));
        double reach = scratch.halfWidth.getFloat(last) - 1.0;
        double x = scratch.pointX.getDouble(last) + facing.x * reach;
        double z = scratch.pointZ.getDouble(last) + facing.z * reach;
        int floorY = readFloor(scratch, last);

        scratch.exits.add(new LayoutExitStruct(x, z, floorY, facing.x, facing.z,
                new ConstructConnectorStruct(scratch.constructPassageStruct.getSocket(), ConstructConnectorRole.EXIT,
                        scratch.constructPassageStruct.getSocket(), 0, 0, 0, facing),
                (long) Math.floor(x), floorY + 1, (long) Math.floor(z), 0, false, scratch.depth));

        if (scratch.chamberRadiusBlocks > 0)
            scratch.stands.add(new PassageStandStruct(PassageStandKind.CHAMBER, scratch.pointX.getDouble(last),
                    scratch.pointZ.getDouble(last), floorY, -facing.x, -facing.z));
    }

    // Alcoves \\

    private void planAlcoves(PassagePlanAsyncContainer scratch, PassageLedgeStruct passageLedgeStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        float last = resolveDeepEnd(scratch);

        for (int side = -1; side <= 1; side += EngineSetting.HALVES_PER_WHOLE) {

            float along = resolveDeepStart(scratch);

            while (along < last) {

                float half = PassageLineBranch.draw(layoutRandomStruct, passageLedgeStruct.getAlcoveLengthBlocks())
                        * EngineSetting.HALF;
                float middle = along + half;

                if (!isFree(scratch, WorldSetting.PASSAGE_LANE_LEDGE, side, middle - half, middle + half)) {
                    along += WorldSetting.PASSAGE_FEATURE_GAP_BLOCKS;
                    continue;
                }

                PassageFeatureStruct passageFeatureStruct = new PassageFeatureStruct(
                        PassageFeatureKind.ALCOVE, middle - half, middle + half, side, scratch.ledgeY,
                        scratch.ledgeY + PassageLineBranch.draw(
                                layoutRandomStruct, passageLedgeStruct.getAlcoveHeightBlocks()),
                        PassageLineBranch.draw(layoutRandomStruct, passageLedgeStruct.getAlcoveDepthBlocks()));

                scratch.features.add(passageFeatureStruct);
                take(scratch, WorldSetting.PASSAGE_LANE_LEDGE, side, middle - half, middle + half);
                standAlcove(scratch, passageFeatureStruct);

                along = middle + half
                        + PassageLineBranch.draw(layoutRandomStruct, passageLedgeStruct.getAlcoveSpacingBlocks());
            }
        }
    }

    private void standAlcove(PassagePlanAsyncContainer scratch, PassageFeatureStruct passageFeatureStruct) {

        float spacing = WorldSetting.PASSAGE_STAND_SPACING_BLOCKS;
        float length = passageFeatureStruct.getHalfLengthBlocks() * EngineSetting.HALVES_PER_WHOLE;
        int count = Math.max(1, (int) (length / spacing));
        int side = passageFeatureStruct.getSide();

        for (int i = 0; i < count; i++) {

            float offset = (i - (count - 1) * EngineSetting.HALF) * spacing;
            int point = findPoint(scratch, passageFeatureStruct.getMiddleBlocks() + offset);
            double normalX = resolveNormalX(scratch, point) * side;
            double normalZ = resolveNormalZ(scratch, point) * side;
            double reach = scratch.halfWidth.getFloat(point)
                    + resolveWall(scratch, side, scratch.ledgeY + 1, readFloor(scratch, point))
                    + passageFeatureStruct.getDepthBlocks() * WorldSetting.PASSAGE_STAND_DEPTH_SHARE;

            scratch.stands.add(new PassageStandStruct(PassageStandKind.ALCOVE,
                    scratch.pointX.getDouble(point) + normalX * reach,
                    scratch.pointZ.getDouble(point) + normalZ * reach, scratch.ledgeY, -normalX, -normalZ));
        }
    }

    // Floor \\

    private void planFloorStands(PassagePlanAsyncContainer scratch) {

        float last = resolveDeepEnd(scratch);

        for (float along = resolveDeepStart(scratch); along < last;
                along += WorldSetting.PASSAGE_FLOOR_STAND_SPACING_BLOCKS) {

            int point = findPoint(scratch, along);
            int side = scratch.streamOffset != null && scratch.streamOffset[point] > 0f ? -1 : 1;
            double normalX = resolveNormalX(scratch, point) * side;
            double normalZ = resolveNormalZ(scratch, point) * side;
            double reach = scratch.halfWidth.getFloat(point) * WorldSetting.PASSAGE_FLOOR_STAND_SHARE;

            scratch.stands.add(new PassageStandStruct(PassageStandKind.FLOOR,
                    scratch.pointX.getDouble(point) + normalX * reach,
                    scratch.pointZ.getDouble(point) + normalZ * reach, readFloor(scratch, point), -normalX, -normalZ));
        }
    }

    // Taken \\

    private boolean isFree(PassagePlanAsyncContainer scratch, int lane, int side, float start, float end) {

        float gap = WorldSetting.PASSAGE_FEATURE_GAP_BLOCKS;

        for (int i = 0; i < scratch.takenLanes.size(); i++) {

            int takenSide = scratch.takenSides.getInt(i);

            if (scratch.takenLanes.getInt(i) == lane && (side == 0 || takenSide == 0 || side == takenSide)
                    && end + gap > scratch.takenStarts.getFloat(i) && start - gap < scratch.takenEnds.getFloat(i))
                return false;
        }

        return true;
    }

    private void take(PassagePlanAsyncContainer scratch, int lane, int side, float start, float end) {

        scratch.takenLanes.add(lane);
        scratch.takenSides.add(side);
        scratch.takenStarts.add(start);
        scratch.takenEnds.add(end);
    }

    // Points \\

    private boolean hasLedge(PassagePlanAsyncContainer scratch) {
        return scratch.ledgeY != WorldSetting.PASSAGE_LEDGE_NONE;
    }

    private float resolveDeepStart(PassagePlanAsyncContainer scratch) {
        return scratch.distances.getFloat(scratch.deepPoint);
    }

    private float resolveDeepEnd(PassagePlanAsyncContainer scratch) {
        return PassageLineBranch.resolveLength(scratch)
                - (scratch.constructPassageStruct.isOpenToSky() ? WorldSetting.PASSAGE_END_KEEP_BLOCKS
                        : scratch.chamberRadiusBlocks);
    }

    private int findPoint(PassagePlanAsyncContainer scratch, float along) {
        return Math.max(0, CurveUtility.findAtOrBefore(scratch.distances, along));
    }

    private int findNearest(PassagePlanAsyncContainer scratch, double x, double z, int first, int last) {

        int nearest = first;

        for (int i = first; i <= last; i++)
            if (distanceTo(scratch, i, x, z) < distanceTo(scratch, nearest, x, z))
                nearest = i;

        return nearest;
    }

    private double distanceTo(PassagePlanAsyncContainer scratch, int point, double x, double z) {
        return Math.hypot(x - scratch.pointX.getDouble(point), z - scratch.pointZ.getDouble(point));
    }

    private int readFloor(PassagePlanAsyncContainer scratch, int point) {
        return (int) Math.floor(scratch.floor.getFloat(point));
    }

    private float resolveWall(PassagePlanAsyncContainer scratch, int side, int y, int floorY) {

        float[] wallRunBlocks = scratch.wallRunBlocks[side < 0 ? 0 : 1];

        return PassageProfileUtility.resolveRun(wallRunBlocks, y - scratch.baseY)
                - PassageProfileUtility.resolveRun(wallRunBlocks, floorY - scratch.baseY);
    }

    private double resolveNormalX(PassagePlanAsyncContainer scratch, int point) {

        int from = Math.min(point, scratch.pointZ.size() - EngineSetting.POINTS_PER_SEGMENT);

        return -(scratch.pointZ.getDouble(from + 1) - scratch.pointZ.getDouble(from)) / resolveSpan(scratch, from);
    }

    private double resolveNormalZ(PassagePlanAsyncContainer scratch, int point) {

        int from = Math.min(point, scratch.pointX.size() - EngineSetting.POINTS_PER_SEGMENT);

        return (scratch.pointX.getDouble(from + 1) - scratch.pointX.getDouble(from)) / resolveSpan(scratch, from);
    }

    private double resolveSpan(PassagePlanAsyncContainer scratch, int from) {
        return Math.max(EngineSetting.DIVISION_EPSILON, scratch.distances.getFloat(from + 1)
                - scratch.distances.getFloat(from));
    }
}
