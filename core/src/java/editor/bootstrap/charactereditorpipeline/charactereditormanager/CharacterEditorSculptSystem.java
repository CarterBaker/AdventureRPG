package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.brushpipeline.util.BrushUtility;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorElement;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSelection;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorTransform;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterGizmoSource;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterStampStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.tool.TypedNumberStruct;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class CharacterEditorSculptSystem extends SystemPackage implements CharacterGizmoSource {

    /*
     * Turns this tab's pointer and keys into mesh edits while a mesh mode
     * is open. A press works the mesh only where it lands on it; a press
     * beside it is left to the view camera, a click there still clearing
     * the selection. Every select gesture joins the selection, as Blender's
     * circle select does, and Ctrl takes away: the Select tool sweeps the
     * brush, a stroke selecting each vertex under it as much as the tip
     * covers it, a press where the brush covers nothing still boxes with a
     * modifier held, and a click picks the vertex nearest it within
     * Blender's select distance (Shift toggling it) or, on nothing with no
     * modifier, clears the selection; in Mesh
     * mode the Move, Rotate and Scale tools drag the selection from a
     * vertex instead, picking it first when it is not selected, or along one
     * axis from a handle of the transform gizmo (CharacterGizmoSystem),
     * letting go to confirm, each vertex carried as far as it is selected,
     * the gizmo standing only while the Tools panel's Gizmo is on; in Sculpt
     * mode every tool strokes the surface the brush covers, Ctrl inverting
     * the stroke, and in Weights mode the Brush, Erase and Smooth tools
     * stroke the weights. Each stamp of a stroke is placed on the mesh at
     * the depth of the vertex nearest the brush's centre, which gives the
     * brush its radius there and the distance the pointer carried it since
     * the last stamp; the frame's stamps are shown together once they are
     * all laid. A transform asked for — by its Tools panel action or
     * its shortcut, G, R or S — holds the selection to the pointer: X, Y
     * and Z lock it to an axis (as they lock a drag from a vertex or a
     * handle), the window's other shortcuts waiting until it ends, Ctrl
     * snaps it, the wheel and Page Up and
     * Page Down grow and shrink the proportional radius while proportional
     * editing is on (the wheel claimed from the camera), a click or Enter
     * confirms and a right click or Escape puts it back, each click claimed
     * from the camera. The tab's shortcuts run here only with the pointer over the
     * view and nothing under way, each the action of the same key, so a key
     * and its button do exactly the same thing; the modifiers a selection
     * and a transform read are held shortcuts too.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorModeSystem characterEditorModeSystem;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;
    private CharacterGizmoSystem characterGizmoSystem;
    private ShortcutManager shortcutManager;
    private BrushManager brushManager;

    // Shortcuts
    private int toggleSelectionShortcutID;
    private int subtractSelectionShortcutID;
    private int loopSelectionShortcutID;
    private int snapShortcutID;
    private int invertStrokeShortcutID;
    private int smoothStrokeShortcutID;

    // Selection
    private boolean sweeping;
    private CharacterEditorSelection sweepSelection;
    private boolean pressed;
    private boolean pressClaimed;
    private boolean boxSelecting;
    private float pressX;
    private float pressY;

    // Stroke
    private boolean stroking;
    private boolean grabbing;
    private float strokeX;
    private float strokeY;
    private float stampX;
    private float stampY;
    private CharacterStampStruct characterStampStruct;
    private Vector3 stampDepth;

    // Transform
    private CharacterEditorTransform transform;
    private boolean draggingTransform;
    private int transformAxis;
    private boolean customAxis;
    private Vector3 axisVector;
    private Vector3 pivot;
    private Vector2 pivotScreen;
    private Vector3 startHit;
    private float startMouseX;
    private float startMouseY;
    private float startAxisParameter;
    private Vector2 slideGuide;
    private TypedNumberStruct typedNumberStruct;

    // Scratch
    private IntArrayList hits;
    private FloatArrayList strengths;
    private Vector3 rayOrigin;
    private Vector3 rayDirection;
    private Vector3 vectorScratch;
    private Vector3 hitScratch;
    private Vector2 screenScratch;

    // Internal \\

    @Override
    protected void create() {

        // Stroke
        this.characterStampStruct = new CharacterStampStruct();
        this.stampDepth = new Vector3();

        // Transform
        this.transformAxis = EngineSetting.INDEX_NOT_FOUND;
        this.axisVector = new Vector3();
        this.pivot = new Vector3();
        this.pivotScreen = new Vector2();
        this.startHit = new Vector3();
        this.slideGuide = new Vector2();
        this.typedNumberStruct = new TypedNumberStruct();

        // Scratch
        this.hits = new IntArrayList();
        this.strengths = new FloatArrayList();
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();
        this.vectorScratch = new Vector3();
        this.hitScratch = new Vector3();
        this.screenScratch = new Vector2();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditorModeSystem = get(CharacterEditorModeSystem.class);
        this.characterEditorMeshViewSystem = get(CharacterEditorMeshViewSystem.class);
        this.characterGizmoSystem = get(CharacterGizmoSystem.class);
        this.shortcutManager = get(ShortcutManager.class);
        this.brushManager = get(BrushManager.class);
    }

    @Override
    protected void awake() {
        characterGizmoSystem.addSource(this);
    }

    @Override
    protected void start() {

        // Shortcuts
        this.toggleSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_TOGGLE_SELECTION);
        this.subtractSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_SUBTRACT_SELECTION);
        this.loopSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_LOOP_SELECTION);
        this.snapShortcutID = shortcutManager.getShortcutIDFromShortcutName(CharacterEditorSetting.SHORTCUT_SNAP);
        this.invertStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_INVERT_STROKE);
        this.smoothStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_SMOOTH_STROKE);
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (!characterEditorModeSystem.isWorkedIn() || !characterEditorManager.getMode().editsVertices()
                || !characterEditorMeshViewSystem.hasActiveDocument()) {
            abandon();
            return;
        }

        if (transform != null) {
            updateTransform(rawInputHandle);
            return;
        }

        if (stroking) {
            updateStroke(rawInputHandle);
            return;
        }

        if (sweeping) {
            sweepElements(rawInputHandle);
            return;
        }

        if (pressed) {
            updateSelection(rawInputHandle);
            return;
        }

        CharacterEditorTransform requested = characterEditorManager.takeTransformRequest();

        if (requested != null) {
            startTransform(requested, rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
            return;
        }

        if (!editorInputSystem.isPointerActive() || viewCameraSystem.isDragging()
                || characterEditorManager.isBoneTool() || characterEditorManager.isEdgeTool()
                || characterEditorManager.armsStamp())
            return;

        if (editorInputSystem.isClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT))
            press(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
    }

    private void abandon() {

        if (transform != null) {
            characterEditorManager.cancelTransform();
            endTransform();
        }

        if (stroking)
            characterEditorManager.endStroke();

        this.stroking = false;
        this.sweeping = false;
        this.pressed = false;
        this.boxSelecting = false;
    }

    // Shortcuts \\

    public void act(String key) {
        if (isReady())
            characterEditorManager.act(key);
    }

    public void actMesh(String key) {
        if (isReady() && characterEditorManager.getMode() == CharacterEditorMode.MESH)
            characterEditorManager.act(key);
    }

    public void cycleMesh(String key) {
        if (isReady() && characterEditorManager.getMode() == CharacterEditorMode.MESH)
            characterEditorManager.cycle(key, 1);
    }

    public void chooseElement(String elementName) {
        if (isReady())
            characterEditorManager.setElement(ArpgUtility.toEnum(elementName, CharacterEditorElement.class));
    }

    private boolean isReady() {

        CharacterEditorMode mode = characterEditorManager.getMode();

        return mode.editsVertices() && characterEditorMeshViewSystem.hasActiveDocument()
                && transform == null && !stroking && !pressed && editorInputSystem.isPointerActive()
                && !viewCameraSystem.isDragging();
    }

    private boolean isShortcutHeld(int shortcutID) {
        return shortcutManager.isHeld(shortcutID, context.getWindow());
    }

    // Selection \\

    private void press(float mouseX, float mouseY) {

        boolean shift = isShortcutHeld(toggleSelectionShortcutID);
        boolean control = isShortcutHeld(subtractSelectionShortcutID);

        boolean loop = isShortcutHeld(loopSelectionShortcutID);

        if (characterEditorManager.isSelectStroke() && !loop
                && characterEditorManager.getElement() != CharacterEditorElement.VERTEX) {
            beginSweep(mouseX, mouseY, shift, control);
            return;
        }

        if (characterEditorManager.isBrushTool() && !(loop && characterEditorManager.isSelectStroke())
                && (beginStroke(mouseX, mouseY, resolveSelection(control)) || !characterEditorManager.isSelectStroke()))
            return;

        boolean picked = pickElement(mouseX, mouseY, CharacterEditorSetting.CHARACTER_VIEW_PICK_RADIUS_PIXELS);
        boolean modified = shift || control || loop;
        CharacterEditorTransform toolTransform = characterEditorManager.getToolTransform();
        int gizmoAxis = characterGizmoSystem.getHoveredAxis();

        if (toolTransform != null && gizmoAxis != EngineSetting.INDEX_NOT_FOUND && !modified) {

            startTransform(toolTransform, mouseX, mouseY);

            if (transform != null) {
                holdAxis(gizmoAxis);
                this.draggingTransform = true;
                editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
                return;
            }
        }

        if (toolTransform != null && picked && !modified) {

            if (!isPickSelected())
                characterEditorManager.selectVertices(hits, CharacterEditorSelection.REPLACE);

            startTransform(toolTransform, mouseX, mouseY);
            this.draggingTransform = transform != null;

            if (draggingTransform) {
                editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
                return;
            }
        }

        this.pressed = true;
        this.pressClaimed = modified || picked;
        this.boxSelecting = false;
        this.pressX = mouseX;
        this.pressY = mouseY;

        if (pressClaimed)
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
    }

    private boolean pickElement(float mouseX, float mouseY, float radius) {

        hits.clear();

        switch (characterEditorManager.getElement()) {
            case VERTEX -> {
                int vertexIndex = characterEditorMeshViewSystem.pickVertex(mouseX, mouseY, radius);

                if (vertexIndex != EngineSetting.INDEX_NOT_FOUND)
                    hits.add(vertexIndex);
            }
            case EDGE -> characterEditorMeshViewSystem.collectEdge(mouseX, mouseY, hits);
            case FACE -> characterEditorMeshViewSystem.collectFace(mouseX, mouseY, hits);
        }

        return !hits.isEmpty();
    }

    private boolean isPickSelected() {

        for (int i = 0; i < hits.size(); i++)
            if (!characterEditorMeshViewSystem.getActiveDocument().isSelected(hits.getInt(i)))
                return false;

        return true;
    }

    private void beginSweep(float mouseX, float mouseY, boolean shift, boolean control) {

        if (!pickElement(mouseX, mouseY, 0f)) {
            this.pressed = true;
            this.pressClaimed = shift || control;
            this.boxSelecting = false;
            this.pressX = mouseX;
            this.pressY = mouseY;

            if (pressClaimed)
                editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);

            return;
        }

        boolean removing = control || shift && isPickSelected();

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        this.sweeping = true;
        this.sweepSelection = resolveSelection(removing);
        characterEditorManager.selectVertices(hits, sweepSelection);
    }

    private void sweepElements(RawInputHandle rawInputHandle) {

        if (!rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {
            this.sweeping = false;
            return;
        }

        if (pickElement(rawInputHandle.getMouseX(), rawInputHandle.getMouseY(), 0f)
                && isPickSelected() != (sweepSelection == CharacterEditorSelection.ADD))
            characterEditorManager.selectVertices(hits, sweepSelection);
    }

    private void updateSelection(RawInputHandle rawInputHandle) {

        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {

            float dx = mouseX - pressX;
            float dy = mouseY - pressY;

            if (dx * dx + dy * dy > CharacterEditorSetting.DRAG_PIXELS * CharacterEditorSetting.DRAG_PIXELS) {
                this.boxSelecting = pressClaimed;
                this.pressed = pressClaimed;
            }

            return;
        }

        boolean shift = isShortcutHeld(toggleSelectionShortcutID);
        boolean control = isShortcutHeld(subtractSelectionShortcutID);

        if (boxSelecting) {
            characterEditorMeshViewSystem.collectBox(pressX, pressY, mouseX, mouseY, hits);
            characterEditorManager.selectVertices(hits, resolveSelection(control));
        } else if (isShortcutHeld(loopSelectionShortcutID))
            pickLoop(mouseX, mouseY, control);
        else
            pickSingle(mouseX, mouseY, shift, control);

        this.pressed = false;
        this.boxSelecting = false;
    }

    private void pickSingle(float mouseX, float mouseY, boolean shift, boolean control) {

        boolean picked = pickElement(
                mouseX, mouseY, CharacterEditorSetting.CHARACTER_VIEW_CLICK_PICK_RADIUS_PIXELS);

        if (characterEditorManager.getElement() != CharacterEditorElement.VERTEX && picked) {
            characterEditorManager.selectVertices(hits, resolveSelection(control || shift && isPickSelected()));
            return;
        }

        if (!picked) {

            if (!shift && !control)
                characterEditorManager.selectVertex(EngineSetting.INDEX_NOT_FOUND, CharacterEditorSelection.REPLACE);

            return;
        }

        characterEditorManager.selectVertex(
                hits.getInt(0),
                shift && !control ? CharacterEditorSelection.TOGGLE : resolveSelection(control));
    }

    private void pickLoop(float mouseX, float mouseY, boolean control) {

        int face = characterEditorMeshViewSystem.pickEdge(mouseX, mouseY);

        if (face == EngineSetting.INDEX_NOT_FOUND)
            return;

        RiggedMeshStruct riggedMeshStruct = characterEditorMeshViewSystem.getActiveDocument().getMesh();
        int corner = characterEditorMeshViewSystem.getPickedCorner();

        if (characterEditorManager.getElement() == CharacterEditorElement.FACE) {
            characterEditorManager.selectRing(face, corner, resolveSelection(control));
            return;
        }

        characterEditorManager.selectLoop(
                riggedMeshStruct.getFaceVertex(face, corner),
                riggedMeshStruct.getFaceVertex(face, riggedMeshStruct.getNextCorner(face, corner)),
                resolveSelection(control));
    }

    private CharacterEditorSelection resolveSelection(boolean control) {
        return control ? CharacterEditorSelection.SUBTRACT : CharacterEditorSelection.ADD;
    }

    // Stroke \\

    private boolean beginStroke(float mouseX, float mouseY, CharacterEditorSelection selection) {

        boolean smoothing = !characterEditorManager.isSelectStroke() && isShortcutHeld(smoothStrokeShortcutID);

        this.grabbing = !smoothing && characterEditorManager.isGrabTool();

        if (grabbing)
            collectGrab(mouseX, mouseY);
        else
            collectStamp(mouseX, mouseY);

        if (hits.isEmpty())
            return false;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        characterEditorManager.beginStroke(
                selection, characterEditorMeshViewSystem.getSkinningMatrices(), smoothing);
        this.stroking = true;
        this.strokeX = mouseX;
        this.strokeY = mouseY;
        this.stampX = mouseX;
        this.stampY = mouseY;

        if (!grabbing)
            stamp(mouseX, mouseY);

        characterEditorManager.showStroke();

        return true;
    }

    private void collectStamp(float x, float y) {
        characterEditorMeshViewSystem.collectBrush(
                x,
                y,
                characterEditorManager.getBrushRadius(),
                characterEditorManager.getBrushStrength(),
                characterEditorManager.getMode() == CharacterEditorMode.SCULPT,
                hits,
                strengths);
    }

    private void collectGrab(float mouseX, float mouseY) {

        hits.clear();
        strengths.clear();

        if (characterEditorMeshViewSystem.pickSurface(mouseX, mouseY, stampDepth, vectorScratch)
                == EngineSetting.INDEX_NOT_FOUND)
            return;

        aimStamp(mouseX, mouseY);
        characterEditorMeshViewSystem.collectBall(stampDepth, characterStampStruct.getRadius(), hits, strengths);
    }

    private void updateStroke(RawInputHandle rawInputHandle) {

        if (!rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {
            characterEditorManager.endStroke();
            this.stroking = false;
            return;
        }

        if (grabbing)
            dragGrab(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
        else
            continueStroke(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());

        characterEditorManager.showStroke();
    }

    private void dragGrab(float mouseX, float mouseY) {

        if (mouseX == stampX && mouseY == stampY)
            return;

        aimStamp(mouseX, mouseY);
        characterEditorManager.stroke(hits, strengths, characterStampStruct);
        this.stampX = mouseX;
        this.stampY = mouseY;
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

            stamp(strokeX + dx * t, strokeY + dy * t);
        }

        if (stamps == 0)
            return;

        float travelled = stamps * spacing / length;

        this.strokeX += dx * travelled;
        this.strokeY += dy * travelled;
    }

    private void stamp(float x, float y) {

        collectStamp(x, y);

        if (!hits.isEmpty()) {
            placeStamp(x, y);
            characterEditorManager.stroke(hits, strengths, characterStampStruct);
        }

        this.stampX = x;
        this.stampY = y;
    }

    private void placeStamp(float x, float y) {

        int nearest = hits.getInt(0);
        float strongest = strengths.getFloat(0);

        for (int i = 1; i < hits.size(); i++)
            if (strengths.getFloat(i) > strongest) {
                strongest = strengths.getFloat(i);
                nearest = hits.getInt(i);
            }

        stampDepth.set(
                characterEditorMeshViewSystem.getX(nearest),
                characterEditorMeshViewSystem.getY(nearest),
                characterEditorMeshViewSystem.getZ(nearest));
        aimStamp(x, y);
    }

    private void aimStamp(float x, float y) {

        characterStampStruct.getViewDirection().set(context.getWindow().getActiveCamera().getDirection());
        resolveAtDepth(x, y, characterStampStruct.getCenter());
        resolveAtDepth(x + characterEditorManager.getBrushRadius(), y, hitScratch);
        characterStampStruct.setRadius(hitScratch.subtract(characterStampStruct.getCenter()).length());
        resolveAtDepth(stampX, stampY, hitScratch);
        characterStampStruct.getDrag().set(characterStampStruct.getCenter()).subtract(hitScratch);
        characterStampStruct.setInverted(isShortcutHeld(invertStrokeShortcutID));
    }

    private void resolveAtDepth(float x, float y, Vector3 out) {

        characterEditorMeshViewSystem.resolveRay(x, y, rayOrigin, rayDirection);
        resolvePlaneHit(stampDepth, out);
    }

    // Transform \\

    private void startTransform(CharacterEditorTransform requested, float mouseX, float mouseY) {

        boolean requestedAxis = characterEditorManager.hasRequestedAxis();

        if (requestedAxis)
            axisVector.set(characterEditorManager.getRequestedAxis());

        if (requested.isReshape()
                ? !characterEditorManager.beginReshape(requested, characterEditorMeshViewSystem.getSkinningMatrices())
                : !characterEditorManager.beginTransform(characterEditorMeshViewSystem.getSkinningMatrices()))
            return;

        this.transform = requested;
        typedNumberStruct.clear();
        shortcutManager.holdGesture(context.getWindow());
        this.transformAxis = EngineSetting.INDEX_NOT_FOUND;
        this.customAxis = requestedAxis;
        this.startMouseX = mouseX;
        this.startMouseY = mouseY;

        pivot.set(characterEditorManager.getTransformPivot());

        if (!characterEditorMeshViewSystem.project(pivot.x, pivot.y, pivot.z, pivotScreen))
            pivotScreen.set(startMouseX, startMouseY);

        if (requested == CharacterEditorTransform.SLIDE)
            resolveSlideGuide();

        anchorGrab();
    }

    private void anchorGrab() {

        characterEditorMeshViewSystem.resolveRay(startMouseX, startMouseY, rayOrigin, rayDirection);

        if (hasAxis())
            this.startAxisParameter = resolveAxisParameter();
        else
            resolvePlaneHit(pivot, startHit);
    }

    private void updateTransform(RawInputHandle rawInputHandle) {

        if (rawInputHandle.isKeyClicked(Keys.ESCAPE)
                || rawInputHandle.isButtonClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL)) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL);
            characterEditorManager.cancelTransform();
            endTransform();
            return;
        }

        if (transform == CharacterEditorTransform.GRAB && !draggingTransform
                && rawInputHandle.isKeyClicked(CharacterEditorSetting.CHARACTER_VIEW_KEY_SLIDE)) {
            characterEditorManager.cancelTransform();
            endTransform();
            startTransform(
                    CharacterEditorTransform.SLIDE, rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
            return;
        }

        typedNumberStruct.read(rawInputHandle);

        if (!transform.isReshape()) {

            if (transform == CharacterEditorTransform.GRAB && typedNumberStruct.hasValue() && !hasAxis())
                holdAxis(0);

            lockAxis(rawInputHandle);
            resizeProportional(rawInputHandle);
        }

        applyTransform(rawInputHandle);

        boolean released =
                draggingTransform && !rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);

        if (released || rawInputHandle.isButtonClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)
                || rawInputHandle.isKeyClicked(Keys.ENTER)
                || rawInputHandle.isKeyClicked(Keys.NUMPAD_ENTER)) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
            characterEditorManager.confirmTransform();
            endTransform();
        }
    }

    private void endTransform() {

        this.transform = null;
        this.draggingTransform = false;
        shortcutManager.releaseGesture(context.getWindow());
    }

    private void lockAxis(RawInputHandle rawInputHandle) {
        for (int axis = 0; axis < CharacterEditorSetting.CHARACTER_VIEW_KEY_AXES.length; axis++) {

            if (rawInputHandle.isKeyClicked(CharacterEditorSetting.CHARACTER_VIEW_KEY_AXES[axis]))
                holdAxis(transformAxis == axis ? EngineSetting.INDEX_NOT_FOUND : axis);
        }
    }

    private void resizeProportional(RawInputHandle rawInputHandle) {

        if (!characterEditorManager.isProportional())
            return;

        float steps = -rawInputHandle.getScrollY();

        if (rawInputHandle.isKeyClicked(CharacterEditorSetting.KEY_PAGE_UP))
            steps += 1f;

        if (rawInputHandle.isKeyClicked(CharacterEditorSetting.KEY_PAGE_DOWN))
            steps -= 1f;

        if (rawInputHandle.getScrollY() != 0f)
            editorInputSystem.claimWheel();

        if (steps != 0f)
            characterEditorManager.resizeProportional(steps);
    }

    private void holdAxis(int axis) {

        this.customAxis = false;
        this.transformAxis = axis;
        axisVector.set(axis == 0 ? 1f : 0f, axis == 1 ? 1f : 0f, axis == EngineSetting.AXIS_Z ? 1f : 0f);
        anchorGrab();
    }

    private void applyTransform(RawInputHandle rawInputHandle) {

        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();
        boolean snap = isShortcutHeld(snapShortcutID);

        switch (transform) {
            case GRAB -> applyGrab(mouseX, mouseY, snap);
            case ROTATE -> applyRotate(mouseX, mouseY, snap);
            case SCALE -> applyScale(mouseX, mouseY, snap);
            case INSET, BEVEL -> applyReach(mouseX, mouseY, snap);
            case SLIDE -> applySlide(mouseX, mouseY, snap);
        }
    }

    private void applyGrab(float mouseX, float mouseY, boolean snap) {

        characterEditorMeshViewSystem.resolveRay(mouseX, mouseY, rayOrigin, rayDirection);

        if (hasAxis()) {

            float distance = typedNumberStruct.hasValue()
                    ? typedNumberStruct.getValue()
                    : snapValue(resolveAxisParameter() - startAxisParameter, snap);

            vectorScratch.set(axisVector).multiply(distance);
            showAmount(distance, CharacterEditorSetting.CHARACTER_VIEW_UNIT_METERS);
        } else {

            resolvePlaneHit(pivot, hitScratch);
            vectorScratch.set(
                    snapValue(hitScratch.x - startHit.x, snap),
                    snapValue(hitScratch.y - startHit.y, snap),
                    snapValue(hitScratch.z - startHit.z, snap));
            showAmount(vectorScratch.length(), CharacterEditorSetting.CHARACTER_VIEW_UNIT_METERS);
        }

        characterEditorManager.updateTransform(CharacterEditorTransform.GRAB, vectorScratch, 0f);
    }

    private void applyRotate(float mouseX, float mouseY, boolean snap) {

        float angle = (float) (Math.atan2(mouseY - pivotScreen.y, mouseX - pivotScreen.x)
                - Math.atan2(startMouseY - pivotScreen.y, startMouseX - pivotScreen.x));
        Vector3 viewDirection = context.getWindow().getActiveCamera().getDirection();

        if (hasAxis()) {

            vectorScratch.set(axisVector);

            if (vectorScratch.x * viewDirection.x + vectorScratch.y * viewDirection.y
                    + vectorScratch.z * viewDirection.z > 0f)
                angle = -angle;
        } else
            vectorScratch.set(-viewDirection.x, -viewDirection.y, -viewDirection.z).normalize();

        if (snap)
            angle =
            (float) Math.toRadians(
            Math.round(Math.toDegrees(angle) / CharacterEditorSetting.CHARACTER_VIEW_SNAP_DEGREES)
                    * CharacterEditorSetting.CHARACTER_VIEW_SNAP_DEGREES);

        if (typedNumberStruct.hasValue())
            angle = (float) Math.toRadians(typedNumberStruct.getValue());

        showAmount((float) Math.toDegrees(angle), CharacterEditorSetting.CHARACTER_VIEW_UNIT_DEGREES);
        characterEditorManager.updateTransform(CharacterEditorTransform.ROTATE, vectorScratch, angle);
    }

    private void applyScale(float mouseX, float mouseY, boolean snap) {

        float start = Math.max(
                CharacterEditorSetting.CHARACTER_VIEW_SCALE_MIN_PIXELS,
                (float) Math.hypot(startMouseX - pivotScreen.x, startMouseY - pivotScreen.y));
        float factor = (float) Math.hypot(mouseX - pivotScreen.x, mouseY - pivotScreen.y) / start;

        if (snap)
            factor = Math.round(factor / CharacterEditorSetting.CHARACTER_VIEW_SNAP_SCALE)
                    * CharacterEditorSetting.CHARACTER_VIEW_SNAP_SCALE;

        if (typedNumberStruct.hasValue())
            factor = typedNumberStruct.getValue();

        showAmount(factor, CharacterEditorSetting.CHARACTER_VIEW_UNIT_TIMES);

        if (transformAxis == EngineSetting.INDEX_NOT_FOUND)
            vectorScratch.set(factor, factor, factor);
        else
            vectorScratch.set(
                    transformAxis == 0 ? factor : 1f,
                    transformAxis == 1 ? factor : 1f,
                    transformAxis == EngineSetting.AXIS_Z ? factor : 1f);

        characterEditorManager.updateTransform(CharacterEditorTransform.SCALE, vectorScratch, 0f);
    }

    private void applyReach(float mouseX, float mouseY, boolean snap) {

        characterEditorMeshViewSystem.resolveRay(mouseX, mouseY, rayOrigin, rayDirection);
        resolvePlaneHit(pivot, hitScratch);

        float start = vectorScratch.set(startHit).subtract(pivot).length();
        float reach = hitScratch.subtract(pivot).length();
        float amount = typedNumberStruct.hasValue()
                ? typedNumberStruct.getValue()
                : snapValue(Math.abs(reach - start), snap);

        showAmount(amount, CharacterEditorSetting.CHARACTER_VIEW_UNIT_METERS);
        characterEditorManager.updateReshape(amount);
    }

    private void applySlide(float mouseX, float mouseY, boolean snap) {

        float lengthSquared = slideGuide.x * slideGuide.x + slideGuide.y * slideGuide.y;
        float share = lengthSquared > 0f
                ? ((mouseX - startMouseX) * slideGuide.x + (mouseY - startMouseY) * slideGuide.y) / lengthSquared
                : 0f;

        if (snap)
            share = Math.round(share / CharacterEditorSetting.CHARACTER_VIEW_SNAP_SCALE)
                    * CharacterEditorSetting.CHARACTER_VIEW_SNAP_SCALE;

        if (typedNumberStruct.hasValue())
            share = typedNumberStruct.getValue();

        share = Math.clamp(share, -1f, 1f);
        showAmount(share, CharacterEditorSetting.CHARACTER_VIEW_UNIT_SHARE);
        characterEditorManager.updateReshape(share);
    }

    private void resolveSlideGuide() {

        IntArrayList slideVertices = characterEditorManager.getSlideVertices();
        float nearest = Float.MAX_VALUE;

        slideGuide.set(0f, 0f);

        for (int i = 0; i < slideVertices.size(); i++) {

            int vertexIndex = slideVertices.getInt(i);
            int left = characterEditorManager.getSlideRail(i, true);
            int right = characterEditorManager.getSlideRail(i, false);

            if (left == EngineSetting.INDEX_NOT_FOUND && right == EngineSetting.INDEX_NOT_FOUND
                    || !projectVertex(vertexIndex, screenScratch))
                continue;

            float dx = screenScratch.x - startMouseX;
            float dy = screenScratch.y - startMouseY;
            float distance = dx * dx + dy * dy;

            if (distance >= nearest)
                continue;

            float x = screenScratch.x;
            float y = screenScratch.y;
            boolean towardLeft = left != EngineSetting.INDEX_NOT_FOUND;

            if (!projectVertex(towardLeft ? left : right, screenScratch))
                continue;

            nearest = distance;
            slideGuide.set(
                    towardLeft ? screenScratch.x - x : x - screenScratch.x,
                    towardLeft ? screenScratch.y - y : y - screenScratch.y);
        }
    }

    private boolean projectVertex(int vertexIndex, Vector2 out) {
        return characterEditorMeshViewSystem.project(
                characterEditorMeshViewSystem.getX(vertexIndex),
                characterEditorMeshViewSystem.getY(vertexIndex),
                characterEditorMeshViewSystem.getZ(vertexIndex),
                out);
    }

    private void showAmount(float amount, String unit) {
        characterEditorManager.showTransformAmount(transform, transformAxis, amount, unit);
    }

    // Grab Geometry \\

    private boolean hasAxis() {
        return customAxis || transformAxis != EngineSetting.INDEX_NOT_FOUND;
    }

    private void resolvePlaneHit(Vector3 point, Vector3 out) {
        CharacterPoseUtility.resolvePlaneHit(
                rayOrigin,
                rayDirection,
                point,
                context.getWindow().getActiveCamera().getDirection(),
                out);
    }

    private float resolveAxisParameter() {

        float b = axisVector.x * rayDirection.x + axisVector.y * rayDirection.y + axisVector.z * rayDirection.z;
        float wx = pivot.x - rayOrigin.x;
        float wy = pivot.y - rayOrigin.y;
        float wz = pivot.z - rayOrigin.z;
        float d = axisVector.x * wx + axisVector.y * wy + axisVector.z * wz;
        float e = rayDirection.x * wx + rayDirection.y * wy + rayDirection.z * wz;
        float denominator = 1f - b * b;

        if (denominator < CharacterEditorSetting.CHARACTER_VIEW_RAY_EPSILON)
            return 0f;

        return (b * e - d) / denominator;
    }

    private float snapValue(float value, boolean snap) {

        float step = characterEditorManager.getSnapStep();

        if (!snap || step <= 0f)
            return value;

        return Math.round(value / step) * step;
    }

    // Gizmo \\

    @Override
    public CharacterEditorTransform getGizmoTransform() {
        return transform == null && characterEditorMeshViewSystem.hasActiveDocument()
                && characterEditorManager.isGizmo()
                ? characterEditorManager.getToolTransform()
                : null;
    }

    @Override
    public boolean resolveGizmoPivot(Vector3 out) {
        return characterEditorManager.resolveGizmoPivot(characterEditorMeshViewSystem.getSkinningMatrices(), out);
    }

    public boolean isBrushShown() {
        return characterEditorManager.isBrushTool()
                && !(characterEditorManager.isSelectStroke()
                && characterEditorManager.getElement() != CharacterEditorElement.VERTEX)
                && (stroking || editorInputSystem.isPointerActive());
    }

    // Accessible \\

    public boolean isBoxSelecting() {
        return boxSelecting;
    }

    public float getPressX() {
        return pressX;
    }

    public float getPressY() {
        return pressY;
    }

    public boolean isTransforming() {
        return transform != null;
    }

    public boolean isProportionalShown() {
        return transform != null && characterEditorManager.isProportional();
    }

    public boolean hasTransformAxis() {
        return transform != null && hasAxis();
    }

    public int getTransformAxis() {
        return customAxis ? EngineSetting.INDEX_NOT_FOUND : transformAxis;
    }

    public Vector3 getAxisVector() {
        return axisVector;
    }

    public Vector3 getPivot() {
        return pivot;
    }
}
