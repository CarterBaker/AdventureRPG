package application.bootstrap.worldpipeline.place;

import application.bootstrap.worldpipeline.biome.BiomeHandle;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3Double;

public class PlaceHeartStruct extends StructPackage {

    /*
     * Where the heart of one province stands: the biome painted there, the block in the world's own coordinates and the
     * direction from the middle of the globe. Filled by PlaceManager and reused by whoever asks.
     */

    // Ground
    private BiomeHandle biomeHandle;

    // Place
    private double blockX;
    private double blockZ;
    private final Vector3Double direction;

    // Constructor \\

    public PlaceHeartStruct() {

        // Place
        this.direction = new Vector3Double();
    }

    // Management \\

    public void set(BiomeHandle biomeHandle, double blockX, double blockZ, Vector3Double direction) {

        this.biomeHandle = biomeHandle;
        this.blockX = blockX;
        this.blockZ = blockZ;
        this.direction.set(direction.x, direction.y, direction.z);
    }

    // Accessible \\

    public BiomeHandle getBiome() {
        return biomeHandle;
    }

    public double getBlockX() {
        return blockX;
    }

    public double getBlockZ() {
        return blockZ;
    }

    public Vector3Double getDirection() {
        return direction;
    }
}
