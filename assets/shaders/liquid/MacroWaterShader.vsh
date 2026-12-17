#version 400 core

/*
 * Vertex stage of the distant sea plane: a flat grid at the sea's surface carrying the sea state of its place, so
 * far water reads as calm or rough as the near sea, curved toward the horizon and projected.
 */

layout (location = 0) in vec2 aPos;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"
#include "liquid/includes/OceanSurface.glsl"

out vec3  vWorldPos;
flat out vec3 vFaceNormal;
out float vTidal;
out vec4  vOceanState;

void main() {
    vec3       worldPos = vec3(aPos.x, u_oceanSurface.x, aPos.y);
    OceanState state    = resolveOceanState(worldPos.xz);

    vWorldPos   = worldPos;
    vFaceNormal = vec3(0.0, 1.0, 0.0);
    vTidal      = 1.0;
    vOceanState = vec4(state.seaState, state.chop, state.swell, 0.0);

    gl_Position = u_viewProjection * vec4(curveToHorizon(worldPos), 1.0);
}
