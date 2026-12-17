#version 330 core

/*
 * The debug surface pass: a chunk's mesh placed at its grid position, carrying its world normal on.
 */

layout (location = 0) in vec3 aPos;
layout (location = 1) in vec3 aNormal;
layout (location = 2) in float aColor;
layout (location = 3) in vec2 aTexCoord;

#include "includes/CameraData.glsl"
#include "includes/GridCoordinateData.glsl"

out vec3 vWorldNormal;

void main() {
    vWorldNormal = normalize(aNormal);

    vec3 worldPos = aPos;
    worldPos.x += u_gridPosition.x;
    worldPos.z += u_gridPosition.y;

    gl_Position = u_viewProjection * vec4(worldPos, 1.0);
}
