/*
 * Glossy characters, wet eyes, varnish, mirror the sky: the environment is the sky the sky shader paints, from the
 * horizon band up to the zenith with the sun-side glow, dimmed below the horizon where the ground would be. How
 * much a surface mirrors comes from the specular it stored past REFLECTION_GLOSS_START, weighted by Fresnel and
 * held back by its occlusion. Characters write that specular falling with the Character Detail distance, so their
 * reflections fade with it. A cornea, specular past CORNEA_GLOSS_START, the wet eye up close, also mirrors the
 * light itself as a small sharp catchlight, as a real eye does, fading with the same specular. Any metal,
 * character, item or otherwise, mirrors the same sky tinted by its reflectance, its albedo, rising toward white at
 * grazing angles (Schlick); a rough metal's reflection dims toward METAL_REFLECTION_ROUGH of a polished one's, the
 * sky being too smooth to blur.
 */

#include "includes/SkyColorData.glsl"
#include "includes/SunLightData.glsl"
#include "includes/MaterialSpecular.glsl"

const float REFLECTION_GLOSS_START = 0.5;
const float REFLECTION_GROUND_SHADE = 0.3;
const float REFLECTION_GLOW_POWER = 8.0;
const float CORNEA_GLOSS_START = 0.8;
const float CORNEA_GLOSS_FULL = 0.92;
const float CORNEA_POWER = 1200.0;
const float CORNEA_EDGE_LOW = 0.3;
const float CORNEA_EDGE_HIGH = 0.55;
const float CORNEA_STRENGTH = 1.4;
const float METAL_REFLECTION_ROUGH = 0.2;
const float REFLECTION_ZENITH_REACH = 0.6;
const float REFLECTION_GROUND_REACH = 0.3;
const float REFLECTION_FRESNEL_POWER = 5.0;
const float REFLECTION_FACING_SHARE = 0.25;

vec3 resolveSkyEnvironment(vec3 direction) {
    float up   = direction.y;
    vec3  sky  = mix(u_skyHorizonColor, u_skyZenithColor, smoothstep(0.0, REFLECTION_ZENITH_REACH, up));
    float glow = pow(max(dot(direction, normalize(u_sunDirection)), 0.0), REFLECTION_GLOW_POWER) * u_skyBlend.x;

    sky += u_skyGlowColor * glow;

    return up >= 0.0
        ? sky
        : u_skyHorizonColor * mix(1.0, REFLECTION_GROUND_SHADE, smoothstep(0.0, REFLECTION_GROUND_REACH, -up));
}

vec3 resolveSkyReflection(vec3 normal, vec3 toEye, float specular, float occlusion) {
    float gloss = smoothstep(REFLECTION_GLOSS_START, 1.0, specular);

    if (gloss <= 0.0)
        return vec3(0.0);

    float facing  = clamp(dot(normal, toEye), 0.0, 1.0);
    float fresnel = MATERIAL_DIELECTRIC_REFLECTANCE
        + (1.0 - MATERIAL_DIELECTRIC_REFLECTANCE) * pow(1.0 - facing, REFLECTION_FRESNEL_POWER);

    return resolveSkyEnvironment(reflect(-toEye, normal))
        * gloss * mix(REFLECTION_FACING_SHARE, 1.0, fresnel) * occlusion;
}

vec3 resolveMetalReflection(vec3 normal, vec3 toEye, float specular, float occlusion, vec3 reflectance) {
    float facing  = clamp(dot(normal, toEye), 0.0, 1.0);
    vec3  fresnel = reflectance + (1.0 - reflectance) * pow(1.0 - facing, REFLECTION_FRESNEL_POWER);

    return resolveSkyEnvironment(reflect(-toEye, normal)) * fresnel * mix(METAL_REFLECTION_ROUGH, 1.0, specular)
        * occlusion;
}

vec3 resolveCorneaHighlight(vec3 normalView, vec3 halfway, float specular, vec3 light) {
    float gloss = smoothstep(CORNEA_GLOSS_START, CORNEA_GLOSS_FULL, specular);

    if (gloss <= 0.0)
        return vec3(0.0);

    float spot = pow(max(dot(normalView, halfway), 0.0), CORNEA_POWER);

    return light * smoothstep(CORNEA_EDGE_LOW, CORNEA_EDGE_HIGH, spot) * gloss * CORNEA_STRENGTH;
}
