/*
 * The outline of the Brushes tab's tip as the World Editor draws it over its image and its globe: the tip's shape,
 * round, square or diamond, turned by its angle and squashed by its ratio, measured as a distance that reaches one at
 * its edge, and the ring of the outline's width in pixels drawn along that edge.
 */

uniform float u_shape;
uniform float u_ratio;
uniform float u_angle;
uniform vec4  u_ringColor;
uniform float u_ringWidth;

float resolveBrushTipDistance(vec2 offset) {
    float c   = cos(u_angle);
    float s   = sin(u_angle);
    vec2  tip = vec2(offset.x * c + offset.y * s, (offset.y * c - offset.x * s) / u_ratio);

    return u_shape < 0.5
        ? length(tip)
        : u_shape < 1.5 ? max(abs(tip.x), abs(tip.y)) : abs(tip.x) + abs(tip.y);
}

float resolveBrushRing(float distance) {
    float pixel     = fwidth(distance);
    float halfWidth = u_ringWidth * pixel * 0.5;

    return 1.0 - smoothstep(halfWidth, halfWidth + pixel, abs(distance - (1.0 - halfWidth)));
}
