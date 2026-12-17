#version 330 core

/*
 * Vertex stage of the placement ghost, the preview of a block, octant or piece of furniture about to be placed: its
 * mesh is set by its model matrix, curved toward the horizon and projected.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in float aTile;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"

uniform mat4 u_model;

out vec3 vViewPosition;

void main() {
    vec4 worldPosition = u_model * vec4(aPos, 1.0);

    vViewPosition = (u_view * worldPosition).xyz;
    gl_Position   = u_viewProjection * vec4(curveToHorizon(worldPosition.xyz), worldPosition.w);
}
