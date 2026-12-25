#version 330 core

/*
 * The deferred lighting pass. Every opaque texel of the geometry buffer is lit by the sun and moon through their
 * banded toon light, the sky's ambient and its reflection, painted surfaces through the painted look, and the
 * shadow the clouds cast; then outlines are drawn and the atmosphere's fog laid over it.
 */

in  vec2 v_texCoord;
out vec4 fragColor;

#include "includes/CameraData.glsl"
#include "includes/GBufferData.glsl"
#include "includes/GBufferNormal.glsl"
#include "includes/SunLightData.glsl"
#include "includes/MoonLightData.glsl"
#include "includes/SkyColorData.glsl"
#include "includes/SpaceFade.glsl"
#include "postprocessing/includes/ViewPosReconstruct.glsl"
#include "postprocessing/lighting/includes/AtmosphericFog.glsl"
#include "postprocessing/lighting/includes/Outline.glsl"
#include "postprocessing/lighting/includes/ToonLighting.glsl"
#include "postprocessing/lighting/includes/PaintedLighting.glsl"
#include "postprocessing/lighting/includes/SkyReflection.glsl"
#include "weather/includes/CloudComposite.glsl"
#include "includes/MaterialSpecular.glsl"

uniform sampler2D u_cloudColor;
uniform sampler2D u_cloudDistance;

const float LIGHTING_DISTANCE_EPSILON = 0.001;

const float LIGHTING_SKY_AMBIENT_LOW    = 0.12;
const float LIGHTING_SKY_AMBIENT_HIGH   = 0.62;
const float LIGHTING_NIGHT_AMBIENT     = 0.05;
const float LIGHTING_MOON_INTENSITY_MAX = 0.18;
const float LIGHTING_MOON_SPECULAR     = 0.25;

void main() {
    float depth = texture(u_gDepth, v_texCoord).r;
    if (depth >= 1.0) {
        fragColor = vec4(0.0, 0.0, 0.0, 0.0);
        return;
    }

    vec3 albedo = texture(u_gAlbedo, v_texCoord).rgb;

    vec3 storedNormal = texture(u_gNormal, v_texCoord).rgb;
    vec3 normalView   = normalize(storedNormal);
    vec3 normal     = normalize(mat3(u_inverseView) * normalView);

    vec4  material      = texture(u_gMaterial, v_texCoord);
    float sunVisibility = material.r;
    float specular      = material.g;
    float vertAO        = material.b;

    vec4  surface  = texture(u_gSurface, v_texCoord);
    float metallic = surface.r;
    float emissive = surface.g;
    float painted  = surface.b;

    float ssaoAO = texture(u_ssaoTex, v_texCoord).r;
    float ao     = vertAO * ssaoAO;

    vec3 specColor = mix(vec3(MATERIAL_DIELECTRIC_REFLECTANCE), albedo, metallic);
    vec3 diffuse   = albedo * (1.0 - metallic);

    vec3 fragPosView  = reconstructViewPos(v_texCoord);
    vec3 fragPosWorld = (u_inverseView * vec4(fragPosView, 1.0)).xyz;
    vec3 viewDir      = normalize(-fragPosView);

    float skyFacing  = dot(normal, vec3(0.0, 1.0, 0.0));
    float skyFactor  = skyFacing * 0.5 + 0.5;
    float skyMax     = mix(LIGHTING_SKY_AMBIENT_LOW, LIGHTING_SKY_AMBIENT_HIGH, skyFactor);
    float dayFactor  = sqrt(clamp(u_sunIntensity, 0.0, 1.0));
    float skyAmbient = skyMax * mix(LIGHTING_NIGHT_AMBIENT, 1.0, dayFactor) * ao;

    vec3  sunDirWorld = normalize(u_sunDirection);
    vec3  sunDirView  = normalize(mat3(u_view) * sunDirWorld);
    float sunDiff     = max(dot(normalView, sunDirView), 0.0);
    vec3  sunHalf     = normalize(viewDir + sunDirView);
    float specPower   = resolveSpecularPower(specular);
    float sunSpec     = pow(max(dot(normalView, sunHalf), 0.0), specPower) * specular;

    vec3 sunContrib = u_sunColor * u_sunIntensity * sunVisibility
        * (diffuse * sunDiff + specColor * sunSpec);

    vec3  moonDirView = normalize(mat3(u_view) * u_moonDirection);
    float moonDiff    = max(dot(normalView, moonDirView), 0.0);
    float moonInt     = min(u_moonIntensity, LIGHTING_MOON_INTENSITY_MAX);
    vec3  moonHalf    = normalize(viewDir + moonDirView);
    float moonSpec    = pow(max(dot(normalView, moonHalf), 0.0), specPower) * specular * LIGHTING_MOON_SPECULAR;

    vec3 moonContrib = u_moonColor * MOON_LIGHT_TINT * moonInt
        * (diffuse * moonDiff + specColor * moonSpec);

    bool smoothSurface = isSmoothNormal(storedNormal) && painted < 0.5;
    vec3 lit = painted > 0.5
        ? resolvePaintedLight(diffuse, sunDiff, sunVisibility, moonDiff, skyAmbient,
        u_sunColor * u_sunIntensity, u_moonColor * MOON_LIGHT_TINT * moonInt)
        : smoothSurface
        ? resolveToonLight(diffuse, normalView, viewDir, sunDiff, sunVisibility, sunSpec, moonDiff, skyAmbient,
        u_sunColor * u_sunIntensity, u_moonColor * MOON_LIGHT_TINT * moonInt)
        : diffuse * skyAmbient + sunContrib + moonContrib;

    vec3  toFragment   = fragPosWorld - u_cameraPosition;
    float fragDistance = length(toFragment);
    vec3  fragDir      = toFragment / max(fragDistance, LIGHTING_DISTANCE_EPSILON);

    if (smoothSurface)
        lit += resolveSkyReflection(normal, -fragDir, specular, ao) * (1.0 - metallic)
            + resolveCorneaHighlight(normalView, sunHalf, specular, u_sunColor * u_sunIntensity * sunVisibility);

    lit += resolveMetalReflection(normal, -fragDir, specular, ao, albedo) * metallic
        + albedo * emissive;

    float litAmount = clamp(sunDiff + moonDiff * 0.5, 0.0, 1.0);

    lit = applyOutline(lit, resolveOutline(ivec2(gl_FragCoord.xy), depth, normalView, fragDistance));

    lit = applyPaintedHaze(lit, fragDistance, painted);

    lit = applyAtmosphericFog(lit, fragPosWorld, fragDir, litAmount);

    lit = compositeCloudScene(u_cloudColor, u_cloudDistance, v_texCoord, lit, fragDistance);

    fragColor = vec4(lit, 1.0 - resolveSpaceFade(fragDistance));
}
