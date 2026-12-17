#version 400 core

/*
 * Vertex stage of tree leaves in the chunk grid: each card vertex is moved into the grid's frame, lifted onto the
 * macro ground where its chunk stands far and swayed by the wind about its card's centre, and hands on the card's
 * corner, radii, underside, seed, tile, tint and cover chunk for the sprig the fragment stage draws.
 */

layout (location = 0) in vec3  aPos;
layout (location = 1) in float aTile;
layout (location = 2) in float aMeta;
layout (location = 3) in float aColor;
layout (location = 4) in vec4  aEdgeLow;
layout (location = 5) in vec4  aEdgeHigh;
layout (location = 6) in float aCover;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"
#include "includes/GridCoordinateData.glsl"
#include "trees/includes/TreeLeaf.glsl"
#include "trees/includes/TreeFar.glsl"

out vec3       vWorldPos;
out vec2       vCard;
flat out vec3  vCenter;
flat out vec2  vRadii;
flat out vec2  vCardRadii;
flat out float vUnderside;
flat out float vSeed;
flat out int   vTile;
flat out vec3  vColor;
flat out int   vCover;

void main() {
    vec3 position = vec3(aPos.x + u_gridPosition.x, aPos.y, aPos.z + u_gridPosition.y);
    vec3 center   = position + aEdgeLow.xyz;
    vec3 lift     = resolveTreeFarLift(center);

    position += lift;
    center   += lift;
    vec3 sway     = resolveTreeLeafSway(center, aEdgeHigh.y);
    vec2 radii    = vec2(aEdgeLow.w, aEdgeHigh.x);
    int  card     = int(aMeta);

    vWorldPos  = position + sway;
    vCard      = aEdgeHigh.zw;
    vCenter    = center + sway;
    vRadii     = radii;
    vCardRadii = resolveTreeLeafCardRadii(card, radii);
    vUnderside = resolveTreeLeafCardUnderside(card);
    vSeed      = resolveTreeLeafCardSeed(aEdgeHigh.y, card);
    vTile      = int(aTile + 0.5);
    vColor     = unpackPackedColor(int(aColor));
    vCover     = int(aCover + 0.5);

    gl_Position = u_viewProjection * vec4(curveToHorizon(vWorldPos), 1.0);
}
