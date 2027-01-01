package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.questpipeline.landmark.LandmarkHandle;
import application.bootstrap.questpipeline.landmarkmanager.LandmarkManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcWayBranch extends BranchPackage {

    /*
     * How people tell each other the way, for NpcManager, as anybody would who has no map: how many paces off and which
     * way, along the road when one leads there, and what it stands by. describe() writes the way from where somebody
     * stands to a block of the planet's plans into a line, and findLandmark() finds the nearest building of the kind a
     * talk asked after, in what is known of the settlements about without any of them having come into the world.
     */

    // Internal
    private LandmarkManager landmarkManager;
    private SettlementManager settlementManager;
    private NpcFrameBranch npcFrameBranch;
    private NpcPlaceBranch npcPlaceBranch;

    // Landmark
    private LandmarkHandle foundLandmarkHandle;
    private double foundX;
    private double foundZ;

    // Scratch
    private IntArrayList placeScratch;
    private ObjectArrayList<LayoutPlanStruct> layoutScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.placeScratch = new IntArrayList();
        this.layoutScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.landmarkManager = get(LandmarkManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
    }

    // Describe \\

    void describe(EntityInstance entityInstance, double toX, double toZ, StringBuilder out) {

        npcFrameBranch.locate(entityInstance);

        WorldHandle worldHandle = entityInstance.getWorldHandle();
        double fromX = npcFrameBranch.getLocatedX();
        double fromZ = npcFrameBranch.getLocatedZ();

        npcFrameBranch.unfold(worldHandle, fromX, fromZ, toX, toZ);

        double deltaX = npcFrameBranch.getUnfoldedX() - fromX;
        double deltaZ = npcFrameBranch.getUnfoldedZ() - fromZ;
        double distance = Math.hypot(deltaX, deltaZ);

        if (distance < EntitySetting.NPC_WAY_HERE_BLOCKS) {
            out.append(EntitySetting.NPC_WAY_HERE);
            return;
        }

        if (distance > EntitySetting.NPC_WAY_ROAD_MIN_BLOCKS
                && isByRoad(worldHandle, fromX, fromZ, fromX + deltaX, fromZ + deltaZ))
            out.append(EntitySetting.NPC_WAY_ROAD);

        appendDistance(distance, out);
        out.append(resolveCompass(deltaX, deltaZ));

        LandmarkHandle landmarkHandle = findBeside(worldHandle, toX, toZ);

        if (landmarkHandle != null)
            out.append(EntitySetting.NPC_WAY_BY).append(landmarkHandle.getCalled());
    }

    private static void appendDistance(double distance, StringBuilder out) {

        if (distance < EntitySetting.NPC_WAY_STEPS_BLOCKS) {
            out.append(EntitySetting.NPC_WAY_STEPS);
            return;
        }

        int rounding = distance < EntitySetting.NPC_WAY_FINE_BLOCKS
                ? EntitySetting.NPC_WAY_FINE_ROUNDING
                : distance < EntitySetting.NPC_WAY_COARSE_BLOCKS
                        ? EntitySetting.NPC_WAY_ROUNDING
                        : EntitySetting.NPC_WAY_COARSE_ROUNDING;

        out.append(EntitySetting.NPC_WAY_PACES_BEFORE)
                .append(Math.round(distance / rounding) * rounding)
                .append(EntitySetting.NPC_WAY_PACES_AFTER);
    }

    private static String resolveCompass(double deltaX, double deltaZ) {

        String[] compass = EntitySetting.NPC_WAY_COMPASS;
        double turn = Math.atan2(deltaZ, deltaX) / EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        return compass[Math.floorMod((int) Math.round(turn * compass.length), compass.length)];
    }

    private boolean isByRoad(WorldHandle worldHandle, double fromX, double fromZ, double toX, double toZ) {

        settlementManager.collectLayouts(
                worldHandle, Math.min(fromX, toX), Math.min(fromZ, toZ), Math.max(fromX, toX), Math.max(fromZ, toZ),
                layoutScratch);

        for (int i = 0; i < layoutScratch.size(); i++) {

            LayoutPlanStruct layoutPlanStruct = layoutScratch.get(i);

            if (layoutPlanStruct.getLayoutHandle() != null)
                continue;

            for (RoadPathStruct roadPathStruct : layoutPlanStruct.getPaths())
                if (isAlong(worldHandle, layoutPlanStruct, roadPathStruct, fromX, fromZ)
                        && isAlong(worldHandle, layoutPlanStruct, roadPathStruct, toX, toZ))
                    return true;
        }

        return false;
    }

    private boolean isAlong(
            WorldHandle worldHandle,
            LayoutPlanStruct layoutPlanStruct,
            RoadPathStruct roadPathStruct,
            double x,
            double z) {

        double reach = EntitySetting.NPC_WAY_ROAD_BLOCKS;

        npcFrameBranch.unfold(worldHandle, layoutPlanStruct.getReferenceX(), layoutPlanStruct.getReferenceZ(), x, z);

        for (int point = 0; point < roadPathStruct.getPointCount(); point++) {

            double deltaX = roadPathStruct.getPointX(point) - npcFrameBranch.getUnfoldedX();
            double deltaZ = roadPathStruct.getPointZ(point) - npcFrameBranch.getUnfoldedZ();

            if (deltaX * deltaX + deltaZ * deltaZ < reach * reach)
                return true;
        }

        return false;
    }

    private LandmarkHandle findBeside(WorldHandle worldHandle, double x, double z) {

        LandmarkHandle foundLandmarkHandle = null;
        double nearest = Double.POSITIVE_INFINITY;

        npcPlaceBranch.collect(worldHandle, x, z, EntitySetting.NPC_WAY_LANDMARK_BLOCKS, placeScratch);

        for (int i = 0; i < placeScratch.size(); i++) {

            LandmarkHandle landmarkHandle = resolveLandmark(placeScratch.getInt(i));
            double distance = npcPlaceBranch.measureBlocks(worldHandle, placeScratch.getInt(i), x, z);

            if (landmarkHandle != null && distance >= EntitySetting.NPC_WAY_HERE_BLOCKS && distance < nearest) {
                foundLandmarkHandle = landmarkHandle;
                nearest = distance;
            }
        }

        return foundLandmarkHandle;
    }

    // Landmark \\

    boolean findLandmark(EntityInstance entityInstance, CharSequence heard) {

        this.foundLandmarkHandle = findAsked(heard);

        if (foundLandmarkHandle == null)
            return false;

        WorldHandle worldHandle = entityInstance.getWorldHandle();
        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();

        npcFrameBranch.locate(entityInstance);

        double x = npcFrameBranch.getLocatedX();
        double z = npcFrameBranch.getLocatedZ();
        double nearest = Double.POSITIVE_INFINITY;

        npcPlaceBranch.collect(worldHandle, x, z, EntitySetting.NPC_WAY_ASKED_BLOCKS, placeScratch);

        for (int i = 0; i < placeScratch.size(); i++) {

            int place = placeScratch.getInt(i);
            double distance = npcPlaceBranch.measureBlocks(worldHandle, place, x, z);

            if (resolveLandmark(place) != foundLandmarkHandle || distance >= nearest)
                continue;

            nearest = distance;
            this.foundX = npcPlaceTableStruct.getAnchorX(place) + WorldSetting.BLOCK_CENTER_OFFSET;
            this.foundZ = npcPlaceTableStruct.getAnchorZ(place) + WorldSetting.BLOCK_CENTER_OFFSET;
        }

        return nearest < Double.POSITIVE_INFINITY;
    }

    private LandmarkHandle findAsked(CharSequence heard) {

        int start = DialogueTextUtility.findWordStart(heard, 0);

        while (start < heard.length()) {

            int end = DialogueTextUtility.findWordEnd(heard, start);
            LandmarkHandle landmarkHandle =
                    landmarkManager.findAsked(DialogueTextUtility.hashWord(heard, start, end));

            if (landmarkHandle != null)
                return landmarkHandle;

            start = DialogueTextUtility.findWordStart(heard, end);
        }

        return null;
    }

    private LandmarkHandle resolveLandmark(int place) {
        return landmarkManager.findLandmark(npcPlaceBranch.getPlaces().getConstruct(place).getConstructName());
    }

    // Accessible \\

    String getFoundCalled() {
        return foundLandmarkHandle.getCalled();
    }

    double getFoundX() {
        return foundX;
    }

    double getFoundZ() {
        return foundZ;
    }
}
