#version 400 core

/*
 * Fragment stage of the standard surface, writing the geometry buffer. Every fragment takes the flat tier first;
 * within the detail radius a grown covering, else the block's content, else the block's own material maps are
 * blended in by the detail strength, and beyond it coverings and content are approximated from their baked averages
 * without a texture read. The cloud shadow over the fragment goes out as its sun visibility.
 */

in vec3       vLocalPos;
in vec3       vUVLocalPos;
in vec3       vNormal;
flat in float vTile;
flat in float vOrient;
in vec3       vColor;
flat in float vCoverage;
flat in float vContent;

#include "includes/CameraData.glsl"
#include "includes/SettingsData.glsl"
#include "includes/SunLightData.glsl"
#include "includes/TileTextures.glsl"
#include "includes/BlockOrientationMapData.glsl"
#include "surface/includes/FaceGradient.glsl"
#include "surface/includes/Normal.glsl"
#include "surface/includes/SurfaceTessellationTier.glsl"
#include "surface/includes/SurfaceTierFull.glsl"
#include "surface/includes/SurfaceTierFlat.glsl"
#include "surface/includes/CloudShadow.glsl"
#include "surface/includes/Coverage.glsl"
#include "surface/includes/Content.glsl"
#include "includes/GBufferSurface.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    FaceUV   face    = resolveFaceUV(vUVLocalPos, vNormal, vOrient);
    FaceUV   topFace = resolveNaturalFaceUV(vUVLocalPos, vNormal, FACE_UP);
    TileRead tile    = resolveTileReadGrad(int(vTile + 0.5), face.dx, face.dy);
    float    detail  = getDetailStrength(vLocalPos);

    vec3  albedo;
    vec3  normalView;
    float specular;
    float ao;

    if (!shadeSurfaceFlat(tile, face, vNormal, u_view, albedo, normalView, specular, ao))
        discard;

    vec3 farAlbedo = detail < 1.0
        ? approximateCoverage(approximateContent(albedo, vContent), vCoverage, vColor)
        : albedo;

    if (detail > 0.0) {
        vec3  nearAlbedo;
        vec3  nearNormalView;
        float nearSpecular;
        float nearAO;

        bool covered = sampleCoverageDetail(
            face, topFace, vCoverage, vColor, vNormal, u_view,
            nearAlbedo, nearNormalView, nearSpecular, nearAO);

        bool contained = !covered && sampleContentDetail(
            face, vContent, vNormal, u_view,
            nearAlbedo, nearNormalView, nearSpecular, nearAO);

        if (!covered && !contained) {
            nearAlbedo = albedo;
            sampleSurfaceDetail(tile, face, vNormal, u_view, nearNormalView, nearSpecular, nearAO);
        }

        albedo     = mix(farAlbedo, nearAlbedo, detail);
        normalView = normalize(mix(normalView, nearNormalView, detail));
        specular   = mix(specular, nearSpecular, detail);
        ao         = mix(ao, nearAO, detail);
    }
    else {
        albedo = farAlbedo;
    }

    float sunVisibility = resolveCloudSunVisibility(vLocalPos);

    gAlbedo   = vec4(albedo, 1.0);
    gNormal   = vec4(normalView, 1.0);
    gMaterial = vec4(sunVisibility, specular, ao, 1.0);
    gSurface  = GBUFFER_SURFACE_NONE;
}
