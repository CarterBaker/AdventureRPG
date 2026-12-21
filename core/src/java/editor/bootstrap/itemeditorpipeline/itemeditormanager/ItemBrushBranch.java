package editor.bootstrap.itemeditorpipeline.itemeditormanager;

import java.util.BitSet;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.brushpipeline.util.BrushField;
import application.bootstrap.brushpipeline.util.BrushUtility;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelHitStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import editor.bootstrap.itemeditorpipeline.itemdocument.ItemDocumentInstance;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class ItemBrushBranch extends BranchPackage {

    /*
     * Works out which sub-voxels the item's tools reach, as a voxel editor's
     * brush does, the edits themselves left to ItemEditBranch. A stamp is the
     * Brushes tab's tip laid flat on the face the pointer struck, sized by the
     * Tools tab's Size in sub-voxels, every column of it as deep as the tip
     * covers it times Strength of the Tools tab's Depth, one layer unless
     * raised, so a soft tip thins toward its feathered edge and a speckled
     * one leaves gaps where its density does; Brush builds the columns
     * outward from the face into empty cells and, inverted, digs them inward
     * through filled ones. A stroke is held to the layer of cells its
     * press began on, the way a voxel editor drags along a face, so building
     * never climbs toward the camera; a press becomes a drag only once the
     * pointer has travelled TOOL_ITEM_DRAG_THRESHOLD sub-voxels from it, so a
     * click lays one stamp however the hand shakes, and a drag lays stamps
     * along it every Spacing sub-voxels (the Tools tab's option), never closer
     * than the brush's own spacing. Fill gathers the run of cubes of one part joined face to face.
     */

    // Internal
    private ItemEditBranch itemEditBranch;
    private ToolManager toolManager;
    private BrushManager brushManager;

    // Stroke
    private boolean stroking;
    private boolean dragging;
    private boolean strokeAdding;
    private int strokeAxis;
    private int strokeSign;
    private int strokeLayer;
    private int lastU;
    private int lastV;

    // Scratch
    private int[] center;
    private int[] cell;
    private int faceAxis;
    private int faceSign;
    private IntArrayList reachedCells;
    private float[] rayOrigin;
    private float[] rayDirection;
    private BitSet visited;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.center = new int[EngineSetting.AXIS_COUNT];
        this.cell = new int[EngineSetting.AXIS_COUNT];
        this.reachedCells = new IntArrayList();
        this.rayOrigin = new float[EngineSetting.AXIS_COUNT];
        this.rayDirection = new float[EngineSetting.AXIS_COUNT];
        this.visited = new BitSet();
    }

    @Override
    protected void get() {

        this.itemEditBranch = get(ItemEditBranch.class);
        this.toolManager = get(ToolManager.class);
        this.brushManager = get(BrushManager.class);
    }

    // Stroke \\

    void beginStroke(ItemDocumentInstance itemDocumentInstance, boolean adding, SubVoxelHitStruct subVoxelHitStruct) {

        if (!resolveCenter(adding, subVoxelHitStruct))
            return;

        this.stroking = true;
        this.dragging = false;
        this.strokeAdding = adding;
        this.strokeAxis = faceAxis;
        this.strokeSign = faceSign;
        this.strokeLayer = center[faceAxis];
        this.lastU = center[toUAxis(faceAxis)];
        this.lastV = center[toVAxis(faceAxis)];

        stamp(itemDocumentInstance);
    }

    void strokeTo(ItemDocumentInstance itemDocumentInstance, Vector3 origin, Vector3 direction) {

        if (!stroking || !projectOnLayer(origin, direction))
            return;

        int uAxis = toUAxis(strokeAxis);
        int vAxis = toVAxis(strokeAxis);
        float du = cell[uAxis] - lastU;
        float dv = cell[vAxis] - lastV;
        float distance = (float) Math.sqrt(du * du + dv * dv);

        if (!dragging && distance < ItemEditorSetting.TOOL_ITEM_DRAG_THRESHOLD)
            return;

        this.dragging = true;

        float spacing = Math.max(
                BrushUtility.resolveSpacing(brushManager.getActiveBrush(), getRadius()),
                toolManager.getOption(ToolCanvas.ITEM, ToolOption.SPACING));
        int steps = (int) (distance / spacing);

        if (steps == 0)
            return;

        int startU = lastU;
        int startV = lastV;

        this.faceAxis = strokeAxis;
        this.faceSign = strokeSign;

        for (int i = 1; i <= steps; i++) {

            float share = i * spacing / distance;

            center[strokeAxis] = strokeLayer;
            center[uAxis] = startU + Math.round(du * share);
            center[vAxis] = startV + Math.round(dv * share);
            stamp(itemDocumentInstance);
        }

        this.lastU = center[uAxis];
        this.lastV = center[vAxis];
    }

    void endStroke() {
        this.stroking = false;
    }

    private void stamp(ItemDocumentInstance itemDocumentInstance) {

        collectStamp(itemDocumentInstance.getModel(), strokeAdding);
        itemEditBranch.editCells(
                itemDocumentInstance,
                reachedCells,
                strokeAdding ? itemDocumentInstance.getSelectedPartIndex() : EngineSetting.INDEX_NOT_FOUND);
    }

    private boolean projectOnLayer(Vector3 origin, Vector3 direction) {

        toArray(origin, rayOrigin);
        toArray(direction, rayDirection);

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        float along = rayDirection[strokeAxis];

        if (Math.abs(along) < ItemEditorSetting.ITEM_EDITOR_STROKE_PARALLEL_EPSILON)
            return false;

        float distance = ((strokeLayer + ItemEditorSetting.ITEM_EDITOR_CELL_MIDDLE) / resolution
                - rayOrigin[strokeAxis]) / along;

        if (distance < 0f)
            return false;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            cell[axis] = (int) Math.floor((rayOrigin[axis] + rayDirection[axis] * distance) * resolution);

        cell[strokeAxis] = strokeLayer;

        return true;
    }

    // Preview \\

    boolean buildPreview(
            ItemDocumentInstance itemDocumentInstance,
            boolean adding,
            SubVoxelHitStruct subVoxelHitStruct,
            SubVoxelModelStruct previewSubVoxelModelStruct) {

        previewSubVoxelModelStruct.clear();

        if (!resolveCenter(adding, subVoxelHitStruct))
            return false;

        collectStamp(itemDocumentInstance.getModel(), adding);

        for (int i = 0; i < reachedCells.size(); i++)
            previewSubVoxelModelStruct.setCellPartAt(reachedCells.getInt(i), 0);

        return !reachedCells.isEmpty();
    }

    // Stamp \\

    private boolean resolveCenter(boolean adding, SubVoxelHitStruct subVoxelHitStruct) {

        if (adding
                ? !subVoxelHitStruct.hasPlacement()
                : !subVoxelHitStruct.hasTarget() || subVoxelHitStruct.isTargetWall())
            return false;

        resolveFace(subVoxelHitStruct);

        if (adding) {
            center[EngineSetting.AXIS_X] = subVoxelHitStruct.getPlaceX();
            center[EngineSetting.AXIS_Y] = subVoxelHitStruct.getPlaceY();
            center[EngineSetting.AXIS_Z] = subVoxelHitStruct.getPlaceZ();
        } else {
            center[EngineSetting.AXIS_X] = subVoxelHitStruct.getTargetX();
            center[EngineSetting.AXIS_Y] = subVoxelHitStruct.getTargetY();
            center[EngineSetting.AXIS_Z] = subVoxelHitStruct.getTargetZ();
        }

        return true;
    }

    private void resolveFace(SubVoxelHitStruct subVoxelHitStruct) {

        this.faceAxis = EngineSetting.AXIS_Y;
        this.faceSign = 1;

        if (!subVoxelHitStruct.hasTarget() || !subVoxelHitStruct.hasPlacement())
            return;

        cell[EngineSetting.AXIS_X] = subVoxelHitStruct.getPlaceX() - subVoxelHitStruct.getTargetX();
        cell[EngineSetting.AXIS_Y] = subVoxelHitStruct.getPlaceY() - subVoxelHitStruct.getTargetY();
        cell[EngineSetting.AXIS_Z] = subVoxelHitStruct.getPlaceZ() - subVoxelHitStruct.getTargetZ();

        if (subVoxelHitStruct.isTargetWall()) {
            this.faceAxis = subVoxelHitStruct.getTargetAxis();
            this.faceSign = cell[faceAxis] >= 0 ? 1 : -1;
            return;
        }

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            if (cell[axis] != 0) {
                this.faceAxis = axis;
                this.faceSign = cell[axis];
                return;
            }
    }

    private void collectStamp(SubVoxelModelStruct subVoxelModelStruct, boolean adding) {

        reachedCells.clear();

        BrushHandle brushHandle = brushManager.getActiveBrush();
        float radius = getRadius();
        float strength = toolManager.getOption(ToolCanvas.ITEM, ToolOption.STRENGTH);
        float density = brushHandle.getValue(BrushField.DENSITY);
        int reach = (int) Math.ceil(radius);
        int deepest = Math.max(1, Math.round(toolManager.getOption(ToolCanvas.ITEM, ToolOption.DEPTH)));
        int uAxis = toUAxis(faceAxis);
        int vAxis = toVAxis(faceAxis);
        int step = adding ? faceSign : -faceSign;

        for (int dv = -reach; dv <= reach; dv++) {
            for (int du = -reach; du <= reach; du++) {

                float coverage = BrushUtility.resolveCoverage(brushHandle, du, dv, radius) * strength;

                if (coverage <= 0f)
                    continue;

                cell[faceAxis] = center[faceAxis];
                cell[uAxis] = center[uAxis] + du;
                cell[vAxis] = center[vAxis] + dv;

                if (density < 1f && TerrainCarveUtility.rollCell(
                        ItemEditorSetting.ITEM_EDITOR_DENSITY_SEED, ItemEditorSetting.ITEM_EDITOR_DENSITY_SALT,
                        cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y], cell[EngineSetting.AXIS_Z]) >= density)
                    continue;

                int depth = Math.max(1, (int) Math.ceil(coverage * deepest));

                for (int layer = 0; layer < depth
                        && subVoxelModelStruct.isInside(
                                cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                                cell[EngineSetting.AXIS_Z]); layer++) {

                    if (subVoxelModelStruct.isFilled(
                            cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                            cell[EngineSetting.AXIS_Z]) != adding)
                        reachedCells.add(
                                subVoxelModelStruct.toCellIndex(
                                        cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                                        cell[EngineSetting.AXIS_Z]));

                    cell[faceAxis] += step;
                }
            }
        }
    }

    // Fill \\

    void fill(ItemDocumentInstance itemDocumentInstance, SubVoxelHitStruct subVoxelHitStruct) {

        if (!subVoxelHitStruct.hasTarget())
            return;

        if (subVoxelHitStruct.isTargetWall()) {
            itemEditBranch.editWall(
                    itemDocumentInstance, subVoxelHitStruct.getTargetAxis(), subVoxelHitStruct.getTargetX(),
                    subVoxelHitStruct.getTargetY(), subVoxelHitStruct.getTargetZ(),
                    itemDocumentInstance.getSelectedPartIndex());
            return;
        }

        SubVoxelModelStruct subVoxelModelStruct = itemDocumentInstance.getModel();
        int part = subVoxelModelStruct.getCellPart(
                subVoxelHitStruct.getTargetX(), subVoxelHitStruct.getTargetY(), subVoxelHitStruct.getTargetZ());

        if (part == itemDocumentInstance.getSelectedPartIndex())
            return;

        collectRun(
                subVoxelModelStruct, part, subVoxelHitStruct.getTargetX(), subVoxelHitStruct.getTargetY(),
                subVoxelHitStruct.getTargetZ());
        itemEditBranch.editCells(itemDocumentInstance, reachedCells, itemDocumentInstance.getSelectedPartIndex());
    }

    private void collectRun(SubVoxelModelStruct subVoxelModelStruct, int part, int x, int y, int z) {

        reachedCells.clear();
        visited.clear();

        int first = subVoxelModelStruct.toCellIndex(x, y, z);

        visited.set(first);
        reachedCells.add(first);

        for (int i = 0; i < reachedCells.size(); i++) {

            int index = reachedCells.getInt(i);

            cell[EngineSetting.AXIS_X] = index % subVoxelModelStruct.getSizeX();
            cell[EngineSetting.AXIS_Y] = index / subVoxelModelStruct.getSizeX() % subVoxelModelStruct.getSizeY();
            cell[EngineSetting.AXIS_Z] = index / (subVoxelModelStruct.getSizeX() * subVoxelModelStruct.getSizeY());

            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
                for (int side = -1; side <= 1; side += EngineSetting.SIGN_STEP) {

                    cell[axis] += side;
                    addToRun(subVoxelModelStruct, part);
                    cell[axis] -= side;
                }
        }
    }

    private void addToRun(SubVoxelModelStruct subVoxelModelStruct, int part) {

        if (!subVoxelModelStruct.isInside(
                cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y], cell[EngineSetting.AXIS_Z]))
            return;

        int index = subVoxelModelStruct.toCellIndex(
                cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y], cell[EngineSetting.AXIS_Z]);

        if (visited.get(index) || subVoxelModelStruct.getCellPartAt(index) != part)
            return;

        visited.set(index);
        reachedCells.add(index);
    }

    // Utility \\

    private float getRadius() {
        return toolManager.getOption(ToolCanvas.ITEM, ToolOption.SIZE);
    }

    private static int toUAxis(int axis) {
        return (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
    }

    private static int toVAxis(int axis) {
        return (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;
    }

    private static void toArray(Vector3 vector, float[] components) {

        components[EngineSetting.AXIS_X] = vector.x;
        components[EngineSetting.AXIS_Y] = vector.y;
        components[EngineSetting.AXIS_Z] = vector.z;
    }
}
