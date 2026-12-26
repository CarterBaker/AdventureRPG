package application.bootstrap.vehiclepipeline.vehicle;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import engine.root.DataPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VehicleData extends DataPackage {

    /*
     * Immutable vehicle definition assembled from its design. Holds its
     * identity and category, every part in data order with the masts, sails,
     * helm or console, rudder, capstan, doors, anchors, motors and
     * cloth its rig and controls work through, how it flies, the solid
     * sub-voxels riders and cargo collide with, the zones its ladders can be
     * climbed in, the merged meshes of every part that never moves, the bounds
     * of its model grid, the hull's mass and dry volume, how it handles, and
     * the places it comes furnished at, each drawing from a shared furnishing
     * table. Owned by VehicleHandle for the engine lifetime and shared by
     * every vehicle of the type.
     */

    // Identity
    private final String vehicleName;
    private final String displayName;
    private final VehicleCategory category;
    private final boolean flying;

    // Parts
    private final ObjectArrayList<VehiclePartStruct> parts;
    private final IntArrayList mastParts;
    private final ObjectArrayList<VehicleSailStruct> sails;
    private final int helmPart;
    private final int rudderPart;
    private final int capstanPart;
    private final IntArrayList doorParts;
    private final IntArrayList anchorParts;
    private final IntArrayList motorParts;
    private final IntArrayList clothParts;
    private final int[] clothTiles;
    private final int[] clothDesignTiles;
    private final VehicleFlightStruct vehicleFlightStruct;

    // Grid
    private final SubVoxelGridStruct solidSubVoxelGridStruct;
    private final IntArrayList climbZones;
    private final IntArrayList climbZoneParts;

    // Render
    private final ObjectArrayList<MeshInstance> hullMeshes;
    private final int[] courseIndexEnds;

    // Bounds
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;
    private final float boundingRadius;

    // Physics
    private final VehicleHullStruct hullVehicleHullStruct;
    private final VehicleHandlingStruct handlingVehicleHandlingStruct;

    // Cargo
    private final ObjectArrayList<FurnishingSlotStruct> cargoSlots;

    // Constructor \\

    public VehicleData(
            String vehicleName,
            String displayName,
            VehicleCategory category,
            boolean flying,
            ObjectArrayList<VehiclePartStruct> parts,
            IntArrayList mastParts,
            ObjectArrayList<VehicleSailStruct> sails,
            int helmPart,
            int rudderPart,
            int capstanPart,
            IntArrayList doorParts,
            IntArrayList anchorParts,
            IntArrayList motorParts,
            IntArrayList clothParts,
            int[] clothTiles,
            int[] clothDesignTiles,
            VehicleFlightStruct vehicleFlightStruct,
            SubVoxelGridStruct solidSubVoxelGridStruct,
            IntArrayList climbZones,
            IntArrayList climbZoneParts,
            ObjectArrayList<MeshInstance> hullMeshes,
            int[] courseIndexEnds,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            float boundingRadius,
            VehicleHullStruct vehicleHullStruct,
            VehicleHandlingStruct vehicleHandlingStruct,
            ObjectArrayList<FurnishingSlotStruct> cargoSlots) {

        // Identity
        this.vehicleName = vehicleName;
        this.displayName = displayName;
        this.category = category;
        this.flying = flying;

        // Parts
        this.parts = parts;
        this.mastParts = mastParts;
        this.sails = sails;
        this.helmPart = helmPart;
        this.rudderPart = rudderPart;
        this.capstanPart = capstanPart;
        this.doorParts = doorParts;
        this.anchorParts = anchorParts;
        this.motorParts = motorParts;
        this.clothParts = clothParts;
        this.clothTiles = clothTiles;
        this.clothDesignTiles = clothDesignTiles;
        this.vehicleFlightStruct = vehicleFlightStruct;

        // Grid
        this.solidSubVoxelGridStruct = solidSubVoxelGridStruct;
        this.climbZones = climbZones;
        this.climbZoneParts = climbZoneParts;

        // Render
        this.hullMeshes = hullMeshes;
        this.courseIndexEnds = courseIndexEnds;

        // Bounds
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        this.boundingRadius = boundingRadius;

        // Physics
        this.hullVehicleHullStruct = vehicleHullStruct;
        this.handlingVehicleHandlingStruct = vehicleHandlingStruct;

        // Cargo
        this.cargoSlots = cargoSlots;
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

    public boolean isFlying() {
        return flying;
    }

    public ObjectArrayList<VehiclePartStruct> getParts() {
        return parts;
    }

    public IntArrayList getMastParts() {
        return mastParts;
    }

    public ObjectArrayList<VehicleSailStruct> getSails() {
        return sails;
    }

    public int getHelmPart() {
        return helmPart;
    }

    public int getRudderPart() {
        return rudderPart;
    }

    public IntArrayList getDoorParts() {
        return doorParts;
    }

    public IntArrayList getAnchorParts() {
        return anchorParts;
    }

    public IntArrayList getMotorParts() {
        return motorParts;
    }

    public IntArrayList getClothParts() {
        return clothParts;
    }

    public int[] getClothTiles() {
        return clothTiles;
    }

    public int[] getClothDesignTiles() {
        return clothDesignTiles;
    }

    public VehicleFlightStruct getFlight() {
        return vehicleFlightStruct;
    }

    public SubVoxelGridStruct getSolidGrid() {
        return solidSubVoxelGridStruct;
    }

    public IntArrayList getClimbZones() {
        return climbZones;
    }

    public IntArrayList getClimbZoneParts() {
        return climbZoneParts;
    }

    public ObjectArrayList<MeshInstance> getHullMeshes() {
        return hullMeshes;
    }

    public int[] getCourseIndexEnds() {
        return courseIndexEnds;
    }

    public int getMinX() {
        return minX;
    }

    public int getMinY() {
        return minY;
    }

    public int getMinZ() {
        return minZ;
    }

    public int getMaxX() {
        return maxX;
    }

    public int getMaxY() {
        return maxY;
    }

    public int getMaxZ() {
        return maxZ;
    }

    public float getBoundingRadius() {
        return boundingRadius;
    }

    public VehicleHullStruct getHull() {
        return hullVehicleHullStruct;
    }

    public VehicleHandlingStruct getHandling() {
        return handlingVehicleHandlingStruct;
    }

    public ObjectArrayList<FurnishingSlotStruct> getCargoSlots() {
        return cargoSlots;
    }
}
