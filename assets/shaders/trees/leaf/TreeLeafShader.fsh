#version 400 core

/*
 * Fragment stage of tree leaves in the chunk grid: a fragment faded by the trees' dither, or yielded to the macro
 * terrain's stand-in, is discarded, and the rest draws its card's sprig into the geometry buffer.
 */

in vec3       vWorldPos;
in vec2       vCard;
flat in vec3  vCenter;
flat in vec2  vRadii;
flat in vec2  vCardRadii;
flat in float vUnderside;
flat in float vSeed;
flat in int   vTile;
flat in vec3  vColor;
flat in int   vCover;

#include "trees/includes/TreeLeafSprig.glsl"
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

    if (!shadeTreeLeaf(
        vWorldPos, vCard, vCenter, vRadii, vCardRadii, vUnderside, vSeed, vTile, vColor, mat3(1.0),
        gAlbedo, gNormal, gMaterial))
        discard;
}
