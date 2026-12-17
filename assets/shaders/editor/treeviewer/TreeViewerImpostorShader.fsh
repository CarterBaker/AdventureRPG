#version 400 core

/*
 * The Tree Viewer's impostor, read from the baked albedo and normal atlases by its three nearest frames, cut where
 * the bake left no tree, and lit by the editor viewers' light from the baked normal turned into view space.
 */

in vec2       vQuad;
flat in vec2  vFrameA;
flat in vec2  vFrameB;
flat in vec2  vFrameC;
flat in vec3  vWeights;
flat in float vLayer;

#include "trees/includes/TreeImpostor.glsl"
#include "editor/includes/ViewerLight.glsl"

out vec4 FragColor;

void main() {
    vec4 albedo = sampleTreeImpostor(u_impostorAlbedo, vQuad, vFrameA, vFrameB, vFrameC, vWeights, vLayer);

    if (albedo.a < ENGINE_TREE_IMPOSTOR_CUTOFF)
        discard;

    vec3 normal = sampleTreeImpostor(u_impostorNormal, vQuad, vFrameA, vFrameB, vFrameC, vWeights, vLayer).xyz;

    FragColor = vec4(albedo.rgb * resolveViewerLight(mat3(u_view) * (normal * 2.0 - 1.0), 1.0), 1.0);
}
