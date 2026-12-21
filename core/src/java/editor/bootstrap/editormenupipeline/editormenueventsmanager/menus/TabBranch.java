package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.bootstrap.shaderpipeline.sprite.SpriteHandle;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.tabpipeline.docklayoutsystem.DockLayoutSystem;
import editor.bootstrap.tabpipeline.docknode.DockNodeStruct;
import editor.bootstrap.tabpipeline.tabdragmanager.TabDragManager;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import engine.input.Buttons;
import engine.root.BranchPackage;

public class TabBranch extends BranchPackage {

    /*
     * Menu callbacks for tab chrome. Every gesture receives the window it
     * happened on from ElementHitSystem. Frame drags resize the BSP divider
     * found under the press and persist the ratio on release; presses on a
     * strip entry or the toolbar behind it hand that tab to TabDragManager,
     * which shows it on a click and moves it on a drag; strip close buttons
     * name the tab they close; hover callbacks keep the resize cursor in sync.
     */

    // Internal
    private TabManager tabManager;
    private InputManager inputManager;
    private SpriteManager spriteManager;
    private DockLayoutSystem dockLayoutSystem;
    private TabDragManager tabDragManager;

    // Cursor sprites
    private SpriteHandle spriteHandle;
    private SpriteHandle cursorResizeVSpriteHandle;

    // Divider drag state
    private DockNodeStruct dockNodeStruct;
    private DockNodeStruct dragNodeDockNodeStruct;
    private WindowInstance windowInstance;
    private boolean isDividerDrag;

    // Internal \\

    @Override
    protected void get() {

        this.tabManager = get(TabManager.class);
        this.inputManager = get(InputManager.class);
        this.spriteManager = get(SpriteManager.class);
        this.dockLayoutSystem = get(DockLayoutSystem.class);
        this.tabDragManager = get(TabDragManager.class);
    }

    @Override
    protected void awake() {

        this.spriteHandle = spriteManager.getSpriteHandleFromSpriteName(EditorMenuSetting.CURSOR_RESIZE_H);
        this.cursorResizeVSpriteHandle = spriteManager.getSpriteHandleFromSpriteName(EditorMenuSetting.CURSOR_RESIZE_V);
    }

    @Override
    protected void update() {
        if (isDividerDrag && inputManager.getRawInput(windowInstance.getGLWindow()).isMouseReleased(Buttons.LEFT))
            endDividerDrag();
    }

    // Tab Events \\

    public void closeTab(String tabTitle) {
        if (tabManager.hasTab(tabTitle))
            tabManager.requestCloseTab(tabManager.getTabHandleFromTabName(tabTitle));
    }

    public void onTabFrameHover(WindowInstance windowInstance) {

        float mouseX = inputManager.getHoverMouseX(windowInstance);
        float mouseY = inputManager.getHoverMouseY(windowInstance);
        float localX = windowInstance.getCompositeX() + mouseX;
        float localY = windowInstance.getCompositeY() + mouseY;

        dockNodeStruct = dockLayoutSystem.findDividerAt(windowInstance.getGLWindow(), localX, localY);

        if (dockNodeStruct != null) {
            inputManager.setCursorSprite(dockNodeStruct.isSplitHorizontal() ? cursorResizeVSpriteHandle : spriteHandle);
            return;
        }

        checkResizeCursor(windowInstance, mouseX, mouseY);
    }

    public void onTabFrameHoverExit() {

        dockNodeStruct = null;
        inputManager.clearCursor();
    }

    public void onTabFrameDrag(WindowInstance windowWindowInstance) {

        if (!isDividerDrag) {

            if (dockNodeStruct == null)
                return;

            dragNodeDockNodeStruct = dockNodeStruct;

            windowInstance = windowWindowInstance;
            isDividerDrag = true;
        }

        boolean released = inputManager.getRawInput(windowInstance.getGLWindow()).isMouseReleased(Buttons.LEFT);

        handleDividerDrag(released);
    }

    public void onTabStripDrag(String tabTitle) {
        if (tabManager.hasTab(tabTitle))
            tabDragManager.onTabPressed(tabManager.getTabHandleFromTabName(tabTitle));
    }

    public void onTabToolbarDrag(WindowInstance windowInstance) {
        tabDragManager.onTabPressed(tabManager.getTabHandleForWindow(windowInstance));
    }

    // Divider Drag \\

    private void handleDividerDrag(boolean released) {

        if (released) {
            endDividerDrag();
            return;
        }

        if (dragNodeDockNodeStruct == null)
            return;

        float localX = windowInstance.getCompositeX() + inputManager.getHoverMouseX(windowInstance);
        float localY = windowInstance.getCompositeY() + inputManager.getHoverMouseY(windowInstance);

        float ratio = dragNodeDockNodeStruct.isSplitHorizontal()
                ? (localY - dragNodeDockNodeStruct.getY()) / dragNodeDockNodeStruct.getH()
                : (localX - dragNodeDockNodeStruct.getX()) / dragNodeDockNodeStruct.getW();

        dockLayoutSystem.setSplitRatio(dragNodeDockNodeStruct, ratio);
        tabManager.pushRects();
    }

    private void endDividerDrag() {

        dragNodeDockNodeStruct = null;
        windowInstance = null;
        isDividerDrag = false;
        tabManager.notifyLayoutChanged();
    }

    // Resize Cursor \\

    private void checkResizeCursor(WindowInstance windowInstance, float mouseX, float mouseY) {

        float w = windowInstance.getWidth();
        float h = windowInstance.getHeight();
        float t = EditorMenuSetting.RESIZE_EDGE_TOLERANCE;

        boolean onHEdge = mouseX <= t || mouseX >= w - t;
        boolean onVEdge = mouseY <= t || mouseY >= h - t;

        if (onHEdge)
            inputManager.setCursorSprite(spriteHandle);
        else if (onVEdge)
            inputManager.setCursorSprite(cursorResizeVSpriteHandle);
        else
            inputManager.clearCursor();
    }
}