#version 330 core

/*
 * Fragment stage of a vehicle's sub-voxel pieces, textured as their blocks are and written to the geometry buffer;
 * texels whose alpha falls under the ordered dither are discarded.
 */

flat in int vTile;
in vec3 vModelPosition;
in vec3 vViewPosition;
flat in int vFace;

#include "items/includes/BlockAlbedo.glsl"
#include "includes/GBufferSurface.glsl"
#include "includes/OrderedDither.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    ItemSurface surface = sampleBlockSurface(vTile, vModelPosition, vFace, ITEM_SPECULAR);
    vec4        albedo  = surface.albedo;

    if (albedo.a < resolveDitherThreshold())
        discard;

    vec3 normalView = normalize(cross(dFdx(vViewPosition), dFdy(vViewPosition)));

    gAlbedo   = vec4(albedo.rgb, 1.0);
    gNormal   = vec4(normalView, 1.0);
    gMaterial = vec4(1.0, surface.specular, surface.ao, 1.0);
    gSurface  = encodeGBufferSurface(surface.metallic, surface.emissive);
}
