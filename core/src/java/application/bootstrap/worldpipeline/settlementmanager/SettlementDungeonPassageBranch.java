package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.passagemanager.PassageManager;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.util.PassageProfileUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SettlementDungeonPassageBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the dungeon passage part: lays as many passages as its count draws, each cut by a passage construct its
     * role draws. The first in a dungeon with nothing laid yet finds its own way over the land through the site's
     * centre; every other sets out from an exit still open, on for as long as its length draws or, at the part's
     * chance, round to another exit on the same side near enough to reach. A passage that would break into a piece or
     * another passage on its way is drawn again from another exit a few times over. What it leaves to go on from, its
     * exits and the places constructs may stand, is the dungeon's from then on.
     */

    // Internal
    private ConstructManager constructManager;
    private PassageManager passageManager;
    private SettlementDungeonBranch settlementDungeonBranch;

    // Internal \\

    @Override
    protected void get() {

        this.constructManager = get(ConstructManager.class);
        this.passageManager = get(PassageManager.class);
        this.settlementDungeonBranch = get(SettlementDungeonBranch.class);
    }

    // Passages \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        settlementDungeonBranch.openClosed(scratch);

        int target = scratch.layoutRandomStruct.nextInt(layoutStepStruct.getCount().getMin(),
                layoutStepStruct.getCount().getMax());

        for (int laid = 0; laid < target; laid++) {

            LayoutDraftStruct layoutDraftStruct = scratch.layoutDraftStruct;
            PassagePathStruct passagePathStruct = layoutDraftStruct.getPassages().isEmpty()
                    && layoutDraftStruct.getLots().isEmpty()
                            ? layFromLand(scratch, layoutStepStruct)
                            : layFromExit(scratch, layoutStepStruct);

            if (passagePathStruct == null)
                break;

            layoutDraftStruct.addPassage(passagePathStruct);
            scratch.openExits.addElements(scratch.openExits.size(), passagePathStruct.getExits());
            scratch.stands.addElements(scratch.stands.size(), passagePathStruct.getStands());
        }

        settlementDungeonBranch.closeOpen(scratch);
    }

    private PassagePathStruct layFromLand(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        ConstructHandle constructHandle = drawPassage(scratch, layoutStepStruct);

        if (constructHandle == null || !constructHandle.getPassage().isOpenToSky())
            return null;

        return passageManager.planFromLand(
                scratch.layoutDraftStruct.getWorldHandle(), constructHandle,
                scratch.layoutDraftStruct.getArchitectureHandle(), scratch.layoutRandomStruct,
                scratch.hubX, scratch.hubZ, scratch.settlementSiteStruct.getLayoutHandle().getRadiusBlocks(),
                drawLength(scratch, layoutStepStruct), layoutStepStruct.getBend());
    }

    private PassagePathStruct layFromExit(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;

        for (int attempt = 0; attempt < WorldSetting.DUNGEON_PASSAGE_ATTEMPTS && !scratch.openExits.isEmpty();
                attempt++) {

            ConstructHandle constructHandle = drawPassage(scratch, layoutStepStruct);

            if (constructHandle == null)
                return null;

            int from = layoutRandomStruct.nextInt(0, scratch.openExits.size() - 1);
            double length = drawLength(scratch, layoutStepStruct);
            int to = layoutRandomStruct.next() < layoutStepStruct.getChance()
                    ? findLoop(scratch, from, length, constructHandle.getPassage().getMaxGrade())
                    : EngineSetting.INDEX_NOT_FOUND;
            LayoutExitStruct fromLayoutExitStruct = scratch.openExits.get(from);
            PassagePathStruct passagePathStruct = passageManager.planFromExit(
                    scratch.layoutDraftStruct.getWorldHandle(), constructHandle,
                    scratch.layoutDraftStruct.getArchitectureHandle(), layoutRandomStruct,
                    scratch.hubX, scratch.hubZ, scratch.settlementSiteStruct.getLayoutHandle().getRadiusBlocks(),
                    length, layoutStepStruct.getBend(), fromLayoutExitStruct,
                    to == EngineSetting.INDEX_NOT_FOUND ? null : scratch.openExits.get(to));

            if (passagePathStruct == null || breaksIn(scratch, passagePathStruct, to != EngineSetting.INDEX_NOT_FOUND))
                continue;

            settlementDungeonBranch.removeOpen(scratch, Math.max(from, to));

            if (to != EngineSetting.INDEX_NOT_FOUND)
                settlementDungeonBranch.removeOpen(scratch, Math.min(from, to));

            return passagePathStruct;
        }

        return null;
    }

    private ConstructHandle drawPassage(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {
        return constructManager.drawConstruct(ConstructType.PASSAGE, layoutStepStruct.getRole(),
                scratch.layoutDraftStruct.getArchitectureHandle(), scratch.layoutRandomStruct.next());
    }

    private double drawLength(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {
        return scratch.layoutRandomStruct.nextInt(layoutStepStruct.getLengthBlocks().getMin(),
                layoutStepStruct.getLengthBlocks().getMax());
    }

    // Loops \\

    private int findLoop(SettlementPlanAsyncContainer scratch, int from, double lengthBlocks, float maxGrade) {

        ObjectArrayList<LayoutExitStruct> openExits = scratch.openExits;
        LayoutExitStruct fromLayoutExitStruct = openExits.get(from);
        int first = scratch.layoutRandomStruct.nextInt(0, openExits.size() - 1);

        for (int i = 0; i < openExits.size(); i++) {

            int index = (first + i) % openExits.size();
            LayoutExitStruct layoutExitStruct = openExits.get(index);
            double distance = Math.hypot(layoutExitStruct.getX() - fromLayoutExitStruct.getX(),
                    layoutExitStruct.getZ() - fromLayoutExitStruct.getZ());
            int rise = Math.abs(layoutExitStruct.getFloorY() - fromLayoutExitStruct.getFloorY());

            if (index != from && !layoutExitStruct.takesPieces()
                    && layoutExitStruct.getHeadingX() * fromLayoutExitStruct.getHeadingX()
                            + layoutExitStruct.getHeadingZ() * fromLayoutExitStruct.getHeadingZ() > 0.0
                    && distance >= WorldSetting.DUNGEON_LOOP_MIN_BLOCKS && distance <= lengthBlocks
                    && rise <= distance * maxGrade * WorldSetting.DUNGEON_LOOP_GRADE_SHARE)
                return index;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Breaking In \\

    private boolean breaksIn(
            SettlementPlanAsyncContainer scratch,
            PassagePathStruct passagePathStruct,
            boolean looped) {

        RoadPathStruct centerlineRoadPathStruct = passagePathStruct.getCenterline();
        double end = looped
                ? centerlineRoadPathStruct.getLength() - WorldSetting.DUNGEON_PASSAGE_CLEAR_BLOCKS
                : Double.MAX_VALUE;

        for (int i = 0; i < centerlineRoadPathStruct.getPointCount(); i++) {

            float along = centerlineRoadPathStruct.getPointDistance(i);

            if (along < WorldSetting.DUNGEON_PASSAGE_CLEAR_BLOCKS || along > end)
                continue;

            double x = centerlineRoadPathStruct.getPointX(i);
            double z = centerlineRoadPathStruct.getPointZ(i);
            int floorY = (int) Math.floor(centerlineRoadPathStruct.getPointY(i));

            if (meetsLot(scratch, x, z, passagePathStruct.getHalfWidthBlocks()[i], floorY)
                    || meetsPassage(scratch, x, z, floorY))
                return true;
        }

        return false;
    }

    private boolean meetsLot(SettlementPlanAsyncContainer scratch, double x, double z, float halfWidth, int floorY) {

        ObjectArrayList<LayoutLotStruct> lots = scratch.layoutDraftStruct.getLots();

        for (int i = 0; i < lots.size(); i++) {

            LayoutLotStruct layoutLotStruct = lots.get(i);

            if (x + halfWidth >= layoutLotStruct.getMinX() && x - halfWidth <= layoutLotStruct.getMaxX()
                    && z + halfWidth >= layoutLotStruct.getMinZ() && z - halfWidth <= layoutLotStruct.getMaxZ()
                    && floorY + WorldSetting.DUNGEON_PASSAGE_HEIGHT_BLOCKS >= layoutLotStruct.getAnchorY()
                            + layoutLotStruct.getConstructHandle().getMinOffsetY()
                    && floorY <= layoutLotStruct.getAnchorY() + layoutLotStruct.getConstructHandle().getMaxOffsetY())
                return true;
        }

        return false;
    }

    private boolean meetsPassage(SettlementPlanAsyncContainer scratch, double x, double z, int floorY) {

        ObjectArrayList<PassagePathStruct> passages = scratch.layoutDraftStruct.getPassages();

        for (int i = 0; i < passages.size(); i++)
            if (PassageProfileUtility.isHollow(passages.get(i), x, z, floorY,
                    floorY + WorldSetting.DUNGEON_PASSAGE_HEIGHT_BLOCKS, scratch.roadQueryStruct))
                return true;

        return false;
    }
}
