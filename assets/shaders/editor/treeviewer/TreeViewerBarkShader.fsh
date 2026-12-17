#version 400 core

/*
 * The Tree Viewer's bark, shaded exactly as the game shades it into the G-buffer and then lit by the editor
 * viewers' light with its own occlusion, so the viewer shows the tree the game draws.
 */

in vec3      vWorldPos;
in vec3      vModelPos;
in vec2      vLocal;
flat in vec2 vSize;
flat in int  vTile;
flat in vec3 vColor;
flat in int  vFace;
flat in int  vEdges;

#include "trees/includes/TreeBarkShading.glsl"
#include "editor/includes/ViewerLight.glsl"

uniform mat4 u_model;

out vec4 FragColor;

void main() {
    vec4 albedo;
    vec4 normal;
    vec4 material;

    shadeTreeBark(
        vWorldPos, vModelPos, vLocal, vSize, vTile, vColor, vFace, vEdges,
        mat3(u_model), albedo, normal, material);

    FragColor = vec4(albedo.rgb * resolveViewerLight(normal.xyz, material.z), 1.0);
}
