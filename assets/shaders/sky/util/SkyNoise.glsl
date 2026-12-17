/*
 * Rotate a 2D vector by angle (radians)
 */

#include "includes/NoiseUtility.glsl"
#include "includes/TimeData.glsl"
#include "includes/Angles.glsl"

const float SKY_NOISE_SCALE       = 2.3;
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
    float rotationAngle = u_timeOfDay * TWO_PI;
    vec2  rotatedCoords = rotate2D(dir.xz * SKY_NOISE_SCALE, rotationAngle);
    return fbmNoise2D(rotatedCoords);
}

float calculateSkyNoiseWithDailyVariation(float baseNoise, float dailyVariation) {
    return fbmNoise2D(vec2(baseNoise) + dailyVariation * SKY_NOISE_DAILY_SHIFT);
}
