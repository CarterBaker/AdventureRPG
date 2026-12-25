/*
 * AtmosphericFog.glsl
 */

#include "includes/CameraData.glsl"
#include "includes/PlayerPositionData.glsl"
#include "includes/SettingsData.glsl"
#include "includes/SkyColorData.glsl"
#include "includes/SunLightData.glsl"
#include "sky/util/SkyColor.glsl"
#include "sky/util/SkyGas.glsl"

const float FOG_EPSILON           = 0.0001;
const float FOG_DISTANCE_EXPONENT = 1.5;
const float FOG_EDGE_START        = 0.75;
const float FOG_SEAM_HAZE         = 0.4;
const float FOG_SEAM_BAND_CHUNKS  = 12.0;
const float FOG_SEAM_INSET_CHUNKS = 1.0;

const float FOG_SHADOW_SCALE = 0.35;
const float FOG_LIT_SCALE    = 1.6;

float computeFogDistance(vec3 worldPos) {
    return length(worldPos.xz - u_playerPosition.xz);
}

float computeFogFraction(float fogDistance) {
    return clamp(fogDistance / ENGINE_MACRO_RENDER_DISTANCE_BLOCKS, 0.0, 1.0);
}

float computeFogSeamBlend(float fogDistance) {
    float seamBlocks = (u_renderDistance * 0.5 - FOG_SEAM_INSET_CHUNKS) * float(ENGINE_CHUNK_SIZE);
    float bandBlocks = FOG_SEAM_BAND_CHUNKS * float(ENGINE_CHUNK_SIZE);

    return smoothstep(seamBlocks - bandBlocks, seamBlocks, fogDistance);
}

float computeFogAmount(float fogFraction, float seamBlend) {
    return max(pow(fogFraction, FOG_DISTANCE_EXPONENT), FOG_SEAM_HAZE * seamBlend);
}

float resolveFogWeight(float lightWeight, float seamBlend) {
    return mix(lightWeight, 1.0, seamBlend);
}

float resolveFogEdge(float fogBlend, float fogFraction) {
    return mix(clamp(fogBlend, 0.0, 1.0), 1.0, smoothstep(FOG_EDGE_START, 1.0, fogFraction));
}

vec3 resolveFogColor(vec3 viewDir, float fogFraction) {
    vec3 skyDir = normalize(vec3(viewDir.x, max(viewDir.y, 0.0), viewDir.z) + vec3(0.0, FOG_EPSILON, 0.0));
    vec3 sky    = resolveSkyColor(skyDir, normalize(u_sunDirection), 0.0);

    return mix(u_skyFogColor, sky, fogFraction);
}

vec3 applyAtmosphericFog(vec3 color, vec3 worldPos, vec3 viewDir, float litAmount) {
    float fogDistance = computeFogDistance(worldPos);
    float fogFraction = computeFogFraction(fogDistance);
    float seamBlend   = computeFogSeamBlend(fogDistance);
    float fogT        = computeFogAmount(fogFraction, seamBlend);
    float fogWeight   = resolveFogWeight(mix(FOG_SHADOW_SCALE, FOG_LIT_SCALE, litAmount), seamBlend);
    float fogBlend    = resolveFogEdge(fogT * fogWeight, fogFraction);

    return applyGas(
        mix(color, resolveFogColor(viewDir, fogFraction), fogBlend), viewDir, length(worldPos - u_cameraPosition));
}
