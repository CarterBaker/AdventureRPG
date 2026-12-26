#version 330 core

/*
 * One blow a vehicle's shield took: a ball stretched to the whole shield by the three rows of its matrix, with the
 * place it was struck and how far the flare has run laid out in blocks.
 */

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec4 aRowX;
layout(location = 2) in vec4 aRowY;
layout(location = 3) in vec4 aRowZ;
layout(location = 4) in vec4 aImpact;

#include "particles/includes/ParticleScene.glsl"
#include "includes/WorldCurvature.glsl"

out vec3 vPoint;
out vec3 vViewPosition;
out vec3 vNormalView;
out vec4 vClip;
flat out vec3 vImpact;
flat out float vAge;
flat out float vReach;

void main() {
    vec4 place = vec4(aPos, 1.0);
    vec3 world = curveToHorizon(vec3(dot(aRowX, place), dot(aRowY, place), dot(aRowZ, place)));
    vec3 reach = vec3(
        length(vec3(aRowX.x, aRowY.x, aRowZ.x)),
        length(vec3(aRowX.y, aRowY.y, aRowZ.y)),
        length(vec3(aRowX.z, aRowY.z, aRowZ.z)));
    vec3 normal = aPos / (reach * reach);

    vPoint        = aPos * reach;
    vImpact       = aImpact.xyz * reach;
    vAge          = aImpact.w;
    vReach        = max(reach.x, max(reach.y, reach.z));
    vViewPosition = (u_view * vec4(world, 1.0)).xyz;
    vNormalView   = mat3(u_view) * vec3(dot(aRowX.xyz, normal), dot(aRowY.xyz, normal), dot(aRowZ.xyz, normal));
    vClip         = u_viewProjection * vec4(world, 1.0);
    gl_Position   = vClip;
}
