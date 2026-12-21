package application.kernel.kernelpipeline.kernel;

import java.util.concurrent.atomic.AtomicLong;

import engine.root.HandlePackage;

public class KernelHandle extends HandlePackage {

    /*
     * Wraps a resolved kernel's KernelData and counts the calls made to it and
     * the time they took, from any thread, until KernelManager drains both
     * into the profiler once a frame.
     */

    // Internal
    private KernelData kernelData;

    // Load
    private AtomicLong callCount;
    private AtomicLong busyNanos;

    // Internal \\

    @Override
    protected void create() {

        // Load
        this.callCount = new AtomicLong(0L);
        this.busyNanos = new AtomicLong(0L);
    }

    // Constructor \\

    public void constructor(KernelData kernelData) {
        this.kernelData = kernelData;
    }

    // Load \\

    public void recordCall(long callNanos) {

        callCount.incrementAndGet();
        busyNanos.addAndGet(callNanos);
    }

    public long drainCallCount() {
        return callCount.getAndSet(0L);
    }

    public long drainBusyNanos() {
        return busyNanos.getAndSet(0L);
    }

    // Accessible \\

    public String getKernelName() {
        return kernelData.getKernelName();
    }

    public int getKernelID() {
        return kernelData.getKernelID();
    }

    public String getSymbolName() {
        return kernelData.getSymbolName();
    }

    public long getFunctionAddress() {
        return kernelData.getFunctionAddress();
    }

    public String getCallsCounterName() {
        return kernelData.getCallsCounterName();
    }

    public String getMillisCounterName() {
        return kernelData.getMillisCounterName();
    }
}
