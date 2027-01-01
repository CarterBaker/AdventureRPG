package application.kernel.threadpipeline.threadmanager;

import java.io.File;

import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class ThreadLoader extends LoaderPackage {

    /*
     * Loads named thread pool definitions from ARPG. "size" is a fixed count or "auto", resolved against the
     * processor count, and the optional "maxInFlight" caps queued and running tasks, defaulting to a small multiple of
     * the thread count. The optional "priority", from 1 to 10 with 5 as the usual, has the system give way to a pool
     * or make it give way when the processor is full.
     */

    // Internal
    private File root;
    private ThreadManager internalThreadManager;
    private ThreadBuilder internalThreadBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> resourceName2File;
    private Object2ObjectOpenHashMap<String, String> threadName2ResourceName;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.THREAD_CATALOG_PATH);
        this.resourceName2File = new Object2ObjectOpenHashMap<>();
        this.threadName2ResourceName = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "[ThreadManager] The root folder could not be verified");

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String resourceName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            resourceName2File.put(resourceName, file);
            preRegisterThreadNames(file, resourceName);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.internalThreadBuilder = create(ThreadBuilder.class);
    }

    @Override
    protected void get() {
        this.internalThreadManager = get(ThreadManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        if (!arpg.has(EngineSetting.THREAD_KEY_THREADS))
            return;

        ArpgArrayStruct threads = ArpgUtility.validateArray(arpg, EngineSetting.THREAD_KEY_THREADS);

        for (int i = 0; i < threads.size(); i++) {
            ArpgObjectStruct threadDef = threads.get(i).getAsObject();
            String threadName = ArpgUtility.validateString(threadDef, EngineSetting.THREAD_KEY_NAME);
            int threadSize = resolveThreadSize(threadDef, threadName);
            int inFlightCapacity = resolveInFlightCapacity(threadDef, threadSize);
            ThreadHandle threadHandle = internalThreadBuilder.build(
                    threadName, threadSize, inFlightCapacity, resolvePriority(threadDef, threadName));

            internalThreadManager.addThreadHandle(threadName, threadHandle);
        }
    }

    // On-Demand \\

    void request(String threadName) {

        String resourceName = threadName2ResourceName.get(threadName);

        if (resourceName == null)
            throwException(
                    "[InternalLoadManager] On-demand thread load failed — no file found for thread: \""
                            + threadName + "\"");

        request(resourceName2File.get(resourceName));
    }

    // Pre-Registration \\

    private void preRegisterThreadNames(File file, String resourceName) {
        try {
            ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
            ArpgArrayStruct threads = arpg.getAsArray(EngineSetting.THREAD_KEY_THREADS);

            if (threads == null)
                return;

            for (int i = 0; i < threads.size(); i++) {
                ArpgObjectStruct threadDef = threads.get(i).getAsObject();

                if (!threadDef.has(EngineSetting.THREAD_KEY_NAME))
                    continue;

                String threadName = threadDef.get(EngineSetting.THREAD_KEY_NAME).getAsString();

                threadName2ResourceName.put(threadName, resourceName);
            }
        } catch (Exception e) {
            throwException("[ThreadManager] Failed to pre-register thread names from: " + file.getPath(), e);
        }
    }

    // Sizing \\

    private int resolveThreadSize(ArpgObjectStruct threadDef, String threadName) {

        if (!threadDef.has(EngineSetting.THREAD_KEY_SIZE))
            throwException("Thread '" + threadName + "' is missing required \"size\" field.");

        ArpgElementStruct sizeEl = threadDef.get(EngineSetting.THREAD_KEY_SIZE);
        int resolved;

        if (sizeEl.isValue() && sizeEl.getAsValue().isString()) {

            String mode = sizeEl.getAsString();

            if (!mode.equalsIgnoreCase(EngineSetting.THREAD_SIZE_AUTO))
                throwException("Thread '" + threadName + "' has unrecognized size mode \"" + mode
                        + "\" — only \"auto\" or a positive integer are valid.");

            int available = Runtime.getRuntime().availableProcessors();

            resolved = Math.max(
                    EngineSetting.MIN_AUTO_THREAD_POOL_SIZE,
                    available - EngineSetting.AUTO_THREAD_POOL_RESERVED_CORES);
        } else {

            resolved = sizeEl.getAsInt();

            if (resolved <= 0)
                throwException("Thread '" + threadName + "' has invalid size: " + resolved);
        }

        if (resolved > EngineSetting.MAX_THREAD_POOL_SIZE) {
            errorLog("[ThreadManager] Thread '" + threadName + "' requested " + resolved
                    + " threads, exceeding MAX_THREAD_POOL_SIZE (" + EngineSetting.MAX_THREAD_POOL_SIZE
                    + "). More OS threads than the CPU can run concurrently adds no throughput for "
                    + "compute-bound work — only context-switch and lock-contention overhead. Clamping.");
            resolved = EngineSetting.MAX_THREAD_POOL_SIZE;
        }

        return resolved;
    }

    private int resolveInFlightCapacity(ArpgObjectStruct threadDef, int threadSize) {

        if (threadDef.has(EngineSetting.THREAD_KEY_MAX_IN_FLIGHT))
            return threadDef.get(EngineSetting.THREAD_KEY_MAX_IN_FLIGHT).getAsInt();

        return threadSize * EngineSetting.DEFAULT_IN_FLIGHT_MULTIPLIER;
    }

    private int resolvePriority(ArpgObjectStruct threadDef, String threadName) {

        int priority = ArpgUtility.getInt(threadDef, EngineSetting.THREAD_KEY_PRIORITY, Thread.NORM_PRIORITY);

        if (priority < Thread.MIN_PRIORITY || priority > Thread.MAX_PRIORITY)
            throwException("Thread '" + threadName + "' has invalid priority: " + priority);

        return priority;
    }
}
