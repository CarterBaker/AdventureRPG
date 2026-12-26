package application.bootstrap.worldpipeline.particle;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.StructPackage;

public class PuffRingStruct extends StructPackage {

    /*
     * The last puffs thrown up anywhere, snow, sparks, sawdust or steam, for every window to draw those it can see:
     * whose world, how its flakes look and fly, where in absolute blocks, how many flakes and how fast they fly. A puff
     * is numbered as it is written and the ring keeps the newest, so each window remembers the number it has read up to
     * and none waits on another.
     */

    // Puffs
    private final WorldHandle[] worldHandles;
    private final PuffStyleStruct[] puffStyleStructs;
    private final double[] placeX;
    private final float[] placeY;
    private final double[] placeZ;
    private final int[] flakes;
    private final float[] speeds;

    // State
    private long written;

    // Constructor \\

    public PuffRingStruct() {

        // Puffs
        this.worldHandles = new WorldHandle[WorldSetting.PUFF_RING];
        this.puffStyleStructs = new PuffStyleStruct[WorldSetting.PUFF_RING];
        this.placeX = new double[WorldSetting.PUFF_RING];
        this.placeY = new float[WorldSetting.PUFF_RING];
        this.placeZ = new double[WorldSetting.PUFF_RING];
        this.flakes = new int[WorldSetting.PUFF_RING];
        this.speeds = new float[WorldSetting.PUFF_RING];
    }

    // Management \\

    public void add(
            WorldHandle worldHandle,
            PuffStyleStruct puffStyleStruct,
            double x,
            float y,
            double z,
            int flakeCount,
            float speed) {

        int slot = toSlot(written++);

        worldHandles[slot] = worldHandle;
        puffStyleStructs[slot] = puffStyleStruct;
        placeX[slot] = x;
        placeY[slot] = y;
        placeZ[slot] = z;
        flakes[slot] = flakeCount;
        speeds[slot] = speed;
    }

    // Utility \\

    private int toSlot(long puff) {
        return (int) (puff & WorldSetting.PUFF_RING_MASK);
    }

    // Accessible \\

    public long getWritten() {
        return written;
    }

    public WorldHandle getWorldHandle(long puff) {
        return worldHandles[toSlot(puff)];
    }

    public PuffStyleStruct getPuffStyle(long puff) {
        return puffStyleStructs[toSlot(puff)];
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
