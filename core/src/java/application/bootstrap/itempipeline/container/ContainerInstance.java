package application.bootstrap.itempipeline.container;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Int;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ContainerInstance extends InstancePackage {

    /*
     * The inside of a backpack or chest: a box measured in sub-voxels, and the
     * items packed into it by the exact cells their shapes fill, so one item
     * can sit in the hollow of another. Items settle under gravity — a drop
     * enters from the top of the box and falls until it rests on the floor or
     * on something below. place() and remove() are the only paths that change
     * which cells are taken, and mergeStack() the only one that tops up the
     * stacks already inside. A container never holds itself, directly or
     * through a container packed inside it. The revision counts every change
     * to the contents, so a view of the container knows when to redraw.
     */

    // Size
    private int sizeX;
    private int sizeY;
    private int sizeZ;

    // Cells
    private ContainerSlotStruct[] cells;

    // Slots
    private ObjectArrayList<ContainerSlotStruct> slots;

    // Revision
    private int revision;

    // Ray Scratch
    private int[] sizes;
    private float[] origins;
    private float[] directions;

    // Constructor \\

    public void constructor(Vector3Int size) {

        // Size
        this.sizeX = size.x;
        this.sizeY = size.y;
        this.sizeZ = size.z;

        // Cells
        this.cells = new ContainerSlotStruct[sizeX * sizeY * sizeZ];

        // Slots
        this.slots = new ObjectArrayList<>();

        // Ray Scratch
        this.sizes = new int[] { sizeX, sizeY, sizeZ };
        this.origins = new float[EngineSetting.AXIS_COUNT];
        this.directions = new float[EngineSetting.AXIS_COUNT];
    }

    // Placement \\

    public boolean accepts(ItemInstance itemInstance) {
        return !itemInstance.hasContainer()
                || (itemInstance.getContainerInstance() != this
                        && !itemInstance.getContainerInstance().holdsContainer(this));
    }

    public boolean fits(ItemInstance itemInstance, int x, int y, int z, int rotation) {

        ItemShapeStruct itemShapeStruct = itemInstance.getItemDefinitionHandle().getShape();

        if (x < 0 || y < 0 || z < 0
                || x + itemShapeStruct.getRotatedSizeX(rotation) > sizeX
                || y + itemShapeStruct.getSizeY() > sizeY
                || z + itemShapeStruct.getRotatedSizeZ(rotation) > sizeZ)
            return false;

        for (int i = 0; i < itemShapeStruct.getCellCount(); i++)
            if (cells[toCellIndex(
                    x + itemShapeStruct.getRotatedCellX(i, rotation),
                    y + itemShapeStruct.getCellY(i),
                    z + itemShapeStruct.getRotatedCellZ(i, rotation))] != null)
                return false;

        return true;
    }

    public ContainerSlotStruct place(ItemInstance itemInstance, int x, int y, int z, int rotation) {

        if (!accepts(itemInstance))
            throwException("A container cannot hold itself or a container that holds it.");

        if (!fits(itemInstance, x, y, z, rotation))
            throwException("Item '" + itemInstance.getItemDefinitionHandle().getItemName()
                    + "' does not fit at (" + x + ", " + y + ", " + z + ") in its container.");

        ContainerSlotStruct containerSlotStruct = new ContainerSlotStruct(
                itemInstance, x, y, z, ItemShapeStruct.normalizeRotation(rotation));

        writeCells(containerSlotStruct, containerSlotStruct);
        slots.add(containerSlotStruct);
        revision++;

        return containerSlotStruct;
    }

    public void remove(ContainerSlotStruct containerSlotStruct) {

        if (!slots.remove(containerSlotStruct))
            return;

        writeCells(containerSlotStruct, null);
        revision++;
    }

    public int findRestingY(ItemInstance itemInstance, int x, int z, int rotation) {

        int y = sizeY - itemInstance.getItemDefinitionHandle().getShape().getSizeY();

        if (y < 0 || !fits(itemInstance, x, y, z, rotation))
            return EngineSetting.INDEX_NOT_FOUND;

        while (y > 0 && fits(itemInstance, x, y - 1, z, rotation))
            y--;

        return y;
    }

    public ContainerSlotStruct autoPlace(ItemInstance itemInstance) {

        if (!accepts(itemInstance))
            return null;

        ItemShapeStruct itemShapeStruct = itemInstance.getItemDefinitionHandle().getShape();
        int bestY = EngineSetting.INDEX_NOT_FOUND;
        int bestX = 0;
        int bestZ = 0;
        int bestRotation = 0;

        for (int rotation = 0; rotation < ItemSetting.ITEM_ROTATION_COUNT; rotation++)
            for (int z = 0; z + itemShapeStruct.getRotatedSizeZ(rotation) <= sizeZ; z++)
                for (int x = 0; x + itemShapeStruct.getRotatedSizeX(rotation) <= sizeX; x++) {

                    int y = findRestingY(itemInstance, x, z, rotation);

                    if (y == EngineSetting.INDEX_NOT_FOUND)
                        continue;

                    if (bestY != EngineSetting.INDEX_NOT_FOUND && y >= bestY)
                        continue;

                    bestY = y;
                    bestX = x;
                    bestZ = z;
                    bestRotation = rotation;

                    if (bestY == 0)
                        return place(itemInstance, bestX, bestY, bestZ, bestRotation);
                }

        if (bestY == EngineSetting.INDEX_NOT_FOUND)
            return null;

        return place(itemInstance, bestX, bestY, bestZ, bestRotation);
    }

    // Stacks \\

    public ContainerSlotStruct placeCentered(ItemInstance itemInstance) {

        if (!accepts(itemInstance))
            return null;

        for (int shift = 0; shift <= Math.max(sizeX, sizeZ) >> 1; shift++)
            for (int rotation = 0; rotation < ItemSetting.ITEM_ROTATION_COUNT; rotation++) {

                ContainerSlotStruct containerSlotStruct = placeShifted(itemInstance, shift, rotation);

                if (containerSlotStruct != null)
                    return containerSlotStruct;
            }

        return autoPlace(itemInstance);
    }

    private ContainerSlotStruct placeShifted(ItemInstance itemInstance, int shift, int rotation) {

        ItemShapeStruct itemShapeStruct = itemInstance.getItemDefinitionHandle().getShape();
        int x = (sizeX - itemShapeStruct.getRotatedSizeX(rotation)) >> 1;
        int z = (sizeZ - itemShapeStruct.getRotatedSizeZ(rotation)) >> 1;

        if (fits(itemInstance, x + shift, 0, z, rotation))
            return place(itemInstance, x + shift, 0, z, rotation);

        if (fits(itemInstance, x - shift, 0, z, rotation))
            return place(itemInstance, x - shift, 0, z, rotation);

        if (fits(itemInstance, x, 0, z + shift, rotation))
            return place(itemInstance, x, 0, z + shift, rotation);

        return fits(itemInstance, x, 0, z - shift, rotation)
                ? place(itemInstance, x, 0, z - shift, rotation)
                : null;
    }

    public int getStackRoom(ItemInstance itemInstance) {

        int room = 0;

        for (int i = 0; i < slots.size(); i++)
            if (slots.get(i).getItemInstance().stacksWith(itemInstance))
                room += slots.get(i).getItemInstance().getStackRoom();

        return room;
    }

    public boolean mergeStack(ItemInstance itemInstance) {

        for (int i = 0; i < slots.size() && !itemInstance.isSpent(); i++) {

            ItemInstance stackItemInstance = slots.get(i).getItemInstance();

            if (stackItemInstance.stacksWith(itemInstance) && stackItemInstance.absorb(itemInstance) > 0)
                revision++;
        }

        return itemInstance.isSpent();
    }

    // Raycast \\

    public ContainerSlotStruct raycast(Vector3 origin, Vector3 direction) {
        return traverse(origin, direction, null);
    }

    public boolean raycastPoint(Vector3 origin, Vector3 direction, Vector3 out) {
        return traverse(origin, direction, out) != null;
    }

    private ContainerSlotStruct traverse(Vector3 origin, Vector3 direction, Vector3 hitPoint) {

        float entry = resolveEntryDistance(origin, direction);

        if (entry == Float.MAX_VALUE)
            return null;

        float start = entry + ItemSetting.CONTAINER_RAY_EPSILON;
        int x = clampCell(origin.x + direction.x * start, sizeX);
        int y = clampCell(origin.y + direction.y * start, sizeY);
        int z = clampCell(origin.z + direction.z * start, sizeZ);

        int stepX = direction.x > 0 ? 1 : -1;
        int stepY = direction.y > 0 ? 1 : -1;
        int stepZ = direction.z > 0 ? 1 : -1;

        float nextX = resolveNextBoundary(origin.x, direction.x, x, start);
        float nextY = resolveNextBoundary(origin.y, direction.y, y, start);
        float nextZ = resolveNextBoundary(origin.z, direction.z, z, start);

        float deltaX = direction.x != 0f ? Math.abs(1f / direction.x) : Float.MAX_VALUE;
        float deltaY = direction.y != 0f ? Math.abs(1f / direction.y) : Float.MAX_VALUE;
        float deltaZ = direction.z != 0f ? Math.abs(1f / direction.z) : Float.MAX_VALUE;

        float entered = entry;

        while (isInside(x, y, z)) {

            ContainerSlotStruct containerSlotStruct = cells[toCellIndex(x, y, z)];

            if (containerSlotStruct != null) {

                if (hitPoint != null) {
                    float distance = entered - ItemSetting.CONTAINER_RAY_EPSILON;

                    hitPoint.set(
                            origin.x + direction.x * distance,
                            origin.y + direction.y * distance,
                            origin.z + direction.z * distance);
                }

                return containerSlotStruct;
            }

            if (nextX <= nextY && nextX <= nextZ) {
                x += stepX;
                entered = nextX;
                nextX += deltaX;
            } else if (nextY <= nextZ) {
                y += stepY;
                entered = nextY;
                nextY += deltaY;
            } else {
                z += stepZ;
                entered = nextZ;
                nextZ += deltaZ;
            }
        }

        return null;
    }

    public boolean intersects(Vector3 origin, Vector3 direction) {
        return resolveEntryDistance(origin, direction) != Float.MAX_VALUE;
    }

    private float resolveEntryDistance(Vector3 origin, Vector3 direction) {

        float near = 0f;
        float far = Float.MAX_VALUE;

        origins[EngineSetting.AXIS_X] = origin.x;
        origins[EngineSetting.AXIS_Y] = origin.y;
        origins[EngineSetting.AXIS_Z] = origin.z;
        directions[EngineSetting.AXIS_X] = direction.x;
        directions[EngineSetting.AXIS_Y] = direction.y;
        directions[EngineSetting.AXIS_Z] = direction.z;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            if (directions[axis] == 0f) {

                if (origins[axis] < 0f || origins[axis] > sizes[axis])
                    return Float.MAX_VALUE;

                continue;
            }

            float first = (0f - origins[axis]) / directions[axis];
            float second = (sizes[axis] - origins[axis]) / directions[axis];

            near = Math.max(near, Math.min(first, second));
            far = Math.min(far, Math.max(first, second));
        }

        return near <= far ? near : Float.MAX_VALUE;
    }

    private float resolveNextBoundary(float origin, float direction, int cell, float start) {

        if (direction == 0f)
            return Float.MAX_VALUE;

        float boundary = direction > 0f ? cell + 1 : cell;

        return Math.max(start, (boundary - origin) / direction);
    }

    private int clampCell(float position, int size) {
        return Math.max(0, Math.min(size - 1, (int) Math.floor(position)));
    }

    // Contents \\

    public ContainerSlotStruct findSlot(ItemInstance itemInstance) {

        for (int i = 0; i < slots.size(); i++)
            if (slots.get(i).getItemInstance() == itemInstance)
                return slots.get(i);

        return null;
    }

    public boolean holdsContainer(ContainerInstance containerInstance) {

        for (int i = 0; i < slots.size(); i++) {

            ItemInstance itemInstance = slots.get(i).getItemInstance();

            if (!itemInstance.hasContainer())
                continue;

            if (itemInstance.getContainerInstance() == containerInstance
                    || itemInstance.getContainerInstance().holdsContainer(containerInstance))
                return true;
        }

        return false;
    }

    public float resolveReach(Vector3 center) {

        float reach = 0f;

        for (int i = 0; i < slots.size(); i++) {

            ContainerSlotStruct containerSlotStruct = slots.get(i);
            ItemShapeStruct itemShapeStruct =
                    containerSlotStruct.getItemInstance().getItemDefinitionHandle().getShape();
            float endX = containerSlotStruct.getX()
                    + itemShapeStruct.getRotatedSizeX(containerSlotStruct.getRotation());
            float endZ = containerSlotStruct.getZ()
                    + itemShapeStruct.getRotatedSizeZ(containerSlotStruct.getRotation());

            reach = Math.max(reach, Math.max(center.x - containerSlotStruct.getX(), endX - center.x));
            reach = Math.max(reach, Math.max(center.z - containerSlotStruct.getZ(), endZ - center.z));
        }

        return reach;
    }

    public float getContentWeight() {

        float weight = 0f;

        for (int i = 0; i < slots.size(); i++)
            weight += slots.get(i).getItemInstance().getTotalWeight();

        return weight;
    }

    public void clear() {

        for (int i = 0; i < cells.length; i++)
            cells[i] = null;

        slots.clear();
        revision++;
    }

    // Utility \\

    private void writeCells(ContainerSlotStruct containerSlotStruct, ContainerSlotStruct valueContainerSlotStruct) {

        ItemShapeStruct itemShapeStruct = containerSlotStruct.getItemInstance().getItemDefinitionHandle().getShape();

        for (int i = 0; i < itemShapeStruct.getCellCount(); i++)
            cells[toCellIndex(
                    containerSlotStruct.getX() + itemShapeStruct.getRotatedCellX(i, containerSlotStruct.getRotation()),
                    containerSlotStruct.getY() + itemShapeStruct.getCellY(i),
                    containerSlotStruct.getZ()
                    + itemShapeStruct.getRotatedCellZ(i,
                    containerSlotStruct.getRotation()))] = valueContainerSlotStruct;
    }

    private boolean isInside(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < sizeX && y < sizeY && z < sizeZ;
    }

    private int toCellIndex(int x, int y, int z) {
        return x + sizeX * (y + sizeY * z);
    }

    // Accessible \\

    public void markChanged() {
        revision++;
    }

    public int getRevision() {
        return revision;
    }

    public int getSizeX() {
        return sizeX;
    }

    public int getSizeY() {
        return sizeY;
    }

    public int getSizeZ() {
        return sizeZ;
    }

    public ObjectArrayList<ContainerSlotStruct> getSlots() {
        return slots;
    }

    public boolean isEmpty() {
        return slots.isEmpty();
    }

    public int size() {
        return slots.size();
    }
}
