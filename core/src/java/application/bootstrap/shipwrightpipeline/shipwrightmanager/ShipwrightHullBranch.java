package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOctantGridStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOpening;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPiece;
import application.bootstrap.shipwrightpipeline.shipwright.ShipWall;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class ShipwrightHullBranch extends BranchPackage {

    /*
     * Lays a blueprint's hull and everything built into it into the octant grid. Every deck's floor lies a deck's
     * height over the one below; the hull's side between two decks is blended layer by layer from the outline of the
     * deck below to the outline of the deck above, so decks drawn wider flare the side out and decks drawn a little
     * narrower draw it in, while a deck drawn more than SHIP_TUMBLEHOME_OCTANTS inside the one below rises from it with
     * straight sides, a raised deck standing on the open floor round it; a deck drawn past the end of the one below
     * rakes its stem or its stern up to it. A ship with no open decks is lofted instead wherever two decks, each drawn
     * in one piece, lie near enough in length and breadth: every layer between them runs the whole way round from the
     * lower outline to the upper along a quarter ellipse, so round decks make a round hull and a nose rounds up to the
     * roof, while a wing or a fin, drawn far wider or shorter than the deck beside it, keeps its straight sides.
     * Wherever no deck lies above, the deck below is open to the sky. The hull is shelled one octant thick wherever it
     * meets the outside, its open decks capping it, so the hollow inside is sealed and every raised deck's open end is
     * closed by a bulkhead; interior decks floor the inside at their height. Every open deck is ringed by a bulwark
     * where it looks out over nothing, the lowest of them the sill the sea comes aboard over. The waist is cut out of a
     * deck's floor wherever it is drawn, over open room below, and railed round wherever the floor left standing looks
     * down into it, so a deck cut through its middle is left as gangways either side over the deck below, open to the
     * sky; cut through several decks, the pit runs as deep, and cut through the bottom deck it opens the hull to the
     * sea below. A wall rises from its deck to the deck above it under cover, or a deckhouse high in the open, taking
     * down the waist's rail or the bulwark that stood there; a half wall stands waist high. A railing stands rail high
     * on open floor, or in place of the ship's own side up to the deck above, or of a bulwark, at a deck's edge,
     * lowering the sill to its deck where it opens the side, so a porch or a gallery is a deck railed round instead of
     * walled; a lip does the same with a low sill stepped over, so the side opens as a way in. Every rail is built as a
     * post up each octant under a handrail run out to the rails beside it. A stair always climbs one deck: an octant
     * per step along the way it faces, two octants wide, onto the floor a deck's height up just past its last tread,
     * and opens the floor over its run and over the floor before its foot, so a climber's head clears the deck above
     * from the first step. A ladder stands on two by two octants of floor and climbs to the floor right over it,
     * opening a hatchway there, or in the open up the face of the raised deck it faces. A boarding ladder hangs from
     * the edge of an open deck down the outside of the hull to its keel, clear of the widest of the side below, its
     * bulwark opened where it comes aboard. Every hull with an open deck has a ladder let into its side either side, as
     * near amidships as the side runs whole from above the bilge up to an open deck, its octants of planking opened for
     * the recess its rungs stand in and its bulwark opened where it comes aboard. A hatch lies in a floor over a deck:
     * set on an opening a stair or ladder climbs through it closes the whole of it, anywhere else it cuts its own. A
     * grate or a glass floor lies fixed over the whole of the opening it is set on, the waist's rail along it taken
     * down. Every placement that can be refused says why through its find...Problem query, which the table asks before
     * it sets anything down and the compile asks again before laying it. Every query about where floors lie goes
     * through here.
     */

    // Extent
    private int[] extent;
    private int[] aboveExtent;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.extent = new int[EngineSetting.RANGE_ENDS];
        this.aboveExtent = new int[EngineSetting.RANGE_ENDS];
    }

    // Sections \\

    void laySections(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        int height = ShipwrightSetting.SHIP_DECK_HEIGHT;
        int layers = shipBlueprintStruct.getDeckCount() * height;

        shipLayoutStruct.setSectionLayers(layers);

        for (int side = 0; side < ShipwrightSetting.SHIP_SIDE_COUNT; side++)
            for (int y = 0; y < layers; y++) {

                boolean lofted = y % height != 0 && isLofted(shipBlueprintStruct, y / height, side);

                for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
                    shipLayoutStruct.setSection(x, y, side, lofted
                            ? resolveLoft(shipBlueprintStruct, x, y / height, y % height, side)
                            : resolveSection(shipBlueprintStruct, x, y / height, y % height, side));
            }
    }

    private boolean isLofted(ShipBlueprintStruct shipBlueprintStruct, int deck, int side) {

        if (shipBlueprintStruct.getCategory().isOpenDecked()
                || !shipBlueprintStruct.resolveRun(deck, side, extent)
                || !shipBlueprintStruct.resolveRun(deck + 1, side, aboveExtent)
                || Math.abs(aboveExtent[0] - extent[0]) > ShipwrightSetting.SHIP_LOFT_MAX_OCTANTS
                || Math.abs(aboveExtent[1] - extent[1]) > ShipwrightSetting.SHIP_LOFT_MAX_OCTANTS)
            return false;

        for (int x = extent[0]; x <= extent[1]; x++) {

            float along = (float) (x - extent[0]) / Math.max(1, extent[1] - extent[0]);

            if (Math.abs(shipBlueprintStruct.getOutline(deck, x, side)
                    - sampleOutline(shipBlueprintStruct, deck + 1, side, aboveExtent, along))
                    > ShipwrightSetting.SHIP_LOFT_MAX_OCTANTS)
                return false;
        }

        return true;
    }

    private int resolveLoft(ShipBlueprintStruct shipBlueprintStruct, int x, int deck, int rise, int side) {

        float climb = (float) rise / ShipwrightSetting.SHIP_DECK_HEIGHT;
        int aft = Math.round(blendRound(extent[0], aboveExtent[0], climb, aboveExtent[0] > extent[0]));
        int fore = Math.round(blendRound(extent[1], aboveExtent[1], climb, aboveExtent[1] < extent[1]));

        if (x < aft || x > fore)
            return 0;

        float along = (float) (x - aft) / Math.max(1, fore - aft);
        float below = sampleOutline(shipBlueprintStruct, deck, side, extent, along);
        float above = sampleOutline(shipBlueprintStruct, deck + 1, side, aboveExtent, along);

        return Math.max(1, Math.round(blendRound(below, above, climb, above < below)));
    }

    private static float blendRound(float below, float above, float climb, boolean closing) {
        return closing
                ? above + (below - above) * (float) Math.sqrt(1f - climb * climb)
                : below + (above - below) * (float) Math.sqrt(1f - (1f - climb) * (1f - climb));
    }

    private static float sampleOutline(
            ShipBlueprintStruct shipBlueprintStruct,
            int deck,
            int side,
            int[] run,
            float along) {

        float x = run[0] + (run[1] - run[0]) * along;
        int from = (int) x;
        int to = Math.min(from + 1, run[1]);
        int near = shipBlueprintStruct.getOutline(deck, from, side);

        return near + (shipBlueprintStruct.getOutline(deck, to, side) - near) * (x - from);
    }

    private int resolveSection(ShipBlueprintStruct shipBlueprintStruct, int x, int deck, int rise, int side) {

        int below = shipBlueprintStruct.getOutline(deck, x, side);

        if (rise == 0)
            return below;

        int above = shipBlueprintStruct.getOutline(deck + 1, x, side);

        if (above == 0)
            return 0;

        if (below - above > ShipwrightSetting.SHIP_TUMBLEHOME_OCTANTS)
            return above;

        return Math.max(1, Math.round(below + (above - below) * (float) rise / ShipwrightSetting.SHIP_DECK_HEIGHT));
    }

    // Shell \\

    void layShell(ShipLayoutStruct shipLayoutStruct) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();

        for (int y = 0; y < shipLayoutStruct.getSectionLayers(); y++)
            for (int z = 0; z < ShipwrightSetting.SHIP_SHEET_BREADTH; z++)
                for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++) {

                    if (!shipLayoutStruct.isVolume(x, y, z))
                        continue;

                    ShipPiece piece = resolveShellPiece(shipLayoutStruct, x, y, z);

                    if (piece != null)
                        shipOctantGridStruct.set(shipLayoutStruct.getOriginX() + x, y, z, piece);
                }
    }

    private ShipPiece resolveShellPiece(ShipLayoutStruct shipLayoutStruct, int x, int y, int z) {

        boolean side = !shipLayoutStruct.isVolume(x + 1, y, z) || !shipLayoutStruct.isVolume(x - 1, y, z)
                || !shipLayoutStruct.isVolume(x, y, z + 1) || !shipLayoutStruct.isVolume(x, y, z - 1);
        boolean open = !shipLayoutStruct.isVolume(x, y + 1, z);
        boolean over = !shipLayoutStruct.isVolume(x, y - 1, z);

        if (y % ShipwrightSetting.SHIP_DECK_HEIGHT != 0)
            return side || open || over ? ShipPiece.HULL : null;

        if (open)
            return ShipPiece.WEATHER_DECK;

        if (side)
            return ShipPiece.HULL;

        return over ? ShipPiece.BOTTOM : ShipPiece.DECKS;
    }

    // Bulwarks \\

    void layBulwarks(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        boolean bare = shipBlueprintStruct.isRaft() || !shipBlueprintStruct.getCategory().isOpenDecked();
        int sill = shipLayoutStruct.getSectionLayers();

        for (int y = 0; y < shipLayoutStruct.getSectionLayers(); y += ShipwrightSetting.SHIP_DECK_HEIGHT)
            for (int z = 0; z < ShipwrightSetting.SHIP_SHEET_BREADTH; z++)
                for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++) {

                    if (shipOctantGridStruct.get(shipLayoutStruct.getOriginX() + x, y, z) != ShipPiece.WEATHER_DECK
                            || !isDeckEdge(shipLayoutStruct, x, y, z))
                        continue;

                    sill = Math.min(sill,
                            y + 1
                            + (bare ? 0 : layBulwark(shipOctantGridStruct, shipLayoutStruct.getOriginX() + x, y, z)));
                }

        shipLayoutStruct.setSillHeight(sill * GeometrySetting.SUB_BLOCK_SIZE);
    }

    private int layBulwark(ShipOctantGridStruct shipOctantGridStruct, int gridX, int y, int z) {

        for (int rise = 1; rise <= ShipwrightSetting.SHIP_BULWARK_HEIGHT; rise++) {

            if (!shipOctantGridStruct.isEmpty(gridX, y + rise, z))
                return rise - 1;

            shipOctantGridStruct.set(gridX, y + rise, z, ShipPiece.BULWARK);
        }

        return ShipwrightSetting.SHIP_BULWARK_HEIGHT;
    }

    private boolean isDeckEdge(ShipLayoutStruct shipLayoutStruct, int x, int y, int z) {

        boolean edge = !shipLayoutStruct.isVolume(x + 1, y, z) || !shipLayoutStruct.isVolume(x - 1, y, z)
                || !shipLayoutStruct.isVolume(x, y, z + 1) || !shipLayoutStruct.isVolume(x, y, z - 1);

        if (!edge)
            return false;

        int inboard = ShipCellUtility.toHalfBreadth(z) == 0 ? z
                : z < ShipwrightSetting.SHIP_SHEET_HALF_BREADTH ? z + 1 : z - 1;

        return !shipLayoutStruct.isVolume(x, y + 1, inboard);
    }

    // Waist \\

    void layWaists(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList waists = shipBlueprintStruct.getWaists();

        for (int i = 0; i < waists.size(); i++)
            cutWaist(shipLayoutStruct, waists.getInt(i));

        for (int i = 0; i < waists.size(); i++)
            railWaist(shipLayoutStruct, waists.getInt(i));
    }

    private void cutWaist(ShipLayoutStruct shipLayoutStruct, int cell) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int x = ShipCellUtility.unpackX(cell);
        int gridX = shipLayoutStruct.getOriginX() + x;
        int z = ShipCellUtility.unpackZ(cell);

        if (!shipLayoutStruct.isVolume(x, floor, z) || !isFloor(shipOctantGridStruct, gridX, floor, z)
                || !shipOctantGridStruct.isEmpty(gridX, floor + 1, z)
                || !isOpenBelow(shipLayoutStruct, x, floor, z)) {
            shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_WAIST_FLOOR);
            return;
        }

        shipOctantGridStruct.clear(gridX, floor, z);
    }

    private void railWaist(ShipLayoutStruct shipLayoutStruct, int cell) {

        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int gridX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);

        for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++)
            railRim(shipLayoutStruct.getGrid(), gridX + ShipCellUtility.stepX(spin), floor,
                    z + ShipCellUtility.stepZ(spin));
    }

    private void railRim(ShipOctantGridStruct shipOctantGridStruct, int x, int floor, int z) {

        if (!isFloor(shipOctantGridStruct, x, floor, z))
            return;

        for (int rise = 1; rise <= ShipwrightSetting.SHIP_WAIST_RAIL_HEIGHT; rise++)
            shipOctantGridStruct.setIfEmpty(x, floor + rise, z, ShipPiece.RAILS);
    }

    // Walls \\

    void layWalls(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        layWallList(shipLayoutStruct, shipBlueprintStruct.getWalls(), ShipWall.FULL);
        layWallList(shipLayoutStruct, shipBlueprintStruct.getHalfWalls(), ShipWall.HALF);
        layWallList(shipLayoutStruct, shipBlueprintStruct.getRailings(), ShipWall.RAILING);
        layWallList(shipLayoutStruct, shipBlueprintStruct.getLips(), ShipWall.LIP);
    }

    private void layWallList(ShipLayoutStruct shipLayoutStruct, IntArrayList walls, ShipWall wall) {
        for (int i = 0; i < walls.size(); i++) {

            int cell = walls.getInt(i);

            layWall(
                    shipLayoutStruct,
                    ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT,
                    ShipCellUtility.unpackX(cell),
                    ShipCellUtility.unpackZ(cell),
                    wall);
        }
    }

    private void layWall(ShipLayoutStruct shipLayoutStruct, int floor, int x, int z, ShipWall wall) {

        int deck = floor / ShipwrightSetting.SHIP_DECK_HEIGHT;
        String problem = findWallProblem(shipLayoutStruct, deck, x, z, wall, false);

        if (!problem.isEmpty()) {
            shipLayoutStruct.reportBuildProblem(problem);
            return;
        }

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int gridX = shipLayoutStruct.getOriginX() + x;

        if (opensSide(shipLayoutStruct, deck, x, z, wall))
            shipLayoutStruct.lowerOpeningSill((floor + 1) * GeometrySetting.SUB_BLOCK_SIZE);

        if (isSide(shipLayoutStruct, floor, x, z))
            openSide(shipLayoutStruct, gridX, floor, z);
        else
            clearLanding(shipOctantGridStruct, gridX, floor, z);

        int height = wall != ShipWall.FULL || shipLayoutStruct.isVolume(x, floor + 1, z)
                ? wall.getHeight()
                : ShipwrightSetting.SHIP_DECKHOUSE_HEIGHT;

        for (int y = floor + 1; y <= floor + height; y++) {

            if (!shipOctantGridStruct.isEmpty(gridX, y, z))
                return;

            shipOctantGridStruct.set(gridX, y, z, wall.getPiece());
        }
    }

    String findWallProblem(
            ShipLayoutStruct shipLayoutStruct,
            int deck,
            int x,
            int z,
            ShipWall wall,
            boolean replacing) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int floor = deck * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int gridX = shipLayoutStruct.getOriginX() + x;
        ShipPiece standing = shipOctantGridStruct.get(gridX, floor + 1, z);

        if (isSide(shipLayoutStruct, floor, x, z)) {

            if (wall == ShipWall.FULL)
                return ShipwrightSetting.SHIPWRIGHT_PROBLEM_WALL_SIDE;
        } else if (!isFloor(shipOctantGridStruct, gridX, floor, z)
                || !replacing && standing != null && standing != ShipPiece.RAILS
                && standing != ShipPiece.BULWARK)
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_WALL_FLOOR;

        if (opensSide(shipLayoutStruct, deck, x, z, wall) && shipLayoutStruct.isAfloat()
                && (floor + 1) * GeometrySetting.SUB_BLOCK_SIZE <= shipLayoutStruct.getDraft())
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_RAILING_WATER;

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private boolean isSide(ShipLayoutStruct shipLayoutStruct, int floor, int x, int z) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int gridX = shipLayoutStruct.getOriginX() + x;

        return shipLayoutStruct.isVolume(x, floor, z)
                && (shipOctantGridStruct.get(gridX, floor, z) == ShipPiece.HULL
                        || shipOctantGridStruct.get(gridX, floor + 1, z) == ShipPiece.HULL);
    }

    private boolean opensSide(ShipLayoutStruct shipLayoutStruct, int deck, int x, int z, ShipWall wall) {

        int floor = deck * ShipwrightSetting.SHIP_DECK_HEIGHT;

        if (isSide(shipLayoutStruct, floor, x, z))
            return wall != ShipWall.FULL;

        return wall.isEdge()
                && shipLayoutStruct.getGrid().get(shipLayoutStruct.getOriginX() + x, floor + 1, z) == ShipPiece.BULWARK;
    }

    private void openSide(ShipLayoutStruct shipLayoutStruct, int gridX, int floor, int z) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int x = gridX - shipLayoutStruct.getOriginX();
        int across = z >= ShipwrightSetting.SHIP_SHEET_HALF_BREADTH ? 1 : -1;

        for (int y = floor + 1; y < floor + ShipwrightSetting.SHIP_DECK_HEIGHT; y++) {

            int stepX = 0;
            int stepZ = across;

            for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++)
                if (!shipLayoutStruct.isVolume(x + ShipCellUtility.stepX(spin), y, z + ShipCellUtility.stepZ(spin))) {
                    stepX = ShipCellUtility.stepX(spin);
                    stepZ = ShipCellUtility.stepZ(spin);
                    break;
                }

            clearOutboard(shipOctantGridStruct, gridX, y, z, stepX, stepZ);
        }
    }

    private boolean clearOutboard(
            ShipOctantGridStruct shipOctantGridStruct,
            int x,
            int y,
            int z,
            int stepX,
            int stepZ) {

        boolean cut = false;

        for (int reach = 0; reach <= ShipwrightSetting.SHIP_OPENING_REACH; reach++) {

            int atX = x + stepX * reach;
            int atZ = z + stepZ * reach;
            ShipPiece piece = shipOctantGridStruct.get(atX, y, atZ);

            if (piece == ShipPiece.HULL || piece == ShipPiece.BULWARK || piece == ShipPiece.RAILS) {
                shipOctantGridStruct.clear(atX, y, atZ);
                cut = true;
                continue;
            }

            if (piece != null || cut)
                break;
        }

        return cut;
    }

    // Stairs \\

    void layStairs(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList stairs = shipBlueprintStruct.getStairs();

        for (int i = 0; i < stairs.size(); i++)
            layStair(shipLayoutStruct, stairs.getInt(i));
    }

    private void layStair(ShipLayoutStruct shipLayoutStruct, int cell) {

        String problem = findStairProblem(shipLayoutStruct, cell);

        if (!problem.isEmpty()) {
            shipLayoutStruct.reportBuildProblem(problem);
            return;
        }

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int rise = ShipwrightSetting.SHIP_DECK_HEIGHT;
        int level = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int spin = ShipCellUtility.unpackSpin(cell);
        int footX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int footZ = ShipCellUtility.unpackZ(cell);
        int stepX = ShipCellUtility.stepX(spin);
        int stepZ = ShipCellUtility.stepZ(spin);
        int acrossX = stepX == 0 ? 1 : 0;
        int acrossZ = stepZ == 0 ? 1 : 0;

        for (int step = 0; step < rise; step++)
            for (int across = 0; across < ShipwrightSetting.SHIP_STAIR_WIDTH; across++)
                layStep(shipOctantGridStruct, footX + stepX * step + acrossX * across,
                        footZ + stepZ * step + acrossZ * across,
                        level + 1, level + 1 + step, level + rise);

        for (int across = 0; across < ShipwrightSetting.SHIP_STAIR_WIDTH; across++) {

            clearLanding(shipOctantGridStruct, footX + stepX * rise + acrossX * across, level + rise,
                    footZ + stepZ * rise + acrossZ * across);

            for (int back = 1; back <= ShipwrightSetting.SHIP_STAIR_HEADROOM; back++)
                clearHeadroom(shipLayoutStruct, footX - stepX * back + acrossX * across, level + rise,
                        footZ - stepZ * back + acrossZ * across);
        }
    }

    String findStairProblem(ShipLayoutStruct shipLayoutStruct, int cell) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int rise = ShipwrightSetting.SHIP_DECK_HEIGHT;
        int level = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int spin = ShipCellUtility.unpackSpin(cell);
        int footX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int footZ = ShipCellUtility.unpackZ(cell);
        int stepX = ShipCellUtility.stepX(spin);
        int stepZ = ShipCellUtility.stepZ(spin);
        int acrossX = stepX == 0 ? 1 : 0;
        int acrossZ = stepZ == 0 ? 1 : 0;

        for (int across = 0; across < ShipwrightSetting.SHIP_STAIR_WIDTH; across++) {

            int x = footX + acrossX * across;
            int z = footZ + acrossZ * across;

            if (!isFloor(shipOctantGridStruct, x, level, z))
                return ShipwrightSetting.SHIPWRIGHT_PROBLEM_STAIRS_FLOOR;

            for (int step = 0; step < rise; step++)
                for (int y = level + 1; y <= level + rise; y++) {

                    ShipPiece piece = shipOctantGridStruct.get(x + stepX * step, y, z + stepZ * step);

                    if (!shipOctantGridStruct.contains(x + stepX * step, y, z + stepZ * step)
                            || piece == ShipPiece.HULL || piece == ShipPiece.BULWARK)
                        return ShipwrightSetting.SHIPWRIGHT_PROBLEM_STAIRS_HULL;

                    if (piece != null && y < level + rise)
                        return ShipwrightSetting.SHIPWRIGHT_PROBLEM_STAIRS_BLOCKED;
                }

            if (!isFloor(shipOctantGridStruct, x + stepX * rise, level + rise, z + stepZ * rise))
                return ShipwrightSetting.SHIPWRIGHT_PROBLEM_STAIRS_NO_FLOOR;
        }

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private void clearHeadroom(ShipLayoutStruct shipLayoutStruct, int x, int floor, int z) {
        if (isFloor(shipLayoutStruct.getGrid(), x, floor, z)
                && isOpenBelow(shipLayoutStruct, x - shipLayoutStruct.getOriginX(), floor, z))
            shipLayoutStruct.getGrid().clear(x, floor, z);
    }

    private void clearLanding(ShipOctantGridStruct shipOctantGridStruct, int x, int floor, int z) {
        for (int rise = 1; rise <= ShipwrightSetting.SHIP_BULWARK_HEIGHT; rise++) {

            ShipPiece piece = shipOctantGridStruct.get(x, floor + rise, z);

            if (piece == ShipPiece.BULWARK || piece == ShipPiece.RAILS)
                shipOctantGridStruct.clear(x, floor + rise, z);
        }
    }

    private void layStep(ShipOctantGridStruct shipOctantGridStruct, int x, int z, int bottom, int tread, int top) {
        for (int y = bottom; y <= top; y++) {

            if (y <= tread)
                shipOctantGridStruct.set(x, y, z, ShipPiece.STAIRS);
            else
                shipOctantGridStruct.clear(x, y, z);
        }
    }

    // Ladders \\

    void layLadders(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList ladders = shipBlueprintStruct.getLadders();

        for (int i = 0; i < ladders.size(); i++)
            layLadder(shipLayoutStruct, ladders.getInt(i));
    }

    private void layLadder(ShipLayoutStruct shipLayoutStruct, int cell) {

        String problem = findLadderProblem(shipLayoutStruct, cell);

        if (!problem.isEmpty()) {
            shipLayoutStruct.reportBuildProblem(problem);
            return;
        }

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int size = ShipwrightSetting.SHIP_HATCH_OCTANTS;
        int level = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int spin = ShipCellUtility.unpackSpin(cell);
        int minX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int minZ = ShipCellUtility.unpackZ(cell);
        int top = findLadderHead(shipOctantGridStruct, minX, level, minZ, size);

        if (top != ShipwrightSetting.SHIP_DECK_NONE) {

            clearRect(shipOctantGridStruct, minX, top, minZ, size, size);
            shipLayoutStruct.addLadder(minX, level + 1, minZ, minX + size,
                    top + 1 + ShipwrightSetting.SHIP_LADDER_HANDHOLD,
                    minZ + size, spin);
            return;
        }

        int rise = findFaceRise(shipOctantGridStruct, minX, level, minZ, size, spin);

        for (int along = 0; along < size; along++)
            clearLanding(shipOctantGridStruct, resolveBeyondX(minX, size, spin, along), level + rise,
                    resolveBeyondZ(minZ, size, spin, along));

        shipLayoutStruct.addLadder(minX, level + 1, minZ, minX + size,
                level + rise + 1 + ShipwrightSetting.SHIP_LADDER_HANDHOLD,
                minZ + size, spin);
    }

    String findLadderProblem(ShipLayoutStruct shipLayoutStruct, int cell) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int size = ShipwrightSetting.SHIP_HATCH_OCTANTS;
        int level = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int minX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int minZ = ShipCellUtility.unpackZ(cell);

        if (!isOpenFloor(shipOctantGridStruct, minX, level, minZ, size, size))
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_LADDER_FLOOR;

        int top = findLadderHead(shipOctantGridStruct, minX, level, minZ, size);

        if (top == ShipwrightSetting.SHIP_LEVEL_NONE)
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_LADDER_BLOCKED;

        if (top == ShipwrightSetting.SHIP_DECK_NONE && findFaceRise(shipOctantGridStruct, minX, level, minZ, size,
                ShipCellUtility.unpackSpin(cell)) == ShipwrightSetting.SHIP_LEVEL_NONE)
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_LADDER_NO_FLOOR;

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private int findLadderHead(ShipOctantGridStruct shipOctantGridStruct, int minX, int level, int minZ, int size) {

        for (int y = level + 1; y <= level + ShipwrightSetting.SHIP_STAIR_MAX_RISE; y++) {

            int floors = 0;
            int built = 0;

            for (int z = minZ; z < minZ + size; z++)
                for (int x = minX; x < minX + size; x++) {

                    if (!shipOctantGridStruct.isEmpty(x, y, z))
                        built++;

                    if (isFloor(shipOctantGridStruct, x, y, z))
                        floors++;
                }

            if (built == 0)
                continue;

            return floors == size * size ? y : ShipwrightSetting.SHIP_LEVEL_NONE;
        }

        return ShipwrightSetting.SHIP_DECK_NONE;
    }

    private int findFaceRise(
            ShipOctantGridStruct shipOctantGridStruct,
            int minX,
            int level,
            int minZ,
            int size,
            int spin) {

        for (int rise = 1; rise <= ShipwrightSetting.SHIP_STAIR_MAX_RISE; rise++) {

            boolean landing = true;

            for (int along = 0; along < size && landing; along++)
                landing = isFloor(shipOctantGridStruct, resolveBeyondX(minX, size, spin, along), level + rise,
                        resolveBeyondZ(minZ, size, spin, along));

            if (landing)
                return rise;
        }

        return ShipwrightSetting.SHIP_LEVEL_NONE;
    }

    private int resolveBeyondX(int minX, int size, int spin, int along) {

        int stepX = ShipCellUtility.stepX(spin);

        if (stepX > 0)
            return minX + size;

        return stepX < 0 ? minX - 1 : minX + along;
    }

    private int resolveBeyondZ(int minZ, int size, int spin, int along) {

        int stepZ = ShipCellUtility.stepZ(spin);

        if (stepZ > 0)
            return minZ + size;

        return stepZ < 0 ? minZ - 1 : minZ + along;
    }

    // Boarding Ladders \\

    void layBoardingLadders(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList boardingLadders = shipBlueprintStruct.getBoardingLadders();

        for (int i = 0; i < boardingLadders.size(); i++)
            layBoardingLadder(shipLayoutStruct, boardingLadders.getInt(i));
    }

    private void layBoardingLadder(ShipLayoutStruct shipLayoutStruct, int cell) {

        String problem = findBoardingProblem(shipLayoutStruct, cell);

        if (!problem.isEmpty()) {
            shipLayoutStruct.reportBuildProblem(problem);
            return;
        }

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int width = ShipwrightSetting.SHIP_STAIR_WIDTH;
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int gridX = shipLayoutStruct.getOriginX() + x;
        boolean starboard = z >= ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int side = ShipCellUtility.toSide(z);
        int keel = floor;
        int widest = ShipCellUtility.toHalfBreadth(z) + 1;

        for (int along = 0; along < width; along++) {

            clearLanding(shipOctantGridStruct, gridX + along, floor, z);
            keel = Math.min(keel, findKeel(shipLayoutStruct, x + along, ShipwrightSetting.SHIP_SHEET_HALF_BREADTH));

            for (int y = 0; y <= floor; y++)
                widest = Math.max(widest, shipLayoutStruct.getSection(x + along, y, side));
        }

        int outer = starboard ? ShipCellUtility.toStarboard(widest - 1) : ShipCellUtility.toPort(widest - 1);

        shipLayoutStruct.addBoardingLadder(gridX, keel, Math.min(z, outer), gridX + width,
                floor + 1 + ShipwrightSetting.SHIP_LADDER_HANDHOLD, Math.max(z, outer) + 1,
                starboard ? 1 : WorldSetting.ENCODED_FACE_SPIN_COUNT - 1);
    }

    String findBoardingProblem(ShipLayoutStruct shipLayoutStruct, int cell) {

        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int halfZ = ShipCellUtility.toHalfBreadth(z);

        for (int along = 0; along < ShipwrightSetting.SHIP_STAIR_WIDTH; along++)
            if (shipLayoutStruct.getSection(x + along, floor, ShipCellUtility.toSide(z)) != halfZ + 1
                    || shipLayoutStruct.getGrid().get(shipLayoutStruct.getOriginX() + x + along, floor,
                            z) != ShipPiece.WEATHER_DECK)
                return ShipwrightSetting.SHIPWRIGHT_PROBLEM_BOARDING_EDGE;

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    // Hull Ladders \\

    void layHullLadders(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        if (!shipBlueprintStruct.getCategory().isOpenDecked() || !shipBlueprintStruct.resolveExtent(extent))
            return;

        int middle = (extent[0] + extent[1]) / EngineSetting.HALVES_PER_WHOLE;

        for (int side = 0; side < ShipwrightSetting.SHIP_SIDE_COUNT; side++)
            for (int offset = 0; offset < ShipwrightSetting.SHIP_SHEET_LENGTH; offset++) {

                if (canLetIn(shipBlueprintStruct, shipLayoutStruct, middle + offset, side)) {
                    letIn(shipLayoutStruct, middle + offset, side);
                    break;
                }

                if (offset > 0 && canLetIn(shipBlueprintStruct, shipLayoutStruct, middle - offset, side)) {
                    letIn(shipLayoutStruct, middle - offset, side);
                    break;
                }
            }
    }

    private boolean canLetIn(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            int x,
            int side) {

        int width = ShipwrightSetting.SHIP_STAIR_WIDTH;

        if (x < 0 || x + width > ShipwrightSetting.SHIP_SHEET_LENGTH)
            return false;

        for (int i = 0; i < shipBlueprintStruct.getMasts().size(); i++)
            if (Math.abs(shipBlueprintStruct.getMasts().get(i).getX() - x) < ShipwrightSetting.SHIP_MAST_OCTANTS
                    + width)
                return false;

        int top = findOpenTop(shipLayoutStruct, x, side);

        if (top == ShipwrightSetting.SHIP_LEVEL_NONE)
            return false;

        for (int along = 0; along < width; along++) {

            int bottom = findSideBottom(shipLayoutStruct, x + along, side);

            if (bottom == ShipwrightSetting.SHIP_LEVEL_NONE || findOpenTop(shipLayoutStruct, x + along, side) != top
                    || top - bottom <= ShipwrightSetting.SHIP_HULL_LADDER_MIN_RISE)
                return false;

            for (int y = bottom + 1; y < top; y++)
                if (shipLayoutStruct.getGrid().get(shipLayoutStruct.getOriginX() + x + along, y,
                        toEdgeZ(shipLayoutStruct.getSection(x + along, y, side), side)) != ShipPiece.HULL)
                    return false;
        }

        return true;
    }

    private void letIn(ShipLayoutStruct shipLayoutStruct, int x, int side) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int top = findOpenTop(shipLayoutStruct, x, side);
        int spin = side == ShipwrightSetting.SHIP_SIDE_STARBOARD ? 1 : WorldSetting.ENCODED_FACE_SPIN_COUNT - 1;

        for (int along = 0; along < ShipwrightSetting.SHIP_STAIR_WIDTH; along++) {

            int gridX = shipLayoutStruct.getOriginX() + x + along;
            int edge = toEdgeZ(shipLayoutStruct.getSection(x + along, top, side), side);

            for (int y = findSideBottom(shipLayoutStruct, x + along, side) + 1; y < top; y++) {

                int z = toEdgeZ(shipLayoutStruct.getSection(x + along, y, side), side);

                shipOctantGridStruct.clear(gridX, y, z);
                shipLayoutStruct.addHullLadder(gridX, y, z, spin);
            }

            clearLanding(shipOctantGridStruct, gridX, top, edge);
            shipLayoutStruct.addHullLanding(gridX, top + 1, edge, spin);
        }
    }

    private int findOpenTop(ShipLayoutStruct shipLayoutStruct, int x, int side) {

        for (int y = shipLayoutStruct.getSectionLayers() - 1; y >= 0; y--) {

            int section = shipLayoutStruct.getSection(x, y, side);

            if (y % ShipwrightSetting.SHIP_DECK_HEIGHT == 0 && section > 0)
                return shipLayoutStruct.getGrid().get(shipLayoutStruct.getOriginX() + x, y, toEdgeZ(section, side))
                        == ShipPiece.WEATHER_DECK ? y : ShipwrightSetting.SHIP_LEVEL_NONE;
        }

        return ShipwrightSetting.SHIP_LEVEL_NONE;
    }

    private int findSideBottom(ShipLayoutStruct shipLayoutStruct, int x, int side) {

        for (int y = 0; y < shipLayoutStruct.getSectionLayers(); y++)
            if (shipLayoutStruct.getSection(x, y, side) > 0)
                return y;

        return ShipwrightSetting.SHIP_LEVEL_NONE;
    }

    private static int toEdgeZ(int section, int side) {
        return side == ShipwrightSetting.SHIP_SIDE_STARBOARD
                ? ShipCellUtility.toStarboard(section - 1)
                : ShipCellUtility.toPort(section - 1);
    }

    // Hatches \\

    void layHatches(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList hatches = shipBlueprintStruct.getHatches();

        for (int i = 0; i < hatches.size(); i++)
            layHatch(shipLayoutStruct, hatches.getInt(i));
    }

    private void layHatch(ShipLayoutStruct shipLayoutStruct, int cell) {

        String problem = findHatchProblem(shipLayoutStruct, cell);

        if (!problem.isEmpty()) {
            shipLayoutStruct.reportBuildProblem(problem);
            return;
        }

        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int gridX = shipLayoutStruct.getOriginX() + x;
        int spin = ShipCellUtility.unpackSpin(cell);
        int size = ShipwrightSetting.SHIP_HATCH_OCTANTS;

        if (isOpening(shipLayoutStruct, x, floor, z)) {
            layOpeningCover(shipLayoutStruct, x, floor, z, spin, ShipOpening.HATCH);
            return;
        }

        clearRect(shipLayoutStruct.getGrid(), gridX, floor, z, size, size);
        shipLayoutStruct.addHatch(gridX, floor, z, gridX + size, z + size, spin);
    }

    String findHatchProblem(ShipLayoutStruct shipLayoutStruct, int cell) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int deck = ShipCellUtility.unpackLevel(cell);
        int floor = deck * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int gridX = shipLayoutStruct.getOriginX() + x;
        int size = ShipwrightSetting.SHIP_HATCH_OCTANTS;

        if (deck == 0)
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_HATCH_BOTTOM;

        if (isOpening(shipLayoutStruct, x, floor, z))
            return ShipwrightSetting.SHIP_PROBLEM_NONE;

        if (!isOpenFloor(shipOctantGridStruct, gridX, floor, z, size, size)
                || !isClearBelow(shipLayoutStruct, x, floor, z, size))
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_HATCH_FLOOR;

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private void layOpeningCover(
            ShipLayoutStruct shipLayoutStruct,
            int x,
            int floor,
            int z,
            int spin,
            ShipOpening opening) {

        int limit = opening.isCover()
                ? ShipwrightSetting.SHIP_GRATE_MAX_OCTANTS
                : ShipwrightSetting.SHIP_HATCH_MAX_OCTANTS;
        int minX = x;
        int maxX = x + 1;

        while (maxX - minX < limit && isOpening(shipLayoutStruct, minX - 1, floor, z))
            minX--;

        while (maxX - minX < limit && isOpening(shipLayoutStruct, maxX, floor, z))
            maxX++;

        int minZ = z;
        int maxZ = z + 1;

        while (maxZ - minZ < limit && isOpeningRun(shipLayoutStruct, minX, maxX, floor, minZ - 1))
            minZ--;

        while (maxZ - minZ < limit && isOpeningRun(shipLayoutStruct, minX, maxX, floor, maxZ))
            maxZ++;

        int gridMinX = shipLayoutStruct.getOriginX() + minX;
        int gridMaxX = shipLayoutStruct.getOriginX() + maxX;

        if (!opening.isCover()) {
            shipLayoutStruct.addHatch(gridMinX, floor, minZ, gridMaxX, maxZ, spin);
            return;
        }

        shipLayoutStruct.addCover(opening, gridMinX, floor, minZ, gridMaxX, maxZ, spin);
        unrailCover(shipLayoutStruct.getGrid(), gridMinX, floor, minZ, gridMaxX, maxZ);
    }

    private void unrailCover(
            ShipOctantGridStruct shipOctantGridStruct,
            int minX,
            int floor,
            int minZ,
            int maxX,
            int maxZ) {

        for (int x = minX; x < maxX; x++) {
            unrailRim(shipOctantGridStruct, x, floor, minZ - 1);
            unrailRim(shipOctantGridStruct, x, floor, maxZ);
        }

        for (int z = minZ; z < maxZ; z++) {
            unrailRim(shipOctantGridStruct, minX - 1, floor, z);
            unrailRim(shipOctantGridStruct, maxX, floor, z);
        }
    }

    private void unrailRim(ShipOctantGridStruct shipOctantGridStruct, int x, int floor, int z) {

        if (!isFloor(shipOctantGridStruct, x, floor, z))
            return;

        for (int rise = 1; rise <= ShipwrightSetting.SHIP_WAIST_RAIL_HEIGHT; rise++)
            if (shipOctantGridStruct.get(x, floor + rise, z) == ShipPiece.RAILS)
                shipOctantGridStruct.clear(x, floor + rise, z);
    }

    // Ramps \\

    void layRamps(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList ramps = shipBlueprintStruct.getRamps();

        for (int i = 0; i < ramps.size(); i++)
            layRamp(shipLayoutStruct, ramps.getInt(i));
    }

    private void layRamp(ShipLayoutStruct shipLayoutStruct, int cell) {

        String problem = findRampProblem(shipLayoutStruct, cell);

        if (!problem.isEmpty()) {
            shipLayoutStruct.reportBuildProblem(problem);
            return;
        }

        int gridX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int spin = ShipCellUtility.unpackSpin(cell);
        int spanX = resolveRampSpanX(spin);
        int spanZ = resolveRampSpanZ(spin);

        clearRect(shipLayoutStruct.getGrid(), gridX, 0, z, spanX, spanZ);
        shipLayoutStruct.addRamp(gridX, 0, z, gridX + spanX, z + spanZ, spin);
    }

    String findRampProblem(ShipLayoutStruct shipLayoutStruct, int cell) {

        int spin = ShipCellUtility.unpackSpin(cell);
        int spanX = resolveRampSpanX(spin);
        int spanZ = resolveRampSpanZ(spin);

        return ShipCellUtility.unpackLevel(cell) == 0 && shipLayoutStruct.getSectionLayers() > 0
                && isBottom(shipLayoutStruct, cell, spanX, spanZ)
                && isOpenFloor(shipLayoutStruct.getGrid(), shipLayoutStruct.getOriginX()
                        + ShipCellUtility.unpackX(cell), 0, ShipCellUtility.unpackZ(cell), spanX, spanZ)
                        ? ShipwrightSetting.SHIP_PROBLEM_NONE
                        : ShipwrightSetting.SHIPWRIGHT_PROBLEM_RAMP_FLOOR;
    }

    boolean isBottom(ShipLayoutStruct shipLayoutStruct, int cell, int spanX, int spanZ) {

        int gridX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int minZ = ShipCellUtility.unpackZ(cell);

        for (int z = minZ; z < minZ + spanZ; z++)
            for (int x = gridX; x < gridX + spanX; x++)
                if (shipLayoutStruct.getGrid().get(x, 0, z) != ShipPiece.BOTTOM)
                    return false;

        return true;
    }

    static int resolveRampSpanX(int spin) {
        return ShipCellUtility.stepX(spin) == 0 ? ShipwrightSetting.SHIP_RAMP_WIDTH_OCTANTS
                : ShipwrightSetting.SHIP_RAMP_LENGTH_OCTANTS;
    }

    static int resolveRampSpanZ(int spin) {
        return ShipCellUtility.stepZ(spin) == 0 ? ShipwrightSetting.SHIP_RAMP_WIDTH_OCTANTS
                : ShipwrightSetting.SHIP_RAMP_LENGTH_OCTANTS;
    }

    // Covers \\

    void layCovers(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {
        for (int kind = 0; kind < ShipOpening.VALUES.length; kind++) {

            ShipOpening opening = ShipOpening.VALUES[kind];

            if (!opening.isCover())
                continue;

            IntArrayList covers = shipBlueprintStruct.getOpenings(opening);

            for (int i = 0; i < covers.size(); i++)
                layCover(shipLayoutStruct, covers.getInt(i), opening);
        }
    }

    private void layCover(ShipLayoutStruct shipLayoutStruct, int cell, ShipOpening opening) {

        String problem = findCoverProblem(shipLayoutStruct, cell);

        if (!problem.isEmpty()) {
            shipLayoutStruct.reportBuildProblem(problem);
            return;
        }

        layOpeningCover(
                shipLayoutStruct,
                ShipCellUtility.unpackX(cell),
                ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT,
                ShipCellUtility.unpackZ(cell),
                ShipCellUtility.unpackSpin(cell),
                opening);
    }

    String findCoverProblem(ShipLayoutStruct shipLayoutStruct, int cell) {

        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;

        return isOpening(shipLayoutStruct, ShipCellUtility.unpackX(cell), floor, ShipCellUtility.unpackZ(cell))
                ? ShipwrightSetting.SHIP_PROBLEM_NONE
                : ShipwrightSetting.SHIPWRIGHT_PROBLEM_GRATE_OPENING;
    }

    private boolean isOpeningRun(ShipLayoutStruct shipLayoutStruct, int minX, int maxX, int floor, int z) {

        for (int x = minX; x < maxX; x++)
            if (!isOpening(shipLayoutStruct, x, floor, z))
                return false;

        return true;
    }

    private boolean isOpening(ShipLayoutStruct shipLayoutStruct, int x, int floor, int z) {
        return shipLayoutStruct.isVolume(x, floor, z)
                && shipLayoutStruct.getGrid().isEmpty(shipLayoutStruct.getOriginX() + x, floor, z);
    }

    private boolean isClearBelow(ShipLayoutStruct shipLayoutStruct, int minX, int floor, int minZ, int size) {

        for (int z = minZ; z < minZ + size; z++)
            for (int x = minX; x < minX + size; x++)
                if (!isOpenBelow(shipLayoutStruct, x, floor, z))
                    return false;

        return true;
    }

    boolean isOpenBelow(ShipLayoutStruct shipLayoutStruct, int x, int floor, int z) {
        return floor == 0 || shipLayoutStruct.isVolume(x, floor - 1, z)
                && shipLayoutStruct.getGrid().isEmpty(shipLayoutStruct.getOriginX() + x, floor - 1, z);
    }

    boolean isCovered(ShipLayoutStruct shipLayoutStruct, ShipOpening opening, int deck, int x, int z) {

        IntArrayList boxes = shipLayoutStruct.getFloorBoxes(opening);
        int floor = deck * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int gridX = shipLayoutStruct.getOriginX() + x;

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++)
            if (ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Y) == floor
                    && gridX >= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_X)
                    && gridX < ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_X)
                    && z >= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Z)
                    && z < ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Z))
                return true;

        return false;
    }

    // Railings \\

    boolean addRailings(ShipOctantGridStruct shipOctantGridStruct, VehiclePartStruct vehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int post = ShipwrightSetting.SHIP_RAILING_POST_SUB_VOXELS;
        int cap = ShipwrightSetting.SHIP_RAILING_CAP_SUB_VOXELS;
        int capWidth = ShipwrightSetting.SHIP_RAILING_CAP_WIDTH_SUB_VOXELS;
        int postInset = (octant - post) / EngineSetting.HALVES_PER_WHOLE;
        int capInset = (octant - capWidth) / EngineSetting.HALVES_PER_WHOLE;
        boolean any = false;

        for (int y = 0; y < shipOctantGridStruct.getSizeY(); y++)
            for (int z = 0; z < shipOctantGridStruct.getSizeZ(); z++)
                for (int x = 0; x < shipOctantGridStruct.getSizeX(); x++) {

                    if (shipOctantGridStruct.get(x, y, z) != ShipPiece.RAILS)
                        continue;

                    int minX = x * octant;
                    int minY = y * octant;
                    int minZ = z * octant;
                    int maxY = minY + octant;
                    boolean top = shipOctantGridStruct.get(x, y + 1, z) != ShipPiece.RAILS;

                    vehiclePartStruct.addBox(minX + postInset, minY, minZ + postInset, minX + postInset + post,
                            top ? maxY - cap : maxY, minZ + postInset + post);
                    any = true;

                    if (!top)
                        continue;

                    vehiclePartStruct.addBox(minX + capInset, maxY - cap, minZ + capInset, minX + capInset + capWidth,
                            maxY,
                            minZ + capInset + capWidth);

                    for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++) {

                        int stepX = ShipCellUtility.stepX(spin);
                        int stepZ = ShipCellUtility.stepZ(spin);

                        if (shipOctantGridStruct.get(x + stepX, y, z + stepZ) == ShipPiece.RAILS
                                && shipOctantGridStruct.get(x + stepX, y + 1, z + stepZ) != ShipPiece.RAILS)
                            addArm(vehiclePartStruct, x, z, spin, maxY - cap, maxY, capInset, capWidth);
                    }
                }

        return any;
    }

    boolean addPanes(ShipOctantGridStruct shipOctantGridStruct, VehiclePartStruct vehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int pane = ShipwrightSetting.SHIP_PANE_SUB_VOXELS;
        int inset = (octant - pane) / EngineSetting.HALVES_PER_WHOLE;
        boolean any = false;

        for (int y = 0; y < shipOctantGridStruct.getSizeY(); y++)
            for (int z = 0; z < shipOctantGridStruct.getSizeZ(); z++)
                for (int x = 0; x < shipOctantGridStruct.getSizeX(); x++) {

                    if (shipOctantGridStruct.get(x, y, z) != ShipPiece.PANES)
                        continue;

                    int minX = x * octant;
                    int minY = y * octant;
                    int minZ = z * octant;

                    vehiclePartStruct.addBox(minX + inset, minY, minZ + inset, minX + inset + pane, minY + octant,
                            minZ + inset + pane);
                    any = true;

                    for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++)
                        if (joinsPane(shipOctantGridStruct.get(x + ShipCellUtility.stepX(spin), y,
                                z + ShipCellUtility.stepZ(spin))))
                            addArm(vehiclePartStruct, x, z, spin, minY, minY + octant, inset, pane);
                }

        return any;
    }

    private static boolean joinsPane(ShipPiece piece) {
        return piece == ShipPiece.PANES || piece == ShipPiece.HULL || piece == ShipPiece.BULWARK
                || piece == ShipPiece.WALLS;
    }

    private void addArm(
            VehiclePartStruct vehiclePartStruct,
            int x,
            int z,
            int spin,
            int minY,
            int maxY,
            int inset,
            int width) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int stepX = ShipCellUtility.stepX(spin);
        int stepZ = ShipCellUtility.stepZ(spin);
        int minX = x * octant;
        int minZ = z * octant;
        int fromX = stepX > 0 ? minX + inset + width : stepX < 0 ? minX : minX + inset;
        int toX = stepX > 0 ? minX + octant : stepX < 0 ? minX + inset : minX + inset + width;
        int fromZ = stepZ > 0 ? minZ + inset + width : stepZ < 0 ? minZ : minZ + inset;
        int toZ = stepZ > 0 ? minZ + octant : stepZ < 0 ? minZ + inset : minZ + inset + width;

        vehiclePartStruct.addBox(fromX, minY, fromZ, toX, maxY, toZ);
    }

    // Roofs \\

    void layRoofs(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList roofs = shipBlueprintStruct.getRoofs();

        for (int i = 0; i < roofs.size(); i++) {

            int cell = roofs.getInt(i);
            int deck = ShipCellUtility.unpackLevel(cell);
            int x = ShipCellUtility.unpackX(cell);
            int z = ShipCellUtility.unpackZ(cell);
            String problem = findRoofProblem(shipLayoutStruct, deck, x, z);

            if (!problem.isEmpty()) {
                shipLayoutStruct.reportBuildProblem(problem);
                continue;
            }

            clearUnderRoof(shipLayoutStruct.getGrid(), shipLayoutStruct.getOriginX() + x,
                    deck * ShipwrightSetting.SHIP_DECK_HEIGHT, z);
            shipLayoutStruct.addRoof(shipLayoutStruct.getOriginX() + x, deck * ShipwrightSetting.SHIP_DECK_HEIGHT, z);
        }
    }

    private void clearUnderRoof(ShipOctantGridStruct shipOctantGridStruct, int gridX, int floor, int z) {
        for (int y = floor + 1; y < floor + ShipwrightSetting.SHIP_ROOF_RIDGE_HEIGHT; y++) {

            ShipPiece piece = shipOctantGridStruct.get(gridX, y, z);

            if (piece == ShipPiece.BULWARK || piece == ShipPiece.RAILS || piece == ShipPiece.LIPS)
                shipOctantGridStruct.clear(gridX, y, z);
        }
    }

    String findRoofProblem(ShipLayoutStruct shipLayoutStruct, int deck, int x, int z) {

        int floor = deck * ShipwrightSetting.SHIP_DECK_HEIGHT;

        return shipLayoutStruct.isVolume(x, floor, z) && !shipLayoutStruct.isVolume(x, floor + 1, z)
                ? ShipwrightSetting.SHIP_PROBLEM_NONE
                : ShipwrightSetting.SHIPWRIGHT_PROBLEM_ROOF_COVERED;
    }

    // Queries \\

    boolean isOpenFloor(
            ShipOctantGridStruct shipOctantGridStruct,
            int minX,
            int floor,
            int minZ,
            int sizeX,
            int sizeZ) {

        for (int z = minZ; z < minZ + sizeZ; z++)
            for (int x = minX; x < minX + sizeX; x++)
                if (!isFloor(shipOctantGridStruct, x, floor, z) || !shipOctantGridStruct.isEmpty(x, floor + 1, z))
                    return false;

        return true;
    }

    private void clearRect(ShipOctantGridStruct shipOctantGridStruct, int minX, int y, int minZ, int sizeX, int sizeZ) {
        for (int z = minZ; z < minZ + sizeZ; z++)
            for (int x = minX; x < minX + sizeX; x++)
                shipOctantGridStruct.clear(x, y, z);
    }

    boolean isFloor(ShipOctantGridStruct shipOctantGridStruct, int x, int y, int z) {

        ShipPiece piece = shipOctantGridStruct.get(x, y, z);

        return piece != null && piece.isFloor();
    }

    int findColumnTop(ShipLayoutStruct shipLayoutStruct, int x, int z) {

        for (int y = shipLayoutStruct.getSectionLayers() - 1; y >= 0; y--)
            if (shipLayoutStruct.isVolume(x, y, z))
                return y;

        return ShipwrightSetting.SHIP_LEVEL_NONE;
    }

    int findKeel(ShipLayoutStruct shipLayoutStruct, int x, int z) {

        for (int y = 0; y < shipLayoutStruct.getSectionLayers(); y++)
            if (shipLayoutStruct.isVolume(x, y, z))
                return y;

        return ShipwrightSetting.SHIP_LEVEL_NONE;
    }

    int findWidestSection(ShipLayoutStruct shipLayoutStruct, int x) {
        return Math.max(findWidestSection(shipLayoutStruct, x, ShipwrightSetting.SHIP_SIDE_STARBOARD),
                findWidestSection(shipLayoutStruct, x, ShipwrightSetting.SHIP_SIDE_PORT));
    }

    int findWidestSection(ShipLayoutStruct shipLayoutStruct, int x, int side) {

        int widest = 0;

        for (int y = 0; y < shipLayoutStruct.getSectionLayers(); y++)
            widest = Math.max(widest, shipLayoutStruct.getSection(x, y, side));

        return widest;
    }
}
