#version 330 core

/*
 * The icons the world planners draw where a settlement, a banner or a camera is placed: a house, a banner or a
 * camera outline, chosen by the icon's shape, each a polygon filled and outlined by the shared marker shape.
 */

#include "editor/includes/MarkerShape.glsl"

in vec2 vLocal;

uniform float u_iconShape;

out vec4 FragColor;

const vec2 HOUSE_CORNERS[MARKER_SHAPE_CORNER_MAX] = vec2[](
    vec2( 0.0,  0.9),
    vec2( 0.8,  0.15),
    vec2( 0.8, -0.85),
    vec2( 0.0, -0.85),
    vec2(-0.8, -0.85),
    vec2(-0.8,  0.15));
const vec2 BANNER_CORNERS[MARKER_SHAPE_CORNER_MAX] = vec2[](
    vec2( 0.0,   0.9),
    vec2( 0.65,  0.4),
    vec2( 0.65, -0.85),
    vec2( 0.0,  -0.45),
    vec2(-0.65, -0.85),
    vec2(-0.65,  0.4));
const vec2 CAMERA_CORNERS[MARKER_SHAPE_CORNER_MAX] = vec2[](
    vec2(-0.85,  0.85),
    vec2( 0.85,  0.85),
    vec2( 0.3,  -0.1),
    vec2( 0.3,  -0.85),
    vec2(-0.3,  -0.85),
    vec2(-0.3,  -0.1));

float signedDistanceToIcon(vec2 point) {

    if (u_iconShape < 0.5)
        return signedDistanceToShape(point, HOUSE_CORNERS, MARKER_SHAPE_CORNER_MAX);

    if (u_iconShape < 1.5)
        return signedDistanceToShape(point, BANNER_CORNERS, MARKER_SHAPE_CORNER_MAX);

    return signedDistanceToShape(point, CAMERA_CORNERS, MARKER_SHAPE_CORNER_MAX);
}

void main() {
    vec4 color = resolveMarkerColor(signedDistanceToIcon(vLocal));

    if (color.a <= 0.0)
        discard;

    FragColor = color;
}
