#version 330 core

/*
 * Writes each vertex's own color, as the editor's overlays and markers draw.
 */

in vec4 vColor;

out vec4 FragColor;

void main() {
    FragColor = vColor;
}
