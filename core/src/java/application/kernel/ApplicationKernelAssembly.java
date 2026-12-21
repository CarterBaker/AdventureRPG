package application.kernel;

import application.kernel.frameratepipeline.FrameRatePipeline;
import application.kernel.inputpipeline.InputPipeline;
import application.kernel.kernelpipeline.KernelPipeline;
import application.kernel.profilerpipeline.ProfilerPipeline;
import application.kernel.threadpipeline.ThreadPipeline;
import application.kernel.windowpipeline.WindowPipeline;
import engine.root.AssemblyPackage;

public class ApplicationKernelAssembly extends AssemblyPackage {

    /*
     * Creates and owns all kernel pipelines in dependency order.
     * Thread infrastructure is registered before windowing since
     * the window manager may depend on async execution, the native
     * kernels beside it since worker threads call them, and the
     * profiler last, since it reads the thread pools and kernels.
     */

    // Internal \\

    @Override
    protected void create() {

        create(ThreadPipeline.class);
        create(KernelPipeline.class);
        create(WindowPipeline.class);
        create(InputPipeline.class);
        create(FrameRatePipeline.class);
        create(ProfilerPipeline.class);
    }
}