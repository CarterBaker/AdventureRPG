package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import java.util.Arrays;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingHandle;
import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.furnishingpipeline.util.FurnishingArpgUtility;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipFurnitureStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOctantGridStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPiece;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.shipwrightpipeline.util.ShipRopeUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipwrightFittingBranch extends BranchPackage {

    /*
     * Fits a blueprint out. The rudder hangs off the stern post from the keel
     * up the stern, hinged at the post. The helm is a wheel turning across the
     * length on a two-posted stand at its place, and the capstan a drum, cap
     * and bars at its place, both standing on their deck's floor. A door is
     * cut as a tunnel through the wall, bulwark or planking found across the
     * side from where it was set down, full height, and lowers the sill the
     * sea comes aboard over where it opens the side; a window at chest height
     * turns that wall into watertight panes of glass that reach out to the
     * walls and panes beside them, and one the sea reaches is framed in iron
     * as a porthole once the ship is floated. Every roof is shingles resting
     * on its floor, low on every side where it meets open air and stepping up
     * to a half wall's top where it lies farthest in. Every gun platform is a
     * low bed laid on open floor facing the side, part of the ship, and cuts a
     * lidded port of its own through the planking right before it at the
     * height a cannon's barrel stands on it, never over a bulwark and never
     * touching another platform's port; a cannon stands only on a platform,
     * set down where the platform is and facing its way, so its barrel lies in
     * the port. Every hatch lid and port lid is a framed panel battened on its
     * inner face: a hatch lid lies flush in its hatchway, slats with gaps
     * between them, and swings up about its longer side; a port lid closes the
     * port from outside, one board set in from its frame, and swings out and
     * up about its top edge; both open and shut with Activate. A grate is laid
     * the same way, fixed, its slats thin and far apart to see through; a
     * glass floor is panes of glass between iron bars. Every boarding ladder
     * is rope and rungs hung clear of the side from the keel to past the
     * deck's edge, a step bridging it to the deck. Doors and furniture are
     * cargo, real items drawn from furnishing tables to be taken up, set down
     * and used like any other: each is turned the way it faces, sized to the
     * octants its largest item takes up and centred in them, standing on open
     * floor. Once every part is built, every item each place could be
     * furnished with must fit clear of every solid sub-voxel and of every
     * other place, exactly as a vehicle stows its cargo, so a ship that
     * compiles always furnishes.
     */

    // Internal
    private ShipwrightHullBranch shipwrightHullBranch;
    private ShipwrightDriveBranch shipwrightDriveBranch;
    private FurnishingManager furnishingManager;
    private LootTableManager lootTableManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private VehicleManager vehicleManager;

    // Scratch — main thread only
    private int[] footprint;
    private LongOpenHashSet claimedCells;
    private int[] panelMin;
    private int[] panelMax;
    private int[] boxMin;
    private int[] boxMax;
    private int[] tunnelBox;
    private int[] roofTops;
    private int[] roofRegions;
    private IntArrayList roofMembers;
    private IntArrayList roofFront;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.footprint = new int[EngineSetting.AXIS_COUNT];
        this.claimedCells = new LongOpenHashSet();
        this.panelMin = new int[EngineSetting.AXIS_COUNT];
        this.panelMax = new int[EngineSetting.AXIS_COUNT];
        this.boxMin = new int[EngineSetting.AXIS_COUNT];
        this.boxMax = new int[EngineSetting.AXIS_COUNT];
        this.tunnelBox = new int[EngineSetting.BOX_INT_STRIDE];
        this.roofTops = new int[0];
        this.roofRegions = new int[0];
        this.roofMembers = new IntArrayList();
        this.roofFront = new IntArrayList();
    }

    @Override
    protected void get() {
        this.shipwrightHullBranch = get(ShipwrightHullBranch.class);
        this.shipwrightDriveBranch = get(ShipwrightDriveBranch.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.vehicleManager = get(VehicleManager.class);
    }

    // Openings \\

    // Every door and window cut through the wall or side it is set on, and every gun platform laid with its port,
    // before the hull is merged
    void cutOpenings(ShipBlueprintStruct blueprint, ShipLayoutStruct layout) {

        IntArrayList doors = blueprint.getDoors();
        IntArrayList windows = blueprint.getWindows();

        for (int i = 0; i < doors.size(); i++) {

            int cell = doors.getInt(i);

            resolveFootprint(EngineSetting.SHIP_DOOR_FURNISHING, ShipCellUtility.unpackSpin(cell));
            cutOpening(layout, cell, 1, footprint[EngineSetting.AXIS_Y], footprint[EngineSetting.AXIS_X],
                    footprint[EngineSetting.AXIS_Z]);
        }

        for (int i = 0; i < windows.size(); i++)
            glazeWindow(layout, windows.getInt(i));

        cutPorts(blueprint, layout);
    }

    // A door a footprint across, rising from a height over its deck's floor, cut as a tunnel through the wall or
    // planking found across the side from where it was set, however the side curves there
    private void cutOpening(ShipLayoutStruct layout, int cell, int sill, int height, int sizeX, int sizeZ) {

        ShipOctantGridStruct grid = layout.getGrid();
        int deck = ShipCellUtility.unpackLevel(cell);
        int floor = deck * EngineSetting.SHIP_DECK_HEIGHT;
        int spin = ShipCellUtility.unpackSpin(cell);
        int startX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int startZ = resolveOpeningZ(layout, deck, ShipCellUtility.unpackX(cell), ShipCellUtility.unpackZ(cell), sill);

        if (startZ == EngineSetting.INDEX_NOT_FOUND) {
            layout.reportBuildProblem(EngineSetting.SHIPWRIGHT_PROBLEM_OPENING_WALL);
            return;
        }

        ShipPiece wall = grid.get(startX, floor + sill, startZ);

        for (int y = floor + sill; y < floor + sill + height; y++)
            for (int z = startZ; z < startZ + sizeZ; z++)
                for (int x = startX; x < startX + sizeX; x++)
                    if (shipwrightHullBranch.isFloor(grid, x, y, z)) {
                        layout.reportBuildProblem(EngineSetting.SHIPWRIGHT_PROBLEM_OPENING_HEIGHT);
                        return;
                    }

        boolean alongX = ShipCellUtility.stepX(spin) != 0;
        int outboard = resolveOutboard(layout, startX, floor + sill, startZ, alongX ? 1 : 0, alongX ? 0 : 1);

        cutTunnel(layout, startX, floor + sill, startZ, startX + sizeX, floor + sill + height, startZ + sizeZ,
                alongX ? outboard : 0, alongX ? 0 : outboard, wall, true);
    }

    // A window glazed into the wall, bulwark or planking it is set on: at every layer of its height the wall found
    // across the side there, however the side curves, made a pane, which reaches out to the walls and panes beside
    // it, so a row of windows reads as one sheet of glass and bends round a corner; the window's octant box at its
    // sill kept for the porthole a window under the waterline is framed with
    private void glazeWindow(ShipLayoutStruct layout, int cell) {

        ShipOctantGridStruct grid = layout.getGrid();
        int floor = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int sill = floor + EngineSetting.SHIP_WINDOW_SILL;
        int gridX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int boxZ = EngineSetting.INDEX_NOT_FOUND;

        for (int y = sill; y < sill + EngineSetting.SHIP_WINDOW_HEIGHT; y++) {

            int wallZ = resolveWallZ(grid, gridX, y, z);

            if (wallZ == EngineSetting.INDEX_NOT_FOUND)
                continue;

            if (shipwrightHullBranch.isFloor(grid, gridX, y, wallZ)) {
                layout.reportBuildProblem(EngineSetting.SHIPWRIGHT_PROBLEM_OPENING_HEIGHT);
                return;
            }

            grid.set(gridX, y, wallZ, ShipPiece.PANES);

            if (boxZ == EngineSetting.INDEX_NOT_FOUND)
                boxZ = wallZ;
        }

        if (boxZ == EngineSetting.INDEX_NOT_FOUND) {
            layout.reportBuildProblem(EngineSetting.SHIPWRIGHT_PROBLEM_OPENING_WALL);
            return;
        }

        layout.addPane(gridX, sill, boxZ, gridX + 1, sill + EngineSetting.SHIP_WINDOW_HEIGHT, boxZ + 1,
                ShipCellUtility.unpackSpin(cell));
    }

    // The octant across the side from an octant of a deck where a door or window set there meets a wall, bulwark or
    // planking at its height: the octant itself, else the nearest outboard, else inboard, within reach, so one set on
    // the deck's rim finds the side however far it curves out or in over the deck; INDEX_NOT_FOUND when none is
    int resolveOpeningZ(ShipLayoutStruct layout, int deck, int x, int z, int sill) {
        return resolveWallZ(layout.getGrid(), layout.getOriginX() + x, deck * EngineSetting.SHIP_DECK_HEIGHT + sill, z);
    }

    // The octant across the side from an octant at a layer where a wall, bulwark or planking stands: the octant
    // itself, else the nearest outboard, else inboard, within reach; INDEX_NOT_FOUND when none is
    private int resolveWallZ(ShipOctantGridStruct grid, int gridX, int y, int z) {

        int outboard = z >= EngineSetting.SHIP_SHEET_HALF_BREADTH ? 1 : -1;

        for (int reach = 0; reach <= EngineSetting.SHIP_OPENING_REACH; reach++)
            if (isCuttable(grid.get(gridX, y, z + outboard * reach)))
                return z + outboard * reach;

        for (int reach = 1; reach <= EngineSetting.SHIP_OPENING_REACH; reach++)
            if (isCuttable(grid.get(gridX, y, z - outboard * reach)))
                return z - outboard * reach;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private static boolean isCuttable(ShipPiece piece) {
        return piece != null && piece.isCuttable();
    }

    // An opening's box of start octants cut as a tunnel through the wall or planking it is set in: carried along the
    // axis it faces either way as far as that wall reaches from any of its octants — outboard past the open octants
    // inside a curved side to the planking beyond — cleared of it, and the ring of columns round its opening left
    // with no piece along its depth closed with one octant of the same wall, so the opening leaves no gap however the
    // side curves and the side stays thin; an open one through the side lowers the sill the sea comes aboard over.
    // The outboard step is a unit along the axis the opening faces, and the tunnel's box is left in tunnelBox
    private void cutTunnel(
            ShipLayoutStruct layout,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            int outX,
            int outZ,
            ShipPiece wall,
            boolean open) {

        ShipOctantGridStruct grid = layout.getGrid();
        int ahead = 0;
        int behind = 0;

        for (int y = minY; y < maxY; y++)
            for (int z = minZ; z < maxZ; z++)
                for (int x = minX; x < maxX; x++) {
                    ahead = Math.max(ahead, resolveTunnelReach(layout, x, y, z, outX, outZ, wall, true));
                    behind = Math.max(behind, resolveTunnelReach(layout, x, y, z, -outX, -outZ, wall, false));
                }

        int lowX = Math.min(minX - outX * behind, minX + outX * ahead);
        int lowZ = Math.min(minZ - outZ * behind, minZ + outZ * ahead);
        int highX = Math.max(maxX - outX * behind, maxX + outX * ahead);
        int highZ = Math.max(maxZ - outZ * behind, maxZ + outZ * ahead);

        for (int y = minY; y < maxY; y++)
            for (int z = lowZ; z < highZ; z++)
                for (int x = lowX; x < highX; x++) {

                    ShipPiece piece = grid.get(x, y, z);

                    if (!isTunnelWall(piece, wall))
                        continue;

                    if (open && piece != ShipPiece.WALLS)
                        layout.lowerOpeningSill(y * GeometrySetting.SUB_BLOCK_SIZE);

                    grid.clear(x, y, z);
                }

        frameTunnel(layout, lowX, minY, lowZ, highX, maxY, highZ, outX, outZ, wall);

        tunnelBox[EngineSetting.BOX_MIN_X] = lowX;
        tunnelBox[EngineSetting.BOX_MIN_Y] = minY;
        tunnelBox[EngineSetting.BOX_MIN_Z] = lowZ;
        tunnelBox[EngineSetting.BOX_MAX_X] = highX;
        tunnelBox[EngineSetting.BOX_MAX_Y] = maxY;
        tunnelBox[EngineSetting.BOX_MAX_Z] = highZ;
    }

    // The way along an axis that leads out of the hull from an octant: toward the side it lies outside of, else away
    // from the centre line, else forward
    private int resolveOutboard(ShipLayoutStruct layout, int gridX, int y, int z, int stepX, int stepZ) {

        int x = gridX - layout.getOriginX();

        if (!layout.isVolume(x + stepX, y, z + stepZ))
            return 1;

        if (!layout.isVolume(x - stepX, y, z - stepZ))
            return -1;

        return stepZ != 0 && z < EngineSetting.SHIP_SHEET_HALF_BREADTH ? -1 : 1;
    }

    // How many octants past an opening's octant along a step its wall still reaches: through the wall itself, and
    // outboard through the open octants inside a curved side as far as the planking beyond
    private int resolveTunnelReach(
            ShipLayoutStruct layout,
            int x,
            int y,
            int z,
            int stepX,
            int stepZ,
            ShipPiece wall,
            boolean outboard) {

        ShipOctantGridStruct grid = layout.getGrid();
        boolean side = wall != ShipPiece.WALLS && outboard;
        int reach = 0;

        for (int step = 1; step <= EngineSetting.SHIP_OPENING_REACH; step++) {

            int atX = x + stepX * step;
            int atZ = z + stepZ * step;
            ShipPiece piece = grid.get(atX, y, atZ);

            if (isTunnelWall(piece, wall)) {
                reach = step;
                continue;
            }

            if (piece != null || !side || !layout.isVolume(atX - layout.getOriginX(), y, atZ))
                break;
        }

        return reach;
    }

    // Every column along the tunnel's axis in the ring round its opening, beside, over and under it and at its
    // corners, holding no piece anywhere along the tunnel's depth closed with one octant of the wall it was cut
    // through, seated where the hull's side stands in that column, so the opening's edge never gapes yet the side
    // stays as thin as it was laid
    private void frameTunnel(
            ShipLayoutStruct layout,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            int stepX,
            int stepZ,
            ShipPiece wall) {

        int acrossX = stepX == 0 ? 1 : 0;
        int acrossZ = stepZ == 0 ? 1 : 0;
        int acrossLow = acrossX * minX + acrossZ * minZ;
        int acrossHigh = acrossX * maxX + acrossZ * maxZ;
        int depthLow = acrossX * minZ + acrossZ * minX;
        int depthHigh = acrossX * maxZ + acrossZ * maxX;

        for (int y = minY - 1; y <= maxY; y++)
            for (int across = acrossLow - 1; across <= acrossHigh; across++) {

                if (y >= minY && y < maxY && across >= acrossLow && across < acrossHigh)
                    continue;

                if (isFramed(layout.getGrid(), across, y, depthLow - 1, depthHigh + 1, acrossX))
                    continue;

                frameColumn(layout, across, y, depthLow, depthHigh, stepX + stepZ, acrossX, wall);
            }
    }

    // True when a column along a tunnel's axis holds any piece between two depths
    private static boolean isFramed(
            ShipOctantGridStruct grid,
            int across,
            int y,
            int depthLow,
            int depthHigh,
            int acrossX) {

        for (int depth = depthLow; depth < depthHigh; depth++)
            if (!grid.isEmpty(acrossX * across + (1 - acrossX) * depth, y, acrossX * depth + (1 - acrossX) * across))
                return true;

        return false;
    }

    // One octant of a wall laid in a column along a tunnel's axis: at the first octant inside the hull met coming in
    // from the tunnel's outboard end, where the side's planking stands in that column, else at the outboard end
    private static void frameColumn(
            ShipLayoutStruct layout,
            int across,
            int y,
            int depthLow,
            int depthHigh,
            int outboard,
            int acrossX,
            ShipPiece wall) {

        ShipOctantGridStruct grid = layout.getGrid();
        int outer = outboard > 0 ? depthHigh - 1 : depthLow;
        int seat = outer;

        for (int depth = outer; depth >= depthLow && depth < depthHigh; depth -= outboard)
            if (layout.isVolume(acrossX * across + (1 - acrossX) * depth - layout.getOriginX(), y,
                    acrossX * depth + (1 - acrossX) * across)) {
                seat = depth;
                break;
            }

        int x = acrossX * across + (1 - acrossX) * seat;
        int z = acrossX * seat + (1 - acrossX) * across;

        if (grid.contains(x, y, z))
            grid.set(x, y, z, wall);
    }

    // True for a piece a tunnel through a wall clears: the wall itself, or any of the side's planking and bulwarks
    // for one through the side
    private static boolean isTunnelWall(ShipPiece piece, ShipPiece wall) {
        return piece == wall || wall != ShipPiece.WALLS && (piece == ShipPiece.HULL || piece == ShipPiece.BULWARK);
    }

    // Every gun platform laid on its floor, the lidded port the cannon set on it fires through cut right before it
    private void cutPorts(ShipBlueprintStruct blueprint, ShipLayoutStruct layout) {

        IntArrayList platforms = blueprint.getGunPlatforms();

        for (int i = 0; i < platforms.size(); i++)
            cutPort(layout, platforms.getInt(i));
    }

    // A platform's bed over a cannon's footprint, and its port through the planking before it, as high as the barrel
    // of a cannon standing on the bed, cut as a tunnel right through however the side curves there, its lid on the
    // tunnel's outer end
    private void cutPort(ShipLayoutStruct layout, int cell) {

        String problem = findPlatformProblem(layout, cell);

        if (!problem.isEmpty()) {
            layout.reportBuildProblem(problem);
            return;
        }

        ShipOctantGridStruct grid = layout.getGrid();
        int spin = ShipCellUtility.unpackSpin(cell);
        int floor = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int sill = floor + EngineSetting.SHIP_GUN_PORT_SILL;
        int startX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int startZ = ShipCellUtility.unpackZ(cell);
        int sizeX = footprint[EngineSetting.AXIS_X];
        int sizeZ = footprint[EngineSetting.AXIS_Z];
        int span = ShipCellUtility.stepX(spin) != 0 ? sizeZ : sizeX;

        for (int z = startZ; z < startZ + sizeZ; z++)
            for (int x = startX; x < startX + sizeX; x++)
                grid.set(x, floor + 1, z, ShipPiece.PLATFORMS);

        cutTunnel(
                layout,
                resolveMuzzleX(startX, sizeX, spin, 0),
                sill,
                resolveMuzzleZ(startZ, sizeZ, spin, 0),
                resolveMuzzleX(startX, sizeX, spin, span - 1) + 1,
                sill + EngineSetting.SHIP_GUN_PORT_HEIGHT,
                resolveMuzzleZ(startZ, sizeZ, spin, span - 1) + 1,
                ShipCellUtility.stepX(spin),
                ShipCellUtility.stepZ(spin),
                ShipPiece.HULL,
                true);
        layout.addPort(
                tunnelBox[EngineSetting.BOX_MIN_X], tunnelBox[EngineSetting.BOX_MIN_Y],
                tunnelBox[EngineSetting.BOX_MIN_Z], tunnelBox[EngineSetting.BOX_MAX_X],
                tunnelBox[EngineSetting.BOX_MAX_Y], tunnelBox[EngineSetting.BOX_MAX_Z], spin);
    }

    // Why a gun platform cannot stand at a cell, SHIP_PROBLEM_NONE when it can: a cannon's footprint of open floor,
    // facing planking within reach that it cuts a port through at the barrel's height, the port touching no other;
    // the footprint is left resolved
    String findPlatformProblem(ShipLayoutStruct layout, int cell) {

        if (!furnishingManager.hasFurnishing(EngineSetting.SHIP_CANNON_FURNISHING))
            return EngineSetting.SHIPWRIGHT_PROBLEM_FURNISHING_UNKNOWN + EngineSetting.SHIP_CANNON_FURNISHING;

        ShipOctantGridStruct grid = layout.getGrid();
        int spin = ShipCellUtility.unpackSpin(cell);
        int floor = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int sill = floor + EngineSetting.SHIP_GUN_PORT_SILL;
        int startX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int startZ = ShipCellUtility.unpackZ(cell);

        resolveFootprint(EngineSetting.SHIP_CANNON_FURNISHING, spin);

        int sizeX = footprint[EngineSetting.AXIS_X];
        int sizeZ = footprint[EngineSetting.AXIS_Z];
        int span = ShipCellUtility.stepX(spin) != 0 ? sizeZ : sizeX;

        if (!shipwrightHullBranch.isOpenFloor(grid, startX, floor, startZ, sizeX, sizeZ))
            return EngineSetting.SHIPWRIGHT_PROBLEM_PLATFORM_FLOOR;

        if (touchesPort(layout, resolveMuzzleX(startX, sizeX, spin, 0), sill, resolveMuzzleZ(startZ, sizeZ, spin, 0),
                resolveMuzzleX(startX, sizeX, spin, span - 1) + 1, resolveMuzzleZ(startZ, sizeZ, spin, span - 1) + 1))
            return EngineSetting.SHIPWRIGHT_PROBLEM_PLATFORM_SHARED;

        for (int along = 0; along < span; along++)
            for (int y = sill; y < sill + EngineSetting.SHIP_GUN_PORT_HEIGHT; y++)
                for (int reach = 0; reach <= EngineSetting.SHIP_OPENING_REACH; reach++) {

                    ShipPiece side = grid.get(
                            resolveMuzzleX(startX, sizeX, spin, along) + ShipCellUtility.stepX(spin) * reach, y,
                            resolveMuzzleZ(startZ, sizeZ, spin, along) + ShipCellUtility.stepZ(spin) * reach);

                    if (side == ShipPiece.HULL)
                        return EngineSetting.SHIP_PROBLEM_NONE;

                    if (side != null && side != ShipPiece.BULWARK)
                        break;
                }

        return EngineSetting.SHIPWRIGHT_PROBLEM_PLATFORM_PORT;
    }

    // Why a cannon cannot stand at a cell, SHIP_PROBLEM_NONE when it can: on a gun platform set down at that place
    // facing the same way, with no other cannon on it; the piece of furniture given is passed over
    String findCannonProblem(ShipBlueprintStruct blueprint, int cell, int furnitureIndex) {

        if (!blueprint.getGunPlatforms().contains(cell))
            return EngineSetting.SHIPWRIGHT_PROBLEM_CANNON_PLATFORM;

        for (int i = 0; i < blueprint.getFurniture().size(); i++) {

            ShipFurnitureStruct piece = blueprint.getFurniture().get(i);

            if (i != furnitureIndex && piece.getCell() == cell
                    && piece.getFurnishingName().equals(EngineSetting.SHIP_CANNON_FURNISHING))
                return EngineSetting.SHIPWRIGHT_PROBLEM_CANNON_MOUNTED;
        }

        return EngineSetting.SHIP_PROBLEM_NONE;
    }

    // True when the row before a muzzle, at a port's sill, overlaps or touches a port already cut, so two cannons would
    // fire through one opening
    private boolean touchesPort(ShipLayoutStruct layout, int minX, int minY, int minZ, int maxX, int maxZ) {

        IntArrayList boxes = layout.getPortBoxes();

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++)
            if (ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Y) == minY
                    && minX <= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_X)
                    && maxX >= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_X)
                    && minZ <= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Z)
                    && maxZ >= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Z))
                return true;

        return false;
    }

    // One octant of the row right before a turned footprint's muzzle edge
    private int resolveMuzzleX(int startX, int sizeX, int spin, int along) {

        int stepX = ShipCellUtility.stepX(spin);

        if (stepX > 0)
            return startX + sizeX;

        return stepX < 0 ? startX - 1 : startX + along;
    }

    private int resolveMuzzleZ(int startZ, int sizeZ, int spin, int along) {

        int stepZ = ShipCellUtility.stepZ(spin);

        if (stepZ > 0)
            return startZ + sizeZ;

        return stepZ < 0 ? startZ - 1 : startZ + along;
    }

    // The quarter turn a door or window set on a wall faces: across the wall's run, toward the side the turn given
    // already favours, or outboard of the centre line when it runs along the length; a door's item turns from it
    // through resolveItemSpin()
    int resolveOpeningSpin(ShipLayoutStruct layout, int deck, int x, int z, int sill, int spin) {

        ShipOctantGridStruct grid = layout.getGrid();
        int wallZ = resolveOpeningZ(layout, deck, x, z, sill);

        if (wallZ != EngineSetting.INDEX_NOT_FOUND)
            z = wallZ;

        int gridX = layout.getOriginX() + x;
        int y = deck * EngineSetting.SHIP_DECK_HEIGHT + sill;
        ShipPiece wall = grid.get(gridX, y, z);
        boolean runsAlong = grid.get(gridX - 1, y, z) == wall || grid.get(gridX + 1, y, z) == wall;
        boolean runsAcross = grid.get(gridX, y, z - 1) == wall || grid.get(gridX, y, z + 1) == wall;

        if (runsAcross && !runsAlong)
            return ShipCellUtility.stepX(spin) != 0 ? spin : 0;

        if (ShipCellUtility.stepZ(spin) != 0)
            return spin;

        return z >= EngineSetting.SHIP_SHEET_HALF_BREADTH ? 1 : WorldSetting.ENCODED_FACE_SPIN_COUNT - 1;
    }

    // True when a door or window could be set at an octant: on a wall, bulwark or planking at its height there or
    // across the side within reach
    boolean isOpeningWall(ShipLayoutStruct layout, int deck, int x, int z, int sill) {
        return resolveOpeningZ(layout, deck, x, z, sill) != EngineSetting.INDEX_NOT_FOUND;
    }

    // Fittings \\

    void addFittings(ShipBlueprintStruct blueprint, ShipLayoutStruct layout) {

        if (blueprint.hasHelm())
            addHelm(layout, blueprint.getHelm());

        if (blueprint.hasConsole())
            shipwrightDriveBranch.addConsole(layout, blueprint.getConsole());

        if (blueprint.hasCapstan())
            addCapstan(layout, blueprint.getCapstan());

        shipwrightDriveBranch.addDrives(blueprint, layout);
        addRudder(layout);
        addAnchors(layout);
        addHatchLids(layout);
        addRoofs(layout);
        addGrates(layout);
        addGlassFloors(layout);
        addPortLids(layout);
        addLadders(layout);
        addBoardingLadders(layout);
        addHullLadders(layout);
    }

    // Lids \\

    // A lid lying flush in every hatchway, hinged along its longer side, swinging up and over
    void addHatchLids(ShipLayoutStruct layout) {

        IntArrayList boxes = layout.getHatchBoxes();
        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        float angle = (float) Math.toRadians(EngineSetting.SHIP_HATCH_OPEN_DEGREES);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            int hinge = resolveHingeSpin(boxes, i);
            boolean acrossX = ShipCellUtility.stepX(hinge) != 0;
            int top = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Y) * octant;

            readFittingBox(boxes, i);
            panelMin[EngineSetting.AXIS_Y] = top - EngineSetting.SHIP_LID_THICKNESS_SUB_VOXELS;
            panelMax[EngineSetting.AXIS_Y] = top;

            VehiclePartStruct lid = createLid(EngineSetting.SHIP_PART_HATCH + (i + 1), EngineSetting.SHIP_TEXTURE_DECK,
                    hinge, top, acrossX ? EngineSetting.AXIS_Z : EngineSetting.AXIS_X,
                    (hinge == 1 || hinge == 2 ? 1f : -1f) * angle);

            addPanel(lid, EngineSetting.AXIS_Y, true, acrossX ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z,
                    EngineSetting.SHIP_LID_SLAT_SUB_VOXELS, EngineSetting.SHIP_LID_GAP_SUB_VOXELS);
            layout.addPart(lid);
        }
    }

    // One fixed part of every grate lying flush over an opening, thin slats with wide gaps between them to walk on and
    // see through
    void addGrates(ShipLayoutStruct layout) {

        IntArrayList boxes = layout.getGrateBoxes();

        if (ShipLayoutStruct.countFittings(boxes) == 0)
            return;

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        VehiclePartStruct grate = new VehiclePartStruct(
                EngineSetting.SHIP_PART_GRATE, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_DECK,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            boolean acrossX = ShipCellUtility.stepX(resolveHingeSpin(boxes, i)) != 0;
            int top = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Y) * octant;

            readFittingBox(boxes, i);
            panelMin[EngineSetting.AXIS_Y] = top - EngineSetting.SHIP_LID_THICKNESS_SUB_VOXELS;
            panelMax[EngineSetting.AXIS_Y] = top;
            addPanel(grate, EngineSetting.AXIS_Y, true, acrossX ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z,
                    EngineSetting.SHIP_GRATE_SLAT_SUB_VOXELS, EngineSetting.SHIP_GRATE_GAP_SUB_VOXELS);
        }

        layout.addPart(grate);
    }

    // Every glass floor lying flush over its opening: glass set a sub-voxel below an iron frame round its rim and a
    // bar across it every few octants either way, walked on and seen through to the deck or the sea below
    void addGlassFloors(ShipLayoutStruct layout) {

        IntArrayList boxes = layout.getGlassFloorBoxes();

        if (ShipLayoutStruct.countFittings(boxes) == 0)
            return;

        int bar = EngineSetting.SHIP_GLASS_FLOOR_BAR_SUB_VOXELS;
        int pitch = EngineSetting.SHIP_GLASS_FLOOR_PANE_OCTANTS * EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        VehiclePartStruct glass = new VehiclePartStruct(
                EngineSetting.SHIP_PART_GLASS_FLOOR, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_GLASS,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct frame = new VehiclePartStruct(
                EngineSetting.SHIP_PART_GLASS_FLOOR_FRAME, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_IRON,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            readFittingBox(boxes, i);
            panelMin[EngineSetting.AXIS_Y] = panelMax[EngineSetting.AXIS_Y]
                    - EngineSetting.SHIP_LID_THICKNESS_SUB_VOXELS;

            int minX = panelMin[EngineSetting.AXIS_X];
            int minZ = panelMin[EngineSetting.AXIS_Z];
            int maxX = panelMax[EngineSetting.AXIS_X];
            int maxZ = panelMax[EngineSetting.AXIS_Z];
            int bottom = panelMin[EngineSetting.AXIS_Y];
            int top = panelMax[EngineSetting.AXIS_Y];

            glass.addBox(minX, bottom, minZ, maxX, top - EngineSetting.SHIP_LID_RECESS_SUB_VOXELS, maxZ);
            addPanelBox(frame, EngineSetting.AXIS_X, minX, minX + bar, EngineSetting.AXIS_Z, 0, 0);
            addPanelBox(frame, EngineSetting.AXIS_X, maxX - bar, maxX, EngineSetting.AXIS_Z, 0, 0);
            addPanelBox(frame, EngineSetting.AXIS_Z, minZ, minZ + bar, EngineSetting.AXIS_X, bar, bar);
            addPanelBox(frame, EngineSetting.AXIS_Z, maxZ - bar, maxZ, EngineSetting.AXIS_X, bar, bar);

            for (int x = minX + pitch; x < maxX - bar; x += pitch)
                addPanelBox(frame, EngineSetting.AXIS_X, x - bar / 2, x + bar / 2, EngineSetting.AXIS_Z, bar, bar);

            for (int z = minZ + pitch; z < maxZ - bar; z += pitch)
                addPanelBox(frame, EngineSetting.AXIS_Z, z - bar / 2, z + bar / 2, EngineSetting.AXIS_X, bar, bar);
        }

        layout.addPart(glass);
        layout.addPart(frame);
    }

    // The side of a hatch's box its lid is hinged along: one of its two longer sides, the one its quarter turn
    // favours, or the side it faces when the box is square
    int resolveHingeSpin(IntArrayList boxes, int fittingIndex) {

        int spin = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.SHIP_FITTING_SPIN);
        int sizeX = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MAX_X)
                - ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_X);
        int sizeZ = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MAX_Z)
                - ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_Z);

        if (sizeX > sizeZ && ShipCellUtility.stepX(spin) != 0)
            return spin == 0 ? 1 : WorldSetting.ENCODED_FACE_SPIN_COUNT - 1;

        if (sizeZ > sizeX && ShipCellUtility.stepZ(spin) != 0)
            return spin == 1 ? 0 : 2;

        return spin;
    }

    // A lid over every gun port cut through the planking, closing it from outside, hinged along its top outer edge,
    // swinging out and up, and every port lined through its whole depth so no gap ever shows round it
    void addPortLids(ShipLayoutStruct layout) {

        IntArrayList boxes = layout.getPortBoxes();
        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int thickness = EngineSetting.SHIP_LID_THICKNESS_SUB_VOXELS;
        float angle = (float) Math.toRadians(EngineSetting.SHIP_PORT_OPEN_DEGREES);
        VehiclePartStruct linings = new VehiclePartStruct(
                EngineSetting.SHIP_PART_PORT_LININGS, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_WALL,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            int spin = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.SHIP_FITTING_SPIN);
            boolean alongX = ShipCellUtility.stepX(spin) != 0;
            boolean outward = ShipCellUtility.stepX(spin) > 0 || ShipCellUtility.stepZ(spin) > 0;
            int normal = alongX ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;
            int top = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Y) * octant;

            readFittingBox(boxes, i);
            addPortLining(linings, normal, outward);

            if (outward)
                panelMin[normal] = panelMax[normal] - thickness;
            else
                panelMax[normal] = panelMin[normal] + thickness;

            VehiclePartStruct lid = createLid(EngineSetting.SHIP_PART_PORT_LID + (i + 1),
                    EngineSetting.SHIP_TEXTURE_WALL, spin, top, alongX ? EngineSetting.AXIS_Z : EngineSetting.AXIS_X,
                    (spin == 0 || spin == WorldSetting.ENCODED_FACE_SPIN_COUNT - 1 ? 1f : -1f) * angle);

            addPanel(lid, normal, outward, EngineSetting.AXIS_Y, 0, 0);
            layout.addPart(lid);
        }

        if (!linings.isEmpty())
            layout.addPart(linings);
    }

    // A paper thin sleeve round the inside of the port in the panel scratch, sill, head and both cheeks, from its
    // inboard end up to the lid closing its outer end, so the planking a curved side leaves at different depths round
    // the port never shows a gap through to the deck
    private void addPortLining(VehiclePartStruct linings, int normal, boolean outerPositive) {

        int across = EngineSetting.AXIS_COUNT * (EngineSetting.AXIS_COUNT - 1) / 2 - normal - EngineSetting.AXIS_Y;
        int skin = EngineSetting.SHIP_PORT_LINING_SUB_VOXELS;

        for (int face = 0; face < EngineSetting.SHIP_PORT_LINING_FACES; face++) {

            int axis = face < 2 ? EngineSetting.AXIS_Y : across;

            resetPanelBox();

            if (outerPositive)
                boxMax[normal] -= EngineSetting.SHIP_LID_THICKNESS_SUB_VOXELS;
            else
                boxMin[normal] += EngineSetting.SHIP_LID_THICKNESS_SUB_VOXELS;

            if ((face & 1) == 0)
                boxMax[axis] = boxMin[axis] + skin;
            else
                boxMin[axis] = boxMax[axis] - skin;

            linings.addBox(boxMin[0], boxMin[1], boxMin[2], boxMax[0], boxMax[1], boxMax[2]);
        }
    }

    // A fitting's octant box in sub-voxels, written to the panel scratch
    private void readFittingBox(IntArrayList boxes, int fittingIndex) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {
            panelMin[axis] = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_X + axis)
                    * octant;
            panelMax[axis] = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MAX_X + axis)
                    * octant;
        }
    }

    // A door part hinged at a height along the edge of the panel scratch a quarter turn faces
    private VehiclePartStruct createLid(
            String partName,
            String textureName,
            int hinge,
            int hingeY,
            int axis,
            float openAngle) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        int stepX = ShipCellUtility.stepX(hinge);
        int stepZ = ShipCellUtility.stepZ(hinge);
        float hingeX = stepX > 0 ? panelMax[EngineSetting.AXIS_X]
                : stepX < 0 ? panelMin[EngineSetting.AXIS_X]
                        : (panelMin[EngineSetting.AXIS_X] + panelMax[EngineSetting.AXIS_X]) * 0.5f;
        float hingeZ = stepZ > 0 ? panelMax[EngineSetting.AXIS_Z]
                : stepZ < 0 ? panelMin[EngineSetting.AXIS_Z]
                        : (panelMin[EngineSetting.AXIS_Z] + panelMax[EngineSetting.AXIS_Z]) * 0.5f;

        return new VehiclePartStruct(
                partName, VehiclePartRole.DOOR, textureName, EngineSetting.SHIP_LINK_NONE,
                new Vector3(hingeX * scale, hingeY * scale, hingeZ * scale), axis, openAngle);
    }

    // The panel scratch built as a lid a thickness along its normal: a frame round its rim, set in from the outer face
    // between it either slats a width wide running along an axis and parted by gaps, or with no slat width one board,
    // and two battens across them on the inner face
    private void addPanel(VehiclePartStruct part, int normal, boolean outerPositive, int runAxis, int slat, int gap) {

        int across = EngineSetting.AXIS_COUNT * (EngineSetting.AXIS_COUNT - 1) / 2 - normal - runAxis;
        int frame = EngineSetting.SHIP_LID_FRAME_SUB_VOXELS;
        int recess = EngineSetting.SHIP_LID_RECESS_SUB_VOXELS;
        int batten = EngineSetting.SHIP_LID_BATTEN_SUB_VOXELS;
        int pitch = slat > 0 ? slat + gap : panelMax[across] - panelMin[across];
        int runLength = panelMax[runAxis] - panelMin[runAxis];

        addPanelBox(part, across, panelMin[across], panelMin[across] + frame, normal, 0, 0);
        addPanelBox(part, across, panelMax[across] - frame, panelMax[across], normal, 0, 0);
        addPanelBox(part, runAxis, panelMin[runAxis], panelMin[runAxis] + frame, across, frame, frame);
        addPanelBox(part, runAxis, panelMax[runAxis] - frame, panelMax[runAxis], across, frame, frame);

        for (int edge = panelMin[across] + frame; edge < panelMax[across] - frame; edge += pitch) {

            resetPanelBox();
            boxMin[across] = edge;
            boxMax[across] = slat > 0
                    ? Math.min(edge + slat, panelMax[across] - frame)
                    : panelMax[across] - frame;
            boxMin[runAxis] += frame;
            boxMax[runAxis] -= frame;

            if (outerPositive)
                boxMax[normal] -= recess;
            else
                boxMin[normal] += recess;

            part.addBox(boxMin[0], boxMin[1], boxMin[2], boxMax[0], boxMax[1], boxMax[2]);
        }

        for (int quarter = 1; quarter < EngineSetting.SHIP_LID_BATTEN_COUNT * 2; quarter += 2) {

            int middle = panelMin[runAxis] + runLength * quarter / (EngineSetting.SHIP_LID_BATTEN_COUNT * 2);

            resetPanelBox();
            boxMin[runAxis] = middle - batten / 2;
            boxMax[runAxis] = boxMin[runAxis] + batten;
            boxMin[across] += frame;
            boxMax[across] -= frame;

            if (outerPositive) {
                boxMax[normal] = panelMin[normal];
                boxMin[normal] = panelMin[normal] - batten;
            } else {
                boxMin[normal] = panelMax[normal];
                boxMax[normal] = panelMax[normal] + batten;
            }

            part.addBox(boxMin[0], boxMin[1], boxMin[2], boxMax[0], boxMax[1], boxMax[2]);
        }
    }

    // One strip of the panel scratch between two bounds on an axis, the whole thickness of the panel, trimmed at both
    // ends of another axis
    private void addPanelBox(VehiclePartStruct part, int axis, int min, int max, int trimAxis, int trimMin,
            int trimMax) {

        resetPanelBox();
        boxMin[axis] = min;
        boxMax[axis] = max;
        boxMin[trimAxis] += trimMin;
        boxMax[trimAxis] -= trimMax;

        part.addBox(boxMin[0], boxMin[1], boxMin[2], boxMax[0], boxMax[1], boxMax[2]);
    }

    private void resetPanelBox() {
        System.arraycopy(panelMin, 0, boxMin, 0, EngineSetting.AXIS_COUNT);
        System.arraycopy(panelMax, 0, boxMax, 0, EngineSetting.AXIS_COUNT);
    }

    // Ladders \\

    // Every ladder a pair of rails at its sides and a sheet of rungs across the edge it faces, all one climbable part
    void addLadders(ShipLayoutStruct layout) {

        IntArrayList boxes = layout.getLadderBoxes();

        if (ShipLayoutStruct.countFittings(boxes) == 0)
            return;

        VehiclePartStruct ladders = new VehiclePartStruct(
                EngineSetting.SHIP_PART_LADDERS, VehiclePartRole.LADDER, EngineSetting.SHIP_TEXTURE_RUNGS,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct rails = new VehiclePartStruct(
                EngineSetting.SHIP_PART_LADDER_RAILS, VehiclePartRole.LADDER, EngineSetting.SHIP_TEXTURE_SPAR,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++)
            addLadder(boxes, i, ladders, rails);

        layout.addPart(rails);
        layout.addPart(ladders);
    }

    // One ladder of a list of fitting boxes, its rails and its sheet of rungs added to the parts given
    void addLadder(IntArrayList boxes, int ladderIndex, VehiclePartStruct ladders, VehiclePartStruct rails) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int rail = EngineSetting.SHIP_LADDER_RAIL_SUB_VOXELS;
        int inset = EngineSetting.SHIP_LADDER_INSET_SUB_VOXELS;
        int spin = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.SHIP_FITTING_SPIN);
        int minX = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MIN_X) * octant;
        int minY = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MIN_Y) * octant;
        int minZ = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MIN_Z) * octant;
        int maxX = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MAX_X) * octant;
        int maxY = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MAX_Y) * octant;
        int maxZ = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MAX_Z) * octant;
        int stepX = ShipCellUtility.stepX(spin);
        int stepZ = ShipCellUtility.stepZ(spin);

        if (stepX != 0) {

            int face = stepX > 0 ? maxX - inset : minX + inset;
            int back = stepX > 0 ? face - rail : face;

            rails.addBox(back, minY, minZ, back + rail, maxY, minZ + rail);
            rails.addBox(back, minY, maxZ - rail, back + rail, maxY, maxZ);
            ladders.addQuad(
                    stepX > 0 ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_X : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_X,
                    face, minY, maxZ, face, minY, minZ, face, maxY, minZ, face, maxY, maxZ);
            return;
        }

        int face = stepZ > 0 ? maxZ - inset : minZ + inset;
        int back = stepZ > 0 ? face - rail : face;

        rails.addBox(minX, minY, back, minX + rail, maxY, back + rail);
        rails.addBox(maxX - rail, minY, back, maxX, maxY, back + rail);
        ladders.addQuad(
                stepZ > 0 ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_Z : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_Z,
                minX, minY, face, maxX, minY, face, maxX, maxY, face, minX, maxY, face);
    }

    // Hull Ladders \\

    // Every ladder let into the side: each octant of planking opened for it closed again by a backing as thick as
    // the planking less the recess, so the hull stays whole and watertight, two rungs across the recess in front of
    // it, and at the deck's edge a post and grab rail to come aboard by
    void addHullLadders(ShipLayoutStruct layout) {

        IntArrayList boxes = layout.getHullLadderBoxes();
        IntArrayList landings = layout.getHullLandingBoxes();
        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int recess = EngineSetting.SHIP_HULL_LADDER_RECESS_SUB_VOXELS;
        int rung = EngineSetting.SHIP_HULL_LADDER_RUNG_SUB_VOXELS;
        VehiclePartStruct backs = new VehiclePartStruct(
                EngineSetting.SHIP_PART_HULL_LADDER_BACKS, VehiclePartRole.HULL, EngineSetting.SHIP_TEXTURE_HULL,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct rungs = new VehiclePartStruct(
                EngineSetting.SHIP_PART_HULL_LADDERS, VehiclePartRole.LADDER, EngineSetting.SHIP_TEXTURE_SPAR,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            readFittingBox(boxes, i);

            boolean outward = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.SHIP_FITTING_SPIN) == 1;
            int innerZ = outward ? panelMin[EngineSetting.AXIS_Z] : panelMin[EngineSetting.AXIS_Z] + recess;
            int outerZ = outward ? panelMax[EngineSetting.AXIS_Z] - recess : panelMax[EngineSetting.AXIS_Z];
            int rungZ = outward ? panelMax[EngineSetting.AXIS_Z] - recess / 2 - 1 : panelMin[EngineSetting.AXIS_Z]
                    + recess / 2;

            backs.addBox(panelMin[0], panelMin[1], innerZ, panelMax[0], panelMax[1], outerZ);

            for (int step = 0; step < 2; step++) {

                int y = panelMin[1] + octant / 4 + step * octant / 2;

                rungs.addBox(panelMin[0], y, rungZ, panelMax[0], y + rung, rungZ + 1);
            }
        }

        for (int i = 0; i < ShipLayoutStruct.countFittings(landings); i++) {

            readFittingBox(landings, i);

            boolean outward = ShipLayoutStruct.getFittingBound(landings, i, EngineSetting.SHIP_FITTING_SPIN) == 1;
            int railZ = outward ? panelMax[EngineSetting.AXIS_Z] - rung : panelMin[EngineSetting.AXIS_Z];
            int middleX = (panelMin[0] + panelMax[0]) / 2;
            int top = panelMin[1] + EngineSetting.SHIP_LADDER_HANDHOLD * octant;

            rungs.addBox(middleX - rung / 2, panelMin[1], railZ, middleX + rung / 2, top, railZ + rung);
            rungs.addBox(panelMin[0], top - rung, railZ, panelMax[0], top, railZ + rung);
        }

        if (!backs.isEmpty())
            layout.addPart(backs);

        if (!rungs.isEmpty())
            layout.addPart(rungs);
    }

    // Boarding Ladders \\

    // Every boarding ladder rungs between two ropes hung clear of the side from the keel up past the deck's edge, and a
    // step bridging its head to the deck, its rungs and ropes climbable
    void addBoardingLadders(ShipLayoutStruct layout) {

        IntArrayList boxes = layout.getBoardingLadderBoxes();

        if (ShipLayoutStruct.countFittings(boxes) == 0)
            return;

        VehiclePartStruct rungs = new VehiclePartStruct(
                EngineSetting.SHIP_PART_BOARDING_LADDERS, VehiclePartRole.LADDER, EngineSetting.SHIP_TEXTURE_RUNGS,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct ropes = new VehiclePartStruct(
                EngineSetting.SHIP_PART_BOARDING_ROPES, VehiclePartRole.LADDER, EngineSetting.SHIP_TEXTURE_ROPE,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct steps = new VehiclePartStruct(
                EngineSetting.SHIP_PART_BOARDING_STEPS, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_DECK,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++)
            addBoardingLadder(boxes, i, rungs, ropes, steps);

        layout.addPart(steps);
        layout.addPart(ropes);
        layout.addPart(rungs);
    }

    private void addBoardingLadder(
            IntArrayList boxes,
            int ladderIndex,
            VehiclePartStruct rungs,
            VehiclePartStruct ropes,
            VehiclePartStruct steps) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int step = EngineSetting.SHIP_BOARDING_STEP_SUB_VOXELS;
        int inset = EngineSetting.SHIP_LADDER_INSET_SUB_VOXELS;
        boolean starboard = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.SHIP_FITTING_SPIN) == 1;
        int minX = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MIN_X) * octant;
        int minY = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MIN_Y) * octant;
        int minZ = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MIN_Z) * octant;
        int maxX = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MAX_X) * octant;
        int maxY = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MAX_Y) * octant;
        int maxZ = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MAX_Z) * octant;
        int deckTop = maxY - EngineSetting.SHIP_LADDER_HANDHOLD * octant;
        int edge = starboard ? minZ + octant : maxZ - octant;
        int reach = starboard
                ? Math.max(maxZ + EngineSetting.SHIP_BOARDING_OUTBOARD_SUB_VOXELS, edge + step)
                : Math.min(minZ - EngineSetting.SHIP_BOARDING_OUTBOARD_SUB_VOXELS, edge - step);
        int face = Math.max(0, Math.min(EngineSetting.SHIP_SHEET_BREADTH * octant, reach));

        if (face != edge)
            steps.addBox(minX, deckTop - EngineSetting.SHIP_LID_THICKNESS_SUB_VOXELS, Math.min(edge, face),
                    maxX, deckTop, Math.max(edge, face));

        rungs.addQuad(
                starboard ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_Z : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_Z,
                minX + inset, minY, face, maxX - inset, minY, face, maxX - inset, maxY, face, minX + inset, maxY,
                face);
        ShipRopeUtility.addRope(ropes, minX + inset, minY, face, minX + inset, maxY, face);
        ShipRopeUtility.addRope(ropes, maxX - inset, minY, face, maxX - inset, maxY, face);
    }

    // Roofs \\

    // Every roof built over the octants it is laid on as stepped shingles, resting on the floor, one roof to each run
    // of octants touching along a side. A roof slopes down on every side to a slab lying flush on the floor wherever
    // it meets open air, and climbs evenly in steps to a half wall's top, SHIP_ROOF_RIDGE_HEIGHT over the floor,
    // where it lies farthest in from open air, counting diagonals as one: along the side where it meets the deck it
    // stands on, so a half wall standing there meets it flush, or with open air all round along the middle of its
    // longer way. A roof meeting open air nowhere rises from every edge the same way. Each step is a slab
    // SHIP_ROOF_THICKNESS_SUB_VOXELS thick that reaches down to the steps beside it, the octants of one step merged
    // along the length
    void addRoofs(ShipLayoutStruct layout) {

        IntArrayList cells = layout.getRoofCells();

        if (cells.isEmpty())
            return;

        ShipOctantGridStruct grid = layout.getGrid();
        int sizeX = grid.getSizeX();
        int area = sizeX * EngineSetting.SHIP_SHEET_BREADTH;
        VehiclePartStruct roofs = new VehiclePartStruct(
                EngineSetting.SHIP_PART_ROOFS, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_ROOF,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        if (roofTops.length < area) {
            this.roofTops = new int[area];
            this.roofRegions = new int[area];
        }

        for (int start = 0; start < cells.size(); ) {

            int floor = cells.getInt(start + 1);
            int end = start;
            int region = 0;

            Arrays.fill(roofTops, 0, area, 0);
            Arrays.fill(roofRegions, 0, area, 0);

            while (end < cells.size() && cells.getInt(end + 1) == floor) {
                roofTops[cells.getInt(end) + cells.getInt(end + 2) * sizeX] = EngineSetting.SHIP_ROOF_LAID;
                end += EngineSetting.SHIP_ROOF_CELL_STRIDE;
            }

            for (int seed = 0; seed < area; seed++)
                if (roofTops[seed] == EngineSetting.SHIP_ROOF_LAID && roofRegions[seed] == 0)
                    raiseRoof(grid, sizeX, floor, seed, ++region);

            addRoof(roofs, sizeX);
            start = end;
        }

        layout.addPart(roofs);
    }

    // One roof gathered from an octant of it, every octant's steps in from its edge counted outward from the octants
    // on its edge, and each raised to its step's height
    private void raiseRoof(ShipOctantGridStruct grid, int sizeX, int floor, int seed, int region) {

        boolean drains = gatherRoof(grid, sizeX, floor, seed, region);
        int peak = 1;

        roofFront.clear();

        for (int i = 0; i < roofMembers.size(); i++) {

            int index = roofMembers.getInt(i);

            if (isRoofEdge(grid, sizeX, floor, index % sizeX, index / sizeX, drains)) {
                roofTops[index] = 1;
                roofFront.add(index);
            }
        }

        for (int i = 0; i < roofFront.size(); i++) {

            int index = roofFront.getInt(i);
            int step = roofTops[index] + 1;
            int x = index % sizeX;
            int z = index / sizeX;

            for (int nextZ = z - 1; nextZ <= z + 1; nextZ++)
                for (int nextX = x - 1; nextX <= x + 1; nextX++) {

                    if (!isRoofed(sizeX, nextX, nextZ))
                        continue;

                    int next = nextX + nextZ * sizeX;

                    if (roofRegions[next] == region && roofTops[next] == EngineSetting.SHIP_ROOF_LAID) {
                        roofTops[next] = step;
                        roofFront.add(next);
                        peak = step;
                    }
                }
        }

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int eaves = (floor + 1) * octant + EngineSetting.SHIP_ROOF_THICKNESS_SUB_VOXELS;
        int rise = (floor + EngineSetting.SHIP_ROOF_RIDGE_HEIGHT) * octant - eaves;

        for (int i = 0; i < roofMembers.size(); i++) {

            int index = roofMembers.getInt(i);

            roofTops[index] = eaves + rise * (roofTops[index] - 1) / Math.max(1, peak - 1);
        }
    }

    // Every octant of the roof an octant belongs to gathered into roofMembers and numbered with its region, true when
    // any of them meets open air beside it
    private boolean gatherRoof(ShipOctantGridStruct grid, int sizeX, int floor, int seed, int region) {

        boolean drains = false;

        roofMembers.clear();
        roofMembers.add(seed);
        roofRegions[seed] = region;

        for (int i = 0; i < roofMembers.size(); i++) {

            int index = roofMembers.getInt(i);
            int x = index % sizeX;
            int z = index / sizeX;

            for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++) {

                int nextX = x + ShipCellUtility.stepX(spin);
                int nextZ = z + ShipCellUtility.stepZ(spin);

                if (!isRoofed(sizeX, nextX, nextZ)) {
                    drains |= isRoofDrain(grid, sizeX, floor, nextX, nextZ);
                    continue;
                }

                int next = nextX + nextZ * sizeX;

                if (roofRegions[next] == 0) {
                    roofRegions[next] = region;
                    roofMembers.add(next);
                }
            }
        }

        return drains;
    }

    // True when a roofed octant lies on its roof's edge: beside open air, diagonals included, or for a roof meeting
    // open air nowhere beside anything it does not cover
    private boolean isRoofEdge(ShipOctantGridStruct grid, int sizeX, int floor, int x, int z, boolean drains) {

        for (int nextZ = z - 1; nextZ <= z + 1; nextZ++)
            for (int nextX = x - 1; nextX <= x + 1; nextX++)
                if (!isRoofed(sizeX, nextX, nextZ) && (!drains || isRoofDrain(grid, sizeX, floor, nextX, nextZ)))
                    return true;

        return false;
    }

    private boolean isRoofed(int sizeX, int x, int z) {
        return x >= 0 && z >= 0 && x < sizeX && z < EngineSetting.SHIP_SHEET_BREADTH
                && roofTops[x + z * sizeX] != 0;
    }

    // True where nothing stands at the roof's floor beside it: off the deck, over a waist or past the sheet
    private boolean isRoofDrain(ShipOctantGridStruct grid, int sizeX, int floor, int x, int z) {
        return x < 0 || z < 0 || x >= sizeX || z >= grid.getSizeZ() || grid.isEmpty(x, floor, z);
    }

    // One floor's roofs, row by row across, every run of octants at one step a box from the step's top down to the
    // lowest step beside it
    private void addRoof(VehiclePartStruct roofs, int sizeX) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;

        for (int z = 0; z < EngineSetting.SHIP_SHEET_BREADTH; z++)
            for (int x = 0; x < sizeX; ) {

                int top = roofTops[x + z * sizeX];

                if (top == 0) {
                    x++;
                    continue;
                }

                int bottom = resolveRoofBottom(sizeX, x, z);
                int end = x + 1;

                while (end < sizeX && roofTops[end + z * sizeX] == top && resolveRoofBottom(sizeX, end, z) == bottom)
                    end++;

                roofs.addBox(x * octant, bottom, z * octant, end * octant, top, (z + 1) * octant);
                x = end;
            }
    }

    // The bottom of a roofed octant's step: its slab's thickness under its top, or down to the top of a lower step
    // beside it so no gap shows between them
    private int resolveRoofBottom(int sizeX, int x, int z) {

        int bottom = roofTops[x + z * sizeX] - EngineSetting.SHIP_ROOF_THICKNESS_SUB_VOXELS;

        for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++) {

            int nextX = x + ShipCellUtility.stepX(spin);
            int nextZ = z + ShipCellUtility.stepZ(spin);

            if (isRoofed(sizeX, nextX, nextZ))
                bottom = Math.min(bottom, roofTops[nextX + nextZ * sizeX]);
        }

        return bottom;
    }

    // Glass \\

    // Every window in the hull's side the sea reaches framed in iron as a porthole once the ship is floated: a rim
    // round the opening the planking's depth through, its corners filled in round, true when any was framed
    boolean addPortholes(ShipLayoutStruct layout) {

        if (!layout.isAfloat())
            return false;

        IntArrayList boxes = layout.getPaneBoxes();
        VehiclePartStruct frames = new VehiclePartStruct(
                EngineSetting.SHIP_PART_PORTHOLES, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_IRON,
                EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            if (ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Y) * GeometrySetting.SUB_BLOCK_SIZE
                    >= layout.getDraft() || !isOutboard(layout, boxes, i))
                continue;

            boolean acrossX = ShipCellUtility.stepX(
                    ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.SHIP_FITTING_SPIN)) != 0;

            readFittingBox(boxes, i);
            addPortholeFrame(frames, acrossX ? EngineSetting.AXIS_Z : EngineSetting.AXIS_X);
        }

        if (frames.isEmpty())
            return false;

        layout.addPart(frames);

        return true;
    }

    // True when a window's pane looks out of the hull, the octant before or behind it across its wall outside it
    private boolean isOutboard(ShipLayoutStruct layout, IntArrayList boxes, int fittingIndex) {

        int spin = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.SHIP_FITTING_SPIN);
        int x = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_X) - layout.getOriginX();
        int y = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_Y);
        int z = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_Z);
        int stepX = ShipCellUtility.stepX(spin);
        int stepZ = ShipCellUtility.stepZ(spin);

        return !layout.isVolume(x + stepX, y, z + stepZ) || !layout.isVolume(x - stepX, y, z - stepZ);
    }

    // The panel scratch framed round its rim on the face along an axis and up, the frame's corners filled in
    private void addPortholeFrame(VehiclePartStruct part, int alongAxis) {

        int frame = EngineSetting.SHIP_PORTHOLE_FRAME_SUB_VOXELS;
        int fillet = EngineSetting.SHIP_PORTHOLE_FILLET_SUB_VOXELS;

        addPanelBox(part, EngineSetting.AXIS_Y, panelMin[EngineSetting.AXIS_Y], panelMin[EngineSetting.AXIS_Y] + frame,
                alongAxis, 0, 0);
        addPanelBox(part, EngineSetting.AXIS_Y, panelMax[EngineSetting.AXIS_Y] - frame, panelMax[EngineSetting.AXIS_Y],
                alongAxis, 0, 0);
        addPanelBox(part, alongAxis, panelMin[alongAxis], panelMin[alongAxis] + frame, EngineSetting.AXIS_Y, frame,
                frame);
        addPanelBox(part, alongAxis, panelMax[alongAxis] - frame, panelMax[alongAxis], EngineSetting.AXIS_Y, frame,
                frame);

        for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {

            boolean high = corner >= RenderSetting.QUAD_VERTEX_COUNT / 2;
            boolean far = corner % 2 == 1;

            resetPanelBox();
            boxMin[alongAxis] = far ? panelMax[alongAxis] - frame - fillet : panelMin[alongAxis] + frame;
            boxMax[alongAxis] = boxMin[alongAxis] + fillet;
            boxMin[EngineSetting.AXIS_Y] = high
                    ? panelMax[EngineSetting.AXIS_Y] - frame - fillet
                    : panelMin[EngineSetting.AXIS_Y] + frame;
            boxMax[EngineSetting.AXIS_Y] = boxMin[EngineSetting.AXIS_Y] + fillet;

            part.addBox(boxMin[0], boxMin[1], boxMin[2], boxMax[0], boxMax[1], boxMax[2]);
        }
    }

    // Anchors \\

    // As many anchors as the hull's length carries, each hung at a cathead outboard of the side near the bow, then
    // the quarters; its cable is paid out from its hawse at the top of its shank as it is let go
    private void addAnchors(ShipLayoutStruct layout) {

        int center = EngineSetting.SHIP_SHEET_HALF_BREADTH;
        int stern = findHullEnd(layout, center, false);
        int stem = findHullEnd(layout, center, true);

        if (stern == EngineSetting.INDEX_NOT_FOUND)
            return;

        int length = stem - stern + 1;
        int count = Math.max(1, Math.min(EngineSetting.SHIP_MAX_ANCHORS,
                Math.round(length * GeometrySetting.SUB_BLOCK_SIZE / EngineSetting.SHIP_ANCHOR_LENGTH_PER_ANCHOR)));
        int setback = Math.max(1, Math.round(length * EngineSetting.SHIP_ANCHOR_SETBACK_SHARE));

        for (int anchor = 0; anchor < count; anchor++)
            addAnchor(layout, anchor, anchor < 2 ? stem - setback : stern + setback, anchor % 2 == 0);
    }

    // One anchor hung outboard of the side at an octant along the sheet; an anchor never reaches past the edge of
    // the sheet or below the keel, so a hull drawn full breadth or a single deck high still carries one within its
    // model grid
    private void addAnchor(ShipLayoutStruct layout, int anchorIndex, int x, boolean starboard) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = EngineSetting.SHIP_SHEET_HALF_BREADTH;
        int halfBeam = shipwrightHullBranch.findWidestSection(layout, x,
                starboard ? EngineSetting.SHIP_SIDE_STARBOARD : EngineSetting.SHIP_SIDE_PORT);
        int sideZ = starboard ? ShipCellUtility.toStarboard(halfBeam - 1) : ShipCellUtility.toPort(halfBeam - 1);
        int top = shipwrightHullBranch.findColumnTop(layout, x, sideZ);

        if (halfBeam == 0 || top == EngineSetting.SHIP_LEVEL_NONE)
            top = shipwrightHullBranch.findColumnTop(layout, x, center);

        int arm = EngineSetting.SHIP_ANCHOR_ARM_SUB_VOXELS;
        int fluke = EngineSetting.SHIP_ANCHOR_FLUKE_SUB_VOXELS;
        int cathead = Math.max((top + 1) * octant, fluke);
        int middleX = (layout.getOriginX() + x) * octant + octant / 2;
        int outboard = EngineSetting.SHIP_ANCHOR_OUTBOARD_SUB_VOXELS;
        int middleZ = Math.max(fluke, Math.min(EngineSetting.SHIP_SHEET_BREADTH * octant - fluke, starboard
                ? (center + halfBeam) * octant + outboard
                : (center - halfBeam) * octant - outboard));
        int crown = Math.max(0, cathead - EngineSetting.SHIP_ANCHOR_SHANK_SUB_VOXELS);

        VehiclePartStruct anchor = new VehiclePartStruct(
                EngineSetting.SHIP_PART_ANCHOR + (anchorIndex + 1), VehiclePartRole.ANCHOR,
                EngineSetting.SHIP_TEXTURE_IRON, EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        anchor.addBox(middleX - 1, crown, middleZ - 1, middleX + 1, cathead, middleZ + 1);
        anchor.addBox(middleX - arm, crown, middleZ - 1, middleX + arm, crown + 2, middleZ + 1);
        anchor.addBox(middleX - arm, crown, middleZ - 1, middleX - arm + 2, crown + fluke, middleZ + 1);
        anchor.addBox(middleX + arm - 2, crown, middleZ - 1, middleX + arm, crown + fluke, middleZ + 1);
        anchor.addBox(middleX - 1, cathead - 2, middleZ - fluke, middleX + 1, cathead, middleZ + fluke);

        layout.addPart(anchor);
    }

    // The aftmost or foremost octant along the sheet the hull reaches on a line along its length
    private int findHullEnd(ShipLayoutStruct layout, int z, boolean forward) {

        for (int i = 0; i < EngineSetting.SHIP_SHEET_LENGTH; i++) {

            int x = forward ? EngineSetting.SHIP_SHEET_LENGTH - 1 - i : i;

            if (shipwrightHullBranch.findColumnTop(layout, x, z) != EngineSetting.SHIP_LEVEL_NONE)
                return x;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // A wheel turning across the length on a two-posted stand, its stand a fitting of it
    private void addHelm(ShipLayoutStruct layout, int cell) {

        if (!isOnFloor(layout, cell, 1, EngineSetting.SHIP_FITTING_OCTANTS)) {
            layout.reportBuildProblem(EngineSetting.SHIPWRIGHT_PROBLEM_HELM_FLOOR);
            return;
        }

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;

        buildHelm(layout.getParts(),
                (layout.getOriginX() + ShipCellUtility.unpackX(cell)) * octant + octant / 2,
                (ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT + 1) * octant,
                (ShipCellUtility.unpackZ(cell) + 1) * octant);
    }

    // The helm's stand and wheel, the wheel's axle over a point of the floor given in sub-voxels, added to the parts
    void buildHelm(ObjectArrayList<VehiclePartStruct> parts, int centerX, int floor, int centerZ) {

        int radius = EngineSetting.SHIP_WHEEL_RADIUS;
        int reach = EngineSetting.SHIP_WHEEL_HANDLE_REACH;
        int centerY = floor + EngineSetting.SHIP_WHEEL_HEIGHT;
        int wheelX = centerX + 1;
        int wheelEndX = wheelX + EngineSetting.SHIP_WHEEL_THICKNESS;
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        VehiclePartStruct stand = new VehiclePartStruct(
                EngineSetting.SHIP_PART_WHEEL_STAND, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_DECK,
                EngineSetting.SHIP_PART_WHEEL, new Vector3(), EngineSetting.AXIS_Y, 0f);
        stand.addBox(centerX - 1, floor, centerZ - radius - 2, centerX + 1, centerY + 1, centerZ - radius);
        stand.addBox(centerX - 1, floor, centerZ + radius, centerX + 1, centerY + 1, centerZ + radius + 2);
        stand.addBox(centerX - 1, centerY - 1, centerZ - radius, centerX + 1, centerY + 1, centerZ + radius);

        VehiclePartStruct wheel = new VehiclePartStruct(
                EngineSetting.SHIP_PART_WHEEL, VehiclePartRole.HELM, EngineSetting.SHIP_TEXTURE_SPAR,
                EngineSetting.SHIP_LINK_NONE,
                new Vector3((wheelX + wheelEndX) * 0.5f * scale, centerY * scale, centerZ * scale),
                EngineSetting.AXIS_X, 0f);
        wheel.addBox(wheelX, centerY + radius - 1, centerZ - radius + 3, wheelEndX, centerY + radius,
                centerZ + radius - 3);
        wheel.addBox(wheelX, centerY - radius, centerZ - radius + 3, wheelEndX, centerY - radius + 1,
                centerZ + radius - 3);
        wheel.addBox(wheelX, centerY - radius + 3, centerZ - radius, wheelEndX, centerY + radius - 3,
                centerZ - radius + 1);
        wheel.addBox(wheelX, centerY - radius + 3, centerZ + radius - 1, wheelEndX, centerY + radius - 3,
                centerZ + radius);
        wheel.addBox(wheelX, centerY + radius - 3, centerZ - radius + 1, wheelEndX, centerY + radius - 1,
                centerZ - radius + 3);
        wheel.addBox(wheelX, centerY + radius - 3, centerZ + radius - 3, wheelEndX, centerY + radius - 1,
                centerZ + radius - 1);
        wheel.addBox(wheelX, centerY - radius + 1, centerZ - radius + 1, wheelEndX, centerY - radius + 3,
                centerZ - radius + 3);
        wheel.addBox(wheelX, centerY - radius + 1, centerZ + radius - 3, wheelEndX, centerY - radius + 3,
                centerZ + radius - 1);
        wheel.addBox(wheelX, centerY - reach, centerZ - 1, wheelEndX, centerY + reach, centerZ + 1);
        wheel.addBox(wheelX, centerY - 1, centerZ - reach, wheelEndX, centerY + 1, centerZ + reach);

        parts.add(stand);
        parts.add(wheel);
    }

    // A drum under a broad cap, two bars crossing over it
    private void addCapstan(ShipLayoutStruct layout, int cell) {

        int size = EngineSetting.SHIP_FITTING_OCTANTS;

        if (!isOnFloor(layout, cell, size, size)) {
            layout.reportBuildProblem(EngineSetting.SHIPWRIGHT_PROBLEM_CAPSTAN_FLOOR);
            return;
        }

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;

        buildCapstan(layout.getParts(),
                (layout.getOriginX() + ShipCellUtility.unpackX(cell)) * octant,
                (ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT + 1) * octant,
                ShipCellUtility.unpackZ(cell) * octant);
    }

    // The capstan's drum, cap and bars over its square of floor from a corner given in sub-voxels, turning about the
    // middle of its drum, added to the parts
    void buildCapstan(ObjectArrayList<VehiclePartStruct> parts, int minX, int floor, int minZ) {

        int span = EngineSetting.SHIP_FITTING_OCTANTS * EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int middleX = minX + span / 2;
        int middleZ = minZ + span / 2;
        int drum = EngineSetting.SHIP_CAPSTAN_DRUM_HEIGHT;
        int bar = EngineSetting.SHIP_CAPSTAN_BAR_REACH;

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        VehiclePartStruct capstan = new VehiclePartStruct(
                EngineSetting.SHIP_PART_CAPSTAN, VehiclePartRole.CAPSTAN, EngineSetting.SHIP_TEXTURE_SPAR,
                EngineSetting.SHIP_LINK_NONE, new Vector3(middleX * scale, floor * scale, middleZ * scale),
                EngineSetting.AXIS_Y, 0f);
        capstan.addBox(minX + 3, floor, minZ + 3, minX + span - 3, floor + drum, minZ + span - 3);
        capstan.addBox(minX + 1, floor + drum, minZ + 1, minX + span - 1, floor + drum + 2, minZ + span - 1);
        capstan.addBox(middleX - bar, floor + drum + 2, middleZ - 1, middleX + bar, floor + drum + 3, middleZ + 1);
        capstan.addBox(middleX - 1, floor + drum + 2, middleZ - bar, middleX + 1, floor + drum + 3, middleZ + bar);

        parts.add(capstan);
    }

    // A blade off the stern post from the keel up the stern, no higher than a deck over the keel, hinged at the post
    private void addRudder(ShipLayoutStruct layout) {

        int center = EngineSetting.SHIP_SHEET_HALF_BREADTH;
        int post = findSternPost(layout, center);

        if (post == EngineSetting.INDEX_NOT_FOUND)
            return;

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int keel = shipwrightHullBranch.findKeel(layout, post, center);
        int top = Math.min(keel + EngineSetting.SHIP_DECK_HEIGHT,
                shipwrightHullBranch.findColumnTop(layout, post, center) + 1 + EngineSetting.SHIP_BULWARK_HEIGHT);
        int hingeX = (layout.getOriginX() + post) * octant;
        int middleZ = center * octant;
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        VehiclePartStruct rudder = new VehiclePartStruct(
                EngineSetting.SHIP_PART_RUDDER, VehiclePartRole.RUDDER, EngineSetting.SHIP_TEXTURE_HULL,
                EngineSetting.SHIP_LINK_NONE,
                new Vector3(hingeX * scale, keel * octant * scale, middleZ * scale),
                EngineSetting.AXIS_Y, 0f);
        rudder.addBox(
                hingeX - EngineSetting.SHIP_RUDDER_DEPTH * octant,
                keel * octant,
                middleZ - EngineSetting.SHIP_RUDDER_HALF_THICKNESS,
                hingeX,
                top * octant,
                middleZ + EngineSetting.SHIP_RUDDER_HALF_THICKNESS);

        layout.addPart(rudder);
    }

    // The aftmost octant along the sheet the hull reaches on the centre line within a deck of its bottom
    int findSternPost(ShipLayoutStruct layout, int center) {

        for (int x = 0; x < EngineSetting.SHIP_SHEET_LENGTH; x++)
            for (int y = 0; y < Math.min(layout.getSectionLayers(), EngineSetting.SHIP_DECK_HEIGHT); y++)
                if (layout.isVolume(x, y, center))
                    return x;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // True when every octant under a fitting's footprint is floor
    private boolean isOnFloor(ShipLayoutStruct layout, int cell, int sizeX, int sizeZ) {

        int level = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int startX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int startZ = ShipCellUtility.unpackZ(cell);

        for (int z = startZ; z < startZ + sizeZ; z++)
            for (int x = startX; x < startX + sizeX; x++)
                if (!shipwrightHullBranch.isFloor(layout.getGrid(), x, level, z)
                        || !layout.getGrid().isEmpty(x, level + 1, z))
                    return false;

        return true;
    }

    // Cargo \\

    // Every door and piece of furniture as a furnished place, every piece on open floor and every cannon on its gun
    // platform, then every place checked to fit
    void addCargo(ShipBlueprintStruct blueprint, ShipLayoutStruct layout) {

        IntArrayList doors = blueprint.getDoors();

        for (int i = 0; i < doors.size(); i++)
            addPlace(blueprint, layout, EngineSetting.SHIP_DOOR_FURNISHING, doors.getInt(i), 0);

        for (int i = 0; i < blueprint.getFurniture().size(); i++) {

            ShipFurnitureStruct piece = blueprint.getFurniture().get(i);

            if (!furnishingManager.hasFurnishing(piece.getFurnishingName())) {
                layout.reportBuildProblem(
                        EngineSetting.SHIPWRIGHT_PROBLEM_FURNISHING_UNKNOWN + piece.getFurnishingName());
                continue;
            }

            if (piece.getFurnishingName().equals(EngineSetting.SHIP_CANNON_FURNISHING)) {
                addCannon(blueprint, layout, piece.getCell(), i);
                continue;
            }

            resolveFootprint(piece.getFurnishingName(), ShipCellUtility.unpackSpin(piece.getCell()));

            if (!isOnFloor(layout, piece.getCell(), footprint[EngineSetting.AXIS_X],
                    footprint[EngineSetting.AXIS_Z])) {
                layout.reportBuildProblem(EngineSetting.SHIPWRIGHT_PROBLEM_FURNITURE_FLOOR);
                continue;
            }

            addPlace(blueprint, layout, piece.getFurnishingName(), piece.getCell(), 0);
        }

        verifyCargo(layout);
    }

    // A cannon as a furnished place standing on the bed of the gun platform it is set on, so its barrel lies in the
    // platform's port
    private void addCannon(ShipBlueprintStruct blueprint, ShipLayoutStruct layout, int cell, int furnitureIndex) {

        String problem = findCannonProblem(blueprint, cell, furnitureIndex);

        if (!problem.isEmpty()) {
            layout.reportBuildProblem(problem);
            return;
        }

        addPlace(blueprint, layout, EngineSetting.SHIP_CANNON_FURNISHING, cell,
                EngineSetting.SHIP_GUN_PLATFORM_SUB_VOXELS);
    }

    // A furnished place standing a lift in sub-voxels over its deck's floor, centred in the octants its largest item
    // takes up
    private void addPlace(
            ShipBlueprintStruct blueprint,
            ShipLayoutStruct layout,
            String furnishingName,
            int cell,
            int lift) {

        int spin = ShipCellUtility.unpackSpin(cell);
        int itemSpin = resolveItemSpin(furnishingName, spin);
        int orientation = WorldSetting.DEFAULT_BLOCK_ORIENTATION + itemSpin;
        ItemShapeStruct shape = furnishingManager.getFurnishingHandleFromFurnishingName(furnishingName)
                .getItems()[0].getShape();
        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;

        resolveFootprint(furnishingName, spin);

        int minX = (layout.getOriginX() + ShipCellUtility.unpackX(cell)) * octant;
        int minY = (ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT + 1) * octant + lift;
        int minZ = ShipCellUtility.unpackZ(cell) * octant;
        int maxX = minX + footprint[EngineSetting.AXIS_X] * octant;
        int maxY = minY + footprint[EngineSetting.AXIS_Y] * octant;
        int maxZ = minZ + footprint[EngineSetting.AXIS_Z] * octant;

        FurnishingSlotStruct slot = FurnishingArpgUtility.createSlot(
                blueprint.getDisplayName(),
                furnishingName,
                resolveCorner(shape, orientation, EngineSetting.AXIS_X, minX, maxX),
                minY - itemRotationBufferSystem.getShapeMin(shape, orientation, EngineSetting.AXIS_Y),
                resolveCorner(shape, orientation, EngineSetting.AXIS_Z, minZ, maxZ),
                itemSpin,
                1f,
                LootSetting.LOOT_TABLE_NAME_NONE,
                furnishingManager,
                lootTableManager);

        layout.addCargo(slot, minX, minY, minZ, maxX, maxY, maxZ);
    }

    // The quarter turn a furnishing's items take to face the way a cell faces: items turn the other way round from
    // the sheet's quarter turns, and a door, whose face looks along its model's breadth, a quarter turn further, so
    // a door set across a wall lies in it
    int resolveItemSpin(String furnishingName, int spin) {

        int turn = furnishingName.equals(EngineSetting.SHIP_DOOR_FURNISHING) ? EngineSetting.SHIP_DOOR_FACING_TURN : 0;

        return ShipCellUtility.toItemSpin(spin + turn);
    }

    // The corner that centres a turned shape between two bounds on one axis
    private int resolveCorner(ItemShapeStruct shape, int orientation, int axis, int min, int max) {

        int low = itemRotationBufferSystem.getShapeMin(shape, orientation, axis);
        int high = itemRotationBufferSystem.getShapeMax(shape, orientation, axis);

        return min + (max - min - (high - low + 1)) / 2 - low;
    }

    // The octants a furnishing's largest item takes up on each axis once turned, written to the footprint
    void resolveFootprint(String furnishingName, int spin) {

        int orientation = WorldSetting.DEFAULT_BLOCK_ORIENTATION + resolveItemSpin(furnishingName, spin);
        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        ItemDefinitionHandle[] items = furnishingManager.getFurnishingHandleFromFurnishingName(furnishingName)
                .getItems();

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int span = 1;

            for (int i = 0; i < items.length; i++) {

                ItemShapeStruct shape = items[i].getShape();

                span = Math.max(span, itemRotationBufferSystem.getShapeMax(shape, orientation, axis)
                        - itemRotationBufferSystem.getShapeMin(shape, orientation, axis) + 1);
            }

            footprint[axis] = (span + octant - 1) / octant;
        }
    }

    // Every item every place could be furnished with, clear of every solid sub-voxel and of every other place
    private void verifyCargo(ShipLayoutStruct layout) {

        if (layout.getCargoCount() == 0)
            return;

        SubVoxelGridStruct solidGrid = vehicleManager.buildSolidGrid(layout.getParts());

        claimedCells.clear();

        for (int slotIndex = 0; slotIndex < layout.getCargoCount(); slotIndex++) {

            FurnishingSlotStruct slot = layout.getCargoSlots().get(slotIndex);
            FurnishingHandle furnishing = furnishingManager.getFurnishingHandleFromFurnishingID(
                    slot.getFurnishingID());

            for (int i = 0; i < furnishing.getItems().length; i++)
                if (!fits(solidGrid, slot, furnishing.getItems()[i].getShape())) {
                    layout.reportBuildProblem(EngineSetting.SHIPWRIGHT_PROBLEM_CARGO_FIT + slot.getFurnishingName());
                    claimedCells.clear();
                    return;
                }

            for (int i = 0; i < furnishing.getItems().length; i++)
                claim(slot, furnishing.getItems()[i].getShape());
        }

        claimedCells.clear();
    }

    private boolean fits(SubVoxelGridStruct solidGrid, FurnishingSlotStruct slot, ItemShapeStruct shape) {

        for (int i = 0; i < shape.getCellCount(); i++) {

            int x = resolveCell(slot, shape, i, EngineSetting.AXIS_X);
            int y = resolveCell(slot, shape, i, EngineSetting.AXIS_Y);
            int z = resolveCell(slot, shape, i, EngineSetting.AXIS_Z);

            if (x < 0 || y < 0 || z < 0 || solidGrid.isFilled(x, y, z)
                    || claimedCells.contains(Coordinate3Long.pack(x, y, z)))
                return false;
        }

        return true;
    }

    private void claim(FurnishingSlotStruct slot, ItemShapeStruct shape) {

        for (int i = 0; i < shape.getCellCount(); i++)
            claimedCells.add(Coordinate3Long.pack(
                    resolveCell(slot, shape, i, EngineSetting.AXIS_X),
                    resolveCell(slot, shape, i, EngineSetting.AXIS_Y),
                    resolveCell(slot, shape, i, EngineSetting.AXIS_Z)));
    }

    // One axis of the model sub-voxel a shape's cell fills at a place, turned as the place is turned
    private int resolveCell(FurnishingSlotStruct slot, ItemShapeStruct shape, int cellIndex, int axis) {

        int corner = axis == EngineSetting.AXIS_X ? slot.getCornerX()
                : axis == EngineSetting.AXIS_Y ? slot.getCornerY() : slot.getCornerZ();

        return corner + itemRotationBufferSystem.rotateCell(
                slot.getOrientation(),
                axis,
                shape.getOffsetX() + shape.getCellX(cellIndex),
                shape.getOffsetY() + shape.getCellY(cellIndex),
                shape.getOffsetZ() + shape.getCellZ(cellIndex));
    }

    // Accessible \\

    // The octants along x, up y and across z the footprint last resolved spans
    int getFootprint(int axis) {
        return footprint[axis];
    }
}
