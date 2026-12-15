package application.kernel.profilerpipeline.profiler;

import engine.root.StructPackage;

public class ProfilerGpuStruct extends StructPackage {

    /*
     * The GPU record of one labelled scope, a shader batch, a render target
     * pass or a whole window frame: the GPU milliseconds its timestamps
     * measured, and the draw calls and triangles submitted inside it on the
     * CPU. Times arrive a few frames late, once the GPU has finished them.
     */

    // Identity
    private final String label;

    // Samples
    private final ProfilerSampleStruct millisProfilerSampleStruct;
    private final ProfilerSampleStruct drawCallsProfilerSampleStruct;
    private final ProfilerSampleStruct trianglesProfilerSampleStruct;

    // Constructor \\

    public ProfilerGpuStruct(String label, int historyFrames) {

        // Identity
        this.label = label;

        // Samples
        this.millisProfilerSampleStruct = new ProfilerSampleStruct(label, historyFrames);
        this.drawCallsProfilerSampleStruct = new ProfilerSampleStruct(label, historyFrames);
        this.trianglesProfilerSampleStruct = new ProfilerSampleStruct(label, historyFrames);
    }

    // Frame \\

    public void commit(long frameIndex, boolean capturing) {

        millisProfilerSampleStruct.commit(frameIndex, capturing);
        drawCallsProfilerSampleStruct.commit(frameIndex, capturing);
        trianglesProfilerSampleStruct.commit(frameIndex, capturing);
    }

    public void resetCapture() {

        millisProfilerSampleStruct.resetCapture();
        drawCallsProfilerSampleStruct.resetCapture();
        trianglesProfilerSampleStruct.resetCapture();
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public ProfilerSampleStruct getMillis() {
        return millisProfilerSampleStruct;
    }

    public ProfilerSampleStruct getDrawCalls() {
        return drawCallsProfilerSampleStruct;
    }

    public ProfilerSampleStruct getTriangles() {
        return trianglesProfilerSampleStruct;
    }
}
