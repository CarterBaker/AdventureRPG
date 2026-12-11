package application.bootstrap.entitypipeline.npc;

import java.util.Arrays;

import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.LongArrayList;

public class NpcLedgerStruct extends StructPackage {

    /*
     * Everything one home's household has kept since the world began, as
     * NpcManager derives it from the home's line, as packed component arrays
     * in the order each thing came: its possession, its unit (its place
     * among those of its kind the household has needed at once), how many
     * times that unit was got before, its identity, the day it came and the
     * day it went (worn out, or the line that kept it ended with no heir).
     * Beside each, while the home is in the world: the world item it stands
     * as (none while it does not), the resident holding it in its hand
     * (NONE for none) and the members it serves by identity — the seats of
     * a bed, say. The derived part is kept for the session and made again
     * only when the line is walked a generation further; the rest is let go
     * with the home.
     */

    // Sentinel
    public static final int NONE = -1;

    // Built — how many generations of the line the ledger was walked from, and whether its home has been stood since
    // it came into the world
    private int generationCount;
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
    private WorldItemInstance[] items;
    private int[] holders;

    // Seats — the members each entry serves, a run of identities to each
    private int[] seatStarts;
    private int[] seatCounts;
    private LongArrayList seats;

    // Constructor \\

    public NpcLedgerStruct() {

        // Seats
        this.seats = new LongArrayList();

        allocate(EngineSetting.NPC_HOUSEHOLD_MAX);
    }

    private void allocate(int capacity) {
        this.possessionIDs = possessionIDs == null ? new short[capacity] : Arrays.copyOf(possessionIDs, capacity);
        this.units = units == null ? new int[capacity] : Arrays.copyOf(units, capacity);
        this.serials = serials == null ? new int[capacity] : Arrays.copyOf(serials, capacity);
        this.identities = identities == null ? new long[capacity] : Arrays.copyOf(identities, capacity);
        this.fromDays = fromDays == null ? new double[capacity] : Arrays.copyOf(fromDays, capacity);
        this.toDays = toDays == null ? new double[capacity] : Arrays.copyOf(toDays, capacity);
        this.items = items == null ? new WorldItemInstance[capacity] : Arrays.copyOf(items, capacity);
        this.holders = holders == null ? new int[capacity] : Arrays.copyOf(holders, capacity);
        this.seatStarts = seatStarts == null ? new int[capacity] : Arrays.copyOf(seatStarts, capacity);
        this.seatCounts = seatCounts == null ? new int[capacity] : Arrays.copyOf(seatCounts, capacity);
    }

    // Build \\

    // Every entry let go, to be walked again from a line of so many generations
    public void begin(int walkedGenerations) {
        Arrays.fill(items, 0, count, null);
        this.generationCount = walkedGenerations;
        this.count = 0;
        this.stood = false;
        seats.clear();
    }

    // One thing kept from a day until another, laid in the order things came
    public void add(short possessionID, int unit, int serial, long identity, double fromDay, double toDay) {

        if (count == possessionIDs.length)
            allocate(possessionIDs.length * 2);

        int index = count++;

        while (index > 0 && fromDays[index - 1] > fromDay) {
            move(index - 1, index);
            index--;
        }

        possessionIDs[index] = possessionID;
        units[index] = unit;
        serials[index] = serial;
        identities[index] = identity;
        fromDays[index] = fromDay;
        toDays[index] = toDay;
        items[index] = null;
        holders[index] = NONE;
        seatStarts[index] = 0;
        seatCounts[index] = 0;
    }

    private void move(int from, int to) {
        possessionIDs[to] = possessionIDs[from];
        units[to] = units[from];
        serials[to] = serials[from];
        identities[to] = identities[from];
        fromDays[to] = fromDays[from];
        toDays[to] = toDays[from];
    }

    // Seats \\

    // Every seat let go, to be given again as the household stands
    public void clearSeats() {
        seats.clear();
        Arrays.fill(seatCounts, 0, count, 0);
    }

    // A member seated at an entry; every seat of one entry is given before the next's
    public void seat(int entry, long identity) {

        if (seatCounts[entry] == 0)
            seatStarts[entry] = seats.size();

        seats.add(identity);
        seatCounts[entry]++;
    }

    // True when an entry serves the member of an identity
    public boolean isSeated(int entry, long identity) {

        int start = seatStarts[entry];

        for (int i = 0; i < seatCounts[entry]; i++)
            if (seats.getLong(start + i) == identity)
                return true;

        return false;
    }

    public int getSeatCount(int entry) {
        return seatCounts[entry];
    }

    // Standing \\

    public void setItem(int entry, WorldItemInstance item) {
        items[entry] = item;
    }

    public void setHolder(int entry, int holder) {
        holders[entry] = holder;
    }

    public void setStood(boolean stood) {
        this.stood = stood;
    }

    // Accessible \\

    public int getGenerationCount() {
        return generationCount;
    }

    // True once its home has been stood since it came into the world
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

    // True while the household keeps an entry on a day, as derived
    public boolean isKeptOn(int entry, double day) {
        return fromDays[entry] <= day && day < toDays[entry];
    }

    // The world item it stands as, none while it does not
    public WorldItemInstance getItem(int entry) {
        return items[entry];
    }

    // The resident holding it in its hand, NONE for none
    public int getHolder(int entry) {
        return holders[entry];
    }
}
