package application.bootstrap.weatherpipeline.weathermanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.util.WeatherFlowUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.SystemPackage;

class WeatherFlowSystem extends SystemPackage {

    /*
     * Scrolls the static weather image across the world. The offset is a
     * closed-form function of the world's shared time in game seconds, so the
     * prevailing kph runs on the same clock as the sun and every player reads
     * the same weather at the same moment. The shared clock only moves when
     * the system clock ticks, so the flow keeps its own clock, advanced every
     * frame by the frame's delta in game seconds and steered gently onto the
     * shared one; a world switch or a stall past the resync limit snaps it
     * straight back. Where the image stands on the clock is
     * WeatherFlowUtility's: the prevailing kph through the world's own scale
     * and rotation, and a two-wave cross-stream meander so storms do not
     * always arrive from the same bearing. While the game is paused the flow
     * stands still; while held it stands wherever it was put, so a recording
     * replays it, and once let go it snaps back onto the shared clock.
     */

    // Internal
    private WorldManager worldManager;
    private ClockManager clockManager;

    // Flow
    private boolean flowSynced;
    private double flowSeconds;
    private double offsetXBlocks;
    private double offsetZBlocks;

    // Hold
    private boolean held;

    // Internal \\

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.clockManager = get(ClockManager.class);
    }

    @Override
    protected void awake() {
        if (worldManager.getActiveWorld() == null)
            throwException("WeatherFlowSystem could not resolve an active world.");
    }

    @Override
    protected void update() {

        if (held || clockManager.isPaused())
            return;

        WorldHandle worldHandle = worldManager.getActiveWorld();

        advanceFlowSeconds();

        this.offsetXBlocks = WeatherFlowUtility.resolveOffsetXBlocks(worldHandle, flowSeconds);
        this.offsetZBlocks = WeatherFlowUtility.resolveOffsetZBlocks(worldHandle, flowSeconds);
    }

    // Flow Clock \\

    private void advanceFlowSeconds() {

        double sharedSeconds = clockManager.getClockHandle().getGameSecondsElapsed();
        double timeScale = clockManager.getCalendarHandle().getDaysPerDay();
        double deltaSeconds = internal.getDeltaTime();

        this.flowSeconds += deltaSeconds * timeScale;

        double drift = sharedSeconds - flowSeconds;

        if (!flowSynced || Math.abs(drift) > WeatherSetting.WEATHER_FLOW_RESYNC_SECONDS * timeScale) {
            this.flowSeconds = sharedSeconds;
            this.flowSynced = true;
            return;
        }

        this.flowSeconds += drift * Math.min(1.0, deltaSeconds * WeatherSetting.WEATHER_FLOW_SYNC_RATE);
    }

    // Hold \\

    void holdFlow(double offsetXBlocks, double offsetZBlocks) {

        this.held = true;
        this.offsetXBlocks = offsetXBlocks;
        this.offsetZBlocks = offsetZBlocks;
    }

    void releaseFlow() {

        this.held = false;
        this.flowSynced = false;
    }

    // Accessible \\

    double getOffsetXBlocks() {
        return offsetXBlocks;
    }

    double getOffsetZBlocks() {
        return offsetZBlocks;
    }
}
