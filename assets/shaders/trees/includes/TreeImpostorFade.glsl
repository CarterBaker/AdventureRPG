/*
 * An impostor instance rises in or falls away through the trees' dither over TREE_IMPOSTOR_FADE_SECONDS from the
 * time it names on the shaders' clock (TimeData's u_time).
 */

#include "includes/TimeData.glsl"
#include "includes/OrderedDither.glsl"

bool isTreeImpostorFaded(float start, float direction) {
    float share = clamp((u_time - start) / ENGINE_TREE_IMPOSTOR_FADE_SECONDS, 0.0, 1.0);
    float shown = direction > 0.0 ? share : 1.0 - share;

    return resolveDitherThreshold() >= shown;
}
