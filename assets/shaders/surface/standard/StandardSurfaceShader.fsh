#version 420 core

/*
 * Fragment stage of the standard surface, writing the geometry buffer. Every fragment takes the flat tier first;
 * within the detail radius a grown covering, else the block's content, else the block's own material maps are
 * blended in by the detail strength, and beyond it coverings and content are approximated from their baked averages
 * without a texture read. Ground buried in snow takes none of it: the snow hides it, and where a trail is pressed
 * into the snow the fragment is moved down to what the eye really meets there, its depth with it. The cloud shadow
 * over the fragment goes out as its sun visibility.
 */

in vec3       vLocalPos;
in vec3       vUVLocalPos;
in vec3       vNormal;
flat in float vTile;
flat in float vOrient;
in vec3       vColor;
flat in float vCoverage;
flat in float vContent;
in float      vSnowDepth;
in float      vSnowPlace;
flat in float vSnowGround;
flat in vec4  vSnowEdge;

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
#include "surface/includes/SnowSurface.glsl"
#include "includes/WorldCurvature.glsl"
#include "includes/GBufferSurface.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;
layout(depth_greater) out float gl_FragDepth;

const float SNOW_BURIED_COVER = 0.999;

bool shadeGround(vec3 offset, out vec3 albedo, out vec3 normalView, out float specular, out float ao) {
    vec3 readPos = vUVLocalPos + vec3(offset.x, 0.0, offset.z);

    if (vSnowEdge.w > 0.5 && vSnowDepth > 0.0)
        readPos.y = min(vLocalPos.y, vSnowGround);

    FaceUV   face    = resolveFaceUV(readPos, vUVLocalPos, vNormal, vOrient);
    FaceUV   topFace = resolveNaturalFaceUV(readPos, vUVLocalPos, vNormal, FACE_UP);
    TileRead tile    = resolveTileReadGrad(int(vTile + 0.5), face.dx, face.dy);
    float    detail  = getDetailStrength(vLocalPos);

    if (!shadeSurfaceFlat(tile, face, vNormal, u_view, albedo, normalView, specular, ao))
        return false;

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

    return true;
}

void main() {
    vec3        fromCamera   = vLocalPos - u_cameraPosition;
    float       viewDistance = length(fromCamera);
    SnowSurface snow         = resolveSnowSurface(
        vLocalPos, vNormal, fromCamera / viewDistance,
        vSnowDepth, vSnowPlace, vSnowGround, vSnowEdge, viewDistance);

    if (snow.dropped)
        discard;

    vec3  albedo     = snow.albedo;
    vec3  normalView = normalize(mat3(u_view) * snow.normal);
    float specular   = SNOW_SPECULAR;
    float ao         = snow.ao;

    if (snow.cover < SNOW_BURIED_COVER) {
        vec3  groundAlbedo;
        vec3  groundNormalView;
        float groundSpecular;
        float groundAO;

        if (!shadeGround(snow.offset, groundAlbedo, groundNormalView, groundSpecular, groundAO))
            discard;

        albedo     = mix(groundAlbedo, albedo, snow.cover);
        normalView = normalize(mix(groundNormalView, normalView, snow.cover));
        specular   = mix(groundSpecular, specular, snow.cover);
        ao         = mix(groundAO, ao, snow.cover);
    }

    float sunVisibility = resolveCloudSunVisibility(vLocalPos);

    gAlbedo   = vec4(albedo, 1.0);
    gNormal   = vec4(normalView, 1.0);
    gMaterial = vec4(sunVisibility, specular, ao, 1.0);
    gSurface  = GBUFFER_SURFACE_NONE;

    gl_FragDepth = gl_FragCoord.z;

    if (snow.offset != vec3(0.0)) {
        vec4 clip = u_viewProjection * vec4(curveToHorizon(vLocalPos + snow.offset), 1.0);

        gl_FragDepth = max(gl_FragCoord.z, clip.z / clip.w * 0.5 + 0.5);
    }
}
