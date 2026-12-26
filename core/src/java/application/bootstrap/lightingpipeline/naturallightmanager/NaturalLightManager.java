package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.lightingpipeline.LightingSetting;
import application.bootstrap.lightingpipeline.directionallight.DirectionalLightStruct;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.util.PlanetUniformUtility;
import application.bootstrap.universepipeline.util.SpaceFrameUtility;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.ManagerPackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NaturalLightManager extends ManagerPackage {

    /*
     * Drives natural lighting per active grid each frame. The sun and moon are
     * computed from that grid's own clock, so each window sees them for
     * wherever its player stands, and written into the grid's Sun and Moon UBO
     * instances that LightingSystem binds. The turn of the star sphere, fixed
     * for the whole star system and seen from where the grid stands in it, the
     * pole the planet turns about, the sun's place and apparent size, each
     * moon's place, size and color, how much the air flattens each disc near
     * the horizon, given below zero for a moon with a ground of its own, whose
     * globe the sky draws in space, and the comets and meteors crossing its
     * sky go into the grid's CelestialData UBO that the sky draws from.
     */

    // Internal
    private UBOManager uboManager;
    private WorldStreamManager worldStreamManager;
    private ClockManager clockManager;
    private SpaceManager spaceManager;

    // Systems
    private SunLightSystem sunLightSystem;
    private MoonLightSystem moonLightSystem;
    private CometSystem cometSystem;
    private MeteorSystem meteorSystem;

    // Scratch
    private DirectionalLightStruct sunDirectionalLightStruct;
    private DirectionalLightStruct moonDirectionalLightStruct;
    private Vector4[] moonPlaces;
    private Vector4[] moonLooks;
    private Vector4 sunPlace;
    private Vector4 skyPole;
    private Matrix4 starRotation;
    private Vector3Double poleScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.sunDirectionalLightStruct = new DirectionalLightStruct();
        this.moonDirectionalLightStruct = new DirectionalLightStruct();
        this.moonPlaces = PlanetUniformUtility.createVectors(UniverseSetting.PLANET_MAX_MOONS);
        this.moonLooks = PlanetUniformUtility.createVectors(UniverseSetting.PLANET_MAX_MOONS);
        this.sunPlace = new Vector4();
        this.skyPole = new Vector4();
        this.starRotation = new Matrix4();
        this.poleScratch = new Vector3Double();

        this.sunLightSystem = create(SunLightSystem.class);
        this.moonLightSystem = create(MoonLightSystem.class);
        this.cometSystem = create(CometSystem.class);
        this.meteorSystem = create(MeteorSystem.class);
        create(SunWarmthSystem.class);
    }

    @Override
    protected void get() {

        this.uboManager = get(UBOManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.clockManager = get(ClockManager.class);
        this.spaceManager = get(SpaceManager.class);
    }

    @Override
    protected void update() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        meteorSystem.advance();

        for (int i = 0; i < size; i++)
            updateGridLighting((GridInstance) elements[i]);
    }

    // Per-Grid Lighting \\

    private void updateGridLighting(GridInstance gridInstance) {

        ClockInstance clockInstance = gridInstance.getClockInstance();

        float skyThickness = gridInstance.getWorldHandle().getAtmosphere().getSkyThickness();

        sunLightSystem.update(clockInstance, clockManager.getClockHandle(), skyThickness);
        cometSystem.advance(gridInstance.getSpaceFrame());
        moonLightSystem.update(clockInstance, skyThickness);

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

        pushCelestial(gridInstance, clockInstance);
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

    private void pushCelestial(GridInstance gridInstance, ClockInstance clockInstance) {

        ClockHandle clockHandle = clockManager.getClockHandle();
        UBOInstance uboInstance = gridInstance.getCelestialDataUBO();
        PlanetMoonStruct[] planetMoonStructs = clockHandle.getMoons();

        for (int i = 0; i < planetMoonStructs.length; i++) {
            PlanetUniformUtility.packVector(
                    clockInstance.getMoonDirection(i),
                    clockInstance.isMoonNear(i) ? -clockInstance.getMoonScale(i) : clockInstance.getMoonScale(i),
                    moonPlaces[i]);
            PlanetUniformUtility.packVector(
                    planetMoonStructs[i].getColor(),
                    spaceManager.hasMoonBody(gridInstance.getWorldHandle(), i) ? -clockInstance.getMoonSquash(i)
                    : clockInstance.getMoonSquash(i),
                    moonLooks[i]);
        }

        PlanetUniformUtility.packVector(clockInstance.getSunDirection(), clockInstance.getSunScale(), sunPlace);
        resolveStarSphere(gridInstance);

        uboInstance.updateUniform(LightingSetting.UNIFORM_STAR_ROTATION, starRotation);
        uboInstance.updateUniform(LightingSetting.UNIFORM_SKY_POLE, skyPole);
        uboInstance.updateUniform(LightingSetting.UNIFORM_SUN_PLACE, sunPlace);
        uboInstance.updateUniform(LightingSetting.UNIFORM_MOON_PLACES, moonPlaces);
        uboInstance.updateUniform(LightingSetting.UNIFORM_MOON_LOOKS, moonLooks);
        uboInstance.updateUniform(LightingSetting.UNIFORM_SUN_SQUASH, clockInstance.getSunSquash());
        uboInstance.updateUniform(LightingSetting.UNIFORM_MOON_COUNT,
                gridInstance.getWorldHandle().isMoon() ? 0 : planetMoonStructs.length);
        uboInstance.updateUniform(LightingSetting.UNIFORM_COMET_HEADS, cometSystem.getHeads());
        uboInstance.updateUniform(LightingSetting.UNIFORM_COMET_TAILS, cometSystem.getTails());
        uboInstance.updateUniform(LightingSetting.UNIFORM_COMET_COLORS, cometSystem.getColors());
        uboInstance.updateUniform(LightingSetting.UNIFORM_COMET_COUNT, cometSystem.getCount());
        uboInstance.updateUniform(LightingSetting.UNIFORM_METEOR_HEADS, meteorSystem.getHeads());
        uboInstance.updateUniform(LightingSetting.UNIFORM_METEOR_TAILS, meteorSystem.getTails());
        uboInstance.updateUniform(LightingSetting.UNIFORM_METEOR_COUNT, meteorSystem.getCount());

        uboManager.push(uboInstance);
    }

    private void resolveStarSphere(GridInstance gridInstance) {

        Matrix3Double basis = gridInstance.getSpaceFrame().getBasis();
        SpaceBodyStruct spaceBodyStruct = spaceManager.getBody(gridInstance.getWorldHandle());

        starRotation.set(
                (float) basis.getM00(), (float) basis.getM01(), (float) basis.getM02(), 0f,
                (float) basis.getM10(), (float) basis.getM11(), (float) basis.getM12(), 0f,
                (float) basis.getM20(), (float) basis.getM21(), (float) basis.getM22(), 0f,
                0f, 0f, 0f, 1f);

        if (spaceBodyStruct == null)
            return;

        Matrix3Double equator = spaceBodyStruct.getEquator();

        SpaceFrameUtility.turnIn(basis, equator.getM02(), equator.getM12(), equator.getM22(), poleScratch);
        skyPole.set((float) poleScratch.x, (float) poleScratch.y, (float) poleScratch.z, 0f);
    }
}
