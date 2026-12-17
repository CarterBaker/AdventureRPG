#version 400 core

/*
 * Vertex stage of a falling tree's leaves: the cards are turned and moved by the felled tree's model matrix as it
 * topples and swayed by the wind as standing leaves are.
 */

layout (location = 0) in vec3  aPos;
layout (location = 1) in float aTile;
layout (location = 2) in float aMeta;
layout (location = 3) in float aColor;
layout (location = 4) in vec4  aEdgeLow;
layout (location = 5) in vec4  aEdgeHigh;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"
#include "trees/includes/TreeLeaf.glsl"

uniform mat4 u_model;

out vec3       vWorldPos;
out vec2       vCard;
flat out vec3  vCenter;
flat out vec2  vRadii;
flat out vec2  vCardRadii;
flat out float vUnderside;
flat out float vSeed;
flat out int   vTile;
flat out vec3  vColor;

void main() {
    vec2 radii = vec2(aEdgeLow.w, aEdgeHigh.x);
    int  card  = int(aMeta);

    vWorldPos  = (u_model * vec4(aPos, 1.0)).xyz;
    vCard      = aEdgeHigh.zw;
    vCenter    = (u_model * vec4(aPos + aEdgeLow.xyz, 1.0)).xyz;
    vRadii     = radii;
    vCardRadii = resolveTreeLeafCardRadii(card, radii);
    vUnderside = resolveTreeLeafCardUnderside(card);
    vSeed      = resolveTreeLeafCardSeed(aEdgeHigh.y, card);
    vTile      = int(aTile + 0.5);
    vColor     = unpackPackedColor(int(aColor));

    gl_Position = u_viewProjection * vec4(curveToHorizon(vWorldPos), 1.0);
}
