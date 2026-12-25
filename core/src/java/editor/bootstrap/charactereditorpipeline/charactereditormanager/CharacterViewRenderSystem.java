package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.entitypipeline.animationtree.AnimationStateHandle;
import application.bootstrap.entitypipeline.appearance.AppearanceIsolationStruct;
import application.bootstrap.entitypipeline.entitymanager.EntityRenderSystem;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterBoneDisplay;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterBoneKind;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterBoneSource;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterViewRenderSystem extends SystemPackage {

    /*
     * Draws a character viewport: the character CharacterViewPoseSystem holds,
     * lit by the viewport's own material, and its eyes and teeth by its own
     * copies of theirs, so it never batches with a game view's characters or
     * another viewport's, standing on a floor grid in this window's scene
     * target. The markers its tool asks for during update — a rig's bones
     * in the Bone Display's style and colours (addBones, the one path every
     * viewport draws bones through), bone joints, oriented boxes on a bone
     * and cubes or boxes placed by any matrix — go to an overlay above the
     * scene, so they show through the body. Marker models are pooled by
     * shape and only ever grow.
     * Tools drawing more of their own into the viewport use the same scene
     * and overlay targets; a part editor narrows what of the character is
     * drawn through the viewport's isolation.
     */

    // Internal
    private CharacterViewPoseSystem characterViewPoseSystem;
    private EntityRenderSystem entityRenderSystem;
    private RenderManager renderManager;
    private ModelManager modelManager;
    private MeshManager meshManager;
    private MaterialManager materialManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;

    // Render Target
    private FBOInstance fboInstance;
    private FBOInstance overlayFBOInstance;

    // Models
    private ModelInstance modelInstance;
    private MaterialInstance materialInstance;
    private Object2ObjectOpenHashMap<MaterialInstance, MaterialInstance> featureMaterial2ViewMaterial;
    private AppearanceIsolationStruct appearanceIsolationStruct;

    // Markers
    private ObjectArrayList<ObjectArrayList<ModelInstance>> markerPools;
    private int[] markerCounts;
    private Vector4 markerColor;

    // Bones
    private BooleanArrayList boneParents;

    // Scratch
    private Matrix4 modelMatrix;
    private Matrix4 markerScratch;
    private Matrix4 localScratch;
    private Matrix4 matrixScratchA;
    private Matrix4 matrixScratchB;
    private Vector3 sizeScratch;
    private Vector3 stickAlong;
    private Vector3 stickSide;
    private Vector3 stickNormal;

    // Internal \\

    @Override
    protected void create() {

        // Models
        this.featureMaterial2ViewMaterial = new Object2ObjectOpenHashMap<>();
        this.appearanceIsolationStruct = new AppearanceIsolationStruct();

        // Markers
        int poolCount =
                CharacterEditorSetting.CHARACTER_VIEW_MARKER_MESHES.length
                * CharacterEditorSetting.CHARACTER_VIEW_MARKER_POOLS_PER_SHAPE;
        float[] color = CharacterEditorSetting.CHARACTER_VIEW_MARKER_COLOR;

        this.markerPools = new ObjectArrayList<>(poolCount);
        this.markerCounts = new int[poolCount];
        this.markerColor =
                new Vector4(
                        color[EngineSetting.RGBA_RED_OFFSET],
                        color[EngineSetting.RGBA_GREEN_OFFSET],
                        color[EngineSetting.RGBA_BLUE_OFFSET],
                        color[EngineSetting.RGBA_ALPHA_OFFSET]);

        for (int i = 0; i < poolCount; i++)
            markerPools.add(new ObjectArrayList<>());

        // Bones
        this.boneParents = new BooleanArrayList();

        // Scratch
        this.modelMatrix = new Matrix4();
        this.markerScratch = new Matrix4();
        this.localScratch = new Matrix4();
        this.matrixScratchA = new Matrix4();
        this.matrixScratchB = new Matrix4();
        this.sizeScratch = new Vector3();
        this.stickAlong = new Vector3();
        this.stickSide = new Vector3();
        this.stickNormal = new Vector3();
    }

    @Override
    protected void get() {

        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.entityRenderSystem = get(EntityRenderSystem.class);
        this.renderManager = get(RenderManager.class);
        this.modelManager = get(ModelManager.class);
        this.meshManager = get(MeshManager.class);
        this.materialManager = get(MaterialManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        this.fboInstance = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_VIEWER, windowInstance);
        this.overlayFBOInstance = fboManager.cloneFbo(CharacterEditorSetting.FBO_EDITOR_OVERLAY, windowInstance);
        this.modelInstance = createModel(
                CharacterEditorSetting.CHARACTER_VIEW_MATERIAL_GRID,
                CharacterEditorSetting.CHARACTER_VIEW_MESH_GRID);
        this.materialInstance = materialManager.cloneMaterial(CharacterEditorSetting.CHARACTER_VIEW_MATERIAL_CHARACTER);
    }

    private ModelInstance createModel(String materialName, String meshName) {
        return modelManager.createModel(
                meshManager.getMeshHandleFromMeshName(meshName),
                materialManager.getMaterialIDFromMaterialName(materialName));
    }

    // Bones \\

    public void addBones(CharacterBoneSource characterBoneSource, CharacterBoneDisplay display, Vector4[] kindColors) {

        if (!display.drawsBones())
            return;

        int boneCount = characterBoneSource.getBoneCount();
        int selected = characterBoneSource.getSelectedBone();

        boneParents.size(boneCount);

        for (int i = 0; i < boneCount; i++)
            boneParents.set(i, false);

        for (int i = 0; i < boneCount; i++) {

            int parent = characterBoneSource.getBoneParent(i);

            if (parent != EngineSetting.INDEX_NOT_FOUND && characterBoneSource.isBoneShown(i)
                    && characterBoneSource.isBoneShown(parent))
                boneParents.set(parent, true);
        }

        for (int i = 0; i < boneCount; i++) {

            if (!characterBoneSource.isBoneShown(i))
                continue;

            int parent = characterBoneSource.getBoneParent(i);
            boolean parented = parent != EngineSetting.INDEX_NOT_FOUND && characterBoneSource.isBoneShown(parent);
            Vector4 color = kindColors[resolveKind(characterBoneSource, i).ordinal()];

            if (parented)
                addSegment(
                        characterBoneSource.getBoneWorldMatrix(parent),
                        characterBoneSource.getBoneWorldMatrix(i),
                        characterBoneSource.getBoneSize(parent),
                        display,
                        kindColors[resolveKind(characterBoneSource, parent).ordinal()],
                        parent == selected);

            if (display.drawsEnvelopes())
                addSphere(characterBoneSource.getBoneWorldMatrix(i),
                        characterBoneSource.getBoneSize(i) * CharacterEditorSetting.BONE_DISPLAY_ENVELOPE_SIZE_SHARE,
                        color,
                        i == selected);
            else if (!parented || !boneParents.getBoolean(i))
                addSphere(characterBoneSource.getBoneWorldMatrix(i), i == selected
                        ? CharacterEditorSetting.CHARACTER_VIEW_JOINT_SELECTED_SIZE
                        : CharacterEditorSetting.CHARACTER_VIEW_JOINT_SIZE, color, i == selected);
        }
    }

    private CharacterBoneKind resolveKind(CharacterBoneSource characterBoneSource, int boneIndex) {

        if (characterBoneSource.getBoneName(boneIndex).startsWith(CharacterEditorSetting.CHARACTER_HAIR_LOCK_PREFIX))
            return CharacterBoneKind.HAIR;

        for (int bone = characterBoneSource.getBoneParent(boneIndex);
                bone != EngineSetting.INDEX_NOT_FOUND;
                bone = characterBoneSource.getBoneParent(bone))
            if (characterBoneSource.isFacialPartBone(bone))
                return CharacterBoneKind.FACE;

        return CharacterBoneKind.BODY;
    }

    private void addSphere(Matrix4 worldMatrix, float size, Vector4 color, boolean selected) {

        sizeScratch.set(size, size, size);
        TransformUtility.setScale(matrixScratchA, sizeScratch);
        markerScratch.set(worldMatrix).multiply(matrixScratchA);

        pushMarker(CharacterEditorSetting.CHARACTER_VIEW_MARKER_SPHERE, selected, color);
    }

    // Markers \\

    public void addJointMarker(int boneIndex, boolean selected) {
        addWorldMarker(
                characterViewPoseSystem.getAnimationStateHandle().getWorldMatrix(boneIndex),
                selected ? CharacterEditorSetting.CHARACTER_VIEW_JOINT_SELECTED_SIZE
                : CharacterEditorSetting.CHARACTER_VIEW_JOINT_SIZE,
                selected);
    }

    public void addWorldMarker(Matrix4 worldMatrix, float size, boolean selected) {

        sizeScratch.set(size, size, size);
        TransformUtility.setScale(matrixScratchA, sizeScratch);
        markerScratch.set(worldMatrix).multiply(matrixScratchA);

        pushMarker(CharacterEditorSetting.CHARACTER_VIEW_MARKER_CUBE, selected, markerColor);
    }

    public void addWorldBoxMarker(Matrix4 worldMatrix, Vector3 size) {

        TransformUtility.setScale(matrixScratchA, size);
        markerScratch.set(worldMatrix).multiply(matrixScratchA);

        pushMarker(CharacterEditorSetting.CHARACTER_VIEW_MARKER_CUBE, false, markerColor);
    }

    private void addSegment(
            Matrix4 fromWorld,
            Matrix4 toWorld,
            float size,
            CharacterBoneDisplay display,
            Vector4 color,
            boolean selected) {

        float dx = toWorld.getM03() - fromWorld.getM03();
        float dy = toWorld.getM13() - fromWorld.getM13();
        float dz = toWorld.getM23() - fromWorld.getM23();
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        pushSegment(
                fromWorld.getM03(),
                fromWorld.getM13(),
                fromWorld.getM23(),
                toWorld.getM03(),
                toWorld.getM13(),
                toWorld.getM23(),
                display.resolveWidth(length, size),
                display.getSegmentShape(),
                color,
                selected);
    }

    public void addGizmoSegment(Vector3 from, Vector3 to, float width, int shape, Vector4 color) {
        pushSegment(from.x, from.y, from.z, to.x, to.y, to.z, width, shape, color, false);
    }

    public void addGizmoCube(Vector3 point, float size, Vector4 color) {

        markerScratch.set(
                size, 0f, 0f, point.x,
                0f, size, 0f, point.y,
                0f, 0f, size, point.z,
                0f, 0f, 0f, 1f);

        pushMarker(CharacterEditorSetting.CHARACTER_VIEW_MARKER_CUBE, false, color);
    }

    private void pushSegment(
            float fromX,
            float fromY,
            float fromZ,
            float toX,
            float toY,
            float toZ,
            float width,
            int shape,
            Vector4 color,
            boolean selected) {

        float dx = toX - fromX;
        float dy = toY - fromY;
        float dz = toZ - fromZ;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length <= CharacterEditorSetting.CHARACTER_VIEW_STICK_MIN_LENGTH)
            return;

        boolean upright = Math.abs(dy / length) > CharacterEditorSetting.CHARACTER_VIEW_STICK_PARALLEL;

        stickAlong.set(dx / length, dy / length, dz / length);
        cross(upright ? 1f : 0f, upright ? 0f : 1f, 0f, stickAlong, stickSide);
        stickSide.normalize();
        cross(stickAlong.x, stickAlong.y, stickAlong.z, stickSide, stickNormal);
        markerScratch.set(
                stickSide.x * width, dx, stickNormal.x * width, fromX + dx * EngineSetting.HALF,
                stickSide.y * width, dy, stickNormal.y * width, fromY + dy * EngineSetting.HALF,
                stickSide.z * width, dz, stickNormal.z * width, fromZ + dz * EngineSetting.HALF,
                0f, 0f, 0f, 1f);

        pushMarker(shape, selected, color);
    }

    private void cross(float x, float y, float z, Vector3 other, Vector3 out) {
        out.set(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x);
    }

    public void addBoxMarker(int boneIndex, Vector3 position, Vector3 rotation, Vector3 size, boolean selected) {

        AnimationStateHandle animationStateHandle = characterViewPoseSystem.getAnimationStateHandle();

        TransformUtility.composeLocal(position, rotation, size, localScratch, matrixScratchA, matrixScratchB);
        markerScratch.set(animationStateHandle.getSkinningMatrix(boneIndex)).multiply(localScratch);

        pushMarker(CharacterEditorSetting.CHARACTER_VIEW_MARKER_CUBE, selected, markerColor);
    }

    private void pushMarker(int shape, boolean selected, Vector4 color) {

        int pool = shape * CharacterEditorSetting.CHARACTER_VIEW_MARKER_POOLS_PER_SHAPE + (selected ? 1 : 0);
        ModelInstance modelInstance = acquireMarker(markerPools.get(pool), markerCounts[pool]++, shape, selected);

        modelInstance.getMaterial().setUniform(CharacterEditorSetting.CHARACTER_VIEW_UNIFORM_MODEL, markerScratch);

        if (!selected)
            modelInstance.getMaterial().setUniform(CharacterEditorSetting.CHARACTER_VIEW_UNIFORM_COLOR, color);

        renderManager.pushRenderCall(
                modelInstance,
                overlayFBOInstance,
                selected ? CharacterEditorSetting.CHARACTER_VIEW_DEPTH_SELECTED
                : CharacterEditorSetting.CHARACTER_VIEW_DEPTH_MARKER,
                context.getWindow());
    }

    private ModelInstance acquireMarker(ObjectArrayList<ModelInstance> pool, int index, int shape, boolean selected) {

        if (index == pool.size())
            pool.add(createModel(
                    selected
                            ? CharacterEditorSetting.CHARACTER_VIEW_MATERIAL_MARKER_SELECTED
                            : CharacterEditorSetting.CHARACTER_VIEW_MATERIAL_MARKER,
                    CharacterEditorSetting.CHARACTER_VIEW_MARKER_MESHES[shape]));

        return pool.get(index);
    }

    // Render \\

    @Override
    protected void render() {

        WindowInstance windowInstance = context.getWindow();

        if (characterViewPoseSystem.hasSubject())
            entityRenderSystem.pushPreview(
                    characterViewPoseSystem.getRaceGender(),
                    characterViewPoseSystem.getAppearanceHandle(),
                    characterViewPoseSystem.getAnimationStateHandle().getSkinningMatrices(),
                    modelMatrix,
                    materialInstance,
                    appearanceIsolationStruct,
                    featureMaterial2ViewMaterial,
                    fboInstance,
                    windowInstance);

        renderManager.pushRenderCall(
                modelInstance, fboInstance, CharacterEditorSetting.CHARACTER_VIEW_DEPTH_GRID, windowInstance);
        renderManager.ensureFboRendered(overlayFBOInstance, windowInstance);

        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_WORLD, windowInstance);
        fboRenderSystem.pushFbo(
                overlayFBOInstance, CharacterEditorSetting.CHARACTER_VIEW_LAYER_OVERLAY, windowInstance);

        for (int i = 0; i < markerCounts.length; i++)
            markerCounts[i] = 0;
    }

    // Accessible \\

    public AppearanceIsolationStruct getIsolation() {
        return appearanceIsolationStruct;
    }

    public FBOInstance getSceneFbo() {
        return fboInstance;
    }

    public FBOInstance getOverlayFbo() {
        return overlayFBOInstance;
    }
}
