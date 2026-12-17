/*
 * How far the depth of field may blur, as a share of the target's height, so the blur looks the same at every
 * resolution.
 */

#include "includes/PostProcessData.glsl"

const float DOF_RADIUS_MIN_FRACTION = 0.004;
const float DOF_RADIUS_MAX_FRACTION = 0.028;

float resolveDofRadius(float targetHeight) {
    return mix(DOF_RADIUS_MIN_FRACTION, DOF_RADIUS_MAX_FRACTION, u_dofBlur) * targetHeight;
}
