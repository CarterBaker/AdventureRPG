#version 330 core

/*
 * Fragment stage of an item drawn in an inventory slot, lit by one fixed light and an ambient share and tinted as
 * the slot asks, so an item reads the same in every menu.
 */

flat in int vTile;
in vec3 vModelPosition;
in vec3 vPosition;
flat in int vFace;

#include "items/includes/BlockAlbedo.glsl"

uniform vec3  u_lightDirection;
uniform float u_ambient;
uniform vec4  u_tint;

out vec4 FragColor;

void main() {
    vec4 albedo = sampleBlockAlbedo(vTile, vModelPosition, vFace);

    if (albedo.a < TILE_ALPHA_CUTOFF)
        discard;

    vec3  normal   = normalize(cross(dFdx(vPosition), dFdy(vPosition)));
    float diffuse  = max(dot(normal, normalize(-u_lightDirection)), 0.0);
    float lighting = u_ambient + (1.0 - u_ambient) * diffuse;
    vec3  lit      = albedo.rgb * lighting;

    FragColor = vec4(mix(lit, u_tint.rgb * lighting, u_tint.a), 1.0);
}
