package application.bootstrap.savepipeline.worldmemory;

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
     * ends it on. Changed only on the main thread.
     */

    // Clock
    private long epoch;

    // Beings
    private final Long2ObjectOpenHashMap<BeingMemoryStruct> identity2Being;

    // Fallen
    private final Long2DoubleOpenHashMap identity2FallenDay;

    // Constructor \\

    public WorldMemoryStruct() {

        // Clock
        this.epoch = EngineSetting.WORLD_EPOCH_NONE;

        // Beings
        this.identity2Being = new Long2ObjectOpenHashMap<>();

        // Fallen
        this.identity2FallenDay = new Long2DoubleOpenHashMap();
        this.identity2FallenDay.defaultReturnValue(EngineSetting.WORLD_MEMORY_NEVER_FALLEN);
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
}
