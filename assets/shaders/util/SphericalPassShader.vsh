#version 330 core

/*
 * The quad a pass over the sphere of view directions draws on the far plane, carrying the world direction each
 * pixel's ray looks along.
 */

#include "includes/CameraData.glsl"

in vec3 a_position;
out vec3 v_dir;

void main() {
    vec2 ndc = a_position.xy;

    gl_Position = vec4(ndc, 1.0, 1.0);

    vec4 farPoint = u_inverseProjection * vec4(ndc, 1.0, 1.0);
    vec3 viewDir = normalize(farPoint.xyz / farPoint.w);

    v_dir = mat3(u_inverseView) * viewDir;
}
