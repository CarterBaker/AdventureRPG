package engine.root;

import application.bootstrap.ApplicationBootstrapAssembly;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.kernel.ApplicationKernelAssembly;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.EditorBootstrapAssembly;
import editor.runtime.EditorMainWindowContext;

public class EditorEngine extends EnginePackage {

    /*
     * The editor engine. Registers the application kernel and the application
     * and editor bootstrap assemblies, pairs the main window with
     * EditorMainWindowContext, and in draw() flushes the main window.
     */

    // Render
    private WindowManager windowManager;
    private RenderManager renderManager;

    // Kernel \\

    @Override
    protected void kernel() {
        create(ApplicationKernelAssembly.class);
    }

    // Bootstrap \\

    @Override
    protected void bootstrap() {

        // Bootstrap
        create(ApplicationBootstrapAssembly.class);
        create(EditorBootstrapAssembly.class);
    }

    // Get \\

    @Override
    protected void get() {

        // Render
        this.windowManager = get(WindowManager.class);
        this.renderManager = get(RenderManager.class);
    }

    // Awake \\

    @Override
    protected void awake() {
        createContext(EditorMainWindowContext.class, windowManager.getMainWindow());
    }

    // Draw \\

    @Override
    protected void draw() {
        renderManager.draw();
    }
}