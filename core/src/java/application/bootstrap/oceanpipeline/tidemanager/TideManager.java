package application.bootstrap.oceanpipeline.tidemanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.worldpipeline.util.TideUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;

public class TideManager extends ManagerPackage {

    /*
     * Owns the world's one tide, raised by the moon itself. Every frame the
     * global clock places the moon and the sun on the sky exactly as the sky
     * draws them, seen from the world's equator on its reference meridian,
     * and each lifts the sea into two bulges, one beneath it
     * and one opposite, so high water follows the moon overhead and underfoot
     * and arrives later every day. The moon pulls harder the closer it passes
     * and not at all in a calendar without one, the sun harder near
     * perihelion; the weaker sun adds springs at
     * new and full moon and neaps at the quarters. The surface is published
     * twice: as a continuous height every renderer and physics read, and as
     * quantized liquid levels held a lead above it, so the voxel sea already
     * covers wherever the live surface is about to be on the way up and
     * still covers it on the way down, and no chunk is ever caught short of
     * the water drawn over it. World-streaming threads read the levels
     * without a lock. A run that must reproduce exactly, the benchmark, holds
     * the sea still at its mean level, so the water it generates never
     * depends on the hour it ran.
     */

    // Internal
    private ClockManager clockManager;

    // Tide
    private float tideOffsetBlocks;
    private float surfaceHeightBlocks;
    private volatile int surfaceLevels;
    private boolean held;

    // Scratch
    private final Vector3 bodyDirection = new Vector3();

    // Base \\

    @Override
    protected void create() {

        // Tide
        settleAtMean();
    }

    @Override
    protected void get() {
        this.clockManager = get(ClockManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        if (held)
            return;

        ClockHandle clockHandle = clockManager.getClockHandle();
        double siderealTime = CelestialUtility.resolveSiderealTime(
                clockHandle.getRawTimeOfDay(),
                clockHandle.getSolarPlace());
        float sizeScale = clockHandle.getLunarSizeScale();
        double solarNearness = 1.0 / clockHandle.getSolarDistance();

        CelestialUtility.resolveHorizonDirection(clockHandle.getLunarPlace(), siderealTime, 0.0, bodyDirection);
        double lunarPull = EngineSetting.OCEAN_TIDE_LUNAR_SHARE * sizeScale * sizeScale * sizeScale
                * computeBulge(bodyDirection);

        CelestialUtility.resolveHorizonDirection(clockHandle.getSolarPlace(), siderealTime, 0.0, bodyDirection);
        double solarPull = EngineSetting.OCEAN_TIDE_SOLAR_SHARE * solarNearness * solarNearness * solarNearness
                * computeBulge(bodyDirection);

        tideOffsetBlocks = (float) (EngineSetting.OCEAN_TIDE_AMPLITUDE_BLOCKS
                * Math.max(-1.0, Math.min(1.0, lunarPull + solarPull)));
        surfaceHeightBlocks = EngineSetting.TERRAIN_SEA_LEVEL_BLOCKS + 1f + tideOffsetBlocks;
        surfaceLevels = TideUtility.toVoxelSurfaceLevels(surfaceHeightBlocks);
    }

    // Hold \\

    // The sea held still at its mean level from now on
    public void holdStill() {
        this.held = true;
        settleAtMean();
    }

    private void settleAtMean() {
        this.tideOffsetBlocks = 0f;
        this.surfaceHeightBlocks = EngineSetting.TERRAIN_SEA_LEVEL_BLOCKS + 1f;
        this.surfaceLevels = TideUtility.toVoxelSurfaceLevels(surfaceHeightBlocks);
    }

    // Height of the two tidal bulges a body raises under a direction toward it: 1 with the body overhead or
    // underfoot, -1 with it on the horizon
    private double computeBulge(Vector3 direction) {
        return 2.0 * direction.y * direction.y - 1.0;
    }

    // Accessible \\

    public float getTideOffsetBlocks() {
        return tideOffsetBlocks;
    }

    public float getSurfaceHeightBlocks() {
        return surfaceHeightBlocks;
    }

    public int getSurfaceLevels() {
        return surfaceLevels;
    }
}
