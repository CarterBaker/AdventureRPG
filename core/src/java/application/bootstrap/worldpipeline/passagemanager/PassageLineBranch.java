package application.bootstrap.worldpipeline.passagemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructPassageStruct;
import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import application.bootstrap.worldpipeline.passage.PassageCliffStruct;
import application.bootstrap.worldpipeline.passage.PassageRoofStruct;
import application.bootstrap.worldpipeline.util.PlacementNoiseUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveUtility;

class PassageLineBranch extends BranchPackage {

    /*
     * Async — lays the line of a passage and settles its floor, its width, its height and its walls. A line wanders
     * about the way it set out, straightening onto a compass heading at its end so a room joins it square, or swings
     * round from one exit to another. A floor cut from the land runs down until it lies as deep as its cliffs ask and
     * falls gently from there, one cut from inside another passage climbs towards the land and ends where it comes out
     * on it, and a roofed one rises and falls but always keeps its cover of ground. Each tells how far it could go.
     */

    // Shape \\

    void drawShape(PassagePlanAsyncContainer scratch) {

        ConstructPassageStruct constructPassageStruct = scratch.constructPassageStruct;
        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;

        if (constructPassageStruct.isOpenToSky()) {

            scratch.depthBlocks = draw(layoutRandomStruct, constructPassageStruct.getCliff().getDepthBlocks());
            scratch.ledgeBlocks = constructPassageStruct.getLedge() == null ? 0
                    : draw(layoutRandomStruct, constructPassageStruct.getLedge().getHeightBlocks());
            scratch.chamberRadiusBlocks = 0;
            scratch.chamberHeightBlocks = 0;
            return;
        }

        PassageRoofStruct passageRoofStruct = constructPassageStruct.getRoof();

        scratch.chamberRadiusBlocks = scratch.toLayoutExitStruct != null ? 0
                : draw(layoutRandomStruct, passageRoofStruct.getChamberRadiusBlocks());
        scratch.chamberHeightBlocks = draw(layoutRandomStruct, passageRoofStruct.getChamberHeightBlocks());
        scratch.depthBlocks = passageRoofStruct.getHeightBlocks().getMax() + passageRoofStruct.getCoverBlocks()
                + WorldSetting.DEFAULT_PASSAGE_COVER_BLOCKS;
        scratch.ledgeBlocks = 0;
    }

    // Line \\

    void layLine(
            PassagePlanAsyncContainer scratch,
            double startX,
            double startZ,
            double angle,
            double lengthBlocks,
            float bend) {

        scratch.clearLine();

        if (scratch.toLayoutExitStruct != null)
            layLoop(scratch);
        else
            layWander(scratch, startX, startZ, angle, lengthBlocks, bend);

        shapeHollow(scratch);
    }

    private void layWander(
            PassagePlanAsyncContainer scratch,
            double startX,
            double startZ,
            double angle,
            double lengthBlocks,
            float bend) {

        double step = WorldSetting.ROAD_POINT_SPACING_BLOCKS;
        double wavelength = Math.max(WorldSetting.PASSAGE_MIN_WANDER_BLOCKS,
                scratch.constructPassageStruct.getWidthBlocks().getMax() * WorldSetting.PASSAGE_WANDER_WIDTHS);
        double square = Math.round(angle / EngineSetting.QUARTER_TURN_RADIANS_DOUBLE)
                * EngineSetting.QUARTER_TURN_RADIANS_DOUBLE;
        int count = Math.max(EngineSetting.POINTS_PER_SEGMENT, (int) Math.round(lengthBlocks / step) + 1);
        double x = startX;
        double z = startZ;

        for (int i = 0; i < count; i++) {

            double along = i * step;

            addPoint(scratch, x, z);

            double wander = bend * PlacementNoiseUtility.sample2(
                    scratch.seed ^ WorldSetting.PASSAGE_WANDER_SALT, along / wavelength, EngineSetting.HALF_DOUBLE)
                    * CurveUtility.smoothstepClamped(along / WorldSetting.PASSAGE_WANDER_RAMP_BLOCKS);
            double squared = CurveUtility.smoothstepClamped(1.0
                    - ((count - 1) * step - along - WorldSetting.PASSAGE_END_STRAIGHT_BLOCKS)
                            / WorldSetting.PASSAGE_END_TURN_BLOCKS);
            double heading = (angle + wander) * (1.0 - squared) + square * squared;

            x += Math.cos(heading) * step;
            z += Math.sin(heading) * step;
        }
    }

    private void layLoop(PassagePlanAsyncContainer scratch) {

        LayoutExitStruct fromLayoutExitStruct = scratch.fromLayoutExitStruct;
        LayoutExitStruct toLayoutExitStruct = scratch.toLayoutExitStruct;
        double deltaX = toLayoutExitStruct.getX() - fromLayoutExitStruct.getX();
        double deltaZ = toLayoutExitStruct.getZ() - fromLayoutExitStruct.getZ();
        double tangent = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ) * WorldSetting.PASSAGE_LOOP_TANGENT_SHARE;
        int steps = Math.max(1, (int) Math.ceil(tangent / WorldSetting.ROAD_POINT_SPACING_BLOCKS))
                * WorldSetting.PASSAGE_LOOP_STEPS_PER_POINT;
        double lastX = fromLayoutExitStruct.getX();
        double lastZ = fromLayoutExitStruct.getZ();

        addPoint(scratch, lastX, lastZ);

        for (int i = 1; i <= steps; i++) {

            double share = (double) i / steps;
            double startWeight = CurveUtility.hermiteStartWeight(share);
            double startTangentWeight = CurveUtility.hermiteStartTangentWeight(share) * tangent;
            double endWeight = CurveUtility.hermiteEndWeight(share);
            double endTangentWeight = CurveUtility.hermiteEndTangentWeight(share) * tangent;
            double x = fromLayoutExitStruct.getX() * startWeight + toLayoutExitStruct.getX() * endWeight
                    + fromLayoutExitStruct.getHeadingX() * startTangentWeight
                    - toLayoutExitStruct.getHeadingX() * endTangentWeight;
            double z = fromLayoutExitStruct.getZ() * startWeight + toLayoutExitStruct.getZ() * endWeight
                    + fromLayoutExitStruct.getHeadingZ() * startTangentWeight
                    - toLayoutExitStruct.getHeadingZ() * endTangentWeight;

            if (i < steps && (x - lastX) * (x - lastX) + (z - lastZ) * (z - lastZ)
                    < WorldSetting.ROAD_POINT_SPACING_BLOCKS * WorldSetting.ROAD_POINT_SPACING_BLOCKS)
                continue;

            addPoint(scratch, x, z);
            lastX = x;
            lastZ = z;
        }
    }

    private void addPoint(PassagePlanAsyncContainer scratch, double x, double z) {

        int last = scratch.pointX.size() - 1;
        float along = 0f;

        if (last >= 0) {

            double deltaX = x - scratch.pointX.getDouble(last);
            double deltaZ = z - scratch.pointZ.getDouble(last);

            along = scratch.distances.getFloat(last) + (float) Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        }

        scratch.pointX.add(x);
        scratch.pointZ.add(z);
        scratch.distances.add(along);
    }

    // Hollow \\

    private void shapeHollow(PassagePlanAsyncContainer scratch) {

        ConstructPassageStruct constructPassageStruct = scratch.constructPassageStruct;
        LayoutRangeStruct layoutRangeStruct = constructPassageStruct.getWidthBlocks();
        PassageRoofStruct passageRoofStruct = constructPassageStruct.getRoof();
        float length = resolveLength(scratch);

        for (int i = 0; i < scratch.distances.size(); i++) {

            float along = scratch.distances.getFloat(i);
            float half = between(layoutRangeStruct, readNoise(scratch, WorldSetting.PASSAGE_WIDTH_SALT, along,
                    WorldSetting.PASSAGE_WIDTH_WAVELENGTH_BLOCKS)) * EngineSetting.HALF;

            if (passageRoofStruct == null) {
                scratch.halfWidth.add(half);
                continue;
            }

            float height = between(passageRoofStruct.getHeightBlocks(), readNoise(scratch,
                    WorldSetting.PASSAGE_CLIMB_SALT, along, WorldSetting.PASSAGE_ROOF_WAVELENGTH_BLOCKS));
            float opened = scratch.chamberRadiusBlocks == 0 ? 0f : CurveUtility.smoothstepClamped(
                    1f - (length - along - scratch.chamberRadiusBlocks * EngineSetting.HALF)
                            / scratch.chamberRadiusBlocks);

            scratch.halfWidth.add(half + Math.max(0f, scratch.chamberRadiusBlocks - half) * opened);
            scratch.top.add(height + Math.max(0f, scratch.chamberHeightBlocks - height) * opened);
        }
    }

    // Floor \\

    double settleFloor(PassagePlanAsyncContainer scratch) {

        scratch.surfaced = false;
        scratch.deepPoint = 0;

        double clear = measureClear(scratch);

        if (!scratch.constructPassageStruct.isOpenToSky())
            return Math.min(clear, scratch.toLayoutExitStruct != null ? slopeFloor(scratch) : windFloor(scratch));

        for (int i = 0; i < scratch.ground.size(); i++)
            scratch.top.add(resolveRim(scratch, i));

        return Math.min(clear, scratch.fromLayoutExitStruct != null ? climbFloor(scratch) : sinkFloor(scratch));
    }

    private double measureClear(PassagePlanAsyncContainer scratch) {

        boolean open = scratch.constructPassageStruct.isOpenToSky();
        double reach = scratch.radiusBlocks - (open ? WorldSetting.PASSAGE_EDGE_BLOCKS * EngineSetting.HALF_DOUBLE
                : scratch.chamberRadiusBlocks);

        for (int i = 0; i < scratch.pointX.size(); i++) {

            if (Math.abs(scratch.pointX.getDouble(i) - scratch.centerX) > reach
                    || Math.abs(scratch.pointZ.getDouble(i) - scratch.centerZ) > reach)
                return scratch.distances.getFloat(i);

            if (open && scratch.wet.getBoolean(i))
                return scratch.distances.getFloat(i) - WorldSetting.PASSAGE_WET_MARGIN_BLOCKS;
        }

        return resolveLength(scratch);
    }

    private float resolveRim(PassagePlanAsyncContainer scratch, int point) {

        int last = Math.min(scratch.ground.size() - 1, point + WorldSetting.PASSAGE_RIM_WINDOW_POINTS);
        float rim = Float.MAX_VALUE;

        for (int i = Math.max(0, point - WorldSetting.PASSAGE_RIM_WINDOW_POINTS); i <= last; i++)
            rim = Math.min(rim, scratch.ground.getFloat(i));

        return rim;
    }

    private double sinkFloor(PassagePlanAsyncContainer scratch) {

        float length = resolveLength(scratch);
        float maxGrade = scratch.constructPassageStruct.getMaxGrade();
        float floor = scratch.top.getFloat(0);
        int deepPoint = EngineSetting.INDEX_NOT_FOUND;

        scratch.floor.add(floor);

        for (int i = 1; i < scratch.distances.size(); i++) {

            float along = scratch.distances.getFloat(i);
            float aim = Math.max(WorldSetting.PASSAGE_MIN_FLOOR_Y, scratch.top.getFloat(i) - scratch.depthBlocks
                    - (along * WorldSetting.PASSAGE_FLOOR_FALL));
            float lowest = floor - maxGrade * (along - scratch.distances.getFloat(i - 1));

            if (length - along > WorldSetting.PASSAGE_END_FLAT_BLOCKS)
                floor = Math.min(floor, Math.max(lowest, aim));

            if (deepPoint == EngineSetting.INDEX_NOT_FOUND && floor <= aim + 1f)
                deepPoint = i;

            scratch.floor.add(floor);
        }

        if (deepPoint == EngineSetting.INDEX_NOT_FOUND
                || length - scratch.distances.getFloat(deepPoint) < WorldSetting.PASSAGE_MIN_DEEP_BLOCKS)
            return 0.0;

        scratch.deepPoint = deepPoint;

        return length;
    }

    private double climbFloor(PassagePlanAsyncContainer scratch) {

        float maxGrade = scratch.constructPassageStruct.getMaxGrade();
        float floor = scratch.fromLayoutExitStruct.getFloorY();
        float surfacedBlocks = 0f;

        for (int i = 0; i < scratch.distances.size(); i++) {

            float along = scratch.distances.getFloat(i);

            if (along > WorldSetting.PASSAGE_START_FLAT_BLOCKS && !scratch.surfaced)
                floor += maxGrade * (along - scratch.distances.getFloat(i - 1));

            if (floor >= scratch.top.getFloat(i)) {
                scratch.surfaced = true;
                floor = scratch.top.getFloat(i);
            }

            scratch.floor.add(floor);

            if (!scratch.surfaced)
                surfacedBlocks = along;
        }

        return scratch.surfaced
                ? Math.min(resolveLength(scratch), surfacedBlocks + WorldSetting.PASSAGE_SURFACE_RUN_BLOCKS)
                : resolveLength(scratch);
    }

    private double windFloor(PassagePlanAsyncContainer scratch) {

        PassageRoofStruct passageRoofStruct = scratch.constructPassageStruct.getRoof();
        float maxGrade = scratch.constructPassageStruct.getMaxGrade();
        float length = resolveLength(scratch);
        boolean fromLand = scratch.fromLayoutExitStruct == null;
        float start = fromLand ? scratch.ground.getFloat(0) : scratch.fromLayoutExitStruct.getFloorY();
        float level = fromLand ? start - scratch.depthBlocks : start;
        float floor = start;
        boolean covered = !fromLand;

        for (int i = 0; i < scratch.distances.size(); i++) {

            float along = scratch.distances.getFloat(i);
            float highest = scratch.ground.getFloat(i) - scratch.top.getFloat(i) - passageRoofStruct.getCoverBlocks();
            float climb = WorldSetting.PASSAGE_CLIMB_BLOCKS
                    * readNoise(scratch, WorldSetting.PASSAGE_STREAM_SALT, along,
                            WorldSetting.PASSAGE_CLIMB_WAVELENGTH_BLOCKS)
                    * CurveUtility.smoothstepClamped((along - WorldSetting.PASSAGE_START_FLAT_BLOCKS)
                            / (float) WorldSetting.PASSAGE_CLIMB_WAVELENGTH_BLOCKS);
            float aim = Math.min(level + climb, highest);

            if (i > 0 && length - along > scratch.chamberRadiusBlocks + WorldSetting.PASSAGE_START_FLAT_BLOCKS) {

                float step = maxGrade * (along - scratch.distances.getFloat(i - 1));

                floor = Math.clamp(aim, floor - step, floor + step);
            }

            covered |= floor <= highest;
            scratch.floor.add(floor);

            if (covered && floor > highest + 1f)
                return along - scratch.chamberRadiusBlocks;
        }

        return covered ? length : 0.0;
    }

    private double slopeFloor(PassagePlanAsyncContainer scratch) {

        PassageRoofStruct passageRoofStruct = scratch.constructPassageStruct.getRoof();
        float length = resolveLength(scratch);
        float start = scratch.fromLayoutExitStruct.getFloorY();
        float rise = scratch.toLayoutExitStruct.getFloorY() - start;

        if (Math.abs(rise) > length * scratch.constructPassageStruct.getMaxGrade())
            return 0.0;

        for (int i = 0; i < scratch.distances.size(); i++) {

            float floor = start + rise * scratch.distances.getFloat(i) / length;

            scratch.floor.add(floor);

            if (floor > scratch.ground.getFloat(i) - scratch.top.getFloat(i) - passageRoofStruct.getCoverBlocks())
                return 0.0;
        }

        return length;
    }

    // Walls \\

    void buildWalls(PassagePlanAsyncContainer scratch) {

        PassageCliffStruct passageCliffStruct = scratch.constructPassageStruct.getCliff();
        float lowest = Float.MAX_VALUE;
        float highest = -Float.MAX_VALUE;
        float lowestRim = Float.MAX_VALUE;

        for (int i = 0; i < scratch.floor.size(); i++) {

            lowest = Math.min(lowest, scratch.floor.getFloat(i));
            highest = Math.max(highest, scratch.top.getFloat(i));

            if (i >= scratch.deepPoint)
                lowestRim = Math.min(lowestRim, scratch.top.getFloat(i));
        }

        if (scratch.ledgeBlocks > 0) {

            int floorY = (int) Math.floor(scratch.floor.getFloat(scratch.deepPoint));
            int ledgeY = Math.min(floorY + scratch.ledgeBlocks,
                    (int) Math.floor(lowestRim) - WorldSetting.PASSAGE_LEDGE_COVER_BLOCKS);

            if (ledgeY >= floorY + WorldSetting.PASSAGE_LEDGE_LOWEST_BLOCKS)
                scratch.ledgeY = ledgeY;
        }

        scratch.baseY = (int) Math.floor(lowest) - WorldSetting.PASSAGE_WALL_BELOW_BLOCKS;

        int heights = (int) Math.ceil(highest) + WorldSetting.PASSAGE_WALL_ABOVE_BLOCKS - scratch.baseY;

        scratch.wallRunBlocks = new float[][] {
                buildWall(scratch, passageCliffStruct, heights), buildWall(scratch, passageCliffStruct, heights) };
    }

    private float[] buildWall(PassagePlanAsyncContainer scratch, PassageCliffStruct passageCliffStruct, int heights) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        float[] wallRunBlocks = new float[heights];
        int shelf = draw(layoutRandomStruct, passageCliffStruct.getShelfSpacingBlocks());
        float lean = passageCliffStruct.getLean();
        float run = 0f;
        float band = 0f;

        for (int height = 0; height < heights; height++) {

            int y = scratch.baseY + height;

            if (y == scratch.ledgeY + 1) {
                run += scratch.constructPassageStruct.getLedge().getWidthBlocks();
                band = 0f;
            } else if (height == shelf) {

                if (scratch.ledgeY == WorldSetting.PASSAGE_LEDGE_NONE
                        || Math.abs(y - scratch.ledgeY) > WorldSetting.PASSAGE_LEDGE_SHELF_GAP_BLOCKS)
                    run += draw(layoutRandomStruct, passageCliffStruct.getShelfBlocks());

                shelf += draw(layoutRandomStruct, passageCliffStruct.getShelfSpacingBlocks());
                band = layoutRandomStruct.nextSigned() * WorldSetting.PASSAGE_WALL_BAND_BLOCKS;
            }

            run += lean * (1f + layoutRandomStruct.nextSigned() * WorldSetting.PASSAGE_WALL_LEAN_VARIANCE);
            wallRunBlocks[height] = run + band;
        }

        return wallRunBlocks;
    }

    double resolveReach(PassagePlanAsyncContainer scratch) {

        double reach = WorldSetting.PASSAGE_BOUNDS_MARGIN_BLOCKS
                + scratch.constructPassageStruct.getRoughBlocks() * EngineSetting.HALVES_PER_WHOLE
                + Math.max(scratch.chamberRadiusBlocks,
                        scratch.constructPassageStruct.getWidthBlocks().getMax() * EngineSetting.HALF_DOUBLE);

        if (scratch.wallRunBlocks != null)
            for (float[] wallRunBlocks : scratch.wallRunBlocks)
                reach = Math.max(reach, WorldSetting.PASSAGE_BOUNDS_MARGIN_BLOCKS
                        + scratch.constructPassageStruct.getWidthBlocks().getMax() * EngineSetting.HALF_DOUBLE
                        + wallRunBlocks[wallRunBlocks.length - 1]);

        if (scratch.ledgeY != WorldSetting.PASSAGE_LEDGE_NONE)
            reach += scratch.constructPassageStruct.getLedge().getAlcoveDepthBlocks().getMax();

        return reach;
    }

    // Utility \\

    static float resolveLength(PassagePlanAsyncContainer scratch) {
        return scratch.distances.getFloat(scratch.distances.size() - 1);
    }

    static int draw(LayoutRandomStruct layoutRandomStruct, LayoutRangeStruct layoutRangeStruct) {
        return layoutRandomStruct.nextInt(layoutRangeStruct.getMin(), layoutRangeStruct.getMax());
    }

    private float between(LayoutRangeStruct layoutRangeStruct, float share) {
        return layoutRangeStruct.getMin() + (layoutRangeStruct.getMax() - layoutRangeStruct.getMin()) * share;
    }

    private float readNoise(PassagePlanAsyncContainer scratch, long salt, float along, double wavelength) {
        return Math.clamp(PlacementNoiseUtility.sample2(scratch.seed ^ salt, along / wavelength,
                EngineSetting.HALF_DOUBLE) * EngineSetting.HALF + EngineSetting.HALF, 0f, 1f);
    }
}
