#version 330 core

/*
 * The debug surface UV pass colors each face by its UV in red and green and by its texture layer in blue, so seams
 * and stretched UVs show at a glance.
 */

in vec2 vTexCoord;
in float vLayerIndex;

out vec4 FragColor;

void main() {
    FragColor = vec4(vTexCoord, fract(vLayerIndex), 1.0);
}
