package editor.bootstrap.toolpipeline.toolmanager;

import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.tool.ToolOptionStruct;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import engine.input.Buttons;
import engine.input.Keys;
import engine.root.SystemPackage;

public class EditorInputSystem extends SystemPackage {

    /*
     * Raw input for an editor tool context, written first each frame. The pointer is over the view while it is over
     * this window and none of the window's own menu elements are under it, which is all the wheel needs, so an
     * inactive view still zooms; it is active, and clicks count, only while the window is also the active one, and
     * never the click a menu element took. The press that activates a tab makes it active that same frame, so it
     * acts inside it. A tool that acts on a click claims its button for that frame, so the view camera, which reads
     * input late, leaves that press to the tool, and a tool that takes the wheel (a transform resizing its
     * proportional radius) claims it the same way, so the view does not zoom; claims clear every frame. While the
     * window's tool is the Hand, which only moves the view, no tool sees a click: every press is the view's, read
     * through isViewClicked(). An option pulled by its key (a brush's size or strength, as Blender's F pulls them)
     * follows the pointer from side to side here: the tools see the pointer at rest where the pull began, so the
     * brush grows and shrinks in place, until a click or Enter keeps the value or a right click or Escape puts it
     * back.
     */

    // Internal
    private InputManager inputManager;
    private WindowManager windowManager;
    private ActiveWindowManager activeWindowManager;
    private ElementHitSystem elementHitSystem;
    private ToolManager toolManager;
    private ShortcutManager shortcutManager;

    // Raw Input
    private RawInputHandle rawInputHandle;

    // Claim
    private int claimedButtons;
    private boolean wheelClaimed;

    // Pull
    private ToolCanvas pulledCanvas;
    private ToolOption pulledOption;
    private float pullX;
    private float pullY;
    private float pullValue;

    // Internal \\

    @Override
    protected void create() {
        this.rawInputHandle = create(RawInputHandle.class);
    }

    @Override
    protected void get() {

        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
        this.toolManager = get(ToolManager.class);
        this.shortcutManager = get(ShortcutManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        inputManager.writeRawInput(rawInputHandle, windowInstance);
        claimedButtons = 0;
        wheelClaimed = false;

        ToolOption requested = toolManager.takePulledOption(windowInstance);

        if (requested != null && pulledOption == null && isPointerOver())
            beginPull(requested);
        else if (pulledOption != null)
            updatePull();
    }

    // Pull \\

    private void beginPull(ToolOption option) {

        this.pulledCanvas = toolManager.getWindowCanvas(context.getWindow());
        this.pulledOption = option;
        this.pullX = rawInputHandle.getMouseX();
        this.pullY = rawInputHandle.getMouseY();
        this.pullValue = toolManager.getOption(pulledCanvas, option);
        shortcutManager.holdGesture(context.getWindow());
        rawInputHandle.hold(pullX, pullY);
    }

    private void updatePull() {

        ToolOptionStruct toolOptionStruct = pulledCanvas.findOption(pulledOption);
        float share = (rawInputHandle.getMouseX() - pullX) / ToolSetting.OPTION_PULL_PIXELS;
        boolean cancelled =
                rawInputHandle.isKeyClicked(Keys.ESCAPE) || rawInputHandle.isButtonClicked(Buttons.RIGHT)
                || toolManager.getWindowCanvas(context.getWindow()) != pulledCanvas;
        boolean kept =
                rawInputHandle.isKeyClicked(Keys.ENTER) || rawInputHandle.isKeyClicked(Keys.NUMPAD_ENTER)
                || rawInputHandle.isButtonClicked(Buttons.LEFT);

        toolManager.setOption(
                pulledCanvas,
                pulledOption,
                cancelled
                        ? pullValue
                        : toolOptionStruct.fromFraction(toolOptionStruct.toFraction(pullValue) + share));
        rawInputHandle.hold(pullX, pullY);

        if (cancelled || kept)
            endPull();
    }

    private void endPull() {

        this.pulledCanvas = null;
        this.pulledOption = null;
        shortcutManager.releaseGesture(context.getWindow());
    }

    // Claim \\

    public void claim(int button) {
        claimedButtons |= 1 << button;
    }

    public boolean isClaimed(int button) {
        return (claimedButtons & 1 << button) != 0;
    }

    public void claimWheel() {
        wheelClaimed = true;
    }

    public boolean isWheelClaimed() {
        return wheelClaimed;
    }

    public boolean takeClick(int button) {

        if (!isClicked(button))
            return false;

        claim(button);

        return true;
    }

    // Accessible \\

    public RawInputHandle getRawInputHandle() {
        return rawInputHandle;
    }

    public boolean isPointerOver() {

        WindowInstance windowInstance = context.getWindow();

        if (windowManager.getHoveredWindow() != windowInstance || elementHitSystem.isClickTaken())
            return false;

        MenuInstance menuInstance = elementHitSystem.getHoveredMenu();

        return menuInstance == null || menuInstance.getWindow() != windowInstance;
    }

    public boolean isPointerActive() {
        return pulledOption != null || activeWindowManager.isActive(context.getWindow()) && isPointerOver();
    }

    public boolean isPulling(ToolOption option) {
        return pulledOption == option;
    }

    public boolean isClicked(int button) {
        return !isHandHeld() && isViewClicked(button);
    }

    public boolean isViewClicked(int button) {
        return isPointerActive() && rawInputHandle.isButtonClicked(button);
    }

    public boolean isHandHeld() {
        return context instanceof ToolCanvasProvider provider
                && provider.getToolCanvas() != null
                && toolManager.getTool(provider.getToolCanvas()) == EditorTool.HAND;
    }
}
