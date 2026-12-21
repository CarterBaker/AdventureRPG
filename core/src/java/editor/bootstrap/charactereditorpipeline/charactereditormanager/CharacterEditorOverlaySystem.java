package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.brushpipeline.util.BrushUtility;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.geometrypipeline.util.OverlayMeshUtility;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterGroomInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPartPlacementStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterStrandStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterStrandUtility;
import editor.bootstrap.stamppipeline.stamp.StampHandle;
import editor.bootstrap.stamppipeline.stampmanager.StampManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

public class CharacterEditorOverlaySystem extends SystemPackage {

    /*
     * Draws the active part's vertices over this tab's character while the
     * Mesh, Weights or UV tab is open, and its edges in any mesh tab while
     * the canvas's Wireframe is on, as one mesh of dots and lines the
     * overlay shader keeps a fixed number of pixels wide however far the
     * camera orbits. In Mesh and UV the selection and the active
     * vertex stand out, each selected vertex shaded toward the selection's
     * colour as far as it is selected, so a soft brush's falloff shows, and
     * the edges marked as seams are drawn wider in red, as Blender draws
     * them; in Weights each vertex is coloured by the selected bone's
     * weight on it. With
     * X-Ray off the overlay is depth tested against the character, nudged
     * toward the camera, so hidden vertices stay hidden; with it on it
     * draws over everything. The box being dragged, the brush of any mesh
     * mode, Sculpt's included, and the axis a transform is held to are
     * drawn on top as guides, and so is the edge an edge tool of the
     * Topology tab would act on. In Rig mode the colliders the rig's bones
     * carry are drawn over the body as wire spheres and capsules, the one
     * selected in the selection's colour. In Stamp mode every attach point
     * shows as a yellow dot, the one the part joins nearest larger, and the
     * part aimed, with its twin while mirroring, as a ghost of its edges
     * where it would join (every card of fur where it would lie), green where it can and red where it cannot, drawn
     * over everything. In Hair mode every strand of the groom is drawn as
     * its root, its guide line and its card's two sides, the selected ones
     * in the selection's colour. The overlay is rebuilt in place only when what it
     * shows has moved.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private CharacterEditorManager characterEditorManager;
    private BrushManager brushManager;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;
    private CharacterEditorSculptSystem characterEditorSculptSystem;
    private CharacterEditorStampSystem characterEditorStampSystem;
    private CharacterEditorEdgeSystem characterEditorEdgeSystem;
    private StampManager stampManager;
    private CharacterViewRenderSystem characterViewRenderSystem;
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private VAOManager vaoManager;
    private RenderManager renderManager;

    // Models
    private VAOHandle vaoHandle;
    private int overlayMaterialID;
    private MeshInstance meshInstance;
    private ModelInstance modelInstance;
    private boolean depthBiasApplied;
    private boolean depthBiasXray;
    private MeshInstance guideOverlayMeshInstance;
    private ModelInstance guideModelInstance;
    private MeshInstance colliderOverlayMeshInstance;
    private ModelInstance colliderModelInstance;
    private MeshInstance stampOverlayMeshInstance;
    private ModelInstance stampModelInstance;
    private MeshInstance groomOverlayMeshInstance;
    private ModelInstance groomModelInstance;

    // Geometry
    private FloatArrayList vertices;
    private IntArrayList indices;
    private FloatArrayList guideVertices;
    private IntArrayList guideIndices;
    private FloatArrayList colliderVertices;
    private IntArrayList colliderIndices;
    private FloatArrayList stampVertices;
    private IntArrayList stampIndices;
    private FloatArrayList groomVertices;
    private IntArrayList groomIndices;
    private FloatArrayList cardRows;
    private LongOpenHashSet edges;

    // Ghost
    private StampHandle ghostStampHandle;
    private int ghostStampRevision;
    private IntArrayList ghostEdges;

    // State
    private CharacterMeshDocumentInstance characterMeshDocumentInstance;
    private int builtRevision;
    private int builtManagerRevision;
    private boolean builtDots;
    private boolean builtWireframe;
    private int builtColliderRevision;
    private int builtStampRevision;
    private int builtStampManagerRevision;
    private int builtStampDocumentRevision;
    private CharacterGroomInstance characterGroomInstance;
    private int builtGroomRevision;
    private int builtGroomManagerRevision;

    // Scratch
    private float[] colorScratch;
    private Vector3 pointA;
    private Vector3 pointB;
    private Vector3 rayDirection;
    private Vector3 colliderStart;
    private Vector3 colliderEnd;
    private Vector3 colliderAxis;
    private Vector3 colliderSide;
    private Vector3 colliderUp;
    private Vector2 screenCenter;
    private Vector2 screenEdge;
    private Matrix4 ghostScratch;

    // Internal \\

    @Override
    protected void create() {

        // Geometry
        this.vertices = new FloatArrayList();
        this.indices = new IntArrayList();
        this.guideVertices = new FloatArrayList();
        this.guideIndices = new IntArrayList();
        this.colliderVertices = new FloatArrayList();
        this.colliderIndices = new IntArrayList();
        this.stampVertices = new FloatArrayList();
        this.stampIndices = new IntArrayList();
        this.groomVertices = new FloatArrayList();
        this.groomIndices = new IntArrayList();
        this.cardRows = new FloatArrayList();
        this.edges = new LongOpenHashSet();

        // Ghost
        this.ghostEdges = new IntArrayList();

        // State
        this.builtRevision = EngineSetting.INDEX_NOT_FOUND;
        this.builtManagerRevision = EngineSetting.INDEX_NOT_FOUND;
        this.builtColliderRevision = EngineSetting.INDEX_NOT_FOUND;
        this.builtStampRevision = EngineSetting.INDEX_NOT_FOUND;
        this.builtGroomRevision = EngineSetting.INDEX_NOT_FOUND;

        // Scratch
        this.colorScratch = new float[CharacterEditorSetting.OVERLAY_COLOR_FLOATS];
        this.pointA = new Vector3();
        this.pointB = new Vector3();
        this.rayDirection = new Vector3();
        this.colliderStart = new Vector3();
        this.colliderEnd = new Vector3();
        this.colliderAxis = new Vector3();
        this.colliderSide = new Vector3();
        this.colliderUp = new Vector3();
        this.screenCenter = new Vector2();
        this.screenEdge = new Vector2();
        this.ghostScratch = new Matrix4();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.brushManager = get(BrushManager.class);
        this.characterEditorMeshViewSystem = get(CharacterEditorMeshViewSystem.class);
        this.characterEditorSculptSystem = get(CharacterEditorSculptSystem.class);
        this.characterEditorStampSystem = get(CharacterEditorStampSystem.class);
        this.characterEditorEdgeSystem = get(CharacterEditorEdgeSystem.class);
        this.stampManager = get(StampManager.class);
        this.characterViewRenderSystem = get(CharacterViewRenderSystem.class);
        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.vaoManager = get(VAOManager.class);
        this.renderManager = get(RenderManager.class);
    }

    @Override
    protected void awake() {

        this.vaoHandle = vaoManager.getVAOHandleFromVAOName(CharacterEditorSetting.MESH_EDITOR_OVERLAY_VAO);
        this.overlayMaterialID = materialManager.getMaterialIDFromMaterialName(CharacterEditorSetting.MATERIAL_OVERLAY);
    }

    @Override
    protected void dispose() {

        if (meshInstance != null)
            modelManager.removeMesh(meshInstance);

        if (guideOverlayMeshInstance != null)
            modelManager.removeMesh(guideOverlayMeshInstance);

        if (colliderOverlayMeshInstance != null)
            modelManager.removeMesh(colliderOverlayMeshInstance);

        if (stampOverlayMeshInstance != null)
            modelManager.removeMesh(stampOverlayMeshInstance);

        if (groomOverlayMeshInstance != null)
            modelManager.removeMesh(groomOverlayMeshInstance);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (characterEditorManager.getMode().showsColliders())
            pushColliderOverlay(windowInstance);

        if (!characterEditorManager.getMode().isMeshMode() || !characterEditorMeshViewSystem.hasActiveDocument())
            return;

        boolean xray = characterEditorManager.isXray();

        if (characterEditorManager.getMode().showsVertices() || characterEditorManager.isWireframe())
            pushMeshOverlay(windowInstance, xray);

        if (characterEditorManager.placesStamp())
            pushStampOverlay(windowInstance);

        if (characterEditorManager.getMode().groomsHair())
            pushGroomOverlay(windowInstance);

        if (buildGuides())
            renderManager.pushRenderCall(
                    guideModelInstance,
                    characterViewRenderSystem.getOverlayFbo(),
                    CharacterEditorSetting.DEPTH_GUIDES,
                    windowInstance);
    }

    private void pushMeshOverlay(WindowInstance windowInstance, boolean xray) {

        syncMeshOverlay();

        if (modelInstance != null && !indices.isEmpty()) {
            applyDepthBias(xray);
            renderManager.pushRenderCall(
                    modelInstance,
                    xray ? characterViewRenderSystem.getOverlayFbo() : characterViewRenderSystem.getSceneFbo(),
                    CharacterEditorSetting.DEPTH_OVERLAY,
                    windowInstance);
        }
    }

    private void applyDepthBias(boolean xray) {

        if (depthBiasApplied && depthBiasXray == xray)
            return;

        this.depthBiasApplied = true;
        this.depthBiasXray = xray;
        modelInstance.getMaterial().setUniform(
                CharacterEditorSetting.UNIFORM_DEPTH_BIAS,
                xray ? 0f : CharacterEditorSetting.OVERLAY_DEPTH_BIAS);
    }

    // Groom Overlay \\

    private void pushGroomOverlay(WindowInstance windowInstance) {

        syncGroomOverlay();

        if (groomModelInstance != null && !groomIndices.isEmpty())
            renderManager.pushRenderCall(
                    groomModelInstance,
                    characterViewRenderSystem.getSceneFbo(),
                    CharacterEditorSetting.DEPTH_OVERLAY,
                    windowInstance);
    }

    private void syncGroomOverlay() {

        CharacterGroomInstance groomCharacterGroomInstance = characterEditorManager.getGroom();

        if (groomCharacterGroomInstance == characterGroomInstance
                && characterEditorManager.getGroomRevision() == builtGroomRevision
                && characterEditorManager.getRevision() == builtGroomManagerRevision
                && !characterEditorManager.isPosePlaying())
            return;

        this.characterGroomInstance = groomCharacterGroomInstance;
        this.builtGroomRevision = characterEditorManager.getGroomRevision();
        this.builtGroomManagerRevision = characterEditorManager.getRevision();
        groomVertices.clear();
        groomIndices.clear();

        Matrix4[] skinningMatrices = characterEditorMeshViewSystem.getSkinningMatrices();

        if (groomCharacterGroomInstance != null)
            for (int s = 0; s < groomCharacterGroomInstance.getStrandCount(); s++) {

                CharacterStrandStruct characterStrandStruct = groomCharacterGroomInstance.getStrand(s);

                appendStrand(
                        characterStrandStruct,
                        characterEditorManager.resolveStrandSkinning(characterStrandStruct, skinningMatrices));
            }

        if (groomIndices.isEmpty())
            return;

        if (groomOverlayMeshInstance == null) {
            this.groomOverlayMeshInstance = meshManager.createMesh(vaoHandle, groomVertices, groomIndices);
            this.groomModelInstance = modelManager.createModel(groomOverlayMeshInstance, overlayMaterialID);
            groomModelInstance.getMaterial().setUniform(
                    CharacterEditorSetting.UNIFORM_DEPTH_BIAS, CharacterEditorSetting.OVERLAY_DEPTH_BIAS);
            return;
        }

        meshManager.updateMesh(groomOverlayMeshInstance, groomVertices, groomIndices);
        groomModelInstance.updateMeshData(groomOverlayMeshInstance.getMeshData());
    }

    private void appendStrand(CharacterStrandStruct characterStrandStruct, Matrix4 skinning) {

        int rowFloats = CharacterStrandUtility.getRowFloats();
        int last = (CharacterEditorSetting.CHARACTER_HAIR_CARD_U.length - 1) * EngineSetting.VECTOR3_COMPONENT_COUNT;

        setColor(
                characterStrandStruct.isSelected() ? CharacterEditorSetting.COLOR_SELECTED
                : CharacterEditorSetting.COLOR_STRAND);
        CharacterStrandUtility.resolveShownPoint(characterStrandStruct, 0, skinning, pointA);
        OverlayMeshUtility.appendDot(
                groomVertices,
                groomIndices,
                pointA.x,
                pointA.y,
                pointA.z,
                CharacterEditorSetting.STRAND_ROOT_HALF_PIXELS,
                colorScratch);

        for (int i = 0; i + 1 < characterStrandStruct.getPointCount(); i++) {
            CharacterStrandUtility.resolveShownPoint(characterStrandStruct, i, skinning, pointA);
            CharacterStrandUtility.resolveShownPoint(characterStrandStruct, i + 1, skinning, pointB);
            OverlayMeshUtility.appendLine(
                    groomVertices,
                    groomIndices,
                    pointA.x,
                    pointA.y,
                    pointA.z,
                    pointB.x,
                    pointB.y,
                    pointB.z,
                    CharacterEditorSetting.STRAND_HALF_PIXELS,
                    colorScratch);
        }

        CharacterStrandUtility.resolveCardRows(characterStrandStruct, cardRows);
        setColor(CharacterEditorSetting.COLOR_STRAND_CARD);

        for (int i = 0; i + 1 < characterStrandStruct.getPointCount(); i++) {
            appendCardSide(i * rowFloats, (i + 1) * rowFloats, skinning);
            appendCardSide(i * rowFloats + last, (i + 1) * rowFloats + last, skinning);
        }
    }

    private void appendCardSide(int from, int to, Matrix4 skinning) {

        CharacterStrandUtility.resolveShownPoint(
                skinning,
                cardRows.getFloat(from + EngineSetting.AXIS_X),
                cardRows.getFloat(from + EngineSetting.AXIS_Y),
                cardRows.getFloat(from + EngineSetting.AXIS_Z),
                pointA);
        CharacterStrandUtility.resolveShownPoint(
                skinning,
                cardRows.getFloat(to + EngineSetting.AXIS_X),
                cardRows.getFloat(to + EngineSetting.AXIS_Y),
                cardRows.getFloat(to + EngineSetting.AXIS_Z),
                pointB);
        OverlayMeshUtility.appendLine(
                groomVertices,
                groomIndices,
                pointA.x,
                pointA.y,
                pointA.z,
                pointB.x,
                pointB.y,
                pointB.z,
                CharacterEditorSetting.STRAND_CARD_HALF_PIXELS,
                colorScratch);
    }

    // Collider Overlay \\

    private void pushColliderOverlay(WindowInstance windowInstance) {

        syncColliderOverlay();

        if (colliderModelInstance != null && !colliderIndices.isEmpty())
            renderManager.pushRenderCall(
                    colliderModelInstance,
                    characterViewRenderSystem.getOverlayFbo(),
                    CharacterEditorSetting.DEPTH_GUIDES,
                    windowInstance);
    }

    private void syncColliderOverlay() {

        if (characterEditorManager.getRevision() == builtColliderRevision)
            return;

        this.builtColliderRevision = characterEditorManager.getRevision();

        colliderVertices.clear();
        colliderIndices.clear();

        int selected = characterEditorManager.getSelectedRigColliderIndex();

        for (int c = 0; c < characterEditorManager.getRigColliderCount(); c++) {
            setColor(c == selected ? CharacterEditorSetting.COLOR_SELECTED : CharacterEditorSetting.COLOR_COLLIDER);
            appendCollider(c);
        }

        if (colliderIndices.isEmpty())
            return;

        if (colliderOverlayMeshInstance == null) {
            this.colliderOverlayMeshInstance = meshManager.createMesh(vaoHandle, colliderVertices, colliderIndices);
            this.colliderModelInstance = modelManager.createModel(colliderOverlayMeshInstance, overlayMaterialID);
            colliderModelInstance.getMaterial().setUniform(CharacterEditorSetting.UNIFORM_DEPTH_BIAS, 0f);
            return;
        }

        meshManager.updateMesh(colliderOverlayMeshInstance, colliderVertices, colliderIndices);
        colliderModelInstance.updateMeshData(colliderOverlayMeshInstance.getMeshData());
    }

    private void appendCollider(int colliderIndex) {

        float radius = characterEditorManager.getRigColliderRadius(colliderIndex);
        float full = EngineSetting.FULL_TURN_RADIANS;

        characterEditorManager.resolveRigColliderPoint(colliderIndex, false, colliderStart);
        characterEditorManager.resolveRigColliderPoint(colliderIndex, true, colliderEnd);
        colliderAxis.set(colliderEnd).subtract(colliderStart);

        float length = colliderAxis.length();
        boolean capsule = characterEditorManager.isRigColliderCapsule(colliderIndex)
                && length > CharacterEditorSetting.COLLIDER_GUIDE_EPSILON;

        if (capsule)
            colliderAxis.divide(length);
        else
            colliderAxis.set(0f, 1f, 0f);

        resolveColliderSides();

        if (!capsule) {
            appendArc(colliderStart, colliderSide, colliderUp, radius, full);
            appendArc(colliderStart, colliderSide, colliderAxis, radius, full);
            appendArc(colliderStart, colliderUp, colliderAxis, radius, full);
            return;
        }

        float half = (float) Math.PI;

        appendArc(colliderStart, colliderSide, colliderUp, radius, full);
        appendArc(colliderEnd, colliderSide, colliderUp, radius, full);
        appendArc(colliderEnd, colliderSide, colliderAxis, radius, half);
        appendArc(colliderEnd, colliderUp, colliderAxis, radius, half);
        colliderAxis.multiply(-1f);
        appendArc(colliderStart, colliderSide, colliderAxis, radius, half);
        appendArc(colliderStart, colliderUp, colliderAxis, radius, half);
        appendSideLine(colliderSide, radius);
        appendSideLine(colliderSide, -radius);
        appendSideLine(colliderUp, radius);
        appendSideLine(colliderUp, -radius);
    }

    private void resolveColliderSides() {

        float ax = colliderAxis.x;
        float ay = colliderAxis.y;
        float az = colliderAxis.z;
        boolean upright = Math.abs(ay) > CharacterEditorSetting.COLLIDER_GUIDE_UP_COSINE;
        float rx = upright ? 1f : 0f;
        float ry = upright ? 0f : 1f;

        colliderSide.set(-az * ry, az * rx, ax * ry - ay * rx);
        colliderSide.divide(colliderSide.length());
        colliderUp.set(
                ay * colliderSide.z - az * colliderSide.y,
                az * colliderSide.x - ax * colliderSide.z,
                ax * colliderSide.y - ay * colliderSide.x);
    }

    private void appendArc(Vector3 centre, Vector3 from, Vector3 toward, float radius, float span) {

        int segments = Math.max(1, Math.round(
                CharacterEditorSetting.COLLIDER_GUIDE_SEGMENTS * span / EngineSetting.FULL_TURN_RADIANS));

        for (int i = 0; i < segments; i++) {

            float a = span * i / segments;
            float b = span * (i + 1) / segments;
            float ca = (float) Math.cos(a) * radius;
            float sa = (float) Math.sin(a) * radius;
            float cb = (float) Math.cos(b) * radius;
            float sb = (float) Math.sin(b) * radius;

            OverlayMeshUtility.appendLine(
                    colliderVertices,
                    colliderIndices,
                    centre.x + from.x * ca + toward.x * sa,
                    centre.y + from.y * ca + toward.y * sa,
                    centre.z + from.z * ca + toward.z * sa,
                    centre.x + from.x * cb + toward.x * sb,
                    centre.y + from.y * cb + toward.y * sb,
                    centre.z + from.z * cb + toward.z * sb,
                    CharacterEditorSetting.GUIDE_HALF_PIXELS,
                    colorScratch);
        }
    }

    private void appendSideLine(Vector3 side, float reach) {
        OverlayMeshUtility.appendLine(
                colliderVertices,
                colliderIndices,
                colliderStart.x + side.x * reach,
                colliderStart.y + side.y * reach,
                colliderStart.z + side.z * reach,
                colliderEnd.x + side.x * reach,
                colliderEnd.y + side.y * reach,
                colliderEnd.z + side.z * reach,
                CharacterEditorSetting.GUIDE_HALF_PIXELS,
                colorScratch);
    }

    // Stamp Overlay \\

    private void pushStampOverlay(WindowInstance windowInstance) {

        syncStampOverlay();

        if (stampModelInstance != null && !stampIndices.isEmpty())
            renderManager.pushRenderCall(
                    stampModelInstance,
                    characterViewRenderSystem.getOverlayFbo(),
                    CharacterEditorSetting.DEPTH_GUIDES,
                    windowInstance);
    }

    private void syncStampOverlay() {

        int documentRevision = characterEditorMeshViewSystem.getActiveDocument().getRevision();

        if (characterEditorStampSystem.getRevision() == builtStampRevision
                && characterEditorManager.getRevision() == builtStampManagerRevision
                && documentRevision == builtStampDocumentRevision)
            return;

        this.builtStampRevision = characterEditorStampSystem.getRevision();
        this.builtStampManagerRevision = characterEditorManager.getRevision();
        this.builtStampDocumentRevision = documentRevision;

        stampVertices.clear();
        stampIndices.clear();

        CharacterPartPlacementStruct characterPartPlacementStruct = characterEditorStampSystem.getPlacement();
        CharacterPartPlacementStruct twinCharacterPartPlacementStruct = characterEditorStampSystem.getTwin();

        appendAttachPoints(characterPartPlacementStruct);

        if (characterPartPlacementStruct.isShown())
            appendGhost(characterPartPlacementStruct);

        if (twinCharacterPartPlacementStruct != null)
            appendGhost(twinCharacterPartPlacementStruct);

        if (stampIndices.isEmpty())
            return;

        if (stampOverlayMeshInstance == null) {
            this.stampOverlayMeshInstance = meshManager.createMesh(vaoHandle, stampVertices, stampIndices);
            this.stampModelInstance = modelManager.createModel(stampOverlayMeshInstance, overlayMaterialID);
            stampModelInstance.getMaterial().setUniform(CharacterEditorSetting.UNIFORM_DEPTH_BIAS, 0f);
            return;
        }

        meshManager.updateMesh(stampOverlayMeshInstance, stampVertices, stampIndices);
        stampModelInstance.updateMeshData(stampOverlayMeshInstance.getMeshData());
    }

    private void appendAttachPoints(CharacterPartPlacementStruct characterPartPlacementStruct) {

        int active =
                characterPartPlacementStruct.isShown() ? characterPartPlacementStruct.getAttachPoint()
                : EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < characterEditorManager.getAttachPointCount(); i++) {

            characterEditorManager.getAttachPoint(i, characterEditorMeshViewSystem.getSkinningMatrices(), pointA);
            setColor(i == active ? CharacterEditorSetting.COLOR_ATTACH_ACTIVE : CharacterEditorSetting.COLOR_ATTACH);
            OverlayMeshUtility.appendDot(
                    stampVertices,
                    stampIndices,
                    pointA.x,
                    pointA.y,
                    pointA.z,
                    i == active
                            ? CharacterEditorSetting.ATTACH_ACTIVE_HALF_PIXELS
                            : CharacterEditorSetting.ATTACH_HALF_PIXELS,
                    colorScratch);
        }
    }

    private void appendGhost(CharacterPartPlacementStruct characterPartPlacementStruct) {

        syncGhostEdges(characterPartPlacementStruct.getStampHandle());
        setColor(characterPartPlacementStruct.isValid()
                ? CharacterEditorSetting.COLOR_STAMP_VALID
                : CharacterEditorSetting.COLOR_STAMP_INVALID);

        if (!characterPartPlacementStruct.getStampHandle().hasFur()) {
            ghostScratch.set(characterPartPlacementStruct.getPosed()).multiply(
                    characterPartPlacementStruct.getTransform());
            appendGhostEdges(characterPartPlacementStruct.getStampHandle().getMesh(), ghostScratch);
            return;
        }

        for (int c = 0; c < characterPartPlacementStruct.getFurCount(); c++) {
            characterEditorManager.resolveFurFrame(
                    characterPartPlacementStruct, c, characterEditorMeshViewSystem.getSkinningMatrices(), ghostScratch);
            appendGhostEdges(characterPartPlacementStruct.getStampHandle().getMesh(), ghostScratch);
        }
    }

    private void appendGhostEdges(RiggedMeshStruct riggedMeshStruct, Matrix4 transform) {
        for (int i = 0; i < ghostEdges.size(); i += EngineSetting.POINTS_PER_SEGMENT) {

            int a = ghostEdges.getInt(i);
            int b = ghostEdges.getInt(i + 1);

            TransformUtility.transformPoint(
                    transform, riggedMeshStruct.getX(a), riggedMeshStruct.getY(a), riggedMeshStruct.getZ(a), pointA);
            TransformUtility.transformPoint(
                    transform, riggedMeshStruct.getX(b), riggedMeshStruct.getY(b), riggedMeshStruct.getZ(b), pointB);

            OverlayMeshUtility.appendLine(
                    stampVertices,
                    stampIndices,
                    pointA.x,
                    pointA.y,
                    pointA.z,
                    pointB.x,
                    pointB.y,
                    pointB.z,
                    CharacterEditorSetting.STAMP_EDGE_HALF_PIXELS,
                    colorScratch);
        }
    }

    private void syncGhostEdges(StampHandle stampHandle) {

        if (stampHandle == ghostStampHandle && stampManager.getRevision() == ghostStampRevision)
            return;

        this.ghostStampHandle = stampHandle;
        this.ghostStampRevision = stampManager.getRevision();

        RiggedMeshStruct riggedMeshStruct = stampHandle.getMesh();

        edges.clear();
        ghostEdges.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int a = riggedMeshStruct.getFaceVertex(f, c);
                int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                if (a != b && edges.add(RiggedMeshStruct.toEdgeKey(a, b))) {
                    ghostEdges.add(a);
                    ghostEdges.add(b);
                }
            }
    }

    // Mesh Overlay \\

    private void syncMeshOverlay() {

        CharacterMeshDocumentInstance documentCharacterMeshDocumentInstance =
                characterEditorMeshViewSystem.getActiveDocument();
        boolean posePlayed = characterEditorManager.isPosePlaying();
        boolean dots = characterEditorManager.getMode().showsVertices();
        boolean wireframe = characterEditorManager.isWireframe();

        if (documentCharacterMeshDocumentInstance == characterMeshDocumentInstance
                && documentCharacterMeshDocumentInstance.getRevision() == builtRevision
                && characterEditorManager.getRevision() == builtManagerRevision
                && dots == builtDots
                && wireframe == builtWireframe
                && !posePlayed)
            return;

        characterEditorMeshViewSystem.refresh();
        documentCharacterMeshDocumentInstance = characterEditorMeshViewSystem.getActiveDocument();

        if (documentCharacterMeshDocumentInstance == null)
            return;

        this.characterMeshDocumentInstance = documentCharacterMeshDocumentInstance;
        this.builtRevision = documentCharacterMeshDocumentInstance.getRevision();
        this.builtManagerRevision = characterEditorManager.getRevision();
        this.builtDots = dots;
        this.builtWireframe = wireframe;

        buildMeshOverlay(documentCharacterMeshDocumentInstance, dots, wireframe);

        if (indices.isEmpty())
            return;

        if (meshInstance == null) {
            this.meshInstance = meshManager.createMesh(vaoHandle, vertices, indices);
            this.modelInstance = modelManager.createModel(meshInstance, overlayMaterialID);
            return;
        }

        meshManager.updateMesh(meshInstance, vertices, indices);
        modelInstance.updateMeshData(meshInstance.getMeshData());
    }

    private void buildMeshOverlay(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            boolean dots,
            boolean wireframe) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        boolean weights = characterEditorManager.getMode() == CharacterEditorMode.WEIGHTS;

        vertices.clear();
        indices.clear();
        vertices.ensureCapacity(
                (riggedMeshStruct.getVertexCount() + riggedMeshStruct.getFaceCount() * RenderSetting.QUAD_VERTEX_COUNT)
                * RenderSetting.QUAD_VERTEX_COUNT * GeometrySetting.OVERLAY_MESH_VERTEX_FLOATS);

        if (dots)
            for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
                if (characterEditorMeshViewSystem.isInRegion(v))
                    appendVertexDot(characterMeshDocumentInstance, v, weights);

        if (wireframe)
            appendEdges(characterMeshDocumentInstance, weights);
    }

    private void appendVertexDot(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int vertexIndex,
            boolean weights) {

        boolean selected = characterMeshDocumentInstance.isSelected(vertexIndex);
        float half;

        if (weights) {
            resolveHeat(
                    characterMeshDocumentInstance.getMesh().getBoneWeight(
                    vertexIndex, characterEditorManager.getSelectedBoneIndex()));
            half = selected
                    ? CharacterEditorSetting.WEIGHT_SELECTED_HALF_PIXELS
                    : CharacterEditorSetting.WEIGHT_HALF_PIXELS;
        } else {
            if (vertexIndex == characterMeshDocumentInstance.getActiveVertex())
                setColor(CharacterEditorSetting.COLOR_ACTIVE);
            else
                mixColor(
                        CharacterEditorSetting.COLOR_VERTEX,
                        CharacterEditorSetting.COLOR_SELECTED,
                        characterMeshDocumentInstance.getSelectionWeight(vertexIndex));

            half = selected
                    ? CharacterEditorSetting.VERTEX_SELECTED_HALF_PIXELS
                    : CharacterEditorSetting.VERTEX_HALF_PIXELS;
        }

        OverlayMeshUtility.appendDot(
                vertices,
                indices,
                characterEditorMeshViewSystem.getX(vertexIndex),
                characterEditorMeshViewSystem.getY(vertexIndex),
                characterEditorMeshViewSystem.getZ(vertexIndex),
                half,
                colorScratch);
    }

    private void appendEdges(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean weights) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        edges.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int a = riggedMeshStruct.getFaceVertex(f, c);
                int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                if (a == b || !characterEditorMeshViewSystem.isInRegion(a)
                        || !characterEditorMeshViewSystem.isInRegion(b)
                        || !edges.add(RiggedMeshStruct.toEdgeKey(a, b)))
                    continue;

                boolean seam = !weights && riggedMeshStruct.isSeam(a, b);

                if (seam)
                    setColor(CharacterEditorSetting.COLOR_SEAM);
                else
                    setColor(
                    !weights && characterMeshDocumentInstance.isSelected(a)
                    && characterMeshDocumentInstance.isSelected(b)
                            ? CharacterEditorSetting.COLOR_EDGE_SELECTED
                            : CharacterEditorSetting.COLOR_EDGE);

                OverlayMeshUtility.appendLine(
                        vertices,
                        indices,
                        characterEditorMeshViewSystem.getX(a),
                        characterEditorMeshViewSystem.getY(a),
                        characterEditorMeshViewSystem.getZ(a),
                        characterEditorMeshViewSystem.getX(b),
                        characterEditorMeshViewSystem.getY(b),
                        characterEditorMeshViewSystem.getZ(b),
                        seam ? CharacterEditorSetting.SEAM_HALF_PIXELS : CharacterEditorSetting.EDGE_HALF_PIXELS,
                        colorScratch);
            }
    }

    private void resolveHeat(float weight) {

        boolean lowerHalf = weight < EngineSetting.HALF;
        float[] low = lowerHalf ? CharacterEditorSetting.COLOR_HEAT_NONE : CharacterEditorSetting.COLOR_HEAT_HALF;
        float[] high = lowerHalf ? CharacterEditorSetting.COLOR_HEAT_HALF : CharacterEditorSetting.COLOR_HEAT_FULL;
        float t = (lowerHalf ? weight : weight - EngineSetting.HALF) * EngineSetting.HALVES_PER_WHOLE_FLOAT;

        mixColor(low, high, t);
    }

    private void mixColor(float[] from, float[] to, float t) {
        for (int i = 0; i < colorScratch.length; i++)
            colorScratch[i] = from[i] + (to[i] - from[i]) * t;
    }

    private void setColor(float[] color) {
        System.arraycopy(color, 0, colorScratch, 0, colorScratch.length);
    }

    // Guides \\

    private boolean buildGuides() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        guideVertices.clear();
        guideIndices.clear();

        if (characterEditorSculptSystem.isBoxSelecting())
            appendBoxGuide(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());

        if (characterEditorSculptSystem.isBrushShown())
            appendBrushGuide(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());

        if (characterEditorSculptSystem.hasTransformAxis())
            appendAxisGuide();

        if (characterEditorSculptSystem.isProportionalShown())
            appendProportionalGuide();

        if (characterEditorEdgeSystem.hasHoveredEdge())
            appendEdgeGuide();

        if (guideIndices.isEmpty())
            return false;

        if (guideOverlayMeshInstance == null) {
            this.guideOverlayMeshInstance = meshManager.createMesh(vaoHandle, guideVertices, guideIndices);
            this.guideModelInstance = modelManager.createModel(guideOverlayMeshInstance, overlayMaterialID);
            guideModelInstance.getMaterial().setUniform(CharacterEditorSetting.UNIFORM_DEPTH_BIAS, 0f);
            return true;
        }

        meshManager.updateMesh(guideOverlayMeshInstance, guideVertices, guideIndices);
        guideModelInstance.updateMeshData(guideOverlayMeshInstance.getMeshData());

        return true;
    }

    private void appendBoxGuide(float mouseX, float mouseY) {

        float pressX = characterEditorSculptSystem.getPressX();
        float pressY = characterEditorSculptSystem.getPressY();

        setColor(CharacterEditorSetting.COLOR_GUIDE);
        appendScreenLine(pressX, pressY, mouseX, pressY);
        appendScreenLine(mouseX, pressY, mouseX, mouseY);
        appendScreenLine(mouseX, mouseY, pressX, mouseY);
        appendScreenLine(pressX, mouseY, pressX, pressY);
    }

    private void appendBrushGuide(float mouseX, float mouseY) {

        float radius = characterEditorManager.getBrushRadius();
        BrushHandle brushHandle = brushManager.getActiveBrush();
        int segments = CharacterEditorSetting.BRUSH_GUIDE_SEGMENTS;

        setColor(CharacterEditorSetting.COLOR_GUIDE);

        for (int i = 0; i < segments; i++) {

            float fromX = (float) Math.cos(EngineSetting.FULL_TURN_RADIANS_DOUBLE * i / segments);
            float fromY = (float) Math.sin(EngineSetting.FULL_TURN_RADIANS_DOUBLE * i / segments);
            float toX = (float) Math.cos(EngineSetting.FULL_TURN_RADIANS_DOUBLE * (i + 1) / segments);
            float toY = (float) Math.sin(EngineSetting.FULL_TURN_RADIANS_DOUBLE * (i + 1) / segments);
            float fromReach = radius / BrushUtility.measure(brushHandle, fromX, fromY);
            float toReach = radius / BrushUtility.measure(brushHandle, toX, toY);

            appendScreenLine(
                    mouseX + fromX * fromReach,
                    mouseY + fromY * fromReach,
                    mouseX + toX * toReach,
                    mouseY + toY * toReach);
        }
    }

    private void appendAxisGuide() {

        Vector3 pivot = characterEditorSculptSystem.getPivot();
        Vector3 axis = characterEditorSculptSystem.getAxisVector();
        int axisIndex = characterEditorSculptSystem.getTransformAxis();
        float length = CharacterEditorSetting.AXIS_GUIDE_LENGTH;

        setColor(axisIndex == EngineSetting.INDEX_NOT_FOUND
                ? CharacterEditorSetting.COLOR_AXIS_NORMAL
                : CharacterEditorSetting.COLOR_AXES[axisIndex]);
        OverlayMeshUtility.appendLine(
                guideVertices,
                guideIndices,
                pivot.x - axis.x * length,
                pivot.y - axis.y * length,
                pivot.z - axis.z * length,
                pivot.x + axis.x * length,
                pivot.y + axis.y * length,
                pivot.z + axis.z * length,
                CharacterEditorSetting.GUIDE_HALF_PIXELS,
                colorScratch);
    }

    private void appendProportionalGuide() {

        Vector3 pivot = characterEditorSculptSystem.getPivot();
        Vector3 view = context.getWindow().getActiveCamera().getDirection();
        Vector3 up = context.getWindow().getActiveCamera().getUp();
        float radius = characterEditorManager.getProportionalRadius();
        int segments = CharacterEditorSetting.PROPORTIONAL_GUIDE_SEGMENTS;

        pointA.set(view.y * up.z - view.z * up.y, view.z * up.x - view.x * up.z, view.x * up.y - view.y * up.x)
                .normalize();
        pointB.set(pivot).add(pointA.x * radius, pointA.y * radius, pointA.z * radius);

        if (!characterEditorMeshViewSystem.project(pivot.x, pivot.y, pivot.z, screenCenter)
                || !characterEditorMeshViewSystem.project(pointB.x, pointB.y, pointB.z, screenEdge))
            return;

        float reach = (float) Math.hypot(screenEdge.x - screenCenter.x, screenEdge.y - screenCenter.y);
        float centerX = screenCenter.x;
        float centerY = screenCenter.y;

        setColor(CharacterEditorSetting.COLOR_GUIDE);

        for (int i = 0; i < segments; i++) {

            double from = EngineSetting.FULL_TURN_RADIANS_DOUBLE * i / segments;
            double to = EngineSetting.FULL_TURN_RADIANS_DOUBLE * (i + 1) / segments;

            appendScreenLine(
                    centerX + (float) Math.cos(from) * reach,
                    centerY + (float) Math.sin(from) * reach,
                    centerX + (float) Math.cos(to) * reach,
                    centerY + (float) Math.sin(to) * reach);
        }
    }

    private void appendEdgeGuide() {

        int a = characterEditorEdgeSystem.getHoveredVertex(false);
        int b = characterEditorEdgeSystem.getHoveredVertex(true);

        setColor(CharacterEditorSetting.COLOR_EDGE_HOVER);
        OverlayMeshUtility.appendLine(
                guideVertices,
                guideIndices,
                characterEditorMeshViewSystem.getX(a),
                characterEditorMeshViewSystem.getY(a),
                characterEditorMeshViewSystem.getZ(a),
                characterEditorMeshViewSystem.getX(b),
                characterEditorMeshViewSystem.getY(b),
                characterEditorMeshViewSystem.getZ(b),
                CharacterEditorSetting.EDGE_HOVER_HALF_PIXELS,
                colorScratch);
    }

    private void appendScreenLine(float x0, float y0, float x1, float y1) {

        float distance = context.getWindow().getActiveCamera().getNearPlane() * CharacterEditorSetting.GUIDE_NEAR_SCALE;

        characterEditorMeshViewSystem.resolveRay(x0, y0, pointA, rayDirection);
        pointA.add(rayDirection.x * distance, rayDirection.y * distance, rayDirection.z * distance);
        characterEditorMeshViewSystem.resolveRay(x1, y1, pointB, rayDirection);
        pointB.add(rayDirection.x * distance, rayDirection.y * distance, rayDirection.z * distance);

        OverlayMeshUtility.appendLine(
                guideVertices,
                guideIndices,
                pointA.x,
                pointA.y,
                pointA.z,
                pointB.x,
                pointB.y,
                pointB.z,
                CharacterEditorSetting.GUIDE_HALF_PIXELS,
                colorScratch);
    }
}
