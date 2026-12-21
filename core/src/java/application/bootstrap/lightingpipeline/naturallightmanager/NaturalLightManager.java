package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.lightingpipeline.LightingSetting;
import application.bootstrap.lightingpipeline.directionallight.DirectionalLightStruct;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NaturalLightManager extends ManagerPackage {

    /*
     * Drives natural lighting per active grid each frame. The sun and moon are
     * computed from that grid's own clock, so each window sees them for
     * wherever its player stands, and written into the grid's Sun and Moon UBO
     * instances that LightingSystem binds. The star sphere's turn for that
     * grid, the sun's apparent size from its calendar star and the world's
     * distance from it along its orbit, the moon's from its orbit, and how
     * much the air flattens each disc near the horizon go into the grid's
     * CelestialData UBO that the sky draws from.
     */

    // Internal
    private UBOManager uboManager;
    private WorldStreamManager worldStreamManager;
    private ClockManager clockManager;

    // Systems
    private SunLightSystem sunLightSystem;
    private MoonLightSystem moonLightSystem;
    private StarSphereSystem starSphereSystem;

    // Scratch
    private DirectionalLightStruct sunDirectionalLightStruct;
    private DirectionalLightStruct moonDirectionalLightStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.sunDirectionalLightStruct = new DirectionalLightStruct();
        this.moonDirectionalLightStruct = new DirectionalLightStruct();

        this.sunLightSystem = create(SunLightSystem.class);
        this.moonLightSystem = create(MoonLightSystem.class);
        this.starSphereSystem = create(StarSphereSystem.class);
    }

    @Override
    protected void get() {

        this.uboManager = get(UBOManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.clockManager = get(ClockManager.class);
    }

    @Override
    protected void update() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            updateGridLighting((GridInstance) elements[i]);
    }

    // Per-Grid Lighting \\

    private void updateGridLighting(GridInstance gridInstance) {

        ClockInstance clockInstance = gridInstance.getClockInstance();

        sunLightSystem.update(clockInstance);
        moonLightSystem.update(clockInstance);
        starSphereSystem.update(clockInstance);

        sunDirectionalLightStruct.setDirection(
                sunLightSystem.getDirection().x,
                sunLightSystem.getDirection().y,
                sunLightSystem.getDirection().z);
        sunDirectionalLightStruct.setColor(
                sunLightSystem.getColor().x,
                sunLightSystem.getColor().y,
                sunLightSystem.getColor().z);
        sunDirectionalLightStruct.setIntensity(sunLightSystem.getIntensity());

        moonDirectionalLightStruct.setDirection(
                moonLightSystem.getDirection().x,
                moonLightSystem.getDirection().y,
                moonLightSystem.getDirection().z);
        moonDirectionalLightStruct.setColor(
                moonLightSystem.getColor().x,
                moonLightSystem.getColor().y,
                moonLightSystem.getColor().z);
        moonDirectionalLightStruct.setIntensity(moonLightSystem.getIntensity());

        pushLight(sunDirectionalLightStruct, gridInstance.getSunLightUBO(),
                LightingSetting.UNIFORM_SUN_DIRECTION,
                LightingSetting.UNIFORM_SUN_INTENSITY,
                LightingSetting.UNIFORM_SUN_COLOR);

        pushLight(moonDirectionalLightStruct, gridInstance.getMoonLightUBO(),
                LightingSetting.UNIFORM_MOON_DIRECTION,
                LightingSetting.UNIFORM_MOON_INTENSITY,
                LightingSetting.UNIFORM_MOON_COLOR);

        pushCelestial(gridInstance.getCelestialDataUBO(), clockInstance);
    }

    // Push \\

    private void pushLight(
            DirectionalLightStruct directionalLightStruct,
            UBOInstance uboInstance,
            String directionName,
            String intensityName,
            String colorName) {

        uboInstance.updateUniform(directionName, directionalLightStruct.getDirection());
        uboInstance.updateUniform(intensityName, directionalLightStruct.getIntensity());
        uboInstance.updateUniform(colorName, directionalLightStruct.getColor());
        uboManager.push(uboInstance);
    }

    private void pushCelestial(UBOInstance uboInstance, ClockInstance clockInstance) {

        ClockHandle clockHandle = clockManager.getClockHandle();

        uboInstance.updateUniform(LightingSetting.UNIFORM_STAR_ROTATION, starSphereSystem.getRotation());
        uboInstance.updateUniform(
                LightingSetting.UNIFORM_SUN_SCALE,
                (float) (clockHandle.getCalendarHandle().getStarApparentScale() / clockHandle.getSolarDistance()));
        uboInstance.updateUniform(LightingSetting.UNIFORM_MOON_SCALE, clockHandle.getLunarSizeScale());
        uboInstance.updateUniform(LightingSetting.UNIFORM_SUN_SQUASH, clockInstance.getSunSquash());
        uboInstance.updateUniform(LightingSetting.UNIFORM_MOON_SQUASH, clockInstance.getMoonSquash());
        uboManager.push(uboInstance);
    }
}