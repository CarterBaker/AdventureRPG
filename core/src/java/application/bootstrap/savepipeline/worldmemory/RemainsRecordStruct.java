package application.bootstrap.savepipeline.worldmemory;

import engine.root.StructPackage;
import engine.util.arpg.ArpgObjectStruct;

public class RemainsRecordStruct extends StructPackage {

    /*
     * One dead body, or a piece of one, lying where nobody is near enough to see it: the chunk it lies in, on the
     * world's own axes, the day it will be gone, and the rest of it as the tree it is saved as, which nothing reads
     * until somebody comes near.
     */

    // Place
    private final long chunkCoordinate;

    // Day
    private final double clearDay;

    // Body
    private final ArpgObjectStruct remainsArpg;

    // Constructor \\

    public RemainsRecordStruct(long chunkCoordinate, double clearDay, ArpgObjectStruct remainsArpg) {

        // Place
        this.chunkCoordinate = chunkCoordinate;

        // Day
        this.clearDay = clearDay;

        // Body
        this.remainsArpg = remainsArpg;
    }

    // Accessible \\

    public long getChunkCoordinate() {
        return chunkCoordinate;
    }

    public double getClearDay() {
        return clearDay;
    }

    public ArpgObjectStruct getArpg() {
        return remainsArpg;
    }
}
