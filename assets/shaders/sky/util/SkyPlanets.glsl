/*
 * Every planet of the star system as it stands from here, the farthest first. One too far to show a disc is a steady
 * bright point the color of its ground. Nearer, it is a globe: the view ray is carried to its ball, the point struck
 * is turned onto its ground and its picture read there, lit by the sun from the side it truly lies on, with its air
 * thickening to a bright rim at its edge and glowing a little past it, the glow thinning overhead for a camera
 * within it. The planet the camera stands on is drawn the same way, coming through as the ground below gives way to it
 * on the climb, so leaving its sky and coming back down into it show no seam; near it the finer square of ground
 * painted under the ship lies over its picture. Rings are laid with the planet they circle.
 */

#include "includes/SkyColorData.glsl"
#include "includes/SpaceData.glsl"
#include "includes/GlobeFace.glsl"
#include "sky/util/SkyBodies.glsl"
#include "sky/util/SkyStars.glsl"
#include "sky/util/SkyRing.glsl"

uniform sampler2D u_spaceGlobes;
uniform sampler2D u_spaceGround;

const float SKY_PLANET_NO_HIT          = 1.0e30;
const float SKY_PLANET_POINT_PIXELS    = 1.6;
const float SKY_PLANET_POINT_RADIUS    = 0.0026;
const float SKY_PLANET_POINT_GLOW      = 0.35;
const float SKY_PLANET_POINT_WHITENESS = 0.45;
const float SKY_PLANET_POINT_REACH     = 4.0;
const float SKY_PLANET_NIGHT_LIGHT     = 0.025;
const float SKY_PLANET_TERMINATOR_LOW  = -0.10;
const float SKY_PLANET_TERMINATOR_HIGH = 0.35;
const float SKY_PLANET_RIM_POWER       = 3.0;
const float SKY_PLANET_RIM_SHARE       = 0.85;
const float SKY_PLANET_HALO_WIDTH      = 0.018;
const float SKY_PLANET_HALO_REACH      = 6.0;
const float SKY_PLANET_HALO_SHARE      = 0.75;
const float SKY_PLANET_HALO_TURN       = 0.3;
const float SKY_PLANET_GROUND_EDGE     = 0.12;
const float SKY_PLANET_SKY_COVER       = 0.92;

vec3 readPlanetGlobe(vec3 groundDir, float row) {
    int   face  = locateGlobeFace(groundDir);
    float inset = 0.5 / float(ENGINE_WORLD_MAP_PAGE_TEXELS);
    vec2  texel = clamp(locateGlobeTexel(groundDir, face), inset, 1.0 - inset);
    vec2  uv    = vec2((float(face) + texel.x) / GLOBE_FACE_COUNT, (row + texel.y) / float(ENGINE_SPACE_MAX_BODIES));

    return textureLod(u_spaceGlobes, uv, 0.0).rgb;
}

vec3 resolvePlanetGround(vec3 normal, int slot) {
    int  row       = slot * 3;
    vec3 groundDir = normalize(vec3(
        dot(u_spaceTurns[row].xyz, normal),
        dot(u_spaceTurns[row + 1].xyz, normal),
        dot(u_spaceTurns[row + 2].xyz, normal)));
    vec3 ground    = readPlanetGlobe(groundDir, u_spacePlaces[slot].w);

    if (int(u_groundCenter.w) != slot || dot(groundDir, u_groundCenter.xyz) <= 0.0)
        return ground;

    vec2  place = vec2(dot(groundDir, u_groundAxisS.xyz) * u_groundAxisS.w,
        dot(groundDir, u_groundAxisT.xyz) * u_groundAxisT.w);
    float edge  = 1.0 - max(abs(place.x), abs(place.y));

    return mix(ground, textureLod(u_spaceGround, 0.5 + 0.5 * place, 0.0).rgb,
        smoothstep(0.0, SKY_PLANET_GROUND_EDGE, edge));
}

vec3 drawPlanetPoint(vec3 color, vec3 dir, int slot, vec3 toward, float pixelAngle, float visibility) {
    float radius = max(SKY_PLANET_POINT_RADIUS * u_spaceSuns[slot].w, pixelAngle * SKY_PLANET_POINT_PIXELS);
    float apart  = length(dir - toward) / radius;

    if (apart > SKY_PLANET_POINT_REACH)
        return color;

    vec3  tint  = mix(resolvePlanetGround(-toward, slot), vec3(1.0), SKY_PLANET_POINT_WHITENESS);
    float point = 1.0 - smoothstep(0.55, 1.0, apart);

    return mix(color, tint, point * visibility)
        + tint * exp(-apart * apart) * SKY_PLANET_POINT_GLOW * u_spaceSuns[slot].w * visibility;
}

float resolvePlanetLight(vec3 normal, vec3 sunDir) {
    return mix(SKY_PLANET_NIGHT_LIGHT, 1.0,
        smoothstep(SKY_PLANET_TERMINATOR_LOW, SKY_PLANET_TERMINATOR_HIGH, dot(normal, sunDir)));
}

vec3 drawPlanet(vec3 color, vec3 sky, vec3 dir, int slot, float pixelAngle, float visibility) {
    vec3  place  = u_spacePlaces[slot].xyz;
    float reach  = length(place);
    vec3  toward = place / reach;
    float pixel  = pixelAngle * reach;
    bool  home   = slot == int(u_spaceView.y);
    float shown  = home ? u_skySpace.x : visibility;
    bool  ringed = slot == int(u_ringPlace.w);

    if (pixel > 1.0)
        return drawPlanetPoint(color, dir, slot, toward, pixelAngle, visibility);

    float along = dot(dir, place);
    float apart = length(place - dir * along);
    float hit   = SKY_PLANET_NO_HIT;
    vec3  sun   = u_spaceSuns[slot].xyz;
    vec4  air   = u_spaceAirs[slot];

    if (along > 0.0 && apart < 1.0 + pixel) {
        vec3  normal = normalize(dir * (along - sqrt(max(1.0 - apart * apart, 0.0))) - place);
        float light  = resolvePlanetLight(normal, sun);
        float rim    = pow(clamp(1.0 + dot(normal, dir), 0.0, 1.0), SKY_PLANET_RIM_POWER) * air.w
            * SKY_PLANET_RIM_SHARE;
        vec3  ground = mix(resolvePlanetGround(normal, slot), air.rgb, rim) * light;

        if (home)
            ground = mix(ground, sky, clamp(u_skyAtmosphere.w, 0.0, 1.0) * SKY_PLANET_SKY_COVER);

        color = mix(color, ground, (1.0 - smoothstep(1.0 - pixel, 1.0, apart)) * shown);
        hit   = apart < 1.0 ? along - sqrt(1.0 - apart * apart) : hit;
    }

    if (along > -SKY_PLANET_HALO_TURN && (along <= 0.0 || apart >= 1.0)
        && apart < 1.0 + SKY_PLANET_HALO_WIDTH * SKY_PLANET_HALO_REACH) {
        vec3  limb = normalize(dir * along - place);
        float halo = exp(-(apart - 1.0) / SKY_PLANET_HALO_WIDTH) * air.w * SKY_PLANET_HALO_SHARE
            * smoothstep(-SKY_PLANET_HALO_TURN, SKY_PLANET_HALO_TURN, along);

        color += air.rgb * halo * resolvePlanetLight(limb, sun) * shown;
    }

    return ringed ? drawRings(color, sky, dir, home && u_skySpace.x <= 0.0 ? SKY_PLANET_NO_HIT : hit) : color;
}

vec3 drawPlanets(vec3 color, vec3 sky, vec3 dir, float pixelAngle) {
    float visibility = resolveStarVisibility(dir);

    for (int slot = 0; slot < int(u_spaceView.x); slot++)
        color = drawPlanet(color, sky, dir, slot, pixelAngle, visibility);

    return color;
}
