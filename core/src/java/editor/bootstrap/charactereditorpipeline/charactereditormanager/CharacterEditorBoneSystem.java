package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigBoneStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.util.CharacterBonePickUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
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

public class CharacterEditorBoneSystem extends SystemPackage {

    /*
     * Turns this tab's pointer into bone work on the mesh and weights layers
     * while the tool in use is Pick or Pose. Pick picks the bone whose joint
     * is clicked, or, on the mesh away from every joint, the bone weighing
     * most on the vertex clicked, so the weight tools act on it. Pose picks
     * the bone whose joint is pressed and turns it about the joint as the
     * pointer circles it on screen (the character's own bones; a part's own
     * rig is posed by the character's and its springs, never by hand), about the line of sight, everything it
     * carries following in the edit pose, and its twin across the body the
     * mirrored way while mirroring; Ctrl snaps the turn. Letting go keeps the
     * turn, a right click or Escape puts the bone back. Turns are written
     * only on frames the pointer moves.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;
    private CharacterEditorModeSystem characterEditorModeSystem;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private ShortcutManager shortcutManager;

    // Shortcuts
    private int snapShortcutID;

    // Drag
    private int dragBone;
    private Vector3 startTurn;
    private Matrix4 startWorld;
    private Matrix4 startWorldInverse;
    private Vector2 jointScreen;
    private float startMouseX;
    private float startMouseY;
    private float lastMouseX;
    private float lastMouseY;

    // Scratch
    private FloatArrayList pickScreen;
    private BooleanArrayList pickable;
    private IntArrayList pickParents;
    private Vector3 jointScratch;
    private Vector2 screenScratch;
    private Vector3 axis;
    private Vector3 turnScratch;
    private Matrix4 turn;
    private Matrix4 rotated;

    // Internal \\

    @Override
    protected void create() {

        // Drag
        this.dragBone = EngineSetting.INDEX_NOT_FOUND;
        this.startTurn = new Vector3();
        this.startWorld = new Matrix4();
        this.startWorldInverse = new Matrix4();
        this.jointScreen = new Vector2();

        // Scratch
        this.pickScreen = new FloatArrayList();
        this.pickable = new BooleanArrayList();
        this.pickParents = new IntArrayList();
        this.jointScratch = new Vector3();
        this.screenScratch = new Vector2();
        this.axis = new Vector3();
        this.turnScratch = new Vector3();
        this.turn = new Matrix4();
        this.rotated = new Matrix4();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditorMeshViewSystem = get(CharacterEditorMeshViewSystem.class);
        this.characterEditorModeSystem = get(CharacterEditorModeSystem.class);
        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.shortcutManager = get(ShortcutManager.class);
    }

    @Override
    protected void start() {
        this.snapShortcutID = shortcutManager.getShortcutIDFromShortcutName(CharacterEditorSetting.SHORTCUT_SNAP);
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (!characterEditorManager.isBoneTool() || !characterViewPoseSystem.hasSubject()
                || !characterEditorMeshViewSystem.hasActiveDocument()) {
            this.dragBone = EngineSetting.INDEX_NOT_FOUND;
            return;
        }

        if (dragBone != EngineSetting.INDEX_NOT_FOUND) {
            updateDrag(rawInputHandle);
            return;
        }

        if (!editorInputSystem.isPointerActive() || viewCameraSystem.isDragging())
            return;

        if (editorInputSystem.isClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT))
            press(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
    }

    // Press \\

    private void press(float mouseX, float mouseY) {

        boolean posing = characterEditorManager.isPoseTool();
        int picked = pickJoint(mouseX, mouseY);

        if (picked == EngineSetting.INDEX_NOT_FOUND && !posing)
            picked = pickVertexBone(mouseX, mouseY);

        if (picked == EngineSetting.INDEX_NOT_FOUND)
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        characterEditorManager.pickBone(picked);

        if (posing && picked < characterViewPoseSystem.getAnimationStateHandle().getRigHandle().getBoneCount())
            startDrag(picked, mouseX, mouseY);
    }

    private int pickJoint(float mouseX, float mouseY) {

        RigHandle rigHandle = characterEditorManager.getBoneRig();
        int boneCount = rigHandle.getBoneCount();

        CharacterBonePickUtility.reset(pickScreen, pickable, pickParents, boneCount);

        for (int i = 0; i < boneCount; i++) {

            RigBoneStruct rigBoneStruct = rigHandle.getBone(i);

            pickParents.set(i, rigBoneStruct.isRoot() ? EngineSetting.INDEX_NOT_FOUND : rigBoneStruct.getParentIndex());
            TransformUtility.getTranslation(characterViewPoseSystem.getWorldMatrix(rigHandle, i), jointScratch);

            if (!characterEditorMeshViewSystem.project(jointScratch.x, jointScratch.y, jointScratch.z, screenScratch))
                continue;

            pickScreen.set(i * EngineSetting.VECTOR2_COMPONENT_COUNT, screenScratch.x);
            pickScreen.set(i * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_Y, screenScratch.y);
            pickable.set(i, characterEditorManager.isBoneShown(characterEditorModeSystem.getRegion(), rigHandle, i));
        }

        return CharacterBonePickUtility.pick(pickScreen, pickable, pickParents, mouseX, mouseY);
    }

    private int pickVertexBone(float mouseX, float mouseY) {

        int vertexIndex = characterEditorMeshViewSystem.pickVertex(
                mouseX, mouseY, CharacterEditorSetting.CHARACTER_VIEW_PICK_RADIUS_PIXELS);

        if (vertexIndex == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        RiggedMeshStruct riggedMeshStruct = characterEditorMeshViewSystem.getActiveDocument().getMesh();
        int heaviest = EngineSetting.INDEX_NOT_FOUND;
        float most = 0f;

        for (int i = 0; i < riggedMeshStruct.getInfluenceCount(vertexIndex); i++)
            if (riggedMeshStruct.getInfluenceWeight(vertexIndex, i) > most) {
                most = riggedMeshStruct.getInfluenceWeight(vertexIndex, i);
                heaviest = riggedMeshStruct.getInfluenceBone(vertexIndex, i);
            }

        return heaviest;
    }

    // Drag \\

    private void startDrag(int boneIndex, float mouseX, float mouseY) {

        Matrix4 world = characterViewPoseSystem.getAnimationStateHandle().getWorldMatrix(boneIndex);

        TransformUtility.getTranslation(world, jointScratch);

        if (!characterEditorMeshViewSystem.project(jointScratch.x, jointScratch.y, jointScratch.z, jointScreen))
            jointScreen.set(mouseX, mouseY);

        CharacterPoseUtility.extractRotation(world, startWorld);
        startWorldInverse.set(startWorld).inverse();
        startTurn.set(characterEditorManager.getEditPoseTurn(boneIndex));

        this.dragBone = boneIndex;
        this.startMouseX = mouseX;
        this.startMouseY = mouseY;
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
    }

    private void updateDrag(RawInputHandle rawInputHandle) {

        if (rawInputHandle.isKeyClicked(Keys.ESCAPE)
                || rawInputHandle.isButtonClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL)) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL);
            characterEditorManager.setEditPoseTurn(dragBone, startTurn);
            this.dragBone = EngineSetting.INDEX_NOT_FOUND;
            return;
        }

        if (!rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {
            this.dragBone = EngineSetting.INDEX_NOT_FOUND;
            return;
        }

        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (mouseX == lastMouseX && mouseY == lastMouseY)
            return;

        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        applyTurn(mouseX, mouseY, shortcutManager.isHeld(snapShortcutID, context.getWindow()));
    }

    private void applyTurn(float mouseX, float mouseY, boolean snap) {

        float angle = (float) (Math.atan2(mouseY - jointScreen.y, mouseX - jointScreen.x)
                - Math.atan2(startMouseY - jointScreen.y, startMouseX - jointScreen.x));
        Vector3 view = context.getWindow().getActiveCamera().getDirection();

        if (snap)
            angle =
            (float) Math.toRadians(
            Math.round(Math.toDegrees(angle) / CharacterEditorSetting.CHARACTER_VIEW_SNAP_DEGREES)
                    * CharacterEditorSetting.CHARACTER_VIEW_SNAP_DEGREES);

        axis.set(-view.x, -view.y, -view.z).normalize();
        CharacterPoseUtility.toAxisRotation(axis, angle, turn);
        CharacterPoseUtility.toRotation(startTurn, rotated);
        rotated.multiply(startWorldInverse).multiply(turn).multiply(startWorld);
        CharacterPoseUtility.toEuler(rotated, startTurn, turnScratch);
        characterEditorManager.setEditPoseTurn(dragBone, turnScratch);
    }
}
