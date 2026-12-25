#version 400 core

/*
 * Fragment stage of the distant sea plane, drawn only over open sea that the chunk grid does not already draw, and
 * shaded by the same water shading as the voxel sea without flow or fall.
 */

in vec3  vWorldPos;
flat in vec3 vFaceNormal;
in float vTidal;
in vec4  vOceanState;

out vec4 FragColor;

#include "includes/MacroWaterData.glsl"
#include "liquid/includes/WaterShading.glsl"
#include "includes/SpaceFade.glsl"

void main() {
    if (!isMacroWaterOpen(vWorldPos.xz) || isDrawnByChunkGridAround(vWorldPos.xz))
        discard;

    WaterSurface surface;

    WaterFragment fragment = WaterFragment(vWorldPos, vFaceNormal, vTidal, vOceanState, 0.0, 0.0);

    if (!resolveWaterSurface(fragment, gl_FragCoord.xyz, surface))
        discard;

    vec3 foamEdges = max(fwidth(surface.foamValues), vec3(WATER_FOAM_EDGE_MIN));

    FragColor = vec4(shadeWaterSurface(surface, foamEdges), 1.0 - resolveSpaceFade(surface.surfaceDistance));
}
