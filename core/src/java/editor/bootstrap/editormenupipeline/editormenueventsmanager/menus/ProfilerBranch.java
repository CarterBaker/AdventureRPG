package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.command.ProfilerView;
import editor.runtime.profiler.ProfilerContext;
import engine.root.BranchPackage;

public class ProfilerBranch extends BranchPackage {

    /*
     * Menu event handlers for the profiler tab. Each action targets the
     * profiler paired with the window its button was clicked in.
     */

    // View Operations \\

    public void showOverview(WindowInstance windowInstance) {
        showView(windowInstance, ProfilerView.OVERVIEW);
    }

    public void showSystems(WindowInstance windowInstance) {
        showView(windowInstance, ProfilerView.SYSTEMS);
    }

    public void showGroups(WindowInstance windowInstance) {
        showView(windowInstance, ProfilerView.GROUPS);
    }

    public void showGpu(WindowInstance windowInstance) {
        showView(windowInstance, ProfilerView.GPU);
    }

    public void showThreads(WindowInstance windowInstance) {
        showView(windowInstance, ProfilerView.THREADS);
    }

    private void showView(WindowInstance windowInstance, ProfilerView view) {
        if (windowInstance.getContext() instanceof ProfilerContext profilerContext)
            profilerContext.showView(view);
    }

    // Capture Operations \\

    public void togglePause(WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof ProfilerContext profilerContext)
            profilerContext.togglePause();
    }

    public void capture(WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof ProfilerContext profilerContext)
            profilerContext.capture();
    }
}
