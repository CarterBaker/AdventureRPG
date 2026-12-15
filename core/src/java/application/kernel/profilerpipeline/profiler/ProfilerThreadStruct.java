package application.kernel.profilerpipeline.profiler;

import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.StructPackage;

public class ProfilerThreadStruct extends StructPackage {

    /*
     * The load of one named thread pool, read each frame from the busy time
     * and completed task count its ThreadHandle keeps: milliseconds of work
     * finished per frame, how full its workers ran, and how many tasks it
     * completed and holds in flight.
     */

    // Internal
    private final ThreadHandle threadHandle;

    // Baseline
    private long lastBusyNanos;
    private long lastCompletedTasks;

    // Samples
    private final ProfilerSampleStruct busyMillisProfilerSampleStruct;
    private final ProfilerSampleStruct utilizationProfilerSampleStruct;
    private final ProfilerSampleStruct completedTasksProfilerSampleStruct;
    private final ProfilerSampleStruct inFlightProfilerSampleStruct;

    // Constructor \\

    public ProfilerThreadStruct(ThreadHandle threadHandle, int historyFrames) {

        // Internal
        this.threadHandle = threadHandle;

        // Baseline
        this.lastBusyNanos = threadHandle.getBusyNanos();
        this.lastCompletedTasks = threadHandle.getCompletedTasks();

        // Samples
        String name = threadHandle.getThreadName();

        this.busyMillisProfilerSampleStruct = new ProfilerSampleStruct(name, historyFrames);
        this.utilizationProfilerSampleStruct = new ProfilerSampleStruct(name, historyFrames);
        this.completedTasksProfilerSampleStruct = new ProfilerSampleStruct(name, historyFrames);
        this.inFlightProfilerSampleStruct = new ProfilerSampleStruct(name, historyFrames);
    }

    // Frame \\

    public void sample(float frameMillis, float nanosPerMilli) {

        long busyNanos = threadHandle.getBusyNanos();
        long completed = threadHandle.getCompletedTasks();
        float busy = (busyNanos - lastBusyNanos) / nanosPerMilli;
        float capacity = frameMillis * Math.max(1, threadHandle.getThreadSize());

        busyMillisProfilerSampleStruct.set(busy);
        utilizationProfilerSampleStruct.set(capacity > 0f ? Math.min(1f, busy / capacity) : 0f);
        completedTasksProfilerSampleStruct.set(completed - lastCompletedTasks);
        inFlightProfilerSampleStruct.set(threadHandle.getInFlightCount());

        this.lastBusyNanos = busyNanos;
        this.lastCompletedTasks = completed;
    }

    public void commit(long frameIndex, boolean capturing) {

        busyMillisProfilerSampleStruct.commit(frameIndex, capturing);
        utilizationProfilerSampleStruct.commit(frameIndex, capturing);
        completedTasksProfilerSampleStruct.commit(frameIndex, capturing);
        inFlightProfilerSampleStruct.commit(frameIndex, capturing);
    }

    public void resetCapture() {

        busyMillisProfilerSampleStruct.resetCapture();
        utilizationProfilerSampleStruct.resetCapture();
        completedTasksProfilerSampleStruct.resetCapture();
        inFlightProfilerSampleStruct.resetCapture();
    }

    // Accessible \\

    public String getName() {
        return threadHandle.getThreadName();
    }

    public int getThreadSize() {
        return threadHandle.getThreadSize();
    }

    public ProfilerSampleStruct getBusyMillis() {
        return busyMillisProfilerSampleStruct;
    }

    public ProfilerSampleStruct getUtilization() {
        return utilizationProfilerSampleStruct;
    }

    public ProfilerSampleStruct getCompletedTasks() {
        return completedTasksProfilerSampleStruct;
    }

    public ProfilerSampleStruct getInFlight() {
        return inFlightProfilerSampleStruct;
    }
}
