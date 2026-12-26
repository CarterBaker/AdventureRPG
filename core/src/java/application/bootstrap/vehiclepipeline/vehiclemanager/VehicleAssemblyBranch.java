package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.geometrypipeline.subvoxelmanager.VehicleMeshBranch;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleLiftUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleAirStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCourseDesignStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleData;
import application.bootstrap.vehiclepipeline.vehicle.VehicleDesignStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHullStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartControl;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleSailStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class VehicleAssemblyBranch extends BranchPackage {

    /*
     * Assembles a vehicle type from its design, the one way any vehicle type
     * is made, whether read from a file at boot or drawn at the drafting table
     * while the game runs. Its parts are linked by name, a yard to its mast
     * and a sail to its yard, a structure to the control it is a fitting of,
     * and every mast, door, anchor, motor and piece of cloth numbered in data
     * order; there is at most one helm or console, one rudder, one capstan,
     * one gravity drive, one life support and one shield generator, whose
     * shield is fitted round the whole vehicle here. How it lifts, where its air
     * can go, where its landing gear stands and how its ramps are walked are
     * worked out from the same parts. Geometry and the hull's physics are
     * worked out by VehicleMeshBranch and VehicleHullFormBranch, each sail
     * spreads across the bounds of its part, and every ladder box can be
     * climbed from a little either side of it. A malformed design fails here,
     * before it can enter the world. A vehicle still being built is assembled
     * from the courses it goes up in by assembleCourses(), with nothing about
     * it that floats, flies or moves. Releasing a type frees every mesh it drew
     * with.
     */

    // Internal
    private VehicleMeshBranch vehicleMeshBranch;
    private VehicleHullFormBranch vehicleHullFormBranch;
    private VehicleAirBranch vehicleAirBranch;
    private MeshManager meshManager;
    private SubVoxelManager subVoxelManager;
    private TextureManager textureManager;

    // Internal \\

    @Override
    protected void get() {

        this.vehicleMeshBranch = get(VehicleMeshBranch.class);
        this.vehicleHullFormBranch = get(VehicleHullFormBranch.class);
        this.vehicleAirBranch = get(VehicleAirBranch.class);
        this.meshManager = get(MeshManager.class);
        this.subVoxelManager = get(SubVoxelManager.class);
        this.textureManager = get(TextureManager.class);
    }

    // Assemble \\

    VehicleHandle assemble(VehicleDesignStruct vehicleDesignStruct) {

        String vehicleName = vehicleDesignStruct.getVehicleName();
        ObjectArrayList<VehiclePartStruct> parts = vehicleDesignStruct.getParts();

        verifyParts(parts, vehicleName);

        IntArrayList doorParts = new IntArrayList();
        IntArrayList anchorParts = new IntArrayList();
        IntArrayList motorParts = new IntArrayList();
        IntArrayList clothParts = new IntArrayList();
        IntArrayList mastParts = linkParts(parts, doorParts, anchorParts, motorParts, clothParts, vehicleName);
        int[] bounds = resolveBounds(parts);
        VehicleFlightStruct vehicleFlightStruct = buildFlight(vehicleDesignStruct, doorParts, bounds);

        IntArrayList climbZoneParts = new IntArrayList();
        SubVoxelGridStruct solidSubVoxelGridStruct = vehicleMeshBranch.buildSolidGrid(parts);
        ObjectArrayList<MeshInstance> hullMeshes = vehicleMeshBranch.buildHullMeshes(parts);

        vehicleMeshBranch.buildPartMeshes(parts);

        VehicleHullStruct vehicleHullStruct = vehicleHullFormBranch.build(
                vehicleName, parts, vehicleDesignStruct.getDraft(), vehicleDesignStruct.getCenterOfMassHeight());
        VehicleData vehicleData = new VehicleData(
                vehicleName,
                vehicleDesignStruct.getDisplayName(),
                vehicleDesignStruct.getCategory(),
                vehicleDesignStruct.isFlying(),
                parts,
                mastParts,
                buildSails(parts),
                findSteeringPart(parts, vehicleName),
                findSinglePart(parts, VehiclePartRole.RUDDER, vehicleName),
                findSinglePart(parts, VehiclePartRole.CAPSTAN, vehicleName),
                doorParts,
                anchorParts,
                motorParts,
                clothParts,
                resolveClothTiles(parts, clothParts),
                resolveClothDesignTiles(parts, clothParts),
                vehicleFlightStruct,
                solidSubVoxelGridStruct,
                buildClimbZones(parts, climbZoneParts),
                climbZoneParts,
                hullMeshes,
                null,
                bounds[EngineSetting.BOX_MIN_X],
                bounds[EngineSetting.BOX_MIN_Y],
                bounds[EngineSetting.BOX_MIN_Z],
                bounds[EngineSetting.BOX_MAX_X],
                bounds[EngineSetting.BOX_MAX_Y],
                bounds[EngineSetting.BOX_MAX_Z],
                resolveBoundingRadius(bounds, vehicleHullStruct.getCenterOfMass()),
                vehicleHullStruct,
                vehicleDesignStruct.getHandling(),
                vehicleDesignStruct.getCargoSlots());

        VehicleHandle vehicleHandle = create(VehicleHandle.class);

        vehicleHandle.constructor(vehicleData);

        return vehicleHandle;
    }

    // Courses \\

    VehicleHandle assembleCourses(VehicleCourseDesignStruct vehicleCourseDesignStruct) {

        ObjectArrayList<VehiclePartStruct> courses = vehicleCourseDesignStruct.getCourses();
        int[] bounds = resolveBounds(courses);
        int[] courseIndexEnds = new int[courses.size()];
        IntArrayList climbZoneParts = new IntArrayList();
        IntArrayList climbZones = buildClimbZones(courses, climbZoneParts);
        Vector3 centerOfMass = vehicleCourseDesignStruct.getCenterOfMass();
        VehicleData vehicleData = new VehicleData(
                vehicleCourseDesignStruct.getVehicleName(),
                vehicleCourseDesignStruct.getDisplayName(),
                vehicleCourseDesignStruct.getCategory(),
                false,
                courses,
                new IntArrayList(),
                new ObjectArrayList<>(),
                EngineSetting.INDEX_NOT_FOUND,
                EngineSetting.INDEX_NOT_FOUND,
                EngineSetting.INDEX_NOT_FOUND,
                new IntArrayList(),
                new IntArrayList(),
                new IntArrayList(),
                new IntArrayList(),
                new int[0],
                new int[0],
                createStillFlight(),
                vehicleCourseDesignStruct.getSolidGrid(),
                climbZones,
                climbZoneParts,
                vehicleMeshBranch.buildCourseMeshes(
                        courses, vehicleCourseDesignStruct.getDrawnGrid(), courseIndexEnds),
                courseIndexEnds,
                bounds[EngineSetting.BOX_MIN_X],
                bounds[EngineSetting.BOX_MIN_Y],
                bounds[EngineSetting.BOX_MIN_Z],
                bounds[EngineSetting.BOX_MAX_X],
                bounds[EngineSetting.BOX_MAX_Y],
                bounds[EngineSetting.BOX_MAX_Z],
                resolveBoundingRadius(bounds, centerOfMass),
                createStillHull(centerOfMass),
                null,
                new ObjectArrayList<>());
        VehicleHandle vehicleHandle = create(VehicleHandle.class);

        vehicleHandle.constructor(vehicleData);

        return vehicleHandle;
    }

    private static VehicleFlightStruct createStillFlight() {
        return new VehicleFlightStruct(
                0f, 0f, 0f, new ObjectArrayList<>(), false, false, null, null, new ObjectArrayList<>(),
                new ObjectArrayList<>(), new VehicleAirStruct(0, 0, 0, 0, 0, 0), new FloatArrayList(),
                new IntArrayList(), new FloatArrayList());
    }

    private static VehicleHullStruct createStillHull(Vector3 centerOfMass) {
        return new VehicleHullStruct(
                0f, new Vector3(), centerOfMass, 0f, new boolean[0], 0, 0, 0, 0, 0, 0, 0f, 0f,
                new ObjectArrayList<>(), new ObjectArrayList<>(), new FloatArrayList(), 0f, 0f, 0f, 0f, 0f,
                new float[0], 0f, 0f, 0f);
    }

    // Flight \\

    private VehicleFlightStruct buildFlight(
            VehicleDesignStruct vehicleDesignStruct,
            IntArrayList doorParts,
            int[] bounds) {

        ObjectArrayList<VehiclePartStruct> parts = vehicleDesignStruct.getParts();
        String vehicleName = vehicleDesignStruct.getVehicleName();
        FloatArrayList feet = new FloatArrayList();
        IntArrayList rampDoors = new IntArrayList();
        FloatArrayList treads = new FloatArrayList();

        for (int partIndex = 0; partIndex < parts.size(); partIndex++)
            if (parts.get(partIndex).getRole() == VehiclePartRole.LANDING_GEAR)
                addFoot(parts.get(partIndex), feet);

        for (int doorIndex = 0; doorIndex < doorParts.size(); doorIndex++) {

            VehiclePartStruct vehiclePartStruct = parts.get(doorParts.getInt(doorIndex));

            if (vehiclePartStruct.getRole() != VehiclePartRole.RAMP)
                continue;

            rampDoors.add(doorIndex);
            addTreads(vehiclePartStruct, treads);
        }

        boolean shield =
                findSinglePart(parts, VehiclePartRole.SHIELD, vehicleName) != EngineSetting.INDEX_NOT_FOUND;
        Vector3 shieldMiddle = shield ? resolveShieldMiddle(bounds) : null;

        return new VehicleFlightStruct(
                VehicleLiftUtility.resolveGasVolume(parts),
                VehicleLiftUtility.resolveThrust(parts),
                VehicleLiftUtility.resolveFanArea(parts) * vehicleDesignStruct.getHandling().getMotorForce(),
                gatherPivots(parts, VehiclePartRole.THRUSTER),
                findSinglePart(parts, VehiclePartRole.GRAVITY_DRIVE, vehicleName) != EngineSetting.INDEX_NOT_FOUND,
                findSinglePart(parts, VehiclePartRole.LIFE_SUPPORT, vehicleName) != EngineSetting.INDEX_NOT_FOUND,
                shieldMiddle,
                shield ? resolveShieldReach(parts, bounds, shieldMiddle, feet) : null,
                gatherPivots(parts, VehiclePartRole.NAVIGATION),
                gatherPivots(parts, VehiclePartRole.LASER),
                vehicleAirBranch.build(parts, bounds),
                feet,
                rampDoors,
                treads);
    }

    private static ObjectArrayList<Vector3> gatherPivots(
            ObjectArrayList<VehiclePartStruct> parts,
            VehiclePartRole role) {

        ObjectArrayList<Vector3> pivots = new ObjectArrayList<>();

        for (int partIndex = 0; partIndex < parts.size(); partIndex++)
            if (parts.get(partIndex).getRole() == role)
                pivots.add(parts.get(partIndex).getPivot());

        return pivots;
    }

    private static float resolveReach(VehiclePartStruct vehiclePartStruct, boolean lengthwise) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float pivot = lengthwise ? vehiclePartStruct.getPivot().x : vehiclePartStruct.getPivot().z;
        float ahead = (lengthwise ? vehiclePartStruct.getMaxX() : vehiclePartStruct.getMaxZ()) * scale - pivot;
        float behind = (lengthwise ? vehiclePartStruct.getMinX() : vehiclePartStruct.getMinZ()) * scale - pivot;

        return ahead >= -behind ? ahead : behind;
    }

    private static void addFoot(VehiclePartStruct legVehiclePartStruct, FloatArrayList feet) {

        boolean lengthwise = legVehiclePartStruct.getAxis() == EngineSetting.AXIS_Z;
        float reach = resolveReach(legVehiclePartStruct, lengthwise);
        float along = reach * (float) Math.cos(legVehiclePartStruct.getOpenAngle());
        float down = Math.abs(reach * (float) Math.sin(legVehiclePartStruct.getOpenAngle()));
        Vector3 pivot = legVehiclePartStruct.getPivot();

        feet.add(pivot.x + (lengthwise ? along : 0f));
        feet.add(pivot.y - down);
        feet.add(pivot.z + (lengthwise ? 0f : along));
    }

    private static void addTreads(VehiclePartStruct rampVehiclePartStruct, FloatArrayList treads) {

        boolean lengthwise = rampVehiclePartStruct.getAxis() == EngineSetting.AXIS_Z;
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float reach = resolveReach(rampVehiclePartStruct, lengthwise);
        float along = reach * (float) Math.cos(rampVehiclePartStruct.getOpenAngle());
        float down = Math.abs(reach * (float) Math.sin(rampVehiclePartStruct.getOpenAngle()));
        Vector3 pivot = rampVehiclePartStruct.getPivot();
        int count = VehicleSetting.VEHICLE_RAMP_TREADS;

        for (int tread = 0; tread < count; tread++) {

            float from = along * tread / count;
            float to = along * (tread + 1) / count;
            float top = pivot.y - down * tread / count;

            treads.add(lengthwise ? pivot.x + Math.min(from, to) : rampVehiclePartStruct.getMinX() * scale);
            treads.add(top - down / count);
            treads.add(lengthwise ? rampVehiclePartStruct.getMinZ() * scale : pivot.z + Math.min(from, to));
            treads.add(lengthwise ? pivot.x + Math.max(from, to) : rampVehiclePartStruct.getMaxX() * scale);
            treads.add(top);
            treads.add(lengthwise ? rampVehiclePartStruct.getMaxZ() * scale : pivot.z + Math.max(from, to));
        }
    }

    private static Vector3 resolveShieldMiddle(int[] bounds) {

        float scale = EngineSetting.HALF / EngineSetting.SUB_VOXEL_RESOLUTION;

        return new Vector3(
                (bounds[EngineSetting.BOX_MIN_X] + bounds[EngineSetting.BOX_MAX_X]) * scale,
                (bounds[EngineSetting.BOX_MIN_Y] + bounds[EngineSetting.BOX_MAX_Y]) * scale,
                (bounds[EngineSetting.BOX_MIN_Z] + bounds[EngineSetting.BOX_MAX_Z]) * scale);
    }

    private static Vector3 resolveShieldReach(
            ObjectArrayList<VehiclePartStruct> parts,
            int[] bounds,
            Vector3 middle,
            FloatArrayList feet) {

        float scale = EngineSetting.HALF / EngineSetting.SUB_VOXEL_RESOLUTION;
        Vector3 half = new Vector3(
                (bounds[EngineSetting.BOX_MAX_X] - bounds[EngineSetting.BOX_MIN_X]) * scale,
                (bounds[EngineSetting.BOX_MAX_Y] - bounds[EngineSetting.BOX_MIN_Y]) * scale,
                (bounds[EngineSetting.BOX_MAX_Z] - bounds[EngineSetting.BOX_MIN_Z]) * scale);
        float farthest = 1f;

        for (int partIndex = 0; partIndex < parts.size(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = parts.get(partIndex);

            for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
                farthest = Math.max(farthest, resolveSpread(middle, half,
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z)));

            for (int quad = 0; quad < vehiclePartStruct.getQuadCount(); quad++)
                farthest = Math.max(farthest, resolveSpread(middle, half,
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MIN_X),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MIN_Y),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MIN_Z),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MAX_X),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MAX_Y),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MAX_Z)));
        }

        for (int foot = 0; foot < feet.size(); foot += EngineSetting.AXIS_COUNT)
            farthest = Math.max(farthest, resolveSpread(
                    (feet.getFloat(foot + EngineSetting.AXIS_X) - middle.x) / half.x,
                    (feet.getFloat(foot + EngineSetting.AXIS_Y) - middle.y) / half.y,
                    (feet.getFloat(foot + EngineSetting.AXIS_Z) - middle.z) / half.z));

        return half.multiply((float) Math.sqrt(farthest))
                .add(VehicleSetting.SHIELD_MARGIN, VehicleSetting.SHIELD_MARGIN, VehicleSetting.SHIELD_MARGIN);
    }

    private static float resolveSpread(
            Vector3 middle,
            Vector3 half,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return resolveSpread(
                Math.max(middle.x - minX * scale, maxX * scale - middle.x) / half.x,
                Math.max(middle.y - minY * scale, maxY * scale - middle.y) / half.y,
                Math.max(middle.z - minZ * scale, maxZ * scale - middle.z) / half.z);
    }

    private static float resolveSpread(float x, float y, float z) {
        return x * x + y * y + z * z;
    }

    // Survey \\

    boolean isAirtight(ObjectArrayList<VehiclePartStruct> parts, IntArrayList cargoBoxes) {
        return !parts.isEmpty() && vehicleAirBranch.isAirtight(parts, resolveBounds(parts), cargoBoxes);
    }

    VehicleHullStruct surveyHull(
            String vehicleName,
            ObjectArrayList<VehiclePartStruct> parts,
            float draft,
            float centerOfMassHeight) {
        return vehicleHullFormBranch.build(vehicleName, parts, draft, centerOfMassHeight);
    }

    float resolveDisplacement(String vehicleName, ObjectArrayList<VehiclePartStruct> parts, float draft) {
        return vehicleHullFormBranch.resolveDisplacement(vehicleName, parts, draft);
    }

    float solveDraft(String vehicleName, ObjectArrayList<VehiclePartStruct> parts, float mass) {
        return vehicleHullFormBranch.solveDraft(vehicleName, parts, mass);
    }

    float resolveRightingArm(VehicleHullStruct vehicleHullStruct, float heel) {
        return vehicleHullFormBranch.resolveRightingArm(vehicleHullStruct, heel);
    }

    int countTriangles(ObjectArrayList<VehiclePartStruct> parts) {
        return vehicleMeshBranch.countTriangles(parts);
    }

    SubVoxelGridStruct buildSolidGrid(ObjectArrayList<VehiclePartStruct> parts) {
        return vehicleMeshBranch.buildSolidGrid(parts);
    }

    ObjectArrayList<MeshInstance> buildRestingMeshes(ObjectArrayList<VehiclePartStruct> parts) {

        ObjectArrayList<MeshInstance> meshes = vehicleMeshBranch.buildHullMeshes(parts);

        vehicleMeshBranch.buildPartMeshes(parts);

        for (int i = 0; i < parts.size(); i++)
            meshes.addAll(parts.get(i).getMeshes());

        return meshes;
    }

    // Release \\

    void release(VehicleHandle vehicleHandle) {

        ObjectArrayList<MeshInstance> hullMeshes = vehicleHandle.getHullMeshes();

        for (int i = 0; i < hullMeshes.size(); i++)
            meshManager.removeMesh(hullMeshes.get(i));

        for (int partIndex = 0; partIndex < vehicleHandle.getPartCount(); partIndex++) {

            ObjectArrayList<MeshInstance> meshes = vehicleHandle.getPart(partIndex).getMeshes();

            for (int i = 0; i < meshes.size(); i++)
                meshManager.removeMesh(meshes.get(i));
        }
    }

    // Parts \\

    private void verifyParts(ObjectArrayList<VehiclePartStruct> parts, String vehicleName) {

        if (parts.size() > GeometrySetting.SUB_VOXEL_MAX_PARTS)
            throwException("Vehicle '" + vehicleName + "' lists " + parts.size() + " parts, over the "
                    + GeometrySetting.SUB_VOXEL_MAX_PARTS + " a vehicle can hold.");

        for (int partIndex = 0; partIndex < parts.size(); partIndex++)
            if (parts.get(partIndex).isEmpty())
                throwException("Vehicle '" + vehicleName + "' part '" + parts.get(partIndex).getPartName()
                        + "' fills no sub-voxels.");
    }

    // Links \\

    private IntArrayList linkParts(
            ObjectArrayList<VehiclePartStruct> parts,
            IntArrayList doorParts,
            IntArrayList anchorParts,
            IntArrayList motorParts,
            IntArrayList clothParts,
            String vehicleName) {

        Object2IntOpenHashMap<String> partName2PartIndex = new Object2IntOpenHashMap<>();

        partName2PartIndex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        IntArrayList mastParts = new IntArrayList();

        for (int partIndex = 0; partIndex < parts.size(); partIndex++) {

            String partName = parts.get(partIndex).getPartName();

            if (partName2PartIndex.containsKey(partName))
                throwException("Vehicle '" + vehicleName + "' names two parts '" + partName + "'.");

            partName2PartIndex.put(partName, partIndex);

            if (parts.get(partIndex).getRole() == VehiclePartRole.MAST) {
                parts.get(partIndex).setMastIndex(mastParts.size());
                mastParts.add(partIndex);
            }

            if (parts.get(partIndex).getRole().getControl() == VehiclePartControl.OPEN) {
                parts.get(partIndex).setDoorIndex(doorParts.size());
                doorParts.add(partIndex);
            }

            if (parts.get(partIndex).getRole() == VehiclePartRole.ANCHOR) {
                parts.get(partIndex).setAnchorIndex(anchorParts.size());
                anchorParts.add(partIndex);
            }

            if (parts.get(partIndex).getRole() == VehiclePartRole.MOTOR)
                motorParts.add(partIndex);

            if (parts.get(partIndex).getRole().isCloth()) {
                parts.get(partIndex).setClothIndex(clothParts.size());
                clothParts.add(partIndex);
            }
        }

        for (int partIndex = 0; partIndex < parts.size(); partIndex++)
            if (parts.get(partIndex).getRole() == VehiclePartRole.YARD)
                linkYard(parts, parts.get(partIndex), partName2PartIndex, vehicleName);

        int sailCount = 0;

        for (int partIndex = 0; partIndex < parts.size(); partIndex++)
            if (parts.get(partIndex).getRole() == VehiclePartRole.SAIL)
                linkSail(parts, parts.get(partIndex), partName2PartIndex, sailCount++, vehicleName);

        for (int partIndex = 0; partIndex < parts.size(); partIndex++)
            linkControl(parts, partIndex, partName2PartIndex, vehicleName);

        return mastParts;
    }

    private void linkControl(
            ObjectArrayList<VehiclePartStruct> parts,
            int partIndex,
            Object2IntOpenHashMap<String> partName2PartIndex,
            String vehicleName) {

        VehiclePartStruct vehiclePartStruct = parts.get(partIndex);

        if (vehiclePartStruct.getRole().getControl() != VehiclePartControl.NONE) {
            vehiclePartStruct.setControlIndex(partIndex);
            return;
        }

        if (vehiclePartStruct.getRole() != VehiclePartRole.STRUCTURE || !vehiclePartStruct.hasLink())
            return;

        int controlIndex = partName2PartIndex.getInt(vehiclePartStruct.getLinkName());

        if (controlIndex == EngineSetting.INDEX_NOT_FOUND
                || parts.get(controlIndex).getRole().getControl() == VehiclePartControl.NONE)
            throwException("Vehicle '" + vehicleName + "' structure '" + vehiclePartStruct.getPartName()
                    + "' must link to a control by name, but links to '" + vehiclePartStruct.getLinkName() + "'.");

        vehiclePartStruct.setControlIndex(controlIndex);
    }

    private void linkYard(
            ObjectArrayList<VehiclePartStruct> parts,
            VehiclePartStruct yardVehiclePartStruct,
            Object2IntOpenHashMap<String> partName2PartIndex,
            String vehicleName) {

        VehiclePartStruct mastVehiclePartStruct = findLinkedPart(parts, yardVehiclePartStruct, VehiclePartRole.MAST,
                partName2PartIndex, vehicleName);

        yardVehiclePartStruct.setMastIndex(mastVehiclePartStruct.getMastIndex());
    }

    private void linkSail(
            ObjectArrayList<VehiclePartStruct> parts,
            VehiclePartStruct sailVehiclePartStruct,
            Object2IntOpenHashMap<String> partName2PartIndex,
            int sailIndex,
            String vehicleName) {

        VehiclePartStruct yardVehiclePartStruct = findLinkedPart(parts, sailVehiclePartStruct, VehiclePartRole.YARD,
                partName2PartIndex, vehicleName);

        sailVehiclePartStruct.setYardIndex(partName2PartIndex.getInt(yardVehiclePartStruct.getPartName()));
        sailVehiclePartStruct.setMastIndex(yardVehiclePartStruct.getMastIndex());
        sailVehiclePartStruct.setSailIndex(sailIndex);
    }

    private VehiclePartStruct findLinkedPart(
            ObjectArrayList<VehiclePartStruct> parts,
            VehiclePartStruct vehiclePartStruct,
            VehiclePartRole linkedRole,
            Object2IntOpenHashMap<String> partName2PartIndex,
            String vehicleName) {

        int linkedIndex = partName2PartIndex.getInt(vehiclePartStruct.getLinkName());

        if (!vehiclePartStruct.hasLink() || linkedIndex == EngineSetting.INDEX_NOT_FOUND
                || parts.get(linkedIndex).getRole() != linkedRole)
            throwException("Vehicle '" + vehicleName + "' " + ArpgUtility.toEnumName(vehiclePartStruct.getRole()) + " '"
                    + vehiclePartStruct.getPartName() + "' must link to a " + ArpgUtility.toEnumName(linkedRole)
                    + " by name, but links to '" + vehiclePartStruct.getLinkName() + "'.");

        return parts.get(linkedIndex);
    }

    private int findSteeringPart(ObjectArrayList<VehiclePartStruct> parts, String vehicleName) {

        int helm = findSinglePart(parts, VehiclePartRole.HELM, vehicleName);
        int console = findSinglePart(parts, VehiclePartRole.CONSOLE, vehicleName);

        if (helm != EngineSetting.INDEX_NOT_FOUND && console != EngineSetting.INDEX_NOT_FOUND)
            throwException("Vehicle '" + vehicleName + "' has both a helm and a console; it can have one of them.");

        return helm != EngineSetting.INDEX_NOT_FOUND ? helm : console;
    }

    private int findSinglePart(ObjectArrayList<VehiclePartStruct> parts, VehiclePartRole role, String vehicleName) {

        int found = EngineSetting.INDEX_NOT_FOUND;

        for (int partIndex = 0; partIndex < parts.size(); partIndex++) {

            if (parts.get(partIndex).getRole() != role)
                continue;

            if (found != EngineSetting.INDEX_NOT_FOUND)
                throwException("Vehicle '" + vehicleName + "' has more than one " + ArpgUtility.toEnumName(role)
                        + "; it can have at most one.");

            found = partIndex;
        }

        return found;
    }

    // Rig \\

    private ObjectArrayList<VehicleSailStruct> buildSails(ObjectArrayList<VehiclePartStruct> parts) {

        ObjectArrayList<VehicleSailStruct> sails = new ObjectArrayList<>();
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        for (int partIndex = 0; partIndex < parts.size(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = parts.get(partIndex);

            if (vehiclePartStruct.getRole() != VehiclePartRole.SAIL)
                continue;

            float height = (vehiclePartStruct.getMaxY() - vehiclePartStruct.getMinY()) * scale;
            float width = (vehiclePartStruct.getMaxZ() - vehiclePartStruct.getMinZ()) * scale;

            sails.add(new VehicleSailStruct(
                    partIndex,
                    vehiclePartStruct.getYardIndex(),
                    vehiclePartStruct.getMastIndex(),
                    height * width,
                    new Vector3(
                            (vehiclePartStruct.getMinX() + vehiclePartStruct.getMaxX()) * EngineSetting.HALF * scale,
                            (vehiclePartStruct.getMinY() + vehiclePartStruct.getMaxY()) * EngineSetting.HALF * scale,
                            (vehiclePartStruct.getMinZ() + vehiclePartStruct.getMaxZ()) * EngineSetting.HALF * scale),
                    vehiclePartStruct.getMaxY() * scale));
        }

        return sails;
    }

    private IntArrayList buildClimbZones(ObjectArrayList<VehiclePartStruct> parts, IntArrayList climbZoneParts) {

        IntArrayList climbZones = new IntArrayList();

        for (int partIndex = 0; partIndex < parts.size(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = parts.get(partIndex);

            if (!vehiclePartStruct.getRole().isClimbable())
                continue;

            for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
                addClimbZone(climbZones,
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z));

            for (int quad = 0; quad < vehiclePartStruct.getQuadCount(); quad++)
                addClimbZone(climbZones,
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MIN_X),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MIN_Y),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MIN_Z),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MAX_X),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MAX_Y),
                        vehiclePartStruct.getQuadBound(quad, EngineSetting.BOX_MAX_Z));

            while (climbZoneParts.size() * EngineSetting.BOX_INT_STRIDE < climbZones.size())
                climbZoneParts.add(partIndex);
        }

        return climbZones;
    }

    private void addClimbZone(IntArrayList climbZones, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

        int reach = VehicleSetting.VEHICLE_LADDER_REACH_SUB_VOXELS;

        climbZones.add(minX - reach);
        climbZones.add(minY);
        climbZones.add(minZ - reach);
        climbZones.add(maxX + reach);
        climbZones.add(maxY + reach);
        climbZones.add(maxZ + reach);
    }

    // Cloth \\

    private int[] resolveClothTiles(ObjectArrayList<VehiclePartStruct> parts, IntArrayList clothParts) {

        int[] clothTiles = new int[clothParts.size()];

        for (int clothIndex = 0; clothIndex < clothParts.size(); clothIndex++)
            clothTiles[clothIndex] = subVoxelManager.resolveTile(
                    parts.get(clothParts.getInt(clothIndex)).getTextureName());

        return clothTiles;
    }

    private int[] resolveClothDesignTiles(ObjectArrayList<VehiclePartStruct> parts, IntArrayList clothParts) {

        int[] designTiles = new int[clothParts.size()];

        for (int clothIndex = 0; clothIndex < clothParts.size(); clothIndex++) {

            String designName = parts.get(clothParts.getInt(clothIndex)).getDesignName();

            if (!designName.isEmpty() && textureManager.hasTexture(designName))
                designTiles[clothIndex] = textureManager.getTileIDFromTextureName(designName);
        }

        return designTiles;
    }

    // Bounds \\

    private int[] resolveBounds(ObjectArrayList<VehiclePartStruct> parts) {

        int[] bounds = {
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE,
                Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE };

        for (int i = 0; i < parts.size(); i++) {

            VehiclePartStruct vehiclePartStruct = parts.get(i);

            bounds[EngineSetting.BOX_MIN_X] = Math.min(bounds[EngineSetting.BOX_MIN_X], vehiclePartStruct.getMinX());
            bounds[EngineSetting.BOX_MIN_Y] = Math.min(bounds[EngineSetting.BOX_MIN_Y], vehiclePartStruct.getMinY());
            bounds[EngineSetting.BOX_MIN_Z] = Math.min(bounds[EngineSetting.BOX_MIN_Z], vehiclePartStruct.getMinZ());
            bounds[EngineSetting.BOX_MAX_X] = Math.max(bounds[EngineSetting.BOX_MAX_X], vehiclePartStruct.getMaxX());
            bounds[EngineSetting.BOX_MAX_Y] = Math.max(bounds[EngineSetting.BOX_MAX_Y], vehiclePartStruct.getMaxY());
            bounds[EngineSetting.BOX_MAX_Z] = Math.max(bounds[EngineSetting.BOX_MAX_Z], vehiclePartStruct.getMaxZ());
        }

        return bounds;
    }

    private float resolveBoundingRadius(int[] bounds, Vector3 centerOfMass) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float reachX = Math.max(
                Math.abs(bounds[EngineSetting.BOX_MIN_X] * scale - centerOfMass.x),
                Math.abs(bounds[EngineSetting.BOX_MAX_X] * scale - centerOfMass.x));
        float reachY = Math.max(
                Math.abs(bounds[EngineSetting.BOX_MIN_Y] * scale - centerOfMass.y),
                Math.abs(bounds[EngineSetting.BOX_MAX_Y] * scale - centerOfMass.y));
        float reachZ = Math.max(
                Math.abs(bounds[EngineSetting.BOX_MIN_Z] * scale - centerOfMass.z),
                Math.abs(bounds[EngineSetting.BOX_MAX_Z] * scale - centerOfMass.z));

        return (float) Math.sqrt(reachX * reachX + reachY * reachY + reachZ * reachZ);
    }
}
