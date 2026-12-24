/*
 * The sky's slow gradient noise, read from the two maps SkyManager bakes once: the noise over the square the sky's
 * horizontal directions span, turned with the time of day before it is read, and a curve the first value and the
 * day's variation are run through, so the noise changes from day to day. The day's variation swells toward noon and
 * fades toward midnight.
 */

#include "includes/TimeData.glsl"
#include "includes/Angles.glsl"

uniform sampler2D u_skyNoise;
uniform sampler2D u_skyNoiseCurve;

const float SKY_NOISE_DAILY_RANGE = 0.30;
const float SKY_NOISE_DAILY_SHIFT = 0.4;

vec2 rotate2D(vec2 v, float angle) {
    float s = sin(angle);
    float c = cos(angle);
    return vec2(c * v.x - s * v.y, s * v.x + c * v.y);
}

float getVariationCurve() {
    float t = u_timeOfDay;
    if (t < 0.5) {
        return smoothstep(0.0, 0.5, t);
    } else {
        return smoothstep(1.0, 0.5, t);
    }
}

float calculateDailyVariation() {
    float variationCurve = getVariationCurve();
    return (u_randomNoiseFromDay - 0.5) * SKY_NOISE_DAILY_RANGE * variationCurve;
}

float calculateSkyNoiseBase(vec3 dir) {
    return texture(u_skyNoise, rotate2D(dir.xz, u_timeOfDay * TWO_PI) * 0.5 + 0.5).r;
}

float calculateSkyNoiseWithDailyVariation(float baseNoise, float dailyVariation) {
    float along = baseNoise + dailyVariation * SKY_NOISE_DAILY_SHIFT;

    return texture(u_skyNoiseCurve, vec2((along - ENGINE_SKY_NOISE_CURVE_MIN)
        / (ENGINE_SKY_NOISE_CURVE_MAX - ENGINE_SKY_NOISE_CURVE_MIN), 0.5)).r;
}
