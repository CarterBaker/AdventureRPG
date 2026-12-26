package application.bootstrap.weatherpipeline.windmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.wind.WindData;
import application.bootstrap.weatherpipeline.wind.WindHandle;
import application.bootstrap.weatherpipeline.wind.WindInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WindManager extends ManagerPackage {

    /*
     * Owns the wind everything shares and each grid's local wind, blended per
     * frame by LocalWindBranch from the air over the grid, its season and its
     * weather. Also pushes the grid's ambient temperature into the same
     * WindData UBO; WeatherPatternManager is registered first so both are
     * current. Gusts run on their own time, which stands still while the game
     * is paused and can be held at any moment so a recording replays them.
     */

    // Internal
    private UBOManager uboManager;
    private WorldStreamManager worldStreamManager;
    private ClockManager clockManager;

    // Branches
    private GlobalWindBranch globalWindBranch;
    private LocalWindBranch localWindBranch;

    // Wind
    private WindHandle windHandle;

    // Hold
    private boolean gustHeld;

    @Override
    protected void create() {

        this.globalWindBranch = create(GlobalWindBranch.class);
        this.localWindBranch = create(LocalWindBranch.class);

        this.windHandle = create(WindHandle.class);
        this.windHandle.constructor(new WindData());
    }

    @Override
    protected void get() {

        this.uboManager = get(UBOManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.clockManager = get(ClockManager.class);
    }

    @Override
    protected void awake() {
        globalWindBranch.assignData(windHandle);
    }

    @Override
    protected void update() {

        float deltaTime = gustHeld || clockManager.isPaused() ? 0f : internal.getDeltaTime();

        localWindBranch.advanceTime(deltaTime);

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];
            WindInstance windInstance = gridInstance.getWindInstance();

            localWindBranch.updateLocalWind(windInstance, gridInstance.getWeatherInstance(),
                    gridInstance.getClockInstance());

            if (i == 0)
                globalWindBranch.follow(windInstance);

            pushWindData(gridInstance, windInstance);
        }
    }

    // GPU Push \\

    private void pushWindData(GridInstance gridInstance, WindInstance windInstance) {

        UBOInstance uboInstance = gridInstance.getWindDataUBO();

        uboInstance.updateUniform(WeatherSetting.UNIFORM_WIND_DIRECTION, windInstance.getLocalWindDirection());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_WIND_SPEED, windInstance.getLocalWindSpeed());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_TEMPERATURE,
                gridInstance.getTemperatureInstance().getTemperature());

        uboManager.push(uboInstance);
    }

    // Hold \\

    public void holdGustTime(float gustTime) {

        this.gustHeld = true;
        localWindBranch.setElapsedTime(gustTime);
    }

    public void releaseGustTime() {
        this.gustHeld = false;
    }

    public float getGustTime() {
        return localWindBranch.getElapsedTime();
    }

    // Grid Factory \\

    public WindInstance createWindInstance() {

        WindInstance windInstance = create(WindInstance.class);

        windInstance.constructor();

        return windInstance;
    }

    // Accessible \\

    public WindHandle getWindHandle() {
        return windHandle;
    }
}