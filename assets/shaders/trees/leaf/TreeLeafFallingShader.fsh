#version 400 core

/*
 * Fragment stage of a falling tree's leaves, drawing each card's sprig as standing leaves do with its normals
 * turned by the tree's model matrix.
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

#include "trees/includes/TreeLeafSprig.glsl"
#include "includes/GBufferSurface.glsl"

uniform mat4 u_model;

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    gSurface = GBUFFER_SURFACE_NONE;

    if (!shadeTreeLeaf(
        vWorldPos, vCard, vCenter, vRadii, vCardRadii, vUnderside, vSeed, vTile, vColor, mat3(u_model),
        gAlbedo, gNormal, gMaterial))
        discard;
}
