#version 330 core

/*
 * The Ship Viewer's hull, drawn from its blocks: each face read from its block's tiles, cut away above the height
 * the user chooses so the decks below show, dithered at the edges of cut-out textures, and lit by the editor
 * viewers' light from the face's own normal.
 */

flat in int vTile;
in vec3 vModelPosition;
in vec3 vViewPosition;
flat in int vFace;

#include "items/includes/BlockAlbedo.glsl"
#include "editor/includes/ViewerLight.glsl"
#include "includes/OrderedDither.glsl"

uniform float u_cutawayHeight;

out vec4 FragColor;

void main() {
    if (vModelPosition.y > u_cutawayHeight)
        discard;

    vec4 albedo = sampleBlockAlbedo(vTile, vModelPosition, vFace);

    if (albedo.a < resolveDitherThreshold())
        discard;

    vec3 normalView = normalize(cross(dFdx(vViewPosition), dFdy(vViewPosition)));

    FragColor = vec4(albedo.rgb * resolveViewerLight(normalView, 1.0), 1.0);
}
