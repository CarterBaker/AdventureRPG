package application.bootstrap.weatherpipeline.weathermanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.util.WeatherScaleUtility;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.SystemPackage;

class WeatherFlowSystem extends SystemPackage {

    /*
     * Keeps the day the weather runs on and how far the wind has carried the
     * clouds over the player. The storms follow from the day alone, so they
     * come round on the same clock as the sun and every player finds the same
     * weather at the same moment. The shared clock only moves when the system
     * clock ticks, so the day keeps its own count, advanced every frame and
     * steered gently onto the shared one; a stall or a leap past the resync
     * limit snaps it straight there. The clouds are carried by the wind over
     * the player's grid, as real wind carries them, through the world's own
     * scale. While the game is paused both stand still; while held they stand
     * wherever they were put, so a recording replays them, and once let go
     * the day snaps back onto the shared clock.
     */

    // Internal
    private WorldManager worldManager;
    private ClockManager clockManager;

    // Day
    private boolean daySynced;
    private double weatherDay;
    private double deltaDays;

    // Flow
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

        this.deltaDays = 0.0;

        if (!held && !clockManager.isPaused())
            advanceDay();
    }

    // Day \\

    private void advanceDay() {

        double sharedDay = clockManager.getCalendarDay();
        double deltaSeconds = internal.getDeltaTime();
        double daysPerSecond = clockManager.getCalendarHandle().getDaysPerDay() / WeatherSetting.SECONDS_PER_REAL_DAY;

        this.deltaDays = deltaSeconds * daysPerSecond;
        this.weatherDay += deltaDays;

        double drift = sharedDay - weatherDay;

        if (!daySynced || Math.abs(drift) > WeatherSetting.WEATHER_FLOW_RESYNC_SECONDS * daysPerSecond) {
            this.weatherDay = sharedDay;
            this.daySynced = true;
            return;
        }

        this.weatherDay += drift * Math.min(1.0, deltaSeconds * WeatherSetting.WEATHER_FLOW_SYNC_RATE);
    }

    // Flow \\

    void carryFlow(float windX, float windZ) {

        double reach = WeatherScaleUtility.kphToBlocksPerSecond(
                worldManager.getActiveWorld(), WeatherSetting.WEATHER_FLOW_SPEED_KPH)
                * WeatherSetting.SECONDS_PER_REAL_DAY * deltaDays;

        this.offsetXBlocks += windX * reach;
        this.offsetZBlocks += windZ * reach;
    }

    // Hold \\

    void holdFlow(double calendarDay, double offsetXBlocks, double offsetZBlocks) {

        this.held = true;
        this.weatherDay = calendarDay;
        this.offsetXBlocks = offsetXBlocks;
        this.offsetZBlocks = offsetZBlocks;
    }

    void releaseFlow() {

        this.held = false;
        this.daySynced = false;
    }

    // Accessible \\

    double getWeatherDay() {
        return weatherDay;
    }

    double getOffsetXBlocks() {
        return offsetXBlocks;
    }

    double getOffsetZBlocks() {
        return offsetZBlocks;
    }
}
