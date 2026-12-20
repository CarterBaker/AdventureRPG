package application.bootstrap.weatherpipeline.seasonmanager;

import java.io.File;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.season.SeasonData;
import application.bootstrap.weatherpipeline.season.SeasonHandle;
import application.bootstrap.weatherpipeline.season.SkyPaletteStruct;
import application.bootstrap.weatherpipeline.season.SkyPhaseStruct;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.vectors.Vector3;

class SeasonBuilder extends BuilderPackage {

    /*
     * Parses season ARPG into a SeasonData and wraps it in a SeasonHandle.
     * The season's name is taken directly from the file name — whatever
     * named seasons the active calendar defines is whatever files should
     * exist here. Every fallback below when a climate field is omitted
     * comes from WeatherSetting. The "sky" block is required: it carries the
     * season's full sky and cloud palette for every phase of the day named
     * in WeatherSetting.SKY_PHASE_NAMES. Bootstrap-only and on-demand.
     */

    // Build \\

    SeasonHandle build(File file, File root) {

        String seasonName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        float baseWindSpeed = parseFloat(arpg, WeatherSetting.SEASON_KEY_BASE_WIND_SPEED,
                WeatherSetting.DEFAULT_SEASON_BASE_WIND_SPEED);
        float windVariance = parseFloat(arpg, WeatherSetting.SEASON_KEY_WIND_VARIANCE,
                WeatherSetting.DEFAULT_SEASON_WIND_VARIANCE);
        float prevailingWindDirectionDegrees = parseFloat(
                arpg, WeatherSetting.SEASON_KEY_PREVAILING_WIND_DIRECTION_DEGREES,
                WeatherSetting.DEFAULT_SEASON_PREVAILING_WIND_DIRECTION_DEGREES);
        float baseTemperature = parseFloat(arpg, WeatherSetting.SEASON_KEY_BASE_TEMPERATURE,
                WeatherSetting.DEFAULT_BASE_TEMPERATURE);
        float temperatureVariance = parseFloat(
                arpg, WeatherSetting.SEASON_KEY_TEMPERATURE_VARIANCE,
                WeatherSetting.DEFAULT_SEASON_TEMPERATURE_VARIANCE);
        float precipitationChanceScale = parseFloat(
                arpg, WeatherSetting.SEASON_KEY_PRECIPITATION_CHANCE_SCALE,
                WeatherSetting.DEFAULT_SEASON_PRECIPITATION_CHANCE_SCALE);
        SkyPaletteStruct skyPaletteStruct = parseSkyPalette(arpg, seasonName);

        SeasonData seasonData = new SeasonData(
                seasonName,
                baseWindSpeed,
                windVariance,
                prevailingWindDirectionDegrees,
                baseTemperature,
                temperatureVariance,
                precipitationChanceScale,
                skyPaletteStruct);

        SeasonHandle seasonHandle = create(SeasonHandle.class);

        seasonHandle.constructor(seasonData);

        return seasonHandle;
    }

    // Parsing \\

    private float parseFloat(ArpgObjectStruct arpg, String field, float fallback) {

        if (!arpg.has(field))
            return fallback;

        return arpg.get(field).getAsFloat();
    }

    private SkyPaletteStruct parseSkyPalette(ArpgObjectStruct arpg, String seasonName) {

        ArpgObjectStruct skyObject = ArpgUtility.validateObject(arpg, WeatherSetting.SEASON_KEY_SKY);
        ArpgObjectStruct phasesObject = ArpgUtility.validateObject(skyObject, WeatherSetting.SEASON_KEY_PHASES);

        String[] phaseNames = WeatherSetting.SKY_PHASE_NAMES;
        SkyPhaseStruct[] phases = new SkyPhaseStruct[phaseNames.length];

        for (int i = 0; i < phaseNames.length; i++)
            phases[i] = parseSkyPhase(ArpgUtility.validateObject(phasesObject, phaseNames[i]), seasonName);

        float glowStrength = parseStrength(skyObject, WeatherSetting.SEASON_KEY_GLOW_STRENGTH, seasonName);
        float beltStrength = parseStrength(skyObject, WeatherSetting.SEASON_KEY_BELT_STRENGTH, seasonName);
        float variety = parseStrength(skyObject, WeatherSetting.SEASON_KEY_VARIETY, seasonName);

        return new SkyPaletteStruct(phases, glowStrength, beltStrength, variety);
    }

    private SkyPhaseStruct parseSkyPhase(ArpgObjectStruct phaseObject, String seasonName) {
        return new SkyPhaseStruct(
                parseColor(phaseObject, WeatherSetting.SEASON_KEY_ZENITH, seasonName),
                parseColor(phaseObject, WeatherSetting.SEASON_KEY_HORIZON, seasonName),
                parseColor(phaseObject, WeatherSetting.SEASON_KEY_GLOW, seasonName),
                parseColor(phaseObject, WeatherSetting.SEASON_KEY_BELT, seasonName),
                parseColor(phaseObject, WeatherSetting.SEASON_KEY_CLOUD, seasonName),
                parseColor(phaseObject, WeatherSetting.SEASON_KEY_CLOUD_LIGHT, seasonName),
                parseColor(phaseObject, WeatherSetting.SEASON_KEY_CLOUD_SHADOW, seasonName));
    }

    private float parseStrength(ArpgObjectStruct arpg, String field, String seasonName) {

        float strength = ArpgUtility.validateFloat(arpg, field);

        if (strength < 0f)
            throwException("Season \"" + seasonName + "\" sky " + field + " " + strength +
                    " is out of range — must be 0.0 or greater");

        return strength;
    }

    private Vector3 parseColor(ArpgObjectStruct arpg, String field, String seasonName) {

        ArpgArrayStruct array = ArpgUtility.validateArray(arpg, field, EngineSetting.COLOR_RGB_CHANNEL_COUNT);
        Vector3 color = new Vector3(
                array.get(EngineSetting.RGBA_RED_OFFSET).getAsFloat(),
                array.get(EngineSetting.RGBA_GREEN_OFFSET).getAsFloat(),
                array.get(EngineSetting.RGBA_BLUE_OFFSET).getAsFloat());

        if (color.x < 0f || color.y < 0f || color.z < 0f)
            throwException("Season \"" + seasonName + "\" sky color \"" + field +
                    "\" has a negative channel — every channel must be 0.0 or greater");

        return color;
    }
}
