package application.bootstrap.worldpipeline.construct;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class ConstructDwellingStruct extends StructPackage {

    /*
     * One set of rooms in a construct that is lived in or worked in on its own: a whole cottage, or one flat of an
     * apartment house. It keeps its number among the construct's dwellings, the NPC whose household lives there (the
     * reserved ID for none), the box of blocks it takes up, measured from the construct's origin, and the run of the
     * construct's floor cells that lie in it, the spare ones its household may stand things on without shutting anyone
     * in first. A dwelling may instead lodge so many students who left their own homes, or be the room a class is
     * taught in, and then names the dwelling whose head teaches there. A construct that names no dwellings has one that
     * takes in all of it. The first is the construct's main one, where its shop is kept, its rooms are let and its work
     * is done.
     */

    // Identity
    private final int number;
    private final short npcID;
    private final int students;
    private final int teacherNumber;

    // Bounds
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int endX;
    private final int endY;
    private final int endZ;

    // Floor
    private final int firstFloorCell;
    private final int floorCellCount;
    private final int spareFloorCellCount;

    // Constructor \\

    public ConstructDwellingStruct(
            int number,
            short npcID,
            int students,
            int teacherNumber,
            int[] min,
            int[] end,
            int firstFloorCell,
            int floorCellCount,
            int spareFloorCellCount) {

        // Identity
        this.number = number;
        this.npcID = npcID;
        this.students = students;
        this.teacherNumber = teacherNumber;

        // Bounds
        this.minX = min[EngineSetting.AXIS_X];
        this.minY = min[EngineSetting.AXIS_Y];
        this.minZ = min[EngineSetting.AXIS_Z];
        this.endX = end[EngineSetting.AXIS_X];
        this.endY = end[EngineSetting.AXIS_Y];
        this.endZ = end[EngineSetting.AXIS_Z];

        // Floor
        this.firstFloorCell = firstFloorCell;
        this.floorCellCount = floorCellCount;
        this.spareFloorCellCount = spareFloorCellCount;
    }

    // Accessible \\

    public int getNumber() {
        return number;
    }

    public boolean isMain() {
        return number == 0;
    }

    public short getNpcID() {
        return npcID;
    }

    public boolean isHome() {
        return npcID != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public int getStudents() {
        return students;
    }

    public boolean isClass() {
        return teacherNumber != WorldSetting.CONSTRUCT_TEACHER_NONE;
    }

    public int getTeacherNumber() {
        return teacherNumber;
    }

    public boolean holds(FurnishingSlotStruct furnishingSlotStruct) {

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        return holds(
                Math.floorDiv(furnishingSlotStruct.getCornerX(), resolution),
                Math.floorDiv(furnishingSlotStruct.getCornerY(), resolution),
                Math.floorDiv(furnishingSlotStruct.getCornerZ(), resolution));
    }

    public boolean holds(int blockX, int blockY, int blockZ) {
        return blockX >= minX && blockX < endX && blockY >= minY && blockY < endY && blockZ >= minZ && blockZ < endZ;
    }

    public int getFirstFloorCell() {
        return firstFloorCell;
    }

    public int getFloorCellCount() {
        return floorCellCount;
    }

    public int getSpareFloorCellCount() {
        return spareFloorCellCount;
    }

    public boolean isSpare(int floorCell) {
        return floorCell >= firstFloorCell && floorCell < firstFloorCell + spareFloorCellCount;
    }
}
