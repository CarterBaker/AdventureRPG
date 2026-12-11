package application.bootstrap.savepipeline.worldmemory;

import application.bootstrap.itempipeline.tooltype.MaterialSource;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

public class WorldMemoryStruct extends StructPackage {

    /*
     * Everything play changed in one world that code would otherwise derive,
     * kept once per world and shared by every character in it: the moment of
     * real time its clock counts from, so time passes there while no one
     * plays, what play changed in each being, by identity, and the day each
     * being felled by a blow fell, by identity, which every trace of its life
     * ends it on, and every thing a household keeps that a player took, by
     * its identity, with the day it was taken and the day its household has
     * another in its place, and how much each settlement has used of every
     * source of material mending what players broke, by the settlement, which
     * the derived world digs and fells and spends by. Changed only on the main
     * thread, but for the tallies, which mending on any thread adds to.
     */

    // Clock
    private long epoch;

    // Beings
    private final Long2ObjectOpenHashMap<BeingMemoryStruct> identity2Being;

    // Fallen
    private final Long2DoubleOpenHashMap identity2FallenDay;

    // Taken
    private final Long2DoubleOpenHashMap identity2TakenDay;
    private final Long2DoubleOpenHashMap identity2ReplacedDay;

    // Materials — every settlement's tally of each source of material, by the settlement, guarded by itself
    private final Long2ObjectOpenHashMap<int[]> settlement2Materials;

    // Constructor \\

    public WorldMemoryStruct() {

        // Clock
        this.epoch = EngineSetting.WORLD_EPOCH_NONE;

        // Beings
        this.identity2Being = new Long2ObjectOpenHashMap<>();

        // Fallen
        this.identity2FallenDay = new Long2DoubleOpenHashMap();
        this.identity2FallenDay.defaultReturnValue(EngineSetting.WORLD_MEMORY_NEVER_FALLEN);

        // Taken
        this.identity2TakenDay = new Long2DoubleOpenHashMap();
        this.identity2TakenDay.defaultReturnValue(EngineSetting.WORLD_MEMORY_NEVER_TAKEN);
        this.identity2ReplacedDay = new Long2DoubleOpenHashMap();
        this.identity2ReplacedDay.defaultReturnValue(EngineSetting.WORLD_MEMORY_NEVER_TAKEN);

        // Materials
        this.settlement2Materials = new Long2ObjectOpenHashMap<>();
    }

    // Clock \\

    public long getEpoch() {
        return epoch;
    }

    public boolean hasEpoch() {
        return epoch != EngineSetting.WORLD_EPOCH_NONE;
    }

    public void setEpoch(long epoch) {
        this.epoch = epoch;
    }

    // Beings \\

    // What play changed in a being, none when nothing was
    public BeingMemoryStruct getBeing(long identity) {
        return identity2Being.get(identity);
    }

    // What play changed in a being, made empty when nothing was yet
    public BeingMemoryStruct takeBeing(long identity) {

        BeingMemoryStruct being = identity2Being.get(identity);

        if (being == null) {
            being = new BeingMemoryStruct();
            identity2Being.put(identity, being);
        }

        return being;
    }

    // A being play changed nothing in forgotten
    public void dropBeing(long identity) {
        identity2Being.remove(identity);
    }

    public Long2ObjectOpenHashMap<BeingMemoryStruct> getBeings() {
        return identity2Being;
    }

    // Fallen \\

    // The day a being fell by a blow, WORLD_MEMORY_NEVER_FALLEN when it never did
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

    // A thing a household keeps taken on a day, its household having another in its place from a later one
    public void take(long identity, double day, double replacedDay) {
        identity2TakenDay.put(identity, day);
        identity2ReplacedDay.put(identity, replacedDay);
    }

    // A taking that no longer changes anything forgotten
    public void forgetTaken(long identity) {
        identity2TakenDay.remove(identity);
        identity2ReplacedDay.remove(identity);
    }

    // The day a player last took a thing, WORLD_MEMORY_NEVER_TAKEN when none ever did
    public double getTakenDay(long identity) {
        return identity2TakenDay.get(identity);
    }

    // The day its household has another in its place, WORLD_MEMORY_NEVER_TAKEN when none was ever taken
    public double getReplacedDay(long identity) {
        return identity2ReplacedDay.get(identity);
    }

    public Long2DoubleOpenHashMap getTakenDays() {
        return identity2TakenDay;
    }

    // Materials \\

    // Any thread — so many blocks' worth of a source of material a settlement has used
    public void tally(long settlement, MaterialSource source, int amount) {
        synchronized (settlement2Materials) {
            resolveMaterials(settlement)[source.ordinal()] += amount;
        }
    }

    // Any thread — how many blocks' worth of a source of material a settlement has used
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

    // Every settlement's tallies, read only under their lock
    public Long2ObjectOpenHashMap<int[]> getSettlementMaterials() {
        return settlement2Materials;
    }
}
