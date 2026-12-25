package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecture.ArchitectureWallStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.layout.LayoutWallStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.roadmanager.RoadManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class SettlementWallBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the wall part: raises a curtain wall around the hub at its
     * radius, wobbling a little and following the land, when the
     * settlement's architecture builds one. A gate is cut wherever a street
     * laid before it passes out, with a gatehouse over each spoke, and towers
     * stand along it at its spacing clear of every gate, turned to face out.
     */

    // Internal
    private RoadManager roadManager;
    private LayoutManager layoutManager;
    private SettlementTrailBranch settlementTrailBranch;

    // Internal \\

    @Override
    protected void get() {

        this.roadManager = get(RoadManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
    }

    // Wall \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutDraftStruct layoutDraftStruct = scratch.layoutDraftStruct;
        ArchitectureHandle architectureHandle = layoutDraftStruct.getArchitectureHandle();

        if (!architectureHandle.hasWall())
            return;

        ArchitectureWallStruct architectureWallStruct = architectureHandle.getWall();

        RoadPathUtility.buildRing(
                scratch.hubX, scratch.hubZ, layoutStepStruct.getRadiusBlocks(), WorldSetting.SETTLEMENT_WALL_WOBBLE,
                scratch.layoutRandomStruct.nextSeed(), scratch.pointX, scratch.pointZ);

        RoadPathStruct roadPathStruct = roadManager.planPath(
                layoutDraftStruct.getWorldHandle(), settlementTrailBranch.resolveStreet(scratch), architectureHandle,
                scratch.pointX, scratch.pointZ, WorldSetting.ROAD_HEIGHT_FREE, WorldSetting.ROAD_HEIGHT_FREE);

        cutGates(scratch, roadPathStruct, architectureWallStruct);
        raiseTowers(scratch, layoutStepStruct, roadPathStruct);

        layoutDraftStruct.addWall(new LayoutWallStruct(
                roadPathStruct, architectureWallStruct, scratch.gateStarts.toFloatArray(),
                scratch.gateEnds.toFloatArray()));
        layoutDraftStruct.addObstacle(roadPathStruct, architectureWallStruct.getHalfThicknessBlocks()
                + WorldSetting.LAYOUT_LOT_ROAD_GAP_BLOCKS);
    }

    // Gates \\

    private void cutGates(
            SettlementPlanAsyncContainer scratch,
            RoadPathStruct centerlineRoadPathStruct,
            ArchitectureWallStruct architectureWallStruct) {

        ConstructHandle streetConstructHandle = settlementTrailBranch.resolveStreet(scratch);
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        double crossing = streetConstructHandle.getRoad().getHalfWidthBlocks()
                + architectureWallStruct.getHalfThicknessBlocks();
        float gateHalf = (float) settlementTrailBranch.resolveClearance(streetConstructHandle)
                + WorldSetting.SETTLEMENT_GATE_MARGIN_BLOCKS;
        float length = centerlineRoadPathStruct.getLength();

        scratch.gateStarts.clear();
        scratch.gateEnds.clear();

        for (int s = 0; s < scratch.streets.size(); s++) {

            RoadPathStruct candidateRoadPathStruct = scratch.streets.get(s);

            if (candidateRoadPathStruct == scratch.ringRoadPathStruct)
                continue;

            int nearest = findNearestPoint(candidateRoadPathStruct, centerlineRoadPathStruct, roadQueryStruct);

            if (RoadPathUtility.locate(centerlineRoadPathStruct, candidateRoadPathStruct.getPointX(nearest),
                    candidateRoadPathStruct.getPointZ(nearest), roadQueryStruct) > crossing)
                continue;

            float along = roadQueryStruct.getAlong();

            addGate(scratch, along - gateHalf, along + gateHalf, length);

            if (!scratch.spokes.contains(candidateRoadPathStruct))
                continue;

            ConstructHandle gatehouseConstructHandle =
                    settlementTrailBranch.drawRole(WorldSetting.SETTLEMENT_ROLE_GATEHOUSE,
                            scratch.layoutDraftStruct.getArchitectureHandle(), scratch.layoutRandomStruct);

            if (gatehouseConstructHandle == null)
                continue;

            RoadPathUtility.locate(candidateRoadPathStruct, candidateRoadPathStruct.getPointX(nearest),
                    candidateRoadPathStruct.getPointZ(nearest), roadQueryStruct);
            layoutManager.placeLotSpanning(
                    scratch.layoutDraftStruct, gatehouseConstructHandle, roadQueryStruct.getCenterX(),
                    roadQueryStruct.getCenterZ(), roadQueryStruct.getSurfaceY(),
                    roadQueryStruct.getHeadingX(), roadQueryStruct.getHeadingZ());
        }
    }

    private int findNearestPoint(
            RoadPathStruct streetRoadPathStruct,
            RoadPathStruct centerlineRoadPathStruct,
            RoadQueryStruct roadQueryStruct) {

        int nearest = 0;
        double nearestDistance = Double.MAX_VALUE;

        for (int i = 0; i < streetRoadPathStruct.getPointCount(); i++) {

            double distance = RoadPathUtility.locate(centerlineRoadPathStruct, streetRoadPathStruct.getPointX(i),
                    streetRoadPathStruct.getPointZ(i), roadQueryStruct);

            if (distance >= nearestDistance)
                continue;

            nearestDistance = distance;
            nearest = i;
        }

        return nearest;
    }

    private void addGate(SettlementPlanAsyncContainer scratch, float start, float end, float length) {

        scratch.gateStarts.add(start);
        scratch.gateEnds.add(end);

        if (start < 0f) {
            scratch.gateStarts.add(length + start);
            scratch.gateEnds.add(length);
        }

        if (end > length) {
            scratch.gateStarts.add(0f);
            scratch.gateEnds.add(end - length);
        }
    }

    // Towers \\

    private void raiseTowers(
            SettlementPlanAsyncContainer scratch,
            LayoutStepStruct layoutStepStruct,
            RoadPathStruct roadPathStruct) {

        int spacing = layoutStepStruct.getSpacingBlocks();
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        for (float along = spacing * EngineSetting.HALF; along < roadPathStruct.getLength(); along += spacing) {

            if (nearGate(scratch, along, WorldSetting.SETTLEMENT_TOWER_GATE_CLEARANCE_BLOCKS))
                continue;

            ConstructHandle constructHandle = settlementTrailBranch.drawRole(WorldSetting.SETTLEMENT_ROLE_WALL_TOWER,
                    scratch.layoutDraftStruct.getArchitectureHandle(), scratch.layoutRandomStruct);

            if (constructHandle == null)
                return;

            RoadPathUtility.sampleAlong(roadPathStruct, along, roadQueryStruct);

            layoutManager.placeLotAt(
                    scratch.layoutDraftStruct, constructHandle,
                    ConstructPlacementUtility.resolveQuarterTurns(
                            constructHandle.getFront(), roadQueryStruct.getCenterX() - scratch.hubX,
                            roadQueryStruct.getCenterZ() - scratch.hubZ),
                    Math.round(roadQueryStruct.getCenterX()), Math.round(roadQueryStruct.getCenterZ()),
                    roadQueryStruct.getSurfaceY());
        }
    }

    private boolean nearGate(SettlementPlanAsyncContainer scratch, float along, float clearance) {

        for (int i = 0; i < scratch.gateStarts.size(); i++)
            if (along >= scratch.gateStarts.getFloat(i) - clearance
                    && along <= scratch.gateEnds.getFloat(i) + clearance)
                return true;

        return false;
    }
}
