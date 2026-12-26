#version 330 core

/*
 * The World Map zoomed out to the star system, as StarMapSystem places it in view units about the middle of the view:
 * the fixed stars, the path of every planet on the plane they circle in with the middle one's brighter, the star with
 * its glow, and each planet as a ball of its own ground, turned to the hour and lit from the star, its rings one band
 * around its equator. A moon with a ground of its own is one more ball, with no path.
 */

#include "includes/SpaceGlobes.glsl"
#include "editor/includes/GlobeView.glsl"
#include "editor/includes/StarBackdrop.glsl"

in vec2 vQuadUV;

uniform float u_showStars;
uniform float u_showSun;
uniform vec3  u_starColor;
uniform vec4  u_starBody;

uniform int  u_bodyCount;
uniform int  u_middleBody;
uniform vec4 u_bodies[ENGINE_SPACE_MAX_BODIES];
uniform vec4 u_bodyTurns[ENGINE_SPACE_TURN_ROWS];
uniform vec4 u_bodyPaths[ENGINE_SPACE_MAX_BODIES];
uniform vec4 u_bodyRingSpans[ENGINE_SPACE_MAX_BODIES];
uniform vec4 u_bodyRingColors[ENGINE_SPACE_MAX_BODIES];

uniform vec4  u_pathColor;
uniform vec4  u_middlePathColor;
uniform float u_starGlow;
uniform float u_starGlowSpread;
uniform float u_nightLight;

out vec4 FragColor;

const float NO_HIT         = 1e30;
const float PATH_CORE      = 0.6;
const float PATH_EDGE      = 1.5;
const float LEAST_SLOPE    = 1e-5;
const float LIGHT_LOW      = -0.10;
const float LIGHT_HIGH     = 0.35;
const float STAR_WHITENESS = 0.7;
const float RING_EDGE      = 0.05;

vec3 drawPaths(vec3 color, vec3 ray) {
    float slope  = abs(ray.y) < LEAST_SLOPE ? LEAST_SLOPE : ray.y;
    float reach  = (u_starBody.y - u_globeCamera.y) / slope;
    vec2  place  = u_globeCamera.xz + ray.xz * reach - u_starBody.xz;
    float radius = length(place);
    vec2  toward = place / max(radius, LEAST_SLOPE);

    for (int i = 0; i < u_bodyCount; i++) {
        float apart = radius - u_bodyPaths[i].z / (1.0 + dot(u_bodyPaths[i].xy, toward));
        float line  = 1.0 - smoothstep(PATH_CORE, PATH_EDGE, abs(apart) / max(fwidth(apart), 1e-12));
        vec4  tint  = i == u_middleBody ? u_middlePathColor : u_pathColor;

        color = reach > 0.0 && u_bodyPaths[i].z > 0.0 ? mix(color, tint.rgb, line * tint.a) : color;
    }

    return color;
}

vec3 drawStar(vec3 color, vec3 ray, inout float nearest) {
    vec3  offset = u_starBody.xyz - u_globeCamera;
    float along  = dot(offset, ray);

    if (along <= 0.0)
        return color;

    float apart = length(offset - ray * along) / u_starBody.w;
    float pixel = u_pixelAngle * along / u_starBody.w;
    float disc  = 1.0 - smoothstep(1.0 - pixel, 1.0, apart);

    if (apart < 1.0)
        nearest = along;

    color += u_starColor * u_starGlow * exp(-max(apart - 1.0, 0.0) / u_starGlowSpread);

    return mix(color, mix(u_starColor, vec3(1.0), STAR_WHITENESS), disc);
}

vec3 readGround(vec3 normal, int body) {
    int row = body * 3;

    return readPlanetGlobe(normalize(vec3(
        dot(u_bodyTurns[row].xyz, normal),
        dot(u_bodyTurns[row + 1].xyz, normal),
        dot(u_bodyTurns[row + 2].xyz, normal))), float(body));
}

float resolveLight(vec3 normal, vec3 toStar) {
    return mix(u_nightLight, 1.0, smoothstep(LIGHT_LOW, LIGHT_HIGH, dot(normal, toStar)));
}

vec3 drawRing(vec3 color, vec3 ray, int body, float limit) {
    vec3  pole  = u_bodyTurns[body * 3 + 1].xyz;
    float slope = dot(ray, pole);
    vec3  span  = u_bodyRingSpans[body].xyz;

    if (span.z <= 0.0 || abs(slope) < LEAST_SLOPE)
        return color;

    vec3  offset = u_globeCamera - u_bodies[body].xyz;
    float reach  = -dot(offset, pole) / slope;

    if (reach <= 0.0 || reach >= limit)
        return color;

    float radius = length(offset + ray * reach) / u_bodies[body].w;
    float cover  = smoothstep(span.x - RING_EDGE, span.x + RING_EDGE, radius)
        * (1.0 - smoothstep(span.y - RING_EDGE, span.y + RING_EDGE, radius)) * span.z;

    return mix(color, u_bodyRingColors[body].rgb, cover);
}

vec3 drawBody(vec3 color, vec3 ray, int body, inout float nearest) {
    vec3  offset = u_bodies[body].xyz - u_globeCamera;
    float radius = u_bodies[body].w;
    float along  = dot(offset, ray);

    if (along <= 0.0)
        return color;

    float apart = length(offset - ray * along) / radius;
    float limit = nearest;

    if (apart < 1.0) {
        float depth = along - sqrt(1.0 - apart * apart) * radius;

        if (depth < nearest) {
            float pixel  = u_pixelAngle * along / radius;
            vec3  normal = (ray * depth - offset) / radius;
            vec3  ground = readGround(normal, body)
                * resolveLight(normal, normalize(u_starBody.xyz - u_bodies[body].xyz));

            color   = mix(color, ground, 1.0 - smoothstep(1.0 - pixel, 1.0, apart));
            nearest = depth;
            limit   = depth;
        }
    }

    return drawRing(color, ray, body, limit);
}

void main() {
    vec3  ray     = resolveGlobeRay(vQuadUV * 2.0 - 1.0);
    vec3  color   = u_showStars > 0.5 ? drawStarBackdrop(vec3(ray.x, -ray.z, ray.y)) : vec3(0.0);
    float nearest = NO_HIT;

    color = drawPaths(color, ray);

    if (u_showSun > 0.5)
        color = drawStar(color, ray, nearest);

    for (int i = 0; i < u_bodyCount; i++)
        color = drawBody(color, ray, i, nearest);

    FragColor = vec4(color, 1.0);
}
