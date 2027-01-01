package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import java.util.Arrays;

import application.bootstrap.furnishingpipeline.FurnishingSetting;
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
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipFurnitureStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOctantGridStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPiece;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.shipwrightpipeline.util.ShipRopeUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipwrightFittingBranch extends BranchPackage {

    /*
     * Fits a blueprint out. The rudder hangs off the stern post from the keel up the stern, hinged at the post. The
     * helm is a wheel turning across the length on a two-posted stand at its place, and the capstan a drum, cap and
     * bars at its place, both standing on their deck's floor. A door is cut as a tunnel through the wall, bulwark or
     * planking found across the side from where it was set down, full height, and lowers the sill the sea comes aboard
     * over where it opens the side; a window at chest height turns that wall into watertight panes of glass that reach
     * out to the walls and panes beside them, and one the sea reaches is framed in iron as a porthole once the ship is
     * floated. Every roof is shingles resting on its floor, low on every side where it meets open air and stepping up
     * to a half wall's top where it lies farthest in. Every gun platform is a low bed laid on open floor facing the
     * side, part of the ship, and cuts a lidded port of its own through the planking right before it at the height a
     * cannon's barrel stands on it, never over a bulwark and never touching another platform's port; a cannon stands
     * only on a platform, set down where the platform is and facing its way, so its barrel lies in the port. Every
     * hatch lid and port lid is a framed panel battened on its inner face: a hatch lid lies flush in its hatchway,
     * slats with gaps between them, and swings up about its longer side; a port lid closes the port from outside, one
     * board set in from its frame, and swings out and up about its top edge; both open and shut with Activate. A grate
     * is laid the same way, fixed, its slats thin and far apart to see through; a glass floor is panes of glass between
     * iron bars. Every boarding ladder is rope and rungs hung clear of the side from the keel to past the deck's edge,
     * a step bridging it to the deck. Doors and furniture are cargo, real items drawn from furnishing tables to be
     * taken up, set down and used like any other: each is turned the way it faces, sized to the octants its largest
     * item takes up and centred in them, standing on open floor. Once every part is built, every item each place could
     * be furnished with must fit clear of every solid sub-voxel and of every other place, exactly as a vehicle stows
     * its cargo, so a ship that compiles always furnishes.
     */

    // Internal
    private ShipwrightHullBranch shipwrightHullBranch;
    private ShipwrightDriveBranch shipwrightDriveBranch;
    private ShipwrightSpaceBranch shipwrightSpaceBranch;
    private FurnishingManager furnishingManager;
    private LootTableManager lootTableManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private VehicleManager vehicleManager;

    // Scratch
    private int[] footprint;
    private int[] panelMin;
    private int[] panelMax;
    private int[] boxMin;
    private int[] boxMax;
    private int[] tunnelBox;
    private int[] roofTops;
    private int[] roofRegions;
    private IntArrayList roofMembers;
    private IntArrayList roofFront;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.footprint = new int[EngineSetting.AXIS_COUNT];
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
        this.shipwrightSpaceBranch = get(ShipwrightSpaceBranch.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.vehicleManager = get(VehicleManager.class);
    }

    // Openings \\

    void cutOpenings(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList doors = shipBlueprintStruct.getDoors();
        IntArrayList windows = shipBlueprintStruct.getWindows();

        for (int i = 0; i < doors.size(); i++) {

            int cell = doors.getInt(i);

            resolveFootprint(ShipwrightSetting.SHIP_DOOR_FURNISHING, ShipCellUtility.unpackSpin(cell));
            cutOpening(shipLayoutStruct, cell, 1, footprint[EngineSetting.AXIS_Y], footprint[EngineSetting.AXIS_X],
                    footprint[EngineSetting.AXIS_Z]);
        }

        for (int i = 0; i < windows.size(); i++)
            glazeWindow(shipLayoutStruct, windows.getInt(i));

        cutPorts(shipBlueprintStruct, shipLayoutStruct);
    }

    private void cutOpening(ShipLayoutStruct shipLayoutStruct, int cell, int sill, int height, int sizeX, int sizeZ) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int deck = ShipCellUtility.unpackLevel(cell);
        int floor = deck * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int spin = ShipCellUtility.unpackSpin(cell);
        int startX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int startZ = resolveOpeningZ(shipLayoutStruct, deck, ShipCellUtility.unpackX(cell),
                ShipCellUtility.unpackZ(cell), sill);

        if (startZ == EngineSetting.INDEX_NOT_FOUND) {
            shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_OPENING_WALL);
            return;
        }

        ShipPiece wall = shipOctantGridStruct.get(startX, floor + sill, startZ);

        for (int y = floor + sill; y < floor + sill + height; y++)
            for (int z = startZ; z < startZ + sizeZ; z++)
                for (int x = startX; x < startX + sizeX; x++)
                    if (shipwrightHullBranch.isFloor(shipOctantGridStruct, x, y, z)) {
                        shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_OPENING_HEIGHT);
                        return;
                    }

        boolean alongX = ShipCellUtility.stepX(spin) != 0;
        int outboard = resolveOutboard(shipLayoutStruct, startX, floor + sill, startZ, alongX ? 1 : 0, alongX ? 0 : 1);

        cutTunnel(shipLayoutStruct, startX, floor + sill, startZ, startX + sizeX, floor + sill + height, startZ + sizeZ,
                alongX ? outboard : 0, alongX ? 0 : outboard, wall, true);
    }

    private void glazeWindow(ShipLayoutStruct shipLayoutStruct, int cell) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int sill = floor + ShipwrightSetting.SHIP_WINDOW_SILL;
        int gridX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int boxZ = EngineSetting.INDEX_NOT_FOUND;

        for (int y = sill; y < sill + ShipwrightSetting.SHIP_WINDOW_HEIGHT; y++) {

            int wallZ = resolveWallZ(shipOctantGridStruct, gridX, y, z);

            if (wallZ == EngineSetting.INDEX_NOT_FOUND)
                continue;

            if (shipwrightHullBranch.isFloor(shipOctantGridStruct, gridX, y, wallZ)) {
                shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_OPENING_HEIGHT);
                return;
            }

            shipOctantGridStruct.set(gridX, y, wallZ, ShipPiece.PANES);

            if (boxZ == EngineSetting.INDEX_NOT_FOUND)
                boxZ = wallZ;
        }

        if (boxZ == EngineSetting.INDEX_NOT_FOUND) {
            shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_OPENING_WALL);
            return;
        }

        shipLayoutStruct.addPane(gridX, sill, boxZ, gridX + 1, sill + ShipwrightSetting.SHIP_WINDOW_HEIGHT, boxZ + 1,
                ShipCellUtility.unpackSpin(cell));
    }

    int resolveOpeningZ(ShipLayoutStruct shipLayoutStruct, int deck, int x, int z, int sill) {
        return resolveWallZ(shipLayoutStruct.getGrid(), shipLayoutStruct.getOriginX() + x,
                deck * ShipwrightSetting.SHIP_DECK_HEIGHT + sill, z);
    }

    private int resolveWallZ(ShipOctantGridStruct shipOctantGridStruct, int gridX, int y, int z) {

        int outboard = z >= ShipwrightSetting.SHIP_SHEET_HALF_BREADTH ? 1 : -1;

        for (int reach = 0; reach <= ShipwrightSetting.SHIP_OPENING_REACH; reach++)
            if (isCuttable(shipOctantGridStruct.get(gridX, y, z + outboard * reach)))
                return z + outboard * reach;

        for (int reach = 1; reach <= ShipwrightSetting.SHIP_OPENING_REACH; reach++)
            if (isCuttable(shipOctantGridStruct.get(gridX, y, z - outboard * reach)))
                return z - outboard * reach;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private static boolean isCuttable(ShipPiece piece) {
        return piece != null && piece.isCuttable();
    }

    private void cutTunnel(
            ShipLayoutStruct shipLayoutStruct,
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

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int ahead = 0;
        int behind = 0;

        for (int y = minY; y < maxY; y++)
            for (int z = minZ; z < maxZ; z++)
                for (int x = minX; x < maxX; x++) {
                    ahead = Math.max(ahead, resolveTunnelReach(shipLayoutStruct, x, y, z, outX, outZ, wall, true));
                    behind = Math.max(behind, resolveTunnelReach(shipLayoutStruct, x, y, z, -outX, -outZ, wall, false));
                }

        int lowX = Math.min(minX - outX * behind, minX + outX * ahead);
        int lowZ = Math.min(minZ - outZ * behind, minZ + outZ * ahead);
        int highX = Math.max(maxX - outX * behind, maxX + outX * ahead);
        int highZ = Math.max(maxZ - outZ * behind, maxZ + outZ * ahead);

        for (int y = minY; y < maxY; y++)
            for (int z = lowZ; z < highZ; z++)
                for (int x = lowX; x < highX; x++) {

                    ShipPiece piece = shipOctantGridStruct.get(x, y, z);

                    if (!isTunnelWall(piece, wall))
                        continue;

                    if (open && piece != ShipPiece.WALLS)
                        shipLayoutStruct.lowerOpeningSill(y * GeometrySetting.SUB_BLOCK_SIZE);

                    shipOctantGridStruct.clear(x, y, z);
                }

        frameTunnel(shipLayoutStruct, lowX, minY, lowZ, highX, maxY, highZ, outX, outZ, wall);

        tunnelBox[EngineSetting.BOX_MIN_X] = lowX;
        tunnelBox[EngineSetting.BOX_MIN_Y] = minY;
        tunnelBox[EngineSetting.BOX_MIN_Z] = lowZ;
        tunnelBox[EngineSetting.BOX_MAX_X] = highX;
        tunnelBox[EngineSetting.BOX_MAX_Y] = maxY;
        tunnelBox[EngineSetting.BOX_MAX_Z] = highZ;
    }

    private int resolveOutboard(ShipLayoutStruct shipLayoutStruct, int gridX, int y, int z, int stepX, int stepZ) {

        int x = gridX - shipLayoutStruct.getOriginX();

        if (!shipLayoutStruct.isVolume(x + stepX, y, z + stepZ))
            return 1;

        if (!shipLayoutStruct.isVolume(x - stepX, y, z - stepZ))
            return -1;

        return stepZ != 0 && z < ShipwrightSetting.SHIP_SHEET_HALF_BREADTH ? -1 : 1;
    }

    private int resolveTunnelReach(
            ShipLayoutStruct shipLayoutStruct,
            int x,
            int y,
            int z,
            int stepX,
            int stepZ,
            ShipPiece wall,
            boolean outboard) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        boolean side = wall != ShipPiece.WALLS && outboard;
        int reach = 0;

        for (int step = 1; step <= ShipwrightSetting.SHIP_OPENING_REACH; step++) {

            int atX = x + stepX * step;
            int atZ = z + stepZ * step;
            ShipPiece piece = shipOctantGridStruct.get(atX, y, atZ);

            if (isTunnelWall(piece, wall)) {
                reach = step;
                continue;
            }

            if (piece != null || !side || !shipLayoutStruct.isVolume(atX - shipLayoutStruct.getOriginX(), y, atZ))
                break;
        }

        return reach;
    }

    private void frameTunnel(
            ShipLayoutStruct shipLayoutStruct,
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

                if (isFramed(shipLayoutStruct.getGrid(), across, y, depthLow - 1, depthHigh + 1, acrossX))
                    continue;

                frameColumn(shipLayoutStruct, across, y, depthLow, depthHigh, stepX + stepZ, acrossX, wall);
            }
    }

    private static boolean isFramed(
            ShipOctantGridStruct shipOctantGridStruct,
            int across,
            int y,
            int depthLow,
            int depthHigh,
            int acrossX) {

        for (int depth = depthLow; depth < depthHigh; depth++)
            if (!shipOctantGridStruct.isEmpty(acrossX * across + (1 - acrossX) * depth, y,
                    acrossX * depth + (1 - acrossX) * across))
                return true;

        return false;
    }

    private static void frameColumn(
            ShipLayoutStruct shipLayoutStruct,
            int across,
            int y,
            int depthLow,
            int depthHigh,
            int outboard,
            int acrossX,
            ShipPiece wall) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int outer = outboard > 0 ? depthHigh - 1 : depthLow;
        int seat = outer;

        for (int depth = outer; depth >= depthLow && depth < depthHigh; depth -= outboard)
            if (shipLayoutStruct.isVolume(acrossX * across + (1 - acrossX) * depth - shipLayoutStruct.getOriginX(), y,
                    acrossX * depth + (1 - acrossX) * across)) {
                seat = depth;
                break;
            }

        int x = acrossX * across + (1 - acrossX) * seat;
        int z = acrossX * seat + (1 - acrossX) * across;

        if (shipOctantGridStruct.contains(x, y, z))
            shipOctantGridStruct.set(x, y, z, wall);
    }

    private static boolean isTunnelWall(ShipPiece piece, ShipPiece wall) {
        return piece == wall || wall != ShipPiece.WALLS && (piece == ShipPiece.HULL || piece == ShipPiece.BULWARK);
    }

    private void cutPorts(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList platforms = shipBlueprintStruct.getGunPlatforms();

        for (int i = 0; i < platforms.size(); i++)
            cutPort(shipLayoutStruct, platforms.getInt(i));
    }

    private void cutPort(ShipLayoutStruct shipLayoutStruct, int cell) {

        String problem = findPlatformProblem(shipLayoutStruct, cell);

        if (!problem.isEmpty()) {
            shipLayoutStruct.reportBuildProblem(problem);
            return;
        }

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int spin = ShipCellUtility.unpackSpin(cell);
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int sill = floor + ShipwrightSetting.SHIP_GUN_PORT_SILL;
        int startX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int startZ = ShipCellUtility.unpackZ(cell);
        int sizeX = footprint[EngineSetting.AXIS_X];
        int sizeZ = footprint[EngineSetting.AXIS_Z];
        int span = ShipCellUtility.stepX(spin) != 0 ? sizeZ : sizeX;

        for (int z = startZ; z < startZ + sizeZ; z++)
            for (int x = startX; x < startX + sizeX; x++)
                shipOctantGridStruct.set(x, floor + 1, z, ShipPiece.PLATFORMS);

        cutTunnel(
                shipLayoutStruct,
                resolveMuzzleX(startX, sizeX, spin, 0),
                sill,
                resolveMuzzleZ(startZ, sizeZ, spin, 0),
                resolveMuzzleX(startX, sizeX, spin, span - 1) + 1,
                sill + ShipwrightSetting.SHIP_GUN_PORT_HEIGHT,
                resolveMuzzleZ(startZ, sizeZ, spin, span - 1) + 1,
                ShipCellUtility.stepX(spin),
                ShipCellUtility.stepZ(spin),
                ShipPiece.HULL,
                true);
        shipLayoutStruct.addPort(
                tunnelBox[EngineSetting.BOX_MIN_X], tunnelBox[EngineSetting.BOX_MIN_Y],
                tunnelBox[EngineSetting.BOX_MIN_Z], tunnelBox[EngineSetting.BOX_MAX_X],
                tunnelBox[EngineSetting.BOX_MAX_Y], tunnelBox[EngineSetting.BOX_MAX_Z], spin);
    }

    String findPlatformProblem(ShipLayoutStruct shipLayoutStruct, int cell) {

        if (!furnishingManager.hasFurnishing(ShipwrightSetting.SHIP_CANNON_FURNISHING))
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_FURNISHING_UNKNOWN + ShipwrightSetting.SHIP_CANNON_FURNISHING;

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int spin = ShipCellUtility.unpackSpin(cell);
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int sill = floor + ShipwrightSetting.SHIP_GUN_PORT_SILL;
        int startX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int startZ = ShipCellUtility.unpackZ(cell);

        resolveFootprint(ShipwrightSetting.SHIP_CANNON_FURNISHING, spin);

        int sizeX = footprint[EngineSetting.AXIS_X];
        int sizeZ = footprint[EngineSetting.AXIS_Z];
        int span = ShipCellUtility.stepX(spin) != 0 ? sizeZ : sizeX;

        if (!shipwrightHullBranch.isOpenFloor(shipOctantGridStruct, startX, floor, startZ, sizeX, sizeZ))
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_PLATFORM_FLOOR;

        if (touchesPort(shipLayoutStruct, resolveMuzzleX(startX, sizeX, spin, 0), sill,
                resolveMuzzleZ(startZ, sizeZ, spin, 0),
                resolveMuzzleX(startX, sizeX, spin, span - 1) + 1, resolveMuzzleZ(startZ, sizeZ, spin, span - 1) + 1))
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_PLATFORM_SHARED;

        for (int along = 0; along < span; along++)
            for (int y = sill; y < sill + ShipwrightSetting.SHIP_GUN_PORT_HEIGHT; y++)
                for (int reach = 0; reach <= ShipwrightSetting.SHIP_OPENING_REACH; reach++) {

                    ShipPiece side = shipOctantGridStruct.get(
                            resolveMuzzleX(startX, sizeX, spin, along) + ShipCellUtility.stepX(spin) * reach, y,
                            resolveMuzzleZ(startZ, sizeZ, spin, along) + ShipCellUtility.stepZ(spin) * reach);

                    if (side == ShipPiece.HULL)
                        return ShipwrightSetting.SHIP_PROBLEM_NONE;

                    if (side != null && side != ShipPiece.BULWARK)
                        break;
                }

        return ShipwrightSetting.SHIPWRIGHT_PROBLEM_PLATFORM_PORT;
    }

    String findCannonProblem(ShipBlueprintStruct shipBlueprintStruct, int cell, int furnitureIndex) {

        if (!shipBlueprintStruct.getGunPlatforms().contains(cell))
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_CANNON_PLATFORM;

        for (int i = 0; i < shipBlueprintStruct.getFurniture().size(); i++) {

            ShipFurnitureStruct pieceShipFurnitureStruct = shipBlueprintStruct.getFurniture().get(i);

            if (i != furnitureIndex && pieceShipFurnitureStruct.getCell() == cell
                    && pieceShipFurnitureStruct.getFurnishingName().equals(ShipwrightSetting.SHIP_CANNON_FURNISHING))
                return ShipwrightSetting.SHIPWRIGHT_PROBLEM_CANNON_MOUNTED;
        }

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private boolean touchesPort(ShipLayoutStruct shipLayoutStruct, int minX, int minY, int minZ, int maxX, int maxZ) {

        IntArrayList boxes = shipLayoutStruct.getPortBoxes();

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++)
            if (ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Y) == minY
                    && minX <= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_X)
                    && maxX >= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_X)
                    && minZ <= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Z)
                    && maxZ >= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Z))
                return true;

        return false;
    }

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

    int resolveOpeningSpin(ShipLayoutStruct shipLayoutStruct, int deck, int x, int z, int sill, int spin) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int wallZ = resolveOpeningZ(shipLayoutStruct, deck, x, z, sill);

        if (wallZ != EngineSetting.INDEX_NOT_FOUND)
            z = wallZ;

        int gridX = shipLayoutStruct.getOriginX() + x;
        int y = deck * ShipwrightSetting.SHIP_DECK_HEIGHT + sill;
        ShipPiece wall = shipOctantGridStruct.get(gridX, y, z);
        boolean runsAlong = shipOctantGridStruct.get(gridX - 1, y, z) == wall
                || shipOctantGridStruct.get(gridX + 1, y, z) == wall;
        boolean runsAcross = shipOctantGridStruct.get(gridX, y, z - 1) == wall
                || shipOctantGridStruct.get(gridX, y, z + 1) == wall;

        if (runsAcross && !runsAlong)
            return ShipCellUtility.stepX(spin) != 0 ? spin : 0;

        if (ShipCellUtility.stepZ(spin) != 0)
            return spin;

        return z >= ShipwrightSetting.SHIP_SHEET_HALF_BREADTH ? 1 : WorldSetting.ENCODED_FACE_SPIN_COUNT - 1;
    }

    boolean isOpeningWall(ShipLayoutStruct shipLayoutStruct, int deck, int x, int z, int sill) {
        return resolveOpeningZ(shipLayoutStruct, deck, x, z, sill) != EngineSetting.INDEX_NOT_FOUND;
    }

    // Fittings \\

    void addFittings(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        if (shipBlueprintStruct.hasHelm())
            addHelm(shipLayoutStruct, shipBlueprintStruct.getHelm());

        if (shipBlueprintStruct.hasConsole())
            shipwrightDriveBranch.addConsole(shipLayoutStruct, shipBlueprintStruct.getConsole());

        if (shipBlueprintStruct.hasCapstan())
            addCapstan(shipLayoutStruct, shipBlueprintStruct.getCapstan());

        shipwrightDriveBranch.addMachines(shipBlueprintStruct, shipLayoutStruct);

        if (!shipLayoutStruct.isFlying() || !shipBlueprintStruct.getMasts().isEmpty())
            addRudder(shipLayoutStruct);

        if (!shipLayoutStruct.isFlying() || shipBlueprintStruct.hasCapstan())
            addAnchors(shipLayoutStruct);

        shipwrightSpaceBranch.addRamps(shipLayoutStruct);
        addHatchLids(shipLayoutStruct);
        addRoofs(shipLayoutStruct);
        addGrates(shipLayoutStruct);
        addGlassFloors(shipLayoutStruct);
        addPortLids(shipLayoutStruct);
        addLadders(shipLayoutStruct);
        addBoardingLadders(shipLayoutStruct);
        addHullLadders(shipLayoutStruct);
    }

    // Lids \\

    void addHatchLids(ShipLayoutStruct shipLayoutStruct) {

        IntArrayList boxes = shipLayoutStruct.getHatchBoxes();
        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        float angle = (float) Math.toRadians(ShipwrightSetting.SHIP_HATCH_OPEN_DEGREES);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            int hinge = resolveHingeSpin(boxes, i);
            boolean acrossX = ShipCellUtility.stepX(hinge) != 0;
            int top = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Y) * octant;

            readFittingBox(boxes, i);
            panelMin[EngineSetting.AXIS_Y] = top - ShipwrightSetting.SHIP_LID_THICKNESS_SUB_VOXELS;
            panelMax[EngineSetting.AXIS_Y] = top;

            VehiclePartStruct lidVehiclePartStruct = createLid(ShipwrightSetting.SHIP_PART_HATCH + (i + 1),
                    ShipwrightSetting.SHIP_TEXTURE_DECK,
                    hinge, top, acrossX ? EngineSetting.AXIS_Z : EngineSetting.AXIS_X,
                    ShipwrightSetting.SHIP_HINGE_SWING_SIGNS[hinge] * angle);

            addPanel(lidVehiclePartStruct, EngineSetting.AXIS_Y, true,
                    acrossX ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z,
                    ShipwrightSetting.SHIP_LID_SLAT_SUB_VOXELS, ShipwrightSetting.SHIP_LID_GAP_SUB_VOXELS);
            shipLayoutStruct.addPart(lidVehiclePartStruct);
        }
    }

    void addGrates(ShipLayoutStruct shipLayoutStruct) {

        IntArrayList boxes = shipLayoutStruct.getGrateBoxes();

        if (ShipLayoutStruct.countFittings(boxes) == 0)
            return;

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        VehiclePartStruct grateVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_GRATE, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_DECK,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            boolean acrossX = ShipCellUtility.stepX(resolveHingeSpin(boxes, i)) != 0;
            int top = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Y) * octant;

            readFittingBox(boxes, i);
            panelMin[EngineSetting.AXIS_Y] = top - ShipwrightSetting.SHIP_LID_THICKNESS_SUB_VOXELS;
            panelMax[EngineSetting.AXIS_Y] = top;
            addPanel(grateVehiclePartStruct, EngineSetting.AXIS_Y, true,
                    acrossX ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z,
                    ShipwrightSetting.SHIP_GRATE_SLAT_SUB_VOXELS, ShipwrightSetting.SHIP_GRATE_GAP_SUB_VOXELS);
        }

        shipLayoutStruct.addPart(grateVehiclePartStruct);
    }

    void addGlassFloors(ShipLayoutStruct shipLayoutStruct) {

        IntArrayList boxes = shipLayoutStruct.getGlassFloorBoxes();

        if (ShipLayoutStruct.countFittings(boxes) == 0)
            return;

        int bar = ShipwrightSetting.SHIP_GLASS_FLOOR_BAR_SUB_VOXELS;
        int pitch = ShipwrightSetting.SHIP_GLASS_FLOOR_PANE_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        VehiclePartStruct glassVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_GLASS_FLOOR, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_GLASS,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct frameVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_GLASS_FLOOR_FRAME, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_IRON,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            readFittingBox(boxes, i);
            panelMin[EngineSetting.AXIS_Y] = panelMax[EngineSetting.AXIS_Y]
                    - ShipwrightSetting.SHIP_LID_THICKNESS_SUB_VOXELS;

            int minX = panelMin[EngineSetting.AXIS_X];
            int minZ = panelMin[EngineSetting.AXIS_Z];
            int maxX = panelMax[EngineSetting.AXIS_X];
            int maxZ = panelMax[EngineSetting.AXIS_Z];
            int bottom = panelMin[EngineSetting.AXIS_Y];
            int top = panelMax[EngineSetting.AXIS_Y];

            glassVehiclePartStruct.addBox(minX, bottom, minZ, maxX, top - ShipwrightSetting.SHIP_LID_RECESS_SUB_VOXELS,
                    maxZ);
            addPanelBox(frameVehiclePartStruct, EngineSetting.AXIS_X, minX, minX + bar, EngineSetting.AXIS_Z, 0, 0);
            addPanelBox(frameVehiclePartStruct, EngineSetting.AXIS_X, maxX - bar, maxX, EngineSetting.AXIS_Z, 0, 0);
            addPanelBox(frameVehiclePartStruct, EngineSetting.AXIS_Z, minZ, minZ + bar, EngineSetting.AXIS_X, bar, bar);
            addPanelBox(frameVehiclePartStruct, EngineSetting.AXIS_Z, maxZ - bar, maxZ, EngineSetting.AXIS_X, bar, bar);

            for (int x = minX + pitch; x < maxX - bar; x += pitch)
                addPanelBox(frameVehiclePartStruct, EngineSetting.AXIS_X, x - bar / EngineSetting.HALVES_PER_WHOLE,
                        x + bar / EngineSetting.HALVES_PER_WHOLE, EngineSetting.AXIS_Z, bar, bar);

            for (int z = minZ + pitch; z < maxZ - bar; z += pitch)
                addPanelBox(frameVehiclePartStruct, EngineSetting.AXIS_Z, z - bar / EngineSetting.HALVES_PER_WHOLE,
                        z + bar / EngineSetting.HALVES_PER_WHOLE, EngineSetting.AXIS_X, bar, bar);
        }

        shipLayoutStruct.addPart(glassVehiclePartStruct);
        shipLayoutStruct.addPart(frameVehiclePartStruct);
    }

    int resolveHingeSpin(IntArrayList boxes, int fittingIndex) {

        int spin = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, ShipwrightSetting.SHIP_FITTING_SPIN);
        int sizeX = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MAX_X)
                - ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_X);
        int sizeZ = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MAX_Z)
                - ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_Z);

        if (sizeX > sizeZ && ShipCellUtility.stepX(spin) != 0)
            return ShipwrightSetting.SHIP_HINGE_LONG_SIDE_SPINS[spin];

        if (sizeZ > sizeX && ShipCellUtility.stepZ(spin) != 0)
            return ShipwrightSetting.SHIP_HINGE_LONG_SIDE_SPINS[spin];

        return spin;
    }

    void addPortLids(ShipLayoutStruct shipLayoutStruct) {

        IntArrayList boxes = shipLayoutStruct.getPortBoxes();
        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int thickness = ShipwrightSetting.SHIP_LID_THICKNESS_SUB_VOXELS;
        float angle = (float) Math.toRadians(ShipwrightSetting.SHIP_PORT_OPEN_DEGREES);
        VehiclePartStruct liningsVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_PORT_LININGS, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_WALL,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            int spin = ShipLayoutStruct.getFittingBound(boxes, i, ShipwrightSetting.SHIP_FITTING_SPIN);
            boolean alongX = ShipCellUtility.stepX(spin) != 0;
            boolean outward = ShipCellUtility.stepX(spin) > 0 || ShipCellUtility.stepZ(spin) > 0;
            int normal = alongX ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;
            int top = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Y) * octant;

            readFittingBox(boxes, i);
            addPortLining(liningsVehiclePartStruct, normal, outward);

            if (outward)
                panelMin[normal] = panelMax[normal] - thickness;
            else
                panelMax[normal] = panelMin[normal] + thickness;

            VehiclePartStruct lidVehiclePartStruct = createLid(ShipwrightSetting.SHIP_PART_PORT_LID + (i + 1),
                    ShipwrightSetting.SHIP_TEXTURE_WALL, spin, top,
                    alongX ? EngineSetting.AXIS_Z : EngineSetting.AXIS_X,
                    (spin == 0 || spin == WorldSetting.ENCODED_FACE_SPIN_COUNT - 1 ? 1f : -1f) * angle);

            addPanel(lidVehiclePartStruct, normal, outward, EngineSetting.AXIS_Y, 0, 0);
            shipLayoutStruct.addPart(lidVehiclePartStruct);
        }

        if (!liningsVehiclePartStruct.isEmpty())
            shipLayoutStruct.addPart(liningsVehiclePartStruct);
    }

    private void addPortLining(VehiclePartStruct liningsVehiclePartStruct, int normal, boolean outerPositive) {

        int across = EngineSetting.AXIS_INDEX_SUM - normal - EngineSetting.AXIS_Y;
        int skin = ShipwrightSetting.SHIP_PORT_LINING_SUB_VOXELS;

        for (int face = 0; face < ShipwrightSetting.SHIP_PORT_LINING_FACES; face++) {

            int axis = face < ShipwrightSetting.SHIP_PORT_LINING_LEVEL_FACES ? EngineSetting.AXIS_Y : across;

            resetPanelBox();

            if (outerPositive)
                boxMax[normal] -= ShipwrightSetting.SHIP_LID_THICKNESS_SUB_VOXELS;
            else
                boxMin[normal] += ShipwrightSetting.SHIP_LID_THICKNESS_SUB_VOXELS;

            if ((face & 1) == 0)
                boxMax[axis] = boxMin[axis] + skin;
            else
                boxMin[axis] = boxMax[axis] - skin;

            liningsVehiclePartStruct.addBox(boxMin[EngineSetting.AXIS_X], boxMin[EngineSetting.AXIS_Y],
                    boxMin[EngineSetting.AXIS_Z], boxMax[EngineSetting.AXIS_X], boxMax[EngineSetting.AXIS_Y],
                    boxMax[EngineSetting.AXIS_Z]);
        }
    }

    private void readFittingBox(IntArrayList boxes, int fittingIndex) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {
            panelMin[axis] = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_X + axis)
                    * octant;
            panelMax[axis] = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MAX_X + axis)
                    * octant;
        }
    }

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
                        : (panelMin[EngineSetting.AXIS_X] + panelMax[EngineSetting.AXIS_X]) * EngineSetting.HALF;
        float hingeZ = stepZ > 0 ? panelMax[EngineSetting.AXIS_Z]
                : stepZ < 0 ? panelMin[EngineSetting.AXIS_Z]
                        : (panelMin[EngineSetting.AXIS_Z] + panelMax[EngineSetting.AXIS_Z]) * EngineSetting.HALF;

        return new VehiclePartStruct(
                partName, VehiclePartRole.DOOR, textureName, VehicleSetting.VEHICLE_LINK_NONE,
                new Vector3(hingeX * scale, hingeY * scale, hingeZ * scale), axis, openAngle);
    }

    private void addPanel(
            VehiclePartStruct vehiclePartStruct,
            int normal,
            boolean outerPositive,
            int runAxis,
            int slat,
            int gap) {

        int across = EngineSetting.AXIS_INDEX_SUM - normal - runAxis;
        int frame = ShipwrightSetting.SHIP_LID_FRAME_SUB_VOXELS;
        int recess = ShipwrightSetting.SHIP_LID_RECESS_SUB_VOXELS;
        int batten = ShipwrightSetting.SHIP_LID_BATTEN_SUB_VOXELS;
        int pitch = slat > 0 ? slat + gap : panelMax[across] - panelMin[across];
        int runLength = panelMax[runAxis] - panelMin[runAxis];

        addPanelBox(vehiclePartStruct, across, panelMin[across], panelMin[across] + frame, normal, 0, 0);
        addPanelBox(vehiclePartStruct, across, panelMax[across] - frame, panelMax[across], normal, 0, 0);
        addPanelBox(vehiclePartStruct, runAxis, panelMin[runAxis], panelMin[runAxis] + frame, across, frame, frame);
        addPanelBox(vehiclePartStruct, runAxis, panelMax[runAxis] - frame, panelMax[runAxis], across, frame, frame);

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

            vehiclePartStruct.addBox(boxMin[EngineSetting.AXIS_X], boxMin[EngineSetting.AXIS_Y],
                    boxMin[EngineSetting.AXIS_Z], boxMax[EngineSetting.AXIS_X], boxMax[EngineSetting.AXIS_Y],
                    boxMax[EngineSetting.AXIS_Z]);
        }

        for (int quarter = 1; quarter < ShipwrightSetting.SHIP_LID_BATTEN_COUNT * EngineSetting.HALVES_PER_WHOLE;
                quarter += EngineSetting.HALVES_PER_WHOLE) {

            int middle = panelMin[runAxis]
                    + runLength * quarter / (ShipwrightSetting.SHIP_LID_BATTEN_COUNT * EngineSetting.HALVES_PER_WHOLE);

            resetPanelBox();
            boxMin[runAxis] = middle - batten / EngineSetting.HALVES_PER_WHOLE;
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

            vehiclePartStruct.addBox(boxMin[EngineSetting.AXIS_X], boxMin[EngineSetting.AXIS_Y],
                    boxMin[EngineSetting.AXIS_Z], boxMax[EngineSetting.AXIS_X], boxMax[EngineSetting.AXIS_Y],
                    boxMax[EngineSetting.AXIS_Z]);
        }
    }

    private void addPanelBox(VehiclePartStruct vehiclePartStruct, int axis, int min, int max, int trimAxis, int trimMin,
            int trimMax) {

        resetPanelBox();
        boxMin[axis] = min;
        boxMax[axis] = max;
        boxMin[trimAxis] += trimMin;
        boxMax[trimAxis] -= trimMax;

        vehiclePartStruct.addBox(boxMin[EngineSetting.AXIS_X], boxMin[EngineSetting.AXIS_Y],
                boxMin[EngineSetting.AXIS_Z], boxMax[EngineSetting.AXIS_X], boxMax[EngineSetting.AXIS_Y],
                boxMax[EngineSetting.AXIS_Z]);
    }

    private void resetPanelBox() {

        System.arraycopy(panelMin, 0, boxMin, 0, EngineSetting.AXIS_COUNT);
        System.arraycopy(panelMax, 0, boxMax, 0, EngineSetting.AXIS_COUNT);
    }

    // Ladders \\

    void addLadders(ShipLayoutStruct shipLayoutStruct) {

        IntArrayList boxes = shipLayoutStruct.getLadderBoxes();

        if (ShipLayoutStruct.countFittings(boxes) == 0)
            return;

        VehiclePartStruct laddersVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_LADDERS, VehiclePartRole.LADDER, ShipwrightSetting.SHIP_TEXTURE_RUNGS,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct railsVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_LADDER_RAILS, VehiclePartRole.LADDER, ShipwrightSetting.SHIP_TEXTURE_SPAR,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++)
            addLadder(boxes, i, laddersVehiclePartStruct, railsVehiclePartStruct);

        shipLayoutStruct.addPart(railsVehiclePartStruct);
        shipLayoutStruct.addPart(laddersVehiclePartStruct);
    }

    void addLadder(
            IntArrayList boxes,
            int ladderIndex,
            VehiclePartStruct laddersVehiclePartStruct,
            VehiclePartStruct railsVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int rail = ShipwrightSetting.SHIP_LADDER_RAIL_SUB_VOXELS;
        int inset = ShipwrightSetting.SHIP_LADDER_INSET_SUB_VOXELS;
        int spin = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, ShipwrightSetting.SHIP_FITTING_SPIN);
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

            railsVehiclePartStruct.addBox(back, minY, minZ, back + rail, maxY, minZ + rail);
            railsVehiclePartStruct.addBox(back, minY, maxZ - rail, back + rail, maxY, maxZ);
            laddersVehiclePartStruct.addQuad(
                    stepX > 0 ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_X : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_X,
                    face, minY, maxZ, face, minY, minZ, face, maxY, minZ, face, maxY, maxZ);
            return;
        }

        int face = stepZ > 0 ? maxZ - inset : minZ + inset;
        int back = stepZ > 0 ? face - rail : face;

        railsVehiclePartStruct.addBox(minX, minY, back, minX + rail, maxY, back + rail);
        railsVehiclePartStruct.addBox(maxX - rail, minY, back, maxX, maxY, back + rail);
        laddersVehiclePartStruct.addQuad(
                stepZ > 0 ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_Z : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_Z,
                minX, minY, face, maxX, minY, face, maxX, maxY, face, minX, maxY, face);
    }

    // Hull Ladders \\

    void addHullLadders(ShipLayoutStruct shipLayoutStruct) {

        IntArrayList boxes = shipLayoutStruct.getHullLadderBoxes();
        IntArrayList landings = shipLayoutStruct.getHullLandingBoxes();
        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int recess = ShipwrightSetting.SHIP_HULL_LADDER_RECESS_SUB_VOXELS;
        int rung = ShipwrightSetting.SHIP_HULL_LADDER_RUNG_SUB_VOXELS;
        VehiclePartStruct backsVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_HULL_LADDER_BACKS, VehiclePartRole.HULL,
                ShipwrightSetting.SHIP_TEXTURE_HULL,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct rungsVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_HULL_LADDERS, VehiclePartRole.LADDER, ShipwrightSetting.SHIP_TEXTURE_SPAR,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            readFittingBox(boxes, i);

            boolean outward = ShipLayoutStruct.getFittingBound(boxes, i, ShipwrightSetting.SHIP_FITTING_SPIN) == 1;
            int innerZ = outward ? panelMin[EngineSetting.AXIS_Z] : panelMin[EngineSetting.AXIS_Z] + recess;
            int outerZ = outward ? panelMax[EngineSetting.AXIS_Z] - recess : panelMax[EngineSetting.AXIS_Z];
            int rungZ = outward ? panelMax[EngineSetting.AXIS_Z] - recess / EngineSetting.HALVES_PER_WHOLE - 1
                    : panelMin[EngineSetting.AXIS_Z]
                    + recess / EngineSetting.HALVES_PER_WHOLE;

            backsVehiclePartStruct.addBox(panelMin[EngineSetting.AXIS_X], panelMin[EngineSetting.AXIS_Y], innerZ,
                    panelMax[EngineSetting.AXIS_X], panelMax[EngineSetting.AXIS_Y], outerZ);

            for (int step = 0; step < ShipwrightSetting.SHIP_BOARDING_RUNGS_PER_OCTANT; step++) {

                int y = panelMin[EngineSetting.AXIS_Y] + octant / ShipwrightSetting.SHIP_BOARDING_RUNGS_PER_OCTANT
                        / EngineSetting.HALVES_PER_WHOLE
                                + step * octant / ShipwrightSetting.SHIP_BOARDING_RUNGS_PER_OCTANT;

                rungsVehiclePartStruct.addBox(panelMin[EngineSetting.AXIS_X], y, rungZ, panelMax[EngineSetting.AXIS_X],
                        y + rung, rungZ + 1);
            }
        }

        for (int i = 0; i < ShipLayoutStruct.countFittings(landings); i++) {

            readFittingBox(landings, i);

            boolean outward = ShipLayoutStruct.getFittingBound(landings, i, ShipwrightSetting.SHIP_FITTING_SPIN) == 1;
            int railZ = outward ? panelMax[EngineSetting.AXIS_Z] - rung : panelMin[EngineSetting.AXIS_Z];
            int middleX = (panelMin[EngineSetting.AXIS_X] + panelMax[EngineSetting.AXIS_X])
                    / EngineSetting.HALVES_PER_WHOLE;
            int top = panelMin[EngineSetting.AXIS_Y] + ShipwrightSetting.SHIP_LADDER_HANDHOLD * octant;

            rungsVehiclePartStruct.addBox(middleX - rung / EngineSetting.HALVES_PER_WHOLE,
                    panelMin[EngineSetting.AXIS_Y], railZ, middleX + rung / EngineSetting.HALVES_PER_WHOLE, top,
                    railZ + rung);
            rungsVehiclePartStruct.addBox(panelMin[EngineSetting.AXIS_X], top - rung, railZ,
                    panelMax[EngineSetting.AXIS_X], top, railZ + rung);
        }

        if (!backsVehiclePartStruct.isEmpty())
            shipLayoutStruct.addPart(backsVehiclePartStruct);

        if (!rungsVehiclePartStruct.isEmpty())
            shipLayoutStruct.addPart(rungsVehiclePartStruct);
    }

    // Boarding Ladders \\

    void addBoardingLadders(ShipLayoutStruct shipLayoutStruct) {

        IntArrayList boxes = shipLayoutStruct.getBoardingLadderBoxes();

        if (ShipLayoutStruct.countFittings(boxes) == 0)
            return;

        VehiclePartStruct rungsVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_BOARDING_LADDERS, VehiclePartRole.LADDER,
                ShipwrightSetting.SHIP_TEXTURE_RUNGS,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct ropesVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_BOARDING_ROPES, VehiclePartRole.LADDER, ShipwrightSetting.SHIP_TEXTURE_ROPE,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
        VehiclePartStruct stepsVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_BOARDING_STEPS, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_DECK,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++)
            addBoardingLadder(boxes, i, rungsVehiclePartStruct, ropesVehiclePartStruct, stepsVehiclePartStruct);

        shipLayoutStruct.addPart(stepsVehiclePartStruct);
        shipLayoutStruct.addPart(ropesVehiclePartStruct);
        shipLayoutStruct.addPart(rungsVehiclePartStruct);
    }

    private void addBoardingLadder(
            IntArrayList boxes,
            int ladderIndex,
            VehiclePartStruct rungsVehiclePartStruct,
            VehiclePartStruct ropesVehiclePartStruct,
            VehiclePartStruct stepsVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int step = ShipwrightSetting.SHIP_BOARDING_STEP_SUB_VOXELS;
        int inset = ShipwrightSetting.SHIP_LADDER_INSET_SUB_VOXELS;
        boolean starboard = ShipLayoutStruct.getFittingBound(boxes, ladderIndex,
                ShipwrightSetting.SHIP_FITTING_SPIN) == 1;
        int minX = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MIN_X) * octant;
        int minY = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MIN_Y) * octant;
        int minZ = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MIN_Z) * octant;
        int maxX = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MAX_X) * octant;
        int maxY = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MAX_Y) * octant;
        int maxZ = ShipLayoutStruct.getFittingBound(boxes, ladderIndex, EngineSetting.BOX_MAX_Z) * octant;
        int deckTop = maxY - ShipwrightSetting.SHIP_LADDER_HANDHOLD * octant;
        int edge = starboard ? minZ + octant : maxZ - octant;
        int reach = starboard
                ? Math.max(maxZ + ShipwrightSetting.SHIP_BOARDING_OUTBOARD_SUB_VOXELS, edge + step)
                : Math.min(minZ - ShipwrightSetting.SHIP_BOARDING_OUTBOARD_SUB_VOXELS, edge - step);
        int face = Math.max(0, Math.min(ShipwrightSetting.SHIP_SHEET_BREADTH * octant, reach));

        if (face != edge)
            stepsVehiclePartStruct.addBox(minX, deckTop - ShipwrightSetting.SHIP_LID_THICKNESS_SUB_VOXELS,
                    Math.min(edge, face),
                    maxX, deckTop, Math.max(edge, face));

        rungsVehiclePartStruct.addQuad(
                starboard ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_Z : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_Z,
                minX + inset, minY, face, maxX - inset, minY, face, maxX - inset, maxY, face, minX + inset, maxY,
                face);
        ShipRopeUtility.addRope(ropesVehiclePartStruct, minX + inset, minY, face, minX + inset, maxY, face);
        ShipRopeUtility.addRope(ropesVehiclePartStruct, maxX - inset, minY, face, maxX - inset, maxY, face);
    }

    // Roofs \\

    void addRoofs(ShipLayoutStruct shipLayoutStruct) {

        IntArrayList cells = shipLayoutStruct.getRoofCells();

        if (cells.isEmpty())
            return;

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int sizeX = shipOctantGridStruct.getSizeX();
        int area = sizeX * ShipwrightSetting.SHIP_SHEET_BREADTH;
        VehiclePartStruct roofsVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_ROOFS, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_ROOF,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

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
                roofTops[cells.getInt(end)
                        + cells.getInt(end + ShipwrightSetting.SHIP_ROOF_CELL_FIELD_Z)
                        * sizeX] = ShipwrightSetting.SHIP_ROOF_LAID;
                end += ShipwrightSetting.SHIP_ROOF_CELL_STRIDE;
            }

            for (int seed = 0; seed < area; seed++)
                if (roofTops[seed] == ShipwrightSetting.SHIP_ROOF_LAID && roofRegions[seed] == 0)
                    raiseRoof(shipOctantGridStruct, sizeX, floor, seed, ++region);

            addRoof(roofsVehiclePartStruct, sizeX);
            start = end;
        }

        shipLayoutStruct.addPart(roofsVehiclePartStruct);
    }

    private void raiseRoof(ShipOctantGridStruct shipOctantGridStruct, int sizeX, int floor, int seed, int region) {

        boolean drains = gatherRoof(shipOctantGridStruct, sizeX, floor, seed, region);
        int peak = 1;

        roofFront.clear();

        for (int i = 0; i < roofMembers.size(); i++) {

            int index = roofMembers.getInt(i);

            if (isRoofEdge(shipOctantGridStruct, sizeX, floor, index % sizeX, index / sizeX, drains)) {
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

                    if (roofRegions[next] == region && roofTops[next] == ShipwrightSetting.SHIP_ROOF_LAID) {
                        roofTops[next] = step;
                        roofFront.add(next);
                        peak = step;
                    }
                }
        }

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int eaves = (floor + 1) * octant + ShipwrightSetting.SHIP_ROOF_THICKNESS_SUB_VOXELS;
        int rise = (floor + ShipwrightSetting.SHIP_ROOF_RIDGE_HEIGHT) * octant - eaves;

        for (int i = 0; i < roofMembers.size(); i++) {

            int index = roofMembers.getInt(i);

            roofTops[index] = eaves + rise * (roofTops[index] - 1) / Math.max(1, peak - 1);
        }
    }

    private boolean gatherRoof(ShipOctantGridStruct shipOctantGridStruct, int sizeX, int floor, int seed, int region) {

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
                    drains |= isRoofDrain(shipOctantGridStruct, sizeX, floor, nextX, nextZ);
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

    private boolean isRoofEdge(
            ShipOctantGridStruct shipOctantGridStruct,
            int sizeX,
            int floor,
            int x,
            int z,
            boolean drains) {

        for (int nextZ = z - 1; nextZ <= z + 1; nextZ++)
            for (int nextX = x - 1; nextX <= x + 1; nextX++)
                if (!isRoofed(sizeX, nextX, nextZ)
                        && (!drains || isRoofDrain(shipOctantGridStruct, sizeX, floor, nextX, nextZ)))
                    return true;

        return false;
    }

    private boolean isRoofed(int sizeX, int x, int z) {
        return x >= 0 && z >= 0 && x < sizeX && z < ShipwrightSetting.SHIP_SHEET_BREADTH
                && roofTops[x + z * sizeX] != 0;
    }

    private boolean isRoofDrain(ShipOctantGridStruct shipOctantGridStruct, int sizeX, int floor, int x, int z) {
        return x < 0 || z < 0 || x >= sizeX || z >= shipOctantGridStruct.getSizeZ()
                || shipOctantGridStruct.isEmpty(x, floor, z);
    }

    private void addRoof(VehiclePartStruct roofsVehiclePartStruct, int sizeX) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;

        for (int z = 0; z < ShipwrightSetting.SHIP_SHEET_BREADTH; z++)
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

                roofsVehiclePartStruct.addBox(x * octant, bottom, z * octant, end * octant, top, (z + 1) * octant);
                x = end;
            }
    }

    private int resolveRoofBottom(int sizeX, int x, int z) {

        int bottom = roofTops[x + z * sizeX] - ShipwrightSetting.SHIP_ROOF_THICKNESS_SUB_VOXELS;

        for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++) {

            int nextX = x + ShipCellUtility.stepX(spin);
            int nextZ = z + ShipCellUtility.stepZ(spin);

            if (isRoofed(sizeX, nextX, nextZ))
                bottom = Math.min(bottom, roofTops[nextX + nextZ * sizeX]);
        }

        return bottom;
    }

    // Glass \\

    boolean addPortholes(ShipLayoutStruct shipLayoutStruct) {

        if (!shipLayoutStruct.isAfloat())
            return false;

        IntArrayList boxes = shipLayoutStruct.getPaneBoxes();
        VehiclePartStruct framesVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_PORTHOLES, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_IRON,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            if (ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Y) * GeometrySetting.SUB_BLOCK_SIZE
                    >= shipLayoutStruct.getDraft() || !isOutboard(shipLayoutStruct, boxes, i))
                continue;

            boolean acrossX = ShipCellUtility.stepX(
                    ShipLayoutStruct.getFittingBound(boxes, i, ShipwrightSetting.SHIP_FITTING_SPIN)) != 0;

            readFittingBox(boxes, i);
            addPortholeFrame(framesVehiclePartStruct, acrossX ? EngineSetting.AXIS_Z : EngineSetting.AXIS_X);
        }

        if (framesVehiclePartStruct.isEmpty())
            return false;

        shipLayoutStruct.addPart(framesVehiclePartStruct);

        return true;
    }

    private boolean isOutboard(ShipLayoutStruct shipLayoutStruct, IntArrayList boxes, int fittingIndex) {

        int spin = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, ShipwrightSetting.SHIP_FITTING_SPIN);
        int x = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_X)
                - shipLayoutStruct.getOriginX();
        int y = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_Y);
        int z = ShipLayoutStruct.getFittingBound(boxes, fittingIndex, EngineSetting.BOX_MIN_Z);
        int stepX = ShipCellUtility.stepX(spin);
        int stepZ = ShipCellUtility.stepZ(spin);

        return !shipLayoutStruct.isVolume(x + stepX, y, z + stepZ)
                || !shipLayoutStruct.isVolume(x - stepX, y, z - stepZ);
    }

    private void addPortholeFrame(VehiclePartStruct vehiclePartStruct, int alongAxis) {

        int frame = ShipwrightSetting.SHIP_PORTHOLE_FRAME_SUB_VOXELS;
        int fillet = ShipwrightSetting.SHIP_PORTHOLE_FILLET_SUB_VOXELS;

        addPanelBox(vehiclePartStruct, EngineSetting.AXIS_Y, panelMin[EngineSetting.AXIS_Y],
                panelMin[EngineSetting.AXIS_Y] + frame,
                alongAxis, 0, 0);
        addPanelBox(vehiclePartStruct, EngineSetting.AXIS_Y, panelMax[EngineSetting.AXIS_Y] - frame,
                panelMax[EngineSetting.AXIS_Y],
                alongAxis, 0, 0);
        addPanelBox(vehiclePartStruct, alongAxis, panelMin[alongAxis], panelMin[alongAxis] + frame,
                EngineSetting.AXIS_Y, frame,
                frame);
        addPanelBox(vehiclePartStruct, alongAxis, panelMax[alongAxis] - frame, panelMax[alongAxis],
                EngineSetting.AXIS_Y, frame,
                frame);

        for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {

            boolean high = corner >= RenderSetting.QUAD_VERTEX_COUNT / EngineSetting.HALVES_PER_WHOLE;
            boolean far = (corner & 1) != 0;

            resetPanelBox();
            boxMin[alongAxis] = far ? panelMax[alongAxis] - frame - fillet : panelMin[alongAxis] + frame;
            boxMax[alongAxis] = boxMin[alongAxis] + fillet;
            boxMin[EngineSetting.AXIS_Y] = high
                    ? panelMax[EngineSetting.AXIS_Y] - frame - fillet
                    : panelMin[EngineSetting.AXIS_Y] + frame;
            boxMax[EngineSetting.AXIS_Y] = boxMin[EngineSetting.AXIS_Y] + fillet;

            vehiclePartStruct.addBox(boxMin[EngineSetting.AXIS_X], boxMin[EngineSetting.AXIS_Y],
                    boxMin[EngineSetting.AXIS_Z], boxMax[EngineSetting.AXIS_X], boxMax[EngineSetting.AXIS_Y],
                    boxMax[EngineSetting.AXIS_Z]);
        }
    }

    // Anchors \\

    private void addAnchors(ShipLayoutStruct shipLayoutStruct) {

        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int stern = findHullEnd(shipLayoutStruct, center, false);
        int stem = findHullEnd(shipLayoutStruct, center, true);

        if (stern == EngineSetting.INDEX_NOT_FOUND)
            return;

        int length = stem - stern + 1;
        int count = Math.max(1, Math.min(ShipwrightSetting.SHIP_MAX_ANCHORS,
                Math.round(length * GeometrySetting.SUB_BLOCK_SIZE / ShipwrightSetting.SHIP_ANCHOR_LENGTH_PER_ANCHOR)));
        int setback = Math.max(1, Math.round(length * ShipwrightSetting.SHIP_ANCHOR_SETBACK_SHARE));

        for (int anchor = 0; anchor < count; anchor++)
            addAnchor(shipLayoutStruct, anchor,
                    anchor < ShipwrightSetting.SHIP_BOW_ANCHORS ? stem - setback : stern + setback,
                    (anchor & 1) == 0);
    }

    private void addAnchor(ShipLayoutStruct shipLayoutStruct, int anchorIndex, int x, boolean starboard) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int halfBeam = shipwrightHullBranch.findWidestSection(shipLayoutStruct, x,
                starboard ? ShipwrightSetting.SHIP_SIDE_STARBOARD : ShipwrightSetting.SHIP_SIDE_PORT);
        int sideZ = starboard ? ShipCellUtility.toStarboard(halfBeam - 1) : ShipCellUtility.toPort(halfBeam - 1);
        int top = shipwrightHullBranch.findColumnTop(shipLayoutStruct, x, sideZ);

        if (halfBeam == 0 || top == ShipwrightSetting.SHIP_LEVEL_NONE)
            top = shipwrightHullBranch.findColumnTop(shipLayoutStruct, x, center);

        int arm = ShipwrightSetting.SHIP_ANCHOR_ARM_SUB_VOXELS;
        int fluke = ShipwrightSetting.SHIP_ANCHOR_FLUKE_SUB_VOXELS;
        int cathead = Math.max((top + 1) * octant, fluke);
        int middleX = (shipLayoutStruct.getOriginX() + x) * octant + octant / EngineSetting.HALVES_PER_WHOLE;
        int outboard = ShipwrightSetting.SHIP_ANCHOR_OUTBOARD_SUB_VOXELS;
        int middleZ = Math.max(fluke, Math.min(ShipwrightSetting.SHIP_SHEET_BREADTH * octant - fluke, starboard
                ? (center + halfBeam) * octant + outboard
                : (center - halfBeam) * octant - outboard));
        int crown = Math.max(0, cathead - ShipwrightSetting.SHIP_ANCHOR_SHANK_SUB_VOXELS);

        VehiclePartStruct anchorVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_ANCHOR + (anchorIndex + 1), VehiclePartRole.ANCHOR,
                ShipwrightSetting.SHIP_TEXTURE_IRON, VehicleSetting.VEHICLE_LINK_NONE, new Vector3(),
                EngineSetting.AXIS_Y, 0f);

        int armThickness = ShipwrightSetting.SHIP_ANCHOR_ARM_THICKNESS_SUB_VOXELS;
        int stock = ShipwrightSetting.SHIP_ANCHOR_STOCK_SUB_VOXELS;

        anchorVehiclePartStruct.addBox(middleX - 1, crown, middleZ - 1, middleX + 1, cathead, middleZ + 1);
        anchorVehiclePartStruct.addBox(middleX - arm, crown, middleZ - 1, middleX + arm, crown + armThickness,
                middleZ + 1);
        anchorVehiclePartStruct.addBox(middleX - arm, crown, middleZ - 1, middleX - arm + armThickness, crown + fluke,
                middleZ + 1);
        anchorVehiclePartStruct.addBox(middleX + arm - armThickness, crown, middleZ - 1, middleX + arm, crown + fluke,
                middleZ + 1);
        anchorVehiclePartStruct.addBox(middleX - 1, cathead - stock, middleZ - fluke, middleX + 1, cathead,
                middleZ + fluke);

        shipLayoutStruct.addPart(anchorVehiclePartStruct);
    }

    private int findHullEnd(ShipLayoutStruct shipLayoutStruct, int z, boolean forward) {

        for (int i = 0; i < ShipwrightSetting.SHIP_SHEET_LENGTH; i++) {

            int x = forward ? ShipwrightSetting.SHIP_SHEET_LENGTH - 1 - i : i;

            if (shipwrightHullBranch.findColumnTop(shipLayoutStruct, x, z) != ShipwrightSetting.SHIP_LEVEL_NONE)
                return x;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void addHelm(ShipLayoutStruct shipLayoutStruct, int cell) {

        if (!isOnFloor(shipLayoutStruct, cell, 1, ShipwrightSetting.SHIP_FITTING_OCTANTS)) {
            shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_HELM_FLOOR);
            return;
        }

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;

        buildHelm(shipLayoutStruct.getParts(),
                (shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell)) * octant
                + octant / EngineSetting.HALVES_PER_WHOLE,
                (ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT + 1) * octant,
                (ShipCellUtility.unpackZ(cell) + 1) * octant);
    }

    void buildHelm(ObjectArrayList<VehiclePartStruct> parts, int centerX, int floor, int centerZ) {

        int radius = ShipwrightSetting.SHIP_WHEEL_RADIUS;
        int reach = ShipwrightSetting.SHIP_WHEEL_HANDLE_REACH;
        int centerY = floor + ShipwrightSetting.SHIP_WHEEL_HEIGHT;
        int wheelX = centerX + 1;
        int wheelEndX = wheelX + ShipwrightSetting.SHIP_WHEEL_THICKNESS;
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        VehiclePartStruct standVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_WHEEL_STAND, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_DECK,
                ShipwrightSetting.SHIP_PART_WHEEL, new Vector3(), EngineSetting.AXIS_Y, 0f);

        standVehiclePartStruct.addBox(centerX - 1, floor,
                centerZ - radius - ShipwrightSetting.SHIP_WHEEL_STAND_SUB_VOXELS, centerX + 1, centerY + 1,
                centerZ - radius);
        standVehiclePartStruct.addBox(centerX - 1, floor, centerZ + radius, centerX + 1, centerY + 1,
                centerZ + radius + ShipwrightSetting.SHIP_WHEEL_STAND_SUB_VOXELS);
        standVehiclePartStruct.addBox(centerX - 1, centerY - 1, centerZ - radius, centerX + 1, centerY + 1,
                centerZ + radius);

        VehiclePartStruct wheelVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_WHEEL, VehiclePartRole.HELM, ShipwrightSetting.SHIP_TEXTURE_SPAR,
                VehicleSetting.VEHICLE_LINK_NONE,
                new Vector3((wheelX + wheelEndX) * EngineSetting.HALF * scale, centerY * scale, centerZ * scale),
                EngineSetting.AXIS_X, 0f);

        int rimCorner = ShipwrightSetting.SHIP_WHEEL_RIM_CORNER_SUB_VOXELS;

        wheelVehiclePartStruct.addBox(wheelX, centerY + radius - 1, centerZ - radius + rimCorner, wheelEndX,
                centerY + radius,
                centerZ + radius - rimCorner);
        wheelVehiclePartStruct.addBox(wheelX, centerY - radius, centerZ - radius + rimCorner, wheelEndX,
                centerY - radius + 1,
                centerZ + radius - rimCorner);
        wheelVehiclePartStruct.addBox(wheelX, centerY - radius + rimCorner, centerZ - radius, wheelEndX,
                centerY + radius - rimCorner,
                centerZ - radius + 1);
        wheelVehiclePartStruct.addBox(wheelX, centerY - radius + rimCorner, centerZ + radius - 1, wheelEndX,
                centerY + radius - rimCorner,
                centerZ + radius);
        wheelVehiclePartStruct.addBox(wheelX, centerY + radius - rimCorner, centerZ - radius + 1, wheelEndX,
                centerY + radius - 1,
                centerZ - radius + rimCorner);
        wheelVehiclePartStruct.addBox(wheelX, centerY + radius - rimCorner, centerZ + radius - rimCorner, wheelEndX,
                centerY + radius - 1,
                centerZ + radius - 1);
        wheelVehiclePartStruct.addBox(wheelX, centerY - radius + 1, centerZ - radius + 1, wheelEndX,
                centerY - radius + rimCorner,
                centerZ - radius + rimCorner);
        wheelVehiclePartStruct.addBox(wheelX, centerY - radius + 1, centerZ + radius - rimCorner, wheelEndX,
                centerY - radius + rimCorner,
                centerZ + radius - 1);
        wheelVehiclePartStruct.addBox(wheelX, centerY - reach, centerZ - 1, wheelEndX, centerY + reach, centerZ + 1);
        wheelVehiclePartStruct.addBox(wheelX, centerY - 1, centerZ - reach, wheelEndX, centerY + 1, centerZ + reach);

        parts.add(standVehiclePartStruct);
        parts.add(wheelVehiclePartStruct);
    }

    private void addCapstan(ShipLayoutStruct shipLayoutStruct, int cell) {

        int size = ShipwrightSetting.SHIP_FITTING_OCTANTS;

        if (!isOnFloor(shipLayoutStruct, cell, size, size)) {
            shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_CAPSTAN_FLOOR);
            return;
        }

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;

        buildCapstan(shipLayoutStruct.getParts(),
                (shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell)) * octant,
                (ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT + 1) * octant,
                ShipCellUtility.unpackZ(cell) * octant);
    }

    void buildCapstan(ObjectArrayList<VehiclePartStruct> parts, int minX, int floor, int minZ) {

        int span = ShipwrightSetting.SHIP_FITTING_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int middleX = minX + span / EngineSetting.HALVES_PER_WHOLE;
        int middleZ = minZ + span / EngineSetting.HALVES_PER_WHOLE;
        int drum = ShipwrightSetting.SHIP_CAPSTAN_DRUM_HEIGHT;
        int bar = ShipwrightSetting.SHIP_CAPSTAN_BAR_REACH;

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        VehiclePartStruct capstanVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_CAPSTAN, VehiclePartRole.CAPSTAN, ShipwrightSetting.SHIP_TEXTURE_SPAR,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(middleX * scale, floor * scale, middleZ * scale),
                EngineSetting.AXIS_Y, 0f);

        int inset = ShipwrightSetting.SHIP_CAPSTAN_DRUM_INSET_SUB_VOXELS;
        int cap = floor + drum + ShipwrightSetting.SHIP_CAPSTAN_CAP_SUB_VOXELS;

        capstanVehiclePartStruct.addBox(minX + inset, floor, minZ + inset, minX + span - inset, floor + drum,
                minZ + span - inset);
        capstanVehiclePartStruct.addBox(minX + 1, floor + drum, minZ + 1, minX + span - 1, cap, minZ + span - 1);
        capstanVehiclePartStruct.addBox(middleX - bar, cap, middleZ - 1, middleX + bar, cap + 1, middleZ + 1);
        capstanVehiclePartStruct.addBox(middleX - 1, cap, middleZ - bar, middleX + 1, cap + 1, middleZ + bar);

        parts.add(capstanVehiclePartStruct);
    }

    private void addRudder(ShipLayoutStruct shipLayoutStruct) {

        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int post = findSternPost(shipLayoutStruct, center);

        if (post == EngineSetting.INDEX_NOT_FOUND)
            return;

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int keel = shipwrightHullBranch.findKeel(shipLayoutStruct, post, center);
        int top = Math.min(keel + ShipwrightSetting.SHIP_DECK_HEIGHT,
                shipwrightHullBranch.findColumnTop(shipLayoutStruct, post, center) + 1
                + ShipwrightSetting.SHIP_BULWARK_HEIGHT);
        int hingeX = (shipLayoutStruct.getOriginX() + post) * octant;
        int middleZ = center * octant;
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        VehiclePartStruct rudderVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_RUDDER, VehiclePartRole.RUDDER, ShipwrightSetting.SHIP_TEXTURE_HULL,
                VehicleSetting.VEHICLE_LINK_NONE,
                new Vector3(hingeX * scale, keel * octant * scale, middleZ * scale),
                EngineSetting.AXIS_Y, 0f);

        rudderVehiclePartStruct.addBox(
                hingeX - ShipwrightSetting.SHIP_RUDDER_DEPTH * octant,
                keel * octant,
                middleZ - ShipwrightSetting.SHIP_RUDDER_HALF_THICKNESS,
                hingeX,
                top * octant,
                middleZ + ShipwrightSetting.SHIP_RUDDER_HALF_THICKNESS);

        shipLayoutStruct.addPart(rudderVehiclePartStruct);
    }

    int findSternPost(ShipLayoutStruct shipLayoutStruct, int center) {

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            for (int y = 0; y < Math.min(shipLayoutStruct.getSectionLayers(), ShipwrightSetting.SHIP_DECK_HEIGHT); y++)
                if (shipLayoutStruct.isVolume(x, y, center))
                    return x;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean isOnFloor(ShipLayoutStruct shipLayoutStruct, int cell, int sizeX, int sizeZ) {

        int level = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int startX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int startZ = ShipCellUtility.unpackZ(cell);

        for (int z = startZ; z < startZ + sizeZ; z++)
            for (int x = startX; x < startX + sizeX; x++)
                if (!shipwrightHullBranch.isFloor(shipLayoutStruct.getGrid(), x, level, z)
                        || !shipLayoutStruct.getGrid().isEmpty(x, level + 1, z))
                    return false;

        return true;
    }

    // Cargo \\

    void addCargo(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList doors = shipBlueprintStruct.getDoors();

        for (int i = 0; i < doors.size(); i++)
            addPlace(shipBlueprintStruct, shipLayoutStruct, ShipwrightSetting.SHIP_DOOR_FURNISHING, doors.getInt(i), 0);

        for (int i = 0; i < shipBlueprintStruct.getFurniture().size(); i++) {

            ShipFurnitureStruct pieceShipFurnitureStruct = shipBlueprintStruct.getFurniture().get(i);

            if (!furnishingManager.hasFurnishing(pieceShipFurnitureStruct.getFurnishingName())) {
                shipLayoutStruct.reportBuildProblem(
                        ShipwrightSetting.SHIPWRIGHT_PROBLEM_FURNISHING_UNKNOWN
                        + pieceShipFurnitureStruct.getFurnishingName());
                continue;
            }

            if (pieceShipFurnitureStruct.getFurnishingName().equals(ShipwrightSetting.SHIP_CANNON_FURNISHING)) {
                addCannon(shipBlueprintStruct, shipLayoutStruct, pieceShipFurnitureStruct.getCell(), i);
                continue;
            }

            resolveFootprint(pieceShipFurnitureStruct.getFurnishingName(),
                    ShipCellUtility.unpackSpin(pieceShipFurnitureStruct.getCell()));

            if (!isOnFloor(shipLayoutStruct, pieceShipFurnitureStruct.getCell(), footprint[EngineSetting.AXIS_X],
                    footprint[EngineSetting.AXIS_Z])) {
                shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_FURNITURE_FLOOR);
                continue;
            }

            addPlace(shipBlueprintStruct, shipLayoutStruct, pieceShipFurnitureStruct.getFurnishingName(),
                    pieceShipFurnitureStruct.getCell(), 0);
        }

        verifyCargo(shipLayoutStruct);
    }

    private void addCannon(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            int cell,
            int furnitureIndex) {

        String problem = findCannonProblem(shipBlueprintStruct, cell, furnitureIndex);

        if (!problem.isEmpty()) {
            shipLayoutStruct.reportBuildProblem(problem);
            return;
        }

        addPlace(shipBlueprintStruct, shipLayoutStruct, ShipwrightSetting.SHIP_CANNON_FURNISHING, cell,
                ShipwrightSetting.SHIP_GUN_PLATFORM_SUB_VOXELS);
    }

    private void addPlace(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            String furnishingName,
            int cell,
            int lift) {

        int spin = ShipCellUtility.unpackSpin(cell);
        int itemSpin = resolveItemSpin(furnishingName, spin);
        int orientation = WorldSetting.DEFAULT_BLOCK_ORIENTATION + itemSpin;
        ItemShapeStruct itemShapeStruct = furnishingManager.getFurnishingHandleFromFurnishingName(furnishingName)
                .getItems()[0].getShape();
        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;

        resolveFootprint(furnishingName, spin);

        int minX = (shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell)) * octant;
        int minY = (ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT + 1) * octant + lift;
        int minZ = ShipCellUtility.unpackZ(cell) * octant;
        int maxX = minX + footprint[EngineSetting.AXIS_X] * octant;
        int maxY = minY + footprint[EngineSetting.AXIS_Y] * octant;
        int maxZ = minZ + footprint[EngineSetting.AXIS_Z] * octant;

        FurnishingSlotStruct furnishingSlotStruct = FurnishingArpgUtility.createSlot(
                shipBlueprintStruct.getDisplayName(),
                furnishingName,
                resolveCorner(itemShapeStruct, orientation, EngineSetting.AXIS_X, minX, maxX),
                minY - itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_Y),
                resolveCorner(itemShapeStruct, orientation, EngineSetting.AXIS_Z, minZ, maxZ),
                itemSpin,
                1f,
                LootSetting.LOOT_TABLE_NAME_NONE,
                FurnishingSetting.FILLING_NONE,
                furnishingManager,
                lootTableManager);

        shipLayoutStruct.addCargo(furnishingSlotStruct, minX, minY, minZ, maxX, maxY, maxZ);
    }

    int resolveItemSpin(String furnishingName, int spin) {

        int turn = furnishingName.equals(ShipwrightSetting.SHIP_DOOR_FURNISHING)
                ? ShipwrightSetting.SHIP_DOOR_FACING_TURN : 0;

        return ShipCellUtility.toItemSpin(spin + turn);
    }

    private int resolveCorner(ItemShapeStruct itemShapeStruct, int orientation, int axis, int min, int max) {

        int low = itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, axis);
        int high = itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, axis);

        return min + (max - min - (high - low + 1)) / EngineSetting.HALVES_PER_WHOLE - low;
    }

    void resolveFootprint(String furnishingName, int spin) {

        int orientation = WorldSetting.DEFAULT_BLOCK_ORIENTATION + resolveItemSpin(furnishingName, spin);
        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        ItemDefinitionHandle[] items = furnishingManager.getFurnishingHandleFromFurnishingName(furnishingName)
                .getItems();

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int span = 1;

            for (int i = 0; i < items.length; i++) {

                ItemShapeStruct itemShapeStruct = items[i].getShape();

                span = Math.max(span, itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, axis)
                        - itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, axis) + 1);
            }

            footprint[axis] = (span + octant - 1) / octant;
        }
    }

    private void verifyCargo(ShipLayoutStruct shipLayoutStruct) {

        if (shipLayoutStruct.getCargoCount() == 0)
            return;

        SubVoxelGridStruct solidSubVoxelGridStruct = vehicleManager.buildSolidGrid(shipLayoutStruct.getParts());

        for (int slotIndex = 0; slotIndex < shipLayoutStruct.getCargoCount(); slotIndex++) {

            FurnishingSlotStruct furnishingSlotStruct = shipLayoutStruct.getCargoSlots().get(slotIndex);
            FurnishingHandle furnishingHandle = furnishingManager.getFurnishingHandleFromFurnishingID(
                    furnishingSlotStruct.getFurnishingID());

            for (int i = 0; i < furnishingHandle.getItems().length; i++)
                if (!fits(solidSubVoxelGridStruct, furnishingSlotStruct, furnishingHandle.getItems()[i].getShape())) {
                    shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_CARGO_FIT
                            + furnishingSlotStruct.getFurnishingName());
                    return;
                }

            for (int i = 0; i < furnishingHandle.getItems().length; i++)
                claim(solidSubVoxelGridStruct, furnishingSlotStruct, furnishingHandle.getItems()[i].getShape());
        }
    }

    private boolean fits(
            SubVoxelGridStruct solidSubVoxelGridStruct,
            FurnishingSlotStruct furnishingSlotStruct,
            ItemShapeStruct itemShapeStruct) {

        for (int i = 0; i < itemShapeStruct.getCellCount(); i++) {

            int x = resolveCell(furnishingSlotStruct, itemShapeStruct, i, EngineSetting.AXIS_X);
            int y = resolveCell(furnishingSlotStruct, itemShapeStruct, i, EngineSetting.AXIS_Y);
            int z = resolveCell(furnishingSlotStruct, itemShapeStruct, i, EngineSetting.AXIS_Z);

            if (x < 0 || y < 0 || z < 0 || solidSubVoxelGridStruct.isFilled(x, y, z))
                return false;
        }

        return true;
    }

    private void claim(
            SubVoxelGridStruct solidSubVoxelGridStruct,
            FurnishingSlotStruct furnishingSlotStruct,
            ItemShapeStruct itemShapeStruct) {
        for (int i = 0; i < itemShapeStruct.getCellCount(); i++)
            solidSubVoxelGridStruct.setPart(
                    resolveCell(furnishingSlotStruct, itemShapeStruct, i, EngineSetting.AXIS_X),
                    resolveCell(furnishingSlotStruct, itemShapeStruct, i, EngineSetting.AXIS_Y),
                    resolveCell(furnishingSlotStruct, itemShapeStruct, i, EngineSetting.AXIS_Z),
                    ShipwrightSetting.SHIPWRIGHT_CARGO_CLAIM_PART);
    }

    private int resolveCell(
            FurnishingSlotStruct furnishingSlotStruct,
            ItemShapeStruct itemShapeStruct,
            int cellIndex,
            int axis) {

        int corner = axis == EngineSetting.AXIS_X ? furnishingSlotStruct.getCornerX()
                : axis == EngineSetting.AXIS_Y ? furnishingSlotStruct.getCornerY() : furnishingSlotStruct.getCornerZ();

        return corner + itemRotationBufferSystem.rotateCell(
                furnishingSlotStruct.getOrientation(),
                axis,
                itemShapeStruct.getOffsetX() + itemShapeStruct.getCellX(cellIndex),
                itemShapeStruct.getOffsetY() + itemShapeStruct.getCellY(cellIndex),
                itemShapeStruct.getOffsetZ() + itemShapeStruct.getCellZ(cellIndex));
    }

    // Accessible \\

    int getFootprint(int axis) {
        return footprint[axis];
    }
}
