package application.bootstrap.shipwrightpipeline.shipyard;

import application.bootstrap.craftingpipeline.build.BuildPlanStruct;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;

public class YardPlanStruct extends BuildPlanStruct {

    /*
     * How one vehicle is built in a yard: the vehicle that stands in the yard meanwhile, made of the courses
     * fitted in order, the first of them the cradle it is built on.
     */

    // Vehicle
    private final VehicleHandle courseVehicleHandle;

    // Constructor \\

    public YardPlanStruct(
            String title,
            String[] stageTitles,
            VehicleHandle courseVehicleHandle,
            int[] courseStages,
            BuildMaterialHandle[] courseMaterials,
            float[] courseKilograms) {

        super(title, stageTitles, courseStages, courseMaterials, courseKilograms);

        // Vehicle
        this.courseVehicleHandle = courseVehicleHandle;
    }

    // Accessible \\

    public VehicleHandle getCourseVehicle() {
        return courseVehicleHandle;
    }
}
