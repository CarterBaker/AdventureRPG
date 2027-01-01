package application.bootstrap.shipwrightpipeline.shipyardmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipyard.ShipyardFrame;
import application.bootstrap.shipwrightpipeline.shipyard.ShipyardHandle;
import application.bootstrap.shipwrightpipeline.shipyard.ShipyardStageStruct;
import application.bootstrap.shipwrightpipeline.shipyard.YardCutStruct;
import application.bootstrap.shipwrightpipeline.shipyard.YardPlanStruct;
import application.bootstrap.shipwrightpipeline.util.ShipWeightUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCourseDesignStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrays;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipyardPlanBranch extends BranchPackage {

    /*
     * Cuts a finished vehicle into the courses it is built in, for ShipyardManager. Its parts are laid into one grid;
     * the heart of the hull's planking along its middle and every rib's width across it become the bones, what is left
     * is cut into layers and lengths, and the pieces, sorted by stage and from the bottom up, are put together until
     * each course is about one load of material. A part's weight is shared over the sub-voxels of it that show, so a
     * course costs what it weighs of the finished vehicle, cut down by one number, SHIPYARD_COST_SHARE. Everything is
     * raised by SHIPYARD_RAISE_BLOCKS to stand on the cradle, whose posts reach down to the ground from there. When a
     * vehicle would take more courses than a grid can hold, they are made larger and sorted more coarsely.
     */

    // Internal
    private BuildMaterialManager buildMaterialManager;
    private VehicleManager vehicleManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.buildMaterialManager = get(BuildMaterialManager.class);
        this.vehicleManager = get(VehicleManager.class);
    }

    // Plan \\

    YardPlanStruct plan(ShipyardHandle shipyardHandle, VehicleHandle finishedVehicleHandle, IntArrayList posts) {

        YardCutStruct yardCutStruct = new YardCutStruct(collectParts(finishedVehicleHandle));

        layParts(yardCutStruct);
        weighCells(yardCutStruct);
        addPieces(yardCutStruct, shipyardHandle, finishedVehicleHandle);
        measurePieces(yardCutStruct, shipyardHandle, finishedVehicleHandle);

        ObjectArrayList<VehiclePartStruct> courses = new ObjectArrayList<>();
        IntArrayList courseStages = new IntArrayList();
        FloatArrayList courseKilograms = new FloatArrayList();

        assignCourses(yardCutStruct, shipyardHandle, courses, courseStages, courseKilograms);

        SubVoxelGridStruct drawnSubVoxelGridStruct = new SubVoxelGridStruct();
        SubVoxelGridStruct solidSubVoxelGridStruct = new SubVoxelGridStruct();

        fillCourses(yardCutStruct, shipyardHandle, finishedVehicleHandle, courses, drawnSubVoxelGridStruct,
                solidSubVoxelGridStruct);
        layCradle(courses.get(0), posts, drawnSubVoxelGridStruct);
        layCradle(courses.get(0), posts, solidSubVoxelGridStruct);

        Vector3 centerOfMass = new Vector3(finishedVehicleHandle.getHull().getCenterOfMass());

        centerOfMass.y += ShipwrightSetting.SHIPYARD_RAISE_BLOCKS;

        return new YardPlanStruct(
                finishedVehicleHandle.getDisplayName(),
                shipyardHandle.getStageTitles(),
                vehicleManager.assembleCourses(new VehicleCourseDesignStruct(
                        ShipwrightSetting.SHIPYARD_VEHICLE_PREFIX + finishedVehicleHandle.getVehicleName(),
                        finishedVehicleHandle.getDisplayName(),
                        finishedVehicleHandle.getCategory(),
                        courses,
                        drawnSubVoxelGridStruct,
                        solidSubVoxelGridStruct,
                        centerOfMass)),
                courseStages.toIntArray(),
                resolveMaterials(courses),
                courseKilograms.toFloatArray());
    }

    private static ObjectArrayList<VehiclePartStruct> collectParts(VehicleHandle vehicleHandle) {

        ObjectArrayList<VehiclePartStruct> parts = new ObjectArrayList<>();

        for (int partIndex = 0; partIndex < vehicleHandle.getPartCount(); partIndex++)
            parts.add(vehicleHandle.getPart(partIndex));

        return parts;
    }

    private BuildMaterialHandle[] resolveMaterials(ObjectArrayList<VehiclePartStruct> courses) {

        BuildMaterialHandle[] materials = new BuildMaterialHandle[courses.size()];

        for (int course = 0; course < materials.length; course++)
            materials[course] = buildMaterialManager.getSurface(courses.get(course).getTextureName()).getMaterial();

        return materials;
    }

    // Lay \\

    private static void layParts(YardCutStruct yardCutStruct) {
        for (int partIndex = 0; partIndex < yardCutStruct.getPartCount(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = yardCutStruct.getPart(partIndex);

            for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
                yardCutStruct.getOwnerGrid().fillBox(
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z),
                        partIndex,
                        false);
        }
    }

    private void weighCells(YardCutStruct yardCutStruct) {

        int[] cellCounts = new int[yardCutStruct.getPartCount()];
        SubVoxelGridStruct ownerSubVoxelGridStruct = yardCutStruct.getOwnerGrid();
        LongIterator blocks = ownerSubVoxelGridStruct.getBlocks().iterator();

        while (blocks.hasNext()) {

            byte[] cells = getCells(ownerSubVoxelGridStruct, blocks.nextLong());
            int uniformPart = ownerSubVoxelGridStruct.getUniformPart(cells);

            if (uniformPart != EngineSetting.INDEX_NOT_FOUND) {
                cellCounts[uniformPart] += cells.length;
                continue;
            }

            for (byte cell : cells)
                if (cell != GeometrySetting.SUB_VOXEL_EMPTY_CELL)
                    cellCounts[(cell & EngineSetting.UNSIGNED_BYTE_MASK) - 1]++;
        }

        for (int partIndex = 0; partIndex < cellCounts.length; partIndex++) {

            VehiclePartStruct vehiclePartStruct = yardCutStruct.getPart(partIndex);
            float tonnes = ShipWeightUtility.resolveWeight(vehiclePartStruct,
                    buildMaterialManager.getSurface(vehiclePartStruct.getTextureName()).getDensity());

            yardCutStruct.setCellKilograms(partIndex, tonnes * ShipwrightSetting.SHIPYARD_KILOGRAMS_PER_TONNE
                    / ShipwrightSetting.SHIPYARD_COST_SHARE / Math.max(1, cellCounts[partIndex]));
        }
    }

    private static byte[] getCells(SubVoxelGridStruct subVoxelGridStruct, long block) {
        return subVoxelGridStruct.getBlockCells(
                Coordinate3Long.unpackX(block), Coordinate3Long.unpackY(block), Coordinate3Long.unpackZ(block));
    }

    // Pieces \\

    private static void addPieces(
            YardCutStruct yardCutStruct,
            ShipyardHandle shipyardHandle,
            VehicleHandle finishedVehicleHandle) {

        int hullPart = findHullPart(yardCutStruct);
        int spacing = shipyardHandle.getStage(shipyardHandle.getStageIndex(ShipyardFrame.RIBS)).getSpacing();

        yardCutStruct.addPieces(countLengths(finishedVehicleHandle), hullPart,
                shipyardHandle.getStageIndex(ShipyardFrame.SPINE));
        yardCutStruct.addPieces((finishedVehicleHandle.getMaxX() - finishedVehicleHandle.getMinX()) / spacing + 1,
                hullPart, shipyardHandle.getStageIndex(ShipyardFrame.RIBS));

        for (int partIndex = 0; partIndex < yardCutStruct.getPartCount(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = yardCutStruct.getPart(partIndex);
            boolean cut = isCut(vehiclePartStruct);
            int lengths = cut
                    ? (vehiclePartStruct.getMaxX() - vehiclePartStruct.getMinX() - 1)
                    / ShipwrightSetting.SHIPYARD_CUT_LENGTH_SUB_VOXELS + 1
                    : 0;
            int layers = cut
                    ? (vehiclePartStruct.getMaxY() - vehiclePartStruct.getMinY() - 1)
                    / ShipwrightSetting.SHIPYARD_CUT_LAYER_SUB_VOXELS + 1
                    : 1;

            yardCutStruct.setPart(partIndex, yardCutStruct.addPieces(Math.max(1, lengths) * layers, partIndex,
                    shipyardHandle.getStageIndex(vehiclePartStruct.getRole())), lengths);
        }
    }

    private static int findHullPart(YardCutStruct yardCutStruct) {

        int hullPart = 0;
        int largest = EngineSetting.INDEX_NOT_FOUND;

        for (int partIndex = 0; partIndex < yardCutStruct.getPartCount(); partIndex++)
            if (yardCutStruct.getPart(partIndex).getRole() == VehiclePartRole.HULL
                    && yardCutStruct.getPart(partIndex).getBoxCount() > largest) {
                hullPart = partIndex;
                largest = yardCutStruct.getPart(partIndex).getBoxCount();
            }

        return hullPart;
    }

    private static int countLengths(VehicleHandle finishedVehicleHandle) {
        return (finishedVehicleHandle.getMaxX() - finishedVehicleHandle.getMinX())
                / ShipwrightSetting.SHIPYARD_CUT_LENGTH_SUB_VOXELS + 1;
    }

    private static boolean isCut(VehiclePartStruct vehiclePartStruct) {
        return (vehiclePartStruct.getRole().isStatic() && vehiclePartStruct.getRole().isSolid()
                || vehiclePartStruct.getRole() == VehiclePartRole.ENVELOPE)
                && vehiclePartStruct.getQuadCount() == 0
                && vehiclePartStruct.getBoxCount() > ShipwrightSetting.SHIPYARD_CUT_BOXES;
    }

    private static void measurePieces(
            YardCutStruct yardCutStruct,
            ShipyardHandle shipyardHandle,
            VehicleHandle finishedVehicleHandle) {

        LongIterator blocks = yardCutStruct.getOwnerGrid().getBlocks().iterator();

        while (blocks.hasNext()) {

            long block = blocks.nextLong();
            byte[] cells = getCells(yardCutStruct.getOwnerGrid(), block);
            int minX = Coordinate3Long.unpackX(block) * EngineSetting.SUB_VOXEL_RESOLUTION;
            int minY = Coordinate3Long.unpackY(block) * EngineSetting.SUB_VOXEL_RESOLUTION;
            int minZ = Coordinate3Long.unpackZ(block) * EngineSetting.SUB_VOXEL_RESOLUTION;

            for (int cell = 0; cell < cells.length; cell++) {

                if (cells[cell] == GeometrySetting.SUB_VOXEL_EMPTY_CELL)
                    continue;

                int partIndex = (cells[cell] & EngineSetting.UNSIGNED_BYTE_MASK) - 1;
                int x = minX + SubVoxelGridStruct.toCellX(cell);
                int y = minY + SubVoxelGridStruct.toCellY(cell);
                int z = minZ + SubVoxelGridStruct.toCellZ(cell);

                yardCutStruct.addCell(
                        findPiece(yardCutStruct, shipyardHandle, finishedVehicleHandle, partIndex, x, y, z),
                        yardCutStruct.getCellKilograms(partIndex), x, y, z);
            }
        }

        for (int partIndex = 0; partIndex < yardCutStruct.getPartCount(); partIndex++)
            measureRope(yardCutStruct, partIndex);
    }

    private static void measureRope(YardCutStruct yardCutStruct, int partIndex) {

        VehiclePartStruct vehiclePartStruct = yardCutStruct.getPart(partIndex);

        if (vehiclePartStruct.getQuadCount() == 0)
            return;

        int piece = yardCutStruct.getFirstPiece(partIndex);

        yardCutStruct.addKilograms(piece, ShipwrightSetting.SHIPYARD_ROPE_KILOGRAMS);
        yardCutStruct.includeBounds(piece, vehiclePartStruct.getMinX(), vehiclePartStruct.getMinY(),
                vehiclePartStruct.getMinZ(), vehiclePartStruct.getMaxX(), vehiclePartStruct.getMaxY(),
                vehiclePartStruct.getMaxZ());
    }

    private static int findPiece(
            YardCutStruct yardCutStruct,
            ShipyardHandle shipyardHandle,
            VehicleHandle finishedVehicleHandle,
            int partIndex,
            int x,
            int y,
            int z) {

        VehiclePartStruct vehiclePartStruct = yardCutStruct.getPart(partIndex);

        if (vehiclePartStruct.getRole() == VehiclePartRole.HULL) {

            int bone = findBone(yardCutStruct, shipyardHandle, finishedVehicleHandle, x, y, z);

            if (bone != EngineSetting.INDEX_NOT_FOUND)
                return bone;
        }

        int lengths = yardCutStruct.getLengthCount(partIndex);

        if (lengths == 0)
            return yardCutStruct.getFirstPiece(partIndex);

        return yardCutStruct.getFirstPiece(partIndex)
                + (y - vehiclePartStruct.getMinY()) / ShipwrightSetting.SHIPYARD_CUT_LAYER_SUB_VOXELS * lengths
                + (x - vehiclePartStruct.getMinX()) / ShipwrightSetting.SHIPYARD_CUT_LENGTH_SUB_VOXELS;
    }

    private static int findBone(
            YardCutStruct yardCutStruct,
            ShipyardHandle shipyardHandle,
            VehicleHandle finishedVehicleHandle,
            int x,
            int y,
            int z) {

        ShipyardStageStruct spineShipyardStageStruct =
                shipyardHandle.getStage(shipyardHandle.getStageIndex(ShipyardFrame.SPINE));
        ShipyardStageStruct ribsShipyardStageStruct =
                shipyardHandle.getStage(shipyardHandle.getStageIndex(ShipyardFrame.RIBS));
        int along = x - finishedVehicleHandle.getMinX();
        int across = Math.abs(EngineSetting.HALVES_PER_WHOLE * z + 1
                - finishedVehicleHandle.getMinZ() - finishedVehicleHandle.getMaxZ());
        boolean spine = across < spineShipyardStageStruct.getWidth();
        int rib = along / ribsShipyardStageStruct.getSpacing();
        boolean ribbed = along - rib * ribsShipyardStageStruct.getSpacing() < ribsShipyardStageStruct.getWidth();

        if (!spine && !ribbed || !isHeart(yardCutStruct, x, y, z))
            return EngineSetting.INDEX_NOT_FOUND;

        return spine
                ? along / ShipwrightSetting.SHIPYARD_CUT_LENGTH_SUB_VOXELS
                : countLengths(finishedVehicleHandle) + rib;
    }

    private static boolean isHeart(YardCutStruct yardCutStruct, int x, int y, int z) {
        return isHull(yardCutStruct, x - 1, y, z) && isHull(yardCutStruct, x + 1, y, z)
                && isHull(yardCutStruct, x, y - 1, z) && isHull(yardCutStruct, x, y + 1, z)
                && isHull(yardCutStruct, x, y, z - 1) && isHull(yardCutStruct, x, y, z + 1);
    }

    private static boolean isHull(YardCutStruct yardCutStruct, int x, int y, int z) {

        int partIndex = yardCutStruct.getOwnerGrid().getPart(x, y, z);

        return partIndex != EngineSetting.INDEX_NOT_FOUND
                && yardCutStruct.getPart(partIndex).getRole() == VehiclePartRole.HULL;
    }

    // Courses \\

    private void assignCourses(
            YardCutStruct yardCutStruct,
            ShipyardHandle shipyardHandle,
            ObjectArrayList<VehiclePartStruct> courses,
            IntArrayList courseStages,
            FloatArrayList courseKilograms) {

        float total = 0f;

        for (int piece = 0; piece < yardCutStruct.getPieceCount(); piece++)
            total += yardCutStruct.getPieceKilograms(piece);

        float load = Math.clamp(total / ShipwrightSetting.SHIPYARD_COURSES_WANTED,
                ShipwrightSetting.SHIPYARD_LOAD_KILOGRAMS_MIN, ShipwrightSetting.SHIPYARD_LOAD_KILOGRAMS_MAX);
        int layer = ShipwrightSetting.SHIPYARD_CUT_LAYER_SUB_VOXELS;

        do {

            courses.clear();
            courseStages.clear();
            courseKilograms.clear();
            addCourse(ShipwrightSetting.SHIPYARD_CRADLE_TEXTURE, VehiclePartRole.STRUCTURE, 0, courses, courseStages,
                    courseKilograms);
            stackCourses(yardCutStruct, shipyardHandle, load, layer, courses, courseStages, courseKilograms);
            load *= EngineSetting.HALVES_PER_WHOLE;
            layer *= EngineSetting.HALVES_PER_WHOLE;
        } while (courses.size() >= GeometrySetting.SUB_VOXEL_MAX_PARTS);
    }

    private static void stackCourses(
            YardCutStruct yardCutStruct,
            ShipyardHandle shipyardHandle,
            float load,
            int layer,
            ObjectArrayList<VehiclePartStruct> courses,
            IntArrayList courseStages,
            FloatArrayList courseKilograms) {

        long[] order = sortPieces(yardCutStruct, shipyardHandle, layer);
        int[] pieceCourses = new int[yardCutStruct.getPieceCount()];

        for (long key : order) {

            int piece = (int) (key & ShipwrightSetting.SHIPYARD_SORT_PIECE_MASK);
            int course = courses.size() - 1;
            String textureName = resolveTexture(yardCutStruct, shipyardHandle, piece);
            VehiclePartRole role = resolveCourseRole(yardCutStruct.getPart(yardCutStruct.getPiecePart(piece)));

            if (course == 0 || courseStages.getInt(course) != yardCutStruct.getPieceStage(piece)
                    || courseKilograms.getFloat(course) >= load || courses.get(course).getRole() != role
                    || !courses.get(course).getTextureName().equals(textureName))
                course = addCourse(textureName, role, yardCutStruct.getPieceStage(piece), courses, courseStages,
                        courseKilograms);

            pieceCourses[piece] = course;
            courseKilograms.set(course,
                    courseKilograms.getFloat(course) + yardCutStruct.getPieceKilograms(piece));
        }

        yardCutStruct.setPieceCourses(pieceCourses);
    }

    private static long[] sortPieces(YardCutStruct yardCutStruct, ShipyardHandle shipyardHandle, int layer) {

        long[] order = new long[yardCutStruct.getPieceCount()];
        int count = 0;

        for (int piece = 0; piece < order.length; piece++) {

            if (yardCutStruct.isPieceEmpty(piece))
                continue;

            String textureName = resolveTexture(yardCutStruct, shipyardHandle, piece);
            VehiclePartRole role = resolveCourseRole(yardCutStruct.getPart(yardCutStruct.getPiecePart(piece)));
            boolean bone = shipyardHandle.getStage(yardCutStruct.getPieceStage(piece)).getFrame().isDrawn();

            order[count++] = (long) yardCutStruct.getPieceStage(piece) << ShipwrightSetting.SHIPYARD_SORT_STAGE_SHIFT
                    | (bone ? 0L : (long) (yardCutStruct.getPieceBound(piece, EngineSetting.BOX_MIN_Y) / layer)
                    << ShipwrightSetting.SHIPYARD_SORT_LAYER_SHIFT)
                    | (long) (textureName.hashCode() & ShipwrightSetting.SHIPYARD_SORT_TEXTURE_MASK)
                    << ShipwrightSetting.SHIPYARD_SORT_TEXTURE_SHIFT
                    | (long) role.ordinal() << ShipwrightSetting.SHIPYARD_SORT_ROLE_SHIFT
                    | piece;
        }

        LongArrays.quickSort(order, 0, count);

        return LongArrays.trim(order, count);
    }

    private static String resolveTexture(YardCutStruct yardCutStruct, ShipyardHandle shipyardHandle, int piece) {

        String textureName = shipyardHandle.getStage(yardCutStruct.getPieceStage(piece)).getTextureName();

        return textureName.equals(CraftingSetting.BUILD_MATERIAL_TEXTURE_ANY)
                ? yardCutStruct.getPart(yardCutStruct.getPiecePart(piece)).getTextureName()
                : textureName;
    }

    private static VehiclePartRole resolveCourseRole(VehiclePartStruct vehiclePartStruct) {

        if (vehiclePartStruct.getRole().isClimbable())
            return VehiclePartRole.LADDER;

        return vehiclePartStruct.getRole().isSolid() ? VehiclePartRole.STRUCTURE : VehiclePartRole.RIGGING;
    }

    private static int addCourse(
            String textureName,
            VehiclePartRole role,
            int stageIndex,
            ObjectArrayList<VehiclePartStruct> courses,
            IntArrayList courseStages,
            FloatArrayList courseKilograms) {

        courses.add(new VehiclePartStruct(ShipwrightSetting.SHIPYARD_COURSE_NAME, role, textureName,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f));
        courseStages.add(stageIndex);
        courseKilograms.add(0f);

        return courses.size() - 1;
    }

    // Fill \\

    private static void fillCourses(
            YardCutStruct yardCutStruct,
            ShipyardHandle shipyardHandle,
            VehicleHandle finishedVehicleHandle,
            ObjectArrayList<VehiclePartStruct> courses,
            SubVoxelGridStruct drawnSubVoxelGridStruct,
            SubVoxelGridStruct solidSubVoxelGridStruct) {

        LongIterator blocks = yardCutStruct.getOwnerGrid().getBlocks().iterator();
        byte[] drawnCells = new byte[GeometrySetting.SUB_VOXEL_CELL_COUNT];
        byte[] solidCells = new byte[GeometrySetting.SUB_VOXEL_CELL_COUNT];

        while (blocks.hasNext()) {

            long block = blocks.nextLong();
            int blockX = Coordinate3Long.unpackX(block);
            int blockY = Coordinate3Long.unpackY(block);
            int blockZ = Coordinate3Long.unpackZ(block);
            byte[] cells = getCells(yardCutStruct.getOwnerGrid(), block);

            for (int cell = 0; cell < cells.length; cell++) {

                drawnCells[cell] = GeometrySetting.SUB_VOXEL_EMPTY_CELL;
                solidCells[cell] = GeometrySetting.SUB_VOXEL_EMPTY_CELL;

                if (cells[cell] == GeometrySetting.SUB_VOXEL_EMPTY_CELL)
                    continue;

                int course = yardCutStruct.getPieceCourse(findPiece(
                        yardCutStruct, shipyardHandle, finishedVehicleHandle,
                        (cells[cell] & EngineSetting.UNSIGNED_BYTE_MASK) - 1,
                        blockX * EngineSetting.SUB_VOXEL_RESOLUTION + SubVoxelGridStruct.toCellX(cell),
                        blockY * EngineSetting.SUB_VOXEL_RESOLUTION + SubVoxelGridStruct.toCellY(cell),
                        blockZ * EngineSetting.SUB_VOXEL_RESOLUTION + SubVoxelGridStruct.toCellZ(cell)));

                drawnCells[cell] = (byte) (course + 1);

                if (courses.get(course).getRole().isSolid())
                    solidCells[cell] = drawnCells[cell];
            }

            drawnSubVoxelGridStruct.setBlockCells(
                    blockX, blockY + ShipwrightSetting.SHIPYARD_RAISE_BLOCKS, blockZ, drawnCells);
            solidSubVoxelGridStruct.setBlockCells(
                    blockX, blockY + ShipwrightSetting.SHIPYARD_RAISE_BLOCKS, blockZ, solidCells);
        }

        for (int piece = 0; piece < yardCutStruct.getPieceCount(); piece++)
            if (!yardCutStruct.isPieceEmpty(piece))
                includePiece(yardCutStruct, piece, courses.get(yardCutStruct.getPieceCourse(piece)));

        for (int partIndex = 0; partIndex < yardCutStruct.getPartCount(); partIndex++)
            copyShape(yardCutStruct, partIndex, courses);
    }

    private static void includePiece(
            YardCutStruct yardCutStruct,
            int piece,
            VehiclePartStruct courseVehiclePartStruct) {

        int raise = ShipwrightSetting.SHIPYARD_RAISE_BLOCKS * EngineSetting.SUB_VOXEL_RESOLUTION;

        courseVehiclePartStruct.includeBounds(
                yardCutStruct.getPieceBound(piece, EngineSetting.BOX_MIN_X),
                yardCutStruct.getPieceBound(piece, EngineSetting.BOX_MIN_Y) + raise,
                yardCutStruct.getPieceBound(piece, EngineSetting.BOX_MIN_Z),
                yardCutStruct.getPieceBound(piece, EngineSetting.BOX_MAX_X),
                yardCutStruct.getPieceBound(piece, EngineSetting.BOX_MAX_Y) + raise,
                yardCutStruct.getPieceBound(piece, EngineSetting.BOX_MAX_Z));
    }

    private static void copyShape(
            YardCutStruct yardCutStruct,
            int partIndex,
            ObjectArrayList<VehiclePartStruct> courses) {

        VehiclePartStruct vehiclePartStruct = yardCutStruct.getPart(partIndex);
        int raise = ShipwrightSetting.SHIPYARD_RAISE_BLOCKS * EngineSetting.SUB_VOXEL_RESOLUTION;
        int piece = yardCutStruct.getFirstPiece(partIndex);

        if (yardCutStruct.isPieceEmpty(piece))
            return;

        VehiclePartStruct courseVehiclePartStruct = courses.get(yardCutStruct.getPieceCourse(piece));

        for (int quad = 0; quad < vehiclePartStruct.getQuadCount(); quad++)
            courseVehiclePartStruct.addQuad(vehiclePartStruct, quad, raise);

        if (!vehiclePartStruct.getRole().isClimbable())
            return;

        for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
            courseVehiclePartStruct.addBox(
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X),
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y) + raise,
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z),
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X),
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y) + raise,
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z));
    }

    private static void layCradle(
            VehiclePartStruct cradleVehiclePartStruct,
            IntArrayList posts,
            SubVoxelGridStruct subVoxelGridStruct) {
        for (int post = 0; post < posts.size(); post += ShipwrightSetting.YARD_POST_INT_STRIDE) {

            int x = posts.getInt(post);
            int z = posts.getInt(post + 1);
            int bottom = posts.getInt(post + ShipwrightSetting.YARD_POST_BOTTOM);
            int top = posts.getInt(post + ShipwrightSetting.YARD_POST_TOP);
            int cap = Math.max(bottom, top - ShipwrightSetting.YARD_CAP_THICKNESS);

            layTimber(cradleVehiclePartStruct, subVoxelGridStruct, x, z, ShipwrightSetting.YARD_POST_HALF_WIDTH,
                    ShipwrightSetting.YARD_POST_HALF_WIDTH, bottom, cap);
            layTimber(cradleVehiclePartStruct, subVoxelGridStruct, x, z, ShipwrightSetting.YARD_POST_HALF_WIDTH,
                    ShipwrightSetting.YARD_CAP_HALF_LENGTH, cap, top);
        }
    }

    private static void layTimber(
            VehiclePartStruct cradleVehiclePartStruct,
            SubVoxelGridStruct subVoxelGridStruct,
            int x,
            int z,
            int halfLength,
            int halfWidth,
            int bottom,
            int top) {

        int minX = Math.max(0, x - halfLength);
        int minZ = Math.max(0, z - halfWidth);

        if (bottom >= top)
            return;

        subVoxelGridStruct.fillBox(minX, bottom, minZ, x + halfLength, top, z + halfWidth, 0, true);
        cradleVehiclePartStruct.includeBounds(minX, bottom, minZ, x + halfLength, top, z + halfWidth);
    }
}
