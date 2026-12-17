#version 330 core

/*
 * Fragment stage of items lying in the world, writing the geometry buffer: each face is textured as its block is
 * with the item's surface read from the tile's maps, and transparent texels are discarded.
 */

in vec3 vNormalView;
in vec3 vViewPosition;
flat in int vTile;
in vec3 vModelPosition;
flat in int vFace;

#include "items/includes/BlockAlbedo.glsl"
#include "includes/GBufferSurface.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    ItemSurface surface = sampleBlockSurface(vTile, vModelPosition, vFace, ITEM_SPECULAR);
    vec4        albedo  = surface.albedo;

    if (albedo.a < TILE_ALPHA_CUTOFF)
        discard;

    vec3 normalView = normalize(vNormalView);

    if (dot(normalView, vViewPosition) > 0.0)
        normalView = -normalView;

    gAlbedo   = vec4(albedo.rgb, 1.0);
    gNormal   = vec4(normalView, 1.0);
    gMaterial = vec4(1.0, surface.specular, surface.ao, 1.0);
    gSurface  = encodeGBufferSurface(surface.metallic, surface.emissive);
}
