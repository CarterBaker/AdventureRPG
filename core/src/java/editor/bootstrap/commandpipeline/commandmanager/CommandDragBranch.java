package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.runtime.dev.DevContext;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CommandDragBranch extends BranchPackage {

    /*
     * Carries a command picked up in a command console — an item tile's give
     * command — across every window until the button is let go, read from the
     * window the press started in, the same one ElementHitSystem latched the
     * drag on. A ghost naming what is carried follows the cursor over
     * whichever OS window it is in. Letting go over a Dev window runs the
     * command in that window alone, with the cursor still where it was
     * dropped; letting go over the element it was picked up from runs it on
     * every Dev window, exactly as a click would; anywhere else drops it.
     */

    // Internal
    private WindowManager windowManager;
    private InputManager inputManager;
    private MenuManager menuManager;
    private CommandManager commandManager;

    // Drag
    private String draggedCommandLine;
    private String draggedLabel;
    private WindowInstance sourceWindowInstance;
    private ElementInstance sourceElementInstance;

    // Ghost
    private MenuInstance ghostMenuInstance;

    // Internal \\

    @Override
    protected void get() {

        this.windowManager = get(WindowManager.class);
        this.inputManager = get(InputManager.class);
        this.menuManager = get(MenuManager.class);
        this.commandManager = get(CommandManager.class);
    }

    @Override
    protected void update() {

        if (draggedCommandLine == null)
            return;

        if (!windowManager.getWindows().contains(sourceWindowInstance)) {
            clearState();
            return;
        }

        if (!inputManager.getRawInput(sourceWindowInstance).isMouseDown(CommandSetting.COMMAND_DRAG_BUTTON)) {
            drop();
            return;
        }

        updateGhost();
    }

    // Entry Point \\

    void dragCommand(String commandLine, String label, WindowInstance windowInstance, ElementInstance elementInstance) {

        if (draggedCommandLine != null)
            return;

        this.draggedCommandLine = commandLine;
        this.draggedLabel = label;
        this.sourceWindowInstance = windowInstance;
        this.sourceElementInstance = elementInstance;
    }

    // Ghost \\

    private void updateGhost() {

        WindowInstance osWindowInstance = resolveHoveredOsWindow();

        if (ghostMenuInstance != null
                && (osWindowInstance == null || ghostMenuInstance.getWindow().getGLWindow() != osWindowInstance))
            closeGhost();

        if (osWindowInstance == null)
            return;

        if (ghostMenuInstance == null) {
            ghostMenuInstance = menuManager.openMenuWindow(CommandSetting.MENU_COMMAND_DRAG_GHOST, osWindowInstance);
            ghostMenuInstance.getEntryPoint(CommandSetting.ENTRY_COMMAND_DRAG_GHOST_LABEL).setFontText(draggedLabel);
        }

        ghostMenuInstance.getWindow().place(
                inputManager.getGlobalMouseX(osWindowInstance) + CommandSetting.COMMAND_DRAG_GHOST_OFFSET,
                inputManager.getGlobalMouseY(osWindowInstance) - CommandSetting.COMMAND_DRAG_GHOST_OFFSET
                        - CommandSetting.COMMAND_DRAG_GHOST_H,
                CommandSetting.COMMAND_DRAG_GHOST_W,
                CommandSetting.COMMAND_DRAG_GHOST_H);
    }

    private void closeGhost() {

        menuManager.closeMenuWindow(ghostMenuInstance);
        ghostMenuInstance = null;
    }

    // Drop \\

    private void drop() {

        String commandLine = draggedCommandLine;
        WindowInstance targetWindowInstance = resolveHoveredContentWindow();
        boolean overSource = targetWindowInstance == sourceWindowInstance && isOverSourceElement();

        clearState();

        if (targetWindowInstance != null && targetWindowInstance.getContext() instanceof DevContext devContext) {
            commandManager.executeCommand(commandLine, devContext);
            return;
        }

        if (overSource)
            commandManager.executeCommand(commandLine);
    }

    private void clearState() {

        if (ghostMenuInstance != null)
            closeGhost();

        this.draggedCommandLine = null;
        this.draggedLabel = null;
        this.sourceWindowInstance = null;
        this.sourceElementInstance = null;
    }

    // Targets \\

    private WindowInstance resolveHoveredOsWindow() {

        ObjectArrayList<WindowInstance> hoveredWindows = windowManager.getHoveredWindows();

        for (int i = 0; i < hoveredWindows.size(); i++)
            if (hoveredWindows.get(i).hasNativeHandle())
                return hoveredWindows.get(i);

        return null;
    }

    private WindowInstance resolveHoveredContentWindow() {

        ObjectArrayList<WindowInstance> hoveredWindows = windowManager.getHoveredWindows();

        for (int i = 0; i < hoveredWindows.size(); i++)
            if (hoveredWindows.get(i).hasContext())
                return hoveredWindows.get(i);

        return null;
    }

    private boolean isOverSourceElement() {

        float x = inputManager.getHoverMouseX(sourceWindowInstance);
        float y = inputManager.getHoverMouseY(sourceWindowInstance);

        return x >= sourceElementInstance.getComputedLeft()
                && x <= sourceElementInstance.getComputedLeft() + sourceElementInstance.getComputedW()
                && y >= sourceElementInstance.getComputedTop()
                && y <= sourceElementInstance.getComputedTop() + sourceElementInstance.getComputedH();
    }
}
