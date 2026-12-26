#version 330 core

/*
 * One flake of a puff, of snow, sparks, sawdust or steam: a small square facing the camera, already shrunk by its age.
 */

layout (location = 0) in vec3 aPos;
layout (location = 1) in vec4 aInstance0;
layout (location = 2) in vec4 aInstance1;

#include "particles/includes/ParticleScene.glsl"

out vec2  vUV;
out vec3  vColor;
out float vGlow;
out vec3  vWorldPos;
out vec4  vClip;

void main() {
    vec3 right = vec3(u_view[0][0], u_view[1][0], u_view[2][0]);
    vec3 up    = vec3(u_view[0][1], u_view[1][1], u_view[2][1]);

    vWorldPos = aInstance0.xyz + (right * aPos.x + up * aPos.y) * aInstance0.w;
    vUV       = aPos.xy;
    vColor    = aInstance1.rgb;
    vGlow     = aInstance1.a;
    vClip     = u_viewProjection * vec4(vWorldPos, 1.0);

    gl_Position = vClip;
}
