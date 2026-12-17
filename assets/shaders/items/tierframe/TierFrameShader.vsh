#version 330 core

/*
 * Vertex stage of the frame drawn round an item's slot to show its tier, a quad placed by its model matrix in the
 * menu's projection.
 */

in vec2 a_position;

uniform mat4 u_projection;
uniform mat4 u_model;

out vec2 v_uv;

void main() {
    v_uv        = a_position;
    gl_Position = u_projection * u_model * vec4(a_position, 0.0, 1.0);
}
