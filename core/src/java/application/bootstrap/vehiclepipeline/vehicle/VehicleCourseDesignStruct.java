package application.bootstrap.vehiclepipeline.vehicle;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VehicleCourseDesignStruct extends StructPackage {

    /*
     * Everything a vehicle still being built is assembled from: the names and category of what it will be, the courses
     * it goes up in, each a part that never moves, in the order they are fitted, the sub-voxels every course fills in
     * the grid it is drawn from, those of them that stop riders and cargo in a grid of their own, and its centre of
     * mass in model blocks. The shipyard cuts one out of a finished vehicle, and VehicleManager assembles it.
     */

    // Identity
    private final String vehicleName;
    private final String displayName;
    private final VehicleCategory category;

    // Courses
    private final ObjectArrayList<VehiclePartStruct> courses;

    // Grids
    private final SubVoxelGridStruct drawnSubVoxelGridStruct;
    private final SubVoxelGridStruct solidSubVoxelGridStruct;

    // Mass
    private final Vector3 centerOfMass;

    // Constructor \\

    public VehicleCourseDesignStruct(
            String vehicleName,
            String displayName,
            VehicleCategory category,
            ObjectArrayList<VehiclePartStruct> courses,
            SubVoxelGridStruct drawnSubVoxelGridStruct,
            SubVoxelGridStruct solidSubVoxelGridStruct,
            Vector3 centerOfMass) {

        // Identity
        this.vehicleName = vehicleName;
        this.displayName = displayName;
        this.category = category;

        // Courses
        this.courses = courses;

        // Grids
        this.drawnSubVoxelGridStruct = drawnSubVoxelGridStruct;
        this.solidSubVoxelGridStruct = solidSubVoxelGridStruct;

        // Mass
        this.centerOfMass = centerOfMass;
    }

    // Accessible \\

    public String getVehicleName() {
        return vehicleName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public VehicleCategory getCategory() {
        return category;
    }

    public ObjectArrayList<VehiclePartStruct> getCourses() {
        return courses;
    }

    public SubVoxelGridStruct getDrawnGrid() {
        return drawnSubVoxelGridStruct;
    }

    public SubVoxelGridStruct getSolidGrid() {
        return solidSubVoxelGridStruct;
    }

    public Vector3 getCenterOfMass() {
        return centerOfMass;
    }
}
