package editor.bootstrap.recorderpipeline.recording;

import java.nio.ByteBuffer;
import java.util.concurrent.Future;
import java.util.zip.Inflater;

import application.bootstrap.renderpipeline.fbo.FBOInstance;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class DevOverlayPlaybackStruct extends StructPackage {

    /*
     * What playing one overlay back in a Dev window holds between frames:
     * the target made from the overlay's own definition that the frames are
     * written into, the frame wanted at the playhead, the frame last unpacked
     * and the size it was written at, the frame being unpacked on the
     * encoding thread, and a frame that could not be read so it is never
     * tried again. The unpacking buffers and the upload buffer belong to that
     * thread while a frame is unpacked.
     */

    // Identity
    private final RecorderOverlay overlay;

    // Target
    private FBOInstance fboInstance;

    // Wanted
    private RecordingOverlayStreamStruct recordingOverlayStreamStruct;
    private int wantedFrame;

    // Decoded
    private RecordingOverlayStreamStruct decodedStreamRecordingOverlayStreamStruct;
    private int decodedFrame;
    private int decodedWidth;
    private int decodedHeight;

    // Refused
    private RecordingOverlayStreamStruct refusedStreamRecordingOverlayStreamStruct;
    private int refusedFrame;

    // Unpacking
    private byte[] pixels;
    private byte[] difference;
    private ByteBuffer upload;
    private final Inflater inflater;

    // Job
    private Future<?> job;
    private RecordingOverlayStreamStruct jobStreamRecordingOverlayStreamStruct;
    private int jobFrame;
    private boolean jobFailed;

    // Constructor \\

    public DevOverlayPlaybackStruct(RecorderOverlay overlay) {

        // Identity
        this.overlay = overlay;

        // Unpacking
        this.inflater = new Inflater();

        clearWanted();
        clearDecoded();
        this.refusedFrame = EngineSetting.INDEX_NOT_FOUND;
    }

    // Wanted \\

    public void want(RecordingOverlayStreamStruct streamRecordingOverlayStreamStruct, int frame) {

        this.recordingOverlayStreamStruct = streamRecordingOverlayStreamStruct;
        this.wantedFrame = frame;
    }

    public void clearWanted() {

        this.recordingOverlayStreamStruct = null;
        this.wantedFrame = EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean isWanting() {
        return recordingOverlayStreamStruct != null;
    }

    public boolean isSettled() {
        return job == null
                && (recordingOverlayStreamStruct == null || isDecoded(recordingOverlayStreamStruct, wantedFrame)
                || isRefused(recordingOverlayStreamStruct, wantedFrame));
    }

    // Decoded \\

    public boolean isDecoded(RecordingOverlayStreamStruct recordingOverlayStreamStruct, int frame) {
        return decodedStreamRecordingOverlayStreamStruct == recordingOverlayStreamStruct && decodedFrame == frame;
    }

    public void setDecoded(
            RecordingOverlayStreamStruct recordingOverlayStreamStruct,
            int frame,
            int width,
            int height) {

        this.decodedStreamRecordingOverlayStreamStruct = recordingOverlayStreamStruct;
        this.decodedFrame = frame;
        this.decodedWidth = width;
        this.decodedHeight = height;
    }

    public void clearDecoded() {

        this.decodedStreamRecordingOverlayStreamStruct = null;
        this.decodedFrame = EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean hasDecoded() {
        return decodedStreamRecordingOverlayStreamStruct != null;
    }

    // Refused \\

    public boolean isRefused(RecordingOverlayStreamStruct recordingOverlayStreamStruct, int frame) {
        return refusedStreamRecordingOverlayStreamStruct == recordingOverlayStreamStruct && refusedFrame == frame;
    }

    public void refuse(RecordingOverlayStreamStruct recordingOverlayStreamStruct, int frame) {

        this.refusedStreamRecordingOverlayStreamStruct = recordingOverlayStreamStruct;
        this.refusedFrame = frame;
    }

    // Unpacking \\

    public void ensureUnpacking(int width, int height) {

        int length = width * height * EngineSetting.BYTES_PER_PIXEL_BGRA;

        if (pixels != null && pixels.length == length)
            return;

        this.pixels = new byte[length];
        this.difference = new byte[length];
        this.upload = ByteBuffer.allocateDirect(length);
        clearDecoded();
    }

    // Job \\

    public void beginJob(Future<?> job, RecordingOverlayStreamStruct recordingOverlayStreamStruct, int frame) {

        this.job = job;
        this.jobStreamRecordingOverlayStreamStruct = recordingOverlayStreamStruct;
        this.jobFrame = frame;
        this.jobFailed = false;
    }

    public void failJob() {
        this.jobFailed = true;
    }

    public void clearJob() {

        this.job = null;
        this.jobStreamRecordingOverlayStreamStruct = null;
    }

    // Release \\

    public void release() {

        clearWanted();
        clearDecoded();
        this.refusedStreamRecordingOverlayStreamStruct = null;
        this.pixels = null;
        this.difference = null;
        this.upload = null;
        clearJob();
    }

    // Accessible \\

    public RecorderOverlay getOverlay() {
        return overlay;
    }

    public FBOInstance getFbo() {
        return fboInstance;
    }

    public void setFbo(FBOInstance fboInstance) {
        this.fboInstance = fboInstance;
    }

    public RecordingOverlayStreamStruct getWantedStream() {
        return recordingOverlayStreamStruct;
    }

    public int getWantedFrame() {
        return wantedFrame;
    }

    public RecordingOverlayStreamStruct getDecodedStream() {
        return decodedStreamRecordingOverlayStreamStruct;
    }

    public int getDecodedFrame() {
        return decodedFrame;
    }

    public int getDecodedWidth() {
        return decodedWidth;
    }

    public int getDecodedHeight() {
        return decodedHeight;
    }

    public byte[] getPixels() {
        return pixels;
    }

    public byte[] getDifference() {
        return difference;
    }

    public ByteBuffer getUpload() {
        return upload;
    }

    public Inflater getInflater() {
        return inflater;
    }

    public boolean hasJob() {
        return job != null;
    }

    public Future<?> getJob() {
        return job;
    }

    public RecordingOverlayStreamStruct getJobStream() {
        return jobStreamRecordingOverlayStreamStruct;
    }

    public int getJobFrame() {
        return jobFrame;
    }

    public boolean isJobFailed() {
        return jobFailed;
    }
}
