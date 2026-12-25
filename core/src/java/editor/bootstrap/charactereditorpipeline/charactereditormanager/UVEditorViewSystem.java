package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector4;

public class UVEditorViewSystem extends SystemPackage {

    /*
     * Where the UV Editor looks. The unit square of UV space is fitted to
     * the window, and again as the window is resized until the view is moved;
     * Home fits it afresh and Period fits what is selected; the wheel zooms about the pointer
     * and dragging the pan button moves the view, unless the tool system
     * took the press, or the left button while the Hand is the tool. UV runs
     * up and right, as window pixels do, so a UV and a window position map by one scale and offset, handed to the
     * shaders as one vector. The Image Editor looks at its image the same
     * way, its longer side spanning the unit square.
     */

    // Internal
    private EditorInputSystem editorInputSystem;

    // View
    private double centerU;
    private double centerV;
    private double pixelsPerUnit;
    private int fittedWidth;
    private int fittedHeight;
    private boolean moved;

    // Pan
    private boolean panning;
    private int panButton;
    private float lastMouseX;
    private float lastMouseY;

    // Mapping
    private Vector4 uvToClip;

    // Internal \\

    @Override
    protected void create() {
        this.uvToClip = new Vector4();
    }

    @Override
    protected void get() {
        this.editorInputSystem = get(EditorInputSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() <= 0 || windowInstance.getHeight() <= 0)
            return;

        if (!moved && (windowInstance.getWidth() != fittedWidth || windowInstance.getHeight() != fittedHeight))
            fit();

        handleZoom();
        handlePan();
        resolveMapping(windowInstance);
    }

    // Frame \\

    public void fit() {

        frame(0f, 0f, 1f, 1f);
        this.moved = false;
        this.fittedWidth = context.getWindow().getWidth();
        this.fittedHeight = context.getWindow().getHeight();
    }

    public void frame(float minU, float minV, float maxU, float maxV) {

        double span = Math.max(
                CharacterEditorSetting.FLAT_VIEW_FRAME_SPAN_MIN,
                Math.max(maxU - minU, maxV - minV));

        this.centerU = (minU + maxU) * EngineSetting.HALF_DOUBLE;
        this.centerV = (minV + maxV) * EngineSetting.HALF_DOUBLE;
        this.pixelsPerUnit = Math.min(context.getWindow().getWidth(), context.getWindow().getHeight())
                * CharacterEditorSetting.FLAT_VIEW_FIT_SHARE / span;
        this.moved = true;
    }

    // Input \\

    private void handleZoom() {

        if (!editorInputSystem.isPointerOver())
            return;

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float scroll = rawInputHandle.getScrollY();

        if (scroll == 0f)
            return;

        double zoomed = Math.max(
                CharacterEditorSetting.FLAT_VIEW_MIN_PIXELS_PER_UNIT,
                Math.min(CharacterEditorSetting.FLAT_VIEW_MAX_PIXELS_PER_UNIT,
                        pixelsPerUnit * Math.pow(CharacterEditorSetting.FLAT_VIEW_ZOOM_STEP, scroll)));
        double pointerU = screenToU(rawInputHandle.getMouseX());
        double pointerV = screenToV(rawInputHandle.getMouseY());

        this.centerU = pointerU + (centerU - pointerU) * pixelsPerUnit / zoomed;
        this.centerV = pointerV + (centerV - pointerV) * pixelsPerUnit / zoomed;
        this.pixelsPerUnit = zoomed;
        this.moved = true;
    }

    private void handlePan() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (editorInputSystem.isViewClicked(CharacterEditorSetting.FLAT_VIEW_BUTTON_PAN)
                && !editorInputSystem.isClaimed(CharacterEditorSetting.FLAT_VIEW_BUTTON_PAN))
            beginPan(CharacterEditorSetting.FLAT_VIEW_BUTTON_PAN);
        else if (editorInputSystem.isHandHeld()
                && editorInputSystem.isViewClicked(CharacterEditorSetting.FLAT_VIEW_BUTTON_HAND))
            beginPan(CharacterEditorSetting.FLAT_VIEW_BUTTON_HAND);

        if (panning && !rawInputHandle.isButtonHeld(panButton))
            this.panning = false;

        if (panning) {
            this.centerU -= (mouseX - lastMouseX) / pixelsPerUnit;
            this.centerV -= (mouseY - lastMouseY) / pixelsPerUnit;
        }

        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
    }

    private void beginPan(int button) {

        this.panning = true;
        this.moved = true;
        this.panButton = button;
        this.lastMouseX = editorInputSystem.getRawInputHandle().getMouseX();
        this.lastMouseY = editorInputSystem.getRawInputHandle().getMouseY();
    }

    private void resolveMapping(WindowInstance windowInstance) {

        float scaleX = (float) (pixelsPerUnit * EngineSetting.CLIP_SPACE_SPAN / windowInstance.getWidth());
        float scaleY = (float) (pixelsPerUnit * EngineSetting.CLIP_SPACE_SPAN / windowInstance.getHeight());

        uvToClip.set(scaleX, scaleY, (float) -centerU * scaleX, (float) -centerV * scaleY);
    }

    // Conversion — window pixels, y up, to UV and back \\

    public double screenToU(float screenX) {
        return centerU + (screenX - context.getWindow().getWidth() * EngineSetting.HALF_DOUBLE) / pixelsPerUnit;
    }

    public double screenToV(float screenY) {
        return centerV + (screenY - context.getWindow().getHeight() * EngineSetting.HALF_DOUBLE) / pixelsPerUnit;
    }

    public float uToScreen(double u) {
        return (float) ((u - centerU) * pixelsPerUnit + context.getWindow().getWidth() * EngineSetting.HALF_DOUBLE);
    }

    public float vToScreen(double v) {
        return (float) ((v - centerV) * pixelsPerUnit + context.getWindow().getHeight() * EngineSetting.HALF_DOUBLE);
    }

    // Accessible \\

    public Vector4 getUVToClip() {
        return uvToClip;
    }

    public boolean isPanning() {
        return panning;
    }
}
