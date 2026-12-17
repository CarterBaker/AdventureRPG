#version 330 core

/*
 * Vertex stage of the sky dome: each vertex hands on its direction from the camera, and the dome is drawn at the
 * far plane.
 */

in vec3 a_position;
out vec3 v_dir;

#include "includes/CameraData.glsl"

void main() {
    vec2 ndc = a_position.xy;

    gl_Position = vec4(ndc, 1.0, 1.0);

    vec4 farPoint = u_inverseProjection * vec4(ndc, 1.0, 1.0);
    vec3 viewDir = farPoint.xyz / farPoint.w;

    v_dir = mat3(u_inverseView) * viewDir;
}
