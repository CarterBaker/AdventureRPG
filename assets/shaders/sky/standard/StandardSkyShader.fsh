#version 330 core

/*
 * Fragment stage of the sky dome: the sky's color for the direction, varied by a slow noise that changes from day to
 * day, the stars, comets, meteors, moons, sun and planets with their rings, all behind whatever gas fills the air, and
 * a fine dither against banding.
 */

in  vec3 v_dir;
out vec4 fragColor;

#include "includes/NoiseUtility.glsl"
#include "includes/TimeData.glsl"
#include "includes/SunLightData.glsl"
#include "includes/MoonLightData.glsl"
#include "sky/util/SkyColor.glsl"
#include "sky/util/SkyNoise.glsl"
#include "sky/util/SkyStars.glsl"
#include "sky/util/SkyComets.glsl"
#include "sky/util/SkyPlanets.glsl"
#include "sky/util/SkyMoon.glsl"
#include "sky/util/SkySun.glsl"
#include "sky/util/SkyGas.glsl"

const float SKY_NOISE_GRADIENT_SHIFT = 0.18;
const float SKY_NOISE_TINT           = 0.015;
const float SKY_DITHER_STRENGTH      = 1.0 / 255.0;

void main() {
    vec3 dir     = normalize(v_dir);
    vec3 sunDir  = normalize(u_sunPlace.xyz);

    float pixelAngle = max(length(dFdx(dir)), length(dFdy(dir)));

    float baseNoise      = calculateSkyNoiseBase(dir);
    float dailyVariation = calculateDailyVariation();
    float fullNoise      = calculateSkyNoiseWithDailyVariation(baseNoise, dailyVariation);
    float noiseOffset    = fullNoise - 0.5;

    vec3 sky = resolveSkyColor(dir, sunDir, noiseOffset * SKY_NOISE_GRADIENT_SHIFT);

    vec3 color = drawStars(sky, dir, pixelAngle);
    color = drawComets(color, dir, pixelAngle);
    color = drawMoons(color, sky, dir, sunDir, pixelAngle, false);
    color = drawSun(color, dir, sunDir, pixelAngle);
    color = drawPlanets(color, sky, dir, pixelAngle);
    color = drawMoons(color, sky, dir, sunDir, pixelAngle, true);

    color = applyGasOverSky(color, dir);
    color += noiseOffset * SKY_NOISE_TINT;
    color += (hash31(vec3(gl_FragCoord.xy, 0.0)) - 0.5) * SKY_DITHER_STRENGTH;

    fragColor = vec4(max(color, vec3(0.0)), 1.0);
}
