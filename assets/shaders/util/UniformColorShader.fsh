#version 330 core

/*
 * Writes one color the draw sets, as plain markers and outlines draw.
 */

uniform vec4 u_color;

out vec4 FragColor;

void main() {
    FragColor = u_color;
}
