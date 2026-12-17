/*
 * How the editor's overlays widen a line to a fixed width in pixels, as the character view and the UV Editor draw
 * their wires: each corner of a line's quad is pushed across the line, perpendicular to it on screen, by its share
 * of the width, the line running from the corner toward the other end it is handed.
 */

vec2 resolveOverlayAcross(vec2 direction, float width) {
    float span   = length(direction);
    vec2  across = span > 0.0 ? vec2(-direction.y, direction.x) / span : vec2(0.0, 1.0);

    return across * width;
}
