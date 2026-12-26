package application.bootstrap.worldpipeline.passagemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.passage.PassageStreamStruct;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class PassageSurveyBranch extends BranchPackage {

    /*
     * Async — reads the land for a passage while it is planned: the whole site on a coarse grid, from which a passage
     * cut from the surface chooses the way across it that keeps driest and most level, with water beside it to
     * lead in where it can carry a stream, and every point of its line once it is laid.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;

    // Internal \\

    @Override
    protected void get() {
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Survey \\

    void surveySite(PassagePlanAsyncContainer scratch) {

        double step = WorldSetting.PASSAGE_SURVEY_STEP_BLOCKS;

        scratch.surveySide = (int) Math.ceil(scratch.radiusBlocks / step) * EngineSetting.HALVES_PER_WHOLE + 1;

        double origin = (scratch.surveySide - 1) * EngineSetting.HALF_DOUBLE * step;

        for (int z = 0; z < scratch.surveySide; z++)
            for (int x = 0; x < scratch.surveySide; x++) {

                TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = sample(
                        scratch, scratch.centerX - origin + x * step, scratch.centerZ - origin + z * step);

                scratch.surveyGround.add(resolveGround(terrainSurfaceSampleStruct));
                scratch.surveyLevel.add(terrainSurfaceSampleStruct.getWaterSurfaceBlocks());
                scratch.surveyWet.add(isWet(terrainSurfaceSampleStruct));
            }
    }

    void chooseSite(PassagePlanAsyncContainer scratch, double lengthBlocks) {

        float bestScore = -Float.MAX_VALUE;
        double turn = scratch.layoutRandomStruct.next() * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double reach = scratch.radiusBlocks - WorldSetting.PASSAGE_EDGE_BLOCKS;

        for (int i = 0; i < WorldSetting.PASSAGE_HEADINGS; i++)
            for (int shift = -WorldSetting.PASSAGE_SITE_SHIFTS; shift <= WorldSetting.PASSAGE_SITE_SHIFTS; shift++)
                for (double share : WorldSetting.PASSAGE_SITE_LENGTH_SHARES) {

                    double angle = turn + EngineSetting.FULL_TURN_RADIANS_DOUBLE * i / WorldSetting.PASSAGE_HEADINGS;
                    double across = shift * WorldSetting.PASSAGE_SITE_SHIFT_BLOCKS;
                    double length = lengthBlocks * share;
                    double half = length * EngineSetting.HALF_DOUBLE;

                    if (shift != 0 && Math.hypot(half, across) > reach)
                        continue;

                    float score = scoreSite(scratch, angle, across, length)
                            - (float) (1.0 - share) * WorldSetting.PASSAGE_SURVEY_SHORT_WEIGHT;

                    if (score <= bestScore)
                        continue;

                    bestScore = score;
                    scratch.siteAngle = angle;
                    scratch.siteLength = length;
                    scratch.siteX = scratch.centerX - Math.cos(angle) * half - Math.sin(angle) * across;
                    scratch.siteZ = scratch.centerZ - Math.sin(angle) * half + Math.cos(angle) * across;
                }
    }

    private float scoreSite(PassagePlanAsyncContainer scratch, double angle, double shiftBlocks, double lengthBlocks) {

        PassageStreamStruct passageStreamStruct = scratch.constructPassageStruct.getStream();
        double headingX = Math.cos(angle);
        double headingZ = Math.sin(angle);
        double half = lengthBlocks * EngineSetting.HALF_DOUBLE;
        double side = WorldSetting.PASSAGE_SURVEY_SIDE_BLOCKS;
        float lowest = Float.MAX_VALUE;
        float highest = -Float.MAX_VALUE;
        int wet = 0;
        boolean fed = false;

        for (double along = -half; along <= half; along += WorldSetting.PASSAGE_SURVEY_STEP_BLOCKS) {

            for (int lane = -1; lane <= 1; lane++) {

                double across = shiftBlocks + side * lane;
                int cell = resolveSurveyCell(scratch, headingX * along - headingZ * across,
                        headingZ * along + headingX * across);

                if (scratch.surveyWet.getBoolean(cell))
                    wet++;

                lowest = Math.min(lowest, scratch.surveyGround.getFloat(cell));
                highest = Math.max(highest, scratch.surveyGround.getFloat(cell));
            }

            if (passageStreamStruct == null || along > half * WorldSetting.PASSAGE_SOURCE_LAST_SHARE)
                continue;

            double reach = side + passageStreamStruct.getSourceReachBlocks();

            for (double out = side + WorldSetting.PASSAGE_SURVEY_STEP_BLOCKS; out <= reach && !fed;
                    out += WorldSetting.PASSAGE_SURVEY_STEP_BLOCKS)
                fed = isSource(scratch, headingX, headingZ, along, shiftBlocks + out)
                        || isSource(scratch, headingX, headingZ, along, shiftBlocks - out);
        }

        return (fed ? WorldSetting.PASSAGE_SURVEY_SOURCE_WEIGHT : 0f)
                - wet * WorldSetting.PASSAGE_SURVEY_WET_WEIGHT
                - (highest - lowest) * WorldSetting.PASSAGE_SURVEY_SPREAD_WEIGHT;
    }

    private boolean isSource(
            PassagePlanAsyncContainer scratch,
            double headingX,
            double headingZ,
            double along,
            double across) {
        return scratch.surveyWet.getBoolean(resolveSurveyCell(
                scratch, headingX * along - headingZ * across, headingZ * along + headingX * across));
    }

    private int resolveSurveyCell(PassagePlanAsyncContainer scratch, double offsetX, double offsetZ) {

        int last = scratch.surveySide - 1;
        double middle = last * EngineSetting.HALF_DOUBLE;
        int x = (int) Math.round(middle + offsetX / WorldSetting.PASSAGE_SURVEY_STEP_BLOCKS);
        int z = (int) Math.round(middle + offsetZ / WorldSetting.PASSAGE_SURVEY_STEP_BLOCKS);

        return Math.clamp(z, 0, last) * scratch.surveySide + Math.clamp(x, 0, last);
    }

    // Line \\

    void sampleLine(PassagePlanAsyncContainer scratch) {

        int count = scratch.pointX.size();

        scratch.ground.clear();
        scratch.wet.clear();

        for (int i = 0; i < count; i++) {

            TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = sample(
                    scratch, scratch.pointX.getDouble(i), scratch.pointZ.getDouble(i));

            scratch.ground.add(resolveGround(terrainSurfaceSampleStruct));
            scratch.wet.add(isWet(terrainSurfaceSampleStruct));
        }

        if (scratch.constructPassageStruct.isOpenToSky())
            for (int i = 0; i < count - 1; i += WorldSetting.PASSAGE_SIDE_SAMPLE_POINTS)
                sampleSides(scratch, i);
    }

    private void sampleSides(PassagePlanAsyncContainer scratch, int point) {

        double headingX = scratch.pointX.getDouble(point + 1) - scratch.pointX.getDouble(point);
        double headingZ = scratch.pointZ.getDouble(point + 1) - scratch.pointZ.getDouble(point);
        double scale = WorldSetting.PASSAGE_SURVEY_SIDE_BLOCKS / WorldSetting.ROAD_POINT_SPACING_BLOCKS;

        for (int side = -1; side <= 1; side += EngineSetting.HALVES_PER_WHOLE)
            if (isWet(sample(scratch, scratch.pointX.getDouble(point) - headingZ * scale * side,
                    scratch.pointZ.getDouble(point) + headingX * scale * side)))
                scratch.wet.set(point, true);
    }

    // Sample \\

    TerrainSurfaceSampleStruct sample(PassagePlanAsyncContainer scratch, double x, double z) {

        worldGenerationManager.sampleSurface(
                scratch.worldHandle,
                WorldWrapUtility.wrapBlockX(scratch.worldHandle, x),
                WorldWrapUtility.wrapBlockZ(scratch.worldHandle, z),
                scratch.terrainSurfaceSampleStruct);

        return scratch.terrainSurfaceSampleStruct;
    }

    boolean isWet(TerrainSurfaceSampleStruct terrainSurfaceSampleStruct) {
        return terrainSurfaceSampleStruct.isOpenWater() || terrainSurfaceSampleStruct.isLakeWater();
    }

    float resolveGround(TerrainSurfaceSampleStruct terrainSurfaceSampleStruct) {
        return TerrainShapeUtility.finalizeGroundHeightBlocks(terrainSurfaceSampleStruct.getGroundHeightBlocks());
    }
}
