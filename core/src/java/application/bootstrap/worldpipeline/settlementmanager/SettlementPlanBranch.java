package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecture.ArchitectureWallStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import application.bootstrap.worldpipeline.layout.LayoutKind;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.layout.LayoutRoleStruct;
import application.bootstrap.worldpipeline.layout.LayoutWallStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.road.RoadSpanType;
import application.bootstrap.worldpipeline.roadmanager.RoadManager;
import application.bootstrap.worldpipeline.settlement.SettlementPlanStruct;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SettlementPlanBranch extends BranchPackage {

    /*
     * Async — plans one settlement from its site, on whatever thread first
     * needs it. Its centre role stands in the middle, a keep, castle or well,
     * ringed by a round street just clear of it. Streets leave the ring
     * outward, bending as they go, and lanes branch off them to either side;
     * every street is planned against the land, so it rolls with the ground
     * and bridges or bores where it must. A walled settlement raises its
     * curtain wall around its heart, gated wherever a street passes out, with
     * a gatehouse over each main street and towers along it. A few buildings
     * are bridged over its streets. Its lots then line the ring, the streets
     * and the lanes, each facing the street across its setback, its leading
     * roles first and its fill role after, and trails wander out from the far
     * ends of its streets to outposts or dead ends. Every draw comes from the
     * site's seed, so the same site always plans the same settlement. A
     * dungeon layout is planned by SettlementDungeonBranch instead.
     */

    // Internal
    private RoadManager roadManager;
    private ConstructManager constructManager;
    private LayoutManager layoutManager;
    private SettlementTrailBranch settlementTrailBranch;
    private SettlementDungeonBranch settlementDungeonBranch;
    private SettlementPlanAsyncContainer planContainer;

    // Internal \\

    @Override
    protected void create() {
        this.planContainer = create(SettlementPlanAsyncContainer.class);
    }

    @Override
    protected void get() {

        this.roadManager = get(RoadManager.class);
        this.constructManager = get(ConstructManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
        this.settlementDungeonBranch = get(SettlementDungeonBranch.class);
    }

    // Plan \\

    SettlementPlanStruct plan(WorldHandle worldHandle, SettlementSiteStruct settlementSiteStruct) {
        return settlementSiteStruct.getLayoutHandle().getKind() == LayoutKind.DUNGEON
                ? settlementDungeonBranch.plan(worldHandle, settlementSiteStruct)
                : planVillage(worldHandle, settlementSiteStruct);
    }

    private SettlementPlanStruct planVillage(WorldHandle worldHandle, SettlementSiteStruct settlementSiteStruct) {

        SettlementPlanAsyncContainer scratch = planContainer.getInstance();

        try {

            ArchitectureHandle architectureHandle = settlementSiteStruct.getArchitectureHandle();
            LayoutRandomStruct layoutRandomStruct = new LayoutRandomStruct(settlementSiteStruct.getSeed());
            double centerX = settlementSiteStruct.getCenterX() + WorldSetting.BLOCK_CENTER_OFFSET;
            double centerZ = settlementSiteStruct.getCenterZ() + WorldSetting.BLOCK_CENTER_OFFSET;
            LayoutDraftStruct layoutDraftStruct = new LayoutDraftStruct(
                    worldHandle, centerX, centerZ, settlementSiteStruct.getLayoutHandle(), architectureHandle);
            float centerY = resolveCenterY(worldHandle, centerX, centerZ);

            double ringRadius = placeCenter(layoutDraftStruct, settlementSiteStruct, layoutRandomStruct, centerX,
                    centerZ, centerY);
            RoadPathStruct roadPathStruct = layRing(layoutDraftStruct, scratch, architectureHandle, layoutRandomStruct,
                    centerX, centerZ, ringRadius,
                    centerY);

            laySpokes(layoutDraftStruct, scratch, settlementSiteStruct, layoutRandomStruct, roadPathStruct, centerX,
                    centerZ);

            if (settlementSiteStruct.getLayoutHandle().hasWall() && architectureHandle.hasWall())
                raiseWall(layoutDraftStruct, scratch, settlementSiteStruct, layoutRandomStruct, centerX, centerZ);

            placeOverpasses(layoutDraftStruct, scratch, settlementSiteStruct, layoutRandomStruct);
            fillLots(layoutDraftStruct, scratch, settlementSiteStruct, layoutRandomStruct, centerX, centerZ);
            layTrails(layoutDraftStruct, scratch, settlementSiteStruct, layoutRandomStruct);
            return new SettlementPlanStruct(
                    settlementSiteStruct,
                    layoutManager.seal(layoutDraftStruct),
                    scratch.exitX.toDoubleArray(),
                    scratch.exitZ.toDoubleArray(),
                    scratch.exitY.toFloatArray(),
                    scratch.exitHeadingX.toDoubleArray(),
                    scratch.exitHeadingZ.toDoubleArray());
        } finally {
            scratch.reset();
        }
    }

    private float resolveCenterY(WorldHandle worldHandle, double centerX, double centerZ) {

        int ground = layoutManager.probeGround(worldHandle, centerX, centerZ);

        return ground == WorldSetting.LAYOUT_GROUND_FLOODED ? WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS : ground;
    }

    // Centre \\

    private double placeCenter(
            LayoutDraftStruct layoutDraftStruct,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct,
            double centerX,
            double centerZ,
            float centerY) {

        ArchitectureHandle architectureHandle = settlementSiteStruct.getArchitectureHandle();
        ConstructHandle streetConstructHandle = constructManager.resolveRoad(LayoutRoadKind.STREET, architectureHandle);
        ConstructHandle centerConstructHandle =
                settlementTrailBranch.drawRole(settlementSiteStruct.getLayoutHandle().getCenterRole(),
                layoutRandomStruct);
        double radius = WorldSetting.SETTLEMENT_RING_MIN_RADIUS_BLOCKS;

        if (centerConstructHandle == null)
            return radius;

        LayoutLotStruct layoutLotStruct = layoutManager.placeLotAt(
                layoutDraftStruct, centerConstructHandle,
                layoutRandomStruct.nextInt(0, WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT - 1),
                (long) Math.floor(centerX), (long) Math.floor(centerZ), centerY);

        if (layoutLotStruct == null)
            return radius;

        double reachX = Math.max(Math.abs(layoutLotStruct.getMinX() - centerX),
                Math.abs(layoutLotStruct.getMaxX() - centerX));
        double reachZ = Math.max(Math.abs(layoutLotStruct.getMinZ() - centerZ),
                Math.abs(layoutLotStruct.getMaxZ() - centerZ));
        double clear = Math.sqrt(reachX * reachX + reachZ * reachZ)
                + settlementTrailBranch.resolveClearance(streetConstructHandle);

        return Math.min(WorldSetting.SETTLEMENT_RING_MAX_RADIUS_BLOCKS, Math.max(radius, clear));
    }

    private RoadPathStruct layRing(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct layoutRandomStruct,
            double centerX,
            double centerZ,
            double ringRadius,
            float centerY) {

        RoadPathUtility.buildRing(
                centerX, centerZ, ringRadius, WorldSetting.SETTLEMENT_RING_WOBBLE, layoutRandomStruct.nextSeed(),
                scratch.pointX, scratch.pointZ);

        RoadPathStruct roadPathStruct = roadManager.planPath(
                layoutDraftStruct.getWorldHandle(),
                constructManager.resolveRoad(LayoutRoadKind.STREET, architectureHandle),
                architectureHandle, scratch.pointX, scratch.pointZ, centerY, centerY);

        settlementTrailBranch.addRoad(layoutDraftStruct, roadPathStruct);
        scratch.streets.add(roadPathStruct);

        return roadPathStruct;
    }

    // Streets \\

    private void laySpokes(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct,
            RoadPathStruct roadPathStruct,
            double centerX,
            double centerZ) {

        LayoutHandle layoutHandle = settlementSiteStruct.getLayoutHandle();
        int count = layoutRandomStruct.nextInt(layoutHandle.getSpokes().getMin(), layoutHandle.getSpokes().getMax());
        double baseAngle = layoutRandomStruct.next() * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        for (int spoke = 0; spoke < count; spoke++) {

            double angle = baseAngle + EngineSetting.FULL_TURN_RADIANS_DOUBLE * spoke / count
                    + layoutRandomStruct.nextSigned() * WorldSetting.SETTLEMENT_SPOKE_JITTER * Math.PI / count;

            laySpoke(layoutDraftStruct, scratch, settlementSiteStruct, layoutRandomStruct, roadPathStruct, centerX,
                    centerZ, Math.cos(angle), Math.sin(angle));
        }
    }

    private void laySpoke(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct,
            RoadPathStruct ringRoadPathStruct,
            double centerX,
            double centerZ,
            double headingX,
            double headingZ) {

        LayoutHandle layoutHandle = settlementSiteStruct.getLayoutHandle();
        ConstructHandle constructHandle = constructManager.resolveRoad(LayoutRoadKind.STREET,
                settlementSiteStruct.getArchitectureHandle());
        int start = findRingPoint(ringRoadPathStruct, centerX, centerZ, headingX, headingZ);
        double startX = ringRoadPathStruct.getPointX(start);
        double startZ = ringRoadPathStruct.getPointZ(start);
        int length = layoutRandomStruct.nextInt(
                layoutHandle.getSpokeLengthBlocks().getMin(), layoutHandle.getSpokeLengthBlocks().getMax());

        RoadPathUtility.buildCurve(
                startX, startZ, startX + headingX * length, startZ + headingZ * length,
                layoutHandle.getBend(), layoutRandomStruct.nextSeed(), scratch.pointX, scratch.pointZ);

        RoadPathStruct spokeRoadPathStruct = roadManager.planPath(
                layoutDraftStruct.getWorldHandle(), constructHandle, layoutDraftStruct.getArchitectureHandle(),
                scratch.pointX, scratch.pointZ,
                ringRoadPathStruct.getPointY(start), WorldSetting.ROAD_HEIGHT_FREE);

        settlementTrailBranch.addRoad(layoutDraftStruct, spokeRoadPathStruct);
        scratch.streets.add(spokeRoadPathStruct);
        scratch.spokes.add(spokeRoadPathStruct);

        addExit(scratch, spokeRoadPathStruct);
        layBranches(layoutDraftStruct, scratch, settlementSiteStruct, layoutRandomStruct, spokeRoadPathStruct);
    }

    private int findRingPoint(
            RoadPathStruct roadPathStruct,
            double centerX,
            double centerZ,
            double headingX,
            double headingZ) {

        int best = 0;
        double bestAlignment = -Double.MAX_VALUE;

        for (int i = 0; i < roadPathStruct.getPointCount(); i++) {

            double alignment = (roadPathStruct.getPointX(i) - centerX) * headingX
                    + (roadPathStruct.getPointZ(i) - centerZ) * headingZ;

            if (alignment <= bestAlignment)
                continue;

            bestAlignment = alignment;
            best = i;
        }

        return best;
    }

    private void addExit(SettlementPlanAsyncContainer scratch, RoadPathStruct roadPathStruct) {

        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        RoadPathUtility.sampleAlong(roadPathStruct, roadPathStruct.getLength(), roadQueryStruct);

        scratch.exitX.add(roadQueryStruct.getCenterX());
        scratch.exitZ.add(roadQueryStruct.getCenterZ());
        scratch.exitY.add(roadQueryStruct.getSurfaceY());
        scratch.exitHeadingX.add(roadQueryStruct.getHeadingX());
        scratch.exitHeadingZ.add(roadQueryStruct.getHeadingZ());
    }

    private void layBranches(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct,
            RoadPathStruct spokeRoadPathStruct) {

        LayoutHandle layoutHandle = settlementSiteStruct.getLayoutHandle();
        ConstructHandle constructHandle = constructManager.resolveRoad(LayoutRoadKind.STREET,
                settlementSiteStruct.getArchitectureHandle());
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        int count = layoutRandomStruct.nextInt(layoutHandle.getBranches().getMin(),
                layoutHandle.getBranches().getMax());

        for (int branch = 0; branch < count; branch++) {

            RoadPathUtility.sampleAlong(spokeRoadPathStruct, spokeRoadPathStruct.getLength()
                    * layoutRandomStruct.nextRange(
                    WorldSetting.SETTLEMENT_BRANCH_START_FRACTION, WorldSetting.SETTLEMENT_BRANCH_END_FRACTION),
                    roadQueryStruct);

            int side = layoutRandomStruct.next() < EngineSetting.HALF ? -1 : 1;
            double tilt = layoutRandomStruct.nextSigned() * WorldSetting.SETTLEMENT_BRANCH_TILT_RADIANS;
            double headingX = RoadPathUtility.turnHeadingX(-roadQueryStruct.getHeadingZ() * side,
                    roadQueryStruct.getHeadingX() * side,
                    tilt);
            double headingZ = RoadPathUtility.turnHeadingZ(-roadQueryStruct.getHeadingZ() * side,
                    roadQueryStruct.getHeadingX() * side,
                    tilt);
            int length = layoutRandomStruct.nextInt(
                    layoutHandle.getBranchLengthBlocks().getMin(),
                    layoutHandle.getBranchLengthBlocks().getMax());
            double startX = roadQueryStruct.getCenterX();
            double startZ = roadQueryStruct.getCenterZ();
            float startY = roadQueryStruct.getSurfaceY();

            if (length <= 0)
                continue;

            RoadPathUtility.buildCurve(
                    startX, startZ, startX + headingX * length, startZ + headingZ * length,
                    layoutHandle.getBend(), layoutRandomStruct.nextSeed(), scratch.pointX, scratch.pointZ);

            RoadPathStruct laneRoadPathStruct = roadManager.planPath(
                    layoutDraftStruct.getWorldHandle(), constructHandle, layoutDraftStruct.getArchitectureHandle(),
                    scratch.pointX, scratch.pointZ,
                    startY, WorldSetting.ROAD_HEIGHT_FREE);

            settlementTrailBranch.addRoad(layoutDraftStruct, laneRoadPathStruct);
            scratch.streets.add(laneRoadPathStruct);
        }
    }

    // Wall \\

    private void raiseWall(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct,
            double centerX,
            double centerZ) {

        ArchitectureHandle architectureHandle = settlementSiteStruct.getArchitectureHandle();
        ArchitectureWallStruct architectureWallStruct = architectureHandle.getWall();

        RoadPathUtility.buildRing(
                centerX, centerZ, settlementSiteStruct.getLayoutHandle().getWallRadiusBlocks(),
                WorldSetting.SETTLEMENT_WALL_WOBBLE, layoutRandomStruct.nextSeed(), scratch.pointX, scratch.pointZ);

        RoadPathStruct roadPathStruct = roadManager.planPath(
                layoutDraftStruct.getWorldHandle(),
                constructManager.resolveRoad(LayoutRoadKind.STREET, architectureHandle),
                architectureHandle, scratch.pointX, scratch.pointZ,
                WorldSetting.ROAD_HEIGHT_FREE, WorldSetting.ROAD_HEIGHT_FREE);

        cutGates(layoutDraftStruct, scratch, settlementSiteStruct, layoutRandomStruct, roadPathStruct,
                architectureWallStruct);
        raiseTowers(layoutDraftStruct, scratch, settlementSiteStruct, layoutRandomStruct, roadPathStruct, centerX,
                centerZ);

        layoutDraftStruct.addWall(new LayoutWallStruct(
                roadPathStruct, architectureWallStruct, scratch.gateStarts.toFloatArray(),
                scratch.gateEnds.toFloatArray()));
        layoutDraftStruct.addObstacle(roadPathStruct, architectureWallStruct.getHalfThicknessBlocks()
                + WorldSetting.LAYOUT_LOT_ROAD_GAP_BLOCKS);
    }

    private void cutGates(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct,
            RoadPathStruct centerlineRoadPathStruct,
            ArchitectureWallStruct architectureWallStruct) {

        ConstructHandle streetConstructHandle = constructManager.resolveRoad(LayoutRoadKind.STREET,
                settlementSiteStruct.getArchitectureHandle());
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        double crossing = streetConstructHandle.getRoad().getHalfWidthBlocks()
                + architectureWallStruct.getHalfThicknessBlocks();
        float gateHalf = (float) settlementTrailBranch.resolveClearance(streetConstructHandle)
                + WorldSetting.SETTLEMENT_GATE_MARGIN_BLOCKS;
        float length = centerlineRoadPathStruct.getLength();

        for (int s = 1; s < scratch.streets.size(); s++) {

            RoadPathStruct candidateRoadPathStruct = scratch.streets.get(s);
            int nearest = findNearestPoint(candidateRoadPathStruct, centerlineRoadPathStruct, roadQueryStruct);

            if (RoadPathUtility.locate(centerlineRoadPathStruct, candidateRoadPathStruct.getPointX(nearest),
                    candidateRoadPathStruct.getPointZ(nearest), roadQueryStruct)
                    > crossing)
                continue;

            float along = roadQueryStruct.getAlong();

            addGate(scratch, along - gateHalf, along + gateHalf, length);

            if (!scratch.spokes.contains(candidateRoadPathStruct))
                continue;

            ConstructHandle gatehouseConstructHandle =
                    settlementTrailBranch.drawRole(WorldSetting.SETTLEMENT_ROLE_GATEHOUSE, layoutRandomStruct);

            if (gatehouseConstructHandle == null)
                continue;

            RoadPathUtility.locate(candidateRoadPathStruct, candidateRoadPathStruct.getPointX(nearest),
                    candidateRoadPathStruct.getPointZ(nearest), roadQueryStruct);
            layoutManager.placeLotSpanning(
                    layoutDraftStruct, gatehouseConstructHandle, roadQueryStruct.getCenterX(),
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

    private boolean nearGate(SettlementPlanAsyncContainer scratch, float along, float clearance) {

        for (int i = 0; i < scratch.gateStarts.size(); i++)
            if (along >= scratch.gateStarts.getFloat(i) - clearance
                    && along <= scratch.gateEnds.getFloat(i) + clearance)
                return true;

        return false;
    }

    private void raiseTowers(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct,
            RoadPathStruct roadPathStruct,
            double centerX,
            double centerZ) {

        int spacing = settlementSiteStruct.getLayoutHandle().getTowerSpacingBlocks();
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        for (float along = spacing * EngineSetting.HALF; along < roadPathStruct.getLength(); along += spacing) {

            if (nearGate(scratch, along, WorldSetting.SETTLEMENT_TOWER_GATE_CLEARANCE_BLOCKS))
                continue;

            ConstructHandle constructHandle = settlementTrailBranch.drawRole(WorldSetting.SETTLEMENT_ROLE_WALL_TOWER,
                    layoutRandomStruct);

            if (constructHandle == null)
                return;

            RoadPathUtility.sampleAlong(roadPathStruct, along, roadQueryStruct);

            layoutManager.placeLotAt(
                    layoutDraftStruct, constructHandle,
                    ConstructPlacementUtility.resolveQuarterTurns(
                            constructHandle.getFront(), roadQueryStruct.getCenterX() - centerX,
                            roadQueryStruct.getCenterZ() - centerZ),
                    Math.round(roadQueryStruct.getCenterX()), Math.round(roadQueryStruct.getCenterZ()),
                    roadQueryStruct.getSurfaceY());
        }
    }

    // Overpasses \\

    private void placeOverpasses(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct) {

        LayoutHandle layoutHandle = settlementSiteStruct.getLayoutHandle();
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        int count = layoutRandomStruct.nextInt(
                layoutHandle.getOverpasses().getMin(), layoutHandle.getOverpasses().getMax());

        for (int i = 0; i < count && !scratch.spokes.isEmpty(); i++) {

            RoadPathStruct roadPathStruct = scratch.spokes.get(layoutRandomStruct.nextInt(0, scratch.spokes.size()
                    - 1));
            ConstructHandle constructHandle = settlementTrailBranch.drawRole(WorldSetting.SETTLEMENT_ROLE_OVERPASS,
                    layoutRandomStruct);

            RoadPathUtility.sampleAlong(roadPathStruct, roadPathStruct.getLength() * layoutRandomStruct.nextRange(
                    WorldSetting.SETTLEMENT_OVERPASS_START_FRACTION, WorldSetting.SETTLEMENT_OVERPASS_END_FRACTION),
                    roadQueryStruct);

            if (constructHandle == null || roadQueryStruct.getSpan() != RoadSpanType.GROUND)
                continue;

            layoutManager.placeLotSpanning(
                    layoutDraftStruct, constructHandle, roadQueryStruct.getCenterX(), roadQueryStruct.getCenterZ(),
                    roadQueryStruct.getSurfaceY(),
                    roadQueryStruct.getHeadingX(), roadQueryStruct.getHeadingZ());
        }
    }

    // Lots \\

    private void fillLots(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct,
            double centerX,
            double centerZ) {

        LayoutHandle layoutHandle = settlementSiteStruct.getLayoutHandle();
        ArchitectureHandle architectureHandle = settlementSiteStruct.getArchitectureHandle();
        ConstructHandle streetConstructHandle = constructManager.resolveRoad(LayoutRoadKind.STREET, architectureHandle);
        double frontDistance = settlementTrailBranch.resolveClearance(streetConstructHandle)
                + layoutHandle.getSetbackBlocks();
        double radiusSq = (double) layoutHandle.getRadiusBlocks() * layoutHandle.getRadiusBlocks();
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        queueRoles(scratch, layoutHandle, layoutRandomStruct);

        int queued = 0;
        int attempts = 0;

        for (int s = 0; s < scratch.streets.size() && queued < scratch.roleQueue.size(); s++) {

            RoadPathStruct roadPathStruct = scratch.streets.get(s);
            float end = roadPathStruct.getLength() - WorldSetting.SETTLEMENT_LOT_EDGE_BLOCKS;

            for (float along = WorldSetting.SETTLEMENT_LOT_EDGE_BLOCKS; along < end
                    && queued < scratch.roleQueue.size(); along += WorldSetting.SETTLEMENT_LOT_STEP_BLOCKS) {

                RoadPathUtility.sampleAlong(roadPathStruct, along, roadQueryStruct);

                double deltaX = roadQueryStruct.getCenterX() - centerX;
                double deltaZ = roadQueryStruct.getCenterZ() - centerZ;

                if (roadQueryStruct.getSpan() != RoadSpanType.GROUND || deltaX * deltaX + deltaZ * deltaZ > radiusSq)
                    continue;

                for (int side = -1; side <= 1 && queued < scratch.roleQueue.size(); side += EngineSetting.SIGN_STEP) {

                    ConstructHandle constructHandle = settlementTrailBranch.drawRole(scratch.roleQueue.get(queued),
                            layoutRandomStruct);

                    boolean placed = constructHandle != null && layoutManager.placeLotFacing(
                            layoutDraftStruct, constructHandle, roadQueryStruct.getCenterX(),
                            roadQueryStruct.getCenterZ(), roadQueryStruct.getSurfaceY(),
                            roadQueryStruct.getHeadingX(), roadQueryStruct.getHeadingZ(), side, frontDistance) != null;

                    if (placed || constructHandle == null || ++attempts >= WorldSetting.SETTLEMENT_ROLE_ATTEMPTS) {
                        queued++;
                        attempts = 0;
                    }
                }
            }
        }
    }

    private void queueRoles(
            SettlementPlanAsyncContainer scratch,
            LayoutHandle layoutHandle,
            LayoutRandomStruct layoutRandomStruct) {

        ObjectArrayList<LayoutRoleStruct> roles = layoutHandle.getRoles();

        for (int i = 0; i < roles.size(); i++) {

            LayoutRoleStruct layoutRoleStruct = roles.get(i);
            int count = layoutRandomStruct.nextInt(layoutRoleStruct.getCount().getMin(),
                    layoutRoleStruct.getCount().getMax());

            for (int j = 0; j < count; j++)
                scratch.roleQueue.add(layoutRoleStruct.getRole());
        }

        while (scratch.roleQueue.size() < layoutHandle.getMaxLots())
            scratch.roleQueue.add(layoutHandle.getFillRole());
    }

    // Trails \\

    private void layTrails(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutRandomStruct layoutRandomStruct) {

        LayoutHandle layoutHandle = settlementSiteStruct.getLayoutHandle();
        int count = layoutRandomStruct.nextInt(layoutHandle.getOutposts().getMin(),
                layoutHandle.getOutposts().getMax());

        for (int i = 0; i < count && !scratch.exitX.isEmpty(); i++) {

            int exit = layoutRandomStruct.nextInt(0, scratch.exitX.size() - 1);
            double turn = layoutRandomStruct.nextSigned() * WorldSetting.SETTLEMENT_TRAIL_MAX_TURN_RADIANS;
            double headingX = scratch.exitHeadingX.getDouble(exit);
            double headingZ = scratch.exitHeadingZ.getDouble(exit);

            settlementTrailBranch.layTrail(
                    layoutDraftStruct, scratch, settlementSiteStruct.getArchitectureHandle(), layoutRandomStruct,
                    scratch.exitX.getDouble(exit), scratch.exitZ.getDouble(exit), scratch.exitY.getFloat(exit),
                    RoadPathUtility.turnHeadingX(headingX, headingZ, turn),
                    RoadPathUtility.turnHeadingZ(headingX, headingZ, turn),
                    layoutRandomStruct.nextInt(layoutHandle.getTrailLengthBlocks().getMin(),
                            layoutHandle.getTrailLengthBlocks().getMax()),
                    layoutHandle.getOutpostChance());
        }
    }
}
