package application.bootstrap.worldpipeline.construct;

import application.bootstrap.craftingpipeline.build.BuildPlanStruct;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;

public class ConstructBuildPlanStruct extends BuildPlanStruct {

    /*
     * How one structure is built: the course each of its blocks and each piece of its furniture goes in with. What it
     * leaves open is there from the first, and what this copy of it never has goes in with no course at all. Kept with
     * the blocks it was cut from, which are others once the drawing is saved again.
     */

    // Members
    private final short[] blockIDs;
    private final int[] blockCourses;
    private final int[] furnishingCourses;

    // Constructor \\

    public ConstructBuildPlanStruct(
            String title,
            String[] stageTitles,
            int[] courseStages,
            BuildMaterialHandle[] courseMaterials,
            float[] courseKilograms,
            short[] blockIDs,
            int[] blockCourses,
            int[] furnishingCourses) {

        super(title, stageTitles, courseStages, courseMaterials, courseKilograms);

        // Members
        this.blockIDs = blockIDs;
        this.blockCourses = blockCourses;
        this.furnishingCourses = furnishingCourses;
    }

    // Accessible \\

    public boolean isCutFrom(ConstructHandle constructHandle) {
        return constructHandle.getBlockIDs() == blockIDs;
    }

    public int getBlockCount() {
        return blockCourses.length;
    }

    public int getBlockCourse(int block) {
        return blockCourses[block];
    }

    public int getFurnishingCount() {
        return furnishingCourses.length;
    }

    public int getFurnishingCourse(int slot) {
        return furnishingCourses[slot];
    }
}
