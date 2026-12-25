#version 400 core

/*
 * Fragment stage of tree impostors: the three nearest baked frames are blended, a texel below the cutoff or still
 * fading in or out by the trees' dither is discarded, and the baked normal, turned back by the tree's turn, goes to
 * the geometry buffer, dusted with the snow lying about, with the cloud shadow over it.
 */

in vec3       vWorldPos;
in vec2       vQuad;
flat in vec2  vFrameA;
flat in vec2  vFrameB;
flat in vec2  vFrameC;
flat in vec3  vWeights;
flat in float vLayer;
flat in float vTurn;
flat in vec2  vFade;

#include "includes/CameraData.glsl"
#include "trees/includes/TreeShading.glsl"
#include "trees/includes/TreeImpostor.glsl"
#include "trees/includes/TreeImpostorFade.glsl"
#include "includes/SnowDust.glsl"
#include "includes/GBufferSurface.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    if (isTreeImpostorFaded(vFade.x, vFade.y))
        discard;

    vec4 albedo = sampleTreeImpostor(u_impostorAlbedo, vQuad, vFrameA, vFrameB, vFrameC, vWeights, vLayer);

    if (albedo.a < ENGINE_TREE_IMPOSTOR_CUTOFF)
        discard;

    vec3 baked  = sampleTreeImpostor(u_impostorNormal, vQuad, vFrameA, vFrameB, vFrameC, vWeights, vLayer).xyz;
    vec3 normal = turnTreeImpostor(baked * 2.0 - 1.0, vTurn);

    gAlbedo   = vec4(dustWithSnow(albedo.rgb, vWorldPos, normalize(normal)), 1.0);
    gNormal   = vec4(normalize(mat3(u_view) * normal), 1.0);
    gMaterial = vec4(resolveCloudSunVisibility(vWorldPos), TREE_IMPOSTOR_SPECULAR, 1.0, 1.0);
    gSurface  = GBUFFER_SURFACE_NONE;
}
