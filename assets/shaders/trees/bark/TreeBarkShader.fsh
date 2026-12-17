#version 400 core

/*
 * Fragment stage of tree bark in the chunk grid: a fragment faded by the trees' dither, or yielded to the macro
 * terrain's stand-in, is discarded, and the rest is shaded as bark into the geometry buffer.
 */

in vec3      vWorldPos;
in vec3      vModelPos;
in vec2      vLocal;
flat in vec2 vSize;
flat in int  vTile;
flat in vec3 vColor;
flat in int  vFace;
flat in int  vEdges;
flat in int  vCover;

#include "trees/includes/TreeBarkShading.glsl"
#include "trees/includes/TreeFade.glsl"
#include "includes/GBufferSurface.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    gSurface = GBUFFER_SURFACE_NONE;

    if (isTreeFaded() || isTreeYielded(vCover))
        discard;

    shadeTreeBark(
        vWorldPos, vModelPos, vLocal, vSize, vTile, vColor, vFace, vEdges,
        mat3(1.0), gAlbedo, gNormal, gMaterial);
}
