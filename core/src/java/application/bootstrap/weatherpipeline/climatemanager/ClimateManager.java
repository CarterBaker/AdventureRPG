package application.bootstrap.weatherpipeline.climatemanager;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.climate.AirStruct;
import application.bootstrap.weatherpipeline.climate.ClimateHandle;
import application.bootstrap.weatherpipeline.climate.StormFieldStruct;
import application.bootstrap.weatherpipeline.util.ClimateUtility;
import application.bootstrap.weatherpipeline.util.StormUtility;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;

public class ClimateManager extends ManagerPackage {

    /*
     * Owns every planet's climate and answers what the air over any place is
     * doing at any moment. A climate is worked out off the main thread the
     * first time hasClimate() is asked for it, one planet at a time, and
     * again when its lands are repainted, the old one serving until the new
     * is done. To read the air, lay a storm field out for the moment, then
     * sample as many places from it as needed; both are pure functions of
     * planet, day and place, so any thread may do either with its own field,
     * and any day, past or coming, can be asked for. resolveAirAt() does both
     * for a single place with the thread's own scratch, and resolveAirIn()
     * reads a field laid out already; either answer holds until that thread
     * asks again. openClimate() waits for a climate that cannot be done
     * without.
     */

    // Internal
    private ThreadHandle threadHandle;
    private ClockManager clockManager;
    private BiomeManager biomeManager;
    private WorldManager worldManager;
    private ClimateBuildBranch climateBuildBranch;
    private AirAsyncContainer airAsyncContainer;

    // Palette
    private ConcurrentHashMap<WorldHandle, ClimateHandle> worldHandle2ClimateHandle;

    // Build
    private WorldHandle builtWorldHandle;
    private ClimateHandle builtClimateHandle;
    private Future<?> buildFuture;

    // Internal \\

    @Override
    protected void create() {

        this.climateBuildBranch = create(ClimateBuildBranch.class);
        this.airAsyncContainer = create(AirAsyncContainer.class);

        // Palette
        this.worldHandle2ClimateHandle = new ConcurrentHashMap<>();
    }

    @Override
    protected void get() {

        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);
        this.clockManager = get(ClockManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.worldManager = get(WorldManager.class);
    }

    @Override
    protected void update() {

        if (buildFuture == null)
            return;

        if (!buildFuture.isDone()) {
            worldManager.requestMap(builtWorldHandle);
            return;
        }

        settleBuild();
    }

    // On-Demand \\

    public boolean hasClimate(WorldHandle worldHandle) {

        ClimateHandle climateHandle = worldHandle2ClimateHandle.get(worldHandle);
        int landRevision = biomeManager.getRevision() + worldHandle.getMap().getRevision();

        if (buildFuture == null
                && (climateHandle == null || climateHandle.getLandRevision() != landRevision)
                && worldManager.requestMap(worldHandle))
            requestClimate(worldHandle, landRevision);

        return climateHandle != null;
    }

    private void requestClimate(WorldHandle worldHandle, int landRevision) {

        ClimateHandle climateHandle = create(ClimateHandle.class);

        this.builtWorldHandle = worldHandle;
        this.builtClimateHandle = climateHandle;
        this.buildFuture = executeAsync(
                threadHandle, () -> climateBuildBranch.build(worldHandle, climateHandle, landRevision));
    }

    public void openClimate(WorldHandle worldHandle) {

        if (hasClimate(worldHandle))
            return;

        worldManager.openMap(worldHandle);

        while (!hasClimate(worldHandle))
            settleBuild();
    }

    private void settleBuild() {

        try {
            buildFuture.get();
        } catch (InterruptedException | ExecutionException e) {
            throwException("The climate of \"" + builtWorldHandle.getWorldName() + "\" could not be worked out", e);
        }

        worldHandle2ClimateHandle.put(builtWorldHandle, builtClimateHandle);
        this.buildFuture = null;
    }

    // Air \\

    public void layStorms(WorldHandle worldHandle, double calendarDay, StormFieldStruct stormFieldStruct) {
        StormUtility.layField(
                worldHandle, worldHandle2ClimateHandle.get(worldHandle), calendarDay,
                ClimateUtility.resolveRadiusChunks(worldHandle),
                clockManager.resolveDeclination(worldHandle, calendarDay), stormFieldStruct);
    }

    public void sampleAir(StormFieldStruct stormFieldStruct, double blockX, double blockZ, AirStruct airStruct) {

        ClimateHandle climateHandle = stormFieldStruct.getClimateHandle();

        ClimateUtility.resolveDirection(stormFieldStruct.getWorldHandle(), blockX, blockZ, airStruct.getDirection());
        StormUtility.sampleAir(stormFieldStruct, airStruct);

        float severity = climateHandle.resolveSeverity(airStruct.getLift());

        airStruct.setShares(severity, climateHandle.resolveBreeze(severity, airStruct.getWindSpeed()));
    }

    public AirStruct resolveAirAt(WorldHandle worldHandle, double blockX, double blockZ, double calendarDay) {

        AirAsyncContainer scratch = airAsyncContainer.getInstance();

        if (!scratch.stormFieldStruct.holds(worldHandle, calendarDay, 0.0))
            layStorms(worldHandle, calendarDay, scratch.stormFieldStruct);

        return resolveAirIn(scratch.stormFieldStruct, blockX, blockZ);
    }

    public AirStruct resolveAirIn(StormFieldStruct stormFieldStruct, double blockX, double blockZ) {

        AirAsyncContainer scratch = airAsyncContainer.getInstance();
        AirStruct airStruct = scratch.airStruct;

        sampleAir(stormFieldStruct, blockX, blockZ, airStruct);

        return airStruct;
    }
}
