package application.bootstrap.worldpipeline.passagemanager;

import java.util.Arrays;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.passage.PassageFeatureStruct;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.passage.PassageStandStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadSpanType;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class PassagePlanBranch extends BranchPackage {

    /*
     * Async — plans one passage, on whatever thread first needs it: its line is laid and read against the land, its
     * floor settled, and where water, the edge of its site or too little ground stands in its way it is laid again
     * as far as it can go, given up where that is too short to be worth cutting. Its walls and everything along them
     * are then worked out and sealed into an immutable path.
     */

    // Internal
    private PassageSurveyBranch passageSurveyBranch;
    private PassageLineBranch passageLineBranch;
    private PassageFeatureBranch passageFeatureBranch;
    private PassagePlanAsyncContainer planContainer;

    // Internal \\

    @Override
    protected void create() {
        this.planContainer = create(PassagePlanAsyncContainer.class);
    }

    @Override
    protected void get() {

        this.passageSurveyBranch = get(PassageSurveyBranch.class);
        this.passageLineBranch = get(PassageLineBranch.class);
        this.passageFeatureBranch = get(PassageFeatureBranch.class);
    }

    // Plan \\

    PassagePathStruct planFromLand(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct layoutRandomStruct,
            double centerX,
            double centerZ,
            double radiusBlocks,
            double lengthBlocks,
            float bend) {

        PassagePlanAsyncContainer scratch = planContainer.getInstance();

        try {

            begin(scratch, worldHandle, constructHandle, architectureHandle, layoutRandomStruct, centerX, centerZ,
                    radiusBlocks);

            double half = Math.min(lengthBlocks / EngineSetting.HALVES_PER_WHOLE,
                    radiusBlocks - WorldSetting.PASSAGE_EDGE_BLOCKS);

            passageSurveyBranch.surveySite(scratch);

            for (int attempt = 0; attempt < WorldSetting.PASSAGE_SITE_ATTEMPTS; attempt++) {

                passageSurveyBranch.chooseSite(scratch, half * EngineSetting.HALVES_PER_WHOLE);

                PassagePathStruct passagePathStruct = planLine(scratch, scratch.siteX, scratch.siteZ,
                        scratch.siteAngle, scratch.siteLength, bend);

                if (passagePathStruct != null)
                    return passagePathStruct;

                scratch.seed = layoutRandomStruct.nextSeed();
            }

            return null;
        } finally {
            scratch.reset();
        }
    }

    PassagePathStruct planFromExit(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct layoutRandomStruct,
            double centerX,
            double centerZ,
            double radiusBlocks,
            double lengthBlocks,
            float bend,
            LayoutExitStruct fromLayoutExitStruct,
            LayoutExitStruct toLayoutExitStruct) {

        PassagePlanAsyncContainer scratch = planContainer.getInstance();

        try {

            begin(scratch, worldHandle, constructHandle, architectureHandle, layoutRandomStruct, centerX, centerZ,
                    radiusBlocks);
            scratch.fromLayoutExitStruct = fromLayoutExitStruct;
            scratch.toLayoutExitStruct = toLayoutExitStruct;
            scratch.depth = fromLayoutExitStruct.getDepth() + 1;
            return planLine(scratch, fromLayoutExitStruct.getX(), fromLayoutExitStruct.getZ(),
                    Math.atan2(fromLayoutExitStruct.getHeadingZ(), fromLayoutExitStruct.getHeadingX()), lengthBlocks,
                    bend);
        } finally {
            scratch.reset();
        }
    }

    private void begin(
            PassagePlanAsyncContainer scratch,
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct layoutRandomStruct,
            double centerX,
            double centerZ,
            double radiusBlocks) {

        scratch.worldHandle = worldHandle;
        scratch.constructHandle = constructHandle;
        scratch.constructPassageStruct = constructHandle.getPassage();
        scratch.architectureHandle = architectureHandle;
        scratch.layoutRandomStruct = layoutRandomStruct;
        scratch.seed = layoutRandomStruct.nextSeed();
        scratch.depth = 0;
        scratch.centerX = centerX;
        scratch.centerZ = centerZ;
        scratch.radiusBlocks = radiusBlocks;
        scratch.ledgeY = WorldSetting.PASSAGE_LEDGE_NONE;
    }

    // Line \\

    private PassagePathStruct planLine(
            PassagePlanAsyncContainer scratch,
            double startX,
            double startZ,
            double angle,
            double lengthBlocks,
            float bend) {

        double length = lengthBlocks;

        passageLineBranch.drawShape(scratch);

        for (int attempt = 0; attempt < WorldSetting.PASSAGE_LINE_ATTEMPTS; attempt++) {

            passageLineBranch.layLine(scratch, startX, startZ, angle, length, bend);
            passageSurveyBranch.sampleLine(scratch);

            double clear = passageLineBranch.settleFloor(scratch);

            if (clear >= length - WorldSetting.ROAD_POINT_SPACING_BLOCKS)
                return seal(scratch);

            if (scratch.toLayoutExitStruct != null
                    || clear < lengthBlocks * WorldSetting.PASSAGE_MIN_LENGTH_SHARE)
                return null;

            length = clear;
        }

        return null;
    }

    // Seal \\

    private PassagePathStruct seal(PassagePlanAsyncContainer scratch) {

        if (scratch.constructPassageStruct.isOpenToSky())
            passageLineBranch.buildWalls(scratch);

        passageFeatureBranch.planFeatures(scratch);

        RoadPathStruct centerlineRoadPathStruct = toPath(scratch, scratch.pointX.toDoubleArray(),
                scratch.pointZ.toDoubleArray(), scratch.floor.toFloatArray(), scratch.distances.toFloatArray());
        double reach = passageLineBranch.resolveReach(scratch);
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;

        for (int i = 0; i < scratch.pointX.size(); i++) {
            minX = Math.min(minX, scratch.pointX.getDouble(i) - reach);
            maxX = Math.max(maxX, scratch.pointX.getDouble(i) + reach);
            minZ = Math.min(minZ, scratch.pointZ.getDouble(i) - reach);
            maxZ = Math.max(maxZ, scratch.pointZ.getDouble(i) + reach);
        }

        for (int i = 0; i < scratch.feederX.size(); i++) {
            minX = Math.min(minX, scratch.feederX.getDouble(i) - WorldSetting.PASSAGE_BOUNDS_MARGIN_BLOCKS);
            maxX = Math.max(maxX, scratch.feederX.getDouble(i) + WorldSetting.PASSAGE_BOUNDS_MARGIN_BLOCKS);
            minZ = Math.min(minZ, scratch.feederZ.getDouble(i) - WorldSetting.PASSAGE_BOUNDS_MARGIN_BLOCKS);
            maxZ = Math.max(maxZ, scratch.feederZ.getDouble(i) + WorldSetting.PASSAGE_BOUNDS_MARGIN_BLOCKS);
        }

        return new PassagePathStruct(
                centerlineRoadPathStruct,
                scratch.halfWidth.toFloatArray(),
                scratch.top.toFloatArray(),
                scratch.seed,
                scratch.baseY,
                scratch.wallRunBlocks,
                scratch.ledgeY,
                scratch.streamStart,
                scratch.pool,
                scratch.streamOffset,
                scratch.feederRoadPathStruct,
                scratch.features.toArray(new PassageFeatureStruct[0]),
                scratch.exits.toArray(new LayoutExitStruct[0]),
                scratch.stands.toArray(new PassageStandStruct[0]),
                minX,
                maxX,
                minZ,
                maxZ);
    }

    static RoadPathStruct toPath(
            PassagePlanAsyncContainer scratch,
            double[] pointX,
            double[] pointZ,
            float[] pointY,
            float[] distances) {

        RoadSpanType[] spans = new RoadSpanType[pointX.length];

        Arrays.fill(spans, RoadSpanType.GROUND);

        return new RoadPathStruct(
                scratch.constructHandle, scratch.architectureHandle, pointX, pointZ, pointY, spans, distances,
                Arrays.stream(pointX).min().orElse(0.0), Arrays.stream(pointX).max().orElse(0.0),
                Arrays.stream(pointZ).min().orElse(0.0), Arrays.stream(pointZ).max().orElse(0.0), 0, 0, 0);
    }
}
