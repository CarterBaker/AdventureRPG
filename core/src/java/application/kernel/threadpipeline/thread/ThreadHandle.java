package application.kernel.threadpipeline.thread;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class ThreadHandle extends HandlePackage {

    /*
     * Wraps a named ExecutorService with an in-flight task budget. Callers
     * check hasCapacity() before dispatching per-frame work so a saturated pool
     * stalls new dispatch instead of growing an unbounded backlog; a capacity
     * of zero or less disables the check. Busy time and completed tasks are
     * counted for the profiler.
     */

    // Internal
    private String threadName;
    private int threadSize;
    private ExecutorService executor;

    // Backpressure
    private int inFlightCapacity;
    private AtomicInteger inFlightCount;

    // Load
    private AtomicLong busyNanos;
    private AtomicLong completedTasks;

    // Internal \\

    @Override
    protected void create() {

        // Backpressure
        this.inFlightCount = new AtomicInteger(0);

        // Load
        this.busyNanos = new AtomicLong(0L);
        this.completedTasks = new AtomicLong(0L);
    }

    public void constructor(
            String threadName,
            int threadSize,
            ExecutorService executor) {

        // Internal
        this.threadName = threadName;
        this.threadSize = threadSize;
        this.executor = executor;
    }

    public void configureBackpressure(int inFlightCapacity) {
        this.inFlightCapacity = inFlightCapacity;
    }

    public void dispose() {
        if (executor != null && !executor.isShutdown()) {

            executor.shutdown();

            try {
                if (!executor.awaitTermination(EngineSetting.THREAD_SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    executor.shutdownNow();
            }
            catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    // Backpressure \\

    public boolean hasCapacity() {
        return inFlightCapacity <= 0 || inFlightCount.get() < inFlightCapacity;
    }

    public void beginTask() {
        inFlightCount.incrementAndGet();
    }

    public void endTask(long taskNanos) {

        inFlightCount.decrementAndGet();
        busyNanos.addAndGet(taskNanos);
        completedTasks.incrementAndGet();
    }

    public int getInFlightCount() {
        return inFlightCount.get();
    }

    // Accessible \\

    public long getBusyNanos() {
        return busyNanos.get();
    }

    public long getCompletedTasks() {
        return completedTasks.get();
    }

    public String getThreadName() {
        return threadName;
    }

    public int getThreadSize() {
        return threadSize;
    }

    public ExecutorService getExecutor() {
        return executor;
    }
}