package application.bootstrap.weatherpipeline.snow;

import java.util.concurrent.Future;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.StructPackage;

public class SnowPackStruct extends StructPackage {

    /*
     * One working-out of the snow around a grid, handed to a worker and back:
     * where its window of nodes stands and the quarter day it begins at, the
     * climate of the year up to it, laid out on the main thread, and what lies
     * at every node and height band when that quarter day begins and when it
     * ends.
     */

    // Place
    private WorldHandle worldHandle;
    private SnowHandle snowHandle;
    private int originChunkX;
    private int originChunkZ;
    private long step;

    // Climate
    private long firstDay;
    private float[] baseTemperatures;
    private float[] temperatureVariances;
    private String[] seasonNames;
    private boolean weatherKnown;

    // Result
    private final float[] startDepths;
    private final float[] endDepths;
    private Future<?> future;

    // Constructor \\

    public SnowPackStruct() {

        // Climate
        this.baseTemperatures = new float[0];
        this.temperatureVariances = new float[0];
        this.seasonNames = new String[0];

        // Result
        this.startDepths = new float[WeatherSetting.SNOW_LEVEL_COUNT];
        this.endDepths = new float[WeatherSetting.SNOW_LEVEL_COUNT];
    }

    // Management \\

    public void place(WorldHandle worldHandle, SnowHandle snowHandle, int originChunkX, int originChunkZ, long step) {

        this.worldHandle = worldHandle;
        this.snowHandle = snowHandle;
        this.originChunkX = originChunkX;
        this.originChunkZ = originChunkZ;
        this.step = step;
    }

    public void layClimate(long firstDay, int days, boolean weatherKnown) {

        this.firstDay = firstDay;
        this.weatherKnown = weatherKnown;

        if (seasonNames.length == days)
            return;

        this.baseTemperatures = new float[days];
        this.temperatureVariances = new float[days];
        this.seasonNames = new String[days];
    }

    public void setFuture(Future<?> future) {
        this.future = future;
    }

    // Accessible \\

    public boolean isReady() {
        return future != null && future.isDone();
    }

    public boolean holds(WorldHandle worldHandle, int originChunkX, int originChunkZ, long step) {
        return this.worldHandle == worldHandle
                && this.originChunkX == originChunkX
                && this.originChunkZ == originChunkZ
                && this.step == step;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public SnowHandle getSnowHandle() {
        return snowHandle;
    }

    public int getOriginChunkX() {
        return originChunkX;
    }

    public int getOriginChunkZ() {
        return originChunkZ;
    }

    public long getStep() {
        return step;
    }

    public long getFirstDay() {
        return firstDay;
    }

    public float[] getBaseTemperatures() {
        return baseTemperatures;
    }

    public float[] getTemperatureVariances() {
        return temperatureVariances;
    }

    public String[] getSeasonNames() {
        return seasonNames;
    }

    public boolean isWeatherKnown() {
        return weatherKnown;
    }

    public float[] getStartDepths() {
        return startDepths;
    }

    public float[] getEndDepths() {
        return endDepths;
    }
}
