package editor.bootstrap.recorderpipeline.recordermanager;

import java.io.File;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.pbo.PBOInstance;
import application.bootstrap.renderpipeline.pbomanager.PBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.worldpipeline.WorldSetting;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderState;
import editor.bootstrap.recorderpipeline.recording.RecordingExportStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingTransitionStruct;
import editor.bootstrap.recorderpipeline.recording.VideoFormat;
import editor.bootstrap.recorderpipeline.util.VideoFrameUtility;
import editor.bootstrap.recorderpipeline.video.AviVideoEncoderInstance;
import editor.bootstrap.recorderpipeline.video.H264VideoEncoderInstance;
import editor.bootstrap.recorderpipeline.video.ProresVideoEncoderInstance;
import editor.bootstrap.recorderpipeline.video.VideoEncoderInstance;
import editor.runtime.dev.DevContext;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class DevRecorderExportSystem extends SystemPackage {

    /*
     * Renders the recorder's export in this Dev window, frame by frame, as
     * slowly as each frame takes. While it runs the engine's clock steps each
     * frame by exactly the time between video frames, so nothing is lost or
     * rushed however long a frame takes to make, and the window renders at the
     * export's size whatever the size of its tab. Before the first frame the
     * world is given time to stream in around the camera, and before each
     * frame until the streaming threads have nothing left in flight, the clock
     * standing still meanwhile. Every layer the window draws, its interface
     * included, is gathered into one capture target, so the video shows
     * exactly what the window does, and read back a frame later without
     * stalling. Motion blur renders several moments across a 180 degree
     * shutter and supersampling renders at twice the size; both are averaged
     * down into each video frame, which goes to the encoder on its own thread
     * while the next renders, with the stretch of sound the timeline's sounds
     * mix to across it when the export range holds any. A frame also waits
     * until the
     * recorded interface shows the moment it is rendered at, and nothing is
     * rendered while the game is paused under the export or while the Dev tab
     * waits hidden behind another in its stack, since it then shows nothing to
     * capture. A moment the picture passes through a transition at, with a
     * picture on both of its sides, is rendered twice — first the timeline
     * without the transition's clip, then with it — and only the second,
     * which shows the two blended, is captured. This system updates before
     * DevRecorderTransitionSystem and DevRecorderSystem, so the playhead and
     * the side it sets are the ones played that frame.
     */

    // Internal
    private RecorderManager recorderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private PBOManager pboManager;
    private WindowManager windowManager;
    private DevRecorderOverlaySystem devRecorderOverlaySystem;
    private ThreadHandle threadHandle;
    private ThreadHandle worldStreamingThreadHandle;
    private ThreadHandle macroStreamingThreadHandle;

    // Targets
    private FBOInstance fboInstance;
    private PBOInstance pboInstance;

    // Export
    private boolean exporting;
    private VideoEncoderInstance videoEncoderInstance;
    private int outputWidth;
    private int outputHeight;
    private int renderWidth;
    private int renderHeight;
    private int scale;
    private int subframes;
    private int frameCount;
    private float startTime;
    private float frameSeconds;
    private float subframeSeconds;

    // Audio
    private boolean audio;
    private int audioFramesPerFrame;

    // Progress
    private boolean warming;
    private boolean finishing;
    private int idleFrames;
    private int settleFrames;
    private int nextFrame;
    private int nextSubframe;
    private boolean renderedCapture;
    private int renderedSubframe;
    private boolean withoutRendered;

    // Read Back
    private ByteBuffer readback;
    private int[] pendingSubframes;
    private int pendingCount;

    // Frames
    private int[] frameSum;
    private byte[][] frames;
    private short[][] audioFrames;
    private Future<?>[] frameFutures;
    private int frameCursor;
    private int encodedFrames;

    // Internal \\

    @Override
    protected void create() {

        // Read Back
        this.pendingSubframes = new int[RecorderSetting.RECORDER_EXPORT_FRAME_SLOTS];
    }

    @Override
    protected void get() {

        this.recorderManager = get(RecorderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.pboManager = get(PBOManager.class);
        this.windowManager = get(WindowManager.class);
        this.devRecorderOverlaySystem = get(DevRecorderOverlaySystem.class);
        this.threadHandle = getThreadHandleFromThreadName(RecorderSetting.RECORDER_ENCODING_THREAD_NAME);
        this.worldStreamingThreadHandle = getThreadHandleFromThreadName(EngineSetting.WORLD_STREAMING_THREAD_NAME);
        this.macroStreamingThreadHandle = getThreadHandleFromThreadName(WorldSetting.MACRO_STREAMING_THREAD_NAME);
    }

    @Override
    protected void dispose() {
        if (exporting)
            cancel();
    }

    // Update \\

    @Override
    protected void update() {

        boolean wanted = recorderManager.isSessionFor((DevContext) context)
                && recorderManager.getState() == RecorderState.EXPORTING;

        if (!wanted) {

            if (exporting)
                cancel();

            return;
        }

        if (!exporting && !begin())
            return;

        readBack();

        if (exporting && videoEncoderInstance.hasFailed())
            fail(videoEncoderInstance.getFailure());

        if (exporting)
            step();
    }

    // Begin \\

    private boolean begin() {

        RecordingInstance recordingInstance = recorderManager.getRecording();
        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();
        WindowInstance windowInstance = context.getWindow();

        this.scale = recordingExportStruct.isSupersampled() ? RecorderSetting.RECORDER_EXPORT_SUPERSAMPLE_SCALE : 1;
        this.subframes = recordingExportStruct.getMotionBlurSamples();
        this.outputWidth = recordingExportStruct.getWidth();
        this.outputHeight = recordingExportStruct.getHeight();
        this.renderWidth = outputWidth * scale;
        this.renderHeight = outputHeight * scale;
        this.frameCount = recorderManager.getExportFrameCount();
        this.startTime = recordingExportStruct.resolveStart(recordingInstance.getDuration());
        this.frameSeconds = 1f / recordingExportStruct.getFrameRate();
        this.subframeSeconds = frameSeconds * RecorderSetting.RECORDER_EXPORT_SHUTTER / subframes;

        this.audio = recorderManager.prepareExportMix(RecorderSetting.RECORDER_AUDIO_SAMPLE_RATE);
        this.audioFramesPerFrame = RecorderSetting.RECORDER_AUDIO_SAMPLE_RATE / recordingExportStruct.getFrameRate();
        this.videoEncoderInstance = createEncoder(recordingExportStruct.getFormat());

        if (!videoEncoderInstance.open(
                recorderManager.getExportFile(), outputWidth, outputHeight, recordingExportStruct.getFrameRate(),
                audio)) {
            recorderManager.releaseExportMix();
            recorderManager.finishExport(false, videoEncoderInstance.getFailure());
            return false;
        }

        windowInstance.setFixedRenderSize(renderWidth, renderHeight);

        if (fboInstance == null)
            this.fboInstance = fboManager.cloneFbo(RecorderSetting.RECORDER_CAPTURE_FBO, windowInstance);

        if (pboInstance == null)
            this.pboInstance = pboManager.createPbo(windowInstance.getGLWindow(), renderWidth, renderHeight);

        fboManager.resize(fboInstance, renderWidth, renderHeight);
        fboRenderSystem.setCaptureTarget(windowInstance, fboInstance);

        int frameBytes = outputWidth * outputHeight * RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;

        this.readback = ByteBuffer.allocateDirect(renderWidth * renderHeight * EngineSetting.BYTES_PER_PIXEL_BGRA);
        this.frameSum = new int[frameBytes];
        this.frames = new byte[RecorderSetting.RECORDER_EXPORT_FRAME_SLOTS][frameBytes];
        this.audioFrames = audio
                ? new short[RecorderSetting.RECORDER_EXPORT_FRAME_SLOTS]
                        [audioFramesPerFrame * RecorderSetting.RECORDER_AUDIO_CHANNELS]
                : null;
        this.frameFutures = new Future<?>[RecorderSetting.RECORDER_EXPORT_FRAME_SLOTS];
        this.frameCursor = 0;
        this.encodedFrames = 0;

        this.exporting = true;
        this.warming = true;
        this.finishing = false;
        this.idleFrames = 0;
        this.settleFrames = 0;
        this.nextFrame = 0;
        this.nextSubframe = 0;
        this.renderedCapture = false;
        this.withoutRendered = false;
        this.pendingCount = 0;

        internal.beginFixedClock(0f);
        recorderManager.setExportPlayhead(startTime);

        return true;
    }

    private VideoEncoderInstance createEncoder(VideoFormat format) {
        return switch (format) {
            case MP4 -> create(H264VideoEncoderInstance.class);
            case MOV -> create(ProresVideoEncoderInstance.class);
            case AVI -> create(AviVideoEncoderInstance.class);
        };
    }

    // Step \\

    private void step() {

        if (finishing) {
            finish();
            return;
        }

        float time = resolveTime(nextFrame, nextSubframe);

        recorderManager.setExportPlayhead(time);
        this.renderedCapture = false;

        RecordingTransitionStruct recordingTransitionStruct = recorderManager.resolveTransition();
        boolean twoSided = recordingTransitionStruct.isActive() && recordingTransitionStruct.isWithoutShown();

        recorderManager.setTransitionWithout(twoSided && !withoutRendered);

        if (recorderManager.isSuspended() || context.getWindow().isWithdrawn()) {
            internal.setFixedFrameSeconds(0f);
            return;
        }

        boolean idle = isStreamingIdle() && devRecorderOverlaySystem.prepare();

        if (warming) {

            this.idleFrames = idle ? idleFrames + 1 : 0;
            this.settleFrames++;

            if (idleFrames < RecorderSetting.RECORDER_EXPORT_WARMUP_IDLE_FRAMES
                    && settleFrames < RecorderSetting.RECORDER_EXPORT_WARMUP_LIMIT)
                return;

            this.warming = false;
            this.settleFrames = 0;
        }

        if (!idle && settleFrames < RecorderSetting.RECORDER_EXPORT_SETTLE_LIMIT) {
            this.settleFrames++;
            internal.setFixedFrameSeconds(0f);
            return;
        }

        this.settleFrames = 0;

        if (twoSided && !withoutRendered) {
            this.withoutRendered = true;
            internal.setFixedFrameSeconds(0f);
            return;
        }

        this.withoutRendered = false;
        this.renderedCapture = true;
        this.renderedSubframe = nextSubframe;

        this.nextSubframe++;

        if (nextSubframe == subframes) {
            this.nextSubframe = 0;
            this.nextFrame++;
        }

        if (nextFrame >= frameCount) {
            this.finishing = true;
            internal.setFixedFrameSeconds(0f);
            return;
        }

        internal.setFixedFrameSeconds(resolveTime(nextFrame, nextSubframe) - time);
    }

    private float resolveTime(int frame, int subframe) {
        return startTime + frame * frameSeconds + subframe * subframeSeconds;
    }

    private boolean isStreamingIdle() {
        return worldStreamingThreadHandle.getInFlightCount() == 0 && macroStreamingThreadHandle.getInFlightCount() == 0;
    }

    // Read Back \\

    private void readBack() {

        if (!renderedCapture)
            return;

        WindowInstance windowInstance = windowManager.enterGLContext(context.getWindow());
        boolean retrieved = pboInstance.captureFbo(context.getWindow().getGLWindow(), fboInstance, readback);

        windowManager.exitGLContext(windowInstance);
        pendingSubframes[pendingCount++] = renderedSubframe;
        this.renderedCapture = false;

        if (retrieved)
            consume();
    }

    private void consume() {

        int subframe = pendingSubframes[0];

        for (int i = 1; i < pendingCount; i++)
            pendingSubframes[i - 1] = pendingSubframes[i];

        this.pendingCount--;

        VideoFrameUtility.accumulate(
                readback, renderWidth, renderHeight, scale, frameSum, outputWidth, outputHeight);

        if (subframe < subframes - 1)
            return;

        int slot = frameCursor;

        if (!awaitSlot(slot))
            return;

        byte[] frame = frames[slot];
        short[] audioFrame = audio ? audioFrames[slot] : null;
        VideoEncoderInstance frameEncoderVideoEncoderInstance = videoEncoderInstance;

        VideoFrameUtility.resolve(frameSum, subframes * scale * scale, frame);

        if (audio)
            recorderManager.mixExportAudio(resolveTime(encodedFrames, 0), audioFrame, audioFramesPerFrame);

        frameFutures[slot] = executeAsync(threadHandle, () -> {
            frameEncoderVideoEncoderInstance.encodeFrame(frame);
            frameEncoderVideoEncoderInstance.encodeAudio(audioFrame);
        });

        this.frameCursor = (slot + 1) % RecorderSetting.RECORDER_EXPORT_FRAME_SLOTS;
        this.encodedFrames++;
        recorderManager.reportExportProgress(encodedFrames);
    }

    private boolean awaitSlot(int slot) {

        Future<?> future = frameFutures[slot];

        if (future == null)
            return true;

        try {
            future.get();
            frameFutures[slot] = null;
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail(RecorderSetting.RECORDER_MESSAGE_INTERRUPTED);
            return false;
        } catch (ExecutionException e) {
            fail(RecorderSetting.RECORDER_MESSAGE_WRITE_FAILED + e.getCause().getMessage());
            return false;
        }
    }

    // End \\

    private void finish() {

        WindowInstance windowInstance = windowManager.enterGLContext(context.getWindow());

        if (pendingCount > 0 && pboInstance.tryRetrieve(readback)) {
            windowManager.exitGLContext(windowInstance);
            consume();
        } else
            windowManager.exitGLContext(windowInstance);

        if (!exporting || !awaitAll())
            return;

        boolean closed = videoEncoderInstance.close();
        String failure = videoEncoderInstance.getFailure();

        releaseExport();
        recorderManager.finishExport(closed, failure);
    }

    private boolean awaitAll() {

        for (int slot = 0; slot < RecorderSetting.RECORDER_EXPORT_FRAME_SLOTS; slot++)
            if (!awaitSlot(slot))
                return false;

        return true;
    }

    private void fail(String message) {

        awaitQuietly();
        videoEncoderInstance.abort();
        releaseExport();
        recorderManager.finishExport(false, message);
    }

    private void cancel() {

        awaitQuietly();
        videoEncoderInstance.abort();
        releaseExport();

        File file = recorderManager.getExportFile();

        if (file != null)
            file.delete();
    }

    private void awaitQuietly() {
        for (int slot = 0; slot < RecorderSetting.RECORDER_EXPORT_FRAME_SLOTS; slot++) {

            Future<?> future = frameFutures[slot];

            if (future == null)
                continue;

            try {
                future.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException e) {
                errorLog(RecorderSetting.RECORDER_MESSAGE_WRITE_FAILED + e.getCause().getMessage());
            }

            frameFutures[slot] = null;
        }
    }

    private void releaseExport() {

        WindowInstance windowInstance = context.getWindow();

        this.exporting = false;
        internal.endFixedClock();
        fboRenderSystem.clearCaptureTarget(windowInstance);
        windowInstance.clearFixedRenderSize();

        this.readback = null;
        this.frameSum = null;
        this.frames = null;
        this.audioFrames = null;
        recorderManager.releaseExportMix();
    }
}
