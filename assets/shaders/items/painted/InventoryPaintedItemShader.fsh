#version 330 core

/*
 * Fragment stage of a painted item drawn in an inventory slot, lit by one fixed light in two clean tones, as
 * the world lights it, and tinted as the slot asks.
 */

in vec2 vUV;
flat in int vTile;
in vec3 vPosition;
in vec3 vNormal;

#include "items/includes/PaintedAlbedo.glsl"
#include "items/includes/PaintedFacing.glsl"

const float SLOT_LIT_LOW  = 0.12;
const float SLOT_LIT_HIGH = 0.24;

uniform vec3  u_lightDirection;
uniform float u_ambient;
uniform vec4  u_tint;

out vec4 FragColor;

void main() {
    vec4 albedo = samplePaintedAlbedo(vTile, vUV);

    if (albedo.a < TILE_ALPHA_CUTOFF)
        discard;

    vec3  normal   = faceViewer(vNormal, vPosition);
    float diffuse  = smoothstep(SLOT_LIT_LOW, SLOT_LIT_HIGH, dot(normal, normalize(-u_lightDirection)));
    float lighting = u_ambient + (1.0 - u_ambient) * diffuse;
    vec3  lit      = albedo.rgb * lighting;

    FragColor = vec4(mix(lit, u_tint.rgb * lighting, u_tint.a), 1.0);
}
