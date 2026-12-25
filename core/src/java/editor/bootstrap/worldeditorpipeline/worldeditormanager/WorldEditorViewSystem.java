package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3Double;

public class WorldEditorViewSystem extends SystemPackage implements ViewCameraSubject {

    /*
     * Where the world editor looks. With no planet picked it opens the one
     * being played on. A torus world's image is flat: the whole
     * image fits the window when the tab first opens; scrolling zooms about
     * the pointer, from many window pixels per image pixel out to the image
     * shown small, and dragging the pan button, or the apply button while the
     * Hand is the tool, moves it, keeping the view's centre on the image. A
     * globe's image is shown on the globe it maps, a ball of unit radius the
     * window's shared view camera orbits and closes on from its surface, down
     * to a single pixel filling much of the window; a window position is the
     * image position its pick ray strikes on the ball, read by the standard
     * cube map rule, through the window's GlobeViewStruct, which the globe's
     * shader casts the very same rays from. The globe is anchored, held in
     * the middle of the view, so the right button turns it instead of
     * sliding it and the left button stays the tools'. Image positions are pixels with y
     * down, window positions pixels with y up. A flat view is shared with the
     * tabs stacked with it through the view camera's plane, in blocks: one
     * handed to it is taken, and every move of its own is handed on.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private WorldEditorManager worldEditorManager;
    private ViewCameraSystem viewCameraSystem;

    // View
    private double centerX;
    private double centerY;
    private double imagePixelsPerScreenPixel;
    private WorldHandle fittedWorldHandle;

    // Handed
    private double handedX;
    private double handedZ;
    private double handedBlocksPerPixel;

    // Pan
    private boolean panning;
    private int panButton;
    private float lastMouseX;
    private float lastMouseY;

    // Located
    private double locatedImageX;
    private double locatedImageY;
    private boolean located;
    private Vector3Double locatedDirection;

    // Globe
    private GlobeViewStruct globeViewStruct;
    private GlobeTexelStruct globeTexelStruct;
    private Vector3Double locatedScratch;
    private float projectedX;
    private float projectedY;

    // Internal \\

    @Override
    protected void create() {

        // Located
        this.locatedDirection = new Vector3Double();

        // Globe
        this.globeViewStruct = new GlobeViewStruct();
        this.globeTexelStruct = new GlobeTexelStruct();
        this.locatedScratch = new Vector3Double();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() <= 0 || windowInstance.getHeight() <= 0)
            return;

        worldEditorManager.adoptPlayedPlanet();

        if (!worldEditorManager.hasWorld())
            return;

        ImageDocumentInstance imageDocumentInstance = worldEditorManager.getWorldImage();

        if (isShown()) {
            globeViewStruct.resolveCamera(windowInstance.getActiveCamera());
            return;
        }

        ViewCameraStateStruct viewCameraStateStruct = viewCameraSystem.getViewCameraState();
        boolean fitted = worldEditorManager.getWorldHandle() == fittedWorldHandle;
        boolean moved = !fitted;

        if (viewCameraStateStruct.isPlaneMovedFrom(handedX, handedZ, handedBlocksPerPixel))
            takePlane(imageDocumentInstance, windowInstance, viewCameraStateStruct);
        else if (!fitted) {
            centerX = imageDocumentInstance.getWidth() * EngineSetting.HALF_DOUBLE;
            centerY = imageDocumentInstance.getHeight() * EngineSetting.HALF_DOUBLE;
            imagePixelsPerScreenPixel = resolveFitZoom(imageDocumentInstance, windowInstance);
        }

        this.fittedWorldHandle = worldEditorManager.getWorldHandle();

        double lastX = centerX;
        double lastY = centerY;
        double lastZoom = imagePixelsPerScreenPixel;

        handleZoom(imageDocumentInstance, windowInstance);
        handlePan();

        centerX = Math.max(0.0, Math.min(imageDocumentInstance.getWidth(), centerX));
        centerY = Math.max(0.0, Math.min(imageDocumentInstance.getHeight(), centerY));

        if (moved || centerX != lastX || centerY != lastY || imagePixelsPerScreenPixel != lastZoom)
            handPlane(imageDocumentInstance, viewCameraStateStruct);
    }

    // Share \\

    private void takePlane(
            ImageDocumentInstance imageDocumentInstance,
            WindowInstance windowInstance,
            ViewCameraStateStruct viewCameraStateStruct) {

        double blocksPerImageX = resolveBlocksPerImageX(imageDocumentInstance);

        centerX = viewCameraStateStruct.getPlaneX() / blocksPerImageX;
        centerY = viewCameraStateStruct.getPlaneZ() / resolveBlocksPerImageY(imageDocumentInstance);
        imagePixelsPerScreenPixel =
                clampZoom(
                imageDocumentInstance, windowInstance,
                viewCameraStateStruct.getPlaneBlocksPerPixel() / blocksPerImageX);
        notePlane(viewCameraStateStruct);
    }

    private void handPlane(ImageDocumentInstance imageDocumentInstance, ViewCameraStateStruct viewCameraStateStruct) {

        double blocksPerImageX = resolveBlocksPerImageX(imageDocumentInstance);

        viewCameraStateStruct.setPlane(
                centerX * blocksPerImageX,
                centerY * resolveBlocksPerImageY(imageDocumentInstance),
                imagePixelsPerScreenPixel * blocksPerImageX);
        notePlane(viewCameraStateStruct);
    }

    private void notePlane(ViewCameraStateStruct viewCameraStateStruct) {
        this.handedX = viewCameraStateStruct.getPlaneX();
        this.handedZ = viewCameraStateStruct.getPlaneZ();
        this.handedBlocksPerPixel = viewCameraStateStruct.getPlaneBlocksPerPixel();
    }

    private double resolveBlocksPerImageX(ImageDocumentInstance imageDocumentInstance) {
        return worldEditorManager.getWorldHandle().getWorldScale().x / (double) imageDocumentInstance.getWidth();
    }

    private double resolveBlocksPerImageY(ImageDocumentInstance imageDocumentInstance) {
        return worldEditorManager.getWorldHandle().getWorldScale().y / (double) imageDocumentInstance.getHeight();
    }

    private double resolveFitZoom(ImageDocumentInstance imageDocumentInstance, WindowInstance windowInstance) {
        return Math.max(
                imageDocumentInstance.getWidth() / (double) windowInstance.getWidth(),
                imageDocumentInstance.getHeight() / (double) windowInstance.getHeight());
    }

    private double clampZoom(ImageDocumentInstance imageDocumentInstance, WindowInstance windowInstance, double zoom) {
        return Math.max(
                WorldEditorSetting.MIN_IMAGE_PIXELS_PER_SCREEN_PIXEL,
                Math.min(
                resolveFitZoom(imageDocumentInstance, windowInstance) * WorldEditorSetting.MAX_FIT_MULTIPLE, zoom));
    }

    // Input \\

    private void handleZoom(ImageDocumentInstance imageDocumentInstance, WindowInstance windowInstance) {

        if (!editorInputSystem.isPointerOver())
            return;

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float scroll = rawInputHandle.getScrollY();

        if (scroll == 0f)
            return;

        double zoomed = clampZoom(
                imageDocumentInstance, windowInstance,
                imagePixelsPerScreenPixel * Math.pow(WorldEditorSetting.ZOOM_STEP, -scroll));
        double pointerX = screenToImageX(rawInputHandle.getMouseX());
        double pointerY = screenToImageY(rawInputHandle.getMouseY());

        centerX = pointerX + (centerX - pointerX) * zoomed / imagePixelsPerScreenPixel;
        centerY = pointerY + (centerY - pointerY) * zoomed / imagePixelsPerScreenPixel;
        imagePixelsPerScreenPixel = zoomed;
    }

    private void handlePan() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (editorInputSystem.isViewClicked(WorldEditorSetting.BUTTON_PAN))
            beginPan(WorldEditorSetting.BUTTON_PAN);
        else if (editorInputSystem.isHandHeld() && editorInputSystem.isViewClicked(WorldEditorSetting.BUTTON_APPLY))
            beginPan(WorldEditorSetting.BUTTON_APPLY);

        if (panning && !rawInputHandle.isButtonHeld(panButton))
            panning = false;

        if (panning) {
            centerX -= (mouseX - lastMouseX) * imagePixelsPerScreenPixel;
            centerY += (mouseY - lastMouseY) * imagePixelsPerScreenPixel;
        }

        lastMouseX = mouseX;
        lastMouseY = mouseY;
    }

    private void beginPan(int button) {
        this.panning = true;
        this.panButton = button;
    }

    // Conversion — window pixels, y up, to image pixels, y down, and back \\

    public double screenToImageX(float screenX) {
        return centerX + (screenX - context.getWindow().getWidth() * 0.5) * imagePixelsPerScreenPixel;
    }

    public double screenToImageY(float screenY) {
        return centerY - (screenY - context.getWindow().getHeight() * 0.5) * imagePixelsPerScreenPixel;
    }

    public float imageToScreenX(double imageX) {
        return (float) ((imageX - centerX) / imagePixelsPerScreenPixel + context.getWindow().getWidth() * 0.5);
    }

    public float imageToScreenY(double imageY) {
        return (float) (context.getWindow().getHeight() * 0.5 - (imageY - centerY) / imagePixelsPerScreenPixel);
    }

    // Locate \\

    public void locate(float screenX, float screenY) {

        if (!worldEditorManager.hasWorld()) {
            this.located = false;
            return;
        }

        if (!isShown()) {
            this.locatedImageX = screenToImageX(screenX);
            this.locatedImageY = screenToImageY(screenY);
            this.located = true;
            return;
        }

        WindowInstance windowInstance = context.getWindow();

        this.located = globeViewStruct.strike(
                screenX / windowInstance.getWidth() * 2f - 1f,
                screenY / windowInstance.getHeight() * 2f - 1f,
                locatedDirection);

        if (!located)
            return;

        int faceTexels = worldEditorManager.getWorldImage().getHeight();

        GlobeUtility.locateTexel(
                locatedDirection.x, locatedDirection.y, locatedDirection.z, faceTexels, globeTexelStruct);

        this.locatedImageX = globeTexelStruct.getFace() * (double) faceTexels + globeTexelStruct.getX();
        this.locatedImageY = globeTexelStruct.getY();
    }

    public double resolveImagePixelsPerScreenPixel() {

        if (!isShown())
            return imagePixelsPerScreenPixel;

        double surfacePerScreenPixel = globeViewStruct.resolveSpanPerPixel(
                globeViewStruct.distanceTo(locatedDirection.x, locatedDirection.y, locatedDirection.z),
                context.getWindow().getHeight());

        return surfacePerScreenPixel * worldEditorManager.getWorldImage().getHeight() * 0.5;
    }

    public boolean project(double imageX, double imageY) {

        if (!isShown()) {
            this.projectedX = imageToScreenX(imageX);
            this.projectedY = imageToScreenY(imageY);
            return true;
        }

        WindowInstance windowInstance = context.getWindow();

        GlobeUtility.resolveImageDirection(worldEditorManager.getWorldImage().getHeight(), imageX, imageY,
                locatedScratch);
        locatedScratch.normalize();

        if (!globeViewStruct.projectSurface(
                locatedScratch.x, locatedScratch.y, locatedScratch.z, windowInstance.getWidth(),
                windowInstance.getHeight()))
            return false;

        this.projectedX = globeViewStruct.getProjectedX();
        this.projectedY = globeViewStruct.getProjectedY();

        return true;
    }

    // View Camera Subject \\

    @Override
    public boolean isShown() {
        return worldEditorManager.hasWorld() && worldEditorManager.getWorldHandle().isGlobe();
    }

    @Override
    public float getCenter(int axis) {
        return 0f;
    }

    @Override
    public float getBoundingRadius() {
        return WorldEditorSetting.GLOBE_RADIUS;
    }

    @Override
    public float getSurfaceRadius() {
        return WorldEditorSetting.GLOBE_RADIUS;
    }

    @Override
    public boolean isAnchored() {
        return true;
    }

    // Accessible \\

    public boolean isPanning() {
        return panning;
    }

    public double getLocatedImageX() {
        return locatedImageX;
    }

    public double getLocatedImageY() {
        return locatedImageY;
    }

    public boolean isLocated() {
        return located;
    }

    public Vector3Double getLocatedDirection() {
        return locatedDirection;
    }

    public float getProjectedX() {
        return projectedX;
    }

    public float getProjectedY() {
        return projectedY;
    }

    public GlobeViewStruct getGlobeView() {
        return globeViewStruct;
    }
}
