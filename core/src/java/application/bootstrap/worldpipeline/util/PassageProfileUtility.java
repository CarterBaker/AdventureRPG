package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class PassageProfileUtility extends EngineUtility {

    /*
     * Pure geometry of a planned passage, shared by the planner, the stamper and everything that asks where a passage
     * lies. A side of the line is -1 or 1, the second the one its normal, a quarter turn clockwise of its heading,
     * points to. A wall's run is how far back from the edge of the floor it stands at a height, read from the
     * passage's baked table and carried on straight past either end of it.
     */

    // Sides \\

    public static double resolveOffset(RoadQueryStruct roadQueryStruct, double x, double z) {
        return (z - roadQueryStruct.getCenterZ()) * roadQueryStruct.getHeadingX()
                - (x - roadQueryStruct.getCenterX()) * roadQueryStruct.getHeadingZ();
    }

    public static int resolveSide(double offset) {
        return offset < 0.0 ? -1 : 1;
    }

    // Walls \\

    public static float resolveRun(PassagePathStruct passagePathStruct, int side, int y) {
        return resolveRun(passagePathStruct.getWallRunBlocks()[side < 0 ? 0 : 1], y - passagePathStruct.getBaseY());
    }

    public static float resolveRun(float[] wallRunBlocks, int height) {
        return wallRunBlocks[Math.max(0, Math.min(wallRunBlocks.length - 1, height))];
    }

    public static int resolveOpenY(PassagePathStruct passagePathStruct, int side, int floorY, double beyondFloor) {

        if (beyondFloor <= 0.0)
            return floorY + 1;

        float[] wallRunBlocks = passagePathStruct.getWallRunBlocks()[side < 0 ? 0 : 1];
        int baseY = passagePathStruct.getBaseY();
        float floorRun = resolveRun(wallRunBlocks, floorY - baseY);

        for (int height = Math.max(0, floorY + 1 - baseY); height < wallRunBlocks.length; height++)
            if (wallRunBlocks[height] - floorRun >= beyondFloor)
                return baseY + height;

        return Integer.MAX_VALUE;
    }

    // Reach \\

    public static double resolveReach(PassagePathStruct passagePathStruct, RoadQueryStruct roadQueryStruct, int side) {

        float halfWidth = roadQueryStruct.sample(passagePathStruct.getHalfWidthBlocks());

        if (!passagePathStruct.getPassage().isOpenToSky())
            return halfWidth;

        int topY = (int) Math.ceil(roadQueryStruct.sample(passagePathStruct.getTopY()));
        int floorY = (int) Math.floor(roadQueryStruct.getSurfaceY());

        return halfWidth + resolveRun(passagePathStruct, side, topY) - resolveRun(passagePathStruct, side, floorY);
    }

    public static boolean isHollow(
            PassagePathStruct passagePathStruct,
            double x,
            double z,
            int minY,
            int maxY,
            RoadQueryStruct roadQueryStruct) {

        RoadPathStruct centerlineRoadPathStruct = passagePathStruct.getCenterline();

        if (!passagePathStruct.overlaps(x, z, x, z))
            return false;

        double distance = RoadPathUtility.locate(centerlineRoadPathStruct, x, z, roadQueryStruct);
        int floorY = (int) Math.floor(roadQueryStruct.getSurfaceY());
        float halfWidth = roadQueryStruct.sample(passagePathStruct.getHalfWidthBlocks());

        if (maxY <= floorY)
            return false;

        if (!passagePathStruct.getPassage().isOpenToSky())
            return distance < halfWidth && minY <= floorY + roadQueryStruct.sample(passagePathStruct.getTopY());

        int side = resolveSide(resolveOffset(roadQueryStruct, x, z));

        return maxY >= resolveOpenY(passagePathStruct, side, floorY,
                distance - halfWidth - passagePathStruct.getPassage().getRoughBlocks());
    }

    // Shape \\

    public static float resolveArchShare(double offset, double halfSpan) {

        double share = Math.min(1.0, Math.abs(offset) / Math.max(EngineSetting.DIVISION_EPSILON, halfSpan));

        return (float) (share * share);
    }

    public static float resolveDomeShare(float share) {
        return (float) Math.sqrt(Math.max(0f, 1f - share * share));
    }

    public static float resolveDeckTop(PassagePathStruct passagePathStruct, double offset, double halfSpan) {

        float sag = (float) Math.min(WorldSetting.PASSAGE_BRIDGE_MAX_SAG_BLOCKS,
                halfSpan * WorldSetting.PASSAGE_BRIDGE_SAG);

        return passagePathStruct.getLedgeY() + 1f - sag * (1f - resolveArchShare(offset, halfSpan));
    }
}
