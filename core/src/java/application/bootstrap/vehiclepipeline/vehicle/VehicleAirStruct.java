package application.bootstrap.vehiclepipeline.vehicle;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class VehicleAirStruct extends StructPackage {

    /*
     * Where the air in a vehicle type can and cannot go: its whole length, height and breadth cut into cells half a
     * metre across with one empty layer round it, each cell either a wall, a door that is a wall while it stands shut,
     * or open. Built once by VehicleAirBranch; every vehicle of the type keeps only which cells the air outside has
     * reached. Walls and reached cells are one bit each, sixty-four to a long.
     */

    // Internal
    private final int originX;
    private final int originY;
    private final int originZ;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;

    // Cells
    private final long[] walls;
    private final short[] doors;

    // Constructor \\

    public VehicleAirStruct(int originX, int originY, int originZ, int sizeX, int sizeY, int sizeZ) {

        // Internal
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;

        // Cells
        this.walls = new long[getWordCount()];
        this.doors = new short[getCellCount()];
    }

    // Management \\

    public void setDoor(int cell, int doorIndex) {
        doors[cell] = (short) (doorIndex + 1);
    }

    // Cells \\

    public int toCell(int x, int y, int z) {
        return ((y - originY) * sizeZ + z - originZ) * sizeX + x - originX;
    }

    public boolean contains(int x, int y, int z) {
        return x >= originX && y >= originY && z >= originZ
                && x < originX + sizeX && y < originY + sizeY && z < originZ + sizeZ;
    }

    public int getDoorIndex(int cell) {
        return doors[cell] == 0 ? EngineSetting.INDEX_NOT_FOUND : doors[cell] - 1;
    }

    // Accessible \\

    public long[] getWalls() {
        return walls;
    }

    public int getCellCount() {
        return sizeX * sizeY * sizeZ;
    }

    public int getWordCount() {
        return (getCellCount() + Long.SIZE - 1) / Long.SIZE;
    }

    public int getSizeX() {
        return sizeX;
    }

    public int getSizeZ() {
        return sizeZ;
    }
}
