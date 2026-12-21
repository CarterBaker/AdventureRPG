package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.mathematics.extras.Coordinate3Long;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

class ConstructRuleBranch extends BranchPackage {

    /*
     * The game's building, breaking and setting-down rules held against a
     * construct's cells, so the Construct Editor's Place tool lays only what
     * a player could: a block or an octant goes where SubBlockUtility's one
     * building rule takes it and no furniture claims the space, a blow breaks
     * only a block the game lets break, and furniture stands only where its
     * turned shape meets no solid octant and no other furniture, as a world
     * item's does. Boxes are in sub-voxels from the construct's corner,
     * minimum inclusive and maximum exclusive, six to a box in a list.
     */

    // Internal
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private ConstructPaintBranch constructPaintBranch;

    // Settings
    private int resolution;
    private int subVoxelsPerSubBlock;

    // Scratch
    private IntArrayList octantBox;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.subVoxelsPerSubBlock = resolution / EngineSetting.SUB_BLOCK_DIVISIONS;

        // Scratch
        this.octantBox = new IntArrayList(EngineSetting.BOX_INT_STRIDE);
    }

    @Override
    protected void get() {

        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.constructPaintBranch = get(ConstructPaintBranch.class);
    }

    // Build \\

    int resolvePlacedMask(ArpgObjectStruct entry, ArpgObjectStruct chosen, int octant, boolean subBlock) {

        DynamicGeometryType geometry = resolveGeometry(chosen);

        if (entry == null)
            return SubBlockUtility.resolvePlacedMask(
                    DynamicGeometryType.NONE, false, GeometrySetting.SUB_BLOCK_MASK_EMPTY, geometry, octant, subBlock);

        return SubBlockUtility.resolvePlacedMask(
                resolveGeometry(entry),
                constructPaintBranch.isSameBlock(entry, chosen),
                constructPaintBranch.resolveMask(entry),
                geometry,
                octant,
                subBlock);
    }

    boolean isSolid(ArpgObjectStruct entry) {

        DynamicGeometryType geometry = resolveGeometry(entry);

        return geometry != DynamicGeometryType.NONE && geometry != DynamicGeometryType.LIQUID;
    }

    private DynamicGeometryType resolveGeometry(ArpgObjectStruct entry) {

        BlockHandle blockHandle = constructPaintBranch.resolveBlock(entry);

        return blockHandle != null ? blockHandle.getGeometry() : DynamicGeometryType.FULL;
    }

    // Break \\

    boolean isBreakable(ArpgObjectStruct entry) {

        BlockHandle blockHandle = constructPaintBranch.resolveBlock(entry);

        return blockHandle != null && !blockHandle.isUnbreakable();
    }

    // Claims \\

    void addItemBox(
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            int cornerX,
            int cornerY,
            int cornerZ,
            IntArrayList boxes) {

        ItemShapeStruct itemShapeStruct = itemDefinitionHandle.getShape();

        boxes.add(cornerX + itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_X));
        boxes.add(cornerY + itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_Y));
        boxes.add(cornerZ + itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_Z));
        boxes.add(
                cornerX + itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, EngineSetting.AXIS_X) + 1);
        boxes.add(
                cornerY + itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, EngineSetting.AXIS_Y) + 1);
        boxes.add(
                cornerZ + itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, EngineSetting.AXIS_Z) + 1);
    }

    void addCellBox(int cellX, int cellY, int cellZ, int octant, IntArrayList boxes) {

        int size = octant == EngineSetting.INDEX_NOT_FOUND ? resolution : subVoxelsPerSubBlock;
        int minX = cellX * resolution;
        int minY = cellY * resolution;
        int minZ = cellZ * resolution;

        if (octant != EngineSetting.INDEX_NOT_FOUND) {
            minX += SubBlockUtility.getOctantX(octant) * size;
            minY += SubBlockUtility.getOctantY(octant) * size;
            minZ += SubBlockUtility.getOctantZ(octant) * size;
        }

        boxes.add(minX);
        boxes.add(minY);
        boxes.add(minZ);
        boxes.add(minX + size);
        boxes.add(minY + size);
        boxes.add(minZ + size);
    }

    boolean overlapsAny(IntArrayList box, int index, IntArrayList boxes) {

        for (int i = 0; i < boxes.size(); i += EngineSetting.BOX_INT_STRIDE)
            if (overlaps(box, index, boxes, i))
                return true;

        return false;
    }

    boolean overlapsSolid(IntArrayList box, int index, Long2ObjectOpenHashMap<ArpgObjectStruct> cells) {

        for (int y = Math.floorDiv(box.getInt(index + EngineSetting.BOX_MIN_Y), resolution);
                y <= Math.floorDiv(box.getInt(index + EngineSetting.BOX_MAX_Y) - 1, resolution); y++)
            for (int z = Math.floorDiv(box.getInt(index + EngineSetting.BOX_MIN_Z), resolution);
                    z <= Math.floorDiv(box.getInt(index + EngineSetting.BOX_MAX_Z) - 1, resolution); z++)
                for (int x = Math.floorDiv(box.getInt(index + EngineSetting.BOX_MIN_X), resolution);
                        x <= Math.floorDiv(box.getInt(index + EngineSetting.BOX_MAX_X) - 1, resolution); x++)
                    if (x >= 0 && y >= 0 && z >= 0 && overlapsCell(box, index, cells, x, y, z))
                        return true;

        return false;
    }

    private boolean overlapsCell(
            IntArrayList box,
            int index,
            Long2ObjectOpenHashMap<ArpgObjectStruct> cells,
            int cellX,
            int cellY,
            int cellZ) {

        ArpgObjectStruct entry = cells.get(Coordinate3Long.pack(cellX, cellY, cellZ));

        if (entry == null || !isSolid(entry))
            return false;

        int mask = constructPaintBranch.resolveMask(entry);

        for (int octant = 0; octant < GeometrySetting.SUB_BLOCK_OCTANT_COUNT; octant++) {

            if (!SubBlockUtility.hasOctant(mask, octant))
                continue;

            octantBox.clear();
            addCellBox(cellX, cellY, cellZ, octant, octantBox);

            if (overlaps(box, index, octantBox, 0))
                return true;
        }

        return false;
    }

    private boolean overlaps(IntArrayList a, int indexA, IntArrayList b, int indexB) {

        int axisCount = EngineSetting.AXIS_COUNT;

        for (int axis = 0; axis < axisCount; axis++)
            if (a.getInt(indexA + axis) >= b.getInt(indexB + axisCount + axis)
                    || b.getInt(indexB + axis) >= a.getInt(indexA + axisCount + axis))
                return false;

        return true;
    }
}
