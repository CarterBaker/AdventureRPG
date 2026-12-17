#version 330 core

/*
 * The spray's shape by its kind: a lumpy blob with a rim, a ring of foam hollow in the middle, or a soft round puff
 * of mist, each with its own color, opacity and edge, faded by its age, hidden behind what stands in front of it
 * and lit by the sky.
 */

in vec2  vUV;
in float vKind;
in float vSeed;
in float vFade;
in vec3  vWorldPos;
in vec4  vClip;

#include "particles/includes/ParticleScene.glsl"
#include "includes/Angles.glsl"

out vec4 fragColor;

const float SPRAY_LUMP_LOBES     = 3.0;
const float SPRAY_HOLLOW_START   = 0.12;
const float SPRAY_HOLLOW_END     = 0.38;
const vec3  SPRAY_COLOR[3]       = vec3[](vec3(0.88, 0.96, 1.00), vec3(0.97, 0.99, 1.00), vec3(0.93, 0.97, 1.00));
const vec3  SPRAY_RIM_COLOR      = vec3(0.55, 0.80, 0.97);
const float SPRAY_RIM[3]         = float[](0.45, 0.0, 0.0);
const float SPRAY_OPACITY[3]     = float[](0.95, 0.75, 0.3);
const float SPRAY_EDGE_START[3]  = float[](0.62, 0.45, 0.0);
const float SPRAY_EDGE_END[3]    = float[](0.8, 0.8, 1.0);
const float SPRAY_LUMP[3]        = float[](0.0, 0.07, 0.05);
const float SPRAY_HOLLOW[3]      = float[](0.0, 0.25, 0.0);
const float SPRAY_SOFT[3]        = float[](0.05, 0.03, 0.8);

void main() {
    int   kind     = int(vKind + 0.5);
    float angle    = atan(vUV.y, vUV.x);
    float radius   = length(vUV) * (1.0 + SPRAY_LUMP[kind] * sin(angle * SPRAY_LUMP_LOBES + vSeed * TWO_PI));
    float shape    = 1.0 - smoothstep(SPRAY_EDGE_START[kind], SPRAY_EDGE_END[kind], radius);
    float hollow   = 1.0 - SPRAY_HOLLOW[kind] * (1.0 - smoothstep(SPRAY_HOLLOW_START, SPRAY_HOLLOW_END, radius));
    float distance = length(vWorldPos - u_cameraPosition);
    float alpha    = shape * hollow * SPRAY_OPACITY[kind] * vFade
        * resolveParticleVisibility(resolveParticleScreen(vClip), distance, SPRAY_SOFT[kind]);

    if (alpha <= 0.0)
        discard;

    float rim   = smoothstep(SPRAY_HOLLOW_START, SPRAY_EDGE_END[kind], radius) * SPRAY_RIM[kind];
    vec3  color = mix(SPRAY_COLOR[kind], SPRAY_RIM_COLOR, rim) * resolveParticleLight();

    fragColor = vec4(color * alpha, alpha);
}
