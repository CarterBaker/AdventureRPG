package application.bootstrap.weatherpipeline.weathermanager;

import java.io.File;

import application.bootstrap.universepipeline.util.PlanetArpgUtility;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.cloud.CloudHandle;
import application.bootstrap.weatherpipeline.cloudmanager.CloudManager;
import application.bootstrap.weatherpipeline.weather.WeatherData;
import application.bootstrap.weatherpipeline.weather.WeatherGasStruct;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WeatherBuilder extends BuilderPackage {

    /*
     * Parses weather ARPG into a WeatherData and wraps it in a WeatherHandle.
     * "clouds" is optional. Each entry's chance shares the weather's
     * cloudCoverage out between its archetypes — the most likely entry
     * covers the full cloudCoverage and the rest scale down with their
     * chance — and each entry's densityMultiplier is folded into the
     * weather's cloudDensityMultiplier, so WeatherData stores exactly the
     * per-archetype coverage and density the weather map writes. Every
     * fallback for an omitted field comes from WeatherSetting.
     */

    // Internal
    private WeatherManager weatherManager;
    private CloudManager cloudManager;

    // Internal \\

    @Override
    protected void get() {

        this.weatherManager = get(WeatherManager.class);
        this.cloudManager = get(CloudManager.class);
    }

    // Build \\

    WeatherHandle build(File file, File root) {

        String weatherName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        short weatherID = weatherManager.registerWeatherName(weatherName);

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        float cloudCoverage = parseFloat(arpg, WeatherSetting.WEATHER_KEY_CLOUD_COVERAGE,
                WeatherSetting.DEFAULT_WEATHER_CLOUD_COVERAGE);
        float cloudDensityMultiplier = parseFloat(
                arpg, WeatherSetting.WEATHER_KEY_CLOUD_DENSITY_MULTIPLIER,
                WeatherSetting.DEFAULT_WEATHER_CLOUD_DENSITY_MULTIPLIER);
        float precipitationIntensity = parseFloat(
                arpg, WeatherSetting.WEATHER_KEY_PRECIPITATION_INTENSITY,
                WeatherSetting.DEFAULT_WEATHER_PRECIPITATION_INTENSITY);
        float windSpeedScale = parseFloat(arpg, WeatherSetting.WEATHER_KEY_WIND_SPEED_SCALE,
                WeatherSetting.DEFAULT_WEATHER_WIND_SPEED_SCALE);
        float windTurbulenceScale = parseFloat(
                arpg, WeatherSetting.WEATHER_KEY_WIND_TURBULENCE_SCALE,
                WeatherSetting.DEFAULT_WEATHER_WIND_TURBULENCE_SCALE);
        float gustMomentum = parseFloat(arpg, WeatherSetting.WEATHER_KEY_GUST_MOMENTUM,
                WeatherSetting.DEFAULT_WEATHER_GUST_MOMENTUM);
        float fogDensityScale = parseFloat(arpg, WeatherSetting.WEATHER_KEY_FOG_DENSITY_SCALE,
                WeatherSetting.DEFAULT_WEATHER_FOG_DENSITY_SCALE);
        float humidity = parseFloat(arpg, WeatherSetting.WEATHER_KEY_HUMIDITY, WeatherSetting.DEFAULT_WEATHER_HUMIDITY);
        float visibility = parseFloat(arpg, WeatherSetting.WEATHER_KEY_VISIBILITY,
                WeatherSetting.DEFAULT_WEATHER_VISIBILITY);
        float temperatureModifier = parseFloat(
                arpg, WeatherSetting.WEATHER_KEY_TEMPERATURE_MODIFIER,
                WeatherSetting.DEFAULT_WEATHER_TEMPERATURE_MODIFIER);

        if (cloudCoverage < 0f || cloudCoverage > 1f)
            throwException("Weather \"" + weatherName + "\" cloudCoverage must be between 0.0 and 1.0, got: "
                    + cloudCoverage);

        ObjectArrayList<CloudHandle> cloudHandles = new ObjectArrayList<>();
        FloatArrayList cloudChances = new FloatArrayList();
        FloatArrayList cloudDensityScales = new FloatArrayList();

        parseClouds(arpg, weatherName, cloudDensityMultiplier, cloudHandles, cloudChances, cloudDensityScales);

        FloatArrayList cloudCoverages = resolveCloudCoverages(cloudChances, cloudCoverage);

        WeatherData weatherData = new WeatherData(
                weatherName,
                weatherID,
                cloudHandles,
                cloudCoverages,
                cloudDensityScales,
                cloudCoverage,
                cloudDensityMultiplier,
                precipitationIntensity,
                windSpeedScale,
                windTurbulenceScale,
                gustMomentum,
                fogDensityScale,
                humidity,
                visibility,
                temperatureModifier,
                parseGas(arpg, weatherName));

        WeatherHandle weatherHandle = create(WeatherHandle.class);

        weatherHandle.constructor(weatherData);

        return weatherHandle;
    }

    // Gas \\

    private WeatherGasStruct parseGas(ArpgObjectStruct arpg, String weatherName) {

        if (!ArpgUtility.hasObject(arpg, WeatherSetting.WEATHER_KEY_GAS))
            return new WeatherGasStruct(new Vector3(), 0f, 0f, 1f);

        ArpgObjectStruct gasArpg = arpg.getAsObject(WeatherSetting.WEATHER_KEY_GAS);
        float density = ArpgUtility.validateFloat(gasArpg, WeatherSetting.WEATHER_KEY_GAS_DENSITY);
        float swirl = ArpgUtility.validateFloat(gasArpg, WeatherSetting.WEATHER_KEY_GAS_SWIRL);
        float height = ArpgUtility.validateFloat(gasArpg, WeatherSetting.WEATHER_KEY_GAS_HEIGHT);

        if (density <= 0f || height <= 0f || swirl < 0f || swirl > 1f)
            throwException("Weather \"" + weatherName + "\" fills the air with a gas of density " + density
                    + ", height " + height + " and swirl " + swirl
                    + " — a density and a height are above 0.0 and a swirl from 0.0 to 1.0");

        return new WeatherGasStruct(
                PlanetArpgUtility.parseColor(gasArpg, WeatherSetting.WEATHER_KEY_GAS_COLOR), density, swirl, height);
    }

    // Clouds \\

    private void parseClouds(
            ArpgObjectStruct arpg,
            String weatherName,
            float cloudDensityMultiplier,
            ObjectArrayList<CloudHandle> outHandles,
            FloatArrayList outChances,
            FloatArrayList outDensityScales) {

        if (!arpg.has(WeatherSetting.WEATHER_KEY_CLOUDS))
            return;

        ArpgArrayStruct cloudsArray = arpg.getAsArray(WeatherSetting.WEATHER_KEY_CLOUDS);

        if (cloudsArray.size() > WeatherSetting.MAX_CLOUDS_PER_WEATHER)
            throwException("Weather \"" + weatherName + "\" defines " + cloudsArray.size()
                    + " clouds — exceeds the maximum of " + WeatherSetting.MAX_CLOUDS_PER_WEATHER
                    + " clouds per weather");

        for (ArpgElementStruct element : cloudsArray)
            parseCloudEntry(element.getAsObject(), cloudDensityMultiplier, outHandles, outChances,
                    outDensityScales);
    }

    private void parseCloudEntry(
            ArpgObjectStruct entryObject,
            float cloudDensityMultiplier,
            ObjectArrayList<CloudHandle> outHandles,
            FloatArrayList outChances,
            FloatArrayList outDensityScales) {

        String cloudName = ArpgUtility.validateString(entryObject, WeatherSetting.WEATHER_KEY_NAME);
        CloudHandle cloudHandle = cloudManager.getCloudHandleFromCloudName(cloudName);

        float chance = parseFloat(entryObject, WeatherSetting.WEATHER_KEY_CHANCE,
                WeatherSetting.DEFAULT_CLOUD_ENTRY_CHANCE);
        float densityMultiplier = parseFloat(
                entryObject, WeatherSetting.WEATHER_KEY_DENSITY_MULTIPLIER,
                WeatherSetting.DEFAULT_CLOUD_ENTRY_DENSITY_MULTIPLIER);

        if (chance < 0f)
            throwException("Cloud entry \"" + cloudName + "\" has a negative chance: " + chance);

        if (densityMultiplier < 0f)
            throwException("Cloud entry \"" + cloudName + "\" has a negative densityMultiplier: " + densityMultiplier);

        outHandles.add(cloudHandle);
        outChances.add(chance);
        outDensityScales.add(densityMultiplier * cloudDensityMultiplier);
    }

    private FloatArrayList resolveCloudCoverages(FloatArrayList cloudChances, float cloudCoverage) {

        float maxChance = 0f;

        for (int i = 0; i < cloudChances.size(); i++)
            maxChance = Math.max(maxChance, cloudChances.getFloat(i));

        FloatArrayList cloudCoverages = new FloatArrayList(cloudChances.size());

        for (int i = 0; i < cloudChances.size(); i++)
            cloudCoverages.add(maxChance > 0f ? cloudCoverage * cloudChances.getFloat(i) / maxChance : 0f);

        return cloudCoverages;
    }

    // Utility \\

    private float parseFloat(ArpgObjectStruct arpg, String field, float fallback) {

        if (!arpg.has(field))
            return fallback;

        return arpg.get(field).getAsFloat();
    }
}
