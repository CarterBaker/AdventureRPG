package application.bootstrap.worldpipeline.world;

import engine.root.StructPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;

public class WorldPositionStruct extends StructPackage {

    /*
     * An entity's world position: its chunk coordinate and the chunk-local
     * position within it.
     */

    // Internal
    private Vector3 position;
    private long chunkCoordinate;

    // Constructor \\

    public WorldPositionStruct() {

        // Internal
        this.position = new Vector3();
        this.chunkCoordinate = Coordinate2Long.pack(0, 0);
    }

    // Accessible \\

    public Vector3 getPosition() {
        return position;
    }

    public void setPosition(Vector3 position) {
        this.position.set(position);
    }

    public long getChunkCoordinate() {
        return chunkCoordinate;
    }

    public void setChunkCoordinate(long chunkCoordinate) {
        this.chunkCoordinate = chunkCoordinate;
    }
}
