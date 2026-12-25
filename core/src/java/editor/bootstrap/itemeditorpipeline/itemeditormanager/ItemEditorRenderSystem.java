package editor.bootstrap.itemeditorpipeline.itemeditormanager;

import java.util.Arrays;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelHitStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelPartStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import editor.bootstrap.itemeditorpipeline.itemdocument.ItemDocumentInstance;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

public class ItemEditorRenderSystem extends SystemPackage {

    /*
     * Draws the active item, the sub-voxel floor grid, and the tool cursor into
     * this window's scene target. The grid stays bright across every block the
     * item's model spans. Brush and Erase show the stamp itself, every
     * sub-voxel it would build or dig drawn as cubes greedily merged like the
     * item's own, so a soft tip shows thinner toward its feathered edge; the
     * other tools' cursor fills a cell for a cube and lies flat on its plane
     * for a wall. The item mesh is rebuilt in place through SubVoxelManager
     * only when the item or its revision changes, the stamp only when the
     * pointer's hit, the tool, its options, the brush or the item change.
     */

    // Internal
    private ItemEditorManager itemEditorManager;
    private SubVoxelManager subVoxelManager;
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private ItemEditorToolSystem itemEditorToolSystem;
    private ToolManager toolManager;
    private BrushManager brushManager;

    // Render Target
    private FBOInstance fboInstance;

    // Models
    private MeshInstance meshInstance;
    private ModelInstance modelInstance;
    private ModelInstance gridModelInstance;
    private ModelInstance placeCursorModelInstance;
    private ModelInstance eraseCursorModelInstance;
    private ModelInstance paintCursorModelInstance;

    // Stamp
    private SubVoxelModelStruct subVoxelModelStruct;
    private MeshInstance stampMeshInstance;
    private ModelInstance stampBuildModelInstance;
    private ModelInstance stampDigModelInstance;

    // State
    private ItemDocumentInstance itemDocumentInstance;
    private int renderedRevision;
    private Vector3 cursorCell;
    private Vector3 cursorSize;
    private Vector2 gridExtent;
    private ItemDocumentInstance stampDocumentItemDocumentInstance;
    private int[] stampKey;
    private int[] shownStampKey;
    private boolean stampShown;

    // Internal \\

    @Override
    protected void create() {

        this.cursorCell = new Vector3();
        this.cursorSize = new Vector3();
        this.gridExtent = new Vector2(1f, 1f);
        this.stampKey = new int[ItemEditorSetting.STAMP_KEY_LENGTH];
        this.shownStampKey = new int[ItemEditorSetting.STAMP_KEY_LENGTH];
    }

    @Override
    protected void get() {

        this.itemEditorManager = get(ItemEditorManager.class);
        this.subVoxelManager = get(SubVoxelManager.class);
        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.itemEditorToolSystem = get(ItemEditorToolSystem.class);
        this.toolManager = get(ToolManager.class);
        this.brushManager = get(BrushManager.class);
    }

    @Override
    protected void awake() {

        this.fboInstance = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_VIEWER, context.getWindow());

        this.gridModelInstance = createModel(ItemEditorSetting.MESH_GRID, ItemEditorSetting.MATERIAL_GRID);
        this.placeCursorModelInstance =
                createModel(ItemEditorSetting.MESH_CURSOR, ItemEditorSetting.MATERIAL_CURSOR_PLACE);
        this.eraseCursorModelInstance =
                createModel(ItemEditorSetting.MESH_CURSOR, ItemEditorSetting.MATERIAL_CURSOR_ERASE);
        this.paintCursorModelInstance =
                createModel(ItemEditorSetting.MESH_CURSOR, ItemEditorSetting.MATERIAL_CURSOR_PAINT);
    }

    @Override
    protected void dispose() {

        if (meshInstance != null)
            modelManager.removeMesh(meshInstance);

        if (stampMeshInstance != null)
            modelManager.removeMesh(stampMeshInstance);
    }

    private ModelInstance createModel(String meshName, String materialName) {

        ModelInstance modelInstance = modelManager.createModel(
                meshManager.getMeshHandleFromMeshName(meshName),
                materialManager.getMaterialIDFromMaterialName(materialName));

        modelInstance.getMaterial().setUniform(
                ItemEditorSetting.UNIFORM_RESOLUTION,
                (float) EngineSetting.SUB_VOXEL_RESOLUTION);

        return modelInstance;
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        syncItemMesh();

        if (itemDocumentInstance != null && modelInstance != null && !itemDocumentInstance.getModel().isEmpty())
            renderManager.pushRenderCall(modelInstance, fboInstance, ItemEditorSetting.DEPTH_MODEL, windowInstance);

        renderManager.pushRenderCall(gridModelInstance, fboInstance, ItemEditorSetting.DEPTH_GRID, windowInstance);
        pushCursor(windowInstance);

        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_WORLD, windowInstance);
    }

    // Item Mesh \\

    private void syncItemMesh() {

        ItemDocumentInstance documentItemDocumentInstance = itemEditorManager.getActiveDocument();

        if (documentItemDocumentInstance == null) {
            itemDocumentInstance = null;
            return;
        }

        if (documentItemDocumentInstance == itemDocumentInstance
                && documentItemDocumentInstance.getRevision() == renderedRevision)
            return;

        itemDocumentInstance = documentItemDocumentInstance;
        renderedRevision = documentItemDocumentInstance.getRevision();
        gridExtent.set(
                documentItemDocumentInstance.getModel().getBlocksX(),
                documentItemDocumentInstance.getModel().getBlocksZ());
        gridModelInstance.getMaterial().setUniform(ItemEditorSetting.UNIFORM_EXTENT, gridExtent);

        if (documentItemDocumentInstance.getModel().isEmpty())
            return;

        if (meshInstance == null) {
            meshInstance = subVoxelManager.createMesh(documentItemDocumentInstance.getModel());
            modelInstance = modelManager.createModel(
                    meshInstance,
                    materialManager.getMaterialIDFromMaterialName(ItemEditorSetting.MATERIAL_MODEL));
            return;
        }

        subVoxelManager.updateMesh(meshInstance, documentItemDocumentInstance.getModel());
        modelInstance.updateMeshData(meshInstance.getMeshData());
    }

    // Cursor \\

    private void pushCursor(WindowInstance windowInstance) {

        if (!itemEditorManager.isActingTool())
            return;

        SubVoxelHitStruct subVoxelHitStruct = itemEditorToolSystem.getHit();
        EditorTool tool = itemEditorManager.getTool();
        boolean wallErased =
                itemEditorManager.isErasing() && subVoxelHitStruct.hasTarget() && subVoxelHitStruct.isTargetWall();

        if (tool == EditorTool.WALL) {

            if (!subVoxelHitStruct.hasWallPlacement())
                return;

            setWallCursor(
                    subVoxelHitStruct.getWallPlaceAxis(), subVoxelHitStruct.getWallPlaceX(),
                    subVoxelHitStruct.getWallPlaceY(), subVoxelHitStruct.getWallPlaceZ());
            pushCellCursor(placeCursorModelInstance, windowInstance);
            return;
        }

        if (itemEditorManager.isStampTool() && !wallErased) {
            pushStamp(windowInstance, subVoxelHitStruct, tool);
            return;
        }

        if (setTargetCursor(subVoxelHitStruct))
            pushCellCursor(wallErased ? eraseCursorModelInstance : paintCursorModelInstance, windowInstance);
    }

    private void pushCellCursor(ModelInstance modelInstance, WindowInstance windowInstance) {

        modelInstance.getMaterial().setUniform(ItemEditorSetting.UNIFORM_CURSOR_CELL, cursorCell);
        modelInstance.getMaterial().setUniform(ItemEditorSetting.UNIFORM_CURSOR_SIZE, cursorSize);
        renderManager.pushRenderCall(modelInstance, fboInstance, ItemEditorSetting.DEPTH_CURSOR, windowInstance);
    }

    // Stamp \\

    private void pushStamp(WindowInstance windowInstance, SubVoxelHitStruct subVoxelHitStruct, EditorTool tool) {

        if (!syncStamp(subVoxelHitStruct, tool))
            return;

        renderManager.pushRenderCall(
                itemEditorManager.isErasing() ? stampDigModelInstance : stampBuildModelInstance,
                fboInstance,
                ItemEditorSetting.DEPTH_CURSOR,
                windowInstance);
    }

    private boolean syncStamp(SubVoxelHitStruct subVoxelHitStruct, EditorTool tool) {

        ItemDocumentInstance itemDocumentInstance = itemEditorManager.getActiveDocument();

        if (itemDocumentInstance == null)
            return false;

        writeStampKey(itemDocumentInstance, subVoxelHitStruct, tool);

        if (itemDocumentInstance == stampDocumentItemDocumentInstance && Arrays.equals(stampKey, shownStampKey))
            return stampShown;

        this.stampDocumentItemDocumentInstance = itemDocumentInstance;
        System.arraycopy(stampKey, 0, shownStampKey, 0, stampKey.length);
        resolveStampModel(itemDocumentInstance.getModel());

        this.stampShown = itemEditorManager.buildStampPreview(subVoxelHitStruct, subVoxelModelStruct);

        if (stampShown)
            rebuildStampMesh();

        return stampShown;
    }

    private void writeStampKey(
            ItemDocumentInstance itemDocumentInstance,
            SubVoxelHitStruct subVoxelHitStruct,
            EditorTool tool) {

        stampKey[ItemEditorSetting.STAMP_KEY_REVISION] = itemDocumentInstance.getRevision();
        stampKey[ItemEditorSetting.STAMP_KEY_TOOL] =
                tool.ordinal() * ItemEditorSetting.STAMP_KEY_TOOL_MODES + (itemEditorManager.isErasing() ? 1 : 0);
        stampKey[ItemEditorSetting.STAMP_KEY_OPTIONS] = toolManager.getOptionRevision();
        stampKey[ItemEditorSetting.STAMP_KEY_BRUSH] = brushManager.getRevision();
        stampKey[ItemEditorSetting.STAMP_KEY_PART] = itemDocumentInstance.getSelectedPartIndex();
        stampKey[ItemEditorSetting.STAMP_KEY_HIT] =
                (subVoxelHitStruct.hasTarget() ? ItemEditorSetting.STAMP_KEY_HIT_TARGET : 0)
                | (subVoxelHitStruct.isTargetWall() ? ItemEditorSetting.STAMP_KEY_HIT_WALL : 0)
                | (subVoxelHitStruct.hasPlacement() ? ItemEditorSetting.STAMP_KEY_HIT_PLACEMENT : 0);
        stampKey[ItemEditorSetting.STAMP_KEY_TARGET_X] = subVoxelHitStruct.getTargetX();
        stampKey[ItemEditorSetting.STAMP_KEY_TARGET_Y] = subVoxelHitStruct.getTargetY();
        stampKey[ItemEditorSetting.STAMP_KEY_TARGET_Z] = subVoxelHitStruct.getTargetZ();
        stampKey[ItemEditorSetting.STAMP_KEY_PLACE_X] = subVoxelHitStruct.getPlaceX();
        stampKey[ItemEditorSetting.STAMP_KEY_PLACE_Y] = subVoxelHitStruct.getPlaceY();
        stampKey[ItemEditorSetting.STAMP_KEY_PLACE_Z] = subVoxelHitStruct.getPlaceZ();
    }

    private void resolveStampModel(SubVoxelModelStruct modelSubVoxelModelStruct) {

        if (subVoxelModelStruct != null
                && subVoxelModelStruct.getBlocksX() == modelSubVoxelModelStruct.getBlocksX()
                && subVoxelModelStruct.getBlocksY() == modelSubVoxelModelStruct.getBlocksY()
                && subVoxelModelStruct.getBlocksZ() == modelSubVoxelModelStruct.getBlocksZ())
            return;

        this.subVoxelModelStruct =
                new SubVoxelModelStruct(
                        modelSubVoxelModelStruct.getBlocksX(),
                        modelSubVoxelModelStruct.getBlocksY(),
                        modelSubVoxelModelStruct.getBlocksZ());
        subVoxelModelStruct.addPart(new SubVoxelPartStruct(
                ItemEditorSetting.STAMP_PART_NAME, modelSubVoxelModelStruct.getPart(0).getTextureName()));
    }

    private void rebuildStampMesh() {

        if (stampMeshInstance == null) {
            this.stampMeshInstance = subVoxelManager.createMesh(subVoxelModelStruct);
            this.stampBuildModelInstance = modelManager.createModel(
                    stampMeshInstance,
                    materialManager.getMaterialIDFromMaterialName(ItemEditorSetting.MATERIAL_STAMP_BUILD));
            this.stampDigModelInstance = modelManager.createModel(
                    stampMeshInstance,
                    materialManager.getMaterialIDFromMaterialName(ItemEditorSetting.MATERIAL_STAMP_DIG));
            return;
        }

        subVoxelManager.updateMesh(stampMeshInstance, subVoxelModelStruct);
        stampBuildModelInstance.updateMeshData(stampMeshInstance.getMeshData());
        stampDigModelInstance.updateMeshData(stampMeshInstance.getMeshData());
    }

    private boolean setTargetCursor(SubVoxelHitStruct subVoxelHitStruct) {

        if (!subVoxelHitStruct.hasTarget())
            return false;

        if (subVoxelHitStruct.isTargetWall())
            setWallCursor(
            subVoxelHitStruct.getTargetAxis(), subVoxelHitStruct.getTargetX(), subVoxelHitStruct.getTargetY(),
            subVoxelHitStruct.getTargetZ());
        else
            setCubeCursor(
            subVoxelHitStruct.getTargetX(), subVoxelHitStruct.getTargetY(), subVoxelHitStruct.getTargetZ());

        return true;
    }

    private void setCubeCursor(int x, int y, int z) {

        cursorCell.set(x, y, z);
        cursorSize.set(1f, 1f, 1f);
    }

    private void setWallCursor(int axis, int x, int y, int z) {

        cursorCell.set(x, y, z);
        cursorSize.set(axis == 0 ? 0f : 1f, axis == 1 ? 0f : 1f, axis == EngineSetting.AXIS_Z ? 0f : 1f);
    }
}
