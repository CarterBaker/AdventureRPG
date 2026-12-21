#version 330 core

/*
 * A bubble rising through water: a camera-facing quad about the instance's centre at its radius, wobbling side to
 * side and squashing and stretching with its age, each bubble out of step with the rest by its phase.
 */

layout (location = 0) in vec3 aPos;
layout (location = 1) in vec4 aInstance0;
layout (location = 2) in vec4 aInstance1;

#include "particles/includes/ParticleScene.glsl"
#include "includes/Angles.glsl"

out vec2  vUV;
out float vFade;
out vec3  vWorldPos;
out vec4  vClip;

const float BUBBLE_WOBBLE_RATE  = 3.1;
const float BUBBLE_WOBBLE       = 0.045;
const float BUBBLE_WOBBLE_SKEW  = 0.8;
const float BUBBLE_SQUASH_RATE  = 7.3;
const float BUBBLE_SQUASH       = 0.09;

void main() {
    float age    = aInstance0.w;
    float radius = aInstance1.x;
    float phase  = aInstance1.y * TWO_PI;

    vec3 wobble = vec3(
            sin(age * BUBBLE_WOBBLE_RATE + phase),
            0.0,
            cos(age * BUBBLE_WOBBLE_RATE * BUBBLE_WOBBLE_SKEW + phase))
        * BUBBLE_WOBBLE;
    vec3  center = aInstance0.xyz + wobble;
    vec3  right  = vec3(u_view[0][0], u_view[1][0], u_view[2][0]);
    vec3  up     = vec3(u_view[0][1], u_view[1][1], u_view[2][1]);
    float squash = sin(age * BUBBLE_SQUASH_RATE + phase) * BUBBLE_SQUASH;

    vWorldPos = center + (right * (aPos.x * (1.0 + squash)) + up * (aPos.y * (1.0 - squash))) * radius;
    vUV       = aPos.xy * 0.5 + 0.5;
    vFade     = aInstance1.z;
    vClip     = u_viewProjection * vec4(vWorldPos, 1.0);

    gl_Position = vClip;
}
