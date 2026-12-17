#version 400 core

/*
 * The Tree Viewer's leaves, shaded exactly as the game shades them into the G-buffer, cut where the sprig has no
 * leaf, and lit by the editor viewers' light with their own occlusion.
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
#include "editor/includes/ViewerLight.glsl"

uniform mat4 u_model;

out vec4 FragColor;

void main() {
    vec4 albedo;
    vec4 normal;
    vec4 material;

    if (!shadeTreeLeaf(
        vWorldPos, vCard, vCenter, vRadii, vCardRadii, vUnderside, vSeed, vTile, vColor, mat3(u_model),
        albedo, normal, material))
        discard;

    FragColor = vec4(albedo.rgb * resolveViewerLight(normal.xyz, material.z), 1.0);
}
