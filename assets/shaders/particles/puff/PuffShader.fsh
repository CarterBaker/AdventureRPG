#version 330 core

/*
 * A flake is a sub-voxel of what it was knocked from: a hard square of its color, lighter toward its upper corner so it
 * reads as a small block, hidden behind what stands in front of it and lit by the sky, save as far as it glows.
 */

in vec2  vUV;
in vec3  vColor;
in float vGlow;
in vec3  vWorldPos;
in vec4  vClip;

#include "particles/includes/ParticleScene.glsl"

out vec4 fragColor;

const float PUFF_SOFT  = 0.03;
const float PUFF_SHADE = 0.14;
const float PUFF_LIFT  = 1.18;

void main() {
    float distance = length(vWorldPos - u_cameraPosition);
    float alpha    = resolveParticleVisibility(resolveParticleScreen(vClip), distance, PUFF_SOFT);

    if (alpha <= 0.0)
        discard;

    float shade = 1.0 + PUFF_SHADE * sign(vUV.x + vUV.y);
    vec3  color = min(vColor * PUFF_LIFT * shade, vec3(1.0)) * mix(resolveParticleLight(), vec3(1.0), vGlow);

    fragColor = vec4(color * alpha, alpha);
}
