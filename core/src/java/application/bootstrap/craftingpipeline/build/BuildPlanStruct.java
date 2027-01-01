package application.bootstrap.craftingpipeline.build;

import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import engine.root.StructPackage;

public class BuildPlanStruct extends StructPackage {

    /*
     * How one thing is built: what it is called, the stages it goes up in, and of each course, fitted one after
     * another, the stage it belongs to, what it is made of and how many kilograms it takes. The first course is the
     * ground it is built on, which costs nothing and is always there.
     */

    // Identity
    private final String title;

    // Stages
    private final String[] stageTitles;

    // Courses
    private final int[] courseStages;
    private final BuildMaterialHandle[] courseMaterials;
    private final float[] courseKilograms;

    // Constructor \\

    public BuildPlanStruct(
            String title,
            String[] stageTitles,
            int[] courseStages,
            BuildMaterialHandle[] courseMaterials,
            float[] courseKilograms) {

        // Identity
        this.title = title;

        // Stages
        this.stageTitles = stageTitles;

        // Courses
        this.courseStages = courseStages;
        this.courseMaterials = courseMaterials;
        this.courseKilograms = courseKilograms;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public int getStageCount() {
        return stageTitles.length;
    }

    public String getStageTitle(int stage) {
        return stageTitles[stage];
    }

    public int getCourseCount() {
        return courseStages.length;
    }

    public int getStageIndex(int course) {
        return courseStages[course];
    }

    public BuildMaterialHandle getMaterial(int course) {
        return courseMaterials[course];
    }

    public float resolveNeed(BuildMaterialHandle buildMaterialHandle, int firstCourse, int endCourse) {

        float kilograms = 0f;

        for (int course = firstCourse; course < endCourse; course++)
            kilograms += resolveNeed(buildMaterialHandle, course);

        return kilograms;
    }

    public float resolveNeed(BuildMaterialHandle buildMaterialHandle, int course) {

        BuildMaterialHandle courseBuildMaterialHandle = courseMaterials[course];
        float need = courseBuildMaterialHandle == buildMaterialHandle ? courseKilograms[course] : 0f;

        return courseBuildMaterialHandle.isFastened()
                && courseBuildMaterialHandle.getFasteningName().equals(buildMaterialHandle.getMaterialName())
                ? need + courseKilograms[course] * courseBuildMaterialHandle.getFasteningShare()
                : need;
    }
}
