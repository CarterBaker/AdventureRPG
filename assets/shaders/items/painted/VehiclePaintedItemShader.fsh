#version 330 core

/*
 * Fragment stage of the painted pieces of a vehicle, writing the geometry buffer; texels whose alpha falls under
 * the ordered dither are discarded, so a fading piece thins away rather than blending.
 */

in vec2 vUV;
flat in int vTile;
in vec3 vViewPosition;
in vec3 vNormalView;

#include "items/includes/ItemSurface.glsl"
#include "items/includes/PaintedFacing.glsl"
#include "includes/GBufferNormal.glsl"
#include "includes/GBufferSurface.glsl"
#include "includes/OrderedDither.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    ItemSurface surface = sampleItemSurface(vTile, vUV, ITEM_SPECULAR);
    vec4        albedo  = surface.albedo;

    if (albedo.a < resolveDitherThreshold())
        discard;

    gAlbedo   = vec4(albedo.rgb, 1.0);
    gNormal   = vec4(encodeSmoothNormal(faceViewer(vNormalView, vViewPosition)), 1.0);
    gMaterial = vec4(1.0, surface.specular, surface.ao, 1.0);
    gSurface  = encodeGBufferSurface(surface.metallic, surface.emissive);
}
