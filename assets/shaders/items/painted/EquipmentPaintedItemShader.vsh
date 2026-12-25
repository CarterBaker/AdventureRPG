#version 330 core

/*
 * Vertex stage of a painted item held or worn by a character: the item's painted mesh is placed by its model matrix
 * at the hand or slot it hangs from, curved toward the horizon and projected.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in vec3  aNormal;
layout(location = 2) in vec2  aUV;
layout(location = 3) in float aTile;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"
#include "items/includes/PaintedNormal.glsl"

uniform mat4 u_model;

out vec2 vUV;
flat out int vTile;
out vec3 vViewPosition;
out vec3 vNormalView;

void main() {
    vec4 worldPosition = u_model * vec4(aPos, 1.0);

    vUV           = aUV;
    vTile         = int(aTile + 0.5);
    vViewPosition = (u_view * worldPosition).xyz;
    vNormalView   = mat3(u_view) * placeNormal(u_model, aNormal);
    gl_Position   = u_viewProjection * vec4(curveToHorizon(worldPosition.xyz), worldPosition.w);
}
