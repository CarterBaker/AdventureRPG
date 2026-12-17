#version 330 core

/*
 * One tile of the World Map on a globe world, drawn as a ray-cast quad: each pixel's ray is struck against the
 * globe, turned into the block cube's frame, and kept only where it lands on this tile's face and within its square
 * of that face, read there by the equal-angle mapping the tile pyramid is cut by. The map's overlays are read at
 * the same place in their side-by-side face images, and the globe is shaded toward its limb so its roundness reads.
 */

#include "includes/Angles.glsl"
#include "editor/includes/GlobeFace.glsl"
#include "editor/includes/GlobeView.glsl"
#include "editor/includes/WorldMapOverlay.glsl"

in vec2 vQuadUV;

uniform sampler2D u_tileTexture;
uniform vec4      u_viewRect;
uniform vec4      u_uvRect;
uniform float     u_face;
uniform vec4      u_faceRect;

uniform vec3 u_cubeAxisX;
uniform vec3 u_cubeAxisY;
uniform vec3 u_cubeAxisZ;

uniform float u_shadeFloor;

out vec4 FragColor;

vec2 toImage(int face, vec2 share, sampler2D overlay) {
    float inset = 0.5 / float(textureSize(overlay, 0).x);
    float left  = float(face) / GLOBE_FACE_COUNT;
    float right = left + 1.0 / GLOBE_FACE_COUNT;

    return vec2(clamp(left + share.x / GLOBE_FACE_COUNT, left + inset, right - inset), share.y);
}

vec2 toEdgeImage(int face, vec2 share, sampler2D overlay) {
    vec2  size       = vec2(textureSize(overlay, 0));
    float faceTexels = size.x / GLOBE_FACE_COUNT;
    vec2  texel      = share * (vec2(faceTexels, size.y) - 1.0) + 0.5;
    return vec2((float(face) * faceTexels + texel.x) / size.x, texel.y / size.y);
}

void main() {
    vec2  ndc   = mix(u_viewRect.xy, u_viewRect.zw, vQuadUV);
    vec3  ray   = resolveGlobeRay(ndc);
    vec3  point;

    if (!strikeGlobe(ray, point))
        discard;

    vec3 cube  = vec3(dot(point, u_cubeAxisX), dot(point, u_cubeAxisY), dot(point, u_cubeAxisZ));
    int  face  = locateGlobeFace(cube);

    if (float(face) != u_face)
        discard;

    float major = dot(cube, GLOBE_FACE_NORMAL[face]);
    vec2  plane = vec2(dot(cube, GLOBE_FACE_S[face]), dot(cube, GLOBE_FACE_T[face])) / major;
    vec2  share = (atan(plane) / QUARTER_PI + 1.0) * 0.5;

    if (share.x < u_faceRect.x || share.y < u_faceRect.y || share.x >= u_faceRect.z || share.y >= u_faceRect.w)
        discard;

    vec2 local = (share - u_faceRect.xy) / (u_faceRect.zw - u_faceRect.xy);
    vec3 color = texture(u_tileTexture, mix(u_uvRect.xy, u_uvRect.zw, local)).rgb;

    color = applyWorldMapOverlays(color,
        toImage(face, share, u_weatherTexture), toEdgeImage(face, share, u_daylightTexture));

    FragColor = vec4(color * mix(u_shadeFloor, 1.0, max(dot(point, -ray), 0.0)), 1.0);
}
