#version 330 core

/*
 * The quad a sky-like pass draws over the screen just inside the far plane, carrying each pixel's place on screen
 * and the world direction its ray looks along.
 */

in vec2 a_position;
out vec3 v_dir;
out vec2 v_screenPos;
#include "includes/CameraData.glsl"
#include "includes/ScreenPass.glsl"

void main() {
    vec2 ndc = a_position * 2.0 - 1.0;

    gl_Position = vec4(ndc, SCREEN_PASS_DEPTH, 1.0);
    v_screenPos = ndc;

    vec4 viewPos = u_inverseProjection * vec4(ndc, 1.0, 1.0);
    viewPos.xyz /= viewPos.w;

    v_dir = (u_inverseView * vec4(viewPos.xyz, 0.0)).xyz;
}
