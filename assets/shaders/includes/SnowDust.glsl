/*
 * Snow seen as a dusting rather than as ground of its own: on distant painted terrain, on bark, on leaves and on
 * tree stand-ins. It settles on whatever faces up, more as it lies deeper round about, and nothing is raised.
 */

#include "includes/SnowPack.glsl"

const float SNOW_DUST_FULL_METERS = 0.12;
const float SNOW_DUST_EDGE_LOW    = 0.45;
const float SNOW_DUST_EDGE_HIGH   = 0.8;

vec3 dustWithSnow(vec3 albedo, vec3 position, vec3 normal) {
    if (u_snowWindow.z == 0 || normal.y <= SNOW_DUST_EDGE_LOW)
        return albedo;

    float share = clamp(resolveSnowDepth(position) / SNOW_DUST_FULL_METERS, 0.0, 1.0);

    return mix(albedo, u_snowSurface.rgb, share * smoothstep(SNOW_DUST_EDGE_LOW, SNOW_DUST_EDGE_HIGH, normal.y));
}
