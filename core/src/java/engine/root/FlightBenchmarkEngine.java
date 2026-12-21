package engine.root;

import application.bootstrap.ApplicationBootstrapAssembly;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.kernel.ApplicationKernelAssembly;
import application.kernel.kernelpipeline.kernelmanager.KernelManager;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import application.runtime.benchmark.FlightBenchmarkContext;

public class FlightBenchmarkEngine extends EnginePackage {

    /*
     * The frame-time benchmark engine. Registers the same kernel and bootstrap assemblies as the game, pairs its
     * hidden main window with FlightBenchmarkContext, which plays the game and flies its camera along a fixed line,
     * and draws every frame as the game does. Once it has shut down it hands back the flight's report.
     */

    // Runtime
    private FlightBenchmarkContext flightBenchmarkContext;

    // Render
    private WindowManager windowManager;
    private RenderManager renderManager;

    // Kernels
    private KernelManager kernelManager;

    // Kernel \\

    @Override
    protected void kernel() {
        create(ApplicationKernelAssembly.class);
    }

    // Bootstrap \\

    @Override
    protected void bootstrap() {
        create(ApplicationBootstrapAssembly.class);
    }

    // Get \\

    @Override
    protected void get() {

        // Render
        this.windowManager = get(WindowManager.class);
        this.renderManager = get(RenderManager.class);

        // Kernels
        this.kernelManager = get(KernelManager.class);
    }

    // Awake \\

    @Override
    protected void awake() {
        this.flightBenchmarkContext = createContext(FlightBenchmarkContext.class, windowManager.getMainWindow());
    }

    // Draw \\

    @Override
    protected void draw() {
        renderManager.draw();
    }

    // Accessible \\

    public String getReport() {
        return flightBenchmarkContext.getReport();
    }

    public int getKernelCpuLevel() {
        return kernelManager.getCpuLevel();
    }
}
