#version 330 core

/*
 * Vertex stage of macro terrain. Each lattice vertex is moved into the grid's frame, sunk at the grid's rim under
 * the voxel ground it meets, and curved toward the horizon; its top and slope colors are unpacked for the paint and
 * its cover chunk handed on, so a tree stand-in knows the chunk whose trees it stands for.
 */

layout (location = 0) in vec3  aPos;
layout (location = 1) in float aTopColor;
layout (location = 2) in float aSideColor;
layout (location = 3) in float aCoverChunk;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"
#include "includes/GridCoordinateData.glsl"
#include "surface/includes/MacroGround.glsl"
#include "includes/PackedColor.glsl"

out vec3 vLocalPos;
out vec2 vTilePos;
out vec3 vTopColor;
out vec3 vSideColor;
flat out int vCoverChunk;

void main() {
    vec3 worldPos = aPos;
    worldPos.x   += u_gridPosition.x;
    worldPos.z   += u_gridPosition.y;
    worldPos      = placeOnMacroGround(worldPos);

    vLocalPos  = worldPos;
    vTilePos   = aPos.xz;
    vTopColor  = unpackPackedColor(int(aTopColor));
    vSideColor = unpackPackedColor(int(aSideColor));
    vCoverChunk = int(aCoverChunk);

    gl_Position = u_viewProjection * vec4(curveToHorizon(worldPos), 1.0);
}
