package application.kernel.profilerpipeline.profilermanager;

import application.kernel.profilerpipeline.profiler.ProfilerGpuRingStruct;
import application.kernel.profilerpipeline.profiler.ProfilerGpuStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

class GpuTimerBranch extends BranchPackage {

    /*
     * Times GPU work with timestamp queries, one ring per GL context since
     * query objects never cross contexts. The first scope a context opens in
     * a frame advances its ring and reads back the slot written a full ring
     * ago, so the CPU never waits on the GPU; a slot the GPU has still not
     * finished is dropped rather than stalled on. Scopes nest freely, and a
     * draw is counted against the innermost open scope.
     */

    // Palette
    private Int2ObjectOpenHashMap<ProfilerGpuRingStruct> windowID2GpuRing;
    private Object2ObjectLinkedOpenHashMap<String, ProfilerGpuStruct> label2GpuRecord;
    private Object2ObjectOpenHashMap<String, String> passName2Label;

    // Settings
    private int slotCount;
    private int queryGrowth;
    private int historyFrames;
    private double nanosPerMilli;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.windowID2GpuRing = new Int2ObjectOpenHashMap<>();
        this.label2GpuRecord = new Object2ObjectLinkedOpenHashMap<>();
        this.passName2Label = new Object2ObjectOpenHashMap<>();

        // Settings
        this.slotCount = EngineSetting.PROFILER_GPU_SLOT_COUNT;
        this.queryGrowth = EngineSetting.PROFILER_GPU_QUERY_GROWTH;
        this.historyFrames = EngineSetting.PROFILER_HISTORY_FRAMES;
        this.nanosPerMilli = EngineSetting.NANOS_PER_MILLI;
    }

    // Scopes \\

    void beginScope(int windowID, long frameIndex, String label) {

        ProfilerGpuRingStruct profilerGpuRingStruct = resolveRing(windowID, frameIndex);
        ProfilerGpuStruct profilerGpuStruct = resolveRecord(label);
        int entry = profilerGpuRingStruct.reserveEntry(profilerGpuStruct);

        if (entry < 0) {
            profilerGpuRingStruct.grow(
                    ProfilerGLSLUtility.generateQueries(Math.max(queryGrowth, profilerGpuRingStruct.getCapacity())),
                    ProfilerGLSLUtility.generateQueries(Math.max(queryGrowth, profilerGpuRingStruct.getCapacity())));
            entry = profilerGpuRingStruct.reserveEntry(profilerGpuStruct);
        }

        ProfilerGLSLUtility.stampTimestamp(profilerGpuRingStruct.getStartQueries()[entry]);
    }

    void endScope(int windowID) {

        ProfilerGpuRingStruct profilerGpuRingStruct = windowID2GpuRing.get(windowID);

        if (profilerGpuRingStruct == null)
            return;

        int entry = profilerGpuRingStruct.closeEntry();

        if (entry >= 0)
            ProfilerGLSLUtility.stampTimestamp(profilerGpuRingStruct.getEndQueries()[entry]);
    }

    void recordDraw(int windowID, int triangles) {

        ProfilerGpuRingStruct profilerGpuRingStruct = windowID2GpuRing.get(windowID);

        if (profilerGpuRingStruct == null || !profilerGpuRingStruct.hasOpenEntries())
            return;

        ProfilerGpuStruct profilerGpuStruct = profilerGpuRingStruct.getRecord(profilerGpuRingStruct.peekEntry());

        profilerGpuStruct.getDrawCalls().accumulate(1f);
        profilerGpuStruct.getTriangles().accumulate(triangles);
    }

    String resolvePassLabel(String passName) {

        String label = passName2Label.get(passName);

        if (label == null) {
            label = EngineSetting.PROFILER_GPU_PASS_PREFIX + passName;
            passName2Label.put(passName, label);
        }

        return label;
    }

    // Ring \\

    private ProfilerGpuRingStruct resolveRing(int windowID, long frameIndex) {

        ProfilerGpuRingStruct profilerGpuRingStruct = windowID2GpuRing.get(windowID);

        if (profilerGpuRingStruct == null) {
            profilerGpuRingStruct = new ProfilerGpuRingStruct(slotCount, frameIndex);
            windowID2GpuRing.put(windowID, profilerGpuRingStruct);
            return profilerGpuRingStruct;
        }

        if (profilerGpuRingStruct.getFrameIndex() != frameIndex) {
            profilerGpuRingStruct.advance(frameIndex);
            resolveSlot(profilerGpuRingStruct);
            profilerGpuRingStruct.clearSlot();
        }

        return profilerGpuRingStruct;
    }

    private void resolveSlot(ProfilerGpuRingStruct profilerGpuRingStruct) {

        int count = profilerGpuRingStruct.getCount();

        if (count == 0)
            return;

        int[] startQueries = profilerGpuRingStruct.getStartQueries();
        int[] endQueries = profilerGpuRingStruct.getEndQueries();

        if (!ProfilerGLSLUtility.isResultAvailable(endQueries[count - 1]))
            return;

        for (int i = 0; i < count; i++) {

            long elapsed = ProfilerGLSLUtility.readTimestamp(endQueries[i])
                    - ProfilerGLSLUtility.readTimestamp(startQueries[i]);

            if (elapsed > 0L)
                profilerGpuRingStruct.getRecord(i).getMillis().accumulate((float) (elapsed / nanosPerMilli));
        }
    }

    private ProfilerGpuStruct resolveRecord(String label) {

        ProfilerGpuStruct profilerGpuStruct = label2GpuRecord.get(label);

        if (profilerGpuStruct == null) {
            profilerGpuStruct = new ProfilerGpuStruct(label, historyFrames);
            label2GpuRecord.put(label, profilerGpuStruct);
        }

        return profilerGpuStruct;
    }

    // Window \\

    void removeWindow(int windowID) {

        ProfilerGpuRingStruct profilerGpuRingStruct = windowID2GpuRing.remove(windowID);

        if (profilerGpuRingStruct == null)
            return;

        for (int i = 0; i < profilerGpuRingStruct.getSlotCount(); i++) {
            ProfilerGLSLUtility.deleteQueries(profilerGpuRingStruct.getStartQueries(i));
            ProfilerGLSLUtility.deleteQueries(profilerGpuRingStruct.getEndQueries(i));
        }
    }

    // Frame \\

    void commit(long frameIndex, boolean capturing) {

        ObjectIterator<Object2ObjectMap.Entry<String, ProfilerGpuStruct>> iterator = label2GpuRecord
                .object2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            ProfilerGpuStruct profilerGpuStruct = iterator.next().getValue();

            profilerGpuStruct.commit(frameIndex, capturing);

            if (frameIndex - profilerGpuStruct.getMillis().getLastActiveFrame() > historyFrames
                    && frameIndex - profilerGpuStruct.getDrawCalls().getLastActiveFrame() > historyFrames)
                iterator.remove();
        }
    }

    void resetCapture() {
        for (ProfilerGpuStruct record : label2GpuRecord.values())
            record.resetCapture();
    }

    // Accessible \\

    ObjectCollection<ProfilerGpuStruct> getRecords() {
        return label2GpuRecord.values();
    }
}
