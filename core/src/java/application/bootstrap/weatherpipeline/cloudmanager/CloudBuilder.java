package application.bootstrap.weatherpipeline.cloudmanager;

import java.io.File;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.cloud.CloudData;
import application.bootstrap.weatherpipeline.cloud.CloudHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.vectors.Vector3;

class CloudBuilder extends BuilderPackage {

    /*
     * Parses cloud ARPG into a CloudData and wraps it in a CloudHandle. Every
     * field falls back to its WeatherSetting default when omitted.
     * "scaleKm" is the archetype's feature width, "verticalThicknessKm" its
     * depth, and "baseAltitudeKm" its base above sea level, all in real-world
     * kilometres so the same archetype sits correctly in a world of any
     * scale. "elongation" stretches the width along the prevailing flow.
     * "precipitation" is the share of a weather's rain the archetype carries:
     * only clouds that carry some ever rain, and only beneath themselves.
     */

    // Internal
    private CloudManager cloudManager;

    // Internal \\

    @Override
    protected void get() {
        this.cloudManager = get(CloudManager.class);
    }

    // Build \\

    CloudHandle build(File file, File root) {

        String cloudName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        short cloudID = cloudManager.registerCloudName(cloudName);

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        Vector3 cloudColor = parseColor(arpg, WeatherSetting.CLOUD_KEY_COLOR);
        float saturation = parseUnitFloat(arpg, cloudName, WeatherSetting.CLOUD_KEY_SATURATION,
                WeatherSetting.DEFAULT_CLOUD_SATURATION);
        float scaleKm = parsePositiveFloat(arpg, cloudName, WeatherSetting.CLOUD_KEY_SCALE_KM,
                WeatherSetting.DEFAULT_CLOUD_SCALE_KM);
        float density = parseFloat(arpg, WeatherSetting.CLOUD_KEY_DENSITY, WeatherSetting.DEFAULT_CLOUD_DENSITY);
        float verticalThicknessKm = parsePositiveFloat(
                arpg, cloudName, WeatherSetting.CLOUD_KEY_VERTICAL_THICKNESS_KM,
                WeatherSetting.DEFAULT_CLOUD_VERTICAL_THICKNESS_KM);
        float fullness = parseUnitFloat(arpg, cloudName, WeatherSetting.CLOUD_KEY_FULLNESS,
                WeatherSetting.DEFAULT_CLOUD_FULLNESS);
        float elongation = parsePositiveFloat(arpg, cloudName, WeatherSetting.CLOUD_KEY_ELONGATION,
                WeatherSetting.DEFAULT_CLOUD_ELONGATION);
        float densityNoiseScale = parseFloat(
                arpg, WeatherSetting.CLOUD_KEY_DENSITY_NOISE_SCALE, WeatherSetting.DEFAULT_CLOUD_DENSITY_NOISE_SCALE);
        float noiseWarpStrength = parseFloat(
                arpg, WeatherSetting.CLOUD_KEY_NOISE_WARP_STRENGTH, WeatherSetting.DEFAULT_CLOUD_NOISE_WARP_STRENGTH);
        float coverageBias = parseUnitFloat(arpg, cloudName, WeatherSetting.CLOUD_KEY_COVERAGE_BIAS,
                WeatherSetting.DEFAULT_CLOUD_COVERAGE_BIAS);
        float silhouetteSoftness = parseFloat(
                arpg, WeatherSetting.CLOUD_KEY_SILHOUETTE_SOFTNESS, WeatherSetting.DEFAULT_CLOUD_SILHOUETTE_SOFTNESS);
        float baseAltitudeKm = parseFloat(arpg, WeatherSetting.CLOUD_KEY_BASE_ALTITUDE_KM,
                WeatherSetting.DEFAULT_CLOUD_BASE_ALTITUDE_KM);
        float driftSpeedScale = parseFloat(arpg, WeatherSetting.CLOUD_KEY_DRIFT_SPEED_SCALE,
                WeatherSetting.DEFAULT_CLOUD_DRIFT_SPEED_SCALE);
        float precipitation = parseUnitFloat(
                arpg, cloudName, WeatherSetting.CLOUD_KEY_PRECIPITATION, WeatherSetting.DEFAULT_CLOUD_PRECIPITATION);

        CloudData cloudData = new CloudData(
                cloudName,
                cloudID,
                cloudColor,
                saturation,
                scaleKm,
                density,
                verticalThicknessKm,
                fullness,
                elongation,
                densityNoiseScale,
                noiseWarpStrength,
                coverageBias,
                silhouetteSoftness,
                baseAltitudeKm,
                driftSpeedScale,
                precipitation);

        CloudHandle cloudHandle = create(CloudHandle.class);

        cloudHandle.constructor(cloudData);

        return cloudHandle;
    }

    // Parsing \\

    private float parseFloat(ArpgObjectStruct arpg, String field, float fallback) {

        if (!arpg.has(field))
            return fallback;

        return arpg.get(field).getAsFloat();
    }

    private float parseUnitFloat(ArpgObjectStruct arpg, String cloudName, String field, float fallback) {

        float value = parseFloat(arpg, field, fallback);

        if (value < 0f || value > 1f)
            throwException("Cloud \"" + cloudName + "\" field \"" + field
                    + "\" must be between 0.0 and 1.0, got: " + value);

        return value;
    }

    private float parsePositiveFloat(ArpgObjectStruct arpg, String cloudName, String field, float fallback) {

        float value = parseFloat(arpg, field, fallback);

        if (value <= 0f)
            throwException("Cloud \"" + cloudName + "\" field \"" + field + "\" must be greater than 0.0, got: "
                    + value);

        return value;
    }

    private Vector3 parseColor(ArpgObjectStruct arpg, String field) {

        if (!arpg.has(field))
            return new Vector3(
                    WeatherSetting.DEFAULT_CLOUD_COLOR_R,
                    WeatherSetting.DEFAULT_CLOUD_COLOR_G,
                    WeatherSetting.DEFAULT_CLOUD_COLOR_B);

        ArpgObjectStruct colorObject = arpg.getAsObject(field);

        float r = colorObject.get(WeatherSetting.CLOUD_KEY_R).getAsFloat();
        float g = colorObject.get(WeatherSetting.CLOUD_KEY_G).getAsFloat();
        float b = colorObject.get(WeatherSetting.CLOUD_KEY_B).getAsFloat();

        return new Vector3(r, g, b);
    }
}
