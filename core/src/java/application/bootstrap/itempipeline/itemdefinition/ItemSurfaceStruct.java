package application.bootstrap.itempipeline.itemdefinition;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3Int;

public class ItemSurfaceStruct extends StructPackage {

    /*
     * The empty room over one top or board of a piece of furniture, in its model's own sub-voxels: the corner it
     * starts at, whose height is the first cell clear of the board, and how far it reaches. A shop sets its goods out
     * in it.
     */

    // Box
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;

    // Constructor \\

    public ItemSurfaceStruct(Vector3Int offset, Vector3Int size) {

        // Box
        this.minX = offset.x;
        this.minY = offset.y;
        this.minZ = offset.z;
        this.sizeX = size.x;
        this.sizeY = size.y;
        this.sizeZ = size.z;
    }

    // Accessible \\

    public int getMinX() {
        return minX;
    }

    public int getMinY() {
        return minY;
    }

    public int getMinZ() {
        return minZ;
    }

    public int getSizeX() {
        return sizeX;
    }

    public int getSizeY() {
        return sizeY;
    }

    public int getSizeZ() {
        return sizeZ;
    }
}
