package application.kernel.profilerpipeline.profilermanager;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;

import application.kernel.profilerpipeline.profiler.ProfilerSampleStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class MemorySampleBranch extends BranchPackage {

    /*
     * Reads the Java heap and the garbage collectors once per frame: heap in
     * use and committed, and the collections and collection time that landed
     * inside the frame. Allocation churn shows up here long before it shows
     * up as a hitch.
     */

    // Internal
    private Runtime runtime;
    private List<GarbageCollectorMXBean> garbageCollectors;

    // Baseline
    private long lastCollections;
    private long lastCollectionMillis;

    // Samples
    private ProfilerSampleStruct heapUsedProfilerSampleStruct;
    private ProfilerSampleStruct heapCommittedProfilerSampleStruct;
    private ProfilerSampleStruct collectionsProfilerSampleStruct;
    private ProfilerSampleStruct collectionMillisProfilerSampleStruct;

    // Settings
    private float bytesPerMegabyte;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.runtime = Runtime.getRuntime();
        this.garbageCollectors = ManagementFactory.getGarbageCollectorMXBeans();

        // Samples
        int historyFrames = EngineSetting.PROFILER_HISTORY_FRAMES;

        this.heapUsedProfilerSampleStruct =
                new ProfilerSampleStruct(EngineSetting.PROFILER_MEMORY_HEAP_USED, historyFrames);
        this.heapCommittedProfilerSampleStruct =
                new ProfilerSampleStruct(EngineSetting.PROFILER_MEMORY_HEAP_COMMITTED, historyFrames);
        this.collectionsProfilerSampleStruct =
                new ProfilerSampleStruct(EngineSetting.PROFILER_MEMORY_GC_COLLECTIONS, historyFrames);
        this.collectionMillisProfilerSampleStruct =
                new ProfilerSampleStruct(EngineSetting.PROFILER_MEMORY_GC_MILLIS, historyFrames);

        // Settings
        this.bytesPerMegabyte = EngineSetting.BYTES_PER_MEGABYTE;

        // Baseline
        this.lastCollections = countCollections();
        this.lastCollectionMillis = sumCollectionMillis();
    }

    // Frame \\

    void sample() {

        long totalCollections = countCollections();
        long totalCollectionMillis = sumCollectionMillis();

        heapUsedProfilerSampleStruct.set((runtime.totalMemory() - runtime.freeMemory()) / bytesPerMegabyte);
        heapCommittedProfilerSampleStruct.set(runtime.totalMemory() / bytesPerMegabyte);
        collectionsProfilerSampleStruct.set(totalCollections - lastCollections);
        collectionMillisProfilerSampleStruct.set(totalCollectionMillis - lastCollectionMillis);

        this.lastCollections = totalCollections;
        this.lastCollectionMillis = totalCollectionMillis;
    }

    private long countCollections() {

        long total = 0L;

        for (int i = 0; i < garbageCollectors.size(); i++)
            total += Math.max(0L, garbageCollectors.get(i).getCollectionCount());

        return total;
    }

    private long sumCollectionMillis() {

        long total = 0L;

        for (int i = 0; i < garbageCollectors.size(); i++)
            total += Math.max(0L, garbageCollectors.get(i).getCollectionTime());

        return total;
    }

    void commit(long frameIndex, boolean capturing) {

        heapUsedProfilerSampleStruct.commit(frameIndex, capturing);
        heapCommittedProfilerSampleStruct.commit(frameIndex, capturing);
        collectionsProfilerSampleStruct.commit(frameIndex, capturing);
        collectionMillisProfilerSampleStruct.commit(frameIndex, capturing);
    }

    void resetCapture() {

        heapUsedProfilerSampleStruct.resetCapture();
        heapCommittedProfilerSampleStruct.resetCapture();
        collectionsProfilerSampleStruct.resetCapture();
        collectionMillisProfilerSampleStruct.resetCapture();
    }

    // Accessible \\

    ProfilerSampleStruct getHeapUsed() {
        return heapUsedProfilerSampleStruct;
    }

    ProfilerSampleStruct getHeapCommitted() {
        return heapCommittedProfilerSampleStruct;
    }

    ProfilerSampleStruct getCollections() {
        return collectionsProfilerSampleStruct;
    }

    ProfilerSampleStruct getCollectionMillis() {
        return collectionMillisProfilerSampleStruct;
    }
}
