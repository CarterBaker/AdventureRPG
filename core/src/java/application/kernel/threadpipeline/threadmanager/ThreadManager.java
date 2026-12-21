package application.kernel.threadpipeline.threadmanager;

import java.util.concurrent.Future;

import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.EngineUtility;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectCollection;

public class ThreadManager extends ManagerPackage {

    /*
     * Owns every named thread pool and is the single dispatch point for async
     * work. executeAsync() tracks each task in flight for backpressure, times
     * it for the profiler, and carries the submitting context's crash boundary
     * onto the worker.
     */

    // Retrieval Mapping
    private Object2ObjectOpenHashMap<String, ThreadHandle> threadName2ThreadHandle;

    // Internal \\

    @Override
    protected void create() {

        create(ThreadLoader.class);
        this.threadName2ThreadHandle = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void awake() {
        EngineUtility.assignThreadManager(this);
    }

    @Override
    protected void dispose() {

        for (ThreadHandle handle : threadName2ThreadHandle.values())
            handle.dispose();

        threadName2ThreadHandle.clear();
    }

    // On-Demand Loading \\

    public void request(String resourceName) {
        ((ThreadLoader) internalLoader).request(resourceName);
    }

    // Thread Management \\

    void addThreadHandle(String threadName, ThreadHandle threadHandle) {
        threadName2ThreadHandle.put(threadName, threadHandle);
    }

    // Accessible \\

    public ThreadHandle getThreadHandleFromThreadName(String threadName) {

        ThreadHandle threadHandle = threadName2ThreadHandle.get(threadName);

        if (threadHandle == null) {

            request(threadName);
            threadHandle = threadName2ThreadHandle.get(threadName);

            if (threadHandle == null)
                throwException("[InternalThreadManager] Thread not found after load: \"" + threadName + "\"");
        }

        return threadHandle;
    }

    public Future<?> executeAsync(ThreadHandle threadHandle, Runnable task) {

        Runnable isolatedTask = internal.isolateAsync(task);

        threadHandle.beginTask();

        return threadHandle.getExecutor().submit(() -> {
            long start = System.nanoTime();

            try {
                isolatedTask.run();
            } finally {
                threadHandle.endTask(System.nanoTime() - start);
            }
        });
    }

    public ObjectCollection<ThreadHandle> getThreadHandles() {
        return threadName2ThreadHandle.values();
    }
}