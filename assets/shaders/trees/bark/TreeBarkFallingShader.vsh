#version 400 core

/*
 * Vertex stage of a falling tree's bark: the felled tree's mesh is turned and moved by its model matrix as it
 * topples, keeping its model position for the bark's shading.
 */

layout (location = 0) in vec3  aPos;
layout (location = 1) in float aTile;
layout (location = 2) in float aMeta;
layout (location = 3) in float aColor;
layout (location = 4) in vec4  aEdgeLow;
layout (location = 5) in vec4  aEdgeHigh;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"
#include "trees/includes/TreeBark.glsl"

uniform mat4 u_model;

out vec3      vWorldPos;
out vec3      vModelPos;
out vec2      vLocal;
flat out vec2 vSize;
flat out int  vTile;
flat out vec3 vColor;
flat out int  vFace;
flat out int  vEdges;

void main() {
    vWorldPos = (u_model * vec4(aPos, 1.0)).xyz;
    vModelPos = aPos;
    vLocal    = aEdgeLow.xy;
    vSize     = aEdgeLow.zw;
    vTile     = int(aTile + 0.5);
    vColor    = unpackPackedColor(int(aColor));
    vFace     = unpackTreeFace(aMeta);
    vEdges    = unpackTreeEdges(aMeta);

    gl_Position = u_viewProjection * vec4(curveToHorizon(vWorldPos), 1.0);
}
