package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.PeriodUtility;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;

public class GlobeSpaceRenderSystem extends SystemPackage {

    /*
     * Draws a globe world as it stands in space, to scale, for any window
     * that shows a globe (the World Editor and the World Map): the stars of
     * the game's own catalogue, the sun at its true direction and apparent
     * size, the moon at its true size and its distance through its orbit
     * (nearer as it looks larger in the game's sky), lit in its phase and
     * darkened in the world's shadow, and the air around the world scattering
     * sunlight, as thick as the world's scale height makes it, the same air
     * the game's sky thins by as the camera climbs. Every place comes from the game's clock through
     * CelestialUtility, turned into the globe's own frame by the sidereal time
     * on the world's reference meridian, so the sun stands over the place
     * where it is noon and the moon over the place where it is overhead, as
     * they do in the game's sky. One quad over the window, drawn after the
     * globe with the globe's own rays; each window says which of the four it
     * shows through its own layers, and nothing is drawn when it shows none.
     */

    // Internal
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private SpriteManager spriteManager;
    private ClockManager clockManager;

    // Model
    private ModelInstance modelInstance;

    // Scratch
    private Vector4 windowRect;
    private Vector3 sunDirection;
    private Vector3 moonCenter;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.windowRect = new Vector4(-1f, -1f, 1f, 1f);
        this.sunDirection = new Vector3();
        this.moonCenter = new Vector3();
    }

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.spriteManager = get(SpriteManager.class);
        this.clockManager = get(ClockManager.class);
    }

    @Override
    protected void awake() {

        this.modelInstance = modelManager.createModel(
                meshManager.getMeshHandleFromMeshName(WorldEditorSetting.GLOBE_SPACE_MESH),
                materialManager.cloneMaterial(WorldEditorSetting.GLOBE_SPACE_MATERIAL));

        MaterialInstance materialInstance = modelInstance.getMaterial();

        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_VIEW_RECT, windowRect);
        materialInstance.setUniform(
                WorldEditorSetting.GLOBE_SPACE_UNIFORM_MOON_TEXTURE,
                spriteManager.getSpriteHandleFromSpriteName(WeatherSetting.SPRITE_SKY_MOON).getGpuHandle());
    }

    // Render \\

    public void render(
            WindowInstance windowInstance,
            FBOInstance fboInstance,
            int depth,
            GlobeViewStruct globeViewStruct,
            WorldHandle worldHandle,
            boolean stars,
            boolean sun,
            boolean moon,
            boolean atmosphere) {

        if (!stars && !sun && !moon && !atmosphere)
            return;

        ClockHandle clockHandle = clockManager.getClockHandle();
        CalendarHandle calendarHandle = clockHandle.getCalendarHandle();
        MaterialInstance materialInstance = modelInstance.getMaterial();
        boolean moonShown = moon && calendarHandle.hasMoon();
        double siderealTime = CelestialUtility.resolveSiderealTime(
                PeriodUtility.wrapFraction(clockHandle.getRawTimeOfDay() - worldHandle.getPlanetaryOffset()),
                clockHandle.getSolarPlace());

        CelestialUtility.resolveGlobeDirection(clockHandle.getSolarPlace(), siderealTime, sunDirection);
        CelestialUtility.resolveGlobeDirection(clockHandle.getLunarPlace(), siderealTime, moonCenter);

        if (moonShown)
            moonCenter.multiply(calendarHandle.getMoonDistance() / clockHandle.getLunarSizeScale());

        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_CAMERA, globeViewStruct.getPosition());
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_FORWARD, globeViewStruct.getForward());
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_RIGHT, globeViewStruct.getRight());
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_UP, globeViewStruct.getUp());
        materialInstance.setUniform(
                WorldEditorSetting.GLOBE_SPACE_UNIFORM_PIXEL_ANGLE,
                EngineSetting.RADIUS_SIDES * globeViewStruct.getUp().length() / windowInstance.getHeight());

        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_SHOW_STARS, toSwitch(stars));
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_SHOW_SUN, toSwitch(sun));
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_SHOW_MOON, toSwitch(moonShown));
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_SHOW_ATMOSPHERE, toSwitch(atmosphere));

        materialInstance.setUniform(
                WorldEditorSetting.GLOBE_SPACE_UNIFORM_SIDEREAL_TURN,
                (float) (siderealTime * EngineSetting.FULL_TURN_RADIANS_DOUBLE));
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_SUN_DIRECTION, sunDirection);
        materialInstance.setUniform(
                WorldEditorSetting.GLOBE_SPACE_UNIFORM_SUN_RADIUS,
                (float) (WorldEditorSetting.GLOBE_SPACE_SUN_ANGULAR_RADIUS * calendarHandle.getStarApparentScale()
                        / clockHandle.getSolarDistance()));
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_MOON_CENTER, moonCenter);
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_MOON_RADIUS, calendarHandle.getMoonRadius());

        float scaleHeight = (float) (worldHandle.getAtmosphereScaleHeight()
                / GlobeUtility.resolvePlanetRadiusBlocks(worldHandle));

        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_RAYLEIGH_HEIGHT, scaleHeight);
        materialInstance.setUniform(
                WorldEditorSetting.GLOBE_SPACE_UNIFORM_MIE_HEIGHT,
                scaleHeight * WorldEditorSetting.GLOBE_SPACE_MIE_HEIGHT_SHARE);
        materialInstance.setUniform(
                WorldEditorSetting.GLOBE_SPACE_UNIFORM_ATMOSPHERE_HEIGHT,
                scaleHeight * WorldEditorSetting.GLOBE_SPACE_ATMOSPHERE_SCALE_HEIGHTS);

        renderManager.pushRenderCall(modelInstance, fboInstance, depth, windowInstance);
    }

    private float toSwitch(boolean on) {
        return on ? 1f : 0f;
    }
}
