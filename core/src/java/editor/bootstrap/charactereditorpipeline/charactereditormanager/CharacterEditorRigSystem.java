package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorTransform;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterGizmoSource;
import editor.bootstrap.charactereditorpipeline.util.CharacterBonePickUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.tool.TypedNumberStruct;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.util.EditorTool;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class CharacterEditorRigSystem extends SystemPackage implements CharacterGizmoSource {

    /*
     * Turns this tab's pointer into rig edits while the Rig mode is open,
     * by the rig tool in use. A click on a joint picks its bone with every
     * tool; Move then drags the joint across the plane facing the camera,
     * its children following, Rotate turns the bone's bind rotation about
     * the line of sight by how far the pointer turns about the joint, its
     * twin turned the mirrored way while mirroring, Scale grows or shrinks
     * the bone's size by how
     * far the pointer travels from the joint, Place stands a new child of
     * the selected bone where it clicks, level with that bone's joint,
     * Erase removes the bone clicked, and Collider gives the bone clicked a
     * collider, or takes its first off while Ctrl (EraseCollider) is held,
     * through the Tools tab's own collider actions. A press on a handle of the transform
     * gizmo (CharacterGizmoSystem) drags the selected bone held to that
     * axis: Move along it, Rotate about it, Scale its size along it. A press
     * that does none of these is left to the view camera. The same three
     * edits also start from a key, following the pointer with no button held
     * until a click or Enter, and so does an extruded bone, which starts at
     * its parent's joint; X, Y and Z hold either kind to an axis and a typed
     * number sets it exactly. A gesture is one undo step: letting go or
     * confirming keeps it, a right click or Escape puts the rig back, and
     * Ctrl snaps it. Edits are written only when what they follow changed. A bind edit never
     * moves the mesh: the skin stays where it is, as a rig tool keeps it.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;
    private CharacterEditorModeSystem characterEditorModeSystem;
    private CharacterGizmoSystem characterGizmoSystem;
    private ShortcutManager shortcutManager;

    // Shortcuts
    private int snapShortcutID;
    private int eraseColliderShortcutID;

    // Drag
    private CharacterEditorTransform dragTransform;
    private boolean dragHeld;
    private boolean dragStale;
    private int dragAxis;
    private Vector3 dragAxisVector;
    private Vector3 joint;
    private Vector2 jointScreen;
    private Vector3 startHit;
    private float startDistance;
    private float startMouseX;
    private float startMouseY;
    private float lastMouseX;
    private float lastMouseY;
    private float lastTypedValue;
    private TypedNumberStruct typedNumberStruct;

    // Scratch
    private FloatArrayList pickScreen;
    private BooleanArrayList pickable;
    private IntArrayList pickParents;
    private Vector2 screenScratch;
    private Vector3 rayOrigin;
    private Vector3 rayDirection;
    private Vector3 hitScratch;
    private Vector3 axisScratch;
    private Matrix4 turnScratch;

    // Internal \\

    @Override
    protected void create() {

        // Drag
        this.dragAxis = EngineSetting.INDEX_NOT_FOUND;
        this.dragAxisVector = new Vector3();
        this.joint = new Vector3();
        this.jointScreen = new Vector2();
        this.startHit = new Vector3();
        this.typedNumberStruct = new TypedNumberStruct();

        // Scratch
        this.pickScreen = new FloatArrayList();
        this.pickable = new BooleanArrayList();
        this.pickParents = new IntArrayList();
        this.screenScratch = new Vector2();
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();
        this.hitScratch = new Vector3();
        this.axisScratch = new Vector3();
        this.turnScratch = new Matrix4();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditorMeshViewSystem = get(CharacterEditorMeshViewSystem.class);
        this.characterEditorModeSystem = get(CharacterEditorModeSystem.class);
        this.characterGizmoSystem = get(CharacterGizmoSystem.class);
        this.shortcutManager = get(ShortcutManager.class);
    }

    @Override
    protected void awake() {
        characterGizmoSystem.addSource(this);
    }

    @Override
    protected void start() {

        this.snapShortcutID = shortcutManager.getShortcutIDFromShortcutName(CharacterEditorSetting.SHORTCUT_SNAP);
        this.eraseColliderShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_ERASE_COLLIDER);
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (!characterEditorModeSystem.isWorkedIn() || characterEditorManager.getMode() != CharacterEditorMode.RIG
                || characterEditorManager.getRigBoneCount() == 0) {
            abandon();
            return;
        }

        CharacterEditorTransform requested = characterEditorManager.takeTransformRequest();

        if (dragTransform != null) {
            updateDrag(rawInputHandle);
            return;
        }

        if (requested != null) {
            startDrag(
                    requested, EngineSetting.INDEX_NOT_FOUND, false,
                    rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
            return;
        }

        if (!editorInputSystem.isPointerActive() || viewCameraSystem.isDragging())
            return;

        if (editorInputSystem.isClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT))
            press(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
    }

    private void abandon() {

        if (dragTransform == null)
            return;

        characterEditorManager.endRigGesture();
        endDrag();
    }

    // Actions \\

    public void act(String key) {
        if (characterEditorManager.getMode() == CharacterEditorMode.RIG && dragTransform == null
                && editorInputSystem.isPointerActive() && !viewCameraSystem.isDragging())
            characterEditorManager.act(key);
    }

    // Press \\

    private void press(float mouseX, float mouseY) {

        EditorTool tool = characterEditorManager.getRigTool();
        int gizmoAxis = characterGizmoSystem.getHoveredAxis();

        if (gizmoAxis != EngineSetting.INDEX_NOT_FOUND && getGizmoTransform() != null) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
            startDrag(getGizmoTransform(), gizmoAxis, true, mouseX, mouseY);
            return;
        }

        int picked = pickJoint(mouseX, mouseY);

        if (picked == EngineSetting.INDEX_NOT_FOUND) {

            if (tool == EditorTool.PLACE)
                placeBone(mouseX, mouseY);

            return;
        }

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);

        if (tool == EditorTool.ERASE) {
            characterEditorManager.removeRigBone(picked);
            return;
        }

        characterEditorManager.selectRigBone(picked);

        if (tool == EditorTool.COLLIDER) {
            characterEditorManager.act(shortcutManager.isHeld(eraseColliderShortcutID, context.getWindow())
                    ? CharacterEditorSetting.CHARACTER_RIG_KEY_COLLIDER_REMOVE
                    : CharacterEditorSetting.CHARACTER_RIG_KEY_COLLIDER_ADD);
            return;
        }

        if (CharacterEditorTransform.forTool(tool) != null)
            startDrag(
                    CharacterEditorTransform.forTool(tool), EngineSetting.INDEX_NOT_FOUND, true, mouseX, mouseY);
    }

    private int pickJoint(float mouseX, float mouseY) {

        int boneCount = characterEditorManager.getRigBoneCount();

        CharacterBonePickUtility.reset(pickScreen, pickable, pickParents, boneCount);

        for (int i = 0; i < boneCount; i++) {

            pickParents.set(i, characterEditorManager.getRigBoneParent(i));
            TransformUtility.getTranslation(characterEditorManager.getRigBoneWorldMatrix(i), joint);

            if (!characterEditorMeshViewSystem.project(joint.x, joint.y, joint.z, screenScratch))
                continue;

            pickScreen.set(i * EngineSetting.VECTOR2_COMPONENT_COUNT, screenScratch.x);
            pickScreen.set(i * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_Y, screenScratch.y);
            pickable.set(i, characterEditorManager.isRigBoneInRegion(characterEditorModeSystem.getRegion(), i));
        }

        return CharacterBonePickUtility.pick(pickScreen, pickable, pickParents, mouseX, mouseY);
    }

    private void placeBone(float mouseX, float mouseY) {

        int selected = characterEditorManager.getSelectedRigBoneIndex();

        if (selected == EngineSetting.INDEX_NOT_FOUND)
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        TransformUtility.getTranslation(characterEditorManager.getRigBoneWorldMatrix(selected), joint);
        resolveHit(mouseX, mouseY, hitScratch);
        characterEditorManager.addRigBone(hitScratch);
    }

    // Drag \\

    private void startDrag(
            CharacterEditorTransform characterEditorTransform,
            int axis,
            boolean held,
            float mouseX,
            float mouseY) {

        if (!characterEditorManager.beginRigGesture())
            return;

        int selected = characterEditorManager.getSelectedRigBoneIndex();

        TransformUtility.getTranslation(characterEditorManager.getRigBoneWorldMatrix(selected), joint);

        if (!characterEditorMeshViewSystem.project(joint.x, joint.y, joint.z, jointScreen))
            jointScreen.set(mouseX, mouseY);

        resolveHit(mouseX, mouseY, startHit);

        this.dragTransform = characterEditorTransform;
        this.dragHeld = held;
        typedNumberStruct.clear();
        shortcutManager.holdGesture(context.getWindow());
        holdAxis(axis);
        this.startDistance = Math.max(
                CharacterEditorSetting.CHARACTER_VIEW_SCALE_MIN_PIXELS,
                (float) Math.hypot(mouseX - jointScreen.x, mouseY - jointScreen.y));
        this.startMouseX = mouseX;
        this.startMouseY = mouseY;
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
    }

    private void updateDrag(RawInputHandle rawInputHandle) {

        if (rawInputHandle.isKeyClicked(Keys.ESCAPE)
                || rawInputHandle.isButtonClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL)) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL);
            characterEditorManager.cancelRigGesture();
            endDrag();
            return;
        }

        if (dragHeld
                ? !rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)
                : rawInputHandle.isButtonClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)
                || rawInputHandle.isKeyClicked(Keys.ENTER)
                || rawInputHandle.isKeyClicked(Keys.NUMPAD_ENTER)) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
            characterEditorManager.endRigGesture();
            endDrag();
            return;
        }

        typedNumberStruct.read(rawInputHandle);
        lockAxis(rawInputHandle);

        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (!dragStale && mouseX == lastMouseX && mouseY == lastMouseY
                && typedNumberStruct.getValue() == lastTypedValue)
            return;

        this.dragStale = false;
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        this.lastTypedValue = typedNumberStruct.getValue();

        boolean snap = shortcutManager.isHeld(snapShortcutID, context.getWindow());

        switch (dragTransform) {
            case GRAB -> applyMove(mouseX, mouseY, snap);
            case ROTATE -> applyRotate(mouseX, mouseY, snap);
            default -> applyScale(mouseX, mouseY, snap);
        }
    }

    private void endDrag() {

        this.dragTransform = null;
        shortcutManager.releaseGesture(context.getWindow());
    }

    private void lockAxis(RawInputHandle rawInputHandle) {

        for (int axis = 0; axis < CharacterEditorSetting.CHARACTER_VIEW_KEY_AXES.length; axis++)
            if (rawInputHandle.isKeyClicked(CharacterEditorSetting.CHARACTER_VIEW_KEY_AXES[axis]))
                holdAxis(dragAxis == axis ? EngineSetting.INDEX_NOT_FOUND : axis);

        if (dragTransform == CharacterEditorTransform.GRAB && typedNumberStruct.hasValue()
                && dragAxis == EngineSetting.INDEX_NOT_FOUND)
            holdAxis(EngineSetting.AXIS_X);
    }

    private void holdAxis(int axis) {

        this.dragAxis = axis;
        this.dragStale = true;
        dragAxisVector.set(
                axis == EngineSetting.AXIS_X ? 1f : 0f,
                axis == EngineSetting.AXIS_Y ? 1f : 0f,
                axis == EngineSetting.AXIS_Z ? 1f : 0f);
    }

    private void applyMove(float mouseX, float mouseY, boolean snap) {

        resolveHit(mouseX, mouseY, hitScratch);
        hitScratch.subtract(startHit);

        if (dragAxis != EngineSetting.INDEX_NOT_FOUND) {

            float along = hitScratch.x * dragAxisVector.x + hitScratch.y * dragAxisVector.y
                    + hitScratch.z * dragAxisVector.z;

            if (typedNumberStruct.hasValue())
                along = typedNumberStruct.getValue();

            hitScratch.set(dragAxisVector.x * along, dragAxisVector.y * along, dragAxisVector.z * along);
        }

        if (!typedNumberStruct.hasValue())
            hitScratch.set(
                    snapValue(hitScratch.x, snap), snapValue(hitScratch.y, snap), snapValue(hitScratch.z, snap));

        characterEditorManager.moveRigJoint(hitScratch);
        showAmount(hitScratch.length(), CharacterEditorSetting.CHARACTER_VIEW_UNIT_METERS);
    }

    private void applyRotate(float mouseX, float mouseY, boolean snap) {

        float angle = (float) (Math.atan2(mouseY - jointScreen.y, mouseX - jointScreen.x)
                - Math.atan2(startMouseY - jointScreen.y, startMouseX - jointScreen.x));
        Vector3 view = context.getWindow().getActiveCamera().getDirection();

        if (snap)
            angle =
            (float) Math.toRadians(
            Math.round(Math.toDegrees(angle) / CharacterEditorSetting.CHARACTER_VIEW_SNAP_DEGREES)
                    * CharacterEditorSetting.CHARACTER_VIEW_SNAP_DEGREES);

        if (typedNumberStruct.hasValue())
            angle = (float) Math.toRadians(typedNumberStruct.getValue());

        showAmount((float) Math.toDegrees(angle), CharacterEditorSetting.CHARACTER_VIEW_UNIT_DEGREES);

        if (dragAxis == EngineSetting.INDEX_NOT_FOUND)
            axisScratch.set(-view.x, -view.y, -view.z).normalize();
        else {
            axisScratch.set(dragAxisVector);

            if (!typedNumberStruct.hasValue()
                    && axisScratch.x * view.x + axisScratch.y * view.y + axisScratch.z * view.z > 0f)
                angle = -angle;
        }

        CharacterPoseUtility.toAxisRotation(axisScratch, angle, turnScratch);
        characterEditorManager.rotateRigBone(turnScratch);
    }

    private void applyScale(float mouseX, float mouseY, boolean snap) {

        float factor = (float) Math.hypot(mouseX - jointScreen.x, mouseY - jointScreen.y) / startDistance;

        if (snap)
            factor = Math.round(factor / CharacterEditorSetting.CHARACTER_VIEW_SNAP_SCALE)
                    * CharacterEditorSetting.CHARACTER_VIEW_SNAP_SCALE;

        if (typedNumberStruct.hasValue())
            factor = typedNumberStruct.getValue();

        showAmount(factor, CharacterEditorSetting.CHARACTER_VIEW_UNIT_TIMES);
        characterEditorManager.scaleRigBone(
                dragAxis == EngineSetting.INDEX_NOT_FOUND || dragAxis == EngineSetting.AXIS_X ? factor : 1f,
                dragAxis == EngineSetting.INDEX_NOT_FOUND || dragAxis == EngineSetting.AXIS_Y ? factor : 1f,
                dragAxis == EngineSetting.INDEX_NOT_FOUND || dragAxis == EngineSetting.AXIS_Z ? factor : 1f);
    }

    private void showAmount(float amount, String unit) {
        characterEditorManager.showTransformAmount(dragTransform, dragAxis, amount, unit);
    }

    // Gizmo \\

    @Override
    public CharacterEditorTransform getGizmoTransform() {
        return characterEditorManager.getMode() == CharacterEditorMode.RIG && dragTransform == null
                && characterEditorManager.getSelectedRigBoneIndex() != EngineSetting.INDEX_NOT_FOUND
                ? CharacterEditorTransform.forTool(characterEditorManager.getRigTool())
                : null;
    }

    @Override
    public boolean resolveGizmoPivot(Vector3 out) {
        TransformUtility.getTranslation(
                characterEditorManager.getRigBoneWorldMatrix(characterEditorManager.getSelectedRigBoneIndex()), out);
        return true;
    }

    // Utility \\

    private void resolveHit(float mouseX, float mouseY, Vector3 out) {

        characterEditorMeshViewSystem.resolveRay(mouseX, mouseY, rayOrigin, rayDirection);
        CharacterPoseUtility.resolvePlaneHit(
                rayOrigin,
                rayDirection,
                joint,
                context.getWindow().getActiveCamera().getDirection(),
                out);
    }

    private float snapValue(float value, boolean snap) {

        float step = characterEditorManager.getSnapStep();

        if (!snap || step <= 0f)
            return value;

        return Math.round(value / step) * step;
    }

    // Accessible \\

    public boolean hasDragAxis() {
        return dragTransform != null && dragAxis != EngineSetting.INDEX_NOT_FOUND;
    }

    public Vector3 getJoint() {
        return joint;
    }

    public Vector3 getDragAxisVector() {
        return dragAxisVector;
    }

    public int getDragAxis() {
        return dragAxis;
    }
}
