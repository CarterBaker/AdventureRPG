package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class PlacementIconSystem extends SystemPackage {

    /*
     * Draws one simple icon per hand placement for whichever view of the
     * world its context shows, at the window position the view works out: a
     * house, upright, for a settlement, a banner turned the way it faces for
     * a construct and a camera turned the way it looks for a camera, each
     * kind in its own shape and color, and the placement a planner is
     * editing, and every placement the World Editor's Select tool holds,
     * larger and in its highlight. Icon quads are pooled with their own
     * materials and grow only to the most icons a frame has needed; begin()
     * hands the pool out again each frame.
     */

    // Internal
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private WorldEditorManager worldEditorManager;

    // Models
    private MeshHandle meshHandle;
    private int iconMaterialID;
    private ObjectArrayList<ModelInstance> iconModels;
    private int drawn;

    // Icon
    private Vector2 iconCenter;
    private Vector2 iconDirection;
    private Vector2 iconScale;
    private Vector4 editedColor;

    // Kinds
    private float[] kind2Shape;
    private Vector4[] kind2Color;

    // Internal \\

    @Override
    protected void create() {

        // Models
        this.iconModels = new ObjectArrayList<>();

        // Icon
        this.iconCenter = new Vector2();
        this.iconDirection = new Vector2();
        this.iconScale = new Vector2();
        this.editedColor = toColor(WorldEditorSetting.PLACEMENT_ICON_COLOR_EDITED);

        // Kinds
        this.kind2Shape = new float[WorldPlacementKind.VALUES.length];
        this.kind2Shape[WorldPlacementKind.SETTLEMENT.ordinal()] = WorldEditorSetting.PLACEMENT_ICON_SHAPE_SETTLEMENT;
        this.kind2Shape[WorldPlacementKind.CONSTRUCT.ordinal()] = WorldEditorSetting.PLACEMENT_ICON_SHAPE_CONSTRUCT;
        this.kind2Shape[WorldPlacementKind.CAMERA.ordinal()] = WorldEditorSetting.PLACEMENT_ICON_SHAPE_CAMERA;
        this.kind2Color = new Vector4[WorldPlacementKind.VALUES.length];
        this.kind2Color[WorldPlacementKind.SETTLEMENT.ordinal()] = toColor(
                WorldEditorSetting.PLACEMENT_ICON_COLOR_SETTLEMENT);
        this.kind2Color[WorldPlacementKind.CONSTRUCT.ordinal()] = toColor(
                WorldEditorSetting.PLACEMENT_ICON_COLOR_CONSTRUCT);
        this.kind2Color[WorldPlacementKind.CAMERA.ordinal()] = toColor(WorldEditorSetting.PLACEMENT_ICON_COLOR_CAMERA);
    }

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
    }

    @Override
    protected void awake() {

        this.meshHandle = meshManager.getMeshHandleFromMeshName(WorldEditorSetting.PLACEMENT_ICON_MESH);
        this.iconMaterialID = materialManager.getMaterialIDFromMaterialName(WorldEditorSetting.PLACEMENT_ICON_MATERIAL);
    }

    // Draw \\

    public void begin() {
        drawn = 0;
    }

    public void push(
            WindowInstance windowInstance,
            FBOInstance fboInstance,
            int depth,
            float screenX,
            float screenY,
            WorldPlacementStruct worldPlacementStruct) {

        boolean edited = worldEditorManager.isPlacementEdited(worldPlacementStruct)
                || worldEditorManager.isPlacementSelected(worldPlacementStruct);
        int kind = worldPlacementStruct.getKind().ordinal();
        float width = windowInstance.getWidth();
        float height = windowInstance.getHeight();
        float size = edited
                ? WorldEditorSetting.PLACEMENT_ICON_EDITED_SIZE_PIXELS
                : WorldEditorSetting.PLACEMENT_ICON_SIZE_PIXELS;

        if (screenX < -size || screenY < -size || screenX > width + size || screenY > height + size)
            return;

        iconCenter.set(
                screenX / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                screenY / height * EngineSetting.CLIP_SPACE_SPAN - 1f);
        iconScale.set(size / width * EngineSetting.CLIP_SPACE_SPAN, size / height * EngineSetting.CLIP_SPACE_SPAN);
        resolveFacing(worldPlacementStruct);

        MaterialInstance materialInstance = acquireIconModel(drawn).getMaterial();

        materialInstance.setUniform(WorldEditorSetting.PLACEMENT_ICON_UNIFORM_CENTER, iconCenter);
        materialInstance.setUniform(WorldEditorSetting.PLACEMENT_ICON_UNIFORM_DIRECTION, iconDirection);
        materialInstance.setUniform(WorldEditorSetting.PLACEMENT_ICON_UNIFORM_SCALE, iconScale);
        materialInstance.setUniform(WorldEditorSetting.PLACEMENT_ICON_UNIFORM_SHAPE, kind2Shape[kind]);
        materialInstance.setUniform(
                WorldEditorSetting.PLACEMENT_ICON_UNIFORM_FILL_COLOR,
                edited ? editedColor : kind2Color[kind]);

        renderManager.pushRenderCall(iconModels.get(drawn), fboInstance, depth, windowInstance);
        drawn++;
    }

    private void resolveFacing(WorldPlacementStruct worldPlacementStruct) {
        switch (worldPlacementStruct.getKind()) {

            case SETTLEMENT -> iconDirection.set(Direction3Vector.SOUTH.x, -Direction3Vector.SOUTH.z);

            case CONSTRUCT -> {
                Direction3Vector facing = ConstructPlacementUtility.rotateDirection(
                        Direction3Vector.NORTH, worldPlacementStruct.getQuarterTurns());

                iconDirection.set(facing.x, -facing.z);
            }

            case CAMERA -> {
                double yaw = Math.toRadians(worldPlacementStruct.getYaw());

                iconDirection.set((float) Math.sin(yaw), -(float) Math.cos(yaw));
            }
        }
    }

    private ModelInstance acquireIconModel(int index) {

        if (index < iconModels.size())
            return iconModels.get(index);

        ModelInstance modelInstance =
                modelManager.createModel(meshHandle, materialManager.cloneMaterial(iconMaterialID));

        iconModels.add(modelInstance);

        return modelInstance;
    }

    // Utility \\

    private Vector4 toColor(float[] channels) {
        return new Vector4(
                channels[EngineSetting.RGBA_RED_OFFSET],
                channels[EngineSetting.RGBA_GREEN_OFFSET],
                channels[EngineSetting.RGBA_BLUE_OFFSET],
                channels[EngineSetting.RGBA_ALPHA_OFFSET]);
    }
}
