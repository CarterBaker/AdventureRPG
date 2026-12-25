package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPartPlacementStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.stamppipeline.stamp.StampHandle;
import editor.bootstrap.stamppipeline.stampmanager.StampManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.util.EditorTool;
import engine.assets.camera.CameraInstance;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

public class CharacterEditorStampSystem extends SystemPackage {

    /*
     * Turns the pointer into a placing tool on the Mesh and Sculpt tabs while a part is chosen in the Stamps tab,
     * whatever tool is in use: the part follows the pointer over the body as the view poses it, the point aimed
     * carried back to the bind pose it joins in, snapping to an open loop whose centre lies near the pointer, green
     * where it can join and red where it cannot, its twin across the body shown with it while mirroring. A click
     * where it is green sets it down; moving the pointer then turns it about the point it joins at, left and right
     * about the view's up and up and down about its side, a second click joins it to the body, and a right click or
     * Escape lifts it again. A root part stands at the rig's root and joins at the first click; fur follows the
     * pointer anywhere on the body, never snapping, and is laid at the first click; and a part aimed at the same
     * part of a body it was cut to fit takes its place at the first click. On a blank model, with no body to aim at,
     * a click starts the body from the root part armed. Once joined the part is put down, and Escape or picking
     * another tool puts it down unplaced, so the tool in use works again. The placement is worked out again only
     * when the pointer, the view, the part, the tool's options, the editor's state (the pose among it) or the body
     * have moved.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private ToolManager toolManager;
    private StampManager stampManager;

    // Placement
    private CharacterPartPlacementStruct characterPartPlacementStruct;
    private CharacterPartPlacementStruct twinCharacterPartPlacementStruct;
    private boolean twinShown;
    private int revision;

    // Aim
    private int aimAttachPoint;
    private int aimFace;
    private Vector3 aimPoint;
    private Vector3 aimNormal;

    // Armed
    private EditorTool armedEditorTool;

    // Set Down
    private boolean setDown;
    private float setDownX;
    private float setDownY;
    private Matrix4 tilt;

    // Built
    private float builtMouseX;
    private float builtMouseY;
    private int builtOptionRevision;
    private int builtStampRevision;
    private int builtDocumentRevision;
    private int builtManagerRevision;
    private boolean builtMirror;
    private Vector3 builtCameraPosition;
    private Vector3 builtCameraDirection;

    // Scratch
    private Vector3 attachScratch;
    private Vector3 sideScratch;
    private Vector2 screenScratch;
    private Matrix4 turnScratch;

    // Internal \\

    @Override
    protected void create() {

        // Placement
        this.characterPartPlacementStruct = new CharacterPartPlacementStruct();
        this.twinCharacterPartPlacementStruct = new CharacterPartPlacementStruct();

        // Aim
        this.aimAttachPoint = EngineSetting.INDEX_NOT_FOUND;
        this.aimFace = EngineSetting.INDEX_NOT_FOUND;
        this.aimPoint = new Vector3();
        this.aimNormal = new Vector3();

        // Set Down
        this.tilt = new Matrix4(1f);

        // Built
        this.builtCameraPosition = new Vector3();
        this.builtCameraDirection = new Vector3();

        // Scratch
        this.attachScratch = new Vector3();
        this.sideScratch = new Vector3();
        this.screenScratch = new Vector2();
        this.turnScratch = new Matrix4();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditorMeshViewSystem = get(CharacterEditorMeshViewSystem.class);
        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.toolManager = get(ToolManager.class);
        this.stampManager = get(StampManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        if (characterEditorManager.isBlankModel()) {
            updateBlank();
            return;
        }

        if (!characterEditorManager.armsStamp() || !characterViewPoseSystem.hasSubject()
                || !characterEditorMeshViewSystem.hasActiveDocument()) {
            lift();
            hide();
            this.armedEditorTool = null;
            return;
        }

        if (armedEditorTool == null)
            this.armedEditorTool = characterEditorManager.getModeTool();

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (setDown) {
            updateSetDown(rawInputHandle);
            return;
        }

        if (armedEditorTool != characterEditorManager.getModeTool()
                || editorInputSystem.isPointerActive() && rawInputHandle.isKeyClicked(Keys.ESCAPE)) {
            hide();
            characterEditorManager.showPlacementMessage(null);
            characterEditorManager.disarmStamp();
            return;
        }

        if (!characterEditorManager.placesStamp()) {
            hide();
            characterEditorManager.showPlacementMessage(CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_BODY_ONLY);
            return;
        }

        if (!editorInputSystem.isPointerOver() || viewCameraSystem.isDragging()) {
            hide();
            return;
        }

        refresh(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());

        if (editorInputSystem.isPointerActive()
                && editorInputSystem.isClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT))
            press(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
    }

    private void updateBlank() {

        lift();
        hide();

        if (characterEditorManager.armsStamp() && editorInputSystem.isPointerActive()
                && editorInputSystem.isClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
            characterEditorManager.startModelBody();
        }
    }

    private void press(float mouseX, float mouseY) {

        if (!characterPartPlacementStruct.isValid() || twinShown && !twinCharacterPartPlacementStruct.isValid())
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);

        if (characterPartPlacementStruct.joinsAtOnce()) {
            join();
            return;
        }

        this.setDown = true;
        this.setDownX = mouseX;
        this.setDownY = mouseY;
        tilt.set(1f);
    }

    private void updateSetDown(RawInputHandle rawInputHandle) {

        if (rawInputHandle.isKeyClicked(Keys.ESCAPE)
                || rawInputHandle.isButtonClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL)) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL);
            lift();
            return;
        }

        if (editorInputSystem.isClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
            join();
            lift();
            return;
        }

        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (!hasMoved(mouseX, mouseY))
            return;

        resolveTilt(mouseX - setDownX, mouseY - setDownY);
        resolve(mouseX, mouseY);
    }

    private void resolveTilt(float travelX, float travelY) {

        CameraInstance cameraInstance = context.getWindow().getActiveCamera();
        Vector3 up = cameraInstance.getUp();
        Vector3 direction = cameraInstance.getDirection();
        float perPixel = (float) Math.toRadians(CharacterEditorSetting.CHARACTER_STAMP_TURN_DEGREES_PER_PIXEL);

        sideScratch.set(
                direction.y * up.z - direction.z * up.y,
                direction.z * up.x - direction.x * up.z,
                direction.x * up.y - direction.y * up.x);

        if (sideScratch.length() > CharacterEditorSetting.CHARACTER_VIEW_RAY_EPSILON)
            sideScratch.normalize();

        attachScratch.set(up).normalize();
        CharacterPoseUtility.toAxisRotation(attachScratch, travelX * perPixel, tilt);
        CharacterPoseUtility.toAxisRotation(sideScratch, -travelY * perPixel, turnScratch);
        tilt.multiply(turnScratch);
    }

    private void join() {
        characterEditorManager.placeStamp(
                characterPartPlacementStruct, twinShown ? twinCharacterPartPlacementStruct : null);
    }

    private void lift() {

        if (!setDown)
            return;

        this.setDown = false;
        tilt.set(1f);
        this.builtMouseX = Float.NaN;
    }

    private void hide() {

        if (!characterPartPlacementStruct.isShown() && !twinShown)
            return;

        characterPartPlacementStruct.clear();
        this.twinShown = false;
        this.builtMouseX = Float.NaN;
        revision++;
    }

    // Aim \\

    private void refresh(float mouseX, float mouseY) {

        if (!hasMoved(mouseX, mouseY))
            return;

        StampHandle stampHandle = characterEditorManager.getActiveStamp();

        this.aimAttachPoint = stampHandle.hasFur()
                ? EngineSetting.INDEX_NOT_FOUND
                : findSnappedLoop(mouseX, mouseY);
        this.aimFace = aimAttachPoint == EngineSetting.INDEX_NOT_FOUND
                ? characterEditorMeshViewSystem.pickSurface(mouseX, mouseY, aimPoint, aimNormal)
                : EngineSetting.INDEX_NOT_FOUND;

        if (aimFace != EngineSetting.INDEX_NOT_FOUND)
            characterEditorMeshViewSystem.toBindSurface(aimFace, aimPoint, aimNormal);

        resolve(mouseX, mouseY);
    }

    private int findSnappedLoop(float mouseX, float mouseY) {

        float reach = CharacterEditorSetting.CHARACTER_STAMP_LOOP_SNAP_PIXELS;
        float nearest = reach * reach;
        int snapped = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < characterEditorManager.getAttachPointCount(); i++) {

            if (!characterEditorManager.isLoopAttachPoint(i))
                continue;

            characterEditorManager.getAttachPoint(
                    i, characterEditorMeshViewSystem.getSkinningMatrices(), attachScratch);

            if (!characterEditorMeshViewSystem.project(
                    attachScratch.x, attachScratch.y, attachScratch.z, screenScratch))
                continue;

            float dx = screenScratch.x - mouseX;
            float dy = screenScratch.y - mouseY;
            float distance = dx * dx + dy * dy;

            if (distance <= nearest) {
                nearest = distance;
                snapped = i;
            }
        }

        return snapped;
    }

    private void resolve(float mouseX, float mouseY) {

        StampHandle stampHandle = characterEditorManager.getActiveStamp();

        hold(mouseX, mouseY);
        revision++;

        if ((stampHandle.hasPlug() || stampHandle.hasFur()) && aimAttachPoint == EngineSetting.INDEX_NOT_FOUND
                && aimFace == EngineSetting.INDEX_NOT_FOUND) {
            characterPartPlacementStruct.clear();
            this.twinShown = false;
            return;
        }

        Matrix4[] skinningMatrices = characterEditorMeshViewSystem.getSkinningMatrices();

        characterEditorManager.resolvePlacement(
                aimAttachPoint, aimFace, aimPoint, aimNormal, tilt, skinningMatrices, characterPartPlacementStruct);
        this.twinShown = characterEditorManager.placesTwin(characterPartPlacementStruct);

        if (twinShown)
            characterEditorManager.resolvePlacementTwin(
            characterPartPlacementStruct, skinningMatrices, twinCharacterPartPlacementStruct);

        if (characterPartPlacementStruct.isRoot())
            characterEditorManager.showPlacementMessage(CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_ROOT);
        else if (characterPartPlacementStruct.getRefusal() != null || !twinShown)
            characterEditorManager.showPlacementMessage(characterPartPlacementStruct.getRefusal());
        else
            characterEditorManager.showPlacementMessage(twinCharacterPartPlacementStruct.getRefusal());
    }

    // Built \\

    private boolean hasMoved(float mouseX, float mouseY) {

        CameraInstance cameraInstance = context.getWindow().getActiveCamera();
        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorMeshViewSystem.getActiveDocument();

        return mouseX != builtMouseX
                || mouseY != builtMouseY
                || toolManager.getOptionRevision() != builtOptionRevision
                || stampManager.getRevision() != builtStampRevision
                || characterMeshDocumentInstance.getRevision() != builtDocumentRevision
                || characterEditorManager.getRevision() != builtManagerRevision
                || characterEditorManager.isMirror() != builtMirror
                || !cameraInstance.getPosition().equals(builtCameraPosition)
                || !cameraInstance.getDirection().equals(builtCameraDirection);
    }

    private void hold(float mouseX, float mouseY) {

        CameraInstance cameraInstance = context.getWindow().getActiveCamera();

        this.builtMouseX = mouseX;
        this.builtMouseY = mouseY;
        this.builtOptionRevision = toolManager.getOptionRevision();
        this.builtStampRevision = stampManager.getRevision();
        this.builtDocumentRevision = characterEditorMeshViewSystem.getActiveDocument().getRevision();
        this.builtManagerRevision = characterEditorManager.getRevision();
        this.builtMirror = characterEditorManager.isMirror();
        builtCameraPosition.set(cameraInstance.getPosition());
        builtCameraDirection.set(cameraInstance.getDirection());
    }

    // Accessible \\

    public CharacterPartPlacementStruct getPlacement() {
        return characterPartPlacementStruct;
    }

    public CharacterPartPlacementStruct getTwin() {
        return twinShown ? twinCharacterPartPlacementStruct : null;
    }

    public int getRevision() {
        return revision;
    }
}
