#version 330 core

/*
 * The quad every full-screen pass draws: the whole screen just inside the far plane, carrying the screen's UV on to
 * the pass.
 */

#include "includes/ScreenPass.glsl"

in  vec2 a_position;
out vec2 v_texCoord;

void main() {
    gl_Position = vec4(a_position, SCREEN_PASS_DEPTH, 1.0);
    v_texCoord  = a_position * 0.5 + 0.5;
}
