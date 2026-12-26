/*
 * The pictures of every planet of the star system in one texture, a row to a planet or a moon with its six faces side
 * by side, read at a direction from the planet's centre on its own ground, so the sky and the star map show the same
 * planets.
 */

#include "includes/GlobeFace.glsl"

uniform sampler2D u_spaceGlobes;

vec3 readPlanetGlobe(vec3 groundDir, float row) {
    int   face  = locateGlobeFace(groundDir);
    float inset = 0.5 / float(ENGINE_WORLD_MAP_PAGE_TEXELS);
    float rows  = float(textureSize(u_spaceGlobes, 0).y / ENGINE_WORLD_MAP_PAGE_TEXELS);
    vec2  texel = clamp(locateGlobeTexel(groundDir, face), inset, 1.0 - inset);
    vec2  uv    = vec2((float(face) + texel.x) / GLOBE_FACE_COUNT, (row + texel.y) / rows);

    return textureLod(u_spaceGlobes, uv, 0.0).rgb;
}
