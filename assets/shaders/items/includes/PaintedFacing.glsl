/*
 * A painted item's smooth normal turned to the side of the surface that faces the viewer, so both sides of an open
 * sheet are lit. The position is in the same space as the normal.
 */

vec3 faceViewer(vec3 normal, vec3 position) {
    vec3 surface = cross(dFdx(position), dFdy(position));

    return normalize(dot(normal, surface) < 0.0 ? -normal : normal);
}
