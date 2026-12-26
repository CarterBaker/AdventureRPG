package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.EntitySetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;

public class NpcSpotStruct extends StructPackage {

    /*
     * Who has which spot at one place through one activity slot, as NpcSpotBranch works it out once for all of them:
     * the columns one can stand on there, in the frame of the place's own chunk, and everybody whose day has them there
     * at any time of the slot, a row to each station they keep, in the order they choose. A row holds whose it is, the
     * window its station starts at, what it makes for there, the thing it uses and then what it was given: the column
     * it stands on, how manieth it is among those who wander, and the seat it has on a thing that seats several, none
     * when that is full. The columns nobody stands on are left to those who wander. The spots are whole once everybody
     * who could be there is in the world, and are worked out again while they are not.
     */

    // Identity
    private long slotStart;
    private long frameChunkCoordinate;
    private boolean whole;

    // Columns
    private final LongArrayList columns;
    private final LongArrayList freeColumns;

    // Rows
    private final LongArrayList identities;
    private final LongArrayList startWindows;
    private final IntArrayList orders;
    private final IntArrayList entries;
    private final FloatArrayList aims;
    private final IntArrayList spots;
    private final IntArrayList seats;
    private int wandererCount;

    // Constructor \\

    public NpcSpotStruct() {

        // Columns
        this.columns = new LongArrayList();
        this.freeColumns = new LongArrayList();

        // Rows
        this.identities = new LongArrayList();
        this.startWindows = new LongArrayList();
        this.orders = new IntArrayList();
        this.entries = new IntArrayList();
        this.aims = new FloatArrayList();
        this.spots = new IntArrayList();
        this.seats = new IntArrayList();
    }

    // Management \\

    public void begin(long slotStart, long frameChunkCoordinate, boolean whole) {

        this.slotStart = slotStart;
        this.frameChunkCoordinate = frameChunkCoordinate;
        this.whole = whole;
        this.wandererCount = 0;
        columns.clear();
        freeColumns.clear();
        identities.clear();
        startWindows.clear();
        orders.clear();
        entries.clear();
        aims.clear();
        spots.clear();
        seats.clear();
    }

    public void add(long identity, long startWindow, int order, int entry, float aimX, float aimY, float aimZ) {

        int row = identities.size();

        while (row > 0 && isBefore(order, identity, startWindow, row - 1))
            row--;

        identities.add(row, identity);
        startWindows.add(row, startWindow);
        orders.add(row, order);
        entries.add(row, entry);
        aims.add(row * EngineSetting.AXIS_COUNT, aimX);
        aims.add(row * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y, aimY);
        aims.add(row * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z, aimZ);
        spots.add(EntitySetting.NPC_SPOT_NONE);
        seats.add(EntitySetting.NPC_SPOT_NONE);
    }

    private boolean isBefore(int order, long identity, long startWindow, int row) {

        if (order != orders.getInt(row))
            return order < orders.getInt(row);

        return identity != identities.getLong(row) ? identity < identities.getLong(row)
                : startWindow < startWindows.getLong(row);
    }

    public void give(int row, int spot, int seat) {

        spots.set(row, spot);
        seats.set(row, seat);
    }

    public void giveWander(int row) {
        spots.set(row, wandererCount++);
    }

    // Accessible \\

    public boolean holds(long slotStart) {
        return this.slotStart == slotStart;
    }

    public long getSlotStart() {
        return slotStart;
    }

    public long getFrameChunkCoordinate() {
        return frameChunkCoordinate;
    }

    public boolean isWhole() {
        return whole;
    }

    public LongArrayList getColumns() {
        return columns;
    }

    public LongArrayList getFreeColumns() {
        return freeColumns;
    }

    public int getRowCount() {
        return identities.size();
    }

    public int findRow(long identity, long startWindow) {

        for (int row = 0; row < identities.size(); row++)
            if (identities.getLong(row) == identity && startWindows.getLong(row) == startWindow)
                return row;

        return EntitySetting.NPC_SPOT_NONE;
    }

    public long getIdentity(int row) {
        return identities.getLong(row);
    }

    public int getOrder(int row) {
        return orders.getInt(row);
    }

    public int getEntry(int row) {
        return entries.getInt(row);
    }

    public Vector3 getAim(int row, Vector3 out) {
        return out.set(
                aims.getFloat(row * EngineSetting.AXIS_COUNT),
                aims.getFloat(row * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y),
                aims.getFloat(row * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z));
    }

    public int getSpot(int row) {
        return spots.getInt(row);
    }

    public int getSeat(int row) {
        return seats.getInt(row);
    }

    public int getWandererCount() {
        return wandererCount;
    }
}
