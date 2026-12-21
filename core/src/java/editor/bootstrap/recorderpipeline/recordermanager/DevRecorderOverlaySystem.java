package editor.bootstrap.recorderpipeline.recordermanager;

import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;
import java.util.zip.CRC32C;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.pbomanager.PBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.DevOverlayCaptureStruct;
import editor.bootstrap.recorderpipeline.recording.DevOverlayPlaybackStruct;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecorderOverlay;
import editor.bootstrap.recorderpipeline.recording.RecorderState;
import editor.bootstrap.recorderpipeline.recording.RecordingOverlayStreamStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingOverlayTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingPlayingStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import editor.bootstrap.recorderpipeline.util.RecordingOverlayUtility;
import editor.runtime.dev.DevContext;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class DevRecorderOverlaySystem extends SystemPackage {

    /*
     * The interface channel in this Dev window: everything the window draws
     * over the world — the vitality effects, every menu and the HUD, the
     * inventory's scene — captured as the window drew it and played back the
     * same way. While a take records the interface, each overlay the window
     * pushed last frame has the pixels it drew read back a frame later
     * without stalling, and a frame that changed is kept, packed on the
     * encoding thread as its difference from the frame before, standing alone
     * every so often so the playhead can land anywhere; an overlay the window
     * stopped drawing is kept as hidden from then on. Nothing is read while
     * the session is suspended. While the interface plays, each overlay's
     * frame at the playhead is unpacked on the encoding thread, written into
     * a target made from the overlay's own definition, and pushed on the
     * overlay's own layer, so it composites exactly as it was drawn; the
     * frame last written stays up until the next is ready, and an export
     * waits for it through prepare(). Nothing of the window's own interface
     * shows while it plays: RecorderManager withholds its menus, and every
     * target the window pushed over the world this frame is taken back
     * before the recorded overlays are pushed. Renders after every other system of
     * the window, so every overlay it pushes this frame is known. While the
     * Preview's Interface eye is shut, nothing of the interface shows, its
     * own or the recorded.
     */

    // Internal
    private RecorderManager recorderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private PBOManager pboManager;
    private WindowManager windowManager;
    private ThreadHandle threadHandle;

    // Capture
    private DevOverlayCaptureStruct[] captures;
    private RecordingTakeStruct recordingTakeStruct;
    private float lastFrameTime;
    private float lastSampleTime;
    private CRC32C checksum;
    private byte[] hiddenFrame;

    // Playback
    private DevOverlayPlaybackStruct[] playbacks;
    private boolean playing;
    private RecordingPlayingStruct recordingPlayingStruct;

    // Internal \\

    @Override
    protected void create() {

        // Capture
        this.captures = new DevOverlayCaptureStruct[RecorderOverlay.VALUES.length];
        this.checksum = new CRC32C();
        this.hiddenFrame = new byte[0];

        // Playback
        this.playbacks = new DevOverlayPlaybackStruct[RecorderOverlay.VALUES.length];
        this.recordingPlayingStruct = new RecordingPlayingStruct();

        for (int i = 0; i < RecorderOverlay.VALUES.length; i++) {
            captures[i] = new DevOverlayCaptureStruct(RecorderOverlay.VALUES[i]);
            playbacks[i] = new DevOverlayPlaybackStruct(RecorderOverlay.VALUES[i]);
        }
    }

    @Override
    protected void get() {

        this.recorderManager = get(RecorderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.pboManager = get(PBOManager.class);
        this.windowManager = get(WindowManager.class);
        this.threadHandle = getThreadHandleFromThreadName(RecorderSetting.RECORDER_ENCODING_THREAD_NAME);
    }

    @Override
    protected void dispose() {

        finishTake();
        releasePlayback();

        for (int i = 0; i < RecorderOverlay.VALUES.length; i++) {
            captures[i].getDeflater().end();
            playbacks[i].getInflater().end();
        }
    }

    // Take \\

    public void beginTake(RecordingTakeStruct recordedRecordingTakeStruct) {

        finishTake();

        if (!recordedRecordingTakeStruct.holds(RecorderChannel.INTERFACE))
            return;

        this.recordingTakeStruct = recordedRecordingTakeStruct;
        this.lastFrameTime = recorderManager.getTakeTime();
        this.lastSampleTime = RecorderSetting.RECORDER_TIME_UNSET;
    }

    public void finishTake() {

        if (recordingTakeStruct == null)
            return;

        for (int i = 0; i < captures.length; i++) {

            DevOverlayCaptureStruct devOverlayCaptureStruct = captures[i];

            awaitJob(devOverlayCaptureStruct);
            drainRead(devOverlayCaptureStruct, false);
            devOverlayCaptureStruct.release();
        }

        this.recordingTakeStruct = null;
    }

    // Render \\

    @Override
    protected void render() {

        boolean session = recorderManager.isSessionFor((DevContext) context);

        if (session && recordingTakeStruct != null && recorderManager.getState() == RecorderState.RECORDING)
            capture();

        if (!recorderManager.isShownInPreview(RecorderChannel.INTERFACE)) {
            releasePlayback();
            fboRenderSystem.withdrawPushedFbos(context.getWindow(), RecorderSetting.RECORDER_INTERFACE_LIVE_LAYER);
            return;
        }

        if (isPlayed()) {
            prepare();
            push();
            return;
        }

        releasePlayback();
    }

    // Capture \\

    private void capture() {

        WindowInstance windowInstance = context.getWindow();
        boolean suspended = recorderManager.isSuspended();
        float time = recorderManager.getTakeTime();
        boolean due = lastSampleTime < 0f || time - lastSampleTime
                >= RecorderSetting.RECORDER_OVERLAY_SAMPLE_INTERVAL - RecorderSetting.RECORDER_SAMPLE_TOLERANCE;

        for (int i = 0; i < captures.length; i++) {

            DevOverlayCaptureStruct devOverlayCaptureStruct = captures[i];
            FBOInstance fboInstance = devOverlayCaptureStruct.getPushed();

            collectJob(devOverlayCaptureStruct);
            devOverlayCaptureStruct.setPushed(
                    fboRenderSystem.findPushedFbo(windowInstance, devOverlayCaptureStruct.getOverlay().getLayer()));

            if (suspended) {
                drainRead(devOverlayCaptureStruct, false);
                continue;
            }

            if (fboInstance == null) {
                drainRead(devOverlayCaptureStruct, true);
                keepHidden(devOverlayCaptureStruct, lastFrameTime);
                continue;
            }

            if (due)
                read(devOverlayCaptureStruct, fboInstance, lastFrameTime);
        }

        if (due && !suspended)
            this.lastSampleTime = time;

        this.lastFrameTime = time;
    }

    private void read(DevOverlayCaptureStruct devOverlayCaptureStruct, FBOInstance fboInstance, float time) {

        WindowInstance windowInstance = context.getWindow();
        int width = fboInstance.getWidth();
        int height = fboInstance.getHeight();

        if (devOverlayCaptureStruct.getPbo() == null)
            devOverlayCaptureStruct.setPbo(pboManager.createPbo(windowInstance.getGLWindow(), width, height));

        devOverlayCaptureStruct.ensureReadback(
                Math.max(width, devOverlayCaptureStruct.getReadWidth()),
                Math.max(height, devOverlayCaptureStruct.getReadHeight()));

        boolean pending = devOverlayCaptureStruct.isReadPending();
        float pendingTime = devOverlayCaptureStruct.getReadTime();
        int pendingWidth = devOverlayCaptureStruct.getReadWidth();
        int pendingHeight = devOverlayCaptureStruct.getReadHeight();
        WindowInstance previousWindowInstance = windowManager.enterGLContext(windowInstance);
        boolean retrieved =
                devOverlayCaptureStruct.getPbo().captureFbo(
                windowInstance.getGLWindow(), fboInstance, devOverlayCaptureStruct.getReadback());

        windowManager.exitGLContext(previousWindowInstance);
        devOverlayCaptureStruct.queueRead(time, width, height);

        if (pending && retrieved)
            keep(devOverlayCaptureStruct, pendingTime, pendingWidth, pendingHeight);
    }

    private void drainRead(DevOverlayCaptureStruct devOverlayCaptureStruct, boolean kept) {

        if (!devOverlayCaptureStruct.isReadPending())
            return;

        WindowInstance windowInstance = windowManager.enterGLContext(context.getWindow());
        boolean retrieved = devOverlayCaptureStruct.getPbo().tryRetrieve(devOverlayCaptureStruct.getReadback());

        windowManager.exitGLContext(windowInstance);
        devOverlayCaptureStruct.clearRead();

        if (kept && retrieved)
            keep(
            devOverlayCaptureStruct, devOverlayCaptureStruct.getReadTime(), devOverlayCaptureStruct.getReadWidth(),
            devOverlayCaptureStruct.getReadHeight());
    }

    private void keep(DevOverlayCaptureStruct devOverlayCaptureStruct, float time, int width, int height) {

        int length = width * height * EngineSetting.BYTES_PER_PIXEL_BGRA;
        ByteBuffer readback = devOverlayCaptureStruct.getReadback();

        readback.position(0).limit(length);
        checksum.reset();
        checksum.update(readback);
        readback.position(0);

        long frameChecksum = checksum.getValue();

        if (devOverlayCaptureStruct.isShown() && frameChecksum == devOverlayCaptureStruct.getLastChecksum()
                && width == devOverlayCaptureStruct.getWidth() && height == devOverlayCaptureStruct.getHeight())
            return;

        if (devOverlayCaptureStruct.hasJob())
            return;

        boolean resized = devOverlayCaptureStruct.ensurePacking(width, height);
        boolean keyframe = resized || !devOverlayCaptureStruct.isShown()
                || devOverlayCaptureStruct.getFramesSinceKeyframe()
                        >= RecorderSetting.RECORDER_OVERLAY_KEYFRAME_INTERVAL;
        byte[] pixels = devOverlayCaptureStruct.getPixels();
        byte[] previous = devOverlayCaptureStruct.getPrevious();
        byte[] difference = devOverlayCaptureStruct.getDifference();
        byte[] packed = devOverlayCaptureStruct.getPacked();
        Deflater deflater = devOverlayCaptureStruct.getDeflater();

        readback.get(pixels, 0, length);
        readback.position(0);
        devOverlayCaptureStruct.keep(frameChecksum, keyframe);
        devOverlayCaptureStruct.beginJob(executeAsync(threadHandle, () -> {
            devOverlayCaptureStruct.setJobResult(RecordingOverlayUtility.encode(
                    pixels, length, keyframe ? null : previous, difference, packed, deflater));
            System.arraycopy(pixels, 0, previous, 0, length);
        }), time, width, height, keyframe);
    }

    private void keepHidden(DevOverlayCaptureStruct devOverlayCaptureStruct, float time) {

        if (!devOverlayCaptureStruct.isShown())
            return;

        awaitJob(devOverlayCaptureStruct);
        resolveStream(devOverlayCaptureStruct.getOverlay()).addFrame(time, 0, 0, false, hiddenFrame);
        devOverlayCaptureStruct.hide();
    }

    private void collectJob(DevOverlayCaptureStruct devOverlayCaptureStruct) {
        if (devOverlayCaptureStruct.hasJob() && devOverlayCaptureStruct.getJob().isDone())
            awaitJob(devOverlayCaptureStruct);
    }

    private void awaitJob(DevOverlayCaptureStruct devOverlayCaptureStruct) {

        if (!devOverlayCaptureStruct.hasJob())
            return;

        try {
            devOverlayCaptureStruct.getJob().get();
            resolveStream(devOverlayCaptureStruct.getOverlay()).addFrame(
                    devOverlayCaptureStruct.getJobTime(),
                    devOverlayCaptureStruct.getJobWidth(),
                    devOverlayCaptureStruct.getJobHeight(),
                    devOverlayCaptureStruct.isJobKeyframe(),
                    devOverlayCaptureStruct.getJobResult());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            devOverlayCaptureStruct.hide();
        } catch (ExecutionException e) {
            errorLog(RecorderSetting.RECORDER_MESSAGE_FLUSH_FAILED + e.getCause().getMessage());
            devOverlayCaptureStruct.hide();
        }

        devOverlayCaptureStruct.clearJob();
    }

    private RecordingOverlayStreamStruct resolveStream(RecorderOverlay overlay) {
        return recordingTakeStruct.getOverlayTrack().getStream(overlay);
    }

    // Playback \\

    private boolean isPlayed() {
        return recorderManager.isSessionFor((DevContext) context)
                && RecorderChannel.INTERFACE.isIn(recorderManager.getPlayedChannels());
    }

    public boolean prepare() {

        if (!isPlayed())
            return true;

        float time = recorderManager.getPlayhead();
        RecordingPlayingStruct foundRecordingPlayingStruct =
                recorderManager.findPlaying(RecorderChannel.INTERFACE, time, recordingPlayingStruct);
        RecordingOverlayTrackStruct recordingOverlayTrackStruct =
                foundRecordingPlayingStruct == null ? null : foundRecordingPlayingStruct.getTake().getOverlayTrack();
        boolean settled = true;

        this.playing = true;

        for (int i = 0; i < playbacks.length; i++) {

            DevOverlayPlaybackStruct devOverlayPlaybackStruct = playbacks[i];

            collectDecode(devOverlayPlaybackStruct);
            want(devOverlayPlaybackStruct, recordingOverlayTrackStruct, foundRecordingPlayingStruct);

            if (devOverlayPlaybackStruct.isWanting() && !devOverlayPlaybackStruct.hasJob()
                    && !devOverlayPlaybackStruct.isDecoded(
                    devOverlayPlaybackStruct.getWantedStream(), devOverlayPlaybackStruct.getWantedFrame())
                    && !devOverlayPlaybackStruct.isRefused(
                    devOverlayPlaybackStruct.getWantedStream(), devOverlayPlaybackStruct.getWantedFrame()))
                decode(
                devOverlayPlaybackStruct, devOverlayPlaybackStruct.getWantedStream(),
                devOverlayPlaybackStruct.getWantedFrame());

            settled &= devOverlayPlaybackStruct.isSettled();
        }

        return settled;
    }

    private void want(
            DevOverlayPlaybackStruct devOverlayPlaybackStruct,
            RecordingOverlayTrackStruct recordingOverlayTrackStruct,
            RecordingPlayingStruct recordingPlayingStruct) {

        if (recordingOverlayTrackStruct == null) {
            devOverlayPlaybackStruct.clearWanted();
            return;
        }

        RecordingOverlayStreamStruct recordingOverlayStreamStruct =
                recordingOverlayTrackStruct.getStream(devOverlayPlaybackStruct.getOverlay());
        int frame = recordingOverlayStreamStruct.findFrame(recordingPlayingStruct.getTakeTime());

        if (frame < 0 || recordingOverlayStreamStruct.isHidden(frame)) {
            devOverlayPlaybackStruct.clearWanted();
            return;
        }

        devOverlayPlaybackStruct.want(recordingOverlayStreamStruct, frame);
    }

    private void decode(
            DevOverlayPlaybackStruct devOverlayPlaybackStruct,
            RecordingOverlayStreamStruct recordingOverlayStreamStruct,
            int frame) {

        int width = recordingOverlayStreamStruct.getWidth(frame);
        int height = recordingOverlayStreamStruct.getHeight(frame);
        int keyframe = recordingOverlayStreamStruct.findKeyframe(frame);

        if (keyframe < 0) {
            refuse(devOverlayPlaybackStruct, recordingOverlayStreamStruct, frame);
            return;
        }

        boolean onward =
                devOverlayPlaybackStruct.getDecodedStream() == recordingOverlayStreamStruct
                && devOverlayPlaybackStruct.getDecodedFrame() >= keyframe
                && devOverlayPlaybackStruct.getDecodedFrame() < frame
                && devOverlayPlaybackStruct.getDecodedWidth() == width
                && devOverlayPlaybackStruct.getDecodedHeight() == height;

        devOverlayPlaybackStruct.ensureUnpacking(width, height);

        int from = onward ? devOverlayPlaybackStruct.getDecodedFrame() + 1 : keyframe;
        int length = width * height * EngineSetting.BYTES_PER_PIXEL_BGRA;
        byte[] pixels = devOverlayPlaybackStruct.getPixels();
        byte[] difference = devOverlayPlaybackStruct.getDifference();
        ByteBuffer upload = devOverlayPlaybackStruct.getUpload();
        Inflater inflater = devOverlayPlaybackStruct.getInflater();

        devOverlayPlaybackStruct.beginJob(executeAsync(threadHandle, () -> {

            for (int i = from; i <= frame; i++)
                if (!recordingOverlayStreamStruct.isHidden(i) && !RecordingOverlayUtility.decode(
                        recordingOverlayStreamStruct.getFrame(i), recordingOverlayStreamStruct.isKeyframe(i), pixels,
                        difference, length, inflater)) {
                    devOverlayPlaybackStruct.failJob();
                    return;
                }

            upload.clear();
            upload.put(pixels, 0, length);
            upload.flip();
        }), recordingOverlayStreamStruct, frame);
    }

    private void collectDecode(DevOverlayPlaybackStruct devOverlayPlaybackStruct) {

        if (!devOverlayPlaybackStruct.hasJob() || !devOverlayPlaybackStruct.getJob().isDone())
            return;

        RecordingOverlayStreamStruct recordingOverlayStreamStruct = devOverlayPlaybackStruct.getJobStream();
        int frame = devOverlayPlaybackStruct.getJobFrame();
        boolean failed = devOverlayPlaybackStruct.isJobFailed();

        try {
            devOverlayPlaybackStruct.getJob().get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            failed = true;
        } catch (ExecutionException e) {
            failed = true;
        }

        devOverlayPlaybackStruct.clearJob();

        if (failed) {
            refuse(devOverlayPlaybackStruct, recordingOverlayStreamStruct, frame);
            return;
        }

        devOverlayPlaybackStruct.setDecoded(
                recordingOverlayStreamStruct, frame, recordingOverlayStreamStruct.getWidth(frame),
                recordingOverlayStreamStruct.getHeight(frame));
        writeFrame(devOverlayPlaybackStruct);
    }

    private void refuse(
            DevOverlayPlaybackStruct devOverlayPlaybackStruct,
            RecordingOverlayStreamStruct recordingOverlayStreamStruct,
            int frame) {

        errorLog(RecorderSetting.RECORDER_MESSAGE_OVERLAY_UNREADABLE + devOverlayPlaybackStruct.getOverlay().name());
        devOverlayPlaybackStruct.refuse(recordingOverlayStreamStruct, frame);
        devOverlayPlaybackStruct.clearDecoded();
    }

    private void writeFrame(DevOverlayPlaybackStruct devOverlayPlaybackStruct) {

        WindowInstance windowInstance = context.getWindow();

        if (devOverlayPlaybackStruct.getFbo() == null)
            devOverlayPlaybackStruct.setFbo(
            fboManager.cloneFbo(devOverlayPlaybackStruct.getOverlay().getFboName(), windowInstance));

        fboManager.writeColor(
                devOverlayPlaybackStruct.getFbo(),
                devOverlayPlaybackStruct.getDecodedWidth(),
                devOverlayPlaybackStruct.getDecodedHeight(),
                devOverlayPlaybackStruct.getUpload(),
                windowInstance);
    }

    private void push() {

        WindowInstance windowInstance = context.getWindow();

        fboRenderSystem.withdrawPushedFbos(windowInstance, RecorderSetting.RECORDER_INTERFACE_LIVE_LAYER);

        for (int i = 0; i < playbacks.length; i++) {

            DevOverlayPlaybackStruct devOverlayPlaybackStruct = playbacks[i];

            if (!devOverlayPlaybackStruct.isWanting() || !devOverlayPlaybackStruct.hasDecoded())
                continue;

            FBOInstance fboInstance = devOverlayPlaybackStruct.getFbo();

            if (fboInstance.getWidth() != devOverlayPlaybackStruct.getDecodedWidth()
                    || fboInstance.getHeight() != devOverlayPlaybackStruct.getDecodedHeight()) {

                if (devOverlayPlaybackStruct.hasJob())
                    continue;

                writeFrame(devOverlayPlaybackStruct);
            }

            fboRenderSystem.pushFbo(fboInstance, devOverlayPlaybackStruct.getOverlay().getLayer(), windowInstance);
        }
    }

    private void releasePlayback() {

        if (!playing)
            return;

        for (int i = 0; i < playbacks.length; i++) {

            DevOverlayPlaybackStruct devOverlayPlaybackStruct = playbacks[i];

            if (devOverlayPlaybackStruct.hasJob()) {
                try {
                    devOverlayPlaybackStruct.getJob().get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    errorLog(
                            RecorderSetting.RECORDER_MESSAGE_OVERLAY_UNREADABLE
                            + devOverlayPlaybackStruct.getOverlay().name());
                }
            }

            devOverlayPlaybackStruct.release();
        }

        this.playing = false;
    }
}
