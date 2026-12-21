package editor.bootstrap.recorderpipeline.recording;

import editor.bootstrap.recorderpipeline.util.RecordingSampleUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;

public abstract class RecordingTrackStruct extends RecordingCurveTrackStruct {

    /*
     * The samples every moving thing in a take shares: when each was taken, in
     * seconds from the start of the take, and where — a chunk coordinate and a
     * position local to that chunk. Each kind of track adds its own columns
     * beside these, one list per field, so a track of any length stores no
     * object per sample. Its position is the first three slots any curve of it
     * can carry.
     */

    // Samples
    protected final FloatArrayList times;
    protected final LongArrayList chunkCoordinates;
    protected final FloatArrayList positionsX;
    protected final FloatArrayList positionsY;
    protected final FloatArrayList positionsZ;

    // Constructor \\

    protected RecordingTrackStruct() {

        // Samples
        this.times = new FloatArrayList();
        this.chunkCoordinates = new LongArrayList();
        this.positionsX = new FloatArrayList();
        this.positionsY = new FloatArrayList();
        this.positionsZ = new FloatArrayList();
    }

    // Management \\

    protected void addPlace(float time, long chunkCoordinate, Vector3 position) {
        addPlace(time, chunkCoordinate, position.x, position.y, position.z);
    }

    protected void addPlace(float time, long chunkCoordinate, float x, float y, float z) {

        times.add(time);
        chunkCoordinates.add(chunkCoordinate);
        positionsX.add(x);
        positionsY.add(y);
        positionsZ.add(z);
    }

    public int findSample(float time) {
        return RecordingSampleUtility.findSample(times, time);
    }

    // Curves \\

    protected double readPlaceSample(RecorderCurveProperty property, int sample) {
        return switch (property) {
            case POSITION_X -> positionsX.getFloat(sample);
            case POSITION_Y -> positionsY.getFloat(sample);
            case POSITION_Z -> positionsZ.getFloat(sample);
            default -> throwException("A place holds no " + property.getLabel() + ".");
        };
    }

    // Accessible \\

    public float getEndTime() {
        return times.getFloat(times.size() - 1);
    }

    public float getTime(int index) {
        return times.getFloat(index);
    }

    public long getChunkCoordinate(int index) {
        return chunkCoordinates.getLong(index);
    }

    public float getPositionX(int index) {
        return positionsX.getFloat(index);
    }

    public float getPositionY(int index) {
        return positionsY.getFloat(index);
    }

    public float getPositionZ(int index) {
        return positionsZ.getFloat(index);
    }

    @Override
    public FloatArrayList getTimes() {
        return times;
    }

    public LongArrayList getChunkCoordinates() {
        return chunkCoordinates;
    }

    public FloatArrayList getPositionsX() {
        return positionsX;
    }

    public FloatArrayList getPositionsY() {
        return positionsY;
    }

    public FloatArrayList getPositionsZ() {
        return positionsZ;
    }
}
