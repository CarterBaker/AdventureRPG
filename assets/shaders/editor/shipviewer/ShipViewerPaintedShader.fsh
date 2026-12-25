#version 330 core

/*
 * The Ship Viewer's painted pieces, the meshes a ship's painted items carry: each read from its painted texture by
 * its UV, cut away above the user's height as the hull is, dithered at cut-out edges and lit by the editor viewers'
 * light.
 */

in vec2 vUV;
flat in int vTile;
in vec3 vModelPosition;
in vec3 vViewPosition;
in vec3 vNormalView;

#include "items/includes/PaintedAlbedo.glsl"
#include "items/includes/PaintedFacing.glsl"
#include "editor/includes/ViewerLight.glsl"
#include "includes/OrderedDither.glsl"

uniform float u_cutawayHeight;

out vec4 FragColor;

void main() {
    if (vModelPosition.y > u_cutawayHeight)
        discard;

    vec4 albedo = samplePaintedAlbedo(vTile, vUV);

    if (albedo.a < resolveDitherThreshold())
        discard;

    FragColor = vec4(albedo.rgb * resolveViewerLight(faceViewer(vNormalView, vViewPosition), 1.0), 1.0);
}
