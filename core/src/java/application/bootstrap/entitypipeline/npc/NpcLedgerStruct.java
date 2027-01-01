package application.bootstrap.entitypipeline.npc;

import java.util.Arrays;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.furnishingpipeline.FurnishingSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NpcLedgerStruct extends StructPackage {

    /*
     * Everything one home's household keeps through one tenure, as
     * NpcManager derives it from the home's tenures, as packed component arrays
     * in the order each thing came: its possession, its unit (its place
     * among those of its kind the household has needed at once), how many
     * times that unit was got before, its identity, the day it came and the
     * day it went (worn out, or the home passed to a newcomer).
     * Beside each, while the home is in the world: whether it was among the
     * things its house was last laid out with, the world item it stands as
     * (none while it does not) and last stood as, so a thing out in somebody's
     * hand still has a place it belongs, the filling of the place it stands at
     * and what lies on it by that, the resident holding it in its hand
     * (none where unheld) and the members it serves by identity — the seats of
     * a bed, say. The derived part is kept while the home is in the same
     * tenure and made again for the next; the rest is let go with the home.
     */

    // Built
    private int tenure;
    private boolean stood;

    // Entries
    private int count;
    private short[] possessionIDs;
    private int[] units;
    private int[] serials;
    private long[] identities;
    private double[] fromDays;
    private double[] toDays;

    // Standing
    private boolean[] laid;
    private WorldItemInstance[] items;
    private WorldItemInstance[] stoodItems;
    private int[] holders;

    // Filling
    private short[] fillings;
    private ObjectArrayList<WorldItemInstance>[] fills;

    // Seats
    private int[] seatStarts;
    private int[] seatCounts;
    private LongArrayList seats;

    // Constructor \\

    public NpcLedgerStruct() {

        // Seats
        this.seats = new LongArrayList();

        allocate(EntitySetting.NPC_HOUSEHOLD_MAX);
    }

    @SuppressWarnings("unchecked")
    private void allocate(int capacity) {

        this.possessionIDs = possessionIDs == null ? new short[capacity] : Arrays.copyOf(possessionIDs, capacity);
        this.units = units == null ? new int[capacity] : Arrays.copyOf(units, capacity);
        this.serials = serials == null ? new int[capacity] : Arrays.copyOf(serials, capacity);
        this.identities = identities == null ? new long[capacity] : Arrays.copyOf(identities, capacity);
        this.fromDays = fromDays == null ? new double[capacity] : Arrays.copyOf(fromDays, capacity);
        this.toDays = toDays == null ? new double[capacity] : Arrays.copyOf(toDays, capacity);
        this.laid = laid == null ? new boolean[capacity] : Arrays.copyOf(laid, capacity);
        this.items = items == null ? new WorldItemInstance[capacity] : Arrays.copyOf(items, capacity);
        this.stoodItems = stoodItems == null
                ? new WorldItemInstance[capacity] : Arrays.copyOf(stoodItems, capacity);
        this.holders = holders == null ? new int[capacity] : Arrays.copyOf(holders, capacity);
        this.fillings = fillings == null ? new short[capacity] : Arrays.copyOf(fillings, capacity);
        this.fills = fills == null ? new ObjectArrayList[capacity] : Arrays.copyOf(fills, capacity);
        this.seatStarts = seatStarts == null ? new int[capacity] : Arrays.copyOf(seatStarts, capacity);
        this.seatCounts = seatCounts == null ? new int[capacity] : Arrays.copyOf(seatCounts, capacity);
    }

    // Build \\

    public void begin(int tenure) {

        Arrays.fill(items, 0, count, null);
        Arrays.fill(stoodItems, 0, count, null);
        Arrays.fill(fills, 0, count, null);
        this.tenure = tenure;
        this.count = 0;
        this.stood = false;
        seats.clear();
    }

    public void add(short possessionID, int unit, int serial, long identity, double fromDay, double toDay) {

        if (count == possessionIDs.length)
            allocate(possessionIDs.length * EntitySetting.NPC_TABLE_GROWTH_FACTOR);

        int index = count++;

        laid[index] = false;
        items[index] = null;
        stoodItems[index] = null;
        holders[index] = EntitySetting.NPC_LEDGER_HOLDER_NONE;
        seatStarts[index] = 0;
        seatCounts[index] = 0;

        while (index > 0 && fromDays[index - 1] > fromDay) {
            move(index - 1, index);
            index--;
        }

        fillings[index] = FurnishingSetting.FILLING_NONE;
        fills[index] = null;
        possessionIDs[index] = possessionID;
        units[index] = unit;
        serials[index] = serial;
        identities[index] = identity;
        fromDays[index] = fromDay;
        toDays[index] = toDay;
    }

    public void meet(short possessionID, int unit, int serial, long identity, double fromDay, double toDay) {

        for (int entry = count - 1; entry >= 0 && fromDays[entry] > fromDay; entry--)
            if (identities[entry] == identity)
                drop(entry);

        add(possessionID, unit, serial, identity, fromDay, toDay);
    }

    private void drop(int entry) {

        for (int i = entry; i < count - 1; i++)
            move(i + 1, i);

        count--;
    }

    private void move(int from, int to) {

        fillings[to] = fillings[from];
        fills[to] = fills[from];
        possessionIDs[to] = possessionIDs[from];
        units[to] = units[from];
        serials[to] = serials[from];
        identities[to] = identities[from];
        fromDays[to] = fromDays[from];
        toDays[to] = toDays[from];
    }

    // Seats \\

    public void clearSeats() {

        seats.clear();
        Arrays.fill(seatCounts, 0, count, 0);
    }

    public void seat(int entry, long identity) {

        if (seatCounts[entry] == 0)
            seatStarts[entry] = seats.size();

        seats.add(identity);
        seatCounts[entry]++;
    }

    public boolean isSeated(int entry, long identity) {

        int start = seatStarts[entry];

        for (int i = 0; i < seatCounts[entry]; i++)
            if (seats.getLong(start + i) == identity)
                return true;

        return false;
    }

    public long getSeated(int entry, int seat) {
        return seats.getLong(seatStarts[entry] + seat);
    }

    public int getSeatCount(int entry) {
        return seatCounts[entry];
    }

    // Standing \\

    public void setLaid(int entry, boolean laid) {
        this.laid[entry] = laid;
    }

    public void setItem(int entry, WorldItemInstance worldItemInstance) {

        items[entry] = worldItemInstance;

        if (worldItemInstance != null)
            stoodItems[entry] = worldItemInstance;
    }

    public void setHolder(int entry, int holder) {
        holders[entry] = holder;
    }

    public void setStood(boolean stood) {
        this.stood = stood;
    }

    // Accessible \\

    public int getTenure() {
        return tenure;
    }

    public boolean isStood() {
        return stood;
    }

    public int getCount() {
        return count;
    }

    public short getPossessionID(int entry) {
        return possessionIDs[entry];
    }

    public int getUnit(int entry) {
        return units[entry];
    }

    public void setFilling(int entry, short fillingID) {
        fillings[entry] = fillingID;
    }

    public short getFilling(int entry) {
        return fillings[entry];
    }

    public void addFill(int entry, WorldItemInstance worldItemInstance) {

        if (fills[entry] == null)
            fills[entry] = new ObjectArrayList<>();

        fills[entry].add(worldItemInstance);
    }

    public ObjectArrayList<WorldItemInstance> getFills(int entry) {
        return fills[entry];
    }

    public int getSerial(int entry) {
        return serials[entry];
    }

    public long getIdentity(int entry) {
        return identities[entry];
    }

    public double getFromDay(int entry) {
        return fromDays[entry];
    }

    public double getToDay(int entry) {
        return toDays[entry];
    }

    public boolean isKeptOn(int entry, double day) {
        return fromDays[entry] <= day && day < toDays[entry];
    }

    public boolean isLaid(int entry) {
        return laid[entry];
    }

    public WorldItemInstance getItem(int entry) {
        return items[entry];
    }

    public WorldItemInstance getStood(int entry) {
        return stoodItems[entry];
    }

    public int getHolder(int entry) {
        return holders[entry];
    }

    public boolean isAnyHeld() {

        for (int entry = 0; entry < count; entry++)
            if (holders[entry] != EntitySetting.NPC_LEDGER_HOLDER_NONE)
                return true;

        return false;
    }
}
