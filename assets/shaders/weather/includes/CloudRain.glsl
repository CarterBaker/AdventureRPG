/*
 * Where rain falls, shared by the falling drops and the weather pass's rain shafts so both see the same storms.
 * Rain falls only beneath a cloud whose archetype carries some, and only below that cloud's own underside as the
 * dome bends it, so no drop or shaft ever stands above the cloud it falls from. The weather pass marches the shafts
 * and writes where they begin along the view ray and their optical depth into its distance target's z and w
 * (CloudComposite); a surface takes the shafts in front of it as if their whole depth were packed in, at full
 * density, right after they begin, so a hill inside a storm is veiled while one in front of it stays clear.
 */

#include "includes/CameraData.glsl"
#include "includes/WeatherMapData.glsl"
#include "includes/WeatherMapUtility.glsl"
#include "weather/includes/CloudDome.glsl"

const float CLOUD_RAIN_SHAFT_DENSITY_PER_BLOCK = 0.0008;
const float CLOUD_RAIN_SHAFT_MAX_OPACITY       = 0.85;

float resolveCloudLayerUndersideCeiling(int layer) {
    return mix(CLOUD_LAYER_SHEET_CENTER, CLOUD_LAYER_BASE_ROUNDING, u_weatherLayerShape[layer].w);
}

float resolveCloudRainCover(vec3 relativePosition, vec2 bumpFade) {
    int   layerCount = min(u_weatherLayerCount, ENGINE_WEATHER_MAP_MAX_LAYERS);
    vec2  positionXZ = u_cameraPosition.xz + relativePosition.xz;
    float height     = u_cameraPosition.y + relativePosition.y;
    float cover      = 0.0;

    for (int layer = 0; layer < layerCount; layer++) {
        float share = resolveCloudLayerPrecipitation(layer);

        if (share <= cover)
            continue;

        CloudColumn column = resolveCloudColumn(layer, positionXZ, bumpFade);

        if (column.top <= column.bottom
            || height > resolveCloudLayerWorldHeight(layer, column.bottom, relativePosition.xz))
            continue;

        cover = max(cover, column.opacity * share);
    }

    return cover;
}

vec2 sampleRainShaft(sampler2D cloudDistance, vec2 uv) {
    vec2 halfTexel = 0.5 / vec2(textureSize(cloudDistance, 0));

    return 0.25 * (
        texture(cloudDistance, uv + vec2(-halfTexel.x, -halfTexel.y)).zw +
        texture(cloudDistance, uv + vec2( halfTexel.x, -halfTexel.y)).zw +
        texture(cloudDistance, uv + vec2(-halfTexel.x,  halfTexel.y)).zw +
        texture(cloudDistance, uv + vec2( halfTexel.x,  halfTexel.y)).zw);
}

float resolveRainShaftOpacity(vec2 shaft, float surfaceDistance) {
    float depth = min(max(surfaceDistance - shaft.x, 0.0) * CLOUD_RAIN_SHAFT_DENSITY_PER_BLOCK, shaft.y);
    return (1.0 - exp(-depth)) * CLOUD_RAIN_SHAFT_MAX_OPACITY;
}
