package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMastStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOctantGridStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPiece;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.shipwrightpipeline.util.ShipRopeUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipwrightRigBranch extends BranchPackage {

    /*
     * Works out a blueprint's spars, canvas and rope. The bowsprit is worked out from the bow alone on every hull long
     * enough to carry one: it runs forward from just inboard of the stem over the deck there, rising an octant every
     * few, as long as the hull's length sets. The player only steps a mast at its place on the centre line; everything
     * else about it follows from the hull. It is stepped on the lowest deck drawn under both its octants, never below a
     * deck drawn shorter than the rest, and its head stands over the lowest deck any mast rises from as high as the
     * hull's length and beam let it, the middle mast tallest and each a share lower the farther along the line of masts
     * it stands, so a mast stepped through a raised deck is no taller for it. Its sails follow from that height: the
     * course clears the deck by a man's height and each sail above stands a fixed pitch over the last under its own
     * yard, as many as fit under the mast's head, each narrower than the one below, the course as wide as the hull is
     * there. A mast tall enough to carry its course, topsail and topgallant gets a crow's nest, a railed platform over
     * the topgallant that lifts every sail above it clear. Every mast is rigged so each sail and the nest can be
     * reached: its shrouds step down and out either side as ratlines the crew climb, close in under the nest's rim,
     * level with its floor, where its rail is left open, or under the mast's head where it has none, and spreading
     * wider toward the foot, which lands on a channel standing out from the hull at the deck's edge; over a nest a
     * ladder runs up the after face of the mast from the nest to the head, past every yard above it; a stay runs
     * forward and down from its head to the foot of the next mast forward, or to the bowsprit's tip. Masts are named
     * from the bow aft. Spars and canvas are laid as boxes of their own in sub-voxels, canvas a single sub-voxel thick;
     * rope is never built of sub-voxels but laid as flat quads its texture is drawn on, the ratlines a sheet of netting
     * a step at a time and every stay two crossed ribbons, so the rig stays light however tall it stands.
     */

    // Internal
    private ShipwrightHullBranch shipwrightHullBranch;
    private ShipwrightFittingBranch shipwrightFittingBranch;

    // Scratch
    private IntArrayList ladderScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.ladderScratch = new IntArrayList();
    }

    @Override
    protected void get() {

        this.shipwrightHullBranch = get(ShipwrightHullBranch.class);
        this.shipwrightFittingBranch = get(ShipwrightFittingBranch.class);
    }

    // Bowsprit \\

    private int resolveBowspritLength(ShipLayoutStruct shipLayoutStruct) {
        return Math.max(ShipwrightSetting.SHIP_BOWSPRIT_MIN_LENGTH, Math.min(ShipwrightSetting.SHIP_BOWSPRIT_MAX_LENGTH,
                Math.round(resolveHullLength(shipLayoutStruct) * ShipwrightSetting.SHIP_BOWSPRIT_LENGTH_SHARE)));
    }

    void addBowsprit(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        int stem = findStem(shipLayoutStruct);

        if (stem == EngineSetting.INDEX_NOT_FOUND
                || resolveHullLength(shipLayoutStruct) < ShipwrightSetting.SHIP_BOWSPRIT_MIN_HULL_LENGTH)
            return;

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int deck = shipwrightHullBranch.findColumnTop(shipLayoutStruct, stem, center);
        int startX = shipLayoutStruct.getOriginX() + stem + 1 - ShipwrightSetting.SHIP_BOWSPRIT_INBOARD;
        int endX = shipLayoutStruct.getOriginX() + stem + 1 + resolveBowspritLength(shipLayoutStruct);
        VehiclePartStruct bowspritVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_BOWSPRIT, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_SPAR);
        int rise = 0;

        for (int x = startX; x < endX; x += ShipwrightSetting.SHIP_BOWSPRIT_RUN) {

            int y = deck + 1 + rise;

            bowspritVehiclePartStruct.addBox(
                    x * octant,
                    y * octant,
                    (center - 1) * octant,
                    Math.min(x + ShipwrightSetting.SHIP_BOWSPRIT_RUN, endX) * octant,
                    (y + ShipwrightSetting.SHIP_BOWSPRIT_DEPTH) * octant,
                    (center + 1) * octant);
            rise++;
        }

        shipLayoutStruct.addPart(bowspritVehiclePartStruct);
        shipLayoutStruct.setBowspritTip(endX * octant, (deck + rise + ShipwrightSetting.SHIP_BOWSPRIT_DEPTH) * octant);
    }

    private int findStem(ShipLayoutStruct shipLayoutStruct) {

        for (int x = ShipwrightSetting.SHIP_SHEET_LENGTH - 1; x >= 0; x--)
            if (shipwrightHullBranch.findColumnTop(shipLayoutStruct, x, ShipwrightSetting.SHIP_SHEET_HALF_BREADTH)
                    != ShipwrightSetting.SHIP_LEVEL_NONE)
                return x;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int findStern(ShipLayoutStruct shipLayoutStruct) {

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            if (shipwrightHullBranch.findColumnTop(shipLayoutStruct, x, ShipwrightSetting.SHIP_SHEET_HALF_BREADTH)
                    != ShipwrightSetting.SHIP_LEVEL_NONE)
                return x;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int resolveHullLength(ShipLayoutStruct shipLayoutStruct) {

        int stern = findStern(shipLayoutStruct);

        return stern == EngineSetting.INDEX_NOT_FOUND ? 0 : findStem(shipLayoutStruct) - stern + 1;
    }

    // Rig \\

    void addRig(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        ObjectArrayList<ShipMastStruct> masts = shipBlueprintStruct.getMasts();
        VehiclePartStruct topsVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_TOPS, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_DECK);
        VehiclePartStruct staysVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_STAYS, VehiclePartRole.RIGGING, ShipwrightSetting.SHIP_TEXTURE_ROPE);
        VehiclePartStruct channelsVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_CHANNELS, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_HULL);
        ObjectArrayList<VehiclePartStruct> canvas = new ObjectArrayList<>();

        int base = resolveHeadBase(shipLayoutStruct, masts);
        boolean raft = shipBlueprintStruct.isRaft();

        for (int i = 0; i < masts.size(); i++) {

            ShipMastStruct shipMastStruct = masts.get(i);
            int deck = resolveDeckLayer(shipLayoutStruct, shipMastStruct);

            if (deck == ShipwrightSetting.SHIP_LEVEL_NONE) {
                shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_MAST_NO_HULL);
                shipLayoutStruct.addMast(0, 0, false);
                continue;
            }

            int foot = resolveFootLayer(shipBlueprintStruct, shipMastStruct);

            if (isBlocked(shipLayoutStruct, shipMastStruct, foot, deck))
                shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_MAST_BLOCKED);

            String mastName = resolveMastName(masts.size(), i);
            int height = raft
                    ? ShipwrightSetting.SHIP_RAFT_MAST_HEIGHT
                    : resolveMastHeight(shipLayoutStruct, i, masts.size(), deck, base);
            boolean nest = !raft && hasCrowsNest(height);
            int tiers = raft ? 1 : resolveTierCount(height, nest);

            shipLayoutStruct.addMast(height, tiers, nest);
            shipLayoutStruct.addPart(buildMast(shipLayoutStruct, shipMastStruct, mastName, foot, deck, height));
            addCanvas(shipLayoutStruct, shipMastStruct, mastName, deck, tiers, nest, raft, canvas);
            canvas.add(buildShrouds(shipLayoutStruct, shipMastStruct, mastName, deck, height, tiers, nest,
                    channelsVehiclePartStruct));

            if (nest) {
                addTop(shipLayoutStruct, shipMastStruct, deck, height, tiers, topsVehiclePartStruct);
                addMastLadder(shipLayoutStruct, shipMastStruct, mastName, deck, height, tiers, canvas);
            }

            addStay(shipBlueprintStruct, shipLayoutStruct, i, deck, height, staysVehiclePartStruct);
        }

        addSpringStays(shipLayoutStruct, masts, staysVehiclePartStruct);
        addFlag(shipLayoutStruct, masts);

        if (!topsVehiclePartStruct.isEmpty())
            shipLayoutStruct.addPart(topsVehiclePartStruct);

        for (int i = 0; i < canvas.size(); i++)
            if (!canvas.get(i).isEmpty())
                shipLayoutStruct.addPart(canvas.get(i));

        if (!staysVehiclePartStruct.isEmpty())
            shipLayoutStruct.addPart(staysVehiclePartStruct);

        if (!channelsVehiclePartStruct.isEmpty())
            shipLayoutStruct.addPart(channelsVehiclePartStruct);
    }

    private VehiclePartStruct buildMast(
            ShipLayoutStruct shipLayoutStruct,
            ShipMastStruct shipMastStruct,
            String mastName,
            int foot,
            int deck,
            int height) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int x = shipLayoutStruct.getOriginX() + shipMastStruct.getX();
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        VehiclePartStruct vehiclePartStruct = new VehiclePartStruct(
                mastName,
                VehiclePartRole.MAST,
                ShipwrightSetting.SHIP_TEXTURE_SPAR,
                ShipwrightSetting.SHIP_LINK_NONE,
                new Vector3(
                        (x + ShipwrightSetting.SHIP_MAST_OCTANTS * EngineSetting.HALF) * octant * scale,
                        (foot + 1) * octant * scale,
                        center * octant * scale),
                EngineSetting.AXIS_Y,
                0f);

        vehiclePartStruct.addBox(
                x * octant,
                (foot + 1) * octant,
                (center - 1) * octant,
                (x + ShipwrightSetting.SHIP_MAST_OCTANTS) * octant,
                resolveMastTop(height, deck),
                (center + 1) * octant);

        return vehiclePartStruct;
    }

    private boolean isBlocked(ShipLayoutStruct shipLayoutStruct, ShipMastStruct shipMastStruct, int foot, int deck) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int startX = shipLayoutStruct.getOriginX() + shipMastStruct.getX();

        for (int y = foot + 1; y <= deck + ShipwrightSetting.SHIP_DECKHOUSE_HEIGHT; y++)
            for (int z = center - 1; z <= center; z++)
                for (int x = startX; x < startX + ShipwrightSetting.SHIP_MAST_OCTANTS; x++) {

                    ShipPiece piece = shipOctantGridStruct.get(x, y, z);

                    if (piece == ShipPiece.STAIRS || piece == ShipPiece.WALLS)
                        return true;
                }

        return false;
    }

    private void addCanvas(
            ShipLayoutStruct shipLayoutStruct,
            ShipMastStruct shipMastStruct,
            String mastName,
            int deck,
            int tiers,
            boolean nest,
            boolean raft,
            ObjectArrayList<VehiclePartStruct> canvas) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH * octant;
        int fore = (shipLayoutStruct.getOriginX() + shipMastStruct.getX() + ShipwrightSetting.SHIP_MAST_OCTANTS)
                * octant;
        float width = shipwrightHullBranch.findWidestSection(shipLayoutStruct, shipMastStruct.getX()) * octant
                * ShipwrightSetting.SHIP_SAIL_SPAN_SHARE;
        float span = raft ? Math.min(width, ShipwrightSetting.SHIP_RAFT_SAIL_HALF_SPAN) : width;

        for (int tier = 0; tier < tiers; tier++) {

            String tierName = mastName + ShipwrightSetting.SHIP_SAIL_TIER_NAMES[tier];
            String yardName = tierName + ShipwrightSetting.SHIP_PART_YARD_SUFFIX;
            int base = resolveTierBase(nest, deck, tier);
            int head = base + (ShipwrightSetting.SHIP_SAIL_TIER_PITCH - 1) * octant;
            int sailHalf = Math.max(ShipwrightSetting.SHIP_SAIL_MIN_HALF_SPAN, Math.min(center,
                    Math.round(span * (float) Math.pow(ShipwrightSetting.SHIP_SAIL_TAPER, tier))));
            int yardHalf = Math.min(center, sailHalf + ShipwrightSetting.SHIP_YARD_OVERHANG);

            VehiclePartStruct yardVehiclePartStruct = new VehiclePartStruct(
                    yardName, VehiclePartRole.YARD, ShipwrightSetting.SHIP_TEXTURE_SPAR, mastName,
                    new Vector3(), EngineSetting.AXIS_Y, 0f);

            yardVehiclePartStruct.addBox(fore, head, center - yardHalf, fore + octant, head + octant,
                    center + yardHalf);

            VehiclePartStruct sailVehiclePartStruct = new VehiclePartStruct(
                    tierName, VehiclePartRole.SAIL, ShipwrightSetting.SHIP_TEXTURE_SAIL, yardName,
                    new Vector3(), EngineSetting.AXIS_Y, 0f);
            int sailX = fore + ShipwrightSetting.SHIP_SAIL_OFFSET;

            sailVehiclePartStruct.addBox(sailX, base, center - sailHalf, sailX + 1, head, center + sailHalf);

            canvas.add(yardVehiclePartStruct);
            canvas.add(sailVehiclePartStruct);
        }
    }

    private void addTop(
            ShipLayoutStruct shipLayoutStruct,
            ShipMastStruct shipMastStruct,
            int deck,
            int height,
            int tiers,
            VehiclePartStruct topsVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int reach = ShipwrightSetting.SHIP_CROWS_NEST_REACH;
        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int x = shipLayoutStruct.getOriginX() + shipMastStruct.getX();
        int floor = resolveNestFloor(height, deck, tiers);
        int minX = (x - reach) * octant;
        int maxX = (x + ShipwrightSetting.SHIP_MAST_OCTANTS + reach) * octant;
        int minZ = (center - 1 - reach) * octant;
        int maxZ = (center + 1 + reach) * octant;
        int railBottom = floor + octant;
        int railTop = railBottom + ShipwrightSetting.SHIP_CROWS_NEST_RAIL;
        int gapMinX = resolveShroudMiddle(shipLayoutStruct, shipMastStruct) - ShipwrightSetting.SHIP_SHROUD_HALF_SPAN;
        int gapMaxX = resolveShroudMiddle(shipLayoutStruct, shipMastStruct) + ShipwrightSetting.SHIP_SHROUD_HALF_SPAN;

        topsVehiclePartStruct.addBox(minX, floor, minZ, maxX, railBottom, maxZ);
        topsVehiclePartStruct.addBox(minX, railBottom, minZ, gapMinX, railTop, minZ + 1);
        topsVehiclePartStruct.addBox(gapMaxX, railBottom, minZ, maxX, railTop, minZ + 1);
        topsVehiclePartStruct.addBox(minX, railBottom, maxZ - 1, gapMinX, railTop, maxZ);
        topsVehiclePartStruct.addBox(gapMaxX, railBottom, maxZ - 1, maxX, railTop, maxZ);
        topsVehiclePartStruct.addBox(minX, railBottom, minZ + 1, minX + 1, railTop, maxZ - 1);
        topsVehiclePartStruct.addBox(maxX - 1, railBottom, minZ + 1, maxX, railTop, maxZ - 1);
    }

    // Shrouds \\

    private VehiclePartStruct buildShrouds(
            ShipLayoutStruct shipLayoutStruct,
            ShipMastStruct shipMastStruct,
            String mastName,
            int deck,
            int height,
            int tiers,
            boolean nest,
            VehiclePartStruct channelsVehiclePartStruct) {

        VehiclePartStruct shroudsVehiclePartStruct = createPart(
                mastName + ShipwrightSetting.SHIP_PART_SHROUDS_SUFFIX, VehiclePartRole.LADDER,
                ShipwrightSetting.SHIP_TEXTURE_RATLINES);
        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int top = nest
                ? resolveNestFloor(height, deck, tiers) + octant
                : resolveMastTop(height, deck) - ShipwrightSetting.SHIP_MAST_HEAD * octant;
        int middleX = resolveShroudMiddle(shipLayoutStruct, shipMastStruct);

        for (int side = 0; side < ShipwrightSetting.SHIP_SIDE_COUNT; side++)
            addShroudSide(shipLayoutStruct, shipMastStruct, deck, nest, top, middleX, side, shroudsVehiclePartStruct,
                    channelsVehiclePartStruct);

        return shroudsVehiclePartStruct;
    }

    private void addShroudSide(
            ShipLayoutStruct shipLayoutStruct,
            ShipMastStruct shipMastStruct,
            int deck,
            boolean nest,
            int top,
            int middleX,
            int side,
            VehiclePartStruct shroudsVehiclePartStruct,
            VehiclePartStruct channelsVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        boolean starboard = side == ShipwrightSetting.SHIP_SIDE_STARBOARD;
        int deckHalf = shipLayoutStruct.getSection(shipMastStruct.getX(), deck, side);
        int edgeHalf = Math.max(1, deckHalf) - 1;
        int edge = shipwrightHullBranch.findColumnTop(shipLayoutStruct, shipMastStruct.getX(),
                starboard ? ShipCellUtility.toStarboard(edgeHalf) : ShipCellUtility.toPort(edgeHalf));
        int bottom = (edge + 1 + ShipwrightSetting.SHIP_BULWARK_HEIGHT) * octant;

        if (deckHalf == 0 || top <= bottom)
            return;

        int inner = nest ? 1 + ShipwrightSetting.SHIP_CROWS_NEST_REACH : 1;
        int steps = Math.max(1, deckHalf - inner);
        int footSpan = ShipwrightSetting.SHIP_SHROUD_HALF_SPAN;
        int headSpan = nest ? footSpan
                : Math.min(footSpan, ShipwrightSetting.SHIP_MAST_OCTANTS * octant / EngineSetting.HALVES_PER_WHOLE);
        int minX = middleX - footSpan;
        int maxX = middleX + footSpan;
        int innerReach = inner * octant;
        int outerReach = deckHalf * octant + ShipwrightSetting.SHIP_CHANNEL_REACH_SUB_VOXELS;
        int sheet = ShipwrightSetting.SHIP_SHEET_BREADTH * octant;
        int middleZ = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH * octant;
        int outward = starboard ? 1 : -1;

        for (int step = 0; step < steps; step++) {

            int high = top - (top - bottom) * step / steps;
            int low = top - (top - bottom) * (step + 1) / steps;
            int near = resolveShroudReach(innerReach, outerReach, step, steps);
            int far = resolveShroudReach(innerReach, outerReach, step + 1, steps);
            int highSpan = resolveShroudReach(headSpan, footSpan, step, steps);
            int lowSpan = resolveShroudReach(headSpan, footSpan, step + 1, steps);

            addRatline(shroudsVehiclePartStruct, middleX, lowSpan, highSpan, low, high, middleZ + near * outward,
                    Math.clamp(middleZ + far * outward, 0, sheet));
        }

        if (starboard)
            addChannel(channelsVehiclePartStruct, minX, maxX, bottom, middleZ + deckHalf * octant,
                    Math.min(sheet, middleZ + outerReach));
        else
            addChannel(channelsVehiclePartStruct, minX, maxX, bottom, Math.max(0, middleZ - outerReach),
                    middleZ - deckHalf * octant);
    }

    private int resolveShroudReach(int innerReach, int outerReach, int step, int steps) {

        float share = (float) Math.pow((float) step / steps, ShipwrightSetting.SHIP_SHROUD_CURVE);

        return innerReach + Math.round((outerReach - innerReach) * share);
    }

    private void addChannel(
            VehiclePartStruct channelsVehiclePartStruct,
            int minX,
            int maxX,
            int top,
            int minZ,
            int maxZ) {
        if (maxZ > minZ)
            channelsVehiclePartStruct.addBox(minX, top - ShipwrightSetting.SHIP_CHANNEL_THICKNESS_SUB_VOXELS, minZ,
                    maxX, top, maxZ);
    }

    private void addMastLadder(
            ShipLayoutStruct shipLayoutStruct,
            ShipMastStruct shipMastStruct,
            String mastName,
            int deck,
            int height,
            int tiers,
            ObjectArrayList<VehiclePartStruct> canvas) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int x = shipLayoutStruct.getOriginX() + shipMastStruct.getX();
        int bottom = resolveNestFloor(height, deck, tiers) / octant + 1;
        int top = resolveMastTop(height, deck) / octant - ShipwrightSetting.SHIP_MAST_HEAD;

        if (top <= bottom)
            return;

        VehiclePartStruct ladderVehiclePartStruct = createPart(
                mastName + ShipwrightSetting.SHIP_PART_MAST_LADDER_SUFFIX, VehiclePartRole.LADDER,
                ShipwrightSetting.SHIP_TEXTURE_RUNGS);
        VehiclePartStruct railsVehiclePartStruct = createPart(
                mastName + ShipwrightSetting.SHIP_PART_MAST_LADDER_RAILS_SUFFIX, VehiclePartRole.LADDER,
                ShipwrightSetting.SHIP_TEXTURE_SPAR);

        ladderScratch.clear();
        ladderScratch.add(x - 1);
        ladderScratch.add(bottom);
        ladderScratch.add(center - 1);
        ladderScratch.add(x);
        ladderScratch.add(top);
        ladderScratch.add(center + 1);
        ladderScratch.add(0);
        shipwrightFittingBranch.addLadder(ladderScratch, 0, ladderVehiclePartStruct, railsVehiclePartStruct);

        canvas.add(railsVehiclePartStruct);
        canvas.add(ladderVehiclePartStruct);
    }

    private void addRatline(
            VehiclePartStruct shroudsVehiclePartStruct,
            int middleX,
            int lowSpan,
            int highSpan,
            int low,
            int high,
            int innerZ,
            int outerZ) {
        shroudsVehiclePartStruct.addQuad(GeometrySetting.SUB_VOXEL_FACE_POSITIVE_Z,
                middleX - lowSpan, low, outerZ,
                middleX + lowSpan, low, outerZ,
                middleX + highSpan, high, innerZ,
                middleX - highSpan, high, innerZ);
    }

    private int resolveShroudMiddle(ShipLayoutStruct shipLayoutStruct, ShipMastStruct shipMastStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;

        return (shipLayoutStruct.getOriginX() + shipMastStruct.getX()) * octant
                + ShipwrightSetting.SHIP_MAST_OCTANTS * octant / EngineSetting.HALVES_PER_WHOLE;
    }

    // Stays \\

    private void addStay(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            int mastIndex,
            int deck,
            int height,
            VehiclePartStruct staysVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        ObjectArrayList<ShipMastStruct> masts = shipBlueprintStruct.getMasts();
        ShipMastStruct shipMastStruct = masts.get(mastIndex);
        int startX = (shipLayoutStruct.getOriginX() + shipMastStruct.getX() + ShipwrightSetting.SHIP_MAST_OCTANTS)
                * octant;
        int top = resolveMastTop(height, deck) - ShipwrightSetting.SHIP_MAST_HEAD * octant;
        int endX;
        int bottom;

        if (mastIndex + 1 < masts.size()) {

            ShipMastStruct forwardShipMastStruct = masts.get(mastIndex + 1);
            int forwardDeck = resolveDeckLayer(shipLayoutStruct, forwardShipMastStruct);

            if (forwardDeck == ShipwrightSetting.SHIP_LEVEL_NONE)
                return;

            endX = (shipLayoutStruct.getOriginX() + forwardShipMastStruct.getX()) * octant;
            bottom = (forwardDeck + 1 + ShipwrightSetting.SHIP_STAY_FOOT) * octant;
        } else if (shipLayoutStruct.hasBowsprit()) {
            endX = shipLayoutStruct.getBowspritTipX();
            bottom = shipLayoutStruct.getBowspritTipY();
        } else {
            return;
        }

        int z = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH * octant;

        if (endX <= startX || top <= bottom)
            return;

        ShipRopeUtility.addRope(staysVehiclePartStruct, startX, top, z, endX, bottom, z);
    }

    private void addSpringStays(
            ShipLayoutStruct shipLayoutStruct,
            ObjectArrayList<ShipMastStruct> masts,
            VehiclePartStruct staysVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int z = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH * octant;

        for (int i = 0; i + 1 < masts.size(); i++) {

            int aftDeck = resolveDeckLayer(shipLayoutStruct, masts.get(i));
            int foreDeck = resolveDeckLayer(shipLayoutStruct, masts.get(i + 1));

            if (aftDeck == ShipwrightSetting.SHIP_LEVEL_NONE || foreDeck == ShipwrightSetting.SHIP_LEVEL_NONE)
                continue;

            int fromX = (shipLayoutStruct.getOriginX() + masts.get(i).getX() + ShipwrightSetting.SHIP_MAST_OCTANTS)
                    * octant;
            int toX = (shipLayoutStruct.getOriginX() + masts.get(i + 1).getX()) * octant;
            int fromY = resolveMastTop(shipLayoutStruct.getMastHeight(i), aftDeck)
                    - ShipwrightSetting.SHIP_MAST_HEAD * octant;
            int toY = resolveMastTop(shipLayoutStruct.getMastHeight(i + 1), foreDeck)
                    - ShipwrightSetting.SHIP_MAST_HEAD * octant;

            if (toX > fromX)
                ShipRopeUtility.addRope(staysVehiclePartStruct, fromX, fromY, z, toX, toY, z);
        }
    }

    // Flag \\

    private void addFlag(ShipLayoutStruct shipLayoutStruct, ObjectArrayList<ShipMastStruct> masts) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int tallest = EngineSetting.INDEX_NOT_FOUND;
        int head = 0;

        for (int i = 0; i < masts.size(); i++) {

            int deck = resolveDeckLayer(shipLayoutStruct, masts.get(i));

            if (deck == ShipwrightSetting.SHIP_LEVEL_NONE
                    || resolveMastTop(shipLayoutStruct.getMastHeight(i), deck) <= head)
                continue;

            tallest = i;
            head = resolveMastTop(shipLayoutStruct.getMastHeight(i), deck);
        }

        if (tallest == EngineSetting.INDEX_NOT_FOUND)
            return;

        int staff = ShipwrightSetting.SHIP_FLAG_STAFF_SUB_VOXELS;
        int middleX = (shipLayoutStruct.getOriginX() + masts.get(tallest).getX()) * octant
                + ShipwrightSetting.SHIP_MAST_OCTANTS * octant / EngineSetting.HALVES_PER_WHOLE;
        int middleZ = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH * octant;
        int top = head + ShipwrightSetting.SHIP_FLAG_STAFF_OCTANTS * octant;
        int hoist = middleX - staff / EngineSetting.HALVES_PER_WHOLE;
        VehiclePartStruct staffVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_FLAG_STAFF, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_SPAR);
        VehiclePartStruct flagVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_FLAG, VehiclePartRole.FLAG, ShipwrightSetting.SHIP_TEXTURE_FLAG);

        staffVehiclePartStruct.addBox(middleX - staff / EngineSetting.HALVES_PER_WHOLE, head,
                middleZ - staff / EngineSetting.HALVES_PER_WHOLE, middleX + staff / EngineSetting.HALVES_PER_WHOLE, top,
                middleZ + staff / EngineSetting.HALVES_PER_WHOLE);
        flagVehiclePartStruct.addBox(Math.max(0, hoist - ShipwrightSetting.SHIP_FLAG_LENGTH_SUB_VOXELS),
                top - ShipwrightSetting.SHIP_FLAG_HEIGHT_SUB_VOXELS, middleZ, hoist, top, middleZ + 1);

        shipLayoutStruct.addPart(staffVehiclePartStruct);
        shipLayoutStruct.addPart(flagVehiclePartStruct);
    }

    // Mast \\

    private int resolveDeckLayer(ShipLayoutStruct shipLayoutStruct, ShipMastStruct shipMastStruct) {
        return shipwrightHullBranch.findColumnTop(shipLayoutStruct, shipMastStruct.getX(),
                ShipwrightSetting.SHIP_SHEET_HALF_BREADTH);
    }

    private int resolveFootLayer(ShipBlueprintStruct shipBlueprintStruct, ShipMastStruct shipMastStruct) {

        int deck = Math.max(shipBlueprintStruct.findLowestDeck(shipMastStruct.getX()),
                shipBlueprintStruct.findLowestDeck(shipMastStruct.getX() + ShipwrightSetting.SHIP_MAST_OCTANTS - 1));

        return Math.max(0, deck) * ShipwrightSetting.SHIP_DECK_HEIGHT;
    }

    private int resolveHeadBase(ShipLayoutStruct shipLayoutStruct, ObjectArrayList<ShipMastStruct> masts) {

        int base = Integer.MAX_VALUE;

        for (int i = 0; i < masts.size(); i++) {

            int deck = resolveDeckLayer(shipLayoutStruct, masts.get(i));

            if (deck != ShipwrightSetting.SHIP_LEVEL_NONE)
                base = Math.min(base, deck);
        }

        return base == Integer.MAX_VALUE ? 0 : base;
    }

    private int resolveMastHeight(ShipLayoutStruct shipLayoutStruct, int mastIndex, int mastCount, int deck, int base) {

        int length = resolveHullLength(shipLayoutStruct);
        int beam = 0;

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            beam = Math.max(beam,
                    shipwrightHullBranch.findWidestSection(shipLayoutStruct, x) * ShipwrightSetting.SHIP_SIDES);

        float tallest = Math.min(length * ShipwrightSetting.SHIP_MAST_HEIGHT_SHARE,
                beam * ShipwrightSetting.SHIP_MAST_BEAM_SHARE);
        float middle = (mastCount - 1) * EngineSetting.HALF;
        float offset = Math.abs(mastIndex - middle) / Math.max(1f, mastCount * EngineSetting.HALF);
        float share = 1f - ShipwrightSetting.SHIP_MAST_END_TAPER * Math.min(1f, offset);

        return Math.max(ShipwrightSetting.SHIP_MAST_MIN_HEIGHT,
                Math.min(ShipwrightSetting.SHIP_MAST_MAX_HEIGHT, base + Math.round(tallest * share) - deck));
    }

    private boolean hasCrowsNest(int height) {
        return resolveTierCount(height, true) >= ShipwrightSetting.SHIP_CROWS_NEST_TIERS;
    }

    private int resolveTierCount(int height, boolean nest) {

        int room = height - ShipwrightSetting.SHIP_SAIL_CLEARANCE - ShipwrightSetting.SHIP_MAST_HEAD
                - (nest ? ShipwrightSetting.SHIP_CROWS_NEST_GAP : 0);

        return Math.min(ShipwrightSetting.SHIP_SAIL_TIER_NAMES.length,
                Math.max(0, room / ShipwrightSetting.SHIP_SAIL_TIER_PITCH));
    }

    private int resolveTierBase(boolean nest, int deck, int tier) {

        int gap = nest && tier >= ShipwrightSetting.SHIP_CROWS_NEST_TIERS ? ShipwrightSetting.SHIP_CROWS_NEST_GAP : 0;

        return (deck + 1 + ShipwrightSetting.SHIP_SAIL_CLEARANCE + tier * ShipwrightSetting.SHIP_SAIL_TIER_PITCH + gap)
                * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
    }

    private int resolveNestFloor(int height, int deck, int tiers) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int floor = (deck + 1 + ShipwrightSetting.SHIP_SAIL_CLEARANCE
                + Math.min(tiers, ShipwrightSetting.SHIP_CROWS_NEST_TIERS) * ShipwrightSetting.SHIP_SAIL_TIER_PITCH)
                        * octant;

        return Math.min(floor, resolveMastTop(height, deck) - (ShipwrightSetting.SHIP_MAST_HEAD + 1) * octant);
    }

    private int resolveMastTop(int height, int deck) {
        return (deck + 1 + height) * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
    }

    String resolveMastName(int mastCount, int mastIndex) {

        int fromBow = mastCount - 1 - mastIndex;

        if (mastCount == 1)
            return ShipwrightSetting.SHIP_MAST_NAME_SINGLE;

        if (fromBow < ShipwrightSetting.SHIP_MAST_NAMES.length)
            return ShipwrightSetting.SHIP_MAST_NAMES[fromBow];

        return ShipwrightSetting.SHIP_MAST_NAME_PREFIX + (fromBow + 1);
    }

    // Utility \\

    private VehiclePartStruct createPart(String partName, VehiclePartRole role, String textureName) {
        return new VehiclePartStruct(
                partName, role, textureName, ShipwrightSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
    }
}
