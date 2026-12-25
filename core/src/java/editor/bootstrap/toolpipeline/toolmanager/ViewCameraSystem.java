package editor.bootstrap.toolpipeline.toolmanager;

import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.tool.ViewCameraProvider;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import engine.assets.camera.CameraInstance;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ViewCameraSystem extends SystemPackage {

    /*
     * The one camera every 3D editor viewport looks through, orbiting what
     * the context's ViewCameraSubject frames. A drag with the orbit button
     * turns the view, a drag with the pan button slides the point it turns
     * about so what is shown follows the pointer; the navigate button, which
     * no tool ever takes, turns the view whatever tool is in hand, slides it
     * with the pan modifier held and zooms it with the zoom modifier, as
     * Blender's middle button does; and each notch of the wheel
     * zooms by one factor, the distance measured in the subject's bounding
     * radius so the frame holds as it grows, shrinks or changes (unless a
     * tool claimed the wheel that frame); zoomed in as
     * far as it goes, the wheel dollies the point it turns about forward along
     * the view, as Blender's dolly does, and the near plane follows the
     * distance so nothing close to the lens is clipped. A subject with a
     * surface is framed from that surface: the distance is the camera's
     * height above it, zooming closes on the ground down to a sliver of a
     * radius without passing through it, and an orbit turns slower the lower
     * the camera stands, so the ground under the pointer keeps pace with it,
     * as globe viewers navigate. An anchored subject (the World Editor's and
     * World Map's globes) is never slid off the middle: the pan button turns it as the
     * orbit button does, so its tools keep the left button. A drag
     * begins only on a press over the view that no tool of the window claimed
     * that frame, made with no other button held, so it reads input late,
     * after every tool has had the press. A view can be snapped to look back
     * along any axis, centred, and the pan set back to the middle, and a
     * subject that takes one seen in an orthographic view. The way
     * it faces, its pan and its distance are its ViewCameraStateStruct. A
     * context naming a kind of view to share (ViewCameraProvider) shares
     * it with the tabs stacked with it that name the same kind, as one
     * camera: the tab shown hands its view to the others behind it every
     * frame, and a tab brought forward or joining a stack first takes the
     * view the stack holds, so switching tabs keeps the same part in sight;
     * tabs in separate docks look independently. The camera's right and up
     * are kept for panning and for an axis gizmo.
     */

    // Internal
    private TabManager tabManager;
    private EditorInputSystem editorInputSystem;
    private ShortcutManager shortcutManager;
    private ViewCameraSubject viewCameraSubject;

    // View
    private ViewCameraStateStruct viewCameraStateStruct;

    // Share
    private String viewCameraShare;
    private ObjectArrayList<TabHandle> sharedStack;

    // Orbit
    private Vector3 target;
    private Vector3 position;
    private Vector2 rotation;

    // Basis
    private Vector3 right;
    private Vector3 up;

    // Drag
    private int dragButton;
    private int slideShortcutID;
    private int zoomShortcutID;

    // Internal \\

    @Override
    protected void create() {

        // View
        this.viewCameraStateStruct = new ViewCameraStateStruct();

        // Orbit
        this.target = new Vector3();
        this.position = new Vector3();
        this.rotation = new Vector2();

        // Basis
        this.right = new Vector3();
        this.up = new Vector3();

        // Drag
        this.dragButton = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.tabManager = get(TabManager.class);
        this.editorInputSystem = get(EditorInputSystem.class);
        this.shortcutManager = get(ShortcutManager.class);

        if (!(context instanceof ViewCameraProvider))
            throwException("'" + context.getClass().getSimpleName()
                    + "' creates a ViewCameraSystem but does not implement ViewCameraProvider.");

        ViewCameraProvider viewCameraProvider = (ViewCameraProvider) context;

        this.viewCameraShare = viewCameraProvider.getViewCameraShare();
        this.viewCameraSubject = viewCameraProvider.getViewCameraSubject();
    }

    @Override
    protected void awake() {

        aimInitial();
        placeCamera();
    }

    @Override
    protected void start() {

        this.slideShortcutID = shortcutManager.getShortcutIDFromShortcutName(ToolSetting.VIEW_CAMERA_SHORTCUT_SLIDE);
        this.zoomShortcutID = shortcutManager.getShortcutIDFromShortcutName(ToolSetting.VIEW_CAMERA_SHORTCUT_ZOOM);
    }

    // Update \\

    @Override
    protected void lateUpdate() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (!viewCameraShare.isEmpty())
            shareStack();

        this.dragButton = resolveDrag(rawInputHandle);

        if (!viewCameraSubject.isShown())
            return;

        if (dragButton != EngineSetting.INDEX_NOT_FOUND)
            drag(rawInputHandle.getDeltaX(), rawInputHandle.getDeltaY());

        if (editorInputSystem.isPointerOver() && !editorInputSystem.isWheelClaimed()
                && rawInputHandle.getScrollY() != 0f)
            zoom(rawInputHandle.getScrollY());

        placeCamera();
    }

    // Zoom \\

    private void zoom(float notches) {

        float distance = viewCameraStateStruct.getDistance();
        float zoomed = distance * (float) Math.pow(ToolSetting.VIEW_CAMERA_ZOOM_FACTOR, -notches);

        if (viewCameraSubject.getSurfaceRadius() > 0f || isOrthographic()) {
            viewCameraStateStruct.setDistance(Math.clamp(
                    zoomed, ToolSetting.VIEW_CAMERA_SURFACE_DISTANCE_MIN, ToolSetting.VIEW_CAMERA_DISTANCE_MAX));
            return;
        }

        if (zoomed < ToolSetting.VIEW_CAMERA_DISTANCE_MIN) {

            Vector3 view = viewCameraStateStruct.getDirection();
            float dolly = (Math.max(distance, ToolSetting.VIEW_CAMERA_DISTANCE_MIN) - zoomed)
                    * viewCameraSubject.getBoundingRadius();

            viewCameraStateStruct.getPan().add(view.x * dolly, view.y * dolly, view.z * dolly);
        }

        viewCameraStateStruct.setDistance(
                Math.clamp(zoomed, ToolSetting.VIEW_CAMERA_DISTANCE_MIN, ToolSetting.VIEW_CAMERA_DISTANCE_MAX));
    }

    // Share \\

    private void shareStack() {

        ObjectArrayList<TabHandle> stack = context.getWindow().isWithdrawn()
                ? null
                : tabManager.getStackOf(context.getWindow());
        boolean joined = stack != sharedStack;

        this.sharedStack = stack;

        if (stack == null)
            return;

        for (int i = 0; i < stack.size(); i++) {

            ContextPackage stacked = stack.get(i).getTabContext().getContentContext();

            if (stacked == context || !(stacked instanceof ViewCameraProvider viewCameraProvider)
                    || !viewCameraShare.equals(viewCameraProvider.getViewCameraShare()))
                continue;

            if (joined) {
                viewCameraStateStruct.copy(viewCameraProvider.getViewCameraState());
                return;
            }

            viewCameraProvider.getViewCameraState().copy(viewCameraStateStruct);
        }
    }

    // Drag \\

    private void drag(float deltaX, float deltaY) {

        boolean navigates = dragButton == ToolSetting.VIEW_CAMERA_BUTTON_NAVIGATE;

        if (navigates && shortcutManager.isHeld(zoomShortcutID, context.getWindow()))
            zoom(-deltaY * ToolSetting.VIEW_CAMERA_ZOOM_NOTCHES_PER_PIXEL);
        else if (!viewCameraSubject.isAnchored() && (dragButton == ToolSetting.VIEW_CAMERA_BUTTON_PAN
                || navigates && shortcutManager.isHeld(slideShortcutID, context.getWindow())))
            slide(deltaX, deltaY);
        else {
            float pace = resolveOrbitPace();

            viewCameraStateStruct.turn(deltaX * pace, deltaY * pace);
        }
    }

    private int resolveDrag(RawInputHandle rawInputHandle) {

        if (dragButton != EngineSetting.INDEX_NOT_FOUND && rawInputHandle.isButtonHeld(dragButton))
            return dragButton;

        if (editorInputSystem.isViewClicked(ToolSetting.VIEW_CAMERA_BUTTON_NAVIGATE))
            return ToolSetting.VIEW_CAMERA_BUTTON_NAVIGATE;

        if (beginsDrag(rawInputHandle, ToolSetting.VIEW_CAMERA_BUTTON_ORBIT, ToolSetting.VIEW_CAMERA_BUTTON_PAN))
            return ToolSetting.VIEW_CAMERA_BUTTON_ORBIT;

        if (beginsDrag(rawInputHandle, ToolSetting.VIEW_CAMERA_BUTTON_PAN, ToolSetting.VIEW_CAMERA_BUTTON_ORBIT))
            return ToolSetting.VIEW_CAMERA_BUTTON_PAN;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean beginsDrag(RawInputHandle rawInputHandle, int button, int otherButton) {
        return editorInputSystem.isViewClicked(button) && !editorInputSystem.isClaimed(button)
                && !rawInputHandle.isButtonHeld(otherButton);
    }

    // Orbit \\

    private void aimInitial() {

        CameraInstance cameraInstance = context.getWindow().getActiveCamera();

        rotation.set(ToolSetting.VIEW_CAMERA_INITIAL_YAW_DEGREES, ToolSetting.VIEW_CAMERA_INITIAL_PITCH_DEGREES);
        cameraInstance.setRotation(rotation);
        viewCameraStateStruct.aim(cameraInstance.getDirection());
    }

    private void slide(float deltaX, float deltaY) {

        CameraInstance cameraInstance = context.getWindow().getActiveCamera();
        float reach = resolveHeight();
        Vector3 pan = viewCameraStateStruct.getPan();
        float step =
                EngineSetting.RADIUS_SIDES * reach
                * (float) Math.tan(Math.toRadians(cameraInstance.getFOV() * EngineSetting.HALF))
                / Math.max(1f, cameraInstance.getViewport().y);

        pan.subtract(right.x * deltaX * step, right.y * deltaX * step, right.z * deltaX * step);
        pan.add(up.x * deltaY * step, up.y * deltaY * step, up.z * deltaY * step);
    }

    public void snap(float[] axis) {

        viewCameraStateStruct.snap(axis);
        centre();
    }

    public void centre() {

        viewCameraStateStruct.centre();
        placeCamera();
    }

    private void placeCamera() {

        CameraInstance cameraInstance = context.getWindow().getActiveCamera();

        cameraInstance.setDirection(viewCameraStateStruct.getDirection());

        Vector3 view = cameraInstance.getDirection();

        resolveBasis(view);

        if (!viewCameraSubject.isShown())
            return;

        float height = resolveHeight();
        float reach = isOrthographic()
                ? ToolSetting.VIEW_CAMERA_ORTHOGRAPHIC_REACH_RADII * viewCameraSubject.getBoundingRadius()
                        + viewCameraStateStruct.getPan().length()
                : viewCameraSubject.getSurfaceRadius() + height;

        target.set(
                viewCameraSubject.getCenter(EngineSetting.AXIS_X),
                viewCameraSubject.getCenter(EngineSetting.AXIS_Y),
                viewCameraSubject.getCenter(EngineSetting.AXIS_Z));

        if (!viewCameraSubject.isAnchored())
            target.add(viewCameraStateStruct.getPan());

        position.set(target).subtract(view.x * reach, view.y * reach, view.z * reach);
        cameraInstance.setPosition(position);
        cameraInstance.setNearPlane(Math.clamp(
                height * ToolSetting.VIEW_CAMERA_NEAR_SHARE,
                ToolSetting.VIEW_CAMERA_NEAR_MIN,
                EngineSetting.CAMERA_NEAR_PLANE));

        if (isOrthographic())
            cameraInstance.setOrthographic(
                    height * (float) Math.tan(Math.toRadians(cameraInstance.getFOV() * EngineSetting.HALF)),
                    reach * EngineSetting.RADIUS_SIDES);
        else
            cameraInstance.setPerspective();
    }

    private boolean isOrthographic() {
        return viewCameraStateStruct.isOrthographic() && viewCameraSubject.takesOrthographic();
    }

    private float resolveHeight() {
        return viewCameraStateStruct.getDistance() * viewCameraSubject.getBoundingRadius();
    }

    private float resolveOrbitPace() {

        float height = resolveHeight();

        return ToolSetting.VIEW_CAMERA_ORBIT_DEGREES_PER_PIXEL * height
                / (viewCameraSubject.getSurfaceRadius() + height);
    }

    private void resolveBasis(Vector3 view) {

        right.set(-view.z, 0f, view.x);

        if (right.lengthSquared() < EngineSetting.DIVISION_EPSILON)
            right.set(1f, 0f, 0f);

        right.normalize();
        up.set(
                right.y * view.z - right.z * view.y,
                right.z * view.x - right.x * view.z,
                right.x * view.y - right.y * view.x);
    }

    // Accessible \\

    public boolean isSubjectShown() {
        return viewCameraSubject.isShown();
    }

    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraStateStruct;
    }

    public boolean isDragging() {
        return dragButton != EngineSetting.INDEX_NOT_FOUND;
    }

    public Vector3 getRight() {
        return right;
    }

    public Vector3 getUp() {
        return up;
    }
}
