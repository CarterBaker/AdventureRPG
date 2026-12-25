package editor.bootstrap.charactereditorpipeline.charactereditormanager;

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
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class UVEditorRenderSystem extends SystemPackage {

    /*
     * Draws the UV Editor into this window's scene target: the tile the
     * faces shown are textured with over the unit square of UV space, then
     * the UVs of those faces as one mesh of lines and dots the overlay
     * shader keeps a fixed number of pixels wide at any zoom. Every edge of
     * a face is drawn once, a seam in red and wider; every corner is a dot,
     * the selected ones in the selection's colour and the pinned ones in
     * red; the box being dragged is drawn over them. The overlay is rebuilt
     * in place only when the mesh, the selection, the editor's state or the
     * box has moved; the view's zoom and pan only move a uniform.
     */

    // Internal
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private VAOManager vaoManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private TextureManager textureManager;
    private CharacterEditorManager characterEditorManager;
    private UVEditorViewSystem uvEditorViewSystem;
    private UVEditorToolSystem uvEditorToolSystem;

    // Render Target
    private FBOInstance fboInstance;

    // Models
    private ModelInstance modelInstance;
    private VAOHandle vaoHandle;
    private int overlayMaterialID;
    private MeshInstance meshInstance;
    private ModelInstance overlayModelInstance;
    private int shownTileID;

    // Geometry
    private FloatArrayList vertices;
    private IntArrayList indices;
    private IntArrayList faces;

    // State
    private CharacterMeshDocumentInstance characterMeshDocumentInstance;
    private int builtRevision;
    private int builtManagerRevision;
    private int builtBoxRevision;

    // Scratch
    private float[] colorScratch;
    private Vector2 viewSize;

    // Internal \\

    @Override
    protected void create() {

        // Geometry
        this.vertices = new FloatArrayList();
        this.indices = new IntArrayList();
        this.faces = new IntArrayList();

        // State
        this.builtRevision = EngineSetting.INDEX_NOT_FOUND;
        this.builtManagerRevision = EngineSetting.INDEX_NOT_FOUND;
        this.builtBoxRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownTileID = Integer.MIN_VALUE;

        // Scratch
        this.colorScratch = new float[CharacterEditorSetting.U_V_EDITOR_OVERLAY_COLOR_FLOATS];
        this.viewSize = new Vector2();
    }

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.vaoManager = get(VAOManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.textureManager = get(TextureManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.uvEditorViewSystem = get(UVEditorViewSystem.class);
        this.uvEditorToolSystem = get(UVEditorToolSystem.class);
    }

    @Override
    protected void awake() {

        this.fboInstance = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_SCENE, context.getWindow());
        this.modelInstance = modelManager.createModel(
                meshManager.getMeshHandleFromMeshName(EditorSetting.MESH_EDITOR_VIEWPORT_QUAD),
                materialManager.getMaterialIDFromMaterialName(CharacterEditorSetting.U_V_EDITOR_MATERIAL_BACKGROUND));
        this.vaoHandle = vaoManager.getVAOHandleFromVAOName(CharacterEditorSetting.MESH_EDITOR_OVERLAY_VAO);
        this.overlayMaterialID =
                materialManager.getMaterialIDFromMaterialName(CharacterEditorSetting.U_V_EDITOR_MATERIAL_OVERLAY);
    }

    @Override
    protected void dispose() {
        if (meshInstance != null)
            modelManager.removeMesh(meshInstance);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() <= 0 || windowInstance.getHeight() <= 0)
            return;

        viewSize.set(windowInstance.getWidth(), windowInstance.getHeight());
        syncOverlay();

        modelInstance.getMaterial().setUniform(
                EditorSetting.FLAT_VIEW_UNIFORM_UV_TO_CLIP, uvEditorViewSystem.getUVToClip());
        renderManager.pushRenderCall(
                modelInstance, fboInstance, CharacterEditorSetting.U_V_EDITOR_DEPTH_BACKGROUND, windowInstance);

        if (overlayModelInstance != null && !indices.isEmpty()) {
            overlayModelInstance.getMaterial().setUniform(
                    EditorSetting.FLAT_VIEW_UNIFORM_UV_TO_CLIP, uvEditorViewSystem.getUVToClip());
            overlayModelInstance.getMaterial().setUniform(
                    CharacterEditorSetting.U_V_EDITOR_UNIFORM_VIEW_SIZE, viewSize);
            renderManager.pushRenderCall(
                    overlayModelInstance, fboInstance, CharacterEditorSetting.U_V_EDITOR_DEPTH_OVERLAY, windowInstance);
        }

        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_WORLD, windowInstance);
    }

    // Overlay \\

    private void syncOverlay() {

        CharacterMeshDocumentInstance documentCharacterMeshDocumentInstance =
                characterEditorManager.getActiveMeshDocument();
        int documentRevision =
                documentCharacterMeshDocumentInstance != null ? documentCharacterMeshDocumentInstance.getRevision()
                : EngineSetting.INDEX_NOT_FOUND;

        if (documentCharacterMeshDocumentInstance == characterMeshDocumentInstance && documentRevision == builtRevision
                && characterEditorManager.getRevision() == builtManagerRevision
                && uvEditorToolSystem.getBoxRevision() == builtBoxRevision)
            return;

        this.characterMeshDocumentInstance = documentCharacterMeshDocumentInstance;
        this.builtRevision = documentRevision;
        this.builtManagerRevision = characterEditorManager.getRevision();
        this.builtBoxRevision = uvEditorToolSystem.getBoxRevision();

        vertices.clear();
        indices.clear();

        if (documentCharacterMeshDocumentInstance != null)
            buildOverlay(documentCharacterMeshDocumentInstance);

        appendBox();
        showTile(documentCharacterMeshDocumentInstance);

        if (indices.isEmpty())
            return;

        if (meshInstance == null) {
            this.meshInstance = meshManager.createMesh(vaoHandle, vertices, indices);
            this.overlayModelInstance = modelManager.createModel(meshInstance, overlayMaterialID);
            return;
        }

        meshManager.updateMesh(meshInstance, vertices, indices);
        overlayModelInstance.updateMeshData(meshInstance.getMeshData());
    }

    private void buildOverlay(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        characterEditorManager.collectUVFaces(faces);
        vertices.ensureCapacity(
                faces.size() * RenderSetting.QUAD_VERTEX_COUNT * CharacterEditorSetting.U_V_EDITOR_MARKS_PER_CORNER
                * RenderSetting.QUAD_VERTEX_COUNT * GeometrySetting.OVERLAY_MESH_VERTEX_FLOATS);

        for (int i = 0; i < faces.size(); i++) {

            int faceIndex = faces.getInt(i);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

                int next = riggedMeshStruct.getNextCorner(faceIndex, c);
                int vertexA = riggedMeshStruct.getFaceVertex(faceIndex, c);
                int vertexB = riggedMeshStruct.getFaceVertex(faceIndex, next);
                boolean seam = riggedMeshStruct.isSeam(vertexA, vertexB);

                setColor(
                        seam ? CharacterEditorSetting.U_V_EDITOR_COLOR_SEAM
                        : CharacterEditorSetting.U_V_EDITOR_COLOR_EDGE);

                OverlayMeshUtility.appendLine(
                        vertices,
                        indices,
                        riggedMeshStruct.getFaceU(faceIndex, c),
                        riggedMeshStruct.getFaceV(faceIndex, c),
                        0f,
                        riggedMeshStruct.getFaceU(faceIndex, next),
                        riggedMeshStruct.getFaceV(faceIndex, next),
                        0f,
                        seam ? CharacterEditorSetting.U_V_EDITOR_SEAM_HALF_PIXELS
                        : CharacterEditorSetting.U_V_EDITOR_EDGE_HALF_PIXELS,
                        colorScratch);
            }
        }

        boolean everyCorner = faces.size() <= CharacterEditorSetting.U_V_EDITOR_CORNER_FACES_MAX;

        for (int i = 0; i < faces.size(); i++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faces.getInt(i)); c++)
                if (everyCorner || characterMeshDocumentInstance.isCornerSelected(faces.getInt(i), c)
                        || riggedMeshStruct.isCornerPinned(faces.getInt(i), c))
                    appendCorner(characterMeshDocumentInstance, faces.getInt(i), c);
    }

    private void appendCorner(CharacterMeshDocumentInstance characterMeshDocumentInstance, int faceIndex, int corner) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        boolean selected = characterMeshDocumentInstance.isCornerSelected(faceIndex, corner);

        if (selected)
            setColor(CharacterEditorSetting.U_V_EDITOR_COLOR_SELECTED);
        else
            setColor(riggedMeshStruct.isCornerPinned(faceIndex, corner)
                    ? CharacterEditorSetting.U_V_EDITOR_COLOR_PINNED
                    : CharacterEditorSetting.U_V_EDITOR_COLOR_CORNER);

        OverlayMeshUtility.appendDot(
                vertices,
                indices,
                riggedMeshStruct.getFaceU(faceIndex, corner),
                riggedMeshStruct.getFaceV(faceIndex, corner),
                0f,
                selected ? CharacterEditorSetting.U_V_EDITOR_CORNER_SELECTED_HALF_PIXELS
                : CharacterEditorSetting.U_V_EDITOR_CORNER_HALF_PIXELS,
                0f,
                colorScratch);
    }

    private void appendBox() {

        if (!uvEditorToolSystem.isBoxSelecting())
            return;

        float minU = uvEditorToolSystem.getBoxMinU();
        float minV = uvEditorToolSystem.getBoxMinV();
        float maxU = uvEditorToolSystem.getBoxMaxU();
        float maxV = uvEditorToolSystem.getBoxMaxV();

        setColor(CharacterEditorSetting.U_V_EDITOR_COLOR_BOX);
        OverlayMeshUtility.appendLine(
                vertices,
                indices,
                minU,
                minV,
                0f,
                maxU,
                minV,
                0f,
                CharacterEditorSetting.U_V_EDITOR_BOX_HALF_PIXELS,
                colorScratch);
        OverlayMeshUtility.appendLine(
                vertices,
                indices,
                maxU,
                minV,
                0f,
                maxU,
                maxV,
                0f,
                CharacterEditorSetting.U_V_EDITOR_BOX_HALF_PIXELS,
                colorScratch);
        OverlayMeshUtility.appendLine(
                vertices,
                indices,
                maxU,
                maxV,
                0f,
                minU,
                maxV,
                0f,
                CharacterEditorSetting.U_V_EDITOR_BOX_HALF_PIXELS,
                colorScratch);
        OverlayMeshUtility.appendLine(
                vertices,
                indices,
                minU,
                maxV,
                0f,
                minU,
                minV,
                0f,
                CharacterEditorSetting.U_V_EDITOR_BOX_HALF_PIXELS,
                colorScratch);
    }

    private void showTile(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        int tileID = EngineSetting.INDEX_NOT_FOUND;

        if (characterMeshDocumentInstance != null && !faces.isEmpty()) {

            RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
            String textureName = riggedMeshStruct.getTextureName(riggedMeshStruct.getFaceTexture(faces.getInt(0)));

            if (textureManager.hasTexture(textureName))
                tileID = textureManager.getTileIDFromTextureName(textureName);
        }

        if (tileID == shownTileID)
            return;

        this.shownTileID = tileID;
        modelInstance.getMaterial().setUniform(CharacterEditorSetting.U_V_EDITOR_UNIFORM_TILE_ID, tileID);
    }

    // Utility \\

    private void setColor(float[] color) {
        System.arraycopy(color, 0, colorScratch, 0, colorScratch.length);
    }
}
