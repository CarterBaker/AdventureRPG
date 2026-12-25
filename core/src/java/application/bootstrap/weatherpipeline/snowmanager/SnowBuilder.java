package application.bootstrap.weatherpipeline.snowmanager;

import java.io.File;

import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.snow.SnowData;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import engine.graphics.color.Color;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class SnowBuilder extends BuilderPackage {

    /*
     * Parses a snow ARPG into SnowData wrapped in a SnowHandle, under the ID
     * SnowManager assigns its name. Depths are metres and temperatures degrees
     * Celsius. What a day adds, settles and melts must each be above zero, the
     * deepest it lies at most the metre the ground shaders raise it, and the
     * share left under a foot from 0 to 1.
     */

    // Internal
    private SnowManager snowManager;
    private SoundCueManager soundCueManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.snowManager = get(SnowManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    // Build \\

    SnowHandle build(File file, String snowName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        float maxDepth = parsePositive(arpg, WeatherSetting.SNOW_KEY_MAX_DEPTH, snowName);
        float troddenShare = ArpgUtility.validateFloat(arpg, WeatherSetting.SNOW_KEY_TRODDEN_SHARE);

        if (maxDepth > WeatherSetting.SNOW_DEPTH_LIMIT_METERS)
            throwException("Snow \"" + snowName + "\" has \"max_depth\" " + maxDepth + " — it must be at most "
                    + WeatherSetting.SNOW_DEPTH_LIMIT_METERS + " metres.");

        if (troddenShare < 0f || troddenShare > 1f)
            throwException("Snow \"" + snowName + "\" has \"trodden_share\" " + troddenShare
                    + " — it must be from 0 to 1.");

        SnowHandle snowHandle = create(SnowHandle.class);

        snowHandle.constructor(new SnowData(
                snowName,
                snowManager.registerSnowName(snowName),
                parseColor(arpg),
                ArpgUtility.validateFloat(arpg, WeatherSetting.SNOW_KEY_FREEZING_TEMPERATURE),
                parsePositive(arpg, WeatherSetting.SNOW_KEY_FREEZING_RANGE, snowName),
                parsePositive(arpg, WeatherSetting.SNOW_KEY_FALL_METERS_PER_DAY, snowName),
                parsePositive(arpg, WeatherSetting.SNOW_KEY_SETTLE_SHARE_PER_DAY, snowName),
                parsePositive(arpg, WeatherSetting.SNOW_KEY_MELT_METERS_PER_DEGREE_DAY, snowName),
                maxDepth,
                troddenShare,
                ArpgUtility.validateString(arpg, WeatherSetting.SNOW_KEY_BLOCK),
                ArpgUtility.validateString(arpg, WeatherSetting.SNOW_KEY_BALL_ITEM),
                soundCueManager.getSurfaceStruct(ArpgUtility.validateString(arpg, WeatherSetting.SNOW_KEY_SOUND))));

        return snowHandle;
    }

    // Parse \\

    private float parsePositive(ArpgObjectStruct arpg, String key, String snowName) {

        float value = ArpgUtility.validateFloat(arpg, key);

        if (value <= 0f)
            throwException("Snow \"" + snowName + "\" has \"" + key + "\" " + value
                    + " — it must be greater than 0.");

        return value;
    }

    private Color parseColor(ArpgObjectStruct arpg) {

        ArpgArrayStruct colorArpg =
                ArpgUtility.validateArray(arpg, WeatherSetting.SNOW_KEY_COLOR, EngineSetting.AXIS_COUNT);

        return new Color(
                colorArpg.get(EngineSetting.AXIS_X).getAsFloat(),
                colorArpg.get(EngineSetting.AXIS_Y).getAsFloat(),
                colorArpg.get(EngineSetting.AXIS_Z).getAsFloat());
    }
}
