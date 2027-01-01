package application.bootstrap.itempipeline.itemrotationmanager;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemSurfaceStruct;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ItemRotationBufferSystem extends SystemPackage {

    /*
     * Builds the 24 item face-spin rotation matrices at create and pushes them
     * to the ItemRotationData UBO once at awake. Never updated again — rotation
     * data is static. The same matrices are kept for code that places world
     * items on the CPU, and rounded into whole quarter turns for code that
     * turns sub-voxel cells, so the shader, the transforms and every cell an
     * item claims always agree on how an item is turned, and
     * findNearestOrientation() snaps any free rotation onto the closest one.
     * It is also the one place the shared placement rules live: the box a
     * turned shape reaches, the corner that sets a shape flush on a face, the
     * orientation an item set against a face takes, the orientation an item
     * takes when whatever it stands in turns about the vertical, and an
     * item's transform, so world items, cargo aboard a vehicle and furniture
     * in a turned construct are placed alike. The room over a piece of
     * furniture's board is turned with it here too, and a thing bound with a
     * spine is stood on end in it with the spine out, whoever sets it there.
     */

    // Internal
    private UBOManager uboManager;

    // Rotations
    private Matrix4[] rotations;

    // Cell Rotations
    private int[] cellRotations;
    private int cellRotationStride;

    // Turns
    private int[] turnedOrientations;
    private int spineOrientation;

    // Internal \\

    @Override
    protected void create() {

        // Cell Rotations
        this.cellRotationStride = EngineSetting.AXIS_COUNT * EngineSetting.AXIS_COUNT;

        buildRotations();
    }

    @Override
    protected void get() {
        this.uboManager = get(UBOManager.class);
    }

    @Override
    protected void awake() {
        pushItemRotationData();
    }

    // Buffer \\

    private void buildRotations() {

        this.rotations = new Matrix4[WorldSetting.ENCODED_ORIENTATION_COUNT];
        this.cellRotations = new int[rotations.length * cellRotationStride];

        for (Direction3Vector face : Direction3Vector.VALUES) {
            for (int spin = 0; spin < EngineSetting.QUARTERS_PER_TURN; spin++) {
                int index = face.ordinal() * EngineSetting.QUARTERS_PER_TURN + spin;

                rotations[index] = buildRotation(face, spin);
                writeCellRotation(index, rotations[index]);
            }
        }

        buildTurns();
    }

    private void buildTurns() {

        int turnCount = WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT;
        Direction3Vector up = Direction3Vector.UP;

        this.turnedOrientations = new int[rotations.length * turnCount];

        for (int orientation = 0; orientation < rotations.length; orientation++)
            for (int quarterTurns = 0; quarterTurns < turnCount; quarterTurns++)
                turnedOrientations[orientation * turnCount + quarterTurns] = findNearestOrientation(
                        axisRotation(up.x, up.y, up.z, quarterTurns * EngineSetting.QUARTER_TURN_DEGREES)
                                .multiply(rotations[orientation]));

        while (!standsSpineOut(spineOrientation))
            spineOrientation++;
    }

    private boolean standsSpineOut(int orientation) {

        int base = orientation * cellRotationStride;

        return cellRotations[base + EngineSetting.AXIS_Z * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_X] < 0
                && cellRotations[base + EngineSetting.AXIS_Y * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z] > 0;
    }

    private void pushItemRotationData() {

        UBOHandle uboHandle = uboManager.getUBOHandleFromUBOName(ItemSetting.ITEM_ROTATION_DATA_UBO);

        uboHandle.updateUniform(ItemSetting.UNIFORM_ROTATIONS, rotations);
        uboManager.push(uboHandle);
    }

    private void writeCellRotation(int orientation, Matrix4 rotation) {

        int base = orientation * cellRotationStride;

        for (int row = 0; row < EngineSetting.AXIS_COUNT; row++)
            for (int column = 0; column < EngineSetting.AXIS_COUNT; column++)
                cellRotations[base + row * EngineSetting.AXIS_COUNT + column] = Math.round(
                        rotation.val[column * EngineSetting.VECTOR4_COMPONENT_COUNT + row]);
    }

    // Rotations \\

    private Matrix4 buildRotation(Direction3Vector face, int spin) {

        Matrix4 faceRot = faceRotation(face);
        Matrix4 spinRot = axisRotation(face.x, face.y, face.z, spin * EngineSetting.QUARTER_TURN_DEGREES);

        return spinRot.multiply(faceRot);
    }

    private Matrix4 faceRotation(Direction3Vector face) {
        switch (face) {
            case UP:
                return new Matrix4();
            case DOWN:
                return rotX(EngineSetting.HALF_TURN_DEGREES);
            case NORTH:
                return rotX(EngineSetting.QUARTER_TURN_DEGREES);
            case SOUTH:
                return rotX(-EngineSetting.QUARTER_TURN_DEGREES);
            case EAST:
                return rotZ(-EngineSetting.QUARTER_TURN_DEGREES);
            case WEST:
                return rotZ(EngineSetting.QUARTER_TURN_DEGREES);
            default:
                return new Matrix4();
        }
    }

    private Matrix4 rotX(float deg) {

        float r = (float) Math.toRadians(deg);
        float c = (float) Math.cos(r);
        float s = (float) Math.sin(r);

        return new Matrix4(
                1, 0, 0, 0,
                0, c, -s, 0,
                0, s, c, 0,
                0, 0, 0, 1);
    }

    private Matrix4 rotZ(float deg) {

        float r = (float) Math.toRadians(deg);
        float c = (float) Math.cos(r);
        float s = (float) Math.sin(r);

        return new Matrix4(
                c, -s, 0, 0,
                s, c, 0, 0,
                0, 0, 1, 0,
                0, 0, 0, 1);
    }

    private Matrix4 axisRotation(float ax, float ay, float az, float deg) {

        float r = (float) Math.toRadians(deg);
        float c = (float) Math.cos(r);
        float s = (float) Math.sin(r);
        float t = 1f - c;
        float len = (float) Math.sqrt(ax * ax + ay * ay + az * az);

        if (len == 0f)
            return new Matrix4();

        ax /= len;
        ay /= len;
        az /= len;

        return new Matrix4(
                t * ax * ax + c, t * ax * ay - s * az, t * ax * az + s * ay, 0,
                t * ax * ay + s * az, t * ay * ay + c, t * ay * az - s * ax, 0,
                t * ax * az - s * ay, t * ay * az + s * ax, t * az * az + c, 0,
                0, 0, 0, 1);
    }

    // Shape \\

    public int getShapeMin(ItemShapeStruct itemShapeStruct, int orientation, int axis) {
        return Math.min(rotateShapeFirst(itemShapeStruct, orientation, axis),
                rotateShapeLast(itemShapeStruct, orientation, axis));
    }

    public int getShapeMax(ItemShapeStruct itemShapeStruct, int orientation, int axis) {
        return Math.max(rotateShapeFirst(itemShapeStruct, orientation, axis),
                rotateShapeLast(itemShapeStruct, orientation, axis));
    }

    public int getShapeExtent(ItemShapeStruct itemShapeStruct, int orientation, int axis) {
        return getShapeMax(itemShapeStruct, orientation, axis) - getShapeMin(itemShapeStruct, orientation, axis) + 1;
    }

    private int rotateShapeFirst(ItemShapeStruct itemShapeStruct, int orientation, int axis) {
        return rotateCell(orientation, axis, itemShapeStruct.getOffsetX(), itemShapeStruct.getOffsetY(),
                itemShapeStruct.getOffsetZ());
    }

    private int rotateShapeLast(ItemShapeStruct itemShapeStruct, int orientation, int axis) {
        return rotateCell(
                orientation,
                axis,
                itemShapeStruct.getOffsetX() + itemShapeStruct.getSizeX() - 1,
                itemShapeStruct.getOffsetY() + itemShapeStruct.getSizeY() - 1,
                itemShapeStruct.getOffsetZ() + itemShapeStruct.getSizeZ() - 1);
    }

    public int resolveFlushCorner(
            ItemShapeStruct itemShapeStruct,
            int orientation,
            int axis,
            int anchor,
            int faceComponent) {

        int low = getShapeMin(itemShapeStruct, orientation, axis);
        int high = getShapeMax(itemShapeStruct, orientation, axis);

        if (faceComponent > 0)
            return anchor - low;

        if (faceComponent < 0)
            return anchor - high;

        return anchor - (low + high) / EngineSetting.HALVES_PER_WHOLE;
    }

    // Surface \\

    public void resolveSurface(
            ItemSurfaceStruct itemSurfaceStruct,
            int orientation,
            int[] corner,
            int[] outMin,
            int[] outSize) {
        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int first = rotateCell(orientation, axis, itemSurfaceStruct.getMinX(), itemSurfaceStruct.getMinY(),
                    itemSurfaceStruct.getMinZ());
            int last = rotateCell(
                    orientation,
                    axis,
                    itemSurfaceStruct.getMinX() + itemSurfaceStruct.getSizeX() - 1,
                    itemSurfaceStruct.getMinY() + itemSurfaceStruct.getSizeY() - 1,
                    itemSurfaceStruct.getMinZ() + itemSurfaceStruct.getSizeZ() - 1);

            outMin[axis] = corner[axis] + Math.min(first, last);
            outSize[axis] = Math.abs(last - first) + 1;
        }
    }

    public int getSurfaceLengthAxis(int[] size) {
        return size[EngineSetting.AXIS_X] >= size[EngineSetting.AXIS_Z] ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;
    }

    public boolean findBoard(
            ItemDefinitionHandle hostItemDefinitionHandle,
            int hostOrientation,
            int[] hostCorner,
            int[] cell,
            int[] outMin,
            int[] outSize) {

        ObjectArrayList<ItemSurfaceStruct> surfaces = hostItemDefinitionHandle.getSurfaces();

        if (!isUpright(hostOrientation))
            return false;

        for (int i = 0; i < surfaces.size(); i++) {

            if (!surfaces.get(i).isBoard())
                continue;

            resolveSurface(surfaces.get(i), hostOrientation, hostCorner, outMin, outSize);

            if (holds(outMin, outSize, cell))
                return true;
        }

        return false;
    }

    private static boolean holds(int[] min, int[] size, int[] cell) {

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            if (cell[axis] < min[axis] || cell[axis] >= min[axis] + size[axis])
                return false;

        return true;
    }

    public boolean isUpright(int orientation) {
        return orientation / EngineSetting.QUARTERS_PER_TURN == ItemSetting.DEFAULT_BLOCK_DIRECTION;
    }

    public int getSpineOrientation(int hostOrientation) {
        return turnOrientation(spineOrientation, hostOrientation % EngineSetting.QUARTERS_PER_TURN);
    }

    public boolean resolveBoardCorner(
            ItemShapeStruct itemShapeStruct,
            int orientation,
            int[] min,
            int[] size,
            int[] cell,
            int step,
            int[] outCorner) {

        int lengthAxis = getSurfaceLengthAxis(size);

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int slack = size[axis] - getShapeExtent(itemShapeStruct, orientation, axis);
            int inset = axis == EngineSetting.AXIS_Y ? 0 : slack >> 1;

            if (axis == lengthAxis)
                inset = Math.clamp(cell[axis] - min[axis] - (size[axis] - slack >> 1), 0, Math.max(slack, 0))
                        + ((step & 1) == 0 ? step >> 1 : -(step + 1 >> 1));

            if (inset < 0 || inset > slack)
                return false;

            outCorner[axis] = min[axis] + inset - getShapeMin(itemShapeStruct, orientation, axis);
        }

        return true;
    }

    // Placement \\

    public int resolvePlacementOrientation(Direction3Vector hitFace, Vector3 viewDirection) {

        Direction3Vector facing;

        if (hitFace == Direction3Vector.UP || hitFace == Direction3Vector.DOWN)
            facing = Direction3Vector.VALUES[ItemSetting.DEFAULT_BLOCK_DIRECTION];
        else
            facing = hitFace;

        int spin = 0;

        if (facing == Direction3Vector.UP || facing == Direction3Vector.DOWN) {

            float ax = Math.abs(viewDirection.x);
            float az = Math.abs(viewDirection.z);

            if (ax >= az)
                spin = viewDirection.x > 0 ? 1 : EngineSetting.THREE_QUARTER_TURN_QUARTERS;
            else
                spin = viewDirection.z > 0 ? 0 : EngineSetting.HALF_TURN_QUARTERS;
        }

        return facing.ordinal() * EngineSetting.QUARTERS_PER_TURN + spin;
    }

    // Transform \\

    public Matrix4 composeTransform(float cornerX, float cornerY, float cornerZ, int orientation, Matrix4 out) {
        return out.set(
                1, 0, 0, cornerX + EngineSetting.CELL_CENTER_OFFSET,
                0, 1, 0, cornerY + EngineSetting.CELL_CENTER_OFFSET,
                0, 0, 1, cornerZ + EngineSetting.CELL_CENTER_OFFSET,
                0, 0, 0, 1)
                .multiply(rotations[orientation])
                .multiply(
                        1, 0, 0, -EngineSetting.CELL_CENTER_OFFSET,
                        0, 1, 0, -EngineSetting.CELL_CENTER_OFFSET,
                        0, 0, 1, -EngineSetting.CELL_CENTER_OFFSET,
                        0, 0, 0, 1);
    }

    // Accessible \\

    public Matrix4 getRotation(int orientation) {
        return rotations[orientation];
    }

    public int findNearestOrientation(Matrix4 rotation) {

        int nearest = 0;
        float bestAlignment = -Float.MAX_VALUE;

        for (int orientation = 0; orientation < rotations.length; orientation++) {

            float alignment = 0f;

            for (int column = 0; column < EngineSetting.AXIS_COUNT; column++)
                for (int row = 0; row < EngineSetting.AXIS_COUNT; row++) {
                    int index = column * EngineSetting.VECTOR4_COMPONENT_COUNT + row;

                    alignment += rotations[orientation].val[index] * rotation.val[index];
                }

            if (alignment <= bestAlignment)
                continue;

            bestAlignment = alignment;
            nearest = orientation;
        }

        return nearest;
    }

    public int turnOrientation(int orientation, int quarterTurns) {

        int turnCount = WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT;

        return turnedOrientations[orientation * turnCount + Math.floorMod(quarterTurns, turnCount)];
    }

    public int rotateCell(int orientation, int axis, int x, int y, int z) {

        int base = orientation * cellRotationStride + axis * EngineSetting.AXIS_COUNT;

        return toCell(cellRotations[base + EngineSetting.AXIS_X] * toCentre(x)
                + cellRotations[base + EngineSetting.AXIS_Y] * toCentre(y)
                + cellRotations[base + EngineSetting.AXIS_Z] * toCentre(z));
    }

    public int unrotateCell(int orientation, int axis, int x, int y, int z) {

        int base = orientation * cellRotationStride + axis;

        return toCell(cellRotations[base + EngineSetting.AXIS_X * EngineSetting.AXIS_COUNT] * toCentre(x)
                + cellRotations[base + EngineSetting.AXIS_Y * EngineSetting.AXIS_COUNT] * toCentre(y)
                + cellRotations[base + EngineSetting.AXIS_Z * EngineSetting.AXIS_COUNT] * toCentre(z));
    }

    private static int toCentre(int cell) {
        return EngineSetting.HALVES_PER_WHOLE * cell + 1 - EngineSetting.SUB_VOXEL_RESOLUTION;
    }

    private static int toCell(int centre) {
        return (centre + EngineSetting.SUB_VOXEL_RESOLUTION - 1) / EngineSetting.HALVES_PER_WHOLE;
    }
}