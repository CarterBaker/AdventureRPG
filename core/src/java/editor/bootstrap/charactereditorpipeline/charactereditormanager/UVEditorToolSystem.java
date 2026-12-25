package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSelection;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorTransform;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.tool.TypedNumberStruct;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.util.EditorTool;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class UVEditorToolSystem extends SystemPackage {

    /*
     * The UV Editor's gestures, worked by the tool the Tools tab holds. With Select a click takes the UV corner nearest
     * the pointer within reach (every corner of its vertex at that place) and a drag boxes, each adding to the
     * selection, Shift turning over and Ctrl taking away, a click on nothing clearing it. With Move, Rotate or Scale a
     * press takes the selected UVs and the drag carries them about their centre; G, R and S do the same from the
     * keyboard and follow the pointer until a click or Enter. X or Y holds either to one axis, Ctrl snaps it, a typed
     * number sets it, and Escape or a right click puts the UVs back. Every press a gesture acts on is claimed from the
     * view's pan. The tab's shortcuts and Tools tab actions run here only with nothing under way.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private UVEditorViewSystem uvEditorViewSystem;
    private CharacterEditorManager characterEditorManager;
    private ShortcutManager shortcutManager;

    // Shortcuts
    private int subtractSelectionShortcutID;
    private int toggleSelectionShortcutID;
    private int snapShortcutID;

    // Press
    private boolean pressed;
    private float pressX;
    private float pressY;

    // Box
    private boolean boxSelecting;
    private float boxMinU;
    private float boxMinV;
    private float boxMaxU;
    private float boxMaxV;
    private int boxRevision;

    // Transform
    private boolean transforming;
    private boolean draggingTransform;
    private int transformAxis;
    private TypedNumberStruct typedNumberStruct;

    // Scratch
    private IntArrayList faces;
    private Vector4 bounds;

    // Internal \\

    @Override
    protected void create() {

        // Transform
        this.typedNumberStruct = new TypedNumberStruct();

        // Scratch
        this.faces = new IntArrayList();
        this.bounds = new Vector4();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.uvEditorViewSystem = get(UVEditorViewSystem.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.shortcutManager = get(ShortcutManager.class);
    }

    @Override
    protected void start() {

        // Shortcuts
        this.subtractSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.U_V_EDITOR_SHORTCUT_SUBTRACT_SELECTION);
        this.toggleSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.U_V_EDITOR_SHORTCUT_TOGGLE_SELECTION);
        this.snapShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.U_V_EDITOR_SHORTCUT_SNAP);
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (characterEditorManager.getActiveMeshDocument() == null) {
            abandon();
            return;
        }

        if (transforming) {
            updateTransform(rawInputHandle, mouseX, mouseY);
            return;
        }

        if (pressed) {
            updatePress(rawInputHandle, mouseX, mouseY);
            return;
        }

        if (uvEditorViewSystem.isPanning()
                || !editorInputSystem.isClicked(CharacterEditorSetting.U_V_EDITOR_BUTTON_SELECT))
            return;

        editorInputSystem.claim(CharacterEditorSetting.U_V_EDITOR_BUTTON_SELECT);

        EditorTool tool = characterEditorManager.getUVTool();

        if (tool == EditorTool.SELECT) {
            this.pressed = true;
            this.pressX = mouseX;
            this.pressY = mouseY;
            return;
        }

        beginTransform(CharacterEditorTransform.forTool(tool), mouseX, mouseY, true);
    }

    private void beginTransform(CharacterEditorTransform transform, float mouseX, float mouseY, boolean dragging) {

        if (transform == null || !characterEditorManager.beginUVTransform(transform, toU(mouseX), toV(mouseY)))
            return;

        this.transforming = true;
        this.draggingTransform = dragging;
        this.transformAxis = EngineSetting.INDEX_NOT_FOUND;
        typedNumberStruct.clear();
        shortcutManager.holdGesture(context.getWindow());
    }

    private void updateTransform(RawInputHandle rawInputHandle, float mouseX, float mouseY) {

        if (editorInputSystem.takeClick(CharacterEditorSetting.U_V_EDITOR_BUTTON_CANCEL)
                || rawInputHandle.isKeyClicked(Keys.ESCAPE)) {
            characterEditorManager.cancelUVTransform();
            endTransform();
            return;
        }

        typedNumberStruct.read(rawInputHandle);
        lockAxis(rawInputHandle);
        characterEditorManager.updateUVTransform(
                toU(mouseX), toV(mouseY), transformAxis, shortcutManager.isHeld(snapShortcutID, context.getWindow()),
                typedNumberStruct);

        if (draggingTransform
                ? rawInputHandle.isButtonHeld(CharacterEditorSetting.U_V_EDITOR_BUTTON_SELECT)
                : !rawInputHandle.isButtonClicked(CharacterEditorSetting.U_V_EDITOR_BUTTON_SELECT)
                        && !rawInputHandle.isKeyClicked(Keys.ENTER)
                        && !rawInputHandle.isKeyClicked(Keys.NUMPAD_ENTER))
            return;

        editorInputSystem.claim(CharacterEditorSetting.U_V_EDITOR_BUTTON_SELECT);
        characterEditorManager.endUVTransform();
        endTransform();
    }

    private void lockAxis(RawInputHandle rawInputHandle) {
        for (int axis = 0; axis < EngineSetting.VECTOR2_COMPONENT_COUNT; axis++)
            if (rawInputHandle.isKeyClicked(CharacterEditorSetting.CHARACTER_VIEW_KEY_AXES[axis]))
                this.transformAxis = transformAxis == axis ? EngineSetting.INDEX_NOT_FOUND : axis;
    }

    private void endTransform() {

        this.transforming = false;
        shortcutManager.releaseGesture(context.getWindow());
    }

    private void updatePress(RawInputHandle rawInputHandle, float mouseX, float mouseY) {

        if (!boxSelecting
                && Math.hypot(
                mouseX - pressX, mouseY - pressY) > CharacterEditorSetting.U_V_EDITOR_BOX_THRESHOLD_PIXELS)
            this.boxSelecting = true;

        if (boxSelecting)
            updateBox(mouseX, mouseY);

        if (rawInputHandle.isButtonHeld(CharacterEditorSetting.U_V_EDITOR_BUTTON_SELECT))
            return;

        CharacterEditorSelection mode = resolveSelection();

        if (boxSelecting)
            characterEditorManager.boxSelectUV(boxMinU, boxMinV, boxMaxU, boxMaxV, mode);
        else
            pick(mouseX, mouseY, mode);

        this.pressed = false;
        this.boxSelecting = false;
        boxRevision++;
    }

    private void updateBox(float mouseX, float mouseY) {

        float pressU = toU(pressX);
        float pressV = toV(pressY);
        float mouseU = toU(mouseX);
        float mouseV = toV(mouseY);

        this.boxMinU = Math.min(pressU, mouseU);
        this.boxMinV = Math.min(pressV, mouseV);
        this.boxMaxU = Math.max(pressU, mouseU);
        this.boxMaxV = Math.max(pressV, mouseV);
        boxRevision++;
    }

    private void pick(float mouseX, float mouseY, CharacterEditorSelection mode) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();
        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        float reach =
                CharacterEditorSetting.U_V_EDITOR_PICK_RADIUS_PIXELS
                * CharacterEditorSetting.U_V_EDITOR_PICK_RADIUS_PIXELS;
        int pickedFace = EngineSetting.INDEX_NOT_FOUND;
        int pickedCorner = 0;

        characterEditorManager.collectUVFaces(faces);

        for (int i = 0; i < faces.size(); i++) {

            int faceIndex = faces.getInt(i);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

                float dx = uvEditorViewSystem.uToScreen(riggedMeshStruct.getFaceU(faceIndex, c)) - mouseX;
                float dy = uvEditorViewSystem.vToScreen(riggedMeshStruct.getFaceV(faceIndex, c)) - mouseY;
                float distance = dx * dx + dy * dy;

                if (distance > reach)
                    continue;

                reach = distance;
                pickedFace = faceIndex;
                pickedCorner = c;
            }
        }

        if (pickedFace != EngineSetting.INDEX_NOT_FOUND)
            characterEditorManager.pickUV(pickedFace, pickedCorner, mode);
        else if (mode == CharacterEditorSelection.ADD)
            characterEditorManager.clearUVSelection();
    }

    private CharacterEditorSelection resolveSelection() {

        if (shortcutManager.isHeld(subtractSelectionShortcutID, context.getWindow()))
            return CharacterEditorSelection.SUBTRACT;

        return shortcutManager.isHeld(toggleSelectionShortcutID, context.getWindow())
                ? CharacterEditorSelection.TOGGLE
                : CharacterEditorSelection.ADD;
    }

    private void abandon() {

        if (transforming) {
            characterEditorManager.cancelUVTransform();
            endTransform();
        }

        this.pressed = false;

        if (boxSelecting) {
            this.boxSelecting = false;
            boxRevision++;
        }
    }

    // Shortcuts \\

    public void act(String key) {

        if (transforming || pressed)
            return;

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        switch (key) {
            case CharacterEditorSetting.UV_KEY_GRAB -> beginTransform(
                    CharacterEditorTransform.GRAB, rawInputHandle.getMouseX(), rawInputHandle.getMouseY(), false);
            case CharacterEditorSetting.UV_KEY_ROTATE -> beginTransform(
                    CharacterEditorTransform.ROTATE, rawInputHandle.getMouseX(), rawInputHandle.getMouseY(), false);
            case CharacterEditorSetting.UV_KEY_SCALE -> beginTransform(
                    CharacterEditorTransform.SCALE, rawInputHandle.getMouseX(), rawInputHandle.getMouseY(), false);
            case CharacterEditorSetting.UV_KEY_FRAME_ALL -> uvEditorViewSystem.fit();
            case CharacterEditorSetting.UV_KEY_FRAME_SELECTED -> frameSelected();
            default -> characterEditorManager.act(key);
        }
    }

    private void frameSelected() {
        if (characterEditorManager.resolveUVBounds(bounds))
            uvEditorViewSystem.frame(bounds.x, bounds.y, bounds.z, bounds.w);
        else
            uvEditorViewSystem.fit();
    }

    // Utility \\

    private float toU(float screenX) {
        return (float) uvEditorViewSystem.screenToU(screenX);
    }

    private float toV(float screenY) {
        return (float) uvEditorViewSystem.screenToV(screenY);
    }

    // Accessible \\

    public boolean isBoxSelecting() {
        return boxSelecting;
    }

    public float getBoxMinU() {
        return boxMinU;
    }

    public float getBoxMinV() {
        return boxMinV;
    }

    public float getBoxMaxU() {
        return boxMaxU;
    }

    public float getBoxMaxV() {
        return boxMaxV;
    }

    public int getBoxRevision() {
        return boxRevision;
    }
}
