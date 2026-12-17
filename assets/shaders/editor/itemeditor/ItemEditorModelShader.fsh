#version 330 core

/*
 * The Item Editor's item, read from each part's block tiles on the face it lies on, its normal turned toward the
 * camera so every face lights, and lit by the editor viewers' light.
 */

in vec3 vNormal;
in vec3 vPosition;
flat in int vTile;
flat in int vFace;

#include "includes/CameraData.glsl"
#include "items/includes/BlockAlbedo.glsl"
#include "editor/includes/ViewerLight.glsl"

out vec4 FragColor;

void main() {
    vec4 albedo = sampleBlockAlbedo(vTile, vPosition, vFace);

    if (albedo.a < TILE_ALPHA_CUTOFF)
        discard;

    vec3 normal = normalize(vNormal);

    if (dot(normal, u_cameraPosition - vPosition) < 0.0)
        normal = -normal;

    FragColor = vec4(albedo.rgb * resolveViewerLight(mat3(u_view) * normal, 1.0), albedo.a);
}
