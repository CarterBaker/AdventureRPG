package application.bootstrap.weatherpipeline.snow;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.StructPackage;

public class SnowPuffRingStruct extends StructPackage {

    /*
     * The last puffs of snow thrown up anywhere, for every window to draw those it can see: whose world and which snow,
     * where in absolute blocks, how many flakes and how fast they fly. A puff is numbered as it is written and the ring
     * keeps the newest, so each window remembers the number it has read up to and none waits on another.
     */

    // Puffs
    private final WorldHandle[] worldHandles;
    private final SnowHandle[] snowHandles;
    private final double[] placeX;
    private final float[] placeY;
    private final double[] placeZ;
    private final int[] flakes;
    private final float[] speeds;

    // State
    private long written;

    // Constructor \\

    public SnowPuffRingStruct() {

        // Puffs
        this.worldHandles = new WorldHandle[WeatherSetting.SNOW_PUFF_RING];
        this.snowHandles = new SnowHandle[WeatherSetting.SNOW_PUFF_RING];
        this.placeX = new double[WeatherSetting.SNOW_PUFF_RING];
        this.placeY = new float[WeatherSetting.SNOW_PUFF_RING];
        this.placeZ = new double[WeatherSetting.SNOW_PUFF_RING];
        this.flakes = new int[WeatherSetting.SNOW_PUFF_RING];
        this.speeds = new float[WeatherSetting.SNOW_PUFF_RING];
    }

    // Management \\

    public void add(
            WorldHandle worldHandle,
            SnowHandle snowHandle,
            double x,
            float y,
            double z,
            int flakeCount,
            float speed) {

        int slot = toSlot(written++);

        worldHandles[slot] = worldHandle;
        snowHandles[slot] = snowHandle;
        placeX[slot] = x;
        placeY[slot] = y;
        placeZ[slot] = z;
        flakes[slot] = flakeCount;
        speeds[slot] = speed;
    }

    // Utility \\

    private int toSlot(long puff) {
        return (int) (puff & WeatherSetting.SNOW_PUFF_RING_MASK);
    }

    // Accessible \\

    public long getWritten() {
        return written;
    }

    public WorldHandle getWorldHandle(long puff) {
        return worldHandles[toSlot(puff)];
    }

    public SnowHandle getSnowHandle(long puff) {
        return snowHandles[toSlot(puff)];
    }

    public double getX(long puff) {
        return placeX[toSlot(puff)];
    }

    public float getY(long puff) {
        return placeY[toSlot(puff)];
    }

    public double getZ(long puff) {
        return placeZ[toSlot(puff)];
    }

    public int getFlakes(long puff) {
        return flakes[toSlot(puff)];
    }

    public float getSpeed(long puff) {
        return speeds[toSlot(puff)];
    }
}
