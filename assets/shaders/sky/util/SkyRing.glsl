/*
 * The rings of whichever ringed planet stands largest: flat bands of ice round its equator, seen by carrying the view
 * ray to the plane of the equator. From the planet's own ground they cross the sky as an arch that narrows to a line
 * at the equator and sinks below the horizon near the poles; from space they circle the globe, in front of it on the
 * near side and hidden on the far. They go dark where they pass through the planet's shadow, and pale by day.
 */

#include "includes/SkyColorData.glsl"
#include "includes/SpaceData.glsl"
#include "sky/util/SkyBodies.glsl"
#include "includes/PlanetRing.glsl"

const float SKY_RING_MIN_SLOPE     = 1e-5;
const float SKY_RING_DAY_PALENESS  = 0.45;
const float SKY_RING_OVERCAST_FADE = 0.80;

float resolveRingReach(vec3 dir) {
    float slope = dot(dir, u_ringPole.xyz);

    return abs(slope) < SKY_RING_MIN_SLOPE ? -1.0 : dot(u_ringPlace.xyz, u_ringPole.xyz) / slope;
}

vec3 drawRings(vec3 color, vec3 sky, vec3 dir, float bodyReach) {
    float reach = resolveRingReach(dir);

    if (reach <= 0.0 || reach >= bodyReach)
        return color;

    vec3  point    = dir * reach - u_ringPlace.xyz;
    vec4  ring     = resolvePlanetRing(length(point), u_ringSpans, u_ringColors, int(u_spaceView.z));
    vec3  lit      = ring.rgb * resolvePlanetShade(point, u_spaceSuns[int(u_ringPlace.w)].xyz);

    lit = mix(lit, mix(sky, max(sky, lit), SKY_RING_DAY_PALENESS), resolveSkyDaylight());

    return mix(color, lit, ring.a * resolveSkyBodyHorizon(dir) * (1.0 - resolveSkyOvercast() * SKY_RING_OVERCAST_FADE));
}
