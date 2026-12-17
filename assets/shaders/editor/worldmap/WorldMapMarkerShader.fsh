#version 330 core

/*
 * The World Map's player arrow: a notched arrowhead filled and outlined by the shared marker shape, pointing the
 * way the player faces. Only its first four corners are its shape.
 */

#include "editor/includes/MarkerShape.glsl"

in vec2 vLocal;

out vec4 FragColor;

const int  ARROW_CORNER_COUNT = 4;
const vec2 ARROW_CORNERS[MARKER_SHAPE_CORNER_MAX] = vec2[](
    vec2( 0.0,  0.85),
    vec2( 0.7, -0.75),
    vec2( 0.0, -0.35),
    vec2(-0.7, -0.75),
    vec2( 0.0,  0.0),
    vec2( 0.0,  0.0));

void main() {
    vec4 color = resolveMarkerColor(signedDistanceToShape(vLocal, ARROW_CORNERS, ARROW_CORNER_COUNT));

    if (color.a <= 0.0)
        discard;

    FragColor = color;
}
