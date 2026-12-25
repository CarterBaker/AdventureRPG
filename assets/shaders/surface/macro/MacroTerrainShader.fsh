#version 330 core

/*
 * Fragment stage of macro terrain, the painted far ground and the tree stand-ins drawn over it. A fragment the
 * chunk grid or the trees already draw is discarded; the rest take their normal from the screen derivatives of
 * their position, turned toward the viewer, are painted by MacroPaint and written to the geometry buffer as painted
 * ground under the snow lying there, with the cloud shadow over them as their sun visibility.
 */

in vec3 vLocalPos;
in vec2 vTilePos;
in vec3 vTopColor;
in vec3 vSideColor;
flat in int vCoverChunk;

#include "includes/CameraData.glsl"
#include "includes/SunLightData.glsl"
#include "includes/MacroCoverageUtility.glsl"
#include "surface/includes/CloudShadow.glsl"
#include "surface/includes/MacroPaint.glsl"
#include "includes/SnowDust.glsl"
#include "trees/includes/TreeFade.glsl"
#include "includes/GBufferSurface.glsl"
#include "includes/GBufferNormal.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

const float MACRO_SPECULAR           = 0.0;
const float MACRO_AO                 = 1.0;

void main() {
    bool standIn = vCoverChunk >= 0;

    if (isTreeFaded())
        discard;

    if (standIn ? isTreesDrawnByGrid(vCoverChunk) : isDrawnByChunkGrid(vTilePos))
        discard;

    vec3 normal = normalize(cross(dFdx(vLocalPos), dFdy(vLocalPos)));
    bool facesAway = standIn
        ? dot(normal, u_inverseView[3].xyz - vLocalPos) < 0.0
        : normal.y < 0.0;

    if (facesAway)
        normal = -normal;

    vec3 albedo = paintMacroGround(vTopColor, vSideColor, normal, anchorMacroPaint(vLocalPos), !standIn);

    gAlbedo   = vec4(dustWithSnow(albedo, vLocalPos, normal), 1.0);
    gNormal   = vec4(encodeSmoothNormal(normalize(mat3(u_view) * normal)), 1.0);
    gMaterial = vec4(resolveCloudSunVisibility(vLocalPos), MACRO_SPECULAR, MACRO_AO, 1.0);
    gSurface  = GBUFFER_SURFACE_PAINTED;
}
