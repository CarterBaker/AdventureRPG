#version 330 core

/*
 * A falling leaf: a quad spinning, flipping and rocking as it falls, swaying and lifting along a heading of its own
 * by its seed, and lying flat at its own turn once it settles on the ground. Its shade follows how flat it lies, so
 * a leaf seen edge on darkens.
 */

layout (location = 0) in vec3 aPos;
layout (location = 1) in vec4 aInstance0;
layout (location = 2) in vec4 aInstance1;
layout (location = 3) in vec4 aInstance2;

#include "particles/includes/ParticleScene.glsl"
#include "includes/Angles.glsl"

out vec2  vUV;
out vec3  vColor;
out float vShade;
out float vFade;
out vec3  vWorldPos;
out vec4  vClip;

const float LEAF_SWAY_RATE   = 2.1;
const float LEAF_SWAY        = 0.32;
const float LEAF_SWAY_LIFT   = 0.12;
const float LEAF_ROCK        = 0.9;
const float LEAF_FLIP_SHARE  = 0.45;
const float LEAF_SHADE_EDGE  = 0.7;

mat3 rotateLeafX(float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return mat3(1.0, 0.0, 0.0, 0.0, c, s, 0.0, -s, c);
}

mat3 rotateLeafY(float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return mat3(c, 0.0, -s, 0.0, 1.0, 0.0, s, 0.0, c);
}

mat3 rotateLeafZ(float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return mat3(c, s, 0.0, -s, c, 0.0, 0.0, 0.0, 1.0);
}

void main() {
    float age      = aInstance0.w;
    float seed     = aInstance1.w;
    float settled  = aInstance2.x;
    float airborne = 1.0 - settled;
    float size     = aInstance2.z;
    float spin     = aInstance2.w;
    float phase    = seed * TWO_PI;

    float sway    = sin(age * LEAF_SWAY_RATE + phase);
    vec3  rocking = vec3(cos(phase), 0.0, sin(phase));
    vec3  flutter = rocking * (sway * LEAF_SWAY) + vec3(0.0, abs(sway) * LEAF_SWAY_LIFT, 0.0);
    vec3  center  = aInstance0.xyz + flutter * airborne;

    mat3 falling = rotateLeafY(age * spin + phase)
        * rotateLeafX(age * spin * LEAF_FLIP_SHARE)
        * rotateLeafZ(sway * LEAF_ROCK);
    mat3 resting = rotateLeafY(phase);

    vec3 right   = normalize(mix(falling[0], resting[0], settled));
    vec3 along   = mix(falling[2], resting[2], settled);
    along        = normalize(along - right * dot(along, right));
    vec3 normal  = cross(along, right);

    vWorldPos = center + (right * aPos.x + along * aPos.y) * (size * 0.5);
    vUV       = aPos.xy * 0.5 + 0.5;
    vColor    = aInstance1.rgb;
    vShade    = mix(LEAF_SHADE_EDGE, 1.0, abs(normal.y));
    vFade     = aInstance2.y;
    vClip     = u_viewProjection * vec4(vWorldPos, 1.0);

    gl_Position = vClip;
}
