package editor.bootstrap.recorderpipeline.recording;

import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.util.RecordingCurveUtility;
import engine.util.mathematics.quaternions.Quaternion;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class RecordingVehicleTrackStruct extends RecordingTrackStruct {

    /*
     * One vehicle in a take: the type it was, how many masts, sails and doors
     * that type had when it was taken, and, sample by sample, how it lay and
     * how its rig stood — its turn, its rudder, its motors' throttle, its
     * envelope's inflation, whether it rode at anchor, and every mast's
     * brace, sail's hoist and door's opening, each kept in a
     * column of its own that holds one value per mast, sail or door per
     * sample. Its turn is carried on curves as a yaw, a pitch and a roll,
     * and each mast, sail and door has a curve slot of its own after the
     * inflation's.
     */

    // Identity
    private final String vehicleName;
    private final int mastCount;
    private final int sailCount;
    private final int doorCount;

    // Samples
    private final FloatArrayList orientationsW;
    private final FloatArrayList orientationsX;
    private final FloatArrayList orientationsY;
    private final FloatArrayList orientationsZ;
    private final FloatArrayList rudderAngles;
    private final FloatArrayList throttles;
    private final FloatArrayList inflations;
    private final IntArrayList anchored;
    private final FloatArrayList braceAngles;
    private final FloatArrayList sailHoists;
    private final FloatArrayList doorOpenings;

    // Scratch
    private final Quaternion orientationScratch;

    // Constructor \\

    public RecordingVehicleTrackStruct(String vehicleName, int mastCount, int sailCount, int doorCount) {

        // Identity
        this.vehicleName = vehicleName;
        this.mastCount = mastCount;
        this.sailCount = sailCount;
        this.doorCount = doorCount;

        // Samples
        this.orientationsW = new FloatArrayList();
        this.orientationsX = new FloatArrayList();
        this.orientationsY = new FloatArrayList();
        this.orientationsZ = new FloatArrayList();
        this.rudderAngles = new FloatArrayList();
        this.throttles = new FloatArrayList();
        this.inflations = new FloatArrayList();
        this.anchored = new IntArrayList();
        this.braceAngles = new FloatArrayList();
        this.sailHoists = new FloatArrayList();
        this.doorOpenings = new FloatArrayList();

        // Scratch
        this.orientationScratch = new Quaternion();
    }

    // Management \\

    public void addSample(float time, VehicleInstance vehicleInstance) {

        addPlace(time, vehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                vehicleInstance.getWorldPositionStruct().getPosition());

        orientationsW.add(vehicleInstance.getOrientation().getW());
        orientationsX.add(vehicleInstance.getOrientation().getX());
        orientationsY.add(vehicleInstance.getOrientation().getY());
        orientationsZ.add(vehicleInstance.getOrientation().getZ());
        rudderAngles.add(vehicleInstance.getRudderAngle());
        throttles.add(vehicleInstance.getThrottle());
        inflations.add(vehicleInstance.getInflation());
        anchored.add(vehicleInstance.isAnchored() ? 1 : 0);

        for (int i = 0; i < mastCount; i++)
            braceAngles.add(vehicleInstance.getBraceAngle(i));

        for (int i = 0; i < sailCount; i++)
            sailHoists.add(vehicleInstance.getSailHoist(i));

        for (int i = 0; i < doorCount; i++)
            doorOpenings.add(vehicleInstance.getDoorOpening(i));
    }

    public float blendPart(FloatArrayList column, int partCount, int partIndex, int sample, float blend) {

        float from = column.getFloat(sample * partCount + partIndex);

        if (sample + 1 >= size())
            return from;

        return from + (column.getFloat((sample + 1) * partCount + partIndex) - from) * blend;
    }

    // Curves \\

    @Override
    public String getTrackLabel() {
        return vehicleName;
    }

    @Override
    protected RecorderCurveProperty[] getCurveProperties() {
        return RecorderSetting.RECORDER_CURVE_PROPERTIES_VEHICLE;
    }

    @Override
    public int getCurveCount() {
        return RecorderSetting.RECORDER_CURVE_PROPERTIES_VEHICLE.length + mastCount + sailCount + doorCount;
    }

    @Override
    public RecorderCurveProperty getCurveProperty(int slot) {

        int partSlot = slot - RecorderSetting.RECORDER_CURVE_PROPERTIES_VEHICLE.length;

        if (partSlot < 0)
            return RecorderSetting.RECORDER_CURVE_PROPERTIES_VEHICLE[slot];

        if (partSlot < mastCount)
            return RecorderCurveProperty.BRACE;

        return partSlot < mastCount + sailCount ? RecorderCurveProperty.HOIST : RecorderCurveProperty.DOOR;
    }

    @Override
    public int getCurvePart(int slot) {

        int partSlot = slot - RecorderSetting.RECORDER_CURVE_PROPERTIES_VEHICLE.length;

        if (partSlot < 0)
            return super.getCurvePart(slot);

        if (partSlot < mastCount)
            return partSlot;

        return partSlot < mastCount + sailCount ? partSlot - mastCount : partSlot - mastCount - sailCount;
    }

    @Override
    public String getCurveLabel(int slot) {

        int part = getCurvePart(slot);

        return part < 0
                ? super.getCurveLabel(slot)
                : String.format(
                        RecorderSetting.RECORDER_CURVE_PART_FORMAT, getCurveProperty(slot).getLabel(), part + 1);
    }

    @Override
    public double readCurveSample(int slot, int sample) {

        RecorderCurveProperty property = getCurveProperty(slot);

        return switch (property) {
            case YAW, PITCH, ROLL -> RecordingCurveUtility.toEulerAngle(property, orientationScratch.set(
                    orientationsW.getFloat(sample),
                    orientationsX.getFloat(sample),
                    orientationsY.getFloat(sample),
                    orientationsZ.getFloat(sample)));
            case RUDDER -> rudderAngles.getFloat(sample);
            case THROTTLE -> throttles.getFloat(sample);
            case INFLATION -> inflations.getFloat(sample);
            case BRACE -> braceAngles.getFloat(sample * mastCount + getCurvePart(slot));
            case HOIST -> sailHoists.getFloat(sample * sailCount + getCurvePart(slot));
            case DOOR -> doorOpenings.getFloat(sample * doorCount + getCurvePart(slot));
            default -> readPlaceSample(property, sample);
        };
    }

    // Accessible \\

    public String getVehicleName() {
        return vehicleName;
    }

    public int getMastCount() {
        return mastCount;
    }

    public int getSailCount() {
        return sailCount;
    }

    public int getDoorCount() {
        return doorCount;
    }

    public FloatArrayList getOrientationsW() {
        return orientationsW;
    }

    public FloatArrayList getOrientationsX() {
        return orientationsX;
    }

    public FloatArrayList getOrientationsY() {
        return orientationsY;
    }

    public FloatArrayList getOrientationsZ() {
        return orientationsZ;
    }

    public FloatArrayList getRudderAngles() {
        return rudderAngles;
    }

    public FloatArrayList getThrottles() {
        return throttles;
    }

    public FloatArrayList getInflations() {
        return inflations;
    }

    public IntArrayList getAnchored() {
        return anchored;
    }

    public FloatArrayList getBraceAngles() {
        return braceAngles;
    }

    public FloatArrayList getSailHoists() {
        return sailHoists;
    }

    public FloatArrayList getDoorOpenings() {
        return doorOpenings;
    }
}
