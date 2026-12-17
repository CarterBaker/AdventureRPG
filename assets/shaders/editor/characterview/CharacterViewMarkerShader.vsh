#version 330 core

/*
 * The character views' markers: a unit cube centred on its origin and placed by its model matrix, drawn in one
 * uniform color for the joints, anchors and handles the tabs show.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in vec2  aUV;

#include "includes/CameraData.glsl"

uniform mat4 u_model;

void main() {
    gl_Position = u_viewProjection * u_model * vec4(aPos - vec3(0.5), 1.0);
}
