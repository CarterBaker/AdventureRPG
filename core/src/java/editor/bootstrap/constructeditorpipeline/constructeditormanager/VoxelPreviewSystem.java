package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.constructeditor.VoxelPreviewPlacementStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VoxelPreviewSystem extends SystemPackage implements ViewCameraSubject {

    /*
     * The one preview every voxel editor tab builds what it shows into, the
     * Architecture Builder, the Construct Editor and the Layout Planner
     * alike, and the subject their shared view camera frames. Between begin()
     * and finish() a tab lays whole or partial blocks, each by its tile and
     * the octants it fills, and boxes of sub-voxels into one sub-voxel grid,
     * one part to each tile, and stands items at the corner of their model
     * grid; finish() greedily meshes the grid through SubVoxelManager, the
     * last meshes freed. Positions are model blocks from the preview's corner
     * and never lie below zero. The frame the camera holds is the bounds of
     * what is laid, taken again at every finish() unless the tab holds it, as
     * an editor does while the same thing is built up stroke by stroke, so
     * the view never drifts as it grows; a frame held while nothing was
     * framed is taken all the same. A tab may also lay blocks and boxes into
     * its overlays (ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_*, a highlight and a
     * connector's entrance and exit), each its own grid meshed alike and
     * drawn see-through in its own color over what is laid, and one placement
     * preview, a frame or an item's ghost in the game's colours, filled every
     * frame without meshing anything again. VoxelPreviewRenderSystem draws
     * what is laid.
     */

    // Internal
    private SubVoxelManager subVoxelManager;
    private MeshManager meshManager;

    // Meshing
    private SubVoxelGridStruct subVoxelGridStruct;
    private Int2IntOpenHashMap tile2Part;
    private IntArrayList partTiles;

    // Overlays
    private SubVoxelGridStruct[] overlayGrids;
    private ObjectArrayList<ObjectArrayList<MeshInstance>> overlayMeshes;
    private int[] overlayPartTiles;

    // Placement
    private VoxelPreviewPlacementStruct voxelPreviewPlacementStruct;

    // Shown
    private ObjectArrayList<MeshInstance> meshes;
    private ObjectArrayList<ItemDefinitionHandle> items;
    private FloatArrayList itemCorners;
    private IntArrayList itemOrientations;
    private float maxX;
    private float maxY;
    private float maxZ;

    // Frame
    private float frameX;
    private float frameY;
    private float frameZ;
    private boolean frameHeld;

    // Internal \\

    @Override
    protected void create() {

        // Meshing
        this.subVoxelGridStruct = new SubVoxelGridStruct();
        this.tile2Part = new Int2IntOpenHashMap();
        this.tile2Part.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.partTiles = new IntArrayList();

        // Overlays
        int overlays = ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_MATERIALS.length;

        this.overlayGrids = new SubVoxelGridStruct[overlays];
        this.overlayMeshes = new ObjectArrayList<>(overlays);
        this.overlayPartTiles = new int[1];

        for (int overlay = 0; overlay < overlays; overlay++) {
            overlayGrids[overlay] = new SubVoxelGridStruct();
            overlayMeshes.add(new ObjectArrayList<>());
        }

        // Placement
        this.voxelPreviewPlacementStruct = new VoxelPreviewPlacementStruct();

        // Shown
        this.meshes = new ObjectArrayList<>();
        this.items = new ObjectArrayList<>();
        this.itemCorners = new FloatArrayList();
        this.itemOrientations = new IntArrayList();
    }

    @Override
    protected void get() {

        this.subVoxelManager = get(SubVoxelManager.class);
        this.meshManager = get(MeshManager.class);
    }

    @Override
    protected void dispose() {
        releaseMeshes();
    }

    // Build \\

    public void begin() {

        releaseMeshes();
        subVoxelGridStruct.clear();

        for (int overlay = 0; overlay < overlayGrids.length; overlay++)
            overlayGrids[overlay].clear();

        tile2Part.clear();
        partTiles.clear();
        items.clear();
        itemCorners.clear();
        itemOrientations.clear();
        this.maxX = 0f;
        this.maxY = 0f;
        this.maxZ = 0f;
    }

    public void layBlock(int x, int y, int z, int tile, int mask) {

        int part = resolvePart(tile);

        if (x < 0 || y < 0 || z < 0 || part == EngineSetting.INDEX_NOT_FOUND)
            return;

        extend(x + 1, y + 1, z + 1);

        if (mask == GeometrySetting.SUB_BLOCK_MASK_FULL) {
            subVoxelGridStruct.fillBlock(x, y, z, part, false);
            return;
        }

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int half = resolution / EngineSetting.SUB_BLOCK_DIVISIONS;

        for (int octant = 0; octant < GeometrySetting.SUB_BLOCK_OCTANT_COUNT; octant++) {

            if (!SubBlockUtility.hasOctant(mask, octant))
                continue;

            int minX = x * resolution + SubBlockUtility.getOctantX(octant) * half;
            int minY = y * resolution + SubBlockUtility.getOctantY(octant) * half;
            int minZ = z * resolution + SubBlockUtility.getOctantZ(octant) * half;

            subVoxelGridStruct.fillBox(minX, minY, minZ, minX + half, minY + half, minZ + half, part, false);
        }
    }

    public void layBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int tile) {

        int part = resolvePart(tile);

        if (minX < 0 || minY < 0 || minZ < 0 || part == EngineSetting.INDEX_NOT_FOUND)
            return;

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        extend(maxX / resolution, maxY / resolution, maxZ / resolution);
        subVoxelGridStruct.fillBox(minX, minY, minZ, maxX, maxY, maxZ, part, false);
    }

    public void layOverlayBlock(int overlay, int x, int y, int z) {

        if (x < 0 || y < 0 || z < 0)
            return;

        overlayGrids[overlay].fillBlock(x, y, z, 0, false);
    }

    public void addItem(
            ItemDefinitionHandle itemDefinitionHandle,
            float cornerX,
            float cornerY,
            float cornerZ,
            int orientation) {

        ItemShapeStruct itemShapeStruct = itemDefinitionHandle.getShape();
        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        items.add(itemDefinitionHandle);
        itemCorners.add(cornerX);
        itemCorners.add(cornerY);
        itemCorners.add(cornerZ);
        itemOrientations.add(orientation);
        extend(
                cornerX + (itemShapeStruct.getOffsetX() + itemShapeStruct.getSizeX()) / resolution,
                cornerY + (itemShapeStruct.getOffsetY() + itemShapeStruct.getSizeY()) / resolution,
                cornerZ + (itemShapeStruct.getOffsetZ() + itemShapeStruct.getSizeZ()) / resolution);
    }

    public void finish() {

        if (!subVoxelGridStruct.isEmpty())
            meshes.addAll(subVoxelManager.createGridMeshes(subVoxelGridStruct, partTiles.toIntArray()));

        for (int overlay = 0; overlay < overlayGrids.length; overlay++)
            if (!overlayGrids[overlay].isEmpty())
                overlayMeshes.get(overlay).addAll(
                        subVoxelManager.createGridMeshes(overlayGrids[overlay], overlayPartTiles));

        if (frameHeld && frameX + frameY + frameZ > 0f)
            return;

        this.frameX = maxX;
        this.frameY = maxY;
        this.frameZ = maxZ;
    }

    public void setFrameHeld(boolean frameHeld) {
        this.frameHeld = frameHeld;
    }

    private int resolvePart(int tile) {

        if (tile == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        int part = tile2Part.get(tile);

        if (part != EngineSetting.INDEX_NOT_FOUND || partTiles.size() >= GeometrySetting.SUB_VOXEL_MAX_PARTS)
            return part;

        part = partTiles.size();
        partTiles.add(tile);
        tile2Part.put(tile, part);

        return part;
    }

    private void extend(float x, float y, float z) {

        this.maxX = Math.max(maxX, x);
        this.maxY = Math.max(maxY, y);
        this.maxZ = Math.max(maxZ, z);
    }

    private void releaseMeshes() {

        for (int i = 0; i < meshes.size(); i++)
            meshManager.removeMesh(meshes.get(i));

        meshes.clear();

        for (int overlay = 0; overlay < overlayMeshes.size(); overlay++) {

            ObjectArrayList<MeshInstance> laid = overlayMeshes.get(overlay);

            for (int i = 0; i < laid.size(); i++)
                meshManager.removeMesh(laid.get(i));

            laid.clear();
        }
    }

    // Accessible \\

    @Override
    public boolean isShown() {
        return !meshes.isEmpty() || !items.isEmpty();
    }

    @Override
    public float getCenter(int axis) {
        return switch (axis) {
            case EngineSetting.AXIS_X -> frameX * EngineSetting.HALF;
            case EngineSetting.AXIS_Y -> frameY * EngineSetting.HALF;
            default -> frameZ * EngineSetting.HALF;
        };
    }

    @Override
    public float getBoundingRadius() {
        return Math.max(
                ConstructEditorSetting.VOXEL_PREVIEW_MIN_RADIUS_BLOCKS,
                EngineSetting.HALF * (float) Math.sqrt(frameX * frameX + frameY * frameY + frameZ * frameZ));
    }

    public ObjectArrayList<MeshInstance> getMeshes() {
        return meshes;
    }

    public ObjectArrayList<MeshInstance> getOverlayMeshes(int overlay) {
        return overlayMeshes.get(overlay);
    }

    public VoxelPreviewPlacementStruct getPlacement() {
        return voxelPreviewPlacementStruct;
    }

    public ObjectArrayList<ItemDefinitionHandle> getItems() {
        return items;
    }

    public float getItemCorner(int index, int axis) {
        return itemCorners.getFloat(index * EngineSetting.AXIS_COUNT + axis);
    }

    public int getItemOrientation(int index) {
        return itemOrientations.getInt(index);
    }
}
