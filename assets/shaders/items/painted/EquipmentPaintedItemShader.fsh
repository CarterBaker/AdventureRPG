#version 330 core

/*
 * Fragment stage of a painted item held or worn by a character, writing the geometry buffer with its surface read
 * from its baked maps at its own UVs.
 */

in vec2 vUV;
flat in int vTile;
in vec3 vViewPosition;
in vec3 vNormalView;

#include "items/includes/ItemSurface.glsl"
#include "items/includes/PaintedFacing.glsl"
#include "includes/GBufferNormal.glsl"
#include "includes/GBufferSurface.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    ItemSurface surface = sampleItemSurface(vTile, vUV, ITEM_SPECULAR);
    vec4        albedo  = surface.albedo;

    if (albedo.a < TILE_ALPHA_CUTOFF)
        discard;

    gAlbedo   = vec4(albedo.rgb, 1.0);
    gNormal   = vec4(encodeSmoothNormal(faceViewer(vNormalView, vViewPosition)), 1.0);
    gMaterial = vec4(1.0, surface.specular, surface.ao, 1.0);
    gSurface  = encodeGBufferSurface(surface.metallic, surface.emissive);
}
