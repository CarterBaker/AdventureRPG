#version 330 core

/*
 * The cloud pass: the cloud layers over the grid are marched along each view ray through the dome, painted, and
 * written with the distance to their surface, so the scene, water and precipitation can lay each cloud in front of
 * or behind what they draw.
 */

in vec3 v_dir;
layout(location = 0) out vec4 cloudDistance;
layout(location = 1) out vec4 fragColor;

#include "includes/CameraData.glsl"
#include "includes/SunLightData.glsl"
#include "includes/MoonLightData.glsl"
#include "includes/SkyColorData.glsl"
#include "includes/WeatherMapData.glsl"
#include "includes/NoiseUtility.glsl"
#include "includes/WeatherMapUtility.glsl"
#include "weather/includes/CloudDome.glsl"
#include "weather/includes/CloudVisual.glsl"
#include "weather/includes/CloudRain.glsl"
#include "weather/includes/CloudMarch.glsl"
#include "weather/includes/CloudComposite.glsl"

void main() {
    if (u_weatherLayerCount == 0)
        discard;

    vec3  rayDir = normalize(v_dir);
    vec3  fogColor;
    float fogDensity = resolveCloudFog(fogColor);

    if (fogDensity > 0.0) {
        fragColor     = vec4(fogColor, 1.0);
        cloudDistance = vec4(CLOUD_COMPOSITE_NO_SURFACE, fogDensity, 0.0, 0.0);
        return;
    }

    int      layer;
    CloudHit hit;
    float    jitter = interleavedGradientNoise(gl_FragCoord.xy);
    bool     found  = findNearestCloudSurface(rayDir, jitter, layer, hit);
    vec2     shaft  = resolveRainShaft(rayDir, hit.t, jitter);

    if (!found && shaft.y <= 0.0)
        discard;

    fragColor     = found ? vec4(shadeCloudHit(rayDir, layer, hit), 1.0 - u_skySpace.x) : vec4(0.0);
    cloudDistance = vec4(found ? hit.t : 0.0, 0.0, shaft);
}
