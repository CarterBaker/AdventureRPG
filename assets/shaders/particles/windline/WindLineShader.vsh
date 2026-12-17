#version 330 core

/*
 * A wind line: a ribbon drawn along a path that runs straight, waves up and to the side, and may loop once, its
 * head drawing the path and its tail erasing it as it runs, turned to face the camera along its length, tapered at
 * both ends, kept at least a pixel or so wide, and faded out close to the camera and far from it.
 */

layout (location = 0) in vec3 aPos;
layout (location = 1) in vec4 aInstance0;
layout (location = 2) in vec4 aInstance1;
layout (location = 3) in vec4 aInstance2;

#include "particles/includes/ParticleScene.glsl"
#include "includes/Angles.glsl"

out float vAcross;
out float vOpacity;
out vec3  vWorldPos;
out vec4  vClip;

const float WIND_LINE_DRAW_END     = 0.55;
const float WIND_LINE_ERASE_START  = 0.4;
const float WIND_LINE_LOOP_LEAN    = 0.35;
const float WIND_LINE_WAVE_RATE    = 0.9;
const float WIND_LINE_SIDE_RATE    = 0.45;
const float WIND_LINE_SIDE_SHARE   = 0.6;
const float WIND_LINE_WIDTH        = 0.045;
const float WIND_LINE_MIN_PIXELS   = 1.4;
const float WIND_LINE_TAPER        = 0.6;
const float WIND_LINE_TANGENT_STEP = 0.05;
const float WIND_LINE_NEAR_START   = 1.5;
const float WIND_LINE_NEAR_END     = 4.0;
const float WIND_LINE_FAR_START    = 30.0;
const float WIND_LINE_FAR_END      = 40.0;
const float WIND_LINE_EPSILON      = 0.0001;

vec3 resolveWindPath(float along, float straight, float loopAt, float radius, float wave, float seed) {
    float loopStart  = straight * loopAt;
    float loopLength = TWO_PI * radius;
    float phase      = seed * TWO_PI;
    float lift       = sin(along * WIND_LINE_WAVE_RATE + phase) * wave;
    float side       = sin(along * WIND_LINE_SIDE_RATE + phase * 2.0) * wave * WIND_LINE_SIDE_SHARE;

    if (along < loopStart)
        return vec3(along, lift, side);

    if (along < loopStart + loopLength) {
        float turn = (along - loopStart) / radius;
        return vec3(
            loopStart + radius * sin(turn) + WIND_LINE_LOOP_LEAN * (along - loopStart),
            radius * (1.0 - cos(turn)) + lift,
            side);
    }

    return vec3(along - loopLength + WIND_LINE_LOOP_LEAN * loopLength, lift, side);
}

void main() {
    float progress = aInstance0.w;
    float straight = aInstance1.z;
    float radius   = aInstance1.w;
    float loopAt   = aInstance2.x;
    float wave     = aInstance2.y;
    float seed     = aInstance2.z;
    float total    = straight + TWO_PI * radius;

    float head  = smoothstep(0.0, WIND_LINE_DRAW_END, progress);
    float tail  = smoothstep(WIND_LINE_ERASE_START, 1.0, progress);
    float along = mix(tail, head, aPos.x) * total;

    vec3 forward = vec3(aInstance1.x, 0.0, aInstance1.y);
    vec3 up      = vec3(0.0, 1.0, 0.0);
    vec3 side    = vec3(-forward.z, 0.0, forward.x);
    mat3 frame   = mat3(forward, up, side);

    vec3 point   = aInstance0.xyz + frame * resolveWindPath(along, straight, loopAt, radius, wave, seed);
    vec3 ahead   = frame * resolveWindPath(along + WIND_LINE_TANGENT_STEP, straight, loopAt, radius, wave, seed);
    vec3 behind  = frame * resolveWindPath(along - WIND_LINE_TANGENT_STEP, straight, loopAt, radius, wave, seed);
    vec3 tangent = normalize(ahead - behind);
    vec3 toEye   = u_cameraPosition - point;
    float distance = length(toEye);
    vec3 across  = cross(tangent, toEye / max(distance, WIND_LINE_EPSILON));

    float acrossLength = length(across);
    across = acrossLength > WIND_LINE_EPSILON ? across / acrossLength : side;

    float width = max(WIND_LINE_WIDTH, resolveParticlePixel(distance) * WIND_LINE_MIN_PIXELS);
    float taper = pow(max(sin(aPos.x * TWO_PI * 0.5), 0.0), WIND_LINE_TAPER);

    vWorldPos = point + across * (aPos.y * width * taper);
    vAcross   = aPos.y;
    vOpacity  = aInstance2.w * (WIND_LINE_WIDTH / width)
        * smoothstep(WIND_LINE_NEAR_START, WIND_LINE_NEAR_END, distance)
        * (1.0 - smoothstep(WIND_LINE_FAR_START, WIND_LINE_FAR_END, distance));
    vClip     = u_viewProjection * vec4(vWorldPos, 1.0);

    gl_Position = vClip;
}
