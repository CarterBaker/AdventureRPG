#version 330 core

/*
 * The Material Viewer's shape, a sphere, cube, cylinder or plane, carrying its view-space normal and place and its
 * UV on to the material.
 */

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUV;

#include "includes/CameraData.glsl"

out vec3 vNormalView;
out vec3 vViewPosition;
out vec2 vUV;

void main() {
    vNormalView   = normalize(mat3(u_view) * aNormal);
    vViewPosition = (u_view * vec4(aPos, 1.0)).xyz;
    vUV           = aUV;
    gl_Position   = u_viewProjection * vec4(aPos, 1.0);
}
