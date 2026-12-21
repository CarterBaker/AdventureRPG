package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.brushpipeline.util.BrushUtility;
import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSelection;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterGroomInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterStrandStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterStrandUtility;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.util.EditorTool;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class CharacterEditorGroomSystem extends SystemPackage {

    /*
     * Turns this tab's pointer into grooming on the Hair layer. Draw roots a
     * strand on the surface pressed and carries it along the drag across the
     * plane through the root facing the camera; Place grows a straight
     * strand where it clicks; Pick takes the material of the strand nearest
     * the pointer. Every other tool strokes the brush over the strands: each
     * stamp hands the points the camera sees under the tip, strand by strand,
     * with the share of the tip each takes and how far the pointer moved in
     * the world across them, and Select, Shift adding and Ctrl taking away,
     * selects the strands it reaches. A press that reaches nothing is left to
     * the view camera, a selecting one clearing the selection first. On a
     * posed body every strand is reached where the pose shows it, and what
     * the pointer lays on the surface is carried back to the bind pose the
     * groom keeps.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;
    private BrushManager brushManager;
    private ShortcutManager shortcutManager;

    // Shortcuts
    private int addSelectionShortcutID;
    private int subtractSelectionShortcutID;

    // Gesture
    private boolean drawing;
    private boolean stroking;
    private Vector3 planePoint;
    private Vector3 planeNormal;
    private float lastMouseX;
    private float lastMouseY;

    // Stamp
    private IntArrayList strands;
    private IntArrayList points;
    private FloatArrayList weights;
    private Vector3 centre;
    private Vector3 drag;

    // Scratch
    private Vector2 screen;
    private Vector3 rayOrigin;
    private Vector3 rayDirection;
    private Vector3 hitPoint;
    private Vector3 hitNormal;
    private Vector3 previousHit;
    private Vector3 shownPoint;

    // Internal \\

    @Override
    protected void create() {

        // Gesture
        this.planePoint = new Vector3();
        this.planeNormal = new Vector3();

        // Stamp
        this.strands = new IntArrayList();
        this.points = new IntArrayList();
        this.weights = new FloatArrayList();
        this.centre = new Vector3();
        this.drag = new Vector3();

        // Scratch
        this.screen = new Vector2();
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();
        this.hitPoint = new Vector3();
        this.hitNormal = new Vector3();
        this.previousHit = new Vector3();
        this.shownPoint = new Vector3();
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

        this.addSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_ADD_SELECTION);
        this.subtractSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_SUBTRACT_SELECTION);
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (!characterEditorManager.getMode().groomsHair() || !characterEditorMeshViewSystem.hasActiveDocument()) {
            abandon();
            return;
        }

        if (drawing) {
            updateDraw(rawInputHandle);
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

        if (drawing)
            characterEditorManager.endHairDraw();

        if (stroking)
            characterEditorManager.endHairStroke();

        this.drawing = false;
        this.stroking = false;
    }

    // Press \\

    private void press(float mouseX, float mouseY) {

        EditorTool tool = characterEditorManager.getHairTool();

        switch (tool) {
            case DRAW -> beginDraw(mouseX, mouseY);
            case PLACE -> place(mouseX, mouseY);
            case PICK -> pick(mouseX, mouseY);
            default -> beginStroke(tool, mouseX, mouseY);
        }
    }

    private void place(float mouseX, float mouseY) {

        int face = characterEditorMeshViewSystem.pickSurface(mouseX, mouseY, hitPoint, hitNormal);

        if (face == EngineSetting.INDEX_NOT_FOUND)
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        characterEditorMeshViewSystem.toBindSurface(face, hitPoint, hitNormal);
        characterEditorManager.placeHairStrand(hitPoint, hitNormal, face);
    }

    private void pick(float mouseX, float mouseY) {

        int strand = pickStrand(mouseX, mouseY);

        if (strand == EngineSetting.INDEX_NOT_FOUND)
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        characterEditorManager.pickHairMaterial(strand);
    }

    private int pickStrand(float mouseX, float mouseY) {

        CharacterGroomInstance characterGroomInstance = characterEditorManager.getGroom();
        Matrix4[] skinningMatrices = characterEditorMeshViewSystem.getSkinningMatrices();
        float radius = CharacterEditorSetting.CHARACTER_VIEW_PICK_RADIUS_PIXELS;
        float nearest = radius * radius;
        int picked = EngineSetting.INDEX_NOT_FOUND;

        if (characterGroomInstance == null)
            return picked;

        for (int s = 0; s < characterGroomInstance.getStrandCount(); s++) {

            CharacterStrandStruct characterStrandStruct = characterGroomInstance.getStrand(s);
            Matrix4 skinning = characterEditorManager.resolveStrandSkinning(characterStrandStruct, skinningMatrices);

            for (int p = 0; p < characterStrandStruct.getPointCount(); p++) {

                if (!projectShown(characterStrandStruct, p, skinning))
                    continue;

                float dx = screen.x - mouseX;
                float dy = screen.y - mouseY;
                float distance = dx * dx + dy * dy;

                if (distance <= nearest) {
                    nearest = distance;
                    picked = s;
                }
            }
        }

        return picked;
    }

    // Draw \\

    private void beginDraw(float mouseX, float mouseY) {

        int face = characterEditorMeshViewSystem.pickSurface(mouseX, mouseY, hitPoint, hitNormal);

        if (face == EngineSetting.INDEX_NOT_FOUND)
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        planePoint.set(hitPoint);
        characterEditorMeshViewSystem.toBindSurface(face, hitPoint, hitNormal);
        characterEditorManager.beginHairDraw(hitPoint, hitNormal, face);

        if (!characterEditorManager.isDrawingHair())
            return;

        characterEditorMeshViewSystem.resolveRay(mouseX, mouseY, rayOrigin, rayDirection);
        planeNormal.set(rayDirection).multiply(-1f);
        this.drawing = true;
    }

    private void updateDraw(RawInputHandle rawInputHandle) {

        if (!rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {
            this.drawing = false;
            characterEditorManager.endHairDraw();
            return;
        }

        characterEditorMeshViewSystem.resolveRay(
                rawInputHandle.getMouseX(), rawInputHandle.getMouseY(), rayOrigin, rayDirection);
        CharacterPoseUtility.resolvePlaneHit(rayOrigin, rayDirection, planePoint, planeNormal, hitPoint);
        characterEditorManager.extendHairDraw(hitPoint, characterEditorMeshViewSystem.getSkinningMatrices());
    }

    // Stroke \\

    private void beginStroke(EditorTool tool, float mouseX, float mouseY) {

        if (!characterEditorManager.getToolCanvas().strokes(tool))
            return;

        CharacterEditorSelection selection = resolveSelection();

        collectUnderBrush(mouseX, mouseY);

        if (strands.isEmpty()) {

            if (tool == EditorTool.SELECT && selection == CharacterEditorSelection.REPLACE
                    && characterEditorManager.hasGroom()) {
                characterEditorManager.beginHairStroke(selection);
                characterEditorManager.endHairStroke();
            }

            return;
        }

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        characterEditorManager.beginHairStroke(selection);
        this.stroking = true;
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        drag.set(0f, 0f, 0f);
        characterEditorManager.strokeHair(
                strands, points, weights, drag, characterEditorMeshViewSystem.getSkinningMatrices());
    }

    private void updateStroke(RawInputHandle rawInputHandle) {

        if (!rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {
            this.stroking = false;
            characterEditorManager.endHairStroke();
            return;
        }

        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (mouseX == lastMouseX && mouseY == lastMouseY)
            return;

        collectUnderBrush(mouseX, mouseY);

        if (!strands.isEmpty()) {
            resolveDrag(mouseX, mouseY);
            characterEditorManager.strokeHair(
                    strands, points, weights, drag, characterEditorMeshViewSystem.getSkinningMatrices());
        }

        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
    }

    private CharacterEditorSelection resolveSelection() {

        if (shortcutManager.isHeld(subtractSelectionShortcutID, context.getWindow()))
            return CharacterEditorSelection.SUBTRACT;

        return shortcutManager.isHeld(addSelectionShortcutID, context.getWindow())
                ? CharacterEditorSelection.ADD
                : CharacterEditorSelection.REPLACE;
    }

    private void collectUnderBrush(float mouseX, float mouseY) {

        CharacterGroomInstance characterGroomInstance = characterEditorManager.getGroom();
        Matrix4[] skinningMatrices = characterEditorMeshViewSystem.getSkinningMatrices();
        BrushHandle brushHandle = brushManager.getActiveBrush();
        float radius = characterEditorManager.getBrushRadius();
        float strength = characterEditorManager.getBrushStrength();
        int count = 0;

        strands.clear();
        points.clear();
        weights.clear();
        centre.set(0f, 0f, 0f);

        if (characterGroomInstance == null)
            return;

        for (int s = 0; s < characterGroomInstance.getStrandCount(); s++) {

            CharacterStrandStruct characterStrandStruct = characterGroomInstance.getStrand(s);
            Matrix4 skinning = characterEditorManager.resolveStrandSkinning(characterStrandStruct, skinningMatrices);

            for (int p = 0; p < characterStrandStruct.getPointCount(); p++) {

                if (!projectShown(characterStrandStruct, p, skinning))
                    continue;

                float coverage =
                        BrushUtility.resolveCoverage(brushHandle, screen.x - mouseX, screen.y - mouseY, radius);

                if (coverage <= 0f)
                    continue;

                strands.add(s);
                points.add(p);
                weights.add(coverage * strength);
                centre.add(shownPoint);
                count++;
            }
        }

        if (count > 0)
            centre.multiply(1f / count);
    }

    private void resolveDrag(float mouseX, float mouseY) {

        characterEditorMeshViewSystem.resolveRay(lastMouseX, lastMouseY, rayOrigin, rayDirection);
        planeNormal.set(rayDirection).multiply(-1f);
        CharacterPoseUtility.resolvePlaneHit(rayOrigin, rayDirection, centre, planeNormal, previousHit);
        characterEditorMeshViewSystem.resolveRay(mouseX, mouseY, rayOrigin, rayDirection);
        CharacterPoseUtility.resolvePlaneHit(rayOrigin, rayDirection, centre, planeNormal, hitPoint);
        drag.set(hitPoint).subtract(previousHit);
    }

    private boolean projectShown(CharacterStrandStruct characterStrandStruct, int pointIndex, Matrix4 skinning) {

        CharacterStrandUtility.resolveShownPoint(characterStrandStruct, pointIndex, skinning, shownPoint);

        return characterEditorMeshViewSystem.project(shownPoint.x, shownPoint.y, shownPoint.z, screen)
                && characterEditorMeshViewSystem.isPointShown(shownPoint.x, shownPoint.y, shownPoint.z);
    }
}
