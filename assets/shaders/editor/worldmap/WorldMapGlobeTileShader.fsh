#version 330 core

/*
 * One tile of the World Map on a globe world, drawn as a ray-cast quad: each pixel's ray is struck against the
 * globe, turned into the block cube's frame, and kept only where it lands on this tile's face and within its square
 * of that face, read there by the equal-angle mapping the tile pyramid is cut by. The weather is read at the same
 * place in its side-by-side face images, and so is who holds the land, its clouds about the globe as the flow has
 * turned them, the night falls where the planet's own sun stands low, and the globe is shaded toward its limb so its
 * roundness reads.
 */

#include "includes/Angles.glsl"
#include "includes/GlobeFace.glsl"
#include "editor/includes/GlobeView.glsl"
#include "editor/includes/WorldMapOverlay.glsl"
#include "editor/includes/WorldMapKingdom.glsl"

in vec2 vQuadUV;

uniform sampler2D u_tileTexture;
uniform vec4      u_viewRect;
uniform vec4      u_uvRect;
uniform float     u_face;
uniform vec4      u_faceRect;

uniform vec3 u_cubeAxisX;
uniform vec3 u_cubeAxisY;
uniform vec3 u_cubeAxisZ;

uniform vec2  u_weatherTurn;
uniform vec3  u_sunDirection;
uniform float u_shadeFloor;

out vec4 FragColor;

const float NIGHT_DARK  = ENGINE_MAP_NIGHT_ELEVATION_DARK;
const float NIGHT_LIGHT = ENGINE_MAP_NIGHT_ELEVATION_LIGHT;
const float POLE_GUARD  = 0.0001;

vec3 turnWithWeather(vec3 direction) {
    return vec3(direction.x * u_weatherTurn.x - direction.z * u_weatherTurn.y, direction.y,
        direction.x * u_weatherTurn.y + direction.z * u_weatherTurn.x);
}

vec3 lightFromNorthWest(vec3 point) {
    vec3 east  = normalize(vec3(point.z, 0.0, POLE_GUARD - point.x));
    vec3 north = cross(point, east);
    return normalize(north - east);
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

    if (u_showKingdoms > 0.5)
        color = applyWorldMapKingdoms(color, share, face);

    if (u_showWeather > 0.5) {
        vec3 turned = turnWithWeather(point);
        vec3 facing = turned * turned * turned * turned;
        color = applyWorldMapWeather(color, share, face, turned, facing / (facing.x + facing.y + facing.z),
            turnWithWeather(lightFromNorthWest(point)));
    }

    if (u_showDayNight > 0.5)
        color = applyWorldMapNight(color, 1.0 - smoothstep(NIGHT_DARK, NIGHT_LIGHT, dot(point, u_sunDirection)));

    FragColor = vec4(color * mix(u_shadeFloor, 1.0, max(dot(point, -ray), 0.0)), 1.0);
}
