#version 330 core

/*
 * Vertex stage of a painted item drawn in an inventory slot, placed by its model matrix in the slot's own
 * projection.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in vec3  aNormal;
layout(location = 2) in vec2  aUV;
layout(location = 3) in float aTile;

#include "items/includes/PaintedNormal.glsl"

uniform mat4 u_projection;
uniform mat4 u_model;

out vec2 vUV;
flat out int vTile;
out vec3 vPosition;
out vec3 vNormal;

void main() {
    vec4 position = u_model * vec4(aPos, 1.0);

    vUV         = aUV;
    vTile       = int(aTile + 0.5);
    vPosition   = position.xyz;
    vNormal     = placeNormal(u_model, aNormal);
    gl_Position = u_projection * position;
}
