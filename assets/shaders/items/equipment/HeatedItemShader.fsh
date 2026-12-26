#version 330 core

/*
 * Fragment stage of an item glowing with heat, as a bar fresh from the forge, writing the geometry buffer: its texture
 * gives way to the colour of hot metal, dull red to bright orange, and shines by its own light the hotter it is.
 */

flat in int vTile;
in vec3 vModelPosition;
in vec3 vViewPosition;
flat in int vFace;

#include "items/includes/BlockAlbedo.glsl"
#include "includes/GBufferSurface.glsl"

uniform float u_heat;

const vec3  DULL_COLOR    = vec3(0.45, 0.03, 0.01);
const vec3  BRIGHT_COLOR  = vec3(1.00, 0.42, 0.08);
const float COLOR_SHARE   = 0.9;
const float GRAIN_SHARE   = 0.5;
const float GLOW_STRENGTH = 0.95;

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    ItemSurface surface = sampleBlockSurface(vTile, vModelPosition, vFace, ITEM_SPECULAR);
    vec4        albedo  = surface.albedo;

    if (albedo.a < TILE_ALPHA_CUTOFF)
        discard;

    vec3  normalView = normalize(cross(dFdx(vViewPosition), dFdy(vViewPosition)));
    float grain      = 1.0 - GRAIN_SHARE + GRAIN_SHARE * dot(albedo.rgb, vec3(1.0 / 3.0)) * 2.0;
    vec3  glow       = mix(DULL_COLOR, BRIGHT_COLOR, u_heat) * grain;

    gAlbedo   = vec4(mix(albedo.rgb, glow, smoothstep(0.0, 0.5, u_heat) * COLOR_SHARE), 1.0);
    gNormal   = vec4(normalView, 1.0);
    gMaterial = vec4(1.0, surface.specular * (1.0 - u_heat), surface.ao, 1.0);
    gSurface  = encodeGBufferSurface(surface.metallic * (1.0 - u_heat), max(surface.emissive, u_heat * GLOW_STRENGTH));
}
