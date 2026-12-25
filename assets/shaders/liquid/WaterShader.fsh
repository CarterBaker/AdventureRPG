#version 400 core

/*
 * Fragment stage of voxel water: each fragment is resolved against the scene depth and any dry hull, then shaded by
 * the shared water shading with its flow and fall, its foam lines sharpened by their screen gradients.
 */

in vec3  vWorldPos;
flat in vec3 vFaceNormal;
in float vTidal;
flat in float vFlow;
flat in float vFall;
in vec4  vOceanState;

out vec4 FragColor;

#include "liquid/includes/WaterShading.glsl"
#include "includes/SpaceFade.glsl"

void main() {
    WaterSurface surface;

    WaterFragment fragment = WaterFragment(vWorldPos, vFaceNormal, vTidal, vOceanState, vFlow, vFall);

    if (!resolveWaterSurface(fragment, gl_FragCoord.xyz, surface))
        discard;

    vec3 foamEdges = max(fwidth(surface.foamValues), vec3(WATER_FOAM_EDGE_MIN));

    FragColor = vec4(shadeWaterSurface(surface, foamEdges), 1.0 - resolveSpaceFade(surface.surfaceDistance));
}
