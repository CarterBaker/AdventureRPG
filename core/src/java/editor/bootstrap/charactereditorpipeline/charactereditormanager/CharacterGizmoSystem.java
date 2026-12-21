package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorTransform;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterGizmoSource;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterGizmoSystem extends SystemPackage {

    /*
     * The transform gizmo on a character viewport's selection, as every 3D
     * tool shows one: while Move, Rotate or Scale is the tool and something
     * is selected — the Mesh tab's vertices, the Rig tab's bone, the
     * Animation Editor's posed bone, each system a CharacterGizmoSource that
     * registers itself (addSource) — red, green and blue handles for X, Y and Z
     * stand at the selection as the view shows it, the tool choosing which —
     * Move an arrow along each axis, Rotate a ring about it, Scale a shaft
     * ending in a cube — each as long on screen whatever the zoom. The
     * handle under the pointer is drawn in the hovered colour, and a press
     * on it is taken by its source as a drag held to its axis
     * (getHoveredAxis). Nothing is drawn while a drag is under way.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private ObjectArrayList<CharacterGizmoSource> sources;
    private CharacterViewRenderSystem characterViewRenderSystem;
    private ViewCameraSystem viewCameraSystem;

    // Gizmo
    private int hoveredAxis;
    private Vector4[] axisColors;
    private Vector4 hoverColor;

    // Scratch
    private Vector3 pivot;
    private Vector3 axisEnd;
    private Vector3 pointA;
    private Vector3 pointB;
    private Vector2 screenPivot;
    private Vector2 screenA;
    private Vector2 screenB;

    // Internal \\

    @Override
    protected void create() {

        // Gizmo
        this.sources = new ObjectArrayList<>();
        this.hoveredAxis = EngineSetting.INDEX_NOT_FOUND;
        this.axisColors = new Vector4[CharacterEditorSetting.TRANSFORM_GIZMO_COLORS.length];

        for (int i = 0; i < axisColors.length; i++) {
            float[] color = CharacterEditorSetting.TRANSFORM_GIZMO_COLORS[i];

            axisColors[i] =
                    new Vector4(
                            color[EngineSetting.RGBA_RED_OFFSET],
                            color[EngineSetting.RGBA_GREEN_OFFSET],
                            color[EngineSetting.RGBA_BLUE_OFFSET],
                            color[EngineSetting.RGBA_ALPHA_OFFSET]);
        }

        float[] hover = CharacterEditorSetting.TRANSFORM_GIZMO_HOVER_COLOR;

        this.hoverColor =
                new Vector4(
                        hover[EngineSetting.RGBA_RED_OFFSET],
                        hover[EngineSetting.RGBA_GREEN_OFFSET],
                        hover[EngineSetting.RGBA_BLUE_OFFSET],
                        hover[EngineSetting.RGBA_ALPHA_OFFSET]);

        // Scratch
        this.pivot = new Vector3();
        this.axisEnd = new Vector3();
        this.pointA = new Vector3();
        this.pointB = new Vector3();
        this.screenPivot = new Vector2();
        this.screenA = new Vector2();
        this.screenB = new Vector2();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.characterViewRenderSystem = get(CharacterViewRenderSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        this.hoveredAxis = EngineSetting.INDEX_NOT_FOUND;

        CharacterEditorTransform transform = resolveTransform();

        if (transform == null || !project(pivot.x, pivot.y, pivot.z, screenPivot))
            return;

        float length = resolveHandleLength();

        if (length <= 0f)
            return;

        if (editorInputSystem.isPointerOver())
            this.hoveredAxis = resolveHoveredAxis(transform, length);

        for (int axis = 0; axis < axisColors.length; axis++)
            drawHandle(transform, axis, length, axis == hoveredAxis ? hoverColor : axisColors[axis]);
    }

    private CharacterEditorTransform resolveTransform() {

        for (int i = 0; i < sources.size(); i++) {

            CharacterGizmoSource characterGizmoSource = sources.get(i);
            CharacterEditorTransform transform = characterGizmoSource.getGizmoTransform();

            if (transform != null && characterGizmoSource.resolveGizmoPivot(pivot))
                return transform;
        }

        return null;
    }

    private float resolveHandleLength() {

        Vector3 right = viewCameraSystem.getRight();

        if (!project(pivot.x + right.x, pivot.y + right.y, pivot.z + right.z, screenA))
            return 0f;

        float pixelsPerUnit = (float) Math.hypot(screenA.x - screenPivot.x, screenA.y - screenPivot.y);

        return pixelsPerUnit > 0f ? CharacterEditorSetting.TRANSFORM_GIZMO_PIXELS / pixelsPerUnit : 0f;
    }

    // Hover \\

    private int resolveHoveredAxis(CharacterEditorTransform transform, float length) {

        float mouseX = editorInputSystem.getRawInputHandle().getMouseX();
        float mouseY = editorInputSystem.getRawInputHandle().getMouseY();
        float nearest = CharacterEditorSetting.TRANSFORM_GIZMO_PICK_PIXELS;
        int hovered = EngineSetting.INDEX_NOT_FOUND;

        for (int axis = 0; axis < axisColors.length; axis++) {

            float distance = transform == CharacterEditorTransform.ROTATE
                    ? resolveRingDistance(axis, length, mouseX, mouseY)
                    : resolveShaftDistance(axis, length, mouseX, mouseY);

            if (distance < nearest) {
                nearest = distance;
                hovered = axis;
            }
        }

        return hovered;
    }

    private float resolveShaftDistance(int axis, float length, float mouseX, float mouseY) {

        resolveAxisPoint(axis, length, axisEnd);

        if (!project(axisEnd.x, axisEnd.y, axisEnd.z, screenA))
            return Float.MAX_VALUE;

        return resolveSegmentDistance(screenPivot, screenA, mouseX, mouseY);
    }

    private float resolveRingDistance(int axis, float length, float mouseX, float mouseY) {

        float nearest = Float.MAX_VALUE;
        int segments = CharacterEditorSetting.TRANSFORM_GIZMO_RING_SEGMENTS;

        resolveRingPoint(axis, length, 0, pointA);

        boolean shownA = project(pointA.x, pointA.y, pointA.z, screenA);

        for (int i = 1; i <= segments; i++) {

            resolveRingPoint(axis, length, i, pointB);

            boolean shownB = project(pointB.x, pointB.y, pointB.z, screenB);

            if (shownA && shownB)
                nearest = Math.min(nearest, resolveSegmentDistance(screenA, screenB, mouseX, mouseY));

            screenA.set(screenB.x, screenB.y);
            shownA = shownB;
        }

        return nearest;
    }

    private boolean project(float x, float y, float z, Vector2 out) {
        return CharacterPoseUtility.project(context.getWindow(), x, y, z, out);
    }

    private float resolveSegmentDistance(Vector2 from, Vector2 to, float x, float y) {

        float dx = to.x - from.x;
        float dy = to.y - from.y;
        float lengthSquared = dx * dx + dy * dy;
        float t = lengthSquared > 0f
                ? Math.clamp(((x - from.x) * dx + (y - from.y) * dy) / lengthSquared, 0f, 1f)
                : 0f;

        return (float) Math.hypot(x - (from.x + dx * t), y - (from.y + dy * t));
    }

    // Draw \\

    private void drawHandle(CharacterEditorTransform transform, int axis, float length, Vector4 color) {

        if (transform == CharacterEditorTransform.ROTATE) {
            drawRing(axis, length, color);
            return;
        }

        float shaft = length * CharacterEditorSetting.TRANSFORM_GIZMO_SHAFT_SHARE;

        if (transform == CharacterEditorTransform.SCALE) {
            resolveAxisPoint(axis, length, axisEnd);
            characterViewRenderSystem.addGizmoSegment(
                    pivot, axisEnd, shaft, CharacterEditorSetting.CHARACTER_VIEW_MARKER_CUBE, color);
            characterViewRenderSystem.addGizmoCube(
                    axisEnd, length * CharacterEditorSetting.TRANSFORM_GIZMO_CUBE_SHARE, color);
            return;
        }

        float head = length * CharacterEditorSetting.TRANSFORM_GIZMO_HEAD_SHARE;

        resolveAxisPoint(axis, length - head, pointA);
        resolveAxisPoint(axis, length, axisEnd);
        characterViewRenderSystem.addGizmoSegment(
                pivot, pointA, shaft, CharacterEditorSetting.CHARACTER_VIEW_MARKER_CUBE, color);
        characterViewRenderSystem.addGizmoSegment(
                pointA, axisEnd, head * CharacterEditorSetting.TRANSFORM_GIZMO_HEAD_WIDTH_SHARE,
                CharacterEditorSetting.CHARACTER_VIEW_MARKER_OCTAHEDRAL, color);
    }

    private void drawRing(int axis, float length, Vector4 color) {

        float width = length * CharacterEditorSetting.TRANSFORM_GIZMO_SHAFT_SHARE;

        resolveRingPoint(axis, length, 0, pointA);

        for (int i = 1; i <= CharacterEditorSetting.TRANSFORM_GIZMO_RING_SEGMENTS; i++) {

            resolveRingPoint(axis, length, i, pointB);
            characterViewRenderSystem.addGizmoSegment(
                    pointA, pointB, width, CharacterEditorSetting.CHARACTER_VIEW_MARKER_CUBE, color);
            pointA.set(pointB.x, pointB.y, pointB.z);
        }
    }

    // Geometry \\

    private void resolveAxisPoint(int axis, float distance, Vector3 out) {
        out.set(
                pivot.x + (axis == EngineSetting.AXIS_X ? distance : 0f),
                pivot.y + (axis == EngineSetting.AXIS_Y ? distance : 0f),
                pivot.z + (axis == EngineSetting.AXIS_Z ? distance : 0f));
    }

    private void resolveRingPoint(int axis, float length, int step, Vector3 out) {

        double angle =
                EngineSetting.FULL_TURN_RADIANS_DOUBLE * step / CharacterEditorSetting.TRANSFORM_GIZMO_RING_SEGMENTS;
        float a = (float) Math.cos(angle) * length;
        float b = (float) Math.sin(angle) * length;

        out.set(
                pivot.x + (axis == EngineSetting.AXIS_X ? 0f : a),
                pivot.y + (axis == EngineSetting.AXIS_Y ? 0f : axis == EngineSetting.AXIS_X ? a : b),
                pivot.z + (axis == EngineSetting.AXIS_Z ? 0f : b));
    }

    // Accessible \\

    public void addSource(CharacterGizmoSource characterGizmoSource) {
        sources.add(characterGizmoSource);
    }

    public int getHoveredAxis() {
        return hoveredAxis;
    }
}
