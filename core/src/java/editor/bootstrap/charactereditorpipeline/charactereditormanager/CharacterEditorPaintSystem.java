package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.Arrays;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.brushpipeline.util.BrushUtility;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPaintStampStruct;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.util.EditorTool;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

public class CharacterEditorPaintSystem extends SystemPackage {

    /*
     * Turns this tab's pointer into paint while Paint mode is open. A tool
     * that strokes the brush — Brush, Erase, Smooth — begins only where the
     * brush covers the part and lays a stamp every spacing of the brush
     * along the drag; each stamp hands the painter every face of the tab's
     * region the brush may cover that the camera sees, its corners where the
     * window shows them, so the brush is laid over exactly the texels the
     * screen shows under it. Fill and Pick work on the face clicked, at its
     * UV there. With Mirror on, every face a stamp covers is laid again on
     * its twin across the body (the face whose corners are its corners'
     * twins), the twin's corners placed where their twins show, so the same
     * coverage lands on the twin's texels, as symmetry painting in object
     * space does; the stroke stays one undo step. Ctrl makes a stroke
     * of the Brush erase, Alt picks the colour
     * under the pointer whatever the tool, and Shift paints a straight line
     * from where the last stroke ended while the view has not moved since. A
     * press beside the part is left to the view camera. The part's vertices are placed on the
     * window once a frame, whatever the number of stamps.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;
    private BrushManager brushManager;
    private ShortcutManager shortcutManager;

    // Shortcuts
    private int eraseStrokeShortcutID;
    private int lineStrokeShortcutID;
    private int pickColorShortcutID;

    // Stroke
    private boolean stroking;
    private float strokeX;
    private float strokeY;
    private EditorTool strokeTool;
    private CharacterPaintStampStruct characterPaintStampStruct;

    // Line
    private boolean lineReady;
    private Vector3 linePosition;
    private Vector3 lineDirection;

    // Mirror
    private IntArrayList mirrorVertices;
    private IntArrayList face2Mirror;
    private Long2IntOpenHashMap corners2Face;
    private int[] cornerScratch;

    // Screen
    private FloatArrayList screens;
    private boolean projected;

    // Scratch
    private Vector2 screenScratch;
    private Vector2 uvScratch;

    // Internal \\

    @Override
    protected void create() {

        // Stroke
        this.characterPaintStampStruct = new CharacterPaintStampStruct();

        // Line
        this.linePosition = new Vector3();
        this.lineDirection = new Vector3();

        // Mirror
        this.face2Mirror = new IntArrayList();
        this.corners2Face = new Long2IntOpenHashMap();
        this.corners2Face.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.cornerScratch = new int[RenderSetting.QUAD_VERTEX_COUNT];

        // Screen
        this.screens = new FloatArrayList();

        // Scratch
        this.screenScratch = new Vector2();
        this.uvScratch = new Vector2();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditorMeshViewSystem = get(CharacterEditorMeshViewSystem.class);
        this.brushManager = get(BrushManager.class);
        this.shortcutManager = get(ShortcutManager.class);
    }

    @Override
    protected void start() {

        // Shortcuts
        this.eraseStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_ERASE_STROKE);
        this.lineStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_LINE_STROKE);
        this.pickColorShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_PICK_COLOR);
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        this.projected = false;

        if (!characterEditorManager.getMode().paintsMaps() || !characterEditorMeshViewSystem.hasActiveDocument()) {
            abandon();
            return;
        }

        if (stroking) {
            updateStroke(rawInputHandle);
            return;
        }

        if (!editorInputSystem.isPointerActive() || viewCameraSystem.isDragging())
            return;

        if (editorInputSystem.isClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT))
            press(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
    }

    private void abandon() {

        if (stroking)
            characterEditorManager.endPaint();

        this.stroking = false;
        this.lineReady = false;
    }

    // Press \\

    private void press(float mouseX, float mouseY) {

        EditorTool tool = characterEditorManager.getPaintTool();
        boolean picking = tool == EditorTool.PICK || isShortcutHeld(pickColorShortcutID);

        if (!picking && characterEditorManager.isBrushTool()) {
            this.strokeTool = resolveStrokeTool(tool);
            beginStroke(mouseX, mouseY);
            return;
        }

        int faceIndex = characterEditorMeshViewSystem.pickFace(mouseX, mouseY, uvScratch);

        if (faceIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);

        if (picking)
            characterEditorManager.pickPaint(faceIndex, uvScratch.x, uvScratch.y);
        else
            characterEditorManager.fillPaint(faceIndex);
    }

    private EditorTool resolveStrokeTool(EditorTool tool) {
        return tool == EditorTool.BRUSH && isShortcutHeld(eraseStrokeShortcutID) ? EditorTool.ERASE : tool;
    }

    private boolean isShortcutHeld(int shortcutID) {
        return shortcutManager.isHeld(shortcutID, context.getWindow());
    }

    // Stroke \\

    private void beginStroke(float mouseX, float mouseY) {

        boolean line = isShortcutHeld(lineStrokeShortcutID) && isLineReady();

        resolveFaceMirrors();
        collectStamp(mouseX, mouseY);

        if (characterPaintStampStruct.isEmpty() || !characterEditorManager.beginPaint())
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        this.stroking = true;
        characterEditorManager.paint(characterPaintStampStruct, strokeTool);

        if (line)
            continueStroke(mouseX, mouseY);

        this.strokeX = mouseX;
        this.strokeY = mouseY;
    }

    private boolean isLineReady() {

        CameraInstance cameraInstance = context.getWindow().getActiveCamera();

        return lineReady && linePosition.equals(cameraInstance.getPosition())
                && lineDirection.equals(cameraInstance.getDirection());
    }

    private void updateStroke(RawInputHandle rawInputHandle) {

        if (!rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {
            endStroke();
            return;
        }

        continueStroke(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
    }

    private void endStroke() {

        CameraInstance cameraInstance = context.getWindow().getActiveCamera();

        characterEditorManager.endPaint();
        this.stroking = false;
        this.lineReady = true;
        linePosition.set(cameraInstance.getPosition());
        lineDirection.set(cameraInstance.getDirection());
    }

    private void continueStroke(float mouseX, float mouseY) {

        float dx = mouseX - strokeX;
        float dy = mouseY - strokeY;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        float spacing = BrushUtility.resolveSpacing(
                brushManager.getActiveBrush(), characterEditorManager.getBrushRadius());
        int stamps = (int) (length / spacing);

        for (int i = 1; i <= stamps; i++) {

            float t = i * spacing / length;

            collectStamp(strokeX + dx * t, strokeY + dy * t);
            characterEditorManager.paint(characterPaintStampStruct, strokeTool);
        }

        if (stamps == 0)
            return;

        float travelled = stamps * spacing / length;

        this.strokeX += dx * travelled;
        this.strokeY += dy * travelled;
    }

    private void collectStamp(float x, float y) {

        float radius = characterEditorManager.getBrushRadius();
        RiggedMeshStruct riggedMeshStruct = characterEditorMeshViewSystem.getActiveDocument().getMesh();

        characterPaintStampStruct.begin(x, y, radius);
        projectVertices();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (isUnderBrush(riggedMeshStruct, f, x, y, radius) && isFaceShown(riggedMeshStruct, f)) {

                characterPaintStampStruct.addFace(f);

                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                    int vertex = riggedMeshStruct.getFaceVertex(f, c);

                    characterPaintStampStruct.addCorner(
                            screens.getFloat(vertex * EngineSetting.VECTOR2_COMPONENT_COUNT),
                            screens.getFloat(vertex * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_Y));
                }
            }

        if (mirrorVertices != null)
            addMirroredFaces(riggedMeshStruct);
    }

    private void addMirroredFaces(RiggedMeshStruct riggedMeshStruct) {

        int covered = characterPaintStampStruct.getFaceCount();

        for (int i = 0; i < covered; i++) {

            int twinFace = face2Mirror.getInt(characterPaintStampStruct.getFace(i));

            if (twinFace == EngineSetting.INDEX_NOT_FOUND || !isTwinShown(riggedMeshStruct, twinFace))
                continue;

            characterPaintStampStruct.addFace(twinFace);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(twinFace); c++) {

                int twin = mirrorVertices.getInt(riggedMeshStruct.getFaceVertex(twinFace, c));

                characterPaintStampStruct.addCorner(
                        screens.getFloat(twin * EngineSetting.VECTOR2_COMPONENT_COUNT),
                        screens.getFloat(twin * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_Y));
            }
        }
    }

    private boolean isTwinShown(RiggedMeshStruct riggedMeshStruct, int twinFace) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(twinFace); c++) {

            int twin = mirrorVertices.getInt(riggedMeshStruct.getFaceVertex(twinFace, c));

            if (twin == EngineSetting.INDEX_NOT_FOUND
                    || Float.isNaN(screens.getFloat(twin * EngineSetting.VECTOR2_COMPONENT_COUNT)))
                return false;
        }

        return true;
    }

    private void resolveFaceMirrors() {

        this.mirrorVertices = characterEditorManager.getMirrorVertices();

        if (mirrorVertices == null)
            return;

        RiggedMeshStruct riggedMeshStruct = characterEditorMeshViewSystem.getActiveDocument().getMesh();
        int faceCount = riggedMeshStruct.getFaceCount();

        corners2Face.clear();
        face2Mirror.size(faceCount);

        for (int f = 0; f < faceCount; f++)
            corners2Face.put(toCornerKey(riggedMeshStruct, f, false), f);

        for (int f = 0; f < faceCount; f++)
            face2Mirror.set(f, corners2Face.get(toCornerKey(riggedMeshStruct, f, true)));
    }

    private long toCornerKey(RiggedMeshStruct riggedMeshStruct, int faceIndex, boolean twins) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int vertex = riggedMeshStruct.getFaceVertex(faceIndex, c);

            cornerScratch[c] = twins ? mirrorVertices.getInt(vertex) : vertex;

            if (cornerScratch[c] == EngineSetting.INDEX_NOT_FOUND)
                return EngineSetting.INDEX_NOT_FOUND;
        }

        Arrays.sort(cornerScratch);

        long key = 0L;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            key = (key << Short.SIZE) | cornerScratch[c];

        return key;
    }

    private boolean isUnderBrush(RiggedMeshStruct riggedMeshStruct, int faceIndex, float x, float y, float radius) {

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int vertex = riggedMeshStruct.getFaceVertex(faceIndex, c);
            float sx = screens.getFloat(vertex * EngineSetting.VECTOR2_COMPONENT_COUNT);
            float sy = screens.getFloat(vertex * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_Y);

            if (Float.isNaN(sx))
                return false;

            minX = Math.min(minX, sx);
            minY = Math.min(minY, sy);
            maxX = Math.max(maxX, sx);
            maxY = Math.max(maxY, sy);
        }

        return maxX >= x - radius && minX <= x + radius && maxY >= y - radius && minY <= y + radius;
    }

    private boolean isFaceShown(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        float x = 0f;
        float y = 0f;
        float z = 0f;
        boolean inRegion = false;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int vertex = riggedMeshStruct.getFaceVertex(faceIndex, c);

            inRegion |= characterEditorMeshViewSystem.isInRegion(vertex);
            x += characterEditorMeshViewSystem.getX(vertex);
            y += characterEditorMeshViewSystem.getY(vertex);
            z += characterEditorMeshViewSystem.getZ(vertex);
        }

        float share = 1f / riggedMeshStruct.getFaceCornerCount(faceIndex);

        return inRegion && characterEditorMeshViewSystem.isPointShown(x * share, y * share, z * share);
    }

    private void projectVertices() {

        if (projected)
            return;

        this.projected = true;

        int vertexCount = characterEditorMeshViewSystem.getVertexCount();

        screens.clear();
        screens.ensureCapacity(vertexCount * EngineSetting.VECTOR2_COMPONENT_COUNT);

        for (int v = 0; v < vertexCount; v++) {

            boolean shown = characterEditorMeshViewSystem.project(
                    characterEditorMeshViewSystem.getX(v),
                    characterEditorMeshViewSystem.getY(v),
                    characterEditorMeshViewSystem.getZ(v),
                    screenScratch);

            screens.add(shown ? screenScratch.x : Float.NaN);
            screens.add(shown ? screenScratch.y : Float.NaN);
        }
    }
}
