package application.bootstrap.savepipeline.worldmemory;

import engine.root.StructPackage;
import engine.util.arpg.ArpgObjectStruct;

public class VehicleRecordStruct extends StructPackage {

    /*
     * One vehicle, finished or still being built, standing where nobody is near enough to see it: the chunk it stands
     * in, on the world's own axes, and the rest of it as the tree it is saved as, which nothing reads until somebody
     * comes near.
     */

    // Place
    private final long chunkCoordinate;

    // Vehicle
    private final ArpgObjectStruct vehicleArpg;

    // Constructor \\

    public VehicleRecordStruct(long chunkCoordinate, ArpgObjectStruct vehicleArpg) {

        // Place
        this.chunkCoordinate = chunkCoordinate;

        // Vehicle
        this.vehicleArpg = vehicleArpg;
    }

    // Accessible \\

    public long getChunkCoordinate() {
        return chunkCoordinate;
    }

    public ArpgObjectStruct getArpg() {
        return vehicleArpg;
    }
}
