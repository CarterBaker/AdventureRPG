#version 330 core

/*
 * The Item Editor's cursor: a unit cube scaled to the cell or cells under the pointer, grown a little on every side
 * so it shows over the item, and placed in sub-voxel units.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in vec2  aUV;

#include "includes/CameraData.glsl"

uniform vec3  u_cursorCell;
uniform vec3  u_cursorSize;
uniform float u_resolution;
uniform float u_inflate;

void main() {
    vec3 cellPos = aPos * (u_cursorSize + vec3(2.0 * u_inflate)) - vec3(u_inflate) + u_cursorCell;
    gl_Position  = u_viewProjection * vec4(cellPos / u_resolution, 1.0);
}
