package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.furnishingpipeline.util.FurnishingArpgUtility;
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
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructDrawingBranch extends BranchPackage {

    /*
     * Builds a construct drawn at the land drafting table. A drawing is a
     * stack of storeys, each CONSTRUCT_DRAWING_STOREY_OCTANTS octants high,
     * whose cells are packed octants across and along: floors laid at the
     * storey's foot, full and half walls and railings raised on it, windows
     * glazed into walls, doorways cut through them, stairs climbing one
     * storey the way they turn with the floor above opened over their run,
     * roofs raised over the storey from its top in their shape and pitch,
     * their raised edges walled down to it as gables, and wear crumbling a
     * storey cell by cell, the higher the likelier. Nothing is required of a
     * drawing: whatever is drawn is built, so a ruin is drawn as one. Every
     * octant is laid by role into one map of blocks, four bits to an octant,
     * which ConstructBuilder turns into blocks of the drawing's materials;
     * wear is drawn from the construct's name seed, so a construct crumbles
     * the same way every time it is built. Its furniture stands on the floor
     * of its storey. Bootstrap-only.
     */

    // Internal
    private FurnishingManager furnishingManager;
    private LootTableManager lootTableManager;

    // Octants — every block's eight octants as role codes, four bits to an octant
    private Long2IntOpenHashMap block2Octants;
    private int topOctantY;

    // Roof — the cells of the roof being raised
    private IntOpenHashSet roofCells;

    // Base \\

    @Override
    protected void create() {

        // Octants
        this.block2Octants = new Long2IntOpenHashMap();

        // Roof
        this.roofCells = new IntOpenHashSet();
    }

    @Override
    protected void get() {

        // Internal
        this.furnishingManager = get(FurnishingManager.class);
        this.lootTableManager = get(LootTableManager.class);
    }

    // Lay \\

    // Every octant a drawing builds, by role, keyed by its block in drawing blocks; read before the next drawing
    Long2IntOpenHashMap lay(ArpgObjectStruct drawingArpg, String constructName, long nameSeed) {

        ArpgArrayStruct storeysArpg = ArpgUtility.validateArray(drawingArpg, "storeys");
        int storeyCount = storeysArpg.size();

        block2Octants.clear();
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

        layColumns(storeyArpg, "floors", baseY, 0, 0, ConstructDrawingRole.FLOOR.getCode());
        layColumns(storeyArpg, "walls", baseY, 1, storeyTop, ConstructDrawingRole.WALL.getCode());
        layColumns(storeyArpg, "half_walls", baseY, 1, WorldSetting.CONSTRUCT_DRAWING_HALF_WALL_OCTANTS,
                ConstructDrawingRole.WALL.getCode());
        layColumns(storeyArpg, "railings", baseY, 1, WorldSetting.CONSTRUCT_DRAWING_RAILING_OCTANTS,
                ConstructDrawingRole.BEAM.getCode());
        layColumns(storeyArpg, "windows", baseY, WorldSetting.CONSTRUCT_DRAWING_WINDOW_SILL_OCTANT,
                WorldSetting.CONSTRUCT_DRAWING_WINDOW_TOP_OCTANT, ConstructDrawingRole.WINDOW.getCode());
        layColumns(storeyArpg, "doorways", baseY, 1, WorldSetting.CONSTRUCT_DRAWING_DOORWAY_OCTANTS, 0);
    }

    // Lays a role, or none, into every listed cell from one height above the storey's floor to another, both included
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

    // Stairs \\

    // Each stair climbs one storey from its foot the way it turns, two octants wide, the floor above opened over its
    // run and its headroom behind
    private void layStairs(ArpgObjectStruct storeyArpg, int baseY, String constructName) {

        ArpgBufferStruct stairs = findCells(storeyArpg, "stairs");

        if (stairs == null)
            return;

        int run = WorldSetting.CONSTRUCT_DRAWING_STOREY_OCTANTS;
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

                    if (along < run - 1)
                        setOctant(u, baseY + run, v, 0);

                    for (int y = baseY + 1; along >= 0 && y <= baseY + 1 + along; y++)
                        setOctant(u, y, v, code);
                }
        }
    }

    // Roofs \\

    // Raises every roof drawn over a storey from the storey's top: each cell lifted by its pitch for every cell it lies
    // from the nearest edge it slopes to, the step between cells filled, and every raised edge walled down as a gable
    private void layRoofs(ArpgObjectStruct storeyArpg, int baseY, String constructName) {

        if (!ArpgUtility.hasArray(storeyArpg, "roofs"))
            return;

        for (ArpgElementStruct element : storeyArpg.getAsArray("roofs")) {

            ArpgObjectStruct roofArpg = element.getAsObject();
            ConstructRoofKind kind = ArpgUtility.getEnum(roofArpg, "kind", ConstructRoofKind.class,
                    ConstructRoofKind.GABLE);
            float pitch = ArpgUtility.getFloat(roofArpg, "pitch", WorldSetting.CONSTRUCT_DRAWING_DEFAULT_PITCH);
            int turn = validateTurn(ArpgUtility.getInt(roofArpg, "turn", 0), constructName);
            ArpgBufferStruct cells = ArpgUtility.validateBuffer(roofArpg, "cells", ArpgBufferType.INT32);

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

        for (int y = Math.max(baseY, top - fill); y <= top; y++)
            setOctant(u, y, v, roofCode);

        if (!isRoofEdge(u, v))
            return;

        int wallCode = ConstructDrawingRole.WALL.getCode();

        for (int y = baseY; y < top - fill; y++)
            setOctant(u, y, v, wallCode);
    }

    // Cells from a roof cell to the nearest edge it slopes down to, none for a roof that never slopes
    private int resolveRoofDistance(int u, int v, ConstructRoofKind kind, int turn) {

        int distance = kind.getSlopeCount() == 0 ? 0 : Integer.MAX_VALUE;

        for (int i = 0; i < kind.getSlopeCount(); i++) {

            int slopeTurn = (turn + kind.getSlopeTurn(i)) % WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT;
            int stepX = WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_X[slopeTurn];
            int stepZ = WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_Z[slopeTurn];
            int steps = 0;

            while (steps < distance && roofCells.contains(toCell(u + stepX * (steps + 1), v + stepZ * (steps + 1))))
                steps++;

            distance = Math.min(distance, steps);
        }

        return distance;
    }

    private boolean isRoofEdge(int u, int v) {

        for (int turn = 0; turn < WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT; turn++)
            if (!roofCells.contains(toCell(
                    u + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_X[turn],
                    v + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_Z[turn])))
                return true;

        return false;
    }

    // Wear \\

    // Crumbles every worn cell of a storey, from its floor to the next storey's, or to the top on the last storey:
    // each octant taken by the cell's wear, least at the floor and most at the top
    private void wear(ArpgObjectStruct storeyArpg, int baseY, boolean last, long seed) {

        ArpgBufferStruct worn = findCells(storeyArpg, "wear");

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

    // Every piece of furniture drawn, standing on its storey's floor, its corner in the construct's sub-voxels about
    // the origin
    void collectFurniture(
            ArpgObjectStruct drawingArpg,
            String constructName,
            int[] origin,
            ObjectArrayList<FurnishingSlotStruct> out) {

        ArpgArrayStruct storeysArpg = ArpgUtility.validateArray(drawingArpg, "storeys");
        int octantSubVoxels = EngineSetting.SUB_VOXEL_RESOLUTION / EngineSetting.SUB_BLOCK_DIVISIONS;

        for (int storey = 0; storey < storeysArpg.size(); storey++) {

            ArpgObjectStruct storeyArpg = storeysArpg.get(storey).getAsObject();

            if (!ArpgUtility.hasArray(storeyArpg, "furniture"))
                continue;

            int floorY = toBaseY(storey) + 1;

            for (ArpgElementStruct element : storeyArpg.getAsArray("furniture")) {

                ArpgObjectStruct pieceArpg = element.getAsObject();
                int cell = ArpgUtility.validateInt(pieceArpg, "cell");

                out.add(FurnishingArpgUtility.createSlot(
                        constructName,
                        ArpgUtility.validateString(pieceArpg, "furnishing"),
                        toU(cell) * octantSubVoxels - origin[0] * EngineSetting.SUB_VOXEL_RESOLUTION,
                        floorY * octantSubVoxels - origin[1] * EngineSetting.SUB_VOXEL_RESOLUTION,
                        toV(cell) * octantSubVoxels - origin[2] * EngineSetting.SUB_VOXEL_RESOLUTION,
                        ArpgUtility.getInt(pieceArpg, "spin", 0),
                        ArpgUtility.getFloat(pieceArpg, "chance", 1f),
                        ArpgUtility.getString(pieceArpg, "loot", EngineSetting.LOOT_TABLE_NAME_NONE),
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

    private int toU(int cell) {
        return cell & WorldSetting.CONSTRUCT_DRAWING_CELL_MASK;
    }

    private int toV(int cell) {
        return (cell >>> WorldSetting.CONSTRUCT_DRAWING_CELL_BITS) & WorldSetting.CONSTRUCT_DRAWING_CELL_MASK;
    }

    private int toData(int cell) {
        return (cell >>> WorldSetting.CONSTRUCT_DRAWING_DATA_SHIFT) & WorldSetting.CONSTRUCT_DRAWING_DATA_MASK;
    }

    // A cell off the drawing's edge packs to none the drawing holds
    private int toCell(int u, int v) {

        int cellMask = WorldSetting.CONSTRUCT_DRAWING_CELL_MASK;

        if (u < 0 || v < 0 || u > cellMask || v > cellMask)
            return EngineSetting.INDEX_NOT_FOUND;

        return u | (v << WorldSetting.CONSTRUCT_DRAWING_CELL_BITS);
    }
}
