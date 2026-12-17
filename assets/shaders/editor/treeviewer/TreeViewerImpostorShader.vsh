#version 400 core

/*
 * The Tree Viewer's impostor stage: one quad about the tree's centre turned to face the camera, carrying the three
 * atlas frames nearest the view and their blend weights, as the game's impostor instances do.
 */

layout (location = 0) in vec3 aPos;

#include "includes/CameraData.glsl"
#include "trees/includes/TreeImpostor.glsl"

uniform float u_impostorCenterY;
uniform float u_impostorRadius;
uniform float u_impostorLayer;

out vec2       vQuad;
flat out vec2  vFrameA;
flat out vec2  vFrameB;
flat out vec2  vFrameC;
flat out vec3  vWeights;
flat out float vLayer;

void main() {
    vec3 center = vec3(0.0, u_impostorCenterY, 0.0);
    vec3 facing = normalize(u_cameraPosition - center);
    vec3 right  = resolveTreeImpostorRight(facing);
    vec3 up     = cross(facing, right);

    resolveTreeImpostorFrames(facing, vFrameA, vFrameB, vFrameC, vWeights);

    vQuad  = aPos.xy * 0.5 + 0.5;
    vLayer = u_impostorLayer;

    gl_Position = u_viewProjection * vec4(center + (right * aPos.x + up * aPos.y) * u_impostorRadius, 1.0);
}
