package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;

public class CharacterEditorEdgeSystem extends SystemPackage {

    /*
     * Turns this tab's pointer into edge work on the Topology layer while the
     * tool in use is Flip Edge, Loop Cut or Dissolve Loop: the edge of the
     * face under the pointer that passes nearest it is the edge hovered,
     * found again only when the pointer or the mesh moves and drawn by the
     * overlay as a guide, and a click on it applies the tool there, Ctrl
     * turning a flip the other way. Loop Cut shows the whole loop it would
     * cut, and works as one press as Blender's does: the press takes hold of
     * the loop, a drag slides it along the edges it crosses, the wheel adds
     * cuts and takes them away, letting go cuts, and a right click or Escape
     * lets it be; Escape with no loop held goes back to Select. A click off
     * the mesh is left to the view camera.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;
    private ShortcutManager shortcutManager;

    // Shortcuts
    private int invertShortcutID;

    // Hover
    private int hoveredFace;
    private int hoveredCorner;
    private float hoveredMouseX;
    private float hoveredMouseY;
    private int hoveredRevision;
    private boolean cutShown;

    // Cut
    private boolean cutting;
    private float pressX;
    private float pressY;
    private float cutShare;
    private int cuts;
    private Vector2 rungStart;
    private Vector2 rungEnd;

    // Internal \\

    @Override
    protected void create() {

        // Hover
        this.hoveredFace = EngineSetting.INDEX_NOT_FOUND;
        this.hoveredCorner = EngineSetting.INDEX_NOT_FOUND;
        this.hoveredRevision = EngineSetting.INDEX_NOT_FOUND;

        // Cut
        this.cutShare = EngineSetting.HALF;
        this.cuts = 1;
        this.rungStart = new Vector2();
        this.rungEnd = new Vector2();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditorMeshViewSystem = get(CharacterEditorMeshViewSystem.class);
        this.shortcutManager = get(ShortcutManager.class);
    }

    @Override
    protected void start() {
        this.invertShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                CharacterEditorSetting.SHORTCUT_INVERT_STROKE);
    }

    // Update \\

    @Override
    protected void update() {

        if (cutting) {
            updateCut(editorInputSystem.getRawInputHandle());
            return;
        }

        if (!characterEditorManager.isEdgeTool() || characterEditorManager.armsStamp()
                || !characterEditorMeshViewSystem.hasActiveDocument()
                || !editorInputSystem.isPointerOver() || viewCameraSystem.isDragging()) {
            this.hoveredFace = EngineSetting.INDEX_NOT_FOUND;
            this.hoveredRevision = EngineSetting.INDEX_NOT_FOUND;
            return;
        }

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (rawInputHandle.isKeyClicked(Keys.ESCAPE)) {
            characterEditorManager.leaveEdgeTool();
            this.hoveredFace = EngineSetting.INDEX_NOT_FOUND;
            this.hoveredRevision = EngineSetting.INDEX_NOT_FOUND;
            return;
        }

        syncHover(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());

        if (hoveredFace == EngineSetting.INDEX_NOT_FOUND || !editorInputSystem.isPointerActive()
                || !editorInputSystem.isClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT))
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);

        if (characterEditorManager.isLoopCutTool()) {
            beginCut(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
            return;
        }

        characterEditorManager.applyEdgeTool(
                hoveredFace,
                hoveredCorner,
                shortcutManager.isHeld(invertShortcutID, context.getWindow()));
        this.hoveredFace = EngineSetting.INDEX_NOT_FOUND;
        this.hoveredRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    private void syncHover(float mouseX, float mouseY) {

        int revision = characterEditorMeshViewSystem.getActiveDocument().getRevision();

        if (mouseX == hoveredMouseX && mouseY == hoveredMouseY && revision == hoveredRevision)
            return;

        int face = hoveredFace;
        int corner = hoveredCorner;
        boolean changed = revision != hoveredRevision;

        this.hoveredMouseX = mouseX;
        this.hoveredMouseY = mouseY;
        this.hoveredRevision = revision;
        this.hoveredFace = characterEditorMeshViewSystem.pickEdge(mouseX, mouseY);
        this.hoveredCorner = characterEditorMeshViewSystem.getPickedCorner();

        if (changed || face != hoveredFace || corner != hoveredCorner)
            this.cutShown =
                    hoveredFace != EngineSetting.INDEX_NOT_FOUND && characterEditorManager.isLoopCutTool()
                    && characterEditorManager.resolveCut(hoveredFace, hoveredCorner);
    }

    // Cut \\

    private void beginCut(float mouseX, float mouseY) {

        int left = getHoveredVertex(false);
        int right = getHoveredVertex(true);

        this.cutting = true;
        this.pressX = mouseX;
        this.pressY = mouseY;
        this.cutShare = EngineSetting.HALF;
        this.cuts = 1;
        shortcutManager.holdGesture(context.getWindow());

        if (!projectVertex(left, rungStart) || !projectVertex(right, rungEnd))
            rungEnd.set(rungStart);
    }

    private boolean projectVertex(int vertexIndex, Vector2 out) {
        return characterEditorMeshViewSystem.project(
                characterEditorMeshViewSystem.getX(vertexIndex),
                characterEditorMeshViewSystem.getY(vertexIndex),
                characterEditorMeshViewSystem.getZ(vertexIndex),
                out);
    }

    private void updateCut(RawInputHandle rawInputHandle) {

        if (rawInputHandle.isKeyClicked(Keys.ESCAPE)
                || rawInputHandle.isButtonClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL)
                || !characterEditorMeshViewSystem.hasActiveDocument()) {
            editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_CANCEL);
            endCut();
            return;
        }

        float dx = rungEnd.x - rungStart.x;
        float dy = rungEnd.y - rungStart.y;
        float lengthSquared = dx * dx + dy * dy;
        float slid = lengthSquared > 0f
                ? ((rawInputHandle.getMouseX() - pressX) * dx + (rawInputHandle.getMouseY() - pressY) * dy)
                        / lengthSquared
                : 0f;

        this.cutShare = Math.clamp(
                EngineSetting.HALF + slid,
                CharacterEditorSetting.LOOP_CUT_SHARE_MARGIN,
                1f - CharacterEditorSetting.LOOP_CUT_SHARE_MARGIN);

        if (rawInputHandle.getScrollY() != 0f) {
            this.cuts = Math.clamp(
                    cuts + Math.round(Math.signum(rawInputHandle.getScrollY())),
                    1,
                    CharacterEditorSetting.LOOP_CUT_CUTS_MAX);
            editorInputSystem.claimWheel();
        }

        if (rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT))
            return;

        characterEditorManager.cutLoop(hoveredFace, hoveredCorner, cutShare, cuts);
        endCut();
    }

    private void endCut() {

        this.cutting = false;
        this.cutShown = false;
        this.cutShare = EngineSetting.HALF;
        this.cuts = 1;
        this.hoveredFace = EngineSetting.INDEX_NOT_FOUND;
        this.hoveredRevision = EngineSetting.INDEX_NOT_FOUND;
        shortcutManager.releaseGesture(context.getWindow());
    }

    // Accessible \\

    public boolean hasHoveredEdge() {
        return hoveredFace != EngineSetting.INDEX_NOT_FOUND && characterEditorManager.isEdgeTool();
    }

    public boolean isCutShown() {
        return cutShown;
    }

    public float getCutShare() {
        return cutShare;
    }

    public int getCuts() {
        return cuts;
    }

    public int getHoveredVertex(boolean end) {

        RiggedMeshStruct riggedMeshStruct = characterEditorMeshViewSystem.getActiveDocument().getMesh();
        int corner = end ? riggedMeshStruct.getNextCorner(hoveredFace, hoveredCorner) : hoveredCorner;

        return riggedMeshStruct.getFaceVertex(hoveredFace, corner);
    }
}
