/*
 * Where a grid-relative position on a globe is drawn: lowered by the square of its level distance from the camera
 * times the horizon curvature, so land and sea fall away to a true horizon. Only where a vertex is drawn moves;
 * every shading position stays flat. A torus has no curvature.
 */

#include "includes/CameraData.glsl"
#include "includes/WorldShapeData.glsl"

vec3 curveToHorizon(vec3 position) {
    vec2 offset = position.xz - u_cameraPosition.xz;

    return vec3(position.x, position.y - dot(offset, offset) * u_horizonCurvature, position.z);
}
