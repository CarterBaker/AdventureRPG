package editor.bootstrap.tabpipeline.tabdragmanager;

import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.docklayoutsystem.DockLayoutSystem;
import editor.bootstrap.tabpipeline.docknode.DockNodeStruct;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import editor.bootstrap.tabpipeline.util.DropTargetStruct;
import editor.bootstrap.tabpipeline.util.DropZone;
import editor.bootstrap.tabpipeline.util.TabDragLayoutStruct;
import engine.input.Buttons;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TabDragManager extends ManagerPackage {

    /*
     * Owns the tab press and drag lifecycle. A pressed tab let go before the
     * cursor moves past the drag threshold is a click and is shown in its
     * stack. Past the threshold the drag latches: the tab leaves the BSP and
     * floats to the front, and each frame it follows the cursor while the drop
     * target and zone resolve from the hovered OS window, previewed by a zone
     * ghost. Every drop routes through TabManager, splitting off beside a
     * leaf, stacking into it, or opening a new window.
     */
    // Internal
    private WindowManager windowManager;
    private MenuManager menuManager;
    private TabManager tabManager;
    private InputManager inputManager;
    private DockLayoutSystem dockLayoutSystem;
    private TabDragLayoutStruct tabDragLayoutStruct;

    // Press
    private TabHandle pressedTabHandle;
    private float pressX;
    private float pressY;

    // Drag
    private TabHandle draggedTabHandle;
    private DropTargetStruct lastTargetDropTargetStruct;

    // Zone Ghost
    private MenuInstance zoneGhostMenuInstance;

    // Internal \\

    @Override
    protected void create() {
        this.tabDragLayoutStruct = new TabDragLayoutStruct();
    }

    @Override
    protected void get() {

        this.windowManager = get(WindowManager.class);
        this.menuManager = get(MenuManager.class);
        this.tabManager = get(TabManager.class);
        this.inputManager = get(InputManager.class);
        this.dockLayoutSystem = get(DockLayoutSystem.class);
    }

    @Override
    protected void update() {

        if (pressedTabHandle != null) {
            updatePress();
            return;
        }

        if (draggedTabHandle == null)
            return;

        if (!draggedTabHandle.isOpen()) {
            clearState();
            return;
        }

        WindowInstance sourceOsWindowInstance = draggedTabHandle.getTabContext().getWindow().getGLWindow();

        if (inputManager.getRawInput(sourceOsWindowInstance).isMouseReleased(Buttons.LEFT)) {
            executeDrop();
            return;
        }

        updateDraggedTab(sourceOsWindowInstance);

        DropTargetStruct dropTargetStruct = resolveDropTarget();

        updateZoneGhost(dropTargetStruct);
        lastTargetDropTargetStruct = dropTargetStruct;
    }

    // Entry Point \\

    public void onTabPressed(TabHandle tabHandle) {

        if (tabHandle == null || pressedTabHandle != null || draggedTabHandle != null)
            return;

        WindowInstance osWindowInstance = tabHandle.getTabContext().getWindow().getGLWindow();

        if (!inputManager.getRawInput(osWindowInstance).isMouseDown(Buttons.LEFT))
            return;

        pressedTabHandle = tabHandle;
        pressX = inputManager.getGlobalMouseX(osWindowInstance);
        pressY = inputManager.getGlobalMouseY(osWindowInstance);
    }

    // Press \\

    private void updatePress() {

        TabHandle tabHandle = pressedTabHandle;

        if (!tabHandle.isOpen()) {
            pressedTabHandle = null;
            return;
        }

        WindowInstance osWindowInstance = tabHandle.getTabContext().getWindow().getGLWindow();

        if (!inputManager.getRawInput(osWindowInstance).isMouseDown(Buttons.LEFT)) {
            pressedTabHandle = null;
            tabManager.activateTab(tabHandle);
            return;
        }

        float dx = inputManager.getGlobalMouseX(osWindowInstance) - pressX;
        float dy = inputManager.getGlobalMouseY(osWindowInstance) - pressY;
        float threshold = TabSetting.TAB_DRAG_THRESHOLD;

        if (dx * dx + dy * dy < threshold * threshold)
            return;

        pressedTabHandle = null;
        latchDrag(tabHandle, osWindowInstance);
    }

    // Drag Start \\

    private void latchDrag(TabHandle tabHandle, WindowInstance osWindowInstance) {

        draggedTabHandle = tabHandle;
        tabHandle.getTabContext().bringToFront();
        tabHandle.getTabContext().undock();
        dockLayoutSystem.removeTab(osWindowInstance, tabHandle);
        tabManager.pushRects();
        updateDraggedTab(osWindowInstance);
    }

    // Drag Tracking \\

    private void updateDraggedTab(WindowInstance osWindowInstance) {
        draggedTabHandle.getTabContext().placeAt(
                inputManager.getGlobalMouseX(osWindowInstance),
                inputManager.getGlobalMouseY(osWindowInstance),
                TabSetting.TAB_DRAG_PREVIEW_W,
                TabSetting.TAB_DRAG_PREVIEW_H);
    }

    // Zone Ghost \\

    private void updateZoneGhost(DropTargetStruct dropTargetStruct) {

        if (dropTargetStruct != null && dropTargetStruct.matches(lastTargetDropTargetStruct))
            return;

        DockNodeStruct leafDockNodeStruct = dropTargetStruct != null ? dropTargetStruct.getLeaf() : null;

        if (zoneGhostMenuInstance != null
                && (leafDockNodeStruct == null
                || zoneGhostMenuInstance.getWindow().getGLWindow() != dropTargetStruct.getWindow()))
            closeZoneGhost();

        if (leafDockNodeStruct == null)
            return;

        if (zoneGhostMenuInstance == null)
            zoneGhostMenuInstance = menuManager.openMenuWindow(TabSetting.MENU_TAB_GHOST, dropTargetStruct.getWindow());

        DropZone zone = dropTargetStruct.getZone();

        zoneGhostMenuInstance.getWindow().place(
                tabDragLayoutStruct.zoneX(leafDockNodeStruct.getX(), leafDockNodeStruct.getW(), zone),
                tabDragLayoutStruct.zoneY(leafDockNodeStruct.getY(), leafDockNodeStruct.getH(), zone),
                tabDragLayoutStruct.zoneW(leafDockNodeStruct.getW(), zone),
                tabDragLayoutStruct.zoneH(leafDockNodeStruct.getH(), zone));
    }

    private void closeZoneGhost() {

        menuManager.closeMenuWindow(zoneGhostMenuInstance);
        zoneGhostMenuInstance = null;
    }

    // Drop Resolution \\

    private DropTargetStruct resolveDropTarget() {

        WindowInstance osWindowInstance = resolveHoveredOsWindow();

        if (osWindowInstance == null)
            return null;

        float localX = inputManager.getGlobalMouseX(osWindowInstance);
        float localY = inputManager.getGlobalMouseY(osWindowInstance);
        DockNodeStruct leafDockNodeStruct = dockLayoutSystem.findLeafAt(osWindowInstance, localX, localY);
        DropZone zone = leafDockNodeStruct != null ? classifyZone(leafDockNodeStruct, localX, localY) : null;

        return new DropTargetStruct(osWindowInstance, leafDockNodeStruct, zone);
    }

    private WindowInstance resolveHoveredOsWindow() {

        ObjectArrayList<WindowInstance> hoveredWindows = windowManager.getHoveredWindows();

        for (int i = 0; i < hoveredWindows.size(); i++) {
            WindowInstance windowInstance = hoveredWindows.get(i);

            if (windowInstance.hasNativeHandle())
                return windowInstance;
        }

        return null;
    }

    private DropZone classifyZone(DockNodeStruct leafDockNodeStruct, float localX, float localY) {

        float relX = (localX - leafDockNodeStruct.getX()) / leafDockNodeStruct.getW();
        float relY = (localY - leafDockNodeStruct.getY()) / leafDockNodeStruct.getH();
        float edge = TabSetting.TAB_DRAG_EDGE_FRACTION;

        if (relX < edge)
            return DropZone.LEFT;

        if (relX > 1f - edge)
            return DropZone.RIGHT;

        if (relY < edge)
            return DropZone.TOP;

        if (relY > 1f - edge)
            return DropZone.BOTTOM;

        return DropZone.CENTER;
    }

    // Drop Execution \\

    private void executeDrop() {

        TabHandle tabHandle = draggedTabHandle;
        DropTargetStruct dropTargetStruct = lastTargetDropTargetStruct;

        clearState();

        if (dropTargetStruct != null)
            tabManager
                    .dockTab(tabHandle, dropTargetStruct.getWindow(), dropTargetStruct.getLeaf(),
                    dropTargetStruct.getZone());
        else
            tabManager.openSecondaryWindowForTab(tabHandle);

        windowManager.setFocusedWindow(tabHandle.getWindow());
    }

    // State Cleanup \\

    private void clearState() {

        closeZoneGhost();
        pressedTabHandle = null;
        draggedTabHandle = null;
        lastTargetDropTargetStruct = null;
    }
}
