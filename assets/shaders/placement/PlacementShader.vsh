#version 330 core
layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in float aTile;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"

// Carries the preview's one-block cube, a frame or an item's ghost, to where it stands relative to the viewer.
uniform mat4 u_model;

out vec3 vViewPosition;

void main() {
    vec4 worldPosition = u_model * vec4(aPos, 1.0);

    vViewPosition = (u_view * worldPosition).xyz;
    gl_Position   = u_viewProjection * vec4(curveToHorizon(worldPosition.xyz), worldPosition.w);
}
