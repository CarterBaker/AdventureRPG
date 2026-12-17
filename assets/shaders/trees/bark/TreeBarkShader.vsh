#version 400 core

/*
 * Vertex stage of tree bark in the chunk grid: each bark vertex is moved into the grid's frame, lifted onto the
 * macro ground where its chunk stands far, and hands on its place on its quad, the quad's size, its tile, tint,
 * face, edge kinds and the cover chunk that may take it over.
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
#include "trees/includes/TreeBark.glsl"
#include "trees/includes/TreeFar.glsl"

out vec3      vWorldPos;
out vec3      vModelPos;
out vec2      vLocal;
flat out vec2 vSize;
flat out int  vTile;
flat out vec3 vColor;
flat out int  vFace;
flat out int  vEdges;
flat out int  vCover;

void main() {
    vWorldPos = vec3(aPos.x + u_gridPosition.x, aPos.y, aPos.z + u_gridPosition.y);
    vWorldPos += resolveTreeFarLift(vWorldPos);
    vModelPos = aPos;
    vLocal    = aEdgeLow.xy;
    vSize     = aEdgeLow.zw;
    vTile     = int(aTile + 0.5);
    vColor    = unpackPackedColor(int(aColor));
    vFace     = unpackTreeFace(aMeta);
    vEdges    = unpackTreeEdges(aMeta);
    vCover    = int(aCover + 0.5);

    gl_Position = u_viewProjection * vec4(curveToHorizon(vWorldPos), 1.0);
}
