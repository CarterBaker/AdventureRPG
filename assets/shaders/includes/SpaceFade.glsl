/*
 * How far a surface at a distance has given way to the planet's globe the sky draws: not at all on the ground, and
 * wholly, beyond the ship the camera rides, once the climb out of the sky is done.
 */

#include "includes/SkyColorData.glsl"

const float SPACE_FADE_BAND = 0.5;

float resolveSpaceFade(float fragmentDistance) {
    return u_skySpace.x * smoothstep(
        u_skySpace.y * SPACE_FADE_BAND, u_skySpace.y * (1.0 + SPACE_FADE_BAND), fragmentDistance);
}
