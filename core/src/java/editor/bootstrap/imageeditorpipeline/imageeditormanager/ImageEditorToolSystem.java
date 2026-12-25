package editor.bootstrap.imageeditorpipeline.imageeditormanager;

import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.UVEditorViewSystem;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ImageEditorBranch;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageproject.ImageProjectInstance;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import engine.input.Keys;
import engine.root.SystemPackage;

public class ImageEditorToolSystem extends SystemPackage {

    /*
     * Reads the Image Editor's pointer for its tools: a press of the paint
     * button over the image begins the tool's work at the pixel under it,
     * dragging carries a stroke on and letting go ends it, unless the view
     * took the press to pan. Ctrl makes a stroke of the Brush erase, Alt
     * picks the colour under the pointer whatever the tool, and Shift paints
     * a straight line from where the last stroke ended. With no image open,
     * the press starts a new one. Pixels count from the image's top row, as
     * its rows are held; the view spans the image's longer side as one unit.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private UVEditorViewSystem uvEditorViewSystem;
    private ImageEditorManager imageEditorManager;
    private ImageEditorBranch imageEditorBranch;
    private ShortcutManager shortcutManager;

    // Shortcuts
    private int eraseStrokeShortcutID;
    private int lineStrokeShortcutID;
    private int pickColorShortcutID;

    // Stroke
    private boolean stroking;

    // Line
    private ImageProjectInstance lineImageProjectInstance;
    private int linePixelX;
    private int linePixelY;

    // Internal \\

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.uvEditorViewSystem = get(UVEditorViewSystem.class);
        this.imageEditorManager = get(ImageEditorManager.class);
        this.imageEditorBranch = get(ImageEditorBranch.class);
        this.shortcutManager = get(ShortcutManager.class);
    }

    @Override
    protected void start() {

        // Shortcuts
        this.eraseStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                ImageEditorSetting.SHORTCUT_ERASE_STROKE);
        this.lineStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                ImageEditorSetting.SHORTCUT_LINE_STROKE);
        this.pickColorShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                ImageEditorSetting.SHORTCUT_PICK_COLOR);
    }

    @Override
    protected void dispose() {
        finish();
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (stroking) {

            if (!imageEditorManager.hasActiveImage() || !rawInputHandle.isButtonHeld(ImageEditorSetting.BUTTON_PAINT)) {
                finish();
                return;
            }

            moveStroke(toPixelX(mouseX), toPixelY(mouseY));
            return;
        }

        if (imageEditorManager.armsStamp() && editorInputSystem.isPointerActive()
                && rawInputHandle.isKeyClicked(Keys.ESCAPE)) {
            imageEditorManager.disarmStamp();
            return;
        }

        if (uvEditorViewSystem.isPanning() || !editorInputSystem.isClicked(ImageEditorSetting.BUTTON_PAINT))
            return;

        editorInputSystem.claim(ImageEditorSetting.BUTTON_PAINT);

        if (!imageEditorManager.hasActiveImage()) {
            imageEditorBranch.newImage(context.getWindow());
            return;
        }

        press(toPixelX(mouseX), toPixelY(mouseY));
    }

    private void press(int pixelX, int pixelY) {

        if (isShortcutHeld(pickColorShortcutID)) {
            imageEditorManager.pickColor(pixelX, pixelY);
            return;
        }

        boolean line = isShortcutHeld(lineStrokeShortcutID) && imageEditorManager.isBrushTool()
                && lineImageProjectInstance == imageEditorManager.getActiveProject();

        this.stroking = true;
        imageEditorManager.beginStroke(
                line ? linePixelX : pixelX, line ? linePixelY : pixelY, isShortcutHeld(eraseStrokeShortcutID));
        moveStroke(pixelX, pixelY);
        this.lineImageProjectInstance = imageEditorManager.getActiveProject();
    }

    private void moveStroke(int pixelX, int pixelY) {

        imageEditorManager.continueStroke(pixelX, pixelY);
        this.linePixelX = pixelX;
        this.linePixelY = pixelY;
    }

    private boolean isShortcutHeld(int shortcutID) {
        return shortcutManager.isHeld(shortcutID, context.getWindow());
    }

    private void finish() {

        if (!stroking)
            return;

        imageEditorManager.endStroke();
        this.stroking = false;
    }

    // Conversion — window pixels, y up, to image pixels, rows top first \\

    private int toPixelX(float screenX) {
        return (int) Math.floor(uvEditorViewSystem.screenToU(screenX) * getSide());
    }

    private int toPixelY(float screenY) {

        ImageProjectInstance imageProjectInstance = imageEditorManager.getActiveProject();

        return (int) Math.floor(imageProjectInstance.getHeight() - uvEditorViewSystem.screenToV(screenY) * getSide());
    }

    private int getSide() {

        ImageProjectInstance imageProjectInstance = imageEditorManager.getActiveProject();

        return Math.max(imageProjectInstance.getWidth(), imageProjectInstance.getHeight());
    }
}
