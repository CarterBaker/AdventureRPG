#version 330 core

/*
 * A bubble's picture, faded by its age, hidden behind what stands in front of it and softened where it meets a
 * surface, and lit by the sky as every particle is.
 */

in vec2  vUV;
in float vFade;
in vec3  vWorldPos;
in vec4  vClip;

#include "particles/includes/ParticleScene.glsl"

uniform sampler2D u_bubbleTexture;

out vec4 fragColor;

const float BUBBLE_SOFT = 0.1;

void main() {
    vec4  picture  = texture(u_bubbleTexture, vUV);
    float distance = length(vWorldPos - u_cameraPosition);
    float alpha    = picture.a * vFade
        * resolveParticleVisibility(resolveParticleScreen(vClip), distance, BUBBLE_SOFT);

    if (alpha <= 0.0)
        discard;

    fragColor = vec4(picture.rgb * resolveParticleLight() * alpha, alpha);
}
