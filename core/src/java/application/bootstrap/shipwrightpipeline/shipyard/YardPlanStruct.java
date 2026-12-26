package application.bootstrap.shipwrightpipeline.shipyard;

import application.bootstrap.shipwrightpipeline.shipmaterial.ShipMaterialHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import engine.root.StructPackage;

public class YardPlanStruct extends StructPackage {

    /*
     * How one vehicle is built in a yard: the vehicle it becomes, the vehicle that stands in the yard meanwhile, made
     * of courses fitted in order, and of each course the stage it belongs to, what it is made of and how many kilograms
     * it takes. The first course is the cradle the vehicle is built on, which costs nothing and is always there.
     */

    // Vehicle
    private final ShipyardHandle shipyardHandle;
    private final VehicleHandle finishedVehicleHandle;
    private final VehicleHandle courseVehicleHandle;

    // Courses
    private final int[] courseStages;
    private final ShipMaterialHandle[] courseMaterials;
    private final float[] courseKilograms;

    // Constructor \\

    public YardPlanStruct(
            ShipyardHandle shipyardHandle,
            VehicleHandle finishedVehicleHandle,
            VehicleHandle courseVehicleHandle,
            int[] courseStages,
            ShipMaterialHandle[] courseMaterials,
            float[] courseKilograms) {

        // Vehicle
        this.shipyardHandle = shipyardHandle;
        this.finishedVehicleHandle = finishedVehicleHandle;
        this.courseVehicleHandle = courseVehicleHandle;

        // Courses
        this.courseStages = courseStages;
        this.courseMaterials = courseMaterials;
        this.courseKilograms = courseKilograms;
    }

    // Accessible \\

    public ShipyardHandle getShipyard() {
        return shipyardHandle;
    }

    public VehicleHandle getFinishedVehicle() {
        return finishedVehicleHandle;
    }

    public VehicleHandle getCourseVehicle() {
        return courseVehicleHandle;
    }

    public int getCourseCount() {
        return courseStages.length;
    }

    public int getStageIndex(int course) {
        return courseStages[course];
    }

    public ShipMaterialHandle getMaterial(int course) {
        return courseMaterials[course];
    }

    public float getKilograms(int course) {
        return courseKilograms[course];
    }
}
