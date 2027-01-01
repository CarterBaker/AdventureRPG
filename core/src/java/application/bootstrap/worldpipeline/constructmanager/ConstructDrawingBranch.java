package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.furnishingpipeline.fillingmanager.FillingManager;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.furnishingpipeline.util.FurnishingArpgUtility;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructDrawingRole;
import application.bootstrap.worldpipeline.construct.ConstructRoofKind;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgBufferStruct;
import engine.util.arpg.ArpgBufferType;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate3Long;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructDrawingBranch extends BranchPackage {

    /*
     * Builds a construct drawn at the land drafting table. A drawing is a stack of
     * storeys, each CONSTRUCT_DRAWING_STOREY_OCTANTS octants high, whose cells are
     * packed octants across and along: floors laid a whole block thick at the
     * storey's foot, so every floor's top is a block's and a home finds cells to
     * stand on, full and half walls and railings raised on it, a wall with no
     * floor under it reaching down to the storey's foot, windows glazed into
     * walls, doorways cut through them, stairs climbing one storey the way they
     * turn with the floor above opened over their run, roofs raised over the
     * storey from its top in their shape and pitch, their raised edges walled down
     * to it as gables, and wear crumbling a storey cell by cell, the higher the
     * likelier. Nothing is required of a drawing: whatever is drawn is built, so a
     * ruin is drawn as one. Every octant is laid by role into one map of blocks,
     * four bits to an octant, which ConstructBuilder turns into blocks of the
     * drawing's materials. Each block also keeps, for every role it holds, the way
     * that role's outside faces: a wall faces the open ground its storey's floors
     * and walls do not enclose, a wall with no open ground beside it is laid as a
     * partition, a roof faces down its slope to its nearest eave and a gable out
     * past its roof's edge, a ridge block both slopes share lying along the ridge,
     * so two-sided materials show their finish outside and their lining within;
     * wear is drawn from the construct's name seed, so a
     * construct crumbles the same way every time it is built. Its furniture stands
     * on the floor of its storey. Bootstrap-only.
     */

    // Internal
    private FurnishingManager furnishingManager;
    private FillingManager fillingManager;
    private LootTableManager lootTableManager;

    // Octants
    private Long2IntOpenHashMap block2Octants;
    private Long2IntOpenHashMap block2Facings;
    private int topOctantY;

    // Enclosure
    private IntOpenHashSet barrierCells;
    private IntOpenHashSet floorCells;
    private IntOpenHashSet openCells;
    private IntArrayList openQueue;

    // Roof
    private IntOpenHashSet roofCells;
    private int roofFacing;

    // Internal \\

    @Override
    protected void create() {

        // Octants
        this.block2Octants = new Long2IntOpenHashMap();
        this.block2Facings = new Long2IntOpenHashMap();

        // Enclosure
        this.barrierCells = new IntOpenHashSet();
        this.floorCells = new IntOpenHashSet();
        this.openCells = new IntOpenHashSet();
        this.openQueue = new IntArrayList();

        // Roof
        this.roofCells = new IntOpenHashSet();
    }

    @Override
    protected void get() {

        // Internal
        this.furnishingManager = get(FurnishingManager.class);
        this.fillingManager = get(FillingManager.class);
        this.lootTableManager = get(LootTableManager.class);
    }

    // Lay \\

    Long2IntOpenHashMap lay(ArpgObjectStruct drawingArpg, String constructName, long nameSeed) {

        ArpgArrayStruct storeysArpg = ArpgUtility.validateArray(drawingArpg,
                WorldSetting.CONSTRUCT_DRAWING_KEY_STOREYS);
        int storeyCount = storeysArpg.size();

        block2Octants.clear();
        block2Facings.clear();
        topOctantY = 0;

        for (int storey = 0; storey < storeyCount; storey++)
            layStorey(storeysArpg.get(storey).getAsObject(), toBaseY(storey));

        for (int storey = 0; storey < storeyCount; storey++)
            layStairs(storeysArpg.get(storey).getAsObject(), toBaseY(storey), constructName);

        for (int storey = 0; storey < storeyCount; storey++)
            layRoofs(storeysArpg.get(storey).getAsObject(), toBaseY(storey + 1), constructName);

        for (int storey = 0; storey < storeyCount; storey++)
            wear(storeysArpg.get(storey).getAsObject(), toBaseY(storey), storey == storeyCount - 1,
                    nameSeed ^ WorldSetting.CONSTRUCT_DRAWING_WEAR_SALT);

        return block2Octants;
    }

    private int toBaseY(int storey) {
        return storey * WorldSetting.CONSTRUCT_DRAWING_STOREY_OCTANTS;
    }

    private void layStorey(ArpgObjectStruct storeyArpg, int baseY) {

        int storeyTop = WorldSetting.CONSTRUCT_DRAWING_STOREY_OCTANTS - 1;
        int floor = WorldSetting.CONSTRUCT_DRAWING_FLOOR_OCTANTS;
        int windowSill = floor + WorldSetting.CONSTRUCT_DRAWING_WINDOW_SILL_OCTANTS;

        resolveOpenCells(storeyArpg);
        layColumns(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_FLOORS, baseY, 0, floor - 1,
                ConstructDrawingRole.FLOOR.getCode());
        layWalls(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_WALLS, baseY, storeyTop);
        layWalls(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_HALF_WALLS, baseY,
                floor + WorldSetting.CONSTRUCT_DRAWING_HALF_WALL_OCTANTS - 1);
        layColumns(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_RAILINGS, baseY, floor,
                floor + WorldSetting.CONSTRUCT_DRAWING_RAILING_OCTANTS - 1,
                ConstructDrawingRole.BEAM.getCode());
        layColumns(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_WINDOWS, baseY, windowSill,
                windowSill + WorldSetting.CONSTRUCT_DRAWING_WINDOW_HEIGHT_OCTANTS - 1,
                ConstructDrawingRole.WINDOW.getCode());
        layColumns(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_DOORWAYS, baseY, floor,
                floor + WorldSetting.CONSTRUCT_DRAWING_DOORWAY_OCTANTS - 1, 0);
    }

    private void layColumns(
            ArpgObjectStruct storeyArpg,
            String key,
            int baseY,
            int fromOctant,
            int toOctant,
            int code) {

        ArpgBufferStruct cells = findCells(storeyArpg, key);

        if (cells == null)
            return;

        for (int i = 0; i < cells.size(); i++) {

            int cell = cells.getInt(i);

            for (int y = baseY + fromOctant; y <= baseY + toOctant; y++)
                setOctant(toU(cell), y, toV(cell), code);
        }
    }

    private void layWalls(ArpgObjectStruct storeyArpg, String key, int baseY, int toOctant) {

        ArpgBufferStruct cells = findCells(storeyArpg, key);

        if (cells == null)
            return;

        for (int i = 0; i < cells.size(); i++) {

            int cell = cells.getInt(i);
            int u = toU(cell);
            int v = toV(cell);
            int facing = resolveOpenFacing(u, v);
            int code = facing == WorldSetting.CONSTRUCT_DRAWING_FACING_NONE
                    ? ConstructDrawingRole.PARTITION.getCode()
                    : ConstructDrawingRole.WALL.getCode();

            int fromOctant = floorCells.contains(toCell(u, v)) ? WorldSetting.CONSTRUCT_DRAWING_FLOOR_OCTANTS : 0;

            for (int y = baseY + fromOctant; y <= baseY + toOctant; y++) {
                setOctant(u, y, v, code);
                setFacing(u, y, v, code, facing);
            }
        }
    }

    // Enclosure \\

    private void resolveOpenCells(ArpgObjectStruct storeyArpg) {

        barrierCells.clear();
        floorCells.clear();
        openCells.clear();
        openQueue.clear();

        for (String key : WorldSetting.CONSTRUCT_DRAWING_BARRIER_KEYS)
            collectCells(storeyArpg, key, barrierCells);

        collectCells(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_FLOORS, floorCells);

        int minU = Integer.MAX_VALUE;
        int minV = Integer.MAX_VALUE;
        int maxU = Integer.MIN_VALUE;
        int maxV = Integer.MIN_VALUE;
        IntIterator barriers = barrierCells.iterator();

        while (barriers.hasNext()) {

            int cell = barriers.nextInt();

            minU = Math.min(minU, toU(cell));
            minV = Math.min(minV, toV(cell));
            maxU = Math.max(maxU, toU(cell));
            maxV = Math.max(maxV, toV(cell));
        }

        if (minU > maxU)
            return;

        for (int u = minU - 1; u <= maxU + 1; u++) {
            openFrom(u, minV - 1, minU, minV, maxU, maxV);
            openFrom(u, maxV + 1, minU, minV, maxU, maxV);
        }

        for (int v = minV; v <= maxV; v++) {
            openFrom(minU - 1, v, minU, minV, maxU, maxV);
            openFrom(maxU + 1, v, minU, minV, maxU, maxV);
        }

        for (int i = 0; i < openQueue.size(); i++) {

            int cell = openQueue.getInt(i);
            int u = toOpenU(cell);
            int v = toOpenV(cell);

            for (int turn = 0; turn < WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT; turn++)
                openFrom(
                        u + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_X[turn],
                        v + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_Z[turn],
                        minU, minV, maxU, maxV);
        }
    }

    private void collectCells(ArpgObjectStruct storeyArpg, String key, IntOpenHashSet out) {

        ArpgBufferStruct cells = findCells(storeyArpg, key);

        if (cells == null)
            return;

        for (int i = 0; i < cells.size(); i++)
            out.add(cells.getInt(i) & WorldSetting.CONSTRUCT_DRAWING_POSITION_MASK);
    }

    private void openFrom(int u, int v, int minU, int minV, int maxU, int maxV) {

        if (u < minU - 1 || v < minV - 1 || u > maxU + 1 || v > maxV + 1)
            return;

        int cell = toOpenCell(u, v);

        if (openCells.contains(cell))
            return;

        if (u >= minU && v >= minV && u <= maxU && v <= maxV) {

            int drawnCell = toCell(u, v);

            if (barrierCells.contains(drawnCell) || floorCells.contains(drawnCell))
                return;
        }

        openCells.add(cell);
        openQueue.add(cell);
    }

    private int resolveOpenFacing(int u, int v) {

        if (openCells.isEmpty())
            return WorldSetting.CONSTRUCT_DRAWING_FACING_NONE;

        for (int turn = 0; turn < WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT; turn++)
            if (isOpen(u + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_X[turn],
                    v + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_Z[turn]))
                return WorldSetting.CONSTRUCT_DRAWING_TURN_FACINGS[turn];

        return WorldSetting.CONSTRUCT_DRAWING_FACING_NONE;
    }

    private boolean isOpen(int u, int v) {
        return openCells.contains(toOpenCell(u, v));
    }

    private int toOpenCell(int u, int v) {
        return (u + WorldSetting.CONSTRUCT_DRAWING_OPEN_BORDER)
                | ((v + WorldSetting.CONSTRUCT_DRAWING_OPEN_BORDER) << WorldSetting.CONSTRUCT_DRAWING_OPEN_BITS);
    }

    private int toOpenU(int cell) {
        return (cell & WorldSetting.CONSTRUCT_DRAWING_OPEN_MASK) - WorldSetting.CONSTRUCT_DRAWING_OPEN_BORDER;
    }

    private int toOpenV(int cell) {
        return (cell >>> WorldSetting.CONSTRUCT_DRAWING_OPEN_BITS) - WorldSetting.CONSTRUCT_DRAWING_OPEN_BORDER;
    }

    // Stairs \\

    private void layStairs(ArpgObjectStruct storeyArpg, int baseY, String constructName) {

        ArpgBufferStruct stairs = findCells(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_STAIRS);

        if (stairs == null)
            return;

        int run = WorldSetting.CONSTRUCT_DRAWING_STOREY_OCTANTS;
        int floor = WorldSetting.CONSTRUCT_DRAWING_FLOOR_OCTANTS;
        int code = ConstructDrawingRole.STAIR.getCode();

        for (int i = 0; i < stairs.size(); i++) {

            int stair = stairs.getInt(i);
            int turn = validateTurn(toData(stair), constructName);
            int stepX = WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_X[turn];
            int stepZ = WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_Z[turn];

            for (int across = 0; across < WorldSetting.CONSTRUCT_DRAWING_STAIR_WIDTH_OCTANTS; across++)
                for (int along = -WorldSetting.CONSTRUCT_DRAWING_STAIR_HEADROOM_OCTANTS; along < run; along++) {

                    int u = toU(stair) + stepX * along - stepZ * across;
                    int v = toV(stair) + stepZ * along + stepX * across;

                    for (int y = baseY + run; along < run - 1 && y < baseY + run + floor; y++)
                        setOctant(u, y, v, 0);

                    for (int y = baseY + floor; along >= 0 && y <= baseY + floor + along; y++)
                        setOctant(u, y, v, code);
                }
        }
    }

    // Roofs \\

    private void layRoofs(ArpgObjectStruct storeyArpg, int baseY, String constructName) {

        if (!ArpgUtility.hasArray(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_ROOFS))
            return;

        for (ArpgElementStruct element : storeyArpg.getAsArray(WorldSetting.CONSTRUCT_DRAWING_KEY_ROOFS)) {

            ArpgObjectStruct roofArpg = element.getAsObject();
            ConstructRoofKind kind = ArpgUtility.getEnum(roofArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_KIND,
                    ConstructRoofKind.class,
                    ConstructRoofKind.GABLE);
            float pitch = ArpgUtility.getFloat(roofArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_PITCH,
                    WorldSetting.CONSTRUCT_DRAWING_DEFAULT_PITCH);
            int turn = validateTurn(ArpgUtility.getInt(roofArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_TURN, 0),
                    constructName);
            ArpgBufferStruct cells = ArpgUtility.validateBuffer(roofArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_CELLS,
                    ArpgBufferType.INT32);

            if (pitch < WorldSetting.CONSTRUCT_DRAWING_MIN_PITCH || pitch > WorldSetting.CONSTRUCT_DRAWING_MAX_PITCH)
                throwException("Construct \"" + constructName + "\" draws a roof of pitch " + pitch + " — a roof "
                        + "rises from " + WorldSetting.CONSTRUCT_DRAWING_MIN_PITCH + " to "
                        + WorldSetting.CONSTRUCT_DRAWING_MAX_PITCH + " octants for every octant it runs.");

            roofCells.clear();

            for (int i = 0; i < cells.size(); i++)
                roofCells.add(cells.getInt(i) & WorldSetting.CONSTRUCT_DRAWING_POSITION_MASK);

            int fill = Math.max(0, (int) Math.ceil(pitch) - 1);

            for (int i = 0; i < cells.size(); i++)
                layRoofCell(
                        cells.getInt(i) & WorldSetting.CONSTRUCT_DRAWING_POSITION_MASK,
                        kind, turn, pitch, fill, baseY);
        }
    }

    private void layRoofCell(int cell, ConstructRoofKind kind, int turn, float pitch, int fill, int baseY) {

        int u = toU(cell);
        int v = toV(cell);
        int height = (int) (resolveRoofDistance(u, v, kind, turn) * pitch);
        int top = baseY + height;
        int roofCode = ConstructDrawingRole.ROOF.getCode();

        for (int y = Math.max(baseY, top - fill); y <= top; y++) {
            setOctant(u, y, v, roofCode);
            setFacing(u, y, v, roofCode, resolveRidgeFacing(u, y, v, roofCode));
        }

        int edgeFacing = resolveRoofEdgeFacing(u, v);

        if (edgeFacing == WorldSetting.CONSTRUCT_DRAWING_FACING_NONE)
            return;

        int wallCode = ConstructDrawingRole.WALL.getCode();

        for (int y = baseY; y < top - fill; y++) {
            setOctant(u, y, v, wallCode);
            setFacing(u, y, v, wallCode, edgeFacing);
        }
    }

    private int resolveRoofDistance(int u, int v, ConstructRoofKind kind, int turn) {

        int distance = kind.getSlopeCount() == 0 ? 0 : Integer.MAX_VALUE;

        roofFacing = WorldSetting.CONSTRUCT_DRAWING_FACING_NONE;

        for (int i = 0; i < kind.getSlopeCount(); i++) {

            int slopeTurn = (turn + kind.getSlopeTurn(i)) % WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT;
            int stepX = WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_X[slopeTurn];
            int stepZ = WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_Z[slopeTurn];
            int steps = 0;

            while (steps < distance && roofCells.contains(toCell(u + stepX * (steps + 1), v + stepZ * (steps + 1))))
                steps++;

            if (steps < distance)
                roofFacing = WorldSetting.CONSTRUCT_DRAWING_TURN_FACINGS[slopeTurn];

            distance = Math.min(distance, steps);
        }

        return distance;
    }

    private int resolveRidgeFacing(int u, int y, int v, int roofCode) {

        int laidFacing = getFacing(Coordinate3Long.pack(u >> 1, y >> 1, v >> 1), roofCode);

        if (laidFacing == WorldSetting.CONSTRUCT_DRAWING_FACING_NONE)
            return roofFacing;

        return Math.abs(laidFacing - roofFacing) == EngineSetting.HALF_TURN_QUARTERS
                ? laidFacing % WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT + 1
                : laidFacing;
    }

    private int resolveRoofEdgeFacing(int u, int v) {

        for (int turn = 0; turn < WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT; turn++)
            if (!roofCells.contains(toCell(
                    u + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_X[turn],
                    v + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_Z[turn])))
                return WorldSetting.CONSTRUCT_DRAWING_TURN_FACINGS[turn];

        return WorldSetting.CONSTRUCT_DRAWING_FACING_NONE;
    }

    // Wear \\

    private void wear(ArpgObjectStruct storeyArpg, int baseY, boolean last, long seed) {

        ArpgBufferStruct worn = findCells(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_WEAR);

        if (worn == null)
            return;

        int storeyHeight = WorldSetting.CONSTRUCT_DRAWING_STOREY_OCTANTS;
        int topY = last ? topOctantY : baseY + storeyHeight - 1;

        for (int i = 0; i < worn.size(); i++) {

            int cell = worn.getInt(i);
            int u = toU(cell);
            int v = toV(cell);
            float amount = (float) toData(cell) / WorldSetting.CONSTRUCT_DRAWING_WEAR_MAX;
            long cellSeed = BiomeFieldUtility.hashCell(seed, u, v);

            for (int y = baseY; y <= topY; y++) {

                float rise = Math.min(1f, (float) (y - baseY) / (storeyHeight - 1));
                float chance = amount * (WorldSetting.CONSTRUCT_DRAWING_WEAR_FLOOR_SHARE
                        + WorldSetting.CONSTRUCT_DRAWING_WEAR_HEIGHT_SHARE * rise);

                if (BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(cellSeed, y, 0)) < chance)
                    setOctant(u, y, v, 0);
            }
        }
    }

    // Furniture \\

    void collectFurniture(
            ArpgObjectStruct drawingArpg,
            String constructName,
            int[] origin,
            ObjectArrayList<FurnishingSlotStruct> out) {

        ArpgArrayStruct storeysArpg = ArpgUtility.validateArray(drawingArpg,
                WorldSetting.CONSTRUCT_DRAWING_KEY_STOREYS);
        int octantSubVoxels = EngineSetting.SUB_VOXEL_RESOLUTION / EngineSetting.SUB_BLOCK_DIVISIONS;

        for (int storey = 0; storey < storeysArpg.size(); storey++) {

            ArpgObjectStruct storeyArpg = storeysArpg.get(storey).getAsObject();

            if (!ArpgUtility.hasArray(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_FURNITURE))
                continue;

            int floorY = toBaseY(storey) + WorldSetting.CONSTRUCT_DRAWING_FLOOR_OCTANTS;

            for (ArpgElementStruct element : storeyArpg.getAsArray(WorldSetting.CONSTRUCT_DRAWING_KEY_FURNITURE)) {

                ArpgObjectStruct pieceArpg = element.getAsObject();
                int cell = ArpgUtility.validateInt(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_CELL);

                out.add(FurnishingArpgUtility.createSlot(
                        constructName,
                        ArpgUtility.validateString(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_FURNISHING),
                        toU(cell) * octantSubVoxels - origin[EngineSetting.AXIS_X] * EngineSetting.SUB_VOXEL_RESOLUTION,
                        floorY * octantSubVoxels - origin[EngineSetting.AXIS_Y] * EngineSetting.SUB_VOXEL_RESOLUTION,
                        toV(cell) * octantSubVoxels - origin[EngineSetting.AXIS_Z] * EngineSetting.SUB_VOXEL_RESOLUTION,
                        ArpgUtility.getInt(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_SPIN, 0),
                        ArpgUtility.getFloat(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_CHANCE, 1f),
                        ArpgUtility.getString(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_LOOT,
                        LootSetting.LOOT_TABLE_NAME_NONE),
                        fillingManager.getFillingIDFromFillingName(ArpgUtility.getString(
                                pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_FILLING,
                                FurnishingSetting.FILLING_NAME_NONE)),
                        furnishingManager,
                        lootTableManager));
            }
        }
    }

    // Octants \\

    private void setOctant(int u, int y, int v, int code) {

        long block = Coordinate3Long.pack(u >> 1, y >> 1, v >> 1);
        int shift = SubBlockUtility.getOctant(u & 1, y & 1, v & 1) * WorldSetting.CONSTRUCT_DRAWING_ROLE_BITS;
        int octants = (block2Octants.get(block) & ~(WorldSetting.CONSTRUCT_DRAWING_ROLE_MASK << shift))
                | (code << shift);

        if (octants == 0) {
            block2Octants.remove(block);
            return;
        }

        block2Octants.put(block, octants);
        topOctantY = Math.max(topOctantY, y);
    }

    private void setFacing(int u, int y, int v, int code, int facing) {

        long block = Coordinate3Long.pack(u >> 1, y >> 1, v >> 1);
        int shift = (code - 1) * WorldSetting.CONSTRUCT_DRAWING_FACING_BITS;

        block2Facings.put(block, (block2Facings.get(block) & ~(WorldSetting.CONSTRUCT_DRAWING_FACING_MASK << shift))
                | (facing << shift));
    }

    // Cells \\

    private ArpgBufferStruct findCells(ArpgObjectStruct storeyArpg, String key) {
        return ArpgUtility.hasBuffer(storeyArpg, key)
                ? ArpgUtility.validateBuffer(storeyArpg, key, ArpgBufferType.INT32)
                : null;
    }

    private int validateTurn(int turn, String constructName) {

        if (turn < 0 || turn >= WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT)
            throwException("Construct \"" + constructName + "\" draws something turned " + turn
                    + " quarter turns, outside 0 to " + (WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT - 1) + ".");

        return turn;
    }

    int getFacing(long block, int code) {
        return (block2Facings.get(block) >>> ((code - 1) * WorldSetting.CONSTRUCT_DRAWING_FACING_BITS))
                & WorldSetting.CONSTRUCT_DRAWING_FACING_MASK;
    }

    private int toU(int cell) {
        return cell & WorldSetting.CONSTRUCT_DRAWING_CELL_MASK;
    }

    private int toV(int cell) {
        return (cell >>> WorldSetting.CONSTRUCT_DRAWING_CELL_BITS) & WorldSetting.CONSTRUCT_DRAWING_CELL_MASK;
    }

    private int toData(int cell) {
        return (cell >>> WorldSetting.CONSTRUCT_DRAWING_DATA_SHIFT) & WorldSetting.CONSTRUCT_DRAWING_DATA_MASK;
    }

    private int toCell(int u, int v) {

        int cellMask = WorldSetting.CONSTRUCT_DRAWING_CELL_MASK;

        if (u < 0 || v < 0 || u > cellMask || v > cellMask)
            return EngineSetting.INDEX_NOT_FOUND;

        return u | (v << WorldSetting.CONSTRUCT_DRAWING_CELL_BITS);
    }
}
