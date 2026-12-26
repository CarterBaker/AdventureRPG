package application.bootstrap.weatherpipeline.climate;

import java.util.Arrays;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.StructPackage;

public class StormFieldStruct extends StructPackage {

    /*
     * Every high and low over one planet at one moment, laid out in lanes:
     * one lane to a wind belt, its storms in order round the planet, so a
     * place looks only at the few near it. StormUtility lays it out and reads
     * it; nothing writes it after, so one field serves many threads. Laying
     * it out again reuses its storage.
     */

    // Moment
    private WorldHandle worldHandle;
    private ClimateHandle climateHandle;
    private double calendarDay;
    private double radiusChunks;
    private double beltShift;

    // Lanes
    private int laneCount;
    private double[] lanePositions;
    private double[] laneReaches;
    private double[] laneTurns;
    private int[] laneFirsts;
    private int[] laneSizes;
    private int[] laneKinds;

    // Storms
    private int stormCount;
    private double[] frames;
    private float[] strengths;
    private float[] radii;
    private float[] windings;

    // Constructor \\

    public StormFieldStruct() {

        // Moment
        this.calendarDay = Double.NaN;

        // Lanes
        this.lanePositions = new double[0];

        // Storms
        this.frames = new double[0];
        this.strengths = new float[0];
        this.radii = new float[0];
        this.windings = new float[0];
    }

    // Management \\

    public void begin(
            WorldHandle worldHandle,
            ClimateHandle climateHandle,
            double calendarDay,
            double radiusChunks,
            double beltShift) {

        this.worldHandle = worldHandle;
        this.climateHandle = climateHandle;
        this.calendarDay = calendarDay;
        this.radiusChunks = radiusChunks;
        this.beltShift = beltShift;
        this.laneCount = 0;
        this.stormCount = 0;

        int lanes = climateHandle.getBeltCount() * WeatherSetting.STORM_HEMISPHERES;

        if (lanePositions.length >= lanes)
            return;

        this.lanePositions = new double[lanes];
        this.laneReaches = new double[lanes];
        this.laneTurns = new double[lanes];
        this.laneFirsts = new int[lanes];
        this.laneSizes = new int[lanes];
        this.laneKinds = new int[lanes];
    }

    public int addLane(double position, double reach, double turns, int size, int kind) {

        int lane = laneCount++;

        lanePositions[lane] = position;
        laneReaches[lane] = reach;
        laneTurns[lane] = turns;
        laneFirsts[lane] = stormCount;
        laneSizes[lane] = size;
        laneKinds[lane] = kind;
        stormCount += size;

        if (strengths.length < stormCount) {
            this.frames = Arrays.copyOf(frames, stormCount * WeatherSetting.STORM_FRAME_VALUES);
            this.strengths = Arrays.copyOf(strengths, stormCount);
            this.radii = Arrays.copyOf(radii, stormCount);
            this.windings = Arrays.copyOf(windings, stormCount);
        }

        return laneFirsts[lane];
    }

    public void setStorm(int storm, double longitude, double latitude, float strength, float radius, float winding) {

        double cosLongitude = Math.cos(longitude);
        double sinLongitude = Math.sin(longitude);
        double cosLatitude = Math.cos(latitude);
        double sinLatitude = Math.sin(latitude);
        int offset = storm * WeatherSetting.STORM_FRAME_VALUES;

        frames[offset++] = sinLongitude * cosLatitude;
        frames[offset++] = sinLatitude;
        frames[offset++] = cosLongitude * cosLatitude;
        frames[offset++] = cosLongitude;
        frames[offset++] = 0.0;
        frames[offset++] = -sinLongitude;
        frames[offset++] = -sinLongitude * sinLatitude;
        frames[offset++] = cosLatitude;
        frames[offset] = -cosLongitude * sinLatitude;
        strengths[storm] = strength;
        radii[storm] = radius;
        windings[storm] = winding;
    }

    // Accessible \\

    public boolean holds(WorldHandle worldHandle, double calendarDay, double toleranceDays) {
        return this.worldHandle == worldHandle && Math.abs(calendarDay - this.calendarDay) <= toleranceDays;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public ClimateHandle getClimateHandle() {
        return climateHandle;
    }

    public double getCalendarDay() {
        return calendarDay;
    }

    public double getRadiusChunks() {
        return radiusChunks;
    }

    public double getBeltShift() {
        return beltShift;
    }

    public int getLaneCount() {
        return laneCount;
    }

    public double getLanePosition(int lane) {
        return lanePositions[lane];
    }

    public double getLaneReach(int lane) {
        return laneReaches[lane];
    }

    public double getLaneTurns(int lane) {
        return laneTurns[lane];
    }

    public int getLaneFirst(int lane) {
        return laneFirsts[lane];
    }

    public int getLaneSize(int lane) {
        return laneSizes[lane];
    }

    public int getLaneKind(int lane) {
        return laneKinds[lane];
    }

    public double resolveAlong(int storm, int axis, double x, double y, double z) {

        int offset = storm * WeatherSetting.STORM_FRAME_VALUES + axis;

        return frames[offset + WeatherSetting.STORM_FRAME_X] * x + frames[offset + WeatherSetting.STORM_FRAME_Y] * y
                + frames[offset + WeatherSetting.STORM_FRAME_Z] * z;
    }

    public float getStrength(int storm) {
        return strengths[storm];
    }

    public float getRadius(int storm) {
        return radii[storm];
    }

    public float getWinding(int storm) {
        return windings[storm];
    }
}
