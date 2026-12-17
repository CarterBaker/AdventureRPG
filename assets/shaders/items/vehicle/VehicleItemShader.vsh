#version 330 core

/*
 * Vertex stage of a vehicle's sub-voxel pieces, placed by the vehicle's model matrix, curved toward the horizon and
 * projected.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in float aTile;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"

uniform mat4 u_model;

flat out int vTile;
out vec3 vModelPosition;
out vec3 vViewPosition;
flat out int vFace;

void main() {
    vec4 worldPosition = u_model * vec4(aPos, 1.0);

    vTile          = int(aTile + 0.5);
    vModelPosition = aPos;
    vViewPosition  = (u_view * worldPosition).xyz;
    vFace          = int(aNorIndex);
    gl_Position    = u_viewProjection * vec4(curveToHorizon(worldPosition.xyz), worldPosition.w);
}
