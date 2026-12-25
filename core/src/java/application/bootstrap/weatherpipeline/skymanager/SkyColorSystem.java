package application.bootstrap.weatherpipeline.skymanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.season.SkyPhaseStruct;
import application.bootstrap.weatherpipeline.util.SkyColorUtility;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.weatherpipeline.wind.WindHandle;
import application.bootstrap.weatherpipeline.windmanager.WindManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SkyColorSystem extends SystemPackage {

    /*
     * The single source of sky and cloud color. Each frame resolves the season
     * palette, then per grid places it at the grid's solar elevation, tints it
     * by temperature and local weather, and gives each day a seeded character
     * that eases into the next. By day the whole sky takes the color of the
     * planet's star and dims with its distance from it. As the grid's camera
     * climbs, the air above it thins by the world's scale height: the dome
     * darkens toward the black of space, the horizon band narrows and dips
     * below level as the planet curves away, and the stars come out by day.
     * How widely the sun's halo spreads follows the haze and humidity of the
     * local weather and how low the sun shines. Any gas the weather fills the
     * air with is lit by the hour, thinned by the camera's height and set
     * drifting on the wind. Writes the result to the grid's SkyColorData UBO.
     */

    // Internal
    private UBOManager uboManager;
    private WorldStreamManager worldStreamManager;
    private ClockManager clockManager;
    private WindManager windManager;
    private SpaceManager spaceManager;
    private SkyPaletteBranch skyPaletteBranch;

    // Working Palette
    private SkyPhaseStruct skyPhaseStruct;
    private Vector3 fogColor;
    private Vector4 blend;
    private Vector4 atmosphere;
    private Vector4 space;
    private Vector3 starlight;

    // Gas
    private Vector3 gasColor;
    private Vector4 gas;
    private Vector4 gasFlow;
    private double gasDriftX;
    private double gasDriftZ;

    // Temperature Accents
    private Vector3 coldAccentVector3;
    private Vector3 hotAccentVector3;

    // Working Strengths
    private float glowStrength;
    private float beltStrength;
    private float daylight;
    private float overcast;

    // Working Temperature
    private float cold;
    private float heat;

    // Daily Character
    private float dailyGlowHue;
    private float dailyBeltHue;
    private float dailyDomeHue;
    private float dailyCloudHue;
    private float dailySaturation;
    private float dailyGlowStrength;
    private float dailyBeltStrength;
    private float dailyAir;

    // Internal \\

    @Override
    protected void create() {

        // Working Palette
        this.fogColor = new Vector3();
        this.blend = new Vector4();
        this.atmosphere = new Vector4();
        this.space = new Vector4();
        this.starlight = new Vector3();

        // Gas
        this.gasColor = new Vector3();
        this.gas = new Vector4();
        this.gasFlow = new Vector4();

        // Temperature Accents
        this.coldAccentVector3 = new Vector3(
                WeatherSetting.SKY_TEMPERATURE_COLD_ACCENT_R,
                WeatherSetting.SKY_TEMPERATURE_COLD_ACCENT_G,
                WeatherSetting.SKY_TEMPERATURE_COLD_ACCENT_B);
        this.hotAccentVector3 = new Vector3(
                WeatherSetting.SKY_TEMPERATURE_HOT_ACCENT_R,
                WeatherSetting.SKY_TEMPERATURE_HOT_ACCENT_G,
                WeatherSetting.SKY_TEMPERATURE_HOT_ACCENT_B);
    }

    @Override
    protected void get() {

        this.uboManager = get(UBOManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.clockManager = get(ClockManager.class);
        this.windManager = get(WindManager.class);
        this.spaceManager = get(SpaceManager.class);
    }

    // Assignment \\

    void assignData(SkyPaletteBranch skyPaletteBranch) {

        this.skyPaletteBranch = skyPaletteBranch;
        this.skyPhaseStruct = skyPaletteBranch.createPhaseBuffer();
    }

    // Update \\

    @Override
    protected void update() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        int size = grids.size();

        if (size == 0)
            return;

        skyPaletteBranch.resolvePalette();
        resolveDailyCharacter();
        driftGas();

        Object[] elements = grids.elements();

        for (int i = 0; i < size; i++)
            pushData((GridInstance) elements[i]);
    }

    // Push \\

    private void pushData(GridInstance gridInstance) {

        float solarElevation = (float) gridInstance.getClockInstance().getSolarElevation();

        skyPaletteBranch.resolvePhase(solarElevation, skyPhaseStruct);

        resolveCycle(solarElevation);
        applyTemperature(gridInstance.getTemperatureInstance().getTemperature());
        applyDailyCharacter();
        applyWeather(gridInstance.getWeatherInstance());
        applyStarlight();
        resolveFog();
        applyAltitude(gridInstance);
        resolveGas(gridInstance);

        UBOInstance uboInstance = gridInstance.getSkyColorUBO();

        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_ZENITH_COLOR, skyPhaseStruct.getZenith());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_HORIZON_COLOR, skyPhaseStruct.getHorizon());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_GLOW_COLOR, skyPhaseStruct.getGlow());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_BELT_COLOR, skyPhaseStruct.getBelt());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_CLOUD_COLOR, skyPhaseStruct.getCloud());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_CLOUD_LIGHT_COLOR, skyPhaseStruct.getCloudLight());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_CLOUD_SHADOW_COLOR, skyPhaseStruct.getCloudShadow());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_FOG_COLOR, fogColor);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_BLEND, blend.set(
                glowStrength, beltStrength, daylight, overcast));
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_ATMOSPHERE, atmosphere);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_SPACE, space);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_GAS, gas);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SKY_GAS_FLOW, gasFlow);
        uboManager.push(uboInstance);
    }

    // Starlight \\

    private void applyStarlight() {

        ClockHandle clockHandle = clockManager.getClockHandle();

        SkyColorUtility.lerpTowards(
                starlight.set(1f), clockHandle.getStarColor(), daylight);
        starlight.multiply(SkyColorUtility.lerp(1f, clockHandle.getStarBrightness(), daylight));

        skyPhaseStruct.getZenith().multiply(starlight);
        skyPhaseStruct.getHorizon().multiply(starlight);
        skyPhaseStruct.getGlow().multiply(starlight);
        skyPhaseStruct.getCloud().multiply(starlight);
        skyPhaseStruct.getCloudLight().multiply(starlight);
        skyPhaseStruct.getCloudShadow().multiply(starlight);
    }

    // Altitude \\

    private void applyAltitude(GridInstance gridInstance) {

        WorldHandle worldHandle = gridInstance.getWorldHandle();
        CameraInstance cameraInstance = gridInstance.getWindowInstance().getActiveCamera();
        float altitude = cameraInstance == null ? 0f : cameraInstance.getPosition().y
                - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;
        boolean inSpace = gridInstance.getClockInstance().isInSpace();
        float airAbove = inSpace ? 0f : SkyColorUtility.resolveAirAbove(altitude, worldHandle.getAtmosphere());
        float horizonAir = (float) Math.pow(airAbove, WeatherSetting.SKY_ALTITUDE_HORIZON_EXPONENT);

        skyPhaseStruct.getZenith().multiply(airAbove);
        skyPhaseStruct.getHorizon().multiply(horizonAir);
        this.glowStrength *= horizonAir;
        this.beltStrength *= horizonAir;

        atmosphere.set(
                inSpace ? WeatherSetting.SKY_SPACE_DIP : SkyColorUtility.resolveHorizonDip(
                        altitude, GlobeUtility.resolvePlanetRadiusBlocks(worldHandle)),
                Math.max(
                        WeatherSetting.SKY_ALTITUDE_BAND_MIN,
                        (float) Math.pow(airAbove, WeatherSetting.SKY_ALTITUDE_BAND_EXPONENT)),
                SkyColorUtility.resolveHaloSpread(
                        gridInstance.getWeatherInstance(),
                        gridInstance.getClockInstance().getSunDirection().y),
                airAbove);
        space.set(
                inSpace ? 1f : resolveSpaceFade(worldHandle, altitude), WeatherSetting.SKY_SPACE_NEAR_METERS, 0f, 0f);
        gridInstance.setGroundHidden(space.x >= 1f);
    }

    private float resolveSpaceFade(WorldHandle worldHandle, float altitude) {

        SpaceBodyStruct spaceBodyStruct = spaceManager.getBody(worldHandle);

        if (spaceBodyStruct == null)
            return 0f;

        return CurveUtility.smoothstep(
                WeatherSetting.SKY_SPACE_FADE_FIRST, WeatherSetting.SKY_SPACE_FADE_LAST,
                (float) (altitude / spaceBodyStruct.getCeiling()));
    }

    // Gas \\

    private void driftGas() {

        WindHandle windHandle = windManager.getWindHandle();
        double step = windHandle.getGlobalWindSpeed() * WeatherSetting.SKY_GAS_DRIFT_SHARE * internal.getDeltaTime();

        this.gasDriftX = (gasDriftX - windHandle.getGlobalWindDirection().x * step)
                % WeatherSetting.SKY_GAS_WRAP_METERS;
        this.gasDriftZ = (gasDriftZ - windHandle.getGlobalWindDirection().z * step)
                % WeatherSetting.SKY_GAS_WRAP_METERS;
    }

    private void resolveGas(GridInstance gridInstance) {

        WeatherInstance weatherInstance = gridInstance.getWeatherInstance();
        CameraInstance cameraInstance = gridInstance.getWindowInstance().getActiveCamera();

        if (cameraInstance == null || !weatherInstance.isConfigured() || weatherInstance.getBlendedGasDensity() <= 0f) {
            gas.set(0f, 0f, 0f, 0f);
            return;
        }

        Vector3 position = cameraInstance.getPosition();
        long chunkCoordinate = gridInstance.getActiveChunkCoordinate();
        float height = weatherInstance.getBlendedGasHeight();
        float altitude = position.y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;
        float density = weatherInstance.getBlendedGasDensity() * (float) Math.exp(-Math.max(altitude, 0f) / height);

        weatherInstance.getBlendedGasColor(gasColor);
        gasColor.multiply(starlight).multiply(
                SkyColorUtility.lerp(WeatherSetting.SKY_GAS_NIGHT_LIGHT, 1f, daylight));
        gas.set(gasColor.x, gasColor.y, gasColor.z, density);
        gasFlow.set(
                wrapGas(Coordinate2Long.unpackX(chunkCoordinate), position.x, gasDriftX),
                wrapGas(Coordinate2Long.unpackY(chunkCoordinate), position.z, gasDriftZ),
                weatherInstance.getBlendedGasSwirl(),
                height);
    }

    private float wrapGas(int chunk, float position, double drift) {
        return (float) (((double) chunk * EngineSetting.CHUNK_SIZE + position + drift)
                % WeatherSetting.SKY_GAS_WRAP_METERS);
    }

    // Cycle \\

    private void resolveCycle(float solarElevation) {

        this.glowStrength = skyPaletteBranch.getGlowStrength() * SkyColorUtility.bell(
                solarElevation,
                WeatherSetting.SKY_GLOW_ELEVATION_START,
                WeatherSetting.SKY_GLOW_ELEVATION_PEAK,
                WeatherSetting.SKY_GLOW_ELEVATION_END);

        this.beltStrength = skyPaletteBranch.getBeltStrength() * SkyColorUtility.bell(
                solarElevation,
                WeatherSetting.SKY_BELT_ELEVATION_START,
                WeatherSetting.SKY_BELT_ELEVATION_PEAK,
                WeatherSetting.SKY_BELT_ELEVATION_END);

        this.daylight = CurveUtility.smoothstep(
                WeatherSetting.SKY_DAYLIGHT_ELEVATION_START,
                WeatherSetting.SKY_DAYLIGHT_ELEVATION_END,
                solarElevation);
    }

    // Temperature \\

    private void applyTemperature(float temperature) {

        this.cold = 1f - SkyColorUtility.remapClamped(
                temperature,
                WeatherSetting.SKY_TEMPERATURE_COLD_REFERENCE,
                WeatherSetting.SKY_TEMPERATURE_MILD_REFERENCE);
        this.heat = SkyColorUtility.remapClamped(
                temperature,
                WeatherSetting.SKY_TEMPERATURE_MILD_REFERENCE,
                WeatherSetting.SKY_TEMPERATURE_HOT_REFERENCE);

        float accent = WeatherSetting.SKY_TEMPERATURE_ACCENT_STRENGTH;
        float cloudAccent = SkyColorUtility.clamp01(glowStrength) * WeatherSetting.SKY_CLOUD_COLOR_ACCENT_STRENGTH;

        SkyColorUtility.lerpTowards(skyPhaseStruct.getGlow(), coldAccentVector3, cold * accent);
        SkyColorUtility.lerpTowards(skyPhaseStruct.getGlow(), hotAccentVector3, heat * accent);
        SkyColorUtility.lerpTowards(skyPhaseStruct.getBelt(), coldAccentVector3, cold * accent);
        SkyColorUtility.lerpTowards(skyPhaseStruct.getCloudLight(), coldAccentVector3, cold * cloudAccent);
        SkyColorUtility.lerpTowards(skyPhaseStruct.getCloudLight(), hotAccentVector3, heat * cloudAccent);

        SkyColorUtility.saturate(skyPhaseStruct.getZenith(), 1f + cold * WeatherSetting.SKY_TEMPERATURE_COLD_CLARITY);
        SkyColorUtility.haze(skyPhaseStruct.getHorizon(), heat * WeatherSetting.SKY_TEMPERATURE_HOT_HAZE * daylight);

        this.beltStrength *= 1f + cold * WeatherSetting.SKY_TEMPERATURE_COLD_BELT_BOOST;
        this.glowStrength *= 1f + heat * WeatherSetting.SKY_TEMPERATURE_HOT_GLOW_BOOST;
    }

    // Weather \\

    private void applyWeather(WeatherInstance weatherInstance) {

        if (!weatherInstance.isConfigured()) {
            this.overcast = 0f;
            return;
        }

        this.overcast = SkyColorUtility.resolveOvercast(weatherInstance);

        float saturation = 1f - overcast * WeatherSetting.SKY_OVERCAST_DESATURATION;
        float dimming = 1f - overcast * WeatherSetting.SKY_OVERCAST_DIMMING;
        float damping = 1f - overcast * WeatherSetting.SKY_OVERCAST_GLOW_DAMPING;

        SkyColorUtility.saturate(skyPhaseStruct.getZenith(), saturation);
        SkyColorUtility.saturate(skyPhaseStruct.getHorizon(), saturation);
        SkyColorUtility.saturate(skyPhaseStruct.getGlow(), saturation);
        SkyColorUtility.saturate(skyPhaseStruct.getBelt(), saturation);

        skyPhaseStruct.getZenith().multiply(dimming);
        skyPhaseStruct.getHorizon().multiply(dimming);
        skyPhaseStruct.getCloudShadow().multiply(1f - overcast * WeatherSetting.SKY_OVERCAST_CLOUD_SHADE);

        SkyColorUtility.haze(
                skyPhaseStruct.getHorizon(),
                weatherInstance.getBlendedHumidity() * WeatherSetting.SKY_HUMIDITY_HAZE * daylight);

        this.glowStrength *= damping;
        this.beltStrength *= damping;
    }

    // Daily Character \\

    private void resolveDailyCharacter() {

        this.dailyGlowHue = clockManager.getDailyRandom(WeatherSetting.SKY_DAILY_STREAM_GLOW_HUE);
        this.dailyBeltHue = clockManager.getDailyRandom(WeatherSetting.SKY_DAILY_STREAM_BELT_HUE);
        this.dailyDomeHue = clockManager.getDailyRandom(WeatherSetting.SKY_DAILY_STREAM_DOME_HUE);
        this.dailyCloudHue = clockManager.getDailyRandom(WeatherSetting.SKY_DAILY_STREAM_CLOUD_HUE);
        this.dailySaturation = clockManager.getDailyRandom(WeatherSetting.SKY_DAILY_STREAM_SATURATION);
        this.dailyGlowStrength = clockManager.getDailyRandom(WeatherSetting.SKY_DAILY_STREAM_GLOW_STRENGTH);
        this.dailyBeltStrength = clockManager.getDailyRandom(WeatherSetting.SKY_DAILY_STREAM_BELT_STRENGTH);
        this.dailyAir = clockManager.getDailyRandom(WeatherSetting.SKY_DAILY_STREAM_AIR);
    }

    private void applyDailyCharacter() {

        float variety = skyPaletteBranch.getVariety();

        float glowHue = dailyGlowHue * WeatherSetting.SKY_DAILY_GLOW_HUE_DEGREES * variety
                - cold * WeatherSetting.SKY_DAILY_COLD_HUE_BIAS_DEGREES
                - heat * WeatherSetting.SKY_DAILY_HOT_HUE_BIAS_DEGREES;
        float beltHue = dailyBeltHue * WeatherSetting.SKY_DAILY_BELT_HUE_DEGREES * variety
                - cold * WeatherSetting.SKY_DAILY_COLD_HUE_BIAS_DEGREES;
        float domeHue = dailyDomeHue * WeatherSetting.SKY_DAILY_DOME_HUE_DEGREES * variety;
        float cloudHue = dailyCloudHue * WeatherSetting.SKY_DAILY_CLOUD_HUE_DEGREES * variety;

        SkyColorUtility.rotateHue(skyPhaseStruct.getGlow(), glowHue);
        SkyColorUtility.rotateHue(skyPhaseStruct.getBelt(), beltHue);
        SkyColorUtility.rotateHue(skyPhaseStruct.getZenith(), domeHue);
        SkyColorUtility.rotateHue(skyPhaseStruct.getHorizon(), domeHue);
        SkyColorUtility.rotateHue(skyPhaseStruct.getCloudLight(), cloudHue);
        SkyColorUtility.rotateHue(skyPhaseStruct.getCloudShadow(), cloudHue);

        float saturation = 1f + dailySaturation * WeatherSetting.SKY_DAILY_SATURATION_RANGE * variety;

        SkyColorUtility.saturate(skyPhaseStruct.getZenith(), saturation);
        SkyColorUtility.saturate(skyPhaseStruct.getHorizon(), saturation);
        SkyColorUtility.saturate(skyPhaseStruct.getGlow(), saturation);
        SkyColorUtility.saturate(skyPhaseStruct.getBelt(), saturation);

        this.glowStrength *= 1f + dailyGlowStrength * WeatherSetting.SKY_DAILY_GLOW_STRENGTH_RANGE * variety;
        this.beltStrength *= 1f + dailyBeltStrength * WeatherSetting.SKY_DAILY_BELT_STRENGTH_RANGE * variety;

        applyDailyAir(variety);
    }

    private void applyDailyAir(float variety) {

        float dust = SkyColorUtility.clamp01(dailyAir + heat * WeatherSetting.SKY_DAILY_HOT_DUST_BIAS) * variety;
        float crisp = SkyColorUtility.clamp01(-dailyAir + cold * WeatherSetting.SKY_DAILY_COLD_CRISP_BIAS) * variety;

        this.glowStrength *= 1f + dust * WeatherSetting.SKY_DAILY_DUST_GLOW_BOOST;

        SkyColorUtility.haze(skyPhaseStruct.getHorizon(), dust * WeatherSetting.SKY_DAILY_DUST_HAZE * daylight);
        SkyColorUtility.saturate(skyPhaseStruct.getZenith(), 1f + crisp * WeatherSetting.SKY_DAILY_CRISP_CLARITY);
    }

    // Fog \\

    private void resolveFog() {

        fogColor.set(skyPhaseStruct.getHorizon());
        SkyColorUtility.lerpTowards(
                fogColor,
                skyPhaseStruct.getGlow(),
                SkyColorUtility.clamp01(glowStrength) * WeatherSetting.SKY_FOG_GLOW_TRANSFER);
        fogColor.add(WeatherSetting.SKY_FOG_COLOR_LIFT * daylight);
    }
}
