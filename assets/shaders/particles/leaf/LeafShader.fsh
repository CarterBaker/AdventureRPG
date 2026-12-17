#version 330 core

/*
 * A falling leaf's picture, sampled by the rotated grid so its edge stays clean as it spins, tinted by the leaf's
 * color and shade, faded by its age, hidden behind what stands in front of it and lit by the sky.
 */

in vec2  vUV;
in vec3  vColor;
in float vShade;
in float vFade;
in vec3  vWorldPos;
in vec4  vClip;

#include "particles/includes/ParticleScene.glsl"
#include "includes/RotatedGrid.glsl"

uniform sampler2D u_leafTexture;

out vec4 fragColor;

const float LEAF_SOFT = 0.01;

vec4 sampleLeaf(vec2 uv) {
    vec2 span = fwidth(uv);

    return sampleRotatedGrid(u_leafTexture, uv, span);
}

void main() {
    vec4  picture  = sampleLeaf(vUV);
    float distance = length(vWorldPos - u_cameraPosition);
    float alpha    = picture.a * vFade
        * resolveParticleVisibility(resolveParticleScreen(vClip), distance, LEAF_SOFT);

    if (alpha <= 0.0)
        discard;

    vec3 color = vColor * picture.rgb * vShade * resolveParticleLight();

    fragColor = vec4(color * alpha, alpha);
}
