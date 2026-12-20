package application.bootstrap.savepipeline.worldmemory;

import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.savepipeline.SaveSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

public class WorldMemoryInstance extends InstancePackage {

    /*
     * Everything play changed in one world that code would otherwise derive, kept once per world and shared by every
     * character in it: the moment of real time its clock counts from, so time passes there while no one plays, what
     * play changed in each being, by identity, and the day each being felled by a blow fell, by identity, which every
     * trace of its life ends it on, and every thing a household keeps that a player took, by its identity, with the day
     * it was taken and the day its household has another in its place, and how much each settlement has used of every
     * source of material mending what players broke, by the settlement, which the derived world digs and fells and
     * spends by. Changed only on the main thread, but for the tallies, which mending on any thread adds to.
     */

    // Clock
    private long epoch;

    // Beings
    private Long2ObjectOpenHashMap<BeingMemoryStruct> identity2Being;

    // Fallen
    private Long2DoubleOpenHashMap identity2FallenDay;

    // Taken
    private Long2DoubleOpenHashMap identity2TakenDay;
    private Long2DoubleOpenHashMap identity2ReplacedDay;

    // Materials
    private Long2ObjectOpenHashMap<int[]> settlement2Materials;

    // Constructor \\

    public void constructor() {

        // Clock
        this.epoch = SaveSetting.WORLD_EPOCH_NONE;

        // Beings
        this.identity2Being = new Long2ObjectOpenHashMap<>();

        // Fallen
        this.identity2FallenDay = new Long2DoubleOpenHashMap();
        this.identity2FallenDay.defaultReturnValue(SaveSetting.WORLD_MEMORY_NEVER_FALLEN);

        // Taken
        this.identity2TakenDay = new Long2DoubleOpenHashMap();
        this.identity2TakenDay.defaultReturnValue(SaveSetting.WORLD_MEMORY_NEVER_TAKEN);
        this.identity2ReplacedDay = new Long2DoubleOpenHashMap();
        this.identity2ReplacedDay.defaultReturnValue(SaveSetting.WORLD_MEMORY_NEVER_TAKEN);

        // Materials
        this.settlement2Materials = new Long2ObjectOpenHashMap<>();
    }

    // Clock \\

    public long getEpoch() {
        return epoch;
    }

    public boolean hasEpoch() {
        return epoch != SaveSetting.WORLD_EPOCH_NONE;
    }

    public void setEpoch(long epoch) {
        this.epoch = epoch;
    }

    // Beings \\

    public BeingMemoryStruct getBeing(long identity) {
        return identity2Being.get(identity);
    }

    public BeingMemoryStruct takeBeing(long identity) {

        BeingMemoryStruct beingMemoryStruct = identity2Being.get(identity);

        if (beingMemoryStruct == null) {
            beingMemoryStruct = new BeingMemoryStruct();
            identity2Being.put(identity, beingMemoryStruct);
        }

        return beingMemoryStruct;
    }

    public void dropBeing(long identity) {
        identity2Being.remove(identity);
    }

    public Long2ObjectOpenHashMap<BeingMemoryStruct> getBeings() {
        return identity2Being;
    }

    // Fallen \\

    public double getFallenDay(long identity) {
        return identity2FallenDay.get(identity);
    }

    public void fall(long identity, double day) {
        identity2FallenDay.put(identity, Math.min(day, identity2FallenDay.get(identity)));
    }

    public Long2DoubleOpenHashMap getFallenDays() {
        return identity2FallenDay;
    }

    // Taken \\

    public void take(long identity, double day, double replacedDay) {

        identity2TakenDay.put(identity, day);
        identity2ReplacedDay.put(identity, replacedDay);
    }

    public void forgetTaken(long identity) {

        identity2TakenDay.remove(identity);
        identity2ReplacedDay.remove(identity);
    }

    public double getTakenDay(long identity) {
        return identity2TakenDay.get(identity);
    }

    public double getReplacedDay(long identity) {
        return identity2ReplacedDay.get(identity);
    }

    public Long2DoubleOpenHashMap getTakenDays() {
        return identity2TakenDay;
    }

    // Materials \\

    public void tally(long settlement, MaterialSource source, int amount) {
        synchronized (settlement2Materials) {
            resolveMaterials(settlement)[source.ordinal()] += amount;
        }
    }

    public int getTally(long settlement, MaterialSource source) {
        synchronized (settlement2Materials) {

            int[] materials = settlement2Materials.get(settlement);

            return materials != null ? materials[source.ordinal()] : 0;
        }
    }

    private int[] resolveMaterials(long settlement) {

        int[] materials = settlement2Materials.get(settlement);

        if (materials == null) {
            materials = new int[MaterialSource.VALUES.length];
            settlement2Materials.put(settlement, materials);
        }

        return materials;
    }

    public Long2ObjectOpenHashMap<int[]> getSettlementMaterials() {
        return settlement2Materials;
    }
}
